# Qibroo AI Proxy

A small, deploy-ready Vercel serverless proxy for the **Qibroo AI** endpoint used by Qibroo browser (phone and PC). Built by **MeowSamOP DZN Studio** (owner Sam).

The browser never stores any API key. All requests go through `POST /api/qibroo-ai`, and the key stays strictly in server environment variables.

## Endpoints

- `GET /` — Public status page (shows live/configured state with zero secrets).
- `GET /api/status` — JSON health check (`ok`, `service`, `studio`, `endpoint`, `configured`, `timestamp`).
- `POST /api/qibroo-ai` — Accepts JSON:
  ```json
  {
    "question": "Explain this in simple words",
    "pageContext": {
      "title": "Optional page title",
      "selectedText": "Optional selected text only"
    },
    "stream": true
  }
  ```
  - Only `question`, `pageContext.title`, and `pageContext.selectedText` are read. Browsing history, cookies, and extra fields are ignored.
  - Max request size: `16 KB` (`413` above that).
  - Returns JSON (`{ "answer": "...", "identity": "Qibroo AI" }`) by default, or Server-Sent Events (`text/event-stream`) when `"stream": true` or `Accept: text/event-stream` is sent.

## Environment variables to set in Vercel

| Variable | Required | Purpose |
| --- | --- | --- |
| `GEMINI_API_KEY` | Yes | Server-side API key used by the proxy. |
| `ALLOWED_ORIGINS` | Recommended | Comma-separated Qibroo app origins allowed by CORS (for example `https://qibroo.example,app://qibroo`). No wildcard `*` is ever used. |
| `RATE_LIMIT_MAX` | No | Max requests per IP per window (default: `20`). |
| `RATE_LIMIT_WINDOW_MS` | No | Rate-limit window length in ms (default: `600000`, i.e., 10 minutes). |
| `QIBROO_MODEL_ID` | No | Optional server-side model ID override (never exposed to clients). |

## Step-by-step Vercel deployment

1. Install the Vercel CLI (or connect your Git repo in the Vercel dashboard):
   ```bash
   npm install -g vercel
   ```
2. Move into this folder and install dependencies:
   ```bash
   cd qibroo-ai-proxy
   npm install
   ```
3. Run the link/deploy setup:
   ```bash
   vercel
   ```
   If deploying from the full repo in the Vercel dashboard instead, set **Root Directory** to `qibroo-ai-proxy`.
4. Add your environment variables in **Vercel Dashboard > Project Settings > Environment Variables** (`GEMINI_API_KEY` and `ALLOWED_ORIGINS`, plus any optional vars above).
5. Deploy to production:
   ```bash
   vercel --prod
   ```
6. Open your deployed URL (`https://your-project.vercel.app/`) to confirm the status badge reads **Live**, then point Qibroo PC/mobile to `https://your-project.vercel.app/api/qibroo-ai`.

## Honest limitations

- **In-memory rate limiting**: The built-in sliding-window limiter works per running serverless instance and resets on cold starts. Under heavy multi-region traffic on Vercel, swap in a shared store such as Upstash Redis or Vercel KV for strict global IP limits.
- **Packaged Electron `file://` origin**: Browsers send `Origin: null` from `file://` pages, and `null` is intentionally not allowlisted (random local HTML files also send `Origin: null`). Requests from native Electron/mobile main-process HTTP clients omit the `Origin` header and work directly, or serve the Electron UI via a custom protocol (`app://qibroo`).
- **No live page crawling**: The endpoint only sees the optional `title` and `selectedText` sent in the request, never full page contents or browsing history.
- **Identity guard**: Both the system prompt and a lightweight server-side guard prevent accidental vendor/model disclosure on identity questions, though no prompt-level filter is 100% immune to adversarial jailbreaks.
