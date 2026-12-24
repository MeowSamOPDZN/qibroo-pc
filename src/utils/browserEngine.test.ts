import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildSuggestions,
  closeTabInList,
  createNewTab,
  extractDomainLabel,
  extractSearchQuery,
  isLikelyFrameBlocked,
  normalizeInputToTarget,
  pushTabNavigation,
  reloadTabState,
  stepTabBack,
  stepTabForward,
} from './browserEngine';
import { INITIAL_BOOKMARKS, INITIAL_SPACES, NEWTAB_URL } from '../data/seed';

test('normalizeInputToTarget handles URLs, bare domains, queries, and blocked schemes', () => {
  const newtab = normalizeInputToTarget('');
  assert.equal(newtab.kind, 'newtab');
  assert.equal(newtab.url, NEWTAB_URL);

  const bare = normalizeInputToTarget('example.com/docs');
  assert.equal(bare.kind, 'web');
  assert.equal(bare.url, 'https://example.com/docs');

  const full = normalizeInputToTarget('https://en.wikipedia.org/wiki/Main_Page');
  assert.equal(full.kind, 'web');
  assert.equal(full.title, 'Wikipedia');

  const query = normalizeInputToTarget('minimalist desk setup');
  assert.equal(query.kind, 'web');
  assert.equal(query.url, 'https://www.google.com/search?q=minimalist%20desk%20setup');
  assert.equal(extractSearchQuery(query.url), 'minimalist desk setup');

  const unsafe = normalizeInputToTarget('javascript:alert(1)');
  assert.equal(unsafe.kind, 'blocked');
});

test('extractDomainLabel formats readable hosts and internal pages', () => {
  assert.equal(extractDomainLabel(NEWTAB_URL), 'New Tab');
  assert.equal(extractDomainLabel('https://www.nytimes.com/section/tech'), 'nytimes.com');
  assert.equal(extractDomainLabel('qibroo://search?q=lavender%20ui'), 'Search: lavender ui');
});

test('isLikelyFrameBlocked flags strict X-Frame-Options hosts and allows embeddable ones', () => {
  assert.equal(isLikelyFrameBlocked('https://www.nytimes.com'), true);
  assert.equal(isLikelyFrameBlocked('https://dribbble.com/shots/recent/web-design'), true);
  assert.equal(isLikelyFrameBlocked('https://example.com'), false);
  assert.equal(isLikelyFrameBlocked('https://en.wikipedia.org/wiki/Main_Page'), false);
});

test('tab history supports push, back, forward, branch truncation, and reload', () => {
  const initial = createNewTab('t1', 'space-main');
  const step1 = pushTabNavigation(initial, normalizeInputToTarget('example.com'));
  const step2 = pushTabNavigation(step1, normalizeInputToTarget('en.wikipedia.org/wiki/Main_Page'));
  assert.equal(step2.history.length, 3);
  assert.equal(step2.historyIndex, 2);

  const back1 = stepTabBack(step2);
  assert.equal(back1.historyIndex, 1);
  assert.equal(back1.url, 'https://example.com');

  const forward1 = stepTabForward(back1);
  assert.equal(forward1.historyIndex, 2);
  assert.equal(forward1.url, 'https://en.wikipedia.org/wiki/Main_Page');

  // Navigating from a back position truncates the forward stack
  const branched = pushTabNavigation(back1, normalizeInputToTarget('archive.org'));
  assert.equal(branched.history.length, 3);
  assert.equal(branched.url, 'https://archive.org');

  const reloaded = reloadTabState(branched);
  assert.equal(reloaded.reloadNonce, branched.reloadNonce + 1);
});

test('closeTabInList picks neighbor or spawns a fresh new tab when closing the last tab', () => {
  const t1 = createNewTab('t1', 'space-main');
  const t2 = createNewTab('t2', 'space-main', normalizeInputToTarget('example.com'));
  const t3 = createNewTab('t3', 'space-main', normalizeInputToTarget('archive.org'));

  const afterCloseActive = closeTabInList([t1, t2, t3], 't2', 't2', 't4', 'space-main');
  assert.equal(afterCloseActive.tabs.length, 2);
  assert.equal(afterCloseActive.activeTabId, 't3');

  const afterCloseLast = closeTabInList([t1], 't1', 't1', 't-fresh', 'space-main');
  assert.equal(afterCloseLast.tabs.length, 1);
  assert.equal(afterCloseLast.tabs[0].id, 't-fresh');
  assert.equal(afterCloseLast.tabs[0].url, NEWTAB_URL);
});

test('buildSuggestions ranks matching sites plus search and Ask AI entries', () => {
  const rows = buildSuggestions('dribb', {
    bookmarks: INITIAL_BOOKMARKS,
    history: [],
    spaces: INITIAL_SPACES,
    tabs: [],
  });
  assert.ok(rows.length >= 3);
  assert.equal(rows[0].label, 'dribbble');
  assert.ok(rows.some((r) => r.kind === 'search'));
  assert.ok(rows.some((r) => r.kind === 'ai'));
});
