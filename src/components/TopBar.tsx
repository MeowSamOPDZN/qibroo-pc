import { useEffect, useRef, useState } from 'react';
import {
  Bookmark,
  Check,
  ChevronLeft,
  ChevronRight,
  Columns2,
  Copy,
  Download,
  Globe,
  History,
  Link2,
  Mic,
  Minus,
  MoreHorizontal,
  PanelLeftOpen,
  RotateCw,
  Search,
  Sparkles,
  Square,
  Star,
  Trash2,
  User,
  X,
} from 'lucide-react';
import type { DrawerView, SuggestionItem } from '../types';
import {
  extractSearchQuery,
  isGoogleSearchUrl,
  isNewTabUrl,
  isSearchUrl,
} from '../utils/browserEngine';
import { QibrooMark } from './SiteIcons';

interface TopBarProps {
  addressInputRef: React.RefObject<HTMLInputElement | null>;
  activeUrl: string;
  canGoBack: boolean;
  canGoForward: boolean;
  isBookmarked: boolean;
  isSplitView: boolean;
  isAiOpen: boolean;
  sidebarOpen: boolean;
  isMaximized: boolean;
  suggestions: SuggestionItem[];
  onToggleSidebar: () => void;
  onBack: () => void;
  onForward: () => void;
  onReload: () => void;
  onNavigate: (raw: string) => void;
  onOpenAiWithPrompt: (prompt: string) => void;
  onToggleBookmark: () => void;
  onToggleSplitView: () => void;
  onToggleAi: () => void;
  onOpenDrawer: (view: DrawerView) => void;
  onClearLocalData: () => void;
  onVoiceInput: () => void;
  onQueryChange: (q: string) => void;
  onMinimizeWindow: () => void;
  onToggleMaximizeWindow: () => void;
  onCloseWindow: () => void;
  isListening: boolean;
}

