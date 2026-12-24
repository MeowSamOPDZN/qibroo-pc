import 'dotenv/config';
import express from 'express';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { GoogleGenAI } from '@google/genai';
import {
  MAX_BODY_BYTES,
  QIBROO_SYSTEM_INSTRUCTION,
  buildUserPrompt,
  checkRateLimit,
  formatProxyError,
  isOriginAllowed,
  parseAllowedOrigins,
  readEnvPositiveInt,
  sanitizeIdentityLeak,
  sanitizeProxyRequest,
} from './qibroo-ai-proxy/lib/proxyCore';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const isProd = process.env.NODE_ENV === 'production';
const port = Number(process.env.PORT) || 3000;

function getGeminiClient(): GoogleGenAI | null {
  const apiKey = process.env.GEMINI_API_KEY?.trim();
  if (!apiKey) return null;
  return new GoogleGenAI({
    apiKey,
    httpOptions: { headers: { 'User-Agent': 'aistudio-build' } },
  });
}

function getClientIp(req: express.Request): string {
  const fwd = req.headers['x-forwarded-for'];
  if (typeof fwd === 'string' && fwd.trim()) return fwd.split(',')[0].trim();
  return req.socket?.remoteAddress || 'unknown';
}

function isSameHostOrigin(origin: string, req: express.Request): boolean {
  try {
    const parsed = new URL(origin);
    const reqHost = req.headers.host?.toLowerCase();
    return Boolean(reqHost && parsed.host.toLowerCase() === reqHost);
  } catch {
    return false;
  }
}

