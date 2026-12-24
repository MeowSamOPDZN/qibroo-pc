// Electron main process for Qibroo PC. Uses WebContentsView per tab so real websites
// load natively without iframe restrictions, and probes page background colors to blend chrome.
const { app, BrowserWindow, WebContentsView, ipcMain } = require('electron');
const path = require('node:path');

const DEV_SERVER_URL = process.env.QIBROO_APP_URL || (!app.isPackaged ? 'http://localhost:3000' : '');
const WEBVIEW_CORNER_RADIUS = 14;
const DEFAULT_FRAME_COLOR = '#f4f1fa';

let mainWindow = null;
const viewsByTab = new Map();
const themeByTab = new Map();
let activeTabId = null;
let lastBounds = { x: 240, y: 52, width: 1192, height: 840 };
let viewsVisible = false;

function isSafeHttpUrl(raw) {
  try {
    const parsed = new URL(raw);
    return parsed.protocol === 'https:' || parsed.protocol === 'http:';
  } catch {
    return false;
  }
}

function isValidCssColor(raw) {
  if (!raw || typeof raw !== 'string') return false;
  const s = raw.trim().toLowerCase();
  if (/^#([0-9a-f]{3}|[0-9a-f]{6}|[0-9a-f]{8})$/.test(s)) return true;
  if (/^rgba?\(\s*\d{1,3}\s*[,\s]\s*\d{1,3}\s*[,\s]\s*\d{1,3}(?:\s*[,/]\s*[0-9.]+)?\s*\)$/.test(s)) {
    return true;
  }
  return false;
}

const THEME_PROBE_SCRIPT = `(() => {
  try {
    const isTransparent = (c) => !c || c === 'transparent' || /rgba\\([^)]*,\\s*0(\\.0+)?\\s*\\)/.test(c);
    const bodyBg = document.body ? getComputedStyle(document.body).backgroundColor : '';
    if (!isTransparent(bodyBg)) return bodyBg;
    const htmlBg = document.documentElement ? getComputedStyle(document.documentElement).backgroundColor : '';
    if (!isTransparent(htmlBg)) return htmlBg;
    const meta = document.querySelector('meta[name="theme-color"]');
    if (meta && meta.content) return meta.content.trim();
    const dark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
    return dark ? '#141418' : '#ffffff';
  } catch {
    return '';
  }
})()`;

function sendEvent(channel, payload) {
  if (mainWindow && !mainWindow.isDestroyed()) {
    mainWindow.webContents.send(channel, payload);
  }
}

function applyBounds(view) {
  if (!view || !mainWindow || mainWindow.isDestroyed()) return;
  const x = Math.max(0, Math.round(lastBounds.x));
  const y = Math.max(0, Math.round(lastBounds.y));
  const width = Math.max(0, Math.round(lastBounds.width));
  const height = Math.max(0, Math.round(lastBounds.height));
  view.setBounds({ x, y, width, height });
}

function syncActiveView() {
  if (!mainWindow || mainWindow.isDestroyed()) return;
  for (const [tabId, view] of viewsByTab.entries()) {
    const shouldShow = viewsVisible && tabId === activeTabId;
    if (shouldShow) {
      applyBounds(view);
      view.setVisible(true);
    } else {
      view.setVisible(false);
    }
  }
}

function emitNavState(tabId, webContents, explicitTheme) {
  if (!webContents || webContents.isDestroyed()) return;
  if (explicitTheme !== undefined) {
    themeByTab.set(tabId, explicitTheme);
  }
  sendEvent('qibroo:tab-state', {
    tabId,
    url: webContents.getURL(),
    title: webContents.getTitle(),
    canGoBack: webContents.navigationHistory
      ? webContents.navigationHistory.canGoBack()
      : webContents.canGoBack(),
    canGoForward: webContents.navigationHistory
      ? webContents.navigationHistory.canGoForward()
      : webContents.canGoForward(),
    loading: webContents.isLoading(),
    themeColor: themeByTab.get(tabId) ?? null,
  });
}

async function probePageTheme(tabId, webContents) {
  if (!webContents || webContents.isDestroyed()) return;
  try {
    const color = await webContents.executeJavaScript(THEME_PROBE_SCRIPT, true);
    if (isValidCssColor(color)) {
      emitNavState(tabId, webContents, color.trim());
    }
  } catch {
    // Ignore probe errors during rapid navigations or restricted internal pages
  }
}

function getOrCreateView(tabId) {
  if (viewsByTab.has(tabId)) return viewsByTab.get(tabId);

  const view = new WebContentsView({
    webPreferences: {
      sandbox: true,
      contextIsolation: true,
      nodeIntegration: false,
    },
  });

  if (typeof view.setBorderRadius === 'function') {
    view.setBorderRadius(WEBVIEW_CORNER_RADIUS);
  }

  const wc = view.webContents;
  view.setVisible(false);
  mainWindow.contentView.addChildView(view);

  wc.setWindowOpenHandler(({ url }) => {
    if (isSafeHttpUrl(url)) {
      sendEvent('qibroo:open-new-tab', { url });
    }
    return { action: 'deny' };
  });

  wc.on('will-navigate', (event, url) => {
    if (!isSafeHttpUrl(url)) event.preventDefault();
  });

  wc.on('did-change-theme-color', (_event, color) => {
    if (isValidCssColor(color)) {
      emitNavState(tabId, wc, color.trim());
    }
  });

  wc.on('did-start-loading', () => emitNavState(tabId, wc));
  wc.on('did-stop-loading', () => {
    emitNavState(tabId, wc);
    void probePageTheme(tabId, wc);
  });
  wc.on('did-finish-load', () => void probePageTheme(tabId, wc));
  wc.on('did-navigate', () => {
    emitNavState(tabId, wc);
    void probePageTheme(tabId, wc);
  });
  wc.on('did-navigate-in-page', () => {
    emitNavState(tabId, wc);
    void probePageTheme(tabId, wc);
  });
  wc.on('page-title-updated', () => emitNavState(tabId, wc));

  viewsByTab.set(tabId, view);
  return view;
}

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1440,
    height: 900,
    minWidth: 780,
    minHeight: 540,
    frame: false,
    backgroundColor: DEFAULT_FRAME_COLOR,
    webPreferences: {
      preload: path.join(__dirname, 'preload.cjs'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
    },
  });

  mainWindow.on('maximize', () => sendEvent('qibroo:maximized-changed', true));
  mainWindow.on('unmaximize', () => sendEvent('qibroo:maximized-changed', false));
  mainWindow.on('resize', syncActiveView);
  mainWindow.on('closed', () => {
    viewsByTab.clear();
    themeByTab.clear();
    mainWindow = null;
  });

  if (DEV_SERVER_URL) {
    mainWindow.loadURL(DEV_SERVER_URL);
  } else {
    mainWindow.loadFile(path.join(__dirname, '..', 'dist', 'index.html'));
  }
}

