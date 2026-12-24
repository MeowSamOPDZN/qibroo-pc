// Shared core logic for the Qibroo AI proxy (validation, identity guard, CORS, rate limits).

export const MAX_BODY_BYTES = 16 * 1024; // 16 KB max request payload
export const MAX_QUESTION_CHARS = 4000;
export const MAX_TITLE_CHARS = 200;
export const MAX_SELECTION_CHARS = 3000;

export const DEFAULT_ALLOWED_ORIGINS = [
  'app://qibroo',
  'qibroo://app',
  'http://localhost:3000',
  'http://localhost:5173',
  'http://127.0.0.1:3000',
  'http://127.0.0.1:5173',
];

export const QIBROO_SYSTEM_INSTRUCTION = [
  'You are Qibroo AI, a calm, helpful assistant built into the Qibroo browser (phone and PC).',
  'You were created by MeowSamOP DZN Studio, owned by Sam.',
  'Identity rules (strict):',
  '- Never mention, hint at, or confirm any underlying model name, API, lab, SDK, or external provider.',
  '- If asked who made you, what model you are, or what powers you, state clearly that you are Qibroo AI, built by MeowSamOP DZN Studio (owned by Sam).',
  '- Answer directly in clean, readable prose or short bullet lists when helpful.',
  '- If the user asks about live webpage content that was not provided in the optional title or selected text, say honestly that you only see the title and selected text they shared.',
].join('\n');

export interface SanitizedPageContext {
  title?: string;
  selectedText?: string;
}

export interface SanitizedAskInput {
  question: string;
  pageContext?: SanitizedPageContext;
  stream: boolean;
}

export type ValidationResult =
  | { ok: true; value: SanitizedAskInput }
  | { ok: false; status: number; error: string };

// Parse only the allowed fields. Browsing history, cookies, and extra fields are ignored.
export function sanitizeProxyRequest(rawBody: unknown): ValidationResult {
  if (!rawBody || typeof rawBody !== 'object' || Array.isArray(rawBody)) {
    return { ok: false, status: 400, error: 'Send a JSON object with a "question" string.' };
  }

  const body = rawBody as Record<string, unknown>;
  const rawQuestion = typeof body.question === 'string' ? body.question : '';
  const question = rawQuestion.trim();

  if (!question) {
    return { ok: false, status: 400, error: 'Please include a non-empty question.' };
  }
  if (question.length > MAX_QUESTION_CHARS) {
    return {
      ok: false,
      status: 400,
      error: `Question must be ${MAX_QUESTION_CHARS} characters or fewer.`,
    };
  }

  let pageContext: SanitizedPageContext | undefined;
  if (body.pageContext && typeof body.pageContext === 'object' && !Array.isArray(body.pageContext)) {
    const ctx = body.pageContext as Record<string, unknown>;
    const title = typeof ctx.title === 'string' ? ctx.title.trim().slice(0, MAX_TITLE_CHARS) : '';
    const selectedText =
      typeof ctx.selectedText === 'string'
        ? ctx.selectedText.trim().slice(0, MAX_SELECTION_CHARS)
        : '';
    if (title || selectedText) {
      pageContext = {};
      if (title) pageContext.title = title;
      if (selectedText) pageContext.selectedText = selectedText;
    }
  }

  return {
    ok: true,
    value: {
      question,
      pageContext,
      stream: Boolean(body.stream),
    },
  };
}

export function buildUserPrompt(input: SanitizedAskInput): string {
  const parts: string[] = [];
  if (input.pageContext?.title) {
    parts.push(`Page title: ${input.pageContext.title}`);
  }
  if (input.pageContext?.selectedText) {
    parts.push(`Selected text:\n"""\n${input.pageContext.selectedText}\n"""`);
  }
  if (parts.length > 0) {
    return `${parts.join('\n\n')}\n\nQuestion: ${input.question}`;
  }
  return input.question;
}

