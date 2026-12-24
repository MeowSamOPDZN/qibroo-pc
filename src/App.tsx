import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { X } from 'lucide-react';
import type {
  BookmarkItem,
  BrowserSpace,
  BrowserTab,
  ChatMessage,
  DownloadRecord,
  DrawerView,
  TaskMode,
  VisitRecord,
} from './types';
import {
  INITIAL_BOOKMARKS,
  INITIAL_SPACES,
  INITIAL_TABS,
} from './data/seed';
import {
  buildSuggestions,
  closeTabInList,
  createNewTab,
  getDisplayTitleForUrl,
  isNewTabUrl,
  isSearchUrl,
  normalizeInputToTarget,
  pushTabNavigation,
  reloadTabState,
  stepTabBack,
  stepTabForward,
} from './utils/browserEngine';
import { computeChromePalette } from './utils/themeBlend';
import { Sidebar } from './components/Sidebar';
import { TopBar } from './components/TopBar';
import { NewTabView } from './components/NewTabView';
import { WebViewport } from './components/WebViewport';
import { AskAiPanel } from './components/AskAiPanel';
import { UtilityDrawer } from './components/UtilityDrawer';

const STORAGE_KEY = 'qibroo-pc-v3';

interface PersistedState {
  spaces: BrowserSpace[];
  activeSpaceIndex: number;
  tabs: BrowserTab[];
  activeTabId: string;
  bookmarks: BookmarkItem[];
  history: VisitRecord[];
  downloads: DownloadRecord[];
}

function loadInitialState(): PersistedState {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as Partial<PersistedState>;
      if (
        Array.isArray(parsed.spaces) &&
        parsed.spaces.length > 0 &&
        Array.isArray(parsed.tabs) &&
        parsed.tabs.length > 0 &&
        typeof parsed.activeTabId === 'string'
      ) {
        return {
          spaces: parsed.spaces,
          activeSpaceIndex:
            typeof parsed.activeSpaceIndex === 'number' &&
            parsed.activeSpaceIndex >= 0 &&
            parsed.activeSpaceIndex < parsed.spaces.length
              ? parsed.activeSpaceIndex
              : 0,
          tabs: parsed.tabs,
          activeTabId: parsed.tabs.some((t) => t.id === parsed.activeTabId)
            ? parsed.activeTabId
            : parsed.tabs[0].id,
          bookmarks: Array.isArray(parsed.bookmarks) ? parsed.bookmarks : INITIAL_BOOKMARKS,
          history: Array.isArray(parsed.history) ? parsed.history : [],
          downloads: Array.isArray(parsed.downloads) ? parsed.downloads : [],
        };
      }
    }
  } catch {
    // Ignore corrupted storage and fall back to seed workspace
  }
  return {
    spaces: INITIAL_SPACES,
    activeSpaceIndex: 0,
    tabs: INITIAL_TABS,
    activeTabId: INITIAL_TABS[0].id,
    bookmarks: INITIAL_BOOKMARKS,
    history: [],
    downloads: [],
  };
}

function makeId(prefix: string): string {
  return `${prefix}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 7)}`;
}

