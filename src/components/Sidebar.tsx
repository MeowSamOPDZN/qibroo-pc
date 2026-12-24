import { useEffect, useRef, useState } from 'react';
import {
  BookmarkPlus,
  ChevronRight,
  Download,
  Folder,
  FolderOpen,
  FolderPlus,
  PanelLeftClose,
  Plus,
  X,
} from 'lucide-react';
import type { BrowserSpace, BrowserTab } from '../types';
import { isNewTabUrl } from '../utils/browserEngine';
import { PinnedSiteIcon, TabFavicon } from './SiteIcons';

interface SidebarProps {
  spaces: BrowserSpace[];
  activeSpaceIndex: number;
  tabs: BrowserTab[];
  activeTabId: string;
  isOpen: boolean;
  isDarkChrome: boolean;
  onSelectSpace: (index: number) => void;
  onOpenPinned: (url: string, title: string) => void;
  onToggleFolder: (spaceId: string, folderId: string) => void;
  onOpenFolderLink: (url: string, title: string) => void;
  onCreateNewTab: () => void;
  onSelectTab: (tabId: string) => void;
  onCloseTab: (tabId: string) => void;
  onOpenDownloads: () => void;
  onAddFolder: (spaceId: string, name: string) => void;
  onBookmarkActive: () => void;
  onCloseMobile: () => void;
  downloadsCount: number;
}

