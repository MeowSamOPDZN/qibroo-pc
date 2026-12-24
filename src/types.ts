export type TaskMode = 'general' | 'action' | 'report' | 'webpage' | 'image';

export interface HistoryEntry {
  url: string;
  title: string;
  query?: string;
}

export interface BrowserTab {
  id: string;
  spaceId: string;
  title: string;
  url: string;
  history: HistoryEntry[];
  historyIndex: number;
  reloadNonce: number;
  pinned?: boolean;
  iconKey?: string;
  themeColor?: string | null;
}

export interface PinnedSite {
  id: string;
  title: string;
  url: string;
  iconKey: 'dribbble' | 'reddit' | 'youtube' | 'wikipedia' | 'github' | 'maps';
  tint: string;
  accent: string;
}

export interface SpaceLink {
  id: string;
  title: string;
  url: string;
}

export interface SpaceFolder {
  id: string;
  name: string;
  expanded: boolean;
  items: SpaceLink[];
}

export interface BrowserSpace {
  id: string;
  name: string;
  pinned: PinnedSite[];
  folders: SpaceFolder[];
}

export interface BookmarkItem {
  id: string;
  title: string;
  url: string;
  addedAt: number;
}

export interface VisitRecord {
  id: string;
  title: string;
  url: string;
  visitedAt: number;
}

export interface DownloadRecord {
  id: string;
  filename: string;
  sizeLabel: string;
  createdAt: number;
  note: string;
}

export interface CitationSource {
  title: string;
  url: string;
  snippet?: string;
}

export interface ChatMessage {
  id: string;
  role: 'user' | 'model';
  text: string;
  mode: TaskMode;
  sources?: CitationSource[];
  isError?: boolean;
  createdAt: number;
}

export interface SearchResultState {
  query: string;
  loading: boolean;
  summary: string;
  sources: CitationSource[];
  error: string | null;
}

export interface SuggestionItem {
  id: string;
  label: string;
  meta?: string;
  target: string;
  kind: 'navigate' | 'search' | 'ai' | 'bookmark' | 'history' | 'tab';
}

export type DrawerView = 'none' | 'downloads' | 'history' | 'bookmarks';
