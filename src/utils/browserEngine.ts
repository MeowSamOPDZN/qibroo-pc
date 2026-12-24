import type {
  BookmarkItem,
  BrowserSpace,
  BrowserTab,
  SuggestionItem,
  VisitRecord,
} from '../types';
import { NEWTAB_URL, QUICK_POPULAR_SITES, SEARCH_URL_PREFIX } from '../data/seed';

// Major hosts known to block embedding via X-Frame-Options or CSP frame-ancestors
const KNOWN_FRAME_BLOCKED_HOSTS = [
  'google.com',
  'nytimes.com',
  'reddit.com',
  'youtube.com',
  'dribbble.com',
  'github.com',
  'twitter.com',
  'x.com',
  'facebook.com',
  'instagram.com',
  'linkedin.com',
  'amazon.com',
  'netflix.com',
  'notion.so',
  'figma.com',
  'slack.com',
  'discord.com',
  'ycombinator.com',
  'medium.com',
  'substack.com',
  'mozilla.org',
];

export type ResolvedTarget =
  | { kind: 'newtab'; url: string; title: string }
  | { kind: 'search'; url: string; title: string; query: string }
  | { kind: 'web'; url: string; title: string }
  | { kind: 'blocked'; reason: string };

export function isNewTabUrl(url: string): boolean {
  return !url || url === NEWTAB_URL;
}

export function isSearchUrl(url: string): boolean {
  return url.startsWith(SEARCH_URL_PREFIX);
}

export function isGoogleSearchUrl(url: string): boolean {
  try {
    const parsed = new URL(url);
    return (
      (parsed.hostname === 'www.google.com' || parsed.hostname === 'google.com') &&
      parsed.pathname === '/search' &&
      parsed.searchParams.has('q')
    );
  } catch {
    return false;
  }
}

export function extractSearchQuery(url: string): string {
  if (isSearchUrl(url)) {
    try {
      return decodeURIComponent(url.slice(SEARCH_URL_PREFIX.length));
    } catch {
      return url.slice(SEARCH_URL_PREFIX.length);
    }
  }
  if (isGoogleSearchUrl(url)) {
    try {
      return new URL(url).searchParams.get('q') ?? '';
    } catch {
      return '';
    }
  }
  return '';
}

export function makeSearchUrl(query: string): string {
  return `https://www.google.com/search?q=${encodeURIComponent(query.trim())}`;
}

export function isSafeWebUrl(raw: string): boolean {
  try {
    const parsed = new URL(raw);
    return parsed.protocol === 'https:' || parsed.protocol === 'http:';
  } catch {
    return false;
  }
}

export function extractDomainLabel(url: string): string {
  if (isNewTabUrl(url)) return 'New Tab';
  if (isSearchUrl(url)) {
    const q = extractSearchQuery(url);
    return q ? `Search: ${q}` : 'Search';
  }
  try {
    const parsed = new URL(url);
    return parsed.hostname.replace(/^www\./i, '');
  } catch {
    return url;
  }
}

export function getDisplayTitleForUrl(url: string): string {
  if (isNewTabUrl(url)) return 'New Tab';
  if (isSearchUrl(url) || isGoogleSearchUrl(url)) {
    const q = extractSearchQuery(url);
    return q ? `${q}` : 'Google Search';
  }
  const host = extractDomainLabel(url).toLowerCase();
  if (host.includes('nytimes.com')) return 'The New York Times';
  if (host.includes('wikipedia.org')) return 'Wikipedia';
  if (host.includes('dribbble.com')) return 'Dribbble';
  if (host.includes('reddit.com')) return 'Reddit';
  if (host.includes('youtube.com')) return 'YouTube';
  if (host.includes('openstreetmap.org')) return 'OpenStreetMap';
  if (host.includes('example.com')) return 'Example Domain';
  if (host.includes('archive.org')) return 'Internet Archive';
  if (host.includes('wiktionary.org')) return 'Wiktionary';
  if (host.includes('github.com')) return 'GitHub';
  if (host.includes('developer.mozilla.org')) return 'MDN Web Docs';
  if (host.includes('google.com')) return 'Google';
  return host;
}

