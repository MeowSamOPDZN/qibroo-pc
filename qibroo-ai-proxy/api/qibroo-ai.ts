import type { IncomingMessage, ServerResponse } from 'node:http';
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
} from '../lib/proxyCore';

interface VercelRequest extends IncomingMessage {
  body?: unknown;
}

interface VercelResponse extends ServerResponse {
  status: (code: number) => VercelResponse;
  json: (payload: unknown) => VercelResponse;
  send: (payload: string) => VercelResponse;
}

function getClientIp(req: VercelRequest): string {
  const fwd = req.headers['x-forwarded-for'];
  if (typeof fwd === 'string' && fwd.trim()) {
    return fwd.split(',')[0].trim();
  }
  if (Array.isArray(fwd) && fwd[0]) {
    return fwd[0].split(',')[0].trim();
  }
  return req.socket?.remoteAddress || 'unknown';
}

function readRawJson(req: VercelRequest, maxBytes: number): Promise<{ ok: true; data: unknown } | { ok: false; status: number; error: string }> {
  if (req.body !== undefined) {
    const encodedSize = Buffer.byteLength(
      typeof req.body === 'string' ? req.body : JSON.stringify(req.body),
      'utf8',
    );
    if (encodedSize > maxBytes) {
      return Promise.resolve({
        ok: false,
        status: 413,
        error: 'Request payload is too large (max 16 KB).',
      });
    }
    if (typeof req.body === 'string') {
      try {
        return Promise.resolve({ ok: true, data: JSON.parse(req.body) });
      } catch {
        return Promise.resolve({ ok: false, status: 400, error: 'Invalid JSON body.' });
      }
    }
    return Promise.resolve({ ok: true, data: req.body });
  }

  return new Promise((resolve) => {
    const chunks: Buffer[] = [];
    let total = 0;
    let settled = false;

    req.on('data', (chunk: Buffer) => {
      if (settled) return;
      total += chunk.length;
      if (total > maxBytes) {
        settled = true;
        resolve({ ok: false, status: 413, error: 'Request payload is too large (max 16 KB).' });
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });

    req.on('end', () => {
      if (settled) return;
      settled = true;
      try {
        const text = Buffer.concat(chunks).toString('utf8');
        resolve({ ok: true, data: text ? JSON.parse(text) : {} });
      } catch {
        resolve({ ok: false, status: 400, error: 'Invalid JSON body.' });
      }
    });

    req.on('error', () => {
      if (settled) return;
      settled = true;
      resolve({ ok: false, status: 400, error: 'Could not read request body.' });
    });
  });
}

function setCorsHeaders(res: VercelResponse, origin: string) {
  res.setHeader('Vary', 'Origin');
  res.setHeader('Access-Control-Allow-Origin', origin);
  res.setHeader('Access-Control-Allow-Methods', 'POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, Accept');
  res.setHeader('Access-Control-Max-Age', '600');
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  const allowedOrigins = parseAllowedOrigins(process.env.ALLOWED_ORIGINS);
  const originHeader = typeof req.headers.origin === 'string' ? req.headers.origin : undefined;

  if (!isOriginAllowed(originHeader, allowedOrigins)) {
    res.status(403).json({ error: 'Origin is not allowed to call this endpoint.' });
    return;
  }
  if (originHeader) {
    setCorsHeaders(res, originHeader);
  }

  if (req.method === 'OPTIONS') {
    res.status(204).send('');
    return;
  }

  if (req.method !== 'POST') {
    res.setHeader('Allow', 'POST, OPTIONS');
    res.status(405).json({ error: 'Method not allowed. Use POST.' });
    return;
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

  const parsedBody = await readRawJson(req, MAX_BODY_BYTES);
  if (!parsedBody.ok) {
    res.status(parsedBody.status).json({ error: parsedBody.error });
    return;
  }

  const validation = sanitizeProxyRequest(parsedBody.data);
  if (!validation.ok) {
    res.status(validation.status).json({ error: validation.error });
    return;
  }

  const apiKey = process.env.GEMINI_API_KEY?.trim();
  if (!apiKey) {
    res.status(503).json({ error: 'Qibroo AI is not configured on the server yet.' });
    return;
  }

  const ai = new GoogleGenAI({
    apiKey,
    httpOptions: { headers: { 'User-Agent': 'aistudio-build' } },
  });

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
    res.status(200).json({
      answer,
      identity: 'Qibroo AI',
    });
  } catch (err) {
    const mapped = formatProxyError(err);
    res.status(mapped.status).json({ error: mapped.message });
  }
}