interface SpeechRecognitionLike {
  lang: string;
  interimResults: boolean;
  maxAlternatives: number;
  onresult: ((ev: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void) | null;
  onerror: (() => void) | null;
  onend: (() => void) | null;
  start: () => void;
  stop: () => void;
}

export default function App() {
  const initial = useMemo(() => loadInitialState(), []);

  const [spaces, setSpaces] = useState<BrowserSpace[]>(initial.spaces);
  const [activeSpaceIndex, setActiveSpaceIndex] = useState<number>(initial.activeSpaceIndex);
  const [tabs, setTabs] = useState<BrowserTab[]>(initial.tabs);
  const [activeTabId, setActiveTabId] = useState<string>(initial.activeTabId);
  const [bookmarks, setBookmarks] = useState<BookmarkItem[]>(initial.bookmarks);
  const [history, setHistory] = useState<VisitRecord[]>(initial.history);
  const [downloads, setDownloads] = useState<DownloadRecord[]>(initial.downloads);

  const [sidebarOpen, setSidebarOpen] = useState<boolean>(() =>
    typeof window !== 'undefined' ? window.innerWidth >= 768 : true,
  );
  const [isSplitView, setIsSplitView] = useState(false);
  const [splitTabId, setSplitTabId] = useState<string | null>(null);
  const [drawerView, setDrawerView] = useState<DrawerView>('none');

  // Suggestion filter state
  const [topBarQuery, setTopBarQuery] = useState('');
  const [newTabQuery, setNewTabQuery] = useState('');

  // Ask AI state
  const [aiOpen, setAiOpen] = useState(false);
  const [aiMode, setAiMode] = useState<TaskMode>('general');
  const [aiMessages, setAiMessages] = useState<ChatMessage[]>([]);
  const [aiLoading, setAiLoading] = useState(false);
  const [aiDraft, setAiDraft] = useState('');

  // Window state (native Electron window or browser fullscreen fallback)
  const [isMaximized, setIsMaximized] = useState(false);

  // Lightweight notice toast for voice/clipboard/blocked-scheme feedback
  const [notice, setNotice] = useState<string | null>(null);
  const [isListening, setIsListening] = useState(false);

  const addressInputRef = useRef<HTMLInputElement | null>(null);
  const recognitionRef = useRef<SpeechRecognitionLike | null>(null);
  const noticeTimerRef = useRef<number | null>(null);

  const showNotice = useCallback((message: string) => {
    setNotice(message);
    if (noticeTimerRef.current) window.clearTimeout(noticeTimerRef.current);
    noticeTimerRef.current = window.setTimeout(() => setNotice(null), 3200);
  }, []);

  const activeSpace = spaces[activeSpaceIndex] ?? spaces[0];
  const activeTab = useMemo(
    () => tabs.find((t) => t.id === activeTabId) ?? tabs[0],
    [tabs, activeTabId],
  );

  // Persist workspace locally
  useEffect(() => {
    try {
      const payload: PersistedState = {
        spaces,
        activeSpaceIndex,
        tabs,
        activeTabId,
        bookmarks,
        history: history.slice(0, 60),
        downloads: downloads.slice(0, 40),
      };
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(payload));
    } catch {
      // Storage full or unavailable
    }
  }, [spaces, activeSpaceIndex, tabs, activeTabId, bookmarks, history, downloads]);

  // Keep maximize/restore icon synced with Electron or browser fullscreen state
  useEffect(() => {
    const desktop = window.qibrooDesktop;
    if (desktop) {
      void desktop.isWindowMaximized().then((val) => setIsMaximized(Boolean(val)));
      const unsub = desktop.onMaximizedChanged((val) => setIsMaximized(val));
      return unsub;
    }
    const onFullscreen = () => setIsMaximized(Boolean(document.fullscreenElement));
    document.addEventListener('fullscreenchange', onFullscreen);
    return () => document.removeEventListener('fullscreenchange', onFullscreen);
  }, []);

  // Sync live URL/title events from Electron's WebContentsView tabs
  useEffect(() => {
    const desktop = window.qibrooDesktop;
    if (!desktop) return;

    const unsubState = desktop.onTabState((state) => {
      if (!state.tabId) return;
      setTabs((prev) =>
        prev.map((tab) => {
          if (tab.id !== state.tabId) return tab;
          const nextUrl = state.url || tab.url;
          const nextTitle = state.title?.trim() || getDisplayTitleForUrl(nextUrl);
          const nextTheme = state.themeColor !== undefined ? state.themeColor : tab.themeColor;
          if (tab.url === nextUrl && tab.title === nextTitle && tab.themeColor === nextTheme) {
            return tab;
          }
          return { ...tab, url: nextUrl, title: nextTitle, themeColor: nextTheme };
        }),
      );
    });

    const unsubOpen = desktop.onOpenNewTab((url) => {
      if (!url) return;
      const resolved = normalizeInputToTarget(url);
      if (resolved.kind === 'web') {
        const fresh = createNewTab(makeId('tab'), activeSpace.id, resolved);
        setTabs((prev) => [...prev, fresh]);
        setActiveTabId(fresh.id);
      }
    });

    return () => {
      unsubState();
      unsubOpen();
    };
  }, [activeSpace.id]);