export function normalizeInputToTarget(rawInput: string): ResolvedTarget {
  const input = rawInput.trim();
  if (!input || input === NEWTAB_URL) {
    return { kind: 'newtab', url: NEWTAB_URL, title: 'New Tab' };
  }

  if (input.startsWith(SEARCH_URL_PREFIX)) {
    const q = extractSearchQuery(input).trim();
    if (!q) return { kind: 'newtab', url: NEWTAB_URL, title: 'New Tab' };
    return { kind: 'web', url: makeSearchUrl(q), title: q };
  }

  // Block dangerous schemes explicitly
  if (/^(javascript|data|vbscript|file):/i.test(input)) {
    return { kind: 'blocked', reason: 'That URL scheme is blocked for safety.' };
  }

  // Full http/https URL
  if (/^https?:\/\//i.test(input)) {
    if (isSafeWebUrl(input)) {
      return { kind: 'web', url: input, title: getDisplayTitleForUrl(input) };
    }
    return { kind: 'blocked', reason: 'That web address is not valid.' };
  }

  // Bare localhost or host with port
  if (/^(localhost|\d{1,3}(\.\d{1,3}){3})(:\d+)?(\/.*)?$/i.test(input)) {
    const url = `http://${input}`;
    return { kind: 'web', url, title: getDisplayTitleForUrl(url) };
  }

  // Looks like a domain (no spaces, dot followed by 2+ letter TLD)
  const looksLikeDomain = !/\s/.test(input) && /^[a-z0-9-]+(\.[a-z0-9-]+)+(\/.*)?$/i.test(input);
  if (looksLikeDomain) {
    const url = `https://${input}`;
    if (isSafeWebUrl(url)) {
      return { kind: 'web', url, title: getDisplayTitleForUrl(url) };
    }
  }

  return {
    kind: 'web',
    url: makeSearchUrl(input),
    title: input,
  };
}

export function isLikelyFrameBlocked(url: string): boolean {
  if (!isSafeWebUrl(url)) return false;
  try {
    const host = new URL(url).hostname.toLowerCase();
    return KNOWN_FRAME_BLOCKED_HOSTS.some(
      (blocked) => host === blocked || host.endsWith(`.${blocked}`),
    );
  } catch {
    return false;
  }
}

export function createNewTab(id: string, spaceId: string, target?: ResolvedTarget): BrowserTab {
  if (!target || target.kind === 'newtab' || target.kind === 'blocked') {
    return {
      id,
      spaceId,
      title: 'New Tab',
      url: NEWTAB_URL,
      history: [{ url: NEWTAB_URL, title: 'New Tab' }],
      historyIndex: 0,
      reloadNonce: 0,
    };
  }
  return {
    id,
    spaceId,
    title: target.title,
    url: target.url,
    history: [
      target.kind === 'search'
        ? { url: target.url, title: target.title, query: target.query }
        : { url: target.url, title: target.title },
    ],
    historyIndex: 0,
    reloadNonce: 0,
  };
}

export function pushTabNavigation(tab: BrowserTab, target: ResolvedTarget): BrowserTab {
  if (target.kind === 'blocked') return tab;
  const current = tab.history[tab.historyIndex];
  if (current && current.url === target.url) {
    return { ...tab, reloadNonce: tab.reloadNonce + 1 };
  }

  const trimmedHistory = tab.history.slice(0, tab.historyIndex + 1);
  const nextEntry =
    target.kind === 'search'
      ? { url: target.url, title: target.title, query: target.query }
      : { url: target.url, title: target.title };

  const updated = [...trimmedHistory, nextEntry];
  return {
    ...tab,
    url: target.url,
    title: target.title,
    history: updated,
    historyIndex: updated.length - 1,
    reloadNonce: tab.reloadNonce + 1,
  };
}

export function stepTabBack(tab: BrowserTab): BrowserTab {
  if (tab.historyIndex <= 0) return tab;
  const nextIndex = tab.historyIndex - 1;
  const entry = tab.history[nextIndex];
  return {
    ...tab,
    historyIndex: nextIndex,
    url: entry.url,
    title: entry.title,
  };
}

export function stepTabForward(tab: BrowserTab): BrowserTab {
  if (tab.historyIndex >= tab.history.length - 1) return tab;
  const nextIndex = tab.historyIndex + 1;
  const entry = tab.history[nextIndex];
  return {
    ...tab,
    historyIndex: nextIndex,
    url: entry.url,
    title: entry.title,
  };
}