export function TopBar({
  addressInputRef,
  activeUrl,
  canGoBack,
  canGoForward,
  isBookmarked,
  isSplitView,
  isAiOpen,
  sidebarOpen,
  isMaximized,
  suggestions,
  onToggleSidebar,
  onBack,
  onForward,
  onReload,
  onNavigate,
  onOpenAiWithPrompt,
  onToggleBookmark,
  onToggleSplitView,
  onToggleAi,
  onOpenDrawer,
  onClearLocalData,
  onVoiceInput,
  onQueryChange,
  onMinimizeWindow,
  onToggleMaximizeWindow,
  onCloseWindow,
  isListening,
}: TopBarProps) {
  const displayValue = isNewTabUrl(activeUrl)
    ? ''
    : isSearchUrl(activeUrl) || isGoogleSearchUrl(activeUrl)
      ? extractSearchQuery(activeUrl)
      : activeUrl;

  const [draft, setDraft] = useState(displayValue);
  const [focused, setFocused] = useState(false);
  const [activeIdx, setActiveIdx] = useState(-1);
  const [copied, setCopied] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);

  const barWrapRef = useRef<HTMLDivElement | null>(null);
  const menuRef = useRef<HTMLDivElement | null>(null);
  const profileRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!focused) {
      setDraft(displayValue);
      onQueryChange('');
    }
  }, [displayValue, focused, onQueryChange]);

  useEffect(() => {
    const onOutside = (e: MouseEvent) => {
      const target = e.target as Node;
      if (barWrapRef.current && !barWrapRef.current.contains(target)) {
        setFocused(false);
        setActiveIdx(-1);
      }
      if (menuRef.current && !menuRef.current.contains(target)) setMenuOpen(false);
      if (profileRef.current && !profileRef.current.contains(target)) setProfileOpen(false);
    };
    window.addEventListener('mousedown', onOutside);
    return () => window.removeEventListener('mousedown', onOutside);
  }, []);

  const handleCopyLink = async () => {
    const toCopy = isNewTabUrl(activeUrl) ? window.location.href : activeUrl;
    try {
      await navigator.clipboard.writeText(toCopy);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1600);
    } catch {
      setCopied(false);
    }
  };

  const commitValue = (raw: string, kind?: SuggestionItem['kind']) => {
    setFocused(false);
    setActiveIdx(-1);
    onQueryChange('');
    addressInputRef.current?.blur();
    if (kind === 'ai') {
      onOpenAiWithPrompt(raw);
    } else {
      onNavigate(raw);
    }
  };

  const showSuggestions = focused && draft.trim().length > 0 && suggestions.length > 0;

  return (
    <header className="qibroo-drag-region qibroo-chrome-transition h-[52px] shrink-0 px-3 flex items-center gap-2 bg-[var(--qibroo-topbar)] backdrop-blur-md z-20">
      {/* Left navigation controls */}
      <div className="qibroo-no-drag flex items-center gap-0.5 shrink-0">
        {!sidebarOpen && (
          <button
            type="button"
            onClick={onToggleSidebar}
            aria-label="Expand sidebar"
            aria-expanded={false}
            title="Expand sidebar (Ctrl+B)"
            className="qibroo-chrome-btn p-2 rounded-[9px] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/35 cursor-pointer"
          >
            <PanelLeftOpen className="w-4 h-4" />
          </button>
        )}

        <button
          type="button"
          onClick={onBack}
          disabled={!canGoBack}
          aria-label="Back"
          title="Back"
          className="qibroo-chrome-btn p-2 rounded-[9px] disabled:opacity-35 disabled:hover:bg-transparent focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/35 cursor-pointer disabled:cursor-default"
        >
          <ChevronLeft className="w-4 h-4" />
        </button>

        <button
          type="button"
          onClick={onForward}
          disabled={!canGoForward}
          aria-label="Forward"
          title="Forward"
          className="qibroo-chrome-btn p-2 rounded-[9px] disabled:opacity-35 disabled:hover:bg-transparent focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/35 cursor-pointer disabled:cursor-default"
        >
          <ChevronRight className="w-4 h-4" />
        </button>

        <button
          type="button"
          onClick={onReload}
          aria-label="Reload"
          title="Reload"
          className="qibroo-chrome-btn p-2 rounded-[9px] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/35 cursor-pointer"
        >
          <RotateCw className="w-[15px] h-[15px]" />
        </button>

        <button
          type="button"
          onClick={onVoiceInput}
          aria-label={isListening ? 'Stop voice input' : 'Voice input'}
          title="Voice input"
          className={`hidden sm:flex p-2 rounded-[9px] transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/35 cursor-pointer ${
            isListening
              ? 'bg-[#7c3aed]/15 text-[var(--qibroo-accent)]'
              : 'qibroo-chrome-btn'
          }`}
        >
          <Mic className="w-[15px] h-[15px]" />
        </button>
      </div>

      {/* Centered pill address bar */}
      <div ref={barWrapRef} className="qibroo-no-drag relative flex-1 max-w-[780px] mx-auto">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (activeIdx >= 0 && suggestions[activeIdx]) {
              const s = suggestions[activeIdx];
              commitValue(s.target, s.kind);
            } else if (draft.trim()) {
              commitValue(draft);
            }
          }}
          className={`flex items-center gap-2 h-[34px] px-3 rounded-full qibroo-chrome-transition ${
            focused
              ? 'bg-[var(--qibroo-surface-active)] border border-[var(--qibroo-accent)]/45 shadow-[0_6px_20px_-8px_rgba(124,58,237,0.25)]'
              : 'bg-[var(--qibroo-surface)] border border-[var(--qibroo-border)] hover:bg-[var(--qibroo-surface-active)]'
          }`}
        >
          <QibrooMark className="w-4 h-4 shrink-0" subtle={!focused} />
          <input
            ref={addressInputRef}
            type="text"
            value={draft}
            onFocus={() => {
              setFocused(true);
              setActiveIdx(-1);
              window.requestAnimationFrame(() => addressInputRef.current?.select());
            }}
            onChange={(e) => {
              setDraft(e.target.value);
              onQueryChange(e.target.value);
              setActiveIdx(-1);
            }}
            onKeyDown={(e) => {
              if (!showSuggestions) return;
              if (e.key === 'ArrowDown') {
                e.preventDefault();
                setActiveIdx((i) => Math.min(i + 1, suggestions.length - 1));
              } else if (e.key === 'ArrowUp') {
                e.preventDefault();
                setActiveIdx((i) => Math.max(i - 1, -1));
              } else if (e.key === 'Escape') {
                setFocused(false);
                setDraft(displayValue);
                addressInputRef.current?.blur();
              }
            }}
            placeholder="Ask anything or navigate..."
            aria-label="Address bar"
            className="flex-1 min-w-0 bg-transparent text-[13px] text-[var(--qibroo-ink)] placeholder:text-[var(--qibroo-muted)] focus:outline-none qibroo-chrome-transition"
          />

          <div className="flex items-center gap-0.5 shrink-0">
            <button
              type="button"
              onClick={onToggleBookmark}
              disabled={isNewTabUrl(activeUrl)}
              aria-label={isBookmarked ? 'Remove bookmark' : 'Bookmark this page'}
              title={isBookmarked ? 'Remove bookmark' : 'Bookmark this page'}
              className="p-1.5 rounded-full text-[var(--qibroo-muted)] hover:text-[var(--qibroo-accent)] disabled:opacity-35 transition-colors cursor-pointer disabled:cursor-default"
            >
              <Star
                className={`w-3.5 h-3.5 ${
                  isBookmarked ? 'fill-[var(--qibroo-accent)] text-[var(--qibroo-accent)]' : ''
                }`}
              />
            </button>

            <button
              type="button"
              onClick={handleCopyLink}
              aria-label={copied ? 'Link copied' : 'Copy link'}
              title={copied ? 'Copied' : 'Copy link'}
              className="p-1.5 rounded-full text-[var(--qibroo-muted)] hover:text-[var(--qibroo-ink)] transition-colors cursor-pointer"
            >
              {copied ? (
                <Check className="w-3.5 h-3.5 text-emerald-500" />
              ) : (
                <Link2 className="w-3.5 h-3.5" />
              )}
            </button>
          </div>
        </form>

        {showSuggestions && (
          <div
            role="listbox"
            aria-label="Address bar suggestions"
            className="absolute left-0 right-0 top-[40px] rounded-[16px] bg-white border border-[#e7e1f3] qibroo-pill-shadow py-1.5 z-50"
          >
            {suggestions.map((item, idx) => (
              <button
                key={item.id}
                type="button"
                role="option"
                aria-selected={idx === activeIdx}
                onMouseDown={(e) => {
                  e.preventDefault();
                  commitValue(item.target, item.kind);
                }}
                onMouseEnter={() => setActiveIdx(idx)}
                className={`w-full flex items-center gap-2.5 px-3.5 py-2 text-left text-[13px] transition-colors cursor-pointer ${
                  idx === activeIdx ? 'bg-[#f4f1fa] text-[#1a1a2e]' : 'text-[#2c2a42] hover:bg-[#f8f6fc]'
                }`}
              >
                {item.kind === 'ai' ? (
                  <Sparkles className="w-3.5 h-3.5 text-[#7c3aed] shrink-0" />
                ) : item.kind === 'search' ? (
                  <Search className="w-3.5 h-3.5 text-[#8a8aa3] shrink-0" />
                ) : (
                  <Globe className="w-3.5 h-3.5 text-[#8a8aa3] shrink-0" />
                )}
                <span className="truncate">{item.label}</span>
                {item.meta && (
                  <span className="text-[12px] text-[#8a8aa3] shrink-0">- {item.meta}</span>
                )}
              </button>
            ))}
          </div>
        )}
      </div>

      {/* Right actions: split-view, menu, Ask AI, account, window controls */}
      <div className="qibroo-no-drag flex items-center gap-0.5 shrink-0">
        <button
          type="button"
          onClick={onToggleSplitView}
          aria-label="Toggle split view"
          aria-pressed={isSplitView}
          title="Split view"
          className={`p-2 rounded-[9px] transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/35 cursor-pointer ${
            isSplitView
              ? 'bg-[#7c3aed]/15 text-[var(--qibroo-accent)]'
              : 'qibroo-chrome-btn'
          }`}
        >
          <Columns2 className="w-4 h-4" />
        </button>

        <div ref={menuRef} className="relative">
          <button
            type="button"
            onClick={() => setMenuOpen((p) => !p)}
            aria-label="Browser menu"
            aria-expanded={menuOpen}
            title="Menu"
            className="qibroo-chrome-btn p-2 rounded-[9px] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/35 cursor-pointer"
          >
            <MoreHorizontal className="w-4 h-4" />
          </button>

          {menuOpen && (
            <div className="absolute right-0 top-10 w-60 rounded-[14px] bg-white border border-[#e7e1f3] qibroo-pill-shadow p-1.5 z-50">
              <button
                type="button"
                onClick={() => {
                  setMenuOpen(false);
                  onOpenDrawer('bookmarks');
                }}
                className="w-full flex items-center gap-2.5 px-3 py-2 rounded-[9px] text-[13px] text-[#1a1a2e] hover:bg-[#f4f1fa] cursor-pointer"
              >
                <Bookmark className="w-4 h-4 text-[#7c3aed]" />
                <span>Bookmarks</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  setMenuOpen(false);
                  onOpenDrawer('history');
                }}
                className="w-full flex items-center gap-2.5 px-3 py-2 rounded-[9px] text-[13px] text-[#1a1a2e] hover:bg-[#f4f1fa] cursor-pointer"
              >
                <History className="w-4 h-4 text-[#7c3aed]" />
                <span>History</span>
              </button>
              <button
                type="button"
                onClick={() => {
                  setMenuOpen(false);
                  onOpenDrawer('downloads');
                }}
                className="w-full flex items-center gap-2.5 px-3 py-2 rounded-[9px] text-[13px] text-[#1a1a2e] hover:bg-[#f4f1fa] cursor-pointer"
              >
                <Download className="w-4 h-4 text-[#7c3aed]" />
                <span>Downloads</span>
              </button>

              <div className="h-px bg-[#eee9f7] my-1.5" />

              <div className="px-3 py-1.5 text-[11.5px] text-[#8a8aa3] space-y-1">
                <div className="flex justify-between">
                  <span>New tab</span>
                  <span className="font-mono text-[#5e5a77]">Ctrl+T</span>
                </div>
                <div className="flex justify-between">
                  <span>Close tab</span>
                  <span className="font-mono text-[#5e5a77]">Ctrl+W</span>
                </div>
                <div className="flex justify-between">
                  <span>Focus address</span>
                  <span className="font-mono text-[#5e5a77]">Ctrl+L</span>
                </div>
                <div className="flex justify-between">
                  <span>Toggle sidebar</span>
                  <span className="font-mono text-[#5e5a77]">Ctrl+B</span>
                </div>
              </div>

              <div className="h-px bg-[#eee9f7] my-1.5" />

              <button
                type="button"
                onClick={() => {
                  setMenuOpen(false);
                  onClearLocalData();
                }}
                className="w-full flex items-center gap-2.5 px-3 py-2 rounded-[9px] text-[13px] text-rose-600 hover:bg-rose-50 cursor-pointer"
              >
                <Trash2 className="w-4 h-4" />
                <span>Reset local workspace</span>
              </button>
            </div>
          )}
        </div>

        <button
          type="button"
          onClick={onToggleAi}
          aria-label="Ask AI"
          aria-pressed={isAiOpen}
          title="Ask AI"
          className={`p-2 rounded-[9px] transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/35 cursor-pointer ${
            isAiOpen
              ? 'bg-[#7c3aed] text-white shadow-sm'
              : 'text-[var(--qibroo-accent)] hover:bg-[var(--qibroo-surface-hover)]'
          }`}
        >
          <Sparkles className="w-4 h-4" />
        </button>

        <div ref={profileRef} className="relative ml-1">
          <button
            type="button"
            onClick={() => setProfileOpen((p) => !p)}
            aria-label="Account"
            title="Not signed in"
            className="w-7 h-7 rounded-full border border-[var(--qibroo-border)] bg-[var(--qibroo-surface)] hover:bg-[var(--qibroo-surface-active)] text-[var(--qibroo-ink-soft)] hover:text-[var(--qibroo-ink)] qibroo-chrome-transition focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/35 cursor-pointer flex items-center justify-center"
          >
            <User className="w-3.5 h-3.5" />
          </button>

          {profileOpen && (
            <div className="absolute right-0 top-10 w-64 rounded-[14px] bg-white border border-[#e7e1f3] qibroo-pill-shadow p-3.5 z-50">
              <div className="flex items-center gap-2.5 pb-2.5 border-b border-[#efeaf7]">
                <div className="w-9 h-9 rounded-full bg-[#f4f1fa] border border-[#e6e0f2] shrink-0 flex items-center justify-center text-[#6d6988]">
                  <User className="w-4 h-4" />
                </div>
                <div className="min-w-0">
                  <p className="text-[13px] font-semibold text-[#1a1a2e] truncate">Not signed in</p>
                  <p className="text-[11.5px] text-[#8a8aa3]">No account connected</p>
                </div>
              </div>
              <p className="pt-2.5 text-[12px] leading-relaxed text-[#65617c]">
                Tabs, bookmarks, and settings stay locally on this device only. Account sign-in is not enabled.
              </p>
            </div>
          )}
        </div>

        {/* Native desktop window controls */}
        <div
          className="h-4 w-px bg-[var(--qibroo-divider)] qibroo-chrome-transition mx-2 hidden sm:block"
          aria-hidden="true"
        />
        <div className="hidden sm:flex items-center gap-0.5" role="group" aria-label="Window controls">
          <button
            type="button"
            onClick={onMinimizeWindow}
            aria-label="Minimize window"
            title="Minimize"
            className="qibroo-chrome-btn w-7 h-7 rounded-[8px] flex items-center justify-center cursor-pointer"
          >
            <Minus className="w-3.5 h-3.5" />
          </button>
          <button
            type="button"
            onClick={onToggleMaximizeWindow}
            aria-label={isMaximized ? 'Restore window' : 'Maximize window'}
            title={isMaximized ? 'Restore' : 'Maximize'}
            className="qibroo-chrome-btn w-7 h-7 rounded-[8px] flex items-center justify-center cursor-pointer"
          >
            {isMaximized ? (
              <Copy className="w-3 h-3" />
            ) : (
              <Square className="w-3 h-3" />
            )}
          </button>
          <button
            type="button"
            onClick={onCloseWindow}
            aria-label="Close window"
            title="Close"
            className="qibroo-chrome-btn w-7 h-7 rounded-[8px] flex items-center justify-center hover:!text-white hover:!bg-rose-500 cursor-pointer"
          >
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>
    </header>
  );
}