export function Sidebar({
  spaces,
  activeSpaceIndex,
  tabs,
  activeTabId,
  isOpen,
  isDarkChrome,
  onSelectSpace,
  onOpenPinned,
  onToggleFolder,
  onOpenFolderLink,
  onCreateNewTab,
  onSelectTab,
  onCloseTab,
  onOpenDownloads,
  onAddFolder,
  onBookmarkActive,
  onCloseMobile,
  downloadsCount,
}: SidebarProps) {
  const [plusMenuOpen, setPlusMenuOpen] = useState(false);
  const [addingFolder, setAddingFolder] = useState(false);
  const [folderDraft, setFolderDraft] = useState('');
  const menuRef = useRef<HTMLDivElement | null>(null);
  const folderInputRef = useRef<HTMLInputElement | null>(null);

  const activeSpace = spaces[activeSpaceIndex] ?? spaces[0];
  const spaceTabs = tabs.filter((t) => t.spaceId === activeSpace.id);
  const openNonNewTabs = spaceTabs.filter((t) => !isNewTabUrl(t.url));
  const activeTabObj = spaceTabs.find((t) => t.id === activeTabId);
  const isNewTabActive = Boolean(activeTabObj && isNewTabUrl(activeTabObj.url));

  useEffect(() => {
    if (!plusMenuOpen) return;
    const handleOutside = (e: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) {
        setPlusMenuOpen(false);
      }
    };
    window.addEventListener('mousedown', handleOutside);
    return () => window.removeEventListener('mousedown', handleOutside);
  }, [plusMenuOpen]);

  useEffect(() => {
    if (addingFolder) {
      folderInputRef.current?.focus();
    }
  }, [addingFolder]);

  const submitNewFolder = () => {
    const clean = folderDraft.trim();
    if (clean) {
      onAddFolder(activeSpace.id, clean);
    }
    setFolderDraft('');
    setAddingFolder(false);
  };

  return (
    <div
      className={`shrink-0 h-full overflow-hidden transition-[width,opacity] duration-250 ease-[cubic-bezier(0.16,1,0.3,1)] ${
        isOpen ? 'w-[240px] opacity-100' : 'w-0 opacity-0 pointer-events-none'
      }`}
      aria-hidden={!isOpen}
    >
      <aside
        aria-label="Browser sidebar"
        className="qibroo-sidebar-surface qibroo-chrome-transition w-[240px] h-full flex flex-col select-none z-30"
      >
        {/* Top bar of sidebar with collapse toggle right at the top */}
        <div className="qibroo-drag-region h-[52px] shrink-0 px-3.5 flex items-center justify-between">
          <span className="text-[12px] font-medium text-[var(--qibroo-muted)] qibroo-chrome-transition tracking-[-0.01em]">
            Qibroo
          </span>
          <button
            type="button"
            onClick={onCloseMobile}
            aria-label="Collapse sidebar"
            aria-expanded={isOpen}
            title="Collapse sidebar (Ctrl+B)"
            className="qibroo-no-drag qibroo-chrome-btn p-1.5 rounded-[8px] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/35 cursor-pointer"
          >
            <PanelLeftClose className="w-4 h-4" />
          </button>
        </div>

        {/* Top 3 pinned site tiles */}
        <div className="px-3.5 pt-0.5 pb-2">
          <div className="grid grid-cols-3 gap-2">
            {activeSpace.pinned.map((site) => (
              <button
                key={site.id}
                type="button"
                onClick={() => onOpenPinned(site.url, site.title)}
                title={site.title}
                aria-label={`Open pinned site ${site.title}`}
                className="h-[44px] rounded-[13px] flex items-center justify-center transition-all duration-200 hover:-translate-y-[1px] hover:shadow-sm active:translate-y-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/40 cursor-pointer"
                style={{
                  backgroundColor: isDarkChrome ? 'rgba(255, 255, 255, 0.09)' : site.tint,
                }}
              >
                <PinnedSiteIcon
                  iconKey={site.iconKey}
                  color={isDarkChrome ? '#f3f4f8' : site.accent}
                />
              </button>
            ))}
          </div>
        </div>

        {/* Space heading, folders, + New Tab, and open tabs */}
        <div className="flex-1 overflow-y-auto qibroo-scroll px-3 pt-2.5 pb-4 flex flex-col">
          <div className="flex items-center justify-between px-1.5 mb-2">
            <h2 className="text-[14px] font-semibold tracking-[-0.01em] text-[var(--qibroo-ink)] qibroo-chrome-transition">
              {activeSpace.name}
            </h2>
          </div>

          {/* Folder rows */}
          <nav aria-label={`${activeSpace.name} folders`} className="space-y-0.5 mb-3">
            {activeSpace.folders.map((folder) => (
              <div key={folder.id}>
                <button
                  type="button"
                  onClick={() => onToggleFolder(activeSpace.id, folder.id)}
                  aria-expanded={folder.expanded}
                  className="w-full flex items-center gap-2.5 px-2 py-2 rounded-[10px] text-[13px] font-medium text-[var(--qibroo-ink-soft)] hover:text-[var(--qibroo-ink)] hover:bg-[var(--qibroo-surface-hover)] transition-colors duration-150 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/30 cursor-pointer"
                >
                  {folder.expanded ? (
                    <FolderOpen className="w-[15px] h-[15px] text-[var(--qibroo-muted)] shrink-0" />
                  ) : (
                    <Folder className="w-[15px] h-[15px] text-[var(--qibroo-muted)] shrink-0" />
                  )}
                  <span className="truncate flex-1 text-left">{folder.name}</span>
                  <ChevronRight
                    className={`w-3.5 h-3.5 text-[var(--qibroo-muted)] transition-transform duration-150 ${
                      folder.expanded ? 'rotate-90' : ''
                    }`}
                  />
                </button>

                {folder.expanded && (
                  <div className="pl-5 pr-1 pb-1 space-y-0.5">
                    {folder.items.map((link) => (
                      <button
                        key={link.id}
                        type="button"
                        onClick={() => onOpenFolderLink(link.url, link.title)}
                        className="w-full flex items-center gap-2 px-2 py-1.5 rounded-[8px] text-[12.5px] text-[var(--qibroo-ink-soft)] hover:text-[var(--qibroo-ink)] hover:bg-[var(--qibroo-surface-hover)] transition-colors cursor-pointer"
                      >
                        <TabFavicon url={link.url} />
                        <span className="truncate text-left">{link.title}</span>
                      </button>
                    ))}
                    {folder.items.length === 0 && (
                      <p className="px-2 py-1 text-[12px] text-[var(--qibroo-muted)]">
                        Empty folder
                      </p>
                    )}
                  </div>
                )}
              </div>
            ))}

            {addingFolder && (
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  submitNewFolder();
                }}
                className="px-1.5 pt-1"
              >
                <input
                  ref={folderInputRef}
                  type="text"
                  value={folderDraft}
                  onChange={(e) => setFolderDraft(e.target.value)}
                  onBlur={submitNewFolder}
                  onKeyDown={(e) => {
                    if (e.key === 'Escape') {
                      setFolderDraft('');
                      setAddingFolder(false);
                    }
                  }}
                  placeholder="Folder name..."
                  aria-label="New folder name"
                  className="w-full px-2.5 py-1.5 text-[12.5px] bg-white rounded-[8px] border border-[#7c3aed]/35 text-[#1a1a2e] placeholder:text-[#8a8aa3] focus:outline-none focus:ring-2 focus:ring-[#7c3aed]/20"
                />
              </form>
            )}
          </nav>

          <div className="h-px bg-[var(--qibroo-divider)] qibroo-chrome-transition mx-1.5 mb-3" />

          {/* Highlighted + New Tab row */}
          <button
            type="button"
            onClick={onCreateNewTab}
            className={`w-full flex items-center gap-2.5 px-3 py-2.5 rounded-[12px] text-[13px] font-medium qibroo-chrome-transition mb-2 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/40 cursor-pointer ${
              isNewTabActive
                ? 'bg-[var(--qibroo-surface-active)] text-[var(--qibroo-ink)] qibroo-soft-shadow'
                : 'bg-[var(--qibroo-surface)] text-[var(--qibroo-ink-soft)] hover:bg-[var(--qibroo-surface-active)] hover:text-[var(--qibroo-ink)]'
            }`}
          >
            <Plus className="w-4 h-4 shrink-0" />
            <span className="truncate whitespace-nowrap">New Tab</span>
          </button>

          {/* Open tab list */}
          <div role="tablist" aria-label="Open tabs" className="space-y-0.5">
            {openNonNewTabs.map((tab) => {
              const isActive = tab.id === activeTabId;
              return (
                <div
                  key={tab.id}
                  className={`group flex items-center rounded-[10px] qibroo-chrome-transition ${
                    isActive
                      ? 'bg-[var(--qibroo-surface-active)] text-[var(--qibroo-ink)] qibroo-soft-shadow'
                      : 'text-[var(--qibroo-ink-soft)] hover:bg-[var(--qibroo-surface-hover)] hover:text-[var(--qibroo-ink)]'
                  }`}
                >
                  <button
                    type="button"
                    role="tab"
                    aria-selected={isActive}
                    onClick={() => onSelectTab(tab.id)}
                    className="flex-1 min-w-0 flex items-center gap-2.5 pl-2.5 pr-1 py-2 text-[13px] font-medium text-left focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/35 rounded-l-[10px] cursor-pointer"
                  >
                    <TabFavicon url={tab.url} />
                    <span className="truncate">{tab.title}</span>
                  </button>
                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      onCloseTab(tab.id);
                    }}
                    aria-label={`Close ${tab.title}`}
                    className="mr-1.5 p-1 rounded-[6px] text-[var(--qibroo-muted)] opacity-0 group-hover:opacity-100 focus-visible:opacity-100 hover:bg-[var(--qibroo-surface-hover)] hover:text-[var(--qibroo-ink)] transition-all cursor-pointer"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                </div>
              );
            })}
          </div>
        </div>

        {/* Bottom footer bar: download left, space switcher dots center, plus menu right */}
        <div className="relative px-3.5 py-2.5 flex items-center justify-between border-t border-[var(--qibroo-divider)] qibroo-chrome-transition">
          <button
            type="button"
            onClick={onOpenDownloads}
            aria-label={downloadsCount > 0 ? `Downloads (${downloadsCount})` : 'Downloads'}
            title="Downloads"
            className="qibroo-chrome-btn p-2 rounded-[9px] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/35 cursor-pointer relative"
          >
            <Download className="w-4 h-4" />
            {downloadsCount > 0 && (
              <span className="absolute top-1.5 right-1.5 w-1.5 h-1.5 rounded-full bg-[var(--qibroo-accent)]" />
            )}
          </button>

          {/* Pager dots switch between Space workspaces */}
          <div className="flex items-center gap-1.5" role="group" aria-label="Switch space">
            {spaces.map((space, idx) => (
              <button
                key={space.id}
                type="button"
                onClick={() => onSelectSpace(idx)}
                aria-label={`Switch to ${space.name}`}
                aria-pressed={idx === activeSpaceIndex}
                title={space.name}
                className={`rounded-full transition-all duration-150 cursor-pointer ${
                  idx === activeSpaceIndex
                    ? 'w-2 h-2 bg-[var(--qibroo-ink-soft)]'
                    : 'w-1.5 h-1.5 bg-[var(--qibroo-muted)]/50 hover:bg-[var(--qibroo-muted)]'
                }`}
              />
            ))}
          </div>

          <div ref={menuRef} className="relative">
            <button
              type="button"
              onClick={() => setPlusMenuOpen((prev) => !prev)}
              aria-label="Add tab or folder"
              aria-expanded={plusMenuOpen}
              title="Add"
              className="qibroo-chrome-btn p-2 rounded-[9px] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#7c3aed]/35 cursor-pointer"
            >
              <Plus className="w-4 h-4" />
            </button>

            {plusMenuOpen && (
              <div className="absolute right-0 bottom-11 w-44 rounded-[12px] bg-white border border-[#e7e1f3] qibroo-pill-shadow p-1.5 z-50">
                <button
                  type="button"
                  onClick={() => {
                    setPlusMenuOpen(false);
                    onCreateNewTab();
                  }}
                  className="w-full flex items-center gap-2 px-2.5 py-2 rounded-[8px] text-[13px] text-[#1a1a2e] hover:bg-[#f4f1fa] cursor-pointer"
                >
                  <Plus className="w-3.5 h-3.5 text-[#7c3aed]" />
                  <span>New Tab</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setPlusMenuOpen(false);
                    setAddingFolder(true);
                  }}
                  className="w-full flex items-center gap-2 px-2.5 py-2 rounded-[8px] text-[13px] text-[#1a1a2e] hover:bg-[#f4f1fa] cursor-pointer"
                >
                  <FolderPlus className="w-3.5 h-3.5 text-[#7c3aed]" />
                  <span>New Folder</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setPlusMenuOpen(false);
                    onBookmarkActive();
                  }}
                  className="w-full flex items-center gap-2 px-2.5 py-2 rounded-[8px] text-[13px] text-[#1a1a2e] hover:bg-[#f4f1fa] cursor-pointer"
                >
                  <BookmarkPlus className="w-3.5 h-3.5 text-[#7c3aed]" />
                  <span>Bookmark Page</span>
                </button>
              </div>
            )}
          </div>
        </div>
      </aside>
    </div>
  );
}
