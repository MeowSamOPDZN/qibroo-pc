import type { BrowserSpace, BrowserTab, BookmarkItem } from '../types';

export const NEWTAB_URL = 'qibroo://newtab';
export const SEARCH_URL_PREFIX = 'qibroo://search?q=';

export const INITIAL_SPACES: BrowserSpace[] = [
  {
    id: 'space-main',
    name: 'Space',
    pinned: [
      {
        id: 'pin-dribbble',
        title: 'Dribbble',
        url: 'https://dribbble.com/shots/recent/web-design',
        iconKey: 'dribbble',
        tint: '#f3e8ee',
        accent: '#ea4c89',
      },
      {
        id: 'pin-reddit',
        title: 'Reddit',
        url: 'https://www.reddit.com',
        iconKey: 'reddit',
        tint: '#f4ece8',
        accent: '#ff4500',
      },
      {
        id: 'pin-youtube',
        title: 'YouTube',
        url: 'https://www.youtube.com',
        iconKey: 'youtube',
        tint: '#f3e8e9',
        accent: '#e11d48',
      },
    ],
    folders: [
      {
        id: 'folder-eternal',
        name: 'Eternal basics',
        expanded: false,
        items: [
          { id: 'lnk-wiki', title: 'Wikipedia', url: 'https://en.wikipedia.org/wiki/Main_Page' },
          { id: 'lnk-example', title: 'Example Domain', url: 'https://example.com' },
          { id: 'lnk-archive', title: 'Internet Archive', url: 'https://archive.org' },
        ],
      },
      {
        id: 'folder-humora',
        name: 'Humora',
        expanded: false,
        items: [
          { id: 'lnk-maps', title: 'OpenStreetMap', url: 'https://www.openstreetmap.org' },
          { id: 'lnk-wikt', title: 'Wiktionary', url: 'https://en.wiktionary.org/wiki/Wiktionary:Main_Page' },
          { id: 'lnk-mdn', title: 'MDN Web Docs', url: 'https://developer.mozilla.org/en-US/' },
        ],
      },
    ],
  },
  {
    id: 'space-research',
    name: 'Research',
    pinned: [
      {
        id: 'pin-wiki',
        title: 'Wikipedia',
        url: 'https://en.wikipedia.org/wiki/Main_Page',
        iconKey: 'wikipedia',
        tint: '#eceaf6',
        accent: '#3b3a54',
      },
      {
        id: 'pin-maps',
        title: 'Maps',
        url: 'https://www.openstreetmap.org',
        iconKey: 'maps',
        tint: '#e7f2ec',
        accent: '#059669',
      },
      {
        id: 'pin-github',
        title: 'GitHub',
        url: 'https://github.com',
        iconKey: 'github',
        tint: '#ececf2',
        accent: '#1a1a2e',
      },
    ],
    folders: [
      {
        id: 'folder-reading',
        name: 'Reading list',
        expanded: true,
        items: [
          { id: 'lnk-hn', title: 'Hacker News', url: 'https://news.ycombinator.com' },
          { id: 'lnk-nyt', title: 'The New York Times', url: 'https://www.nytimes.com' },
        ],
      },
      {
        id: 'folder-refs',
        name: 'Reference',
        expanded: false,
        items: [
          { id: 'lnk-ietf', title: 'IETF Standards', url: 'https://www.ietf.org' },
          { id: 'lnk-w3c', title: 'W3C', url: 'https://www.w3.org' },
        ],
      },
    ],
  },
];

export const INITIAL_TABS: BrowserTab[] = [
  {
    id: 'tab-new',
    spaceId: 'space-main',
    title: 'New Tab',
    url: NEWTAB_URL,
    history: [{ url: NEWTAB_URL, title: 'New Tab' }],
    historyIndex: 0,
    reloadNonce: 0,
  },
];

export const INITIAL_BOOKMARKS: BookmarkItem[] = [
  {
    id: 'bm-wiki',
    title: 'Wikipedia',
    url: 'https://en.wikipedia.org/wiki/Main_Page',
    addedAt: Date.now() - 86400000 * 2,
  },
  {
    id: 'bm-example',
    title: 'Example Domain',
    url: 'https://example.com',
    addedAt: Date.now() - 86400000,
  },
];

export const QUICK_POPULAR_SITES: Array<{ title: string; subtitle: string; url: string }> = [
  { title: 'dribbble', subtitle: 'Eternal', url: 'https://dribbble.com/shots/recent/web-design' },
  { title: 'wikipedia', subtitle: 'Encyclopedia', url: 'https://en.wikipedia.org/wiki/Main_Page' },
  { title: 'example.com', subtitle: 'Embeddable page', url: 'https://example.com' },
  { title: 'openstreetmap', subtitle: 'Open maps', url: 'https://www.openstreetmap.org' },
  { title: 'archive.org', subtitle: 'Digital library', url: 'https://archive.org' },
  { title: 'nytimes.com', subtitle: 'News', url: 'https://www.nytimes.com' },
  { title: 'youtube.com', subtitle: 'Video', url: 'https://www.youtube.com' },
  { title: 'reddit.com', subtitle: 'Communities', url: 'https://www.reddit.com' },
  { title: 'github.com', subtitle: 'Code hosting', url: 'https://github.com' },
];

export const TASK_CHIPS: Array<{
  id: 'action' | 'report' | 'webpage' | 'image';
  label: string;
  placeholder: string;
  starterPrompt: string;
}> = [
  {
    id: 'action',
    label: 'Action',
    placeholder: 'Plan a step-by-step action...',
    starterPrompt: 'Build a clear 5-step plan for launching a minimalist portfolio website this week.',
  },
  {
    id: 'report',
    label: 'Report',
    placeholder: 'Summarize a topic into a brief...',
    starterPrompt: 'Write a concise research brief on current browser privacy standards and tracking protection.',
  },
  {
    id: 'webpage',
    label: 'Webpage',
    placeholder: 'Draft or inspect a webpage...',
    starterPrompt: 'Draft a clean landing page outline for a calm desktop workspace app.',
  },
  {
    id: 'image',
    label: 'Image',
    placeholder: 'Describe a visual brief or prompt...',
    starterPrompt: 'Create a detailed art-direction brief for a soft lavender minimalist desktop wallpaper.',
  },
];
