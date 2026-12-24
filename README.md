# Qibroo PC

A full-screen desktop browser built with React, Vite, Express, and Electron (`WebContentsView`).

## 1. Install dependencies

```bash
npm install
```

## 2. Run the desktop app in development

Open two terminals in this project folder:

**Terminal 1** (starts the local UI and Qibroo AI proxy on port 3000):

```bash
npm run dev
```

**Terminal 2** (opens Qibroo PC inside Electron with native `WebContentsView` tabs, real Google search, window controls, and adaptive chrome color blending):

```bash
npm run desktop
```

## 3. Build the Windows `.exe` installer

```bash
npm run build:exe
```

This runs `vite build` to create `dist/` and then runs `electron-builder --win nsis`.

## 4. Where the `.exe` appears

After building finishes, the Windows installer is written to:

```text
release/Qibroo PC Setup 0.0.0.exe
```

(The version number comes from `"version"` in `package.json`.)

## Features included

- **Native tabs (`WebContentsView`)**: Google, YouTube, Instagram, and other websites open directly inside Qibroo with rounded corners (`14px`) and no iframes in Electron.
- **Direct Google search**: Typing a query in the address bar or new-tab bar opens `https://www.google.com/search?q=...` inside the tab.
- **Adaptive chrome color blending**: When a website loads inside Electron, the main process reads its background color (falling back to `<meta name="theme-color">`). Dark sites lift the sidebar and top bar ~10% lighter with light ink/icons; light sites tint the chrome ~9% darker with dark ink/icons. New Tab keeps the lavender/purple look.
- **Window controls & sidebar toggle**: Minimize, maximize/restore, and close buttons control the real Electron window via IPC; the sidebar toggle smoothly collapses and restores the sidebar.
- **Shortcuts**: `Ctrl+T` new tab, `Ctrl+W` close tab, `Ctrl+L` focus address bar, `Ctrl+R` reload, `Ctrl+B` toggle sidebar.
- **Ask AI proxy**: Calls `POST /api/qibroo-ai` with no API keys embedded anywhere in the app. Deploy `qibroo-ai-proxy/` on Vercel for production (see `qibroo-ai-proxy/README.md`).

## Honest notes and limitations

- **Web preview vs Electron**: Inside a regular browser preview (instead of `npm run desktop` / `.exe`), cross-origin sites that send `X-Frame-Options` / CSP headers (like Google) cannot be embedded in an iframe and cross-origin background colors cannot be read from inside an iframe. Inside Electron, native `WebContentsView` handles both directly.
- **Ask AI in packaged `.exe`**: No API key is embedded in the client or `.exe`. Run your server proxy (`server.ts` locally or `qibroo-ai-proxy/` deployed to Vercel) with `GEMINI_API_KEY` set in its environment variables.
- **Custom Windows icon**: No custom `.ico` file is included yet, so `electron-builder` uses Electron's default icon until you add `build/icon.ico` and reference it under `"win.icon"` in `package.json`.
- **Single-pane split view in Electron**: Split view works cleanly for web-preview/New Tab layouts, while native `WebContentsView` currently attaches one active view at a time.