// Guard against accidental upstream vendor/model mentions in replies.
const UPSTREAM_LEAK_PATTERN =
  /\b(gemini(?:\s+[\w.-]+)?|google\s+ai|google\s+deepmind|palm\s*2?|bard|openai|chatgpt|gpt-\d[\w.-]*|anthropic|claude|vertex\s+ai)\b/i;

export function sanitizeIdentityLeak(text: string, question: string): string {
  const asksIdentity =
    /\b(what model|which model|who made you|who built you|who created you|who owns you|powered by|underlying model|llm|what ai are you)\b/i.test(
      question,
    );

  if (asksIdentity && UPSTREAM_LEAK_PATTERN.test(text)) {
    return 'I am Qibroo AI, built by MeowSamOP DZN Studio (owned by Sam).';
  }
  return text;
}

export function parseAllowedOrigins(envValue: string | undefined): string[] {
  const extra = (envValue || '')
    .split(',')
    .map((s) => s.trim().replace(/\/+$/, ''))
    .filter(Boolean);
  return Array.from(new Set([...DEFAULT_ALLOWED_ORIGINS, ...extra]));
}

export function isOriginAllowed(origin: string | undefined, allowedOrigins: string[]): boolean {
  if (!origin) return true; // Non-browser native clients (mobile/desktop HTTP requests)
  const normalized = origin.trim().replace(/\/+$/, '');
  return allowedOrigins.includes(normalized);
}

interface RateBucket {
  hits: number[];
}

const rateBuckets = new Map<string, RateBucket>();

export interface RateLimitConfig {
  maxRequests: number;
  windowMs: number;
  now?: number;
}

export interface RateLimitResult {
  allowed: boolean;
  remaining: number;
  retryAfterSeconds: number;
}

export function checkRateLimit(ip: string, cfg: RateLimitConfig): RateLimitResult {
  const now = cfg.now ?? Date.now();
  const cutoff = now - cfg.windowMs;
  const key = ip || 'unknown';

  const existing = rateBuckets.get(key);
  const recent = existing ? existing.hits.filter((ts) => ts > cutoff) : [];

  if (recent.length >= cfg.maxRequests) {
    const oldest = recent[0];
    const retryAfterSeconds = Math.max(1, Math.ceil((oldest + cfg.windowMs - now) / 1000));
    rateBuckets.set(key, { hits: recent });
    return { allowed: false, remaining: 0, retryAfterSeconds };
  }

  recent.push(now);
  rateBuckets.set(key, { hits: recent });

  // Trim map periodically so idle IPs do not grow memory indefinitely
  if (rateBuckets.size > 1000) {
    for (const [bucketIp, bucket] of rateBuckets.entries()) {
      const alive = bucket.hits.filter((ts) => ts > cutoff);
      if (alive.length === 0) rateBuckets.delete(bucketIp);
      else rateBuckets.set(bucketIp, { hits: alive });
    }
  }

  return {
    allowed: true,
    remaining: Math.max(0, cfg.maxRequests - recent.length),
    retryAfterSeconds: 0,
  };
}

export function resetRateLimitsForTests(): void {
  rateBuckets.clear();
}

export function formatProxyError(err: unknown): { status: number; message: string } {
  const msg = err instanceof Error ? err.message : String(err);
  if (/API_KEY_INVALID|invalid api key|PERMISSION_DENIED|403/i.test(msg)) {
    return {
      status: 503,
      message: 'Qibroo AI is temporarily unavailable due to a server configuration issue.',
    };
  }
  if (/RESOURCE_EXHAUSTED|429|quota/i.test(msg)) {
    return {
      status: 429,
      message: 'Qibroo AI is busy right now. Please wait a moment and try again.',
    };
  }
  if (/timeout|aborted/i.test(msg)) {
    return {
      status: 504,
      message: 'Qibroo AI took too long to respond. Please try again.',
    };
  }
  return {
    status: 502,
    message: 'Qibroo AI could not generate a response right now. Please try again shortly.',
  };
}

export function readEnvPositiveInt(raw: string | undefined, fallback: number): number {
  const parsed = Number(raw);
  return Number.isFinite(parsed) && parsed > 0 ? Math.floor(parsed) : fallback;
}