// Native window controls
ipcMain.handle('qibroo:window-minimize', () => {
  if (mainWindow && !mainWindow.isDestroyed()) mainWindow.minimize();
});

ipcMain.handle('qibroo:window-toggle-maximize', () => {
  if (!mainWindow || mainWindow.isDestroyed()) return false;
  if (mainWindow.isMaximized()) {
    mainWindow.unmaximize();
    return false;
  }
  mainWindow.maximize();
  return true;
});

ipcMain.handle('qibroo:window-close', () => {
  if (mainWindow && !mainWindow.isDestroyed()) mainWindow.close();
});

ipcMain.handle('qibroo:window-is-maximized', () => {
  return Boolean(mainWindow && !mainWindow.isDestroyed() && mainWindow.isMaximized());
});

ipcMain.handle('qibroo:window-set-bg', (_event, color) => {
  if (!mainWindow || mainWindow.isDestroyed()) return;
  if (typeof color === 'string' && /^#[0-9a-f]{6}$/i.test(color.trim())) {
    mainWindow.setBackgroundColor(color.trim());
  }
});

// Per-tab WebContentsView controls
ipcMain.handle('qibroo:webview-load', (_event, payload) => {
  const tabId = String(payload?.tabId || '');
  const url = String(payload?.url || '');
  if (!tabId || !isSafeHttpUrl(url)) return false;

  const view = getOrCreateView(tabId);
  activeTabId = tabId;
  if (view.webContents.getURL() !== url) {
    view.webContents.loadURL(url).catch(() => {});
  } else {
    void probePageTheme(tabId, view.webContents);
  }
  syncActiveView();
  return true;
});

