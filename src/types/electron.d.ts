export interface NativeTabState {
  tabId: string;
  url: string;
  title: string;
  canGoBack: boolean;
  canGoForward: boolean;
  loading: boolean;
  themeColor?: string | null;
}

export interface WebviewBounds {
  x: number;
  y: number;
  width: number;
  height: number;
}

export interface QibrooDesktopBridge {
  isDesktop: boolean;
  minimizeWindow: () => Promise<void>;
  toggleMaximizeWindow: () => Promise<boolean>;
  closeWindow: () => Promise<void>;
  isWindowMaximized: () => Promise<boolean>;
  setWindowBackground: (color: string) => Promise<void>;
  onMaximizedChanged: (callback: (maximized: boolean) => void) => () => void;

  loadTabUrl: (tabId: string, url: string) => Promise<boolean>;
  setActiveWebview: (tabId: string | null, visible: boolean) => Promise<void>;
  setWebviewBounds: (bounds: WebviewBounds) => Promise<void>;
  webviewAction: (tabId: string, action: 'back' | 'forward' | 'reload') => Promise<void>;
  destroyWebview: (tabId: string) => Promise<void>;
  askAi: (payload: {
    question: string;
    pageContext?: { title?: string; selectedText?: string };
  }) => Promise<{ answer?: string; error?: string }>;
  onTabState: (callback: (state: NativeTabState) => void) => () => void;
  onOpenNewTab: (callback: (url: string) => void) => () => void;
}

declare global {
  interface Window {
    qibrooDesktop?: QibrooDesktopBridge;
  }
}

export {};