export function reloadTabState(tab: BrowserTab): BrowserTab {
  return { ...tab, reloadNonce: tab.reloadNonce + 1 };
}

export function closeTabInList(
  tabs: BrowserTab[],
  activeTabId: string,
  closingId: string,
  fallbackId: string,
  fallbackSpaceId: string,
): { tabs: BrowserTab[]; activeTabId: string } {
  const index = tabs.findIndex((t) => t.id === closingId);
  if (index === -1) return { tabs, activeTabId };

  const remaining = tabs.filter((t) => t.id !== closingId);
  if (remaining.length === 0) {
    const fresh = createNewTab(fallbackId, fallbackSpaceId);
    return { tabs: [fresh], activeTabId: fresh.id };
  }

  if (activeTabId !== closingId) {
    return { tabs: remaining, activeTabId };
  }

  const nextIndex = Math.min(index, remaining.length - 1);
  return { tabs: remaining, activeTabId: remaining[nextIndex].id };
}

export function buildSuggestions(
  rawQuery: string,
  opts: {
    bookmarks: BookmarkItem[];
    history: VisitRecord[];
    spaces: BrowserSpace[];
    tabs: BrowserTab[];
  },
): SuggestionItem[] {
  const q = rawQuery.trim();
  if (!q) return [];
  const lower = q.toLowerCase();
  const results: SuggestionItem[] = [];
  const seenTargets = new Set<string>();

  const pushUnique = (item: SuggestionItem) => {
    const key = `${item.kind}:${item.target.toLowerCase()}`;
    if (seenTargets.has(key)) return;
    seenTargets.add(key);
    results.push(item);
  };

  // Match known quick sites first so typing "dribb" mirrors the screenshot cleanly
  for (const site of QUICK_POPULAR_SITES) {
    if (site.title.toLowerCase().includes(lower) || site.url.toLowerCase().includes(lower)) {
      pushUnique({
        id: `site-${site.title}`,
        label: site.title,
        meta: site.subtitle,
        target: site.url,
        kind: 'navigate',
      });
    }
  }

  // Match saved bookmarks
  for (const bm of opts.bookmarks) {
    if (bm.title.toLowerCase().includes(lower) || bm.url.toLowerCase().includes(lower)) {
      pushUnique({
        id: `bm-${bm.id}`,
        label: bm.title,
        meta: extractDomainLabel(bm.url),
        target: bm.url,
        kind: 'bookmark',
      });
    }
  }

  // Match space folder items
  for (const space of opts.spaces) {
    for (const folder of space.folders) {
      for (const link of folder.items) {
        if (link.title.toLowerCase().includes(lower) || link.url.toLowerCase().includes(lower)) {
          pushUnique({
            id: `fld-${link.id}`,
            label: link.title,
            meta: folder.name,
            target: link.url,
            kind: 'navigate',
          });
        }
      }
    }
  }

  // Match recent visit history
  for (const visit of opts.history.slice(0, 10)) {
    if (
      !isNewTabUrl(visit.url) &&
      (visit.title.toLowerCase().includes(lower) || visit.url.toLowerCase().includes(lower))
    ) {
      pushUnique({
        id: `hist-${visit.id}`,
        label: visit.title,
        meta: extractDomainLabel(visit.url),
        target: visit.url,
        kind: 'history',
      });
    }
  }

  // Always offer crisp search and smart suffix rows
  const resolved = normalizeInputToTarget(q);
  if (resolved.kind === 'web') {
    pushUnique({
      id: `go-${resolved.url}`,
      label: resolved.url,
      meta: 'Open site',
      target: resolved.url,
      kind: 'navigate',
    });
  }

  pushUnique({
    id: `search-main-${q}`,
    label: `${q} - Google`,
    target: makeSearchUrl(q),
    kind: 'search',
  });

  if (!/\s/.test(q) && q.length >= 3) {
    pushUnique({
      id: `search-web-${q}`,
      label: `${q} website`,
      target: makeSearchUrl(`${q} website`),
      kind: 'search',
    });
  }

  pushUnique({
    id: `ask-ai-${q}`,
    label: `${q} - Ask AI`,
    meta: 'Qibroo AI',
    target: q,
    kind: 'ai',
  });

  return results.slice(0, 6);
}
