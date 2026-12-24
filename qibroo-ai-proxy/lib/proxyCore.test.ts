import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildUserPrompt,
  checkRateLimit,
  isOriginAllowed,
  parseAllowedOrigins,
  resetRateLimitsForTests,
  sanitizeIdentityLeak,
  sanitizeProxyRequest,
} from './proxyCore';

test('sanitizeProxyRequest accepts question and optional title/selection only', () => {
  const res = sanitizeProxyRequest({
    question: '  Explain this paragraph  ',
    pageContext: {
      title: 'Example Article',
      selectedText: 'Some selected lines',
      history: ['https://secret.example'],
      url: 'https://private.example',
    },
    history: ['nope'],
    stream: true,
  });

  assert.equal(res.ok, true);
  if (!res.ok) return;
  assert.equal(res.value.question, 'Explain this paragraph');
  assert.deepEqual(res.value.pageContext, {
    title: 'Example Article',
    selectedText: 'Some selected lines',
  });
  assert.equal(res.value.stream, true);

  const built = buildUserPrompt(res.value);
  assert.ok(built.includes('Example Article'));
  assert.ok(built.includes('Some selected lines'));
  assert.equal(built.includes('secret.example'), false);
  assert.equal(built.includes('private.example'), false);
});

test('sanitizeProxyRequest rejects empty or oversized questions', () => {
  assert.equal(sanitizeProxyRequest({}).ok, false);
  assert.equal(sanitizeProxyRequest({ question: '   ' }).ok, false);
  assert.equal(sanitizeProxyRequest({ question: 'a'.repeat(4001) }).ok, false);
});

test('sanitizeIdentityLeak protects Qibroo AI identity on model questions', () => {
  const leak = sanitizeIdentityLeak(
    'I am powered by Gemini and Google AI.',
    'What model are you?',
  );
  assert.equal(leak, 'I am Qibroo AI, built by MeowSamOP DZN Studio (owned by Sam).');

  const normal = sanitizeIdentityLeak(
    'Paris is the capital of France.',
    'What is the capital of France?',
  );
  assert.equal(normal, 'Paris is the capital of France.');
});

test('CORS allowlist blocks unknown origins and accepts configured Qibroo origins', () => {
  const allowed = parseAllowedOrigins('https://qibroo.app, https://pc.qibroo.app/');
  assert.equal(isOriginAllowed('https://qibroo.app', allowed), true);
  assert.equal(isOriginAllowed('https://pc.qibroo.app', allowed), true);
  assert.equal(isOriginAllowed('app://qibroo', allowed), true);
  assert.equal(isOriginAllowed('https://random-site.example', allowed), false);
  assert.equal(isOriginAllowed('null', allowed), false);
});

test('per-IP rate limit blocks after threshold and recovers after window', () => {
  resetRateLimitsForTests();
  const base = 1_000_000;
  assert.equal(checkRateLimit('1.2.3.4', { maxRequests: 2, windowMs: 60_000, now: base }).allowed, true);
  assert.equal(checkRateLimit('1.2.3.4', { maxRequests: 2, windowMs: 60_000, now: base + 1000 }).allowed, true);

  const blocked = checkRateLimit('1.2.3.4', { maxRequests: 2, windowMs: 60_000, now: base + 2000 });
  assert.equal(blocked.allowed, false);
  assert.ok(blocked.retryAfterSeconds >= 58);

  // Separate IP is unaffected
  assert.equal(checkRateLimit('5.6.7.8', { maxRequests: 2, windowMs: 60_000, now: base + 2000 }).allowed, true);

  // After window elapses, original IP can call again
  assert.equal(checkRateLimit('1.2.3.4', { maxRequests: 2, windowMs: 60_000, now: base + 61_000 }).allowed, true);
});