ipcMain.handle('qibroo:webview-set-active', (_event, payload) => {
  activeTabId = payload?.tabId ? String(payload.tabId) : null;
  viewsVisible = Boolean(payload?.visible);
  syncActiveView();
});

ipcMain.handle('qibroo:webview-set-bounds', (_event, bounds) => {
  if (!bounds) return;
  lastBounds = {
    x: Number(bounds.x) || 0,
    y: Number(bounds.y) || 0,
    width: Number(bounds.width) || 0,
    height: Number(bounds.height) || 0,
  };
  syncActiveView();
});

ipcMain.handle('qibroo:webview-action', (_event, payload) => {
  const tabId = String(payload?.tabId || '');
  const action = String(payload?.action || '');
  const view = viewsByTab.get(tabId);
  if (!view || view.webContents.isDestroyed()) return;
  const wc = view.webContents;

  if (action === 'back' && wc.canGoBack()) wc.goBack();
  else if (action === 'forward' && wc.canGoForward()) wc.goForward();
  else if (action === 'reload') wc.reload();
});

ipcMain.handle('qibroo:webview-destroy', (_event, payload) => {
  const tabId = String(payload?.tabId || '');
  const view = viewsByTab.get(tabId);
  if (!view) return;
  try {
    mainWindow?.contentView.removeChildView(view);
    view.webContents.close();
  } catch {
    // View may already be closed during window shutdown
  }
  viewsByTab.delete(tabId);
  themeByTab.delete(tabId);
  if (activeTabId === tabId) activeTabId = null;
});

// Ask AI goes through the main process so the packaged app can reach the
// hosted proxy directly. The key stays on the proxy server, never in the app.
const ASK_AI_PROXY_URL =
  process.env.QIBROO_ASK_AI_URL ||
  'https://qibroo-ask-ai-mnai-proxy-meowqara-brow-hard8kexe-9731s-projects.vercel.app/api/qibroo-ai';

ipcMain.handle('qibroo:ask-ai', async (_event, payload) => {
  const question = String(payload?.question || '').trim().slice(0, 8000);
  if (!question) return { error: 'Ask something first.' };

  const title = String(payload?.pageContext?.title || '').trim().slice(0, 300);
  const selectedText = String(payload?.pageContext?.selectedText || '').trim().slice(0, 3000);
  const contextBits = [];
  if (title) contextBits.push(`Page title: ${title}`);
  if (selectedText) contextBits.push(`Selected text:\n${selectedText}`);
  const content = contextBits.length ? `${contextBits.join('\n')}\n\n${question}` : question;

  try {
    const res = await fetch(ASK_AI_PROXY_URL, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ messages: [{ role: 'user', content }] }),
      signal: AbortSignal.timeout(90000),
    });
    if (!res.ok || !res.body) {
      return { error: 'Qibroo AI could not complete that request. Try again in a bit.' };
    }

    // proxy streams chat chunks, stitch the text together
    const raw = await res.text();
    let answer = '';
    for (const line of raw.split('\n')) {
      const trimmed = line.trim();
      if (!trimmed.startsWith('data:')) continue;
      const data = trimmed.slice(5).trim();
      if (!data || data === '[DONE]') continue;
      try {
        const chunk = JSON.parse(data);
        answer += chunk?.choices?.[0]?.delta?.content || '';
      } catch {
        // skip a broken chunk
      }
    }
    answer = answer.trim();
    if (!answer) return { error: 'Qibroo AI returned an empty response. Please try again.' };
    return { answer };
  } catch {
    return { error: 'Could not reach Qibroo AI. Check your connection and try again.' };
  }
});

app.whenReady().then(() => {
  createWindow();
  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});
