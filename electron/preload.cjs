const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('qibrooDesktop', {
  isDesktop: true,
  minimizeWindow: () => ipcRenderer.invoke('qibroo:window-minimize'),
  toggleMaximizeWindow: () => ipcRenderer.invoke('qibroo:window-toggle-maximize'),
  closeWindow: () => ipcRenderer.invoke('qibroo:window-close'),
  isWindowMaximized: () => ipcRenderer.invoke('qibroo:window-is-maximized'),
  setWindowBackground: (color) => ipcRenderer.invoke('qibroo:window-set-bg', color),
  onMaximizedChanged: (callback) => {
    const listener = (_event, maximized) => callback(Boolean(maximized));
    ipcRenderer.on('qibroo:maximized-changed', listener);
    return () => ipcRenderer.removeListener('qibroo:maximized-changed', listener);
  },

  loadTabUrl: (tabId, url) => ipcRenderer.invoke('qibroo:webview-load', { tabId, url }),
  setActiveWebview: (tabId, visible) =>
    ipcRenderer.invoke('qibroo:webview-set-active', { tabId, visible }),
  setWebviewBounds: (bounds) => ipcRenderer.invoke('qibroo:webview-set-bounds', bounds),
  webviewAction: (tabId, action) => ipcRenderer.invoke('qibroo:webview-action', { tabId, action }),
  destroyWebview: (tabId) => ipcRenderer.invoke('qibroo:webview-destroy', { tabId }),
  onTabState: (callback) => {
    const listener = (_event, state) => callback(state);
    ipcRenderer.on('qibroo:tab-state', listener);
    return () => ipcRenderer.removeListener('qibroo:tab-state', listener);
  },
  askAi: (payload) => ipcRenderer.invoke('qibroo:ask-ai', payload),
  onOpenNewTab: (callback) => {
    const listener = (_event, payload) => callback(payload?.url || '');
    ipcRenderer.on('qibroo:open-new-tab', listener);
    return () => ipcRenderer.removeListener('qibroo:open-new-tab', listener);
  },
});
