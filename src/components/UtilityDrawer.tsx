import { Bookmark, Download, History, Trash2, X } from 'lucide-react';
import type { BookmarkItem, DownloadRecord, DrawerView, VisitRecord } from '../types';
import { extractDomainLabel } from '../utils/browserEngine';

interface UtilityDrawerProps {
  view: DrawerView;
  bookmarks: BookmarkItem[];
  history: VisitRecord[];
  downloads: DownloadRecord[];
  onClose: () => void;
  onChangeView: (view: DrawerView) => void;
  onOpenUrl: (url: string) => void;
  onRemoveBookmark: (id: string) => void;
  onClearHistory: () => void;
}

export function UtilityDrawer({
  view,
  bookmarks,
  history,
  downloads,
  onClose,
  onChangeView,
  onOpenUrl,
  onRemoveBookmark,
  onClearHistory,
}: UtilityDrawerProps) {
  if (view === 'none') return null;

  return (
    <div className="fixed inset-0 z-50 flex">
      <div
        aria-hidden="true"
        onClick={onClose}
        className="flex-1 bg-[#1a1a2e]/15 backdrop-blur-[2px]"
      />
      <aside
        aria-label={view}
        className="qibroo-panel-enter w-full max-w-[360px] h-full bg-white border-l border-[#e7e1f3] shadow-xl flex flex-col"
      >
        <div className="px-4 py-3 border-b border-[#eee9f7] flex items-center justify-between">
          <div className="flex items-center gap-1.5">
            {(['bookmarks', 'history', 'downloads'] as const).map((tab) => (
              <button
                key={tab}
                type="button"
                onClick={() => onChangeView(tab)}
                className={`inline-flex items-center gap-1.5 px-2.5 py-1.5 rounded-[8px] text-[12.5px] font-medium capitalize transition-colors cursor-pointer ${
                  view === tab
                    ? 'bg-[#f4f1fa] text-[#6d28d9]'
                    : 'text-[#6d6988] hover:text-[#1a1a2e]'
                }`}
              >
                {tab === 'bookmarks' && <Bookmark className="w-3.5 h-3.5" />}
                {tab === 'history' && <History className="w-3.5 h-3.5" />}
                {tab === 'downloads' && <Download className="w-3.5 h-3.5" />}
                <span>{tab}</span>
              </button>
            ))}
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close drawer"
            className="p-1.5 rounded-[8px] text-[#8a8aa3] hover:text-[#1a1a2e] hover:bg-[#f4f1fa] cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto qibroo-scroll p-3">
          {view === 'bookmarks' && (
            <div className="space-y-1">
              {bookmarks.length === 0 ? (
                <p className="p-4 text-[13px] text-[#8a8aa3] text-center">
                  No bookmarks yet. Click the star icon in the address bar to save a page.
                </p>
              ) : (
                bookmarks.map((bm) => (
                  <div
                    key={bm.id}
                    className="group flex items-center gap-2 px-3 py-2 rounded-[10px] hover:bg-[#f6f3fb]"
                  >
                    <button
                      type="button"
                      onClick={() => {
                        onOpenUrl(bm.url);
                        onClose();
                      }}
                      className="flex-1 min-w-0 text-left cursor-pointer"
                    >
                      <p className="text-[13px] font-medium text-[#1a1a2e] truncate">{bm.title}</p>
                      <p className="text-[11.5px] text-[#8a8aa3] font-mono truncate">
                        {extractDomainLabel(bm.url)}
                      </p>
                    </button>
                    <button
                      type="button"
                      onClick={() => onRemoveBookmark(bm.id)}
                      aria-label={`Remove bookmark ${bm.title}`}
                      className="p-1.5 rounded-[6px] text-[#8a8aa3] hover:text-rose-600 cursor-pointer"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                ))
              )}
            </div>
          )}

          {view === 'history' && (
            <div className="space-y-1">
              {history.length > 0 && (
                <div className="flex justify-end px-2 pb-1">
                  <button
                    type="button"
                    onClick={onClearHistory}
                    className="text-[12px] text-[#8a8aa3] hover:text-rose-600 cursor-pointer"
                  >
                    Clear history
                  </button>
                </div>
              )}
              {history.length === 0 ? (
                <p className="p-4 text-[13px] text-[#8a8aa3] text-center">
                  Pages and searches you visit will appear here.
                </p>
              ) : (
                history.map((item) => (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => {
                      onOpenUrl(item.url);
                      onClose();
                    }}
                    className="w-full px-3 py-2 rounded-[10px] hover:bg-[#f6f3fb] text-left cursor-pointer"
                  >
                    <p className="text-[13px] font-medium text-[#1a1a2e] truncate">{item.title}</p>
                    <div className="flex items-center justify-between gap-2 text-[11.5px] text-[#8a8aa3] mt-0.5">
                      <span className="truncate font-mono">{extractDomainLabel(item.url)}</span>
                      <span className="shrink-0 tabular-nums">
                        {new Date(item.visitedAt).toLocaleTimeString([], {
                          hour: '2-digit',
                          minute: '2-digit',
                        })}
                      </span>
                    </div>
                  </button>
                ))
              )}
            </div>
          )}

          {view === 'downloads' && (
            <div className="space-y-2">
              {downloads.length === 0 ? (
                <div className="p-5 text-center space-y-2">
                  <p className="text-[13px] font-medium text-[#1a1a2e]">No downloads yet</p>
                  <p className="text-[12.5px] leading-relaxed text-[#8a8aa3]">
                    Files saved from Ask AI notes appear here. Browser-level downloads from external websites are handled by your host browser.
                  </p>
                </div>
              ) : (
                downloads.map((dl) => (
                  <div
                    key={dl.id}
                    className="px-3 py-2.5 rounded-[10px] bg-[#f8f6fc] border border-[#ece6f6]"
                  >
                    <p className="text-[13px] font-medium text-[#1a1a2e] truncate">{dl.filename}</p>
                    <p className="text-[11.5px] text-[#8a8aa3] mt-0.5 tabular-nums">
                      {dl.sizeLabel} · {new Date(dl.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                    </p>
                  </div>
                ))
              )}
            </div>
          )}
        </div>
      </aside>
    </div>
  );
}