async function createServer() {
  const app = express();
  app.use(express.json({ limit: MAX_BODY_BYTES }));

  // Clean 413 response when payload exceeds the 16 KB cap
  app.use(
    (
      err: { type?: string; status?: number },
      _req: express.Request,
      res: express.Response,
      next: express.NextFunction,
    ) => {
      if (err && (err.type === 'entity.too.large' || err.status === 413)) {
        res.status(413).json({ error: 'Request payload is too large (max 16 KB).' });
        return;
      }
      if (err && err.type === 'entity.parse.failed') {
        res.status(400).json({ error: 'Invalid JSON body.' });
        return;
      }
      next(err);
    },
  );

  // Public status endpoints (no keys, secrets, or provider names exposed)
  const sendStatus = (_req: express.Request, res: express.Response) => {
    res.setHeader('Cache-Control', 'no-store');
    res.json({
      ok: true,
      service: 'Qibroo AI Proxy',
      studio: 'MeowSamOP DZN Studio',
      endpoint: '/api/qibroo-ai',
      configured: Boolean(process.env.GEMINI_API_KEY?.trim()),
      timestamp: new Date().toISOString(),
    });
  };

  app.get('/api/status', sendStatus);
  app.get('/api/health', (_req, res) => {
    res.json({
      ok: true,
      aiConfigured: Boolean(process.env.GEMINI_API_KEY?.trim()),
    });
  });

  // Preview the standalone proxy status page inside local dev/server mode
  app.get('/proxy', (_req, res) => {
    const statusHtml = path.resolve(__dirname, 'qibroo-ai-proxy', 'index.html');
    if (fs.existsSync(statusHtml)) {
      res.sendFile(statusHtml);
      return;
    }
    res.status(404).send('Proxy status page not found.');
  });

  // CORS preflight for /api/qibroo-ai
  app.options('/api/qibroo-ai', (req, res) => {
    const allowed = parseAllowedOrigins(process.env.ALLOWED_ORIGINS);
    const origin = typeof req.headers.origin === 'string' ? req.headers.origin : undefined;
    if (origin && !isOriginAllowed(origin, allowed) && !isSameHostOrigin(origin, req)) {
      res.status(403).json({ error: 'Origin is not allowed to call this endpoint.' });
      return;
    }
    if (origin) {
      res.setHeader('Vary', 'Origin');
      res.setHeader('Access-Control-Allow-Origin', origin);
      res.setHeader('Access-Control-Allow-Methods', 'POST, OPTIONS');
      res.setHeader('Access-Control-Allow-Headers', 'Content-Type, Accept');
      res.setHeader('Access-Control-Max-Age', '600');
    }
    res.status(204).end();
  });

  // Main Qibroo AI proxy endpoint (JSON or SSE stream)
  app.post('/api/qibroo-ai', async (req, res) => {
    const allowed = parseAllowedOrigins(process.env.ALLOWED_ORIGINS);
    const origin = typeof req.headers.origin === 'string' ? req.headers.origin : undefined;

    if (origin && !isOriginAllowed(origin, allowed) && !isSameHostOrigin(origin, req)) {
      res.status(403).json({ error: 'Origin is not allowed to call this endpoint.' });
      return;
    }
    if (origin) {
      res.setHeader('Vary', 'Origin');
      res.setHeader('Access-Control-Allow-Origin', origin);
    }

    const maxRequests = readEnvPositiveInt(process.env.RATE_LIMIT_MAX, 20);
    const windowMs = readEnvPositiveInt(process.env.RATE_LIMIT_WINDOW_MS, 10 * 60 * 1000);
    const limit = checkRateLimit(getClientIp(req), { maxRequests, windowMs });
    res.setHeader('X-RateLimit-Remaining', String(limit.remaining));

    if (!limit.allowed) {
      res.setHeader('Retry-After', String(limit.retryAfterSeconds));
      res.status(429).json({
        error: `Too many requests. Please wait ${limit.retryAfterSeconds} seconds before asking again.`,
      });
      return;
    }

    const validation = sanitizeProxyRequest(req.body);
    if (!validation.ok) {
      res.status(validation.status).json({ error: validation.error });
      return;
    }

    const ai = getGeminiClient();
    if (!ai) {
      res.status(503).json({ error: 'Qibroo AI is not configured on the server yet.' });
      return;
    }

    const model = process.env.QIBROO_MODEL_ID?.trim() || 'gemini-helium';
    const prompt = buildUserPrompt(validation.value);
    const wantsStream =
      validation.value.stream ||
      (typeof req.headers.accept === 'string' && req.headers.accept.includes('text/event-stream'));

    if (wantsStream) {
      res.statusCode = 200;
      res.setHeader('Content-Type', 'text/event-stream; charset=utf-8');
      res.setHeader('Cache-Control', 'no-cache, no-transform');
      res.setHeader('Connection', 'keep-alive');

      let accumulated = '';
      try {
        const stream = await ai.interactions.create({
          model,
          input: prompt,
          system_instruction: QIBROO_SYSTEM_INSTRUCTION,
          generation_config: { thinking_level: 'minimal' },
          stream: true,
          store: false,
        });

        for await (const event of stream) {
          if (event.event_type === 'step.delta' && event.delta.type === 'text' && event.delta.text) {
            accumulated += event.delta.text;
            res.write(`data: ${JSON.stringify({ delta: event.delta.text })}\n\n`);
          }
        }

        if (!accumulated.trim()) {
          res.write(`data: ${JSON.stringify({ error: 'Qibroo AI returned an empty response.' })}\n\n`);
        } else {
          const checked = sanitizeIdentityLeak(accumulated.trim(), validation.value.question);
          if (checked !== accumulated.trim()) {
            res.write(`data: ${JSON.stringify({ replace: checked })}\n\n`);
          }
          res.write(`data: ${JSON.stringify({ done: true, identity: 'Qibroo AI' })}\n\n`);
        }
        res.end();
      } catch (err) {
        console.error('Qibroo AI stream error:', err);
        const mapped = formatProxyError(err);
        res.write(`data: ${JSON.stringify({ error: mapped.message })}\n\n`);
        res.end();
      }
      return;
    }

    try {
      const interaction = await ai.interactions.create({
        model,
        input: prompt,
        system_instruction: QIBROO_SYSTEM_INSTRUCTION,
        generation_config: { thinking_level: 'minimal' },
        store: false,
      });

      const rawAnswer = interaction.output_text?.trim() ?? '';
      if (!rawAnswer) {
        res.status(502).json({ error: 'Qibroo AI returned an empty response. Please try again.' });
        return;
      }

      const answer = sanitizeIdentityLeak(rawAnswer, validation.value.question);
      res.json({ answer, identity: 'Qibroo AI' });
    } catch (err) {
      console.error('Qibroo AI request error:', err);
      const mapped = formatProxyError(err);
      res.status(mapped.status).json({ error: mapped.message });
    }
  });

  if (!isProd) {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.resolve(__dirname, 'dist');
    app.use(express.static(distDir));
    app.get('*', (_req, res) => {
      const indexFile = path.resolve(distDir, 'index.html');
      if (indexFile.startsWith(distDir + path.sep) && fs.existsSync(indexFile)) {
        res.sendFile(indexFile);
      } else {
        res.status(404).send('Build output not found. Run npm run build first.');
      }
    });
  }

  app.listen(port, '0.0.0.0', () => {
    console.log(`Qibroo PC server listening on http://localhost:${port}`);
  });
}

createServer().catch((err) => {
  console.error('Failed to start Qibroo PC server:', err);
  process.exit(1);
});