  // Close mobile sidebar automatically on narrow resize
  useEffect(() => {
    const onResize = () => {
      if (window.innerWidth < 768) setSidebarOpen(false);
    };
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);

  const recordVisit = useCallback((url: string, title: string) => {
    if (isNewTabUrl(url)) return;
    setHistory((prev) => {
      const filtered = prev.filter((item) => item.url !== url);
      return [{ id: makeId('v'), url, title, visitedAt: Date.now() }, ...filtered].slice(0, 60);
    });
  }, []);

  const navigateActiveTab = useCallback(
    (rawInput: string, openInNewTab = false) => {
      const resolved = normalizeInputToTarget(rawInput);
      if (resolved.kind === 'blocked') {
        showNotice(resolved.reason);
        return;
      }

      if (openInNewTab) {
        const fresh = createNewTab(makeId('tab'), activeSpace.id, resolved);
        setTabs((prev) => [...prev, fresh]);
        setActiveTabId(fresh.id);
      } else {
        setTabs((prev) =>
          prev.map((tab) =>
            tab.id === activeTab.id ? pushTabNavigation(tab, resolved) : tab,
          ),
        );
      }

      if (resolved.kind === 'web') {
        recordVisit(resolved.url, resolved.title);
      }

      if (window.innerWidth < 768) {
        setSidebarOpen(false);
      }
    },
    [activeSpace.id, activeTab.id, recordVisit, showNotice],
  );

  const handleCreateNewTab = useCallback(() => {
    const existingBlank = tabs.find(
      (t) => t.spaceId === activeSpace.id && isNewTabUrl(t.url),
    );
    if (existingBlank) {
      setActiveTabId(existingBlank.id);
    } else {
      const fresh = createNewTab(makeId('tab'), activeSpace.id);
      setTabs((prev) => [...prev, fresh]);
      setActiveTabId(fresh.id);
    }
    if (window.innerWidth < 768) setSidebarOpen(false);
  }, [activeSpace.id, tabs]);

  const handleCloseTab = useCallback(
    (closingId: string) => {
      if (window.qibrooDesktop) {
        void window.qibrooDesktop.destroyWebview(closingId);
      }
      const result = closeTabInList(tabs, activeTabId, closingId, makeId('tab'), activeSpace.id);
      setTabs(result.tabs);
      setActiveTabId(result.activeTabId);
      if (splitTabId === closingId) {
        setSplitTabId(null);
      }
    },
    [tabs, activeTabId, activeSpace.id, splitTabId],
  );

  const handleBack = useCallback(() => {
    if (window.qibrooDesktop && !isNewTabUrl(activeTab.url)) {
      void window.qibrooDesktop.webviewAction(activeTab.id, 'back');
    }
    setTabs((prev) => prev.map((t) => (t.id === activeTab.id ? stepTabBack(t) : t)));
  }, [activeTab.id, activeTab.url]);

  const handleForward = useCallback(() => {
    if (window.qibrooDesktop && !isNewTabUrl(activeTab.url)) {
      void window.qibrooDesktop.webviewAction(activeTab.id, 'forward');
    }
    setTabs((prev) => prev.map((t) => (t.id === activeTab.id ? stepTabForward(t) : t)));
  }, [activeTab.id, activeTab.url]);

  const handleReload = useCallback(() => {
    if (window.qibrooDesktop && !isNewTabUrl(activeTab.url)) {
      void window.qibrooDesktop.webviewAction(activeTab.id, 'reload');
    }
    setTabs((prev) => prev.map((t) => (t.id === activeTab.id ? reloadTabState(t) : t)));
  }, [activeTab.id, activeTab.url]);

  const handleMinimizeWindow = useCallback(() => {
    if (window.qibrooDesktop) {
      void window.qibrooDesktop.minimizeWindow();
      return;
    }
    showNotice('Minimize requires running Qibroo PC in Electron (npm run desktop).');
  }, [showNotice]);

  const handleToggleMaximizeWindow = useCallback(async () => {
    if (window.qibrooDesktop) {
      const maximized = await window.qibrooDesktop.toggleMaximizeWindow();
      setIsMaximized(Boolean(maximized));
      return;
    }
    try {
      if (document.fullscreenElement) {
        await document.exitFullscreen();
      } else {
        await document.documentElement.requestFullscreen();
      }
    } catch {
      showNotice('Fullscreen toggle was blocked by this browser view.');
    }
  }, [showNotice]);

  const handleCloseWindow = useCallback(() => {
    if (window.qibrooDesktop) {
      void window.qibrooDesktop.closeWindow();
      return;
    }
    showNotice('Close window requires running Qibroo PC in Electron (npm run desktop).');
  }, [showNotice]);

  const handleSelectSpace = useCallback(
    (idx: number) => {
      setActiveSpaceIndex(idx);
      const targetSpace = spaces[idx];
      if (!targetSpace) return;
      const existing = tabs.find((t) => t.spaceId === targetSpace.id);
      if (existing) {
        setActiveTabId(existing.id);
      } else {
        const fresh = createNewTab(makeId('tab'), targetSpace.id);
        setTabs((prev) => [...prev, fresh]);
        setActiveTabId(fresh.id);
      }
    },
    [spaces, tabs],
  );

  const handleToggleFolder = useCallback((spaceId: string, folderId: string) => {
    setSpaces((prev) =>
      prev.map((space) =>
        space.id === spaceId
          ? {
              ...space,
              folders: space.folders.map((f) =>
                f.id === folderId ? { ...f, expanded: !f.expanded } : f,
              ),
            }
          : space,
      ),
    );
  }, []);

  const handleAddFolder = useCallback((spaceId: string, name: string) => {
    setSpaces((prev) =>
      prev.map((space) =>
        space.id === spaceId
          ? {
              ...space,
              folders: [
                ...space.folders,
                { id: makeId('fld'), name, expanded: true, items: [] },
              ],
            }
          : space,
      ),
    );
  }, []);

  const isActiveBookmarked = useMemo(
    () => !isNewTabUrl(activeTab.url) && bookmarks.some((b) => b.url === activeTab.url),
    [activeTab.url, bookmarks],
  );

  const handleToggleBookmark = useCallback(() => {
    if (isNewTabUrl(activeTab.url)) {
      showNotice('Open a webpage or search first to bookmark it.');
      return;
    }
    setBookmarks((prev) => {
      const existing = prev.find((b) => b.url === activeTab.url);
      if (existing) {
        showNotice('Bookmark removed.');
        return prev.filter((b) => b.url !== activeTab.url);
      }
      showNotice('Saved to bookmarks.');
      return [
        {
          id: makeId('bm'),
          title: activeTab.title || getDisplayTitleForUrl(activeTab.url),
          url: activeTab.url,
          addedAt: Date.now(),
        },
        ...prev,
      ];
    });
  }, [activeTab.title, activeTab.url, showNotice]);

  // Keyboard shortcuts: Ctrl+T, Ctrl+W, Ctrl+L, Ctrl+R, Ctrl+B, Alt+ArrowLeft/Right
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      const mod = e.ctrlKey || e.metaKey;
      const key = e.key.toLowerCase();

      if (mod && key === 't') {
        e.preventDefault();
        handleCreateNewTab();
      } else if (mod && key === 'w') {
        e.preventDefault();
        handleCloseTab(activeTab.id);
      } else if (mod && key === 'l') {
        e.preventDefault();
        addressInputRef.current?.focus();
        addressInputRef.current?.select();
      } else if (mod && key === 'r') {
        e.preventDefault();
        handleReload();
      } else if (mod && key === 'b') {
        e.preventDefault();
        setSidebarOpen((v) => !v);
      } else if (e.altKey && e.key === 'ArrowLeft') {
        e.preventDefault();
        handleBack();
      } else if (e.altKey && e.key === 'ArrowRight') {
        e.preventDefault();
        handleForward();
      }
    };

    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [activeTab.id, handleBack, handleCloseTab, handleCreateNewTab, handleForward, handleReload]);

  // Ask AI sends only the question plus optional page title and selected text to POST /api/qibroo-ai
  const sendAiMessage = useCallback(
    async (prompt: string, includePage: boolean, overrideMode?: TaskMode) => {
      const clean = prompt.trim();
      if (!clean) return;
      const modeToUse = overrideMode ?? aiMode;

      const modePrefix =
        modeToUse === 'action'
          ? 'Give a concise step-by-step action plan for: '
          : modeToUse === 'report'
            ? 'Write a brief structured report on: '
            : modeToUse === 'webpage'
              ? 'Help draft or outline this webpage task: '
              : modeToUse === 'image'
                ? 'Note briefly that direct image generation is not enabled, then write a vivid visual brief and image prompt for: '
                : '';

      const userMsg: ChatMessage = {
        id: makeId('m'),
        role: 'user',
        text: clean,
        mode: modeToUse,
        createdAt: Date.now(),
      };

      const selectedText = includePage ? window.getSelection()?.toString().trim() ?? '' : '';
      const hasContext = includePage && !isNewTabUrl(activeTab.url) && !isSearchUrl(activeTab.url);
      const pageContext =
        hasContext && (activeTab.title || selectedText)
          ? {
              ...(activeTab.title ? { title: activeTab.title } : {}),
              ...(selectedText ? { selectedText: selectedText.slice(0, 3000) } : {}),
            }
          : undefined;

      const assistantId = makeId('m');
      setAiMessages((prev) => [...prev, userMsg]);
      setAiDraft('');
      setAiLoading(true);

      try {
        // in the desktop app the main process talks to the hosted proxy,
        // the web preview keeps using the same-origin route
        if (window.qibrooDesktop?.askAi) {
          const data = await window.qibrooDesktop.askAi({
            question: `${modePrefix}${clean}`,
            ...(pageContext ? { pageContext } : {}),
          });
          setAiMessages((prev) => [
            ...prev,
            {
              id: assistantId,
              role: 'model',
              text: data.answer || data.error || 'Qibroo AI returned an empty response.',
              mode: modeToUse,
              isError: !data.answer,
              createdAt: Date.now(),
            },
          ]);
          return;
        }

        const res = await fetch('/api/qibroo-ai', {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Accept: 'text/event-stream',
          },
          body: JSON.stringify({
            question: `${modePrefix}${clean}`,
            ...(pageContext ? { pageContext } : {}),
            stream: true,
          }),
        });

        const contentType = res.headers.get('content-type') || '';

        if (!res.ok) {
          let message = 'Qibroo AI could not complete that request.';
          try {
            const errData = (await res.json()) as { error?: string };
            if (errData.error) message = errData.error;
          } catch {
            // Keep default honest error message
          }
          setAiMessages((prev) => [
            ...prev,
            {
              id: assistantId,
              role: 'model',
              text: message,
              mode: modeToUse,
              isError: true,
              createdAt: Date.now(),
            },
          ]);
          return;
        }

        if (contentType.includes('text/event-stream') && res.body) {
          const reader = res.body.getReader();
          const decoder = new TextDecoder();
          let buffer = '';
          let fullText = '';
          let appended = false;

          const upsertText = (text: string, isError = false) => {
            if (!appended) {
              appended = true;
              setAiMessages((prev) => [
                ...prev,
                {
                  id: assistantId,
                  role: 'model',
                  text,
                  mode: modeToUse,
                  isError,
                  createdAt: Date.now(),
                },
              ]);
            } else {
              setAiMessages((prev) =>
                prev.map((m) => (m.id === assistantId ? { ...m, text, isError } : m)),
              );
            }
          };

          while (true) {
            const { value, done } = await reader.read();
            if (done) break;
            buffer += decoder.decode(value, { stream: true });
            const frames = buffer.split('\n\n');
            buffer = frames.pop() ?? '';

            for (const frame of frames) {
              const line = frame.split('\n').find((l) => l.startsWith('data:'));
              if (!line) continue;
              const payloadText = line.slice(5).trim();
              if (!payloadText) continue;
              try {
                const payload = JSON.parse(payloadText) as {
                  delta?: string;
                  replace?: string;
                  error?: string;
                };
                if (payload.error) {
                  upsertText(payload.error, true);
                  return;
                }
                if (typeof payload.replace === 'string') {
                  fullText = payload.replace;
                  upsertText(fullText);
                } else if (payload.delta) {
                  fullText += payload.delta;
                  upsertText(fullText);
                }
              } catch {
                // Skip malformed SSE frame
              }
            }
          }

          if (!appended) {
            upsertText('Qibroo AI returned an empty response. Please try again.', true);
          }
          return;
        }

        const data = (await res.json()) as { answer?: string; error?: string };
        setAiMessages((prev) => [
          ...prev,
          {
            id: assistantId,
            role: 'model',
            text: data.answer || data.error || 'Qibroo AI returned an empty response.',
            mode: modeToUse,
            isError: !data.answer,
            createdAt: Date.now(),
          },
        ]);
      } catch {
        setAiMessages((prev) => [
          ...prev,
          {
            id: assistantId,
            role: 'model',
            text: 'Could not reach the Qibroo AI proxy. Check your connection and try again.',
            mode: modeToUse,
            isError: true,
            createdAt: Date.now(),
          },
        ]);
      } finally {
        setAiLoading(false);
      }
    },
    [activeTab.title, activeTab.url, aiMode],
  );

  const openAiTask = useCallback((mode: TaskMode, prefill?: string) => {
    setAiMode(mode);
    setAiOpen(true);
    if (prefill) {
      setAiDraft(prefill);
    }
  }, []);

  const handleSaveMarkdown = useCallback(
    (filename: string, content: string) => {
      try {
        const blob = new Blob([content], { type: 'text/markdown;charset=utf-8' });
        const blobUrl = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = blobUrl;
        link.download = filename;
        document.body.appendChild(link);
        link.click();
        link.remove();
        URL.revokeObjectURL(blobUrl);

        const bytes = blob.size;
        const sizeLabel = bytes < 1024 ? `${bytes} B` : `${(bytes / 1024).toFixed(1)} KB`;
        setDownloads((prev) => [
          { id: makeId('dl'), filename, sizeLabel, createdAt: Date.now(), note: 'Saved from Ask AI' },
          ...prev,
        ]);
        showNotice(`Saved ${filename}`);
      } catch {
        showNotice('Could not save file in this browser.');
      }
    },
    [showNotice],
  );

  // Web Speech API voice input (honest message if unavailable)
  const triggerVoiceInput = useCallback(
    (onResult: (transcript: string) => void) => {
      if (isListening && recognitionRef.current) {
        recognitionRef.current.stop();
        setIsListening(false);
        return;
      }

      const w = window as unknown as {
        SpeechRecognition?: new () => SpeechRecognitionLike;
        webkitSpeechRecognition?: new () => SpeechRecognitionLike;
      };
      const SpeechCtor = w.SpeechRecognition || w.webkitSpeechRecognition;
      if (!SpeechCtor) {
        showNotice('Voice dictation is not supported in this browser.');
        return;
      }

      try {
        const rec = new SpeechCtor();
        rec.lang = 'en-US';
        rec.interimResults = false;
        rec.maxAlternatives = 1;
        rec.onresult = (ev) => {
          const transcript = ev.results?.[0]?.[0]?.transcript?.trim();
          if (transcript) onResult(transcript);
        };
        rec.onerror = () => {
          setIsListening(false);
          showNotice('Microphone access was blocked or unavailable.');
        };
        rec.onend = () => setIsListening(false);
        recognitionRef.current = rec;
        setIsListening(true);
        rec.start();
      } catch {
        setIsListening(false);
        showNotice('Could not start voice input.');
      }
    },
    [isListening, showNotice],
  );

  const handleClearLocalData = useCallback(() => {
    window.localStorage.removeItem(STORAGE_KEY);
    setSpaces(INITIAL_SPACES);
    setActiveSpaceIndex(0);
    setTabs(INITIAL_TABS);
    setActiveTabId(INITIAL_TABS[0].id);
    setBookmarks(INITIAL_BOOKMARKS);
    setHistory([]);
    setDownloads([]);
    setAiMessages([]);
    setIsSplitView(false);
    setSplitTabId(null);
    showNotice('Workspace reset to defaults.');
  }, [showNotice]);

  const topBarSuggestions = useMemo(
    () => buildSuggestions(topBarQuery, { bookmarks, history, spaces, tabs }),
    [topBarQuery, bookmarks, history, spaces, tabs],
  );

  const newTabSuggestions = useMemo(
    () => buildSuggestions(newTabQuery, { bookmarks, history, spaces, tabs }),
    [newTabQuery, bookmarks, history, spaces, tabs],
  );

  const splitCandidateTabs = useMemo(
    () => tabs.filter((t) => t.id !== activeTab.id),
    [tabs, activeTab.id],
  );

  const activeSplitTab = useMemo(() => {
    if (!isSplitView) return null;
    if (splitTabId && splitCandidateTabs.some((t) => t.id === splitTabId)) {
      return splitCandidateTabs.find((t) => t.id === splitTabId) ?? null;
    }
    return splitCandidateTabs[0] ?? null;
  }, [isSplitView, splitCandidateTabs, splitTabId]);

  const activePalette = useMemo(() => {
    if (isNewTabUrl(activeTab.url)) {
      return computeChromePalette(null);
    }
    return computeChromePalette(activeTab.themeColor ?? null);
  }, [activeTab.url, activeTab.themeColor]);

  // Keep Electron's outer frame background matched to the blended chrome behind rounded corners
  useEffect(() => {
    if (window.qibrooDesktop) {
      void window.qibrooDesktop.setWindowBackground(activePalette.frameBg);
    }
  }, [activePalette.frameBg]);

  const chromeCssVars = useMemo(
    () =>
      ({
        '--qibroo-frame': activePalette.frameBg,
        '--qibroo-sidebar': activePalette.sidebarBg,
        '--qibroo-topbar': activePalette.topBarBg,
        '--qibroo-ink': activePalette.ink,
        '--qibroo-ink-soft': activePalette.inkSoft,
        '--qibroo-muted': activePalette.muted,
        '--qibroo-surface': activePalette.surface,
        '--qibroo-surface-active': activePalette.surfaceActive,
        '--qibroo-surface-hover': activePalette.surfaceHover,
        '--qibroo-border': activePalette.border,
        '--qibroo-divider': activePalette.divider,
        '--qibroo-accent': activePalette.accent,
        '--qibroo-ring': activePalette.ring,
        '--qibroo-shadow-soft': activePalette.shadowSoft,
      }) as React.CSSProperties,
    [activePalette],
  );

  return (
    <div
      style={chromeCssVars}
      data-chrome-theme={activePalette.isDark ? 'dark' : activePalette.isDefault ? 'default' : 'light'}
      className="w-screen h-screen flex overflow-hidden bg-[var(--qibroo-frame)] text-[var(--qibroo-ink)] qibroo-chrome-transition"
    >
      {/* Mobile backdrop when sidebar overlays narrow screens */}
      {sidebarOpen && (
        <div
          aria-hidden="true"
          onClick={() => setSidebarOpen(false)}
          className="fixed inset-0 bg-[#1a1a2e]/15 backdrop-blur-[1px] z-30 md:hidden"
        />
      )}

      {/* Left sidebar: overlay on mobile, smoothly collapsible docked column on desktop */}
      <div
        className={`fixed md:static inset-y-0 left-0 z-40 md:z-auto ${
          sidebarOpen ? 'pointer-events-auto' : 'pointer-events-none'
        }`}
      >
        <Sidebar
          spaces={spaces}
          activeSpaceIndex={activeSpaceIndex}
          tabs={tabs}
          activeTabId={activeTab.id}
          isOpen={sidebarOpen}
          isDarkChrome={activePalette.isDark}
          onSelectSpace={handleSelectSpace}
          onOpenPinned={(url) => navigateActiveTab(url, false)}
          onToggleFolder={handleToggleFolder}
          onOpenFolderLink={(url) => navigateActiveTab(url, false)}
          onCreateNewTab={handleCreateNewTab}
          onSelectTab={(id) => {
            setActiveTabId(id);
            if (window.innerWidth < 768) setSidebarOpen(false);
          }}
          onCloseTab={handleCloseTab}
          onOpenDownloads={() => setDrawerView('downloads')}
          onAddFolder={handleAddFolder}
          onBookmarkActive={handleToggleBookmark}
          onCloseMobile={() => setSidebarOpen(false)}
          downloadsCount={downloads.length}
        />
      </div>

      {/* Right column: slim top bar + rounded full-bleed viewport (+ optional Ask AI panel) */}
      <div className="flex-1 min-w-0 h-full flex flex-col overflow-hidden bg-[var(--qibroo-frame)] qibroo-chrome-transition">
        <TopBar
          addressInputRef={addressInputRef}
          activeUrl={activeTab.url}
          canGoBack={activeTab.historyIndex > 0}
          canGoForward={activeTab.historyIndex < activeTab.history.length - 1}
          isBookmarked={isActiveBookmarked}
          isSplitView={isSplitView}
          isAiOpen={aiOpen}
          sidebarOpen={sidebarOpen}
          isMaximized={isMaximized}
          suggestions={topBarSuggestions}
          onToggleSidebar={() => setSidebarOpen((v) => !v)}
          onBack={handleBack}
          onForward={handleForward}
          onReload={handleReload}
          onNavigate={(raw) => navigateActiveTab(raw, false)}
          onOpenAiWithPrompt={(prompt) => openAiTask('general', prompt)}
          onToggleBookmark={handleToggleBookmark}
          onToggleSplitView={() => setIsSplitView((v) => !v)}
          onToggleAi={() => setAiOpen((v) => !v)}
          onOpenDrawer={(view) => setDrawerView(view)}
          onClearLocalData={handleClearLocalData}
          onVoiceInput={() =>
            triggerVoiceInput((transcript) => {
              navigateActiveTab(transcript, false);
            })
          }
          onQueryChange={setTopBarQuery}
          onMinimizeWindow={handleMinimizeWindow}
          onToggleMaximizeWindow={() => void handleToggleMaximizeWindow()}
          onCloseWindow={handleCloseWindow}
          isListening={isListening}
        />

        <div className={`flex-1 min-h-0 flex overflow-hidden relative pb-2 pr-2 transition-[padding] duration-250 ease-[cubic-bezier(0.16,1,0.3,1)] ${sidebarOpen ? 'pl-0' : 'pl-2'}`}>
          {/* Primary main area (or split dual panes) */}
          <main className={`flex-1 min-w-0 h-full flex overflow-hidden ${isSplitView ? 'gap-2' : ''}`}>
            <div className={`${isSplitView ? 'w-1/2' : 'w-full'} h-full min-w-0 rounded-[14px] overflow-hidden bg-white shadow-[0_1px_2px_rgba(26,26,46,0.06)] ring-1 ring-[var(--qibroo-ring)] qibroo-chrome-transition`}>
              {isNewTabUrl(activeTab.url) ? (
                <NewTabView
                  suggestions={newTabSuggestions}
                  onQueryChange={setNewTabQuery}
                  onNavigate={(raw) => navigateActiveTab(raw, false)}
                  onOpenAiTask={openAiTask}
                  onVoiceInput={triggerVoiceInput}
                  isListening={isListening}
                />
              ) : (
                <WebViewport
                  tabId={activeTab.id}
                  url={activeTab.url}
                  reloadNonce={activeTab.reloadNonce}
                  onNavigate={(u) => navigateActiveTab(u, false)}
                  onAskAi={(mode, prompt) => openAiTask(mode, prompt)}
                />
              )}
            </div>

            {isSplitView && (
              <div className="w-1/2 h-full min-w-0 flex flex-col rounded-[14px] overflow-hidden bg-white shadow-[0_1px_2px_rgba(26,26,46,0.06)] ring-1 ring-[var(--qibroo-ring)] qibroo-chrome-transition">
                <div className="h-[34px] shrink-0 px-2.5 flex items-center justify-between gap-2 bg-[#f8f6fc] border-b border-[#ece7f5]">
                  <select
                    aria-label="Secondary split view tab"
                    value={activeSplitTab?.id ?? ''}
                    onChange={(e) => setSplitTabId(e.target.value)}
                    className="text-[12px] font-medium text-[#2c2a42] bg-transparent focus:outline-none truncate max-w-[220px]"
                  >
                    {splitCandidateTabs.length === 0 ? (
                      <option value="">Open another tab to compare</option>
                    ) : (
                      splitCandidateTabs.map((t) => (
                        <option key={t.id} value={t.id}>
                          {t.title}
                        </option>
                      ))
                    )}
                  </select>
                  <button
                    type="button"
                    onClick={() => setIsSplitView(false)}
                    aria-label="Close split view"
                    className="p-1 rounded hover:bg-white text-[#8a8aa3] hover:text-[#1a1a2e] cursor-pointer"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                </div>

                <div className="flex-1 min-h-0 overflow-hidden">
                  {activeSplitTab && !isNewTabUrl(activeSplitTab.url) ? (
                    <WebViewport
                      tabId={activeSplitTab.id}
                      url={activeSplitTab.url}
                      reloadNonce={activeSplitTab.reloadNonce}
                      onNavigate={(u) => {
                        setActiveTabId(activeSplitTab.id);
                        navigateActiveTab(u, false);
                      }}
                      onAskAi={(mode, prompt) => openAiTask(mode, prompt)}
                    />
                  ) : (
                    <NewTabView
                      suggestions={newTabSuggestions}
                      onQueryChange={setNewTabQuery}
                      onNavigate={(raw) => navigateActiveTab(raw, true)}
                      onOpenAiTask={openAiTask}
                      onVoiceInput={triggerVoiceInput}
                      isListening={isListening}
                    />
                  )}
                </div>
              </div>
            )}
          </main>

          {/* Right-side Ask AI panel */}
          <AskAiPanel
            isOpen={aiOpen}
            mode={aiMode}
            messages={aiMessages}
            loading={aiLoading}
            activeUrl={activeTab.url}
            activeTitle={activeTab.title}
            draftPrompt={aiDraft}
            onDraftChange={setAiDraft}
            onModeChange={setAiMode}
            onSend={(prompt, includePage) => void sendAiMessage(prompt, includePage)}
            onClear={() => setAiMessages([])}
            onClose={() => setAiOpen(false)}
            onOpenUrl={(url) => navigateActiveTab(url, false)}
            onSaveMarkdown={handleSaveMarkdown}
          />
        </div>
      </div>

      {/* Bookmarks, History, Downloads slide-over drawer */}
      <UtilityDrawer
        view={drawerView}
        bookmarks={bookmarks}
        history={history}
        downloads={downloads}
        onClose={() => setDrawerView('none')}
        onChangeView={(v) => setDrawerView(v)}
        onOpenUrl={(url) => navigateActiveTab(url, false)}
        onRemoveBookmark={(id) => setBookmarks((prev) => prev.filter((b) => b.id !== id))}
        onClearHistory={() => {
          setHistory([]);
          showNotice('History cleared.');
        }}
      />

      {/* Brief floating notice for real browser feedback */}
      {notice && (
        <div
          role="status"
          aria-live="polite"
          className="fixed bottom-5 left-1/2 -translate-x-1/2 px-4 py-2 rounded-full bg-[#1a1a2e] text-white text-[12.5px] font-medium shadow-lg z-50"
        >
          {notice}
        </div>
      )}
    </div>
  );
}
