import { useEffect, useRef, useState } from 'react';
import {
  AlertCircle,
  Download,
  ExternalLink,
  Send,
  Sparkles,
  Trash2,
  X,
} from 'lucide-react';
import type { ChatMessage, TaskMode } from '../types';
import { extractDomainLabel, isNewTabUrl, isSearchUrl } from '../utils/browserEngine';
import { SafeMarkdown } from '../utils/safeMarkdown';

interface AskAiPanelProps {
  isOpen: boolean;
  mode: TaskMode;
  messages: ChatMessage[];
  loading: boolean;
  activeUrl: string;
  activeTitle: string;
  draftPrompt: string;
  onDraftChange: (value: string) => void;
  onModeChange: (mode: TaskMode) => void;
  onSend: (prompt: string, includePage: boolean) => void;
  onClear: () => void;
  onClose: () => void;
  onOpenUrl: (url: string) => void;
  onSaveMarkdown: (title: string, content: string) => void;
}

const MODES: Array<{ id: TaskMode; label: string }> = [
  { id: 'general', label: 'Chat' },
  { id: 'action', label: 'Action' },
  { id: 'report', label: 'Report' },
  { id: 'webpage', label: 'Webpage' },
  { id: 'image', label: 'Image' },
];

export function AskAiPanel({
  isOpen,
  mode,
  messages,
  loading,
  activeUrl,
  activeTitle,
  draftPrompt,
  onDraftChange,
  onModeChange,
  onSend,
  onClear,
  onClose,
  onOpenUrl,
  onSaveMarkdown,
}: AskAiPanelProps) {
  const [includePage, setIncludePage] = useState(true);
  const endRef = useRef<HTMLDivElement | null>(null);
  const inputRef = useRef<HTMLTextAreaElement | null>(null);

  const hasWebPage = !isNewTabUrl(activeUrl) && !isSearchUrl(activeUrl);

  useEffect(() => {
    if (isOpen) {
      inputRef.current?.focus();
    }
  }, [isOpen]);

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages.length, loading]);

  if (!isOpen) return null;

  const submit = () => {
    const clean = draftPrompt.trim();
    if (!clean || loading) return;
    onSend(clean, hasWebPage && includePage);
  };

  return (
    <aside
      aria-label="Ask AI panel"
      className="qibroo-panel-enter w-full sm:w-[380px] shrink-0 h-full ml-0 sm:ml-2 rounded-[14px] overflow-hidden bg-white shadow-[0_1px_2px_rgba(26,26,46,0.06)] ring-1 ring-[#e6e0f2] flex flex-col z-30"
    >
      <div className="px-4 py-3 border-b border-[#eee9f7] flex items-center justify-between">
        <div className="flex items-center gap-2">
          <Sparkles className="w-4 h-4 text-[#7c3aed]" />
          <h2 className="text-[14px] font-semibold text-[#1a1a2e]">Ask AI</h2>
        </div>
        <div className="flex items-center gap-1">
          {messages.length > 0 && (
            <button
              type="button"
              onClick={onClear}
              aria-label="Clear conversation"
              title="Clear chat"
              className="p-1.5 rounded-[8px] text-[#8a8aa3] hover:text-[#1a1a2e] hover:bg-[#f4f1fa] cursor-pointer"
            >
              <Trash2 className="w-3.5 h-3.5" />
            </button>
          )}
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Ask AI panel"
            className="p-1.5 rounded-[8px] text-[#8a8aa3] hover:text-[#1a1a2e] hover:bg-[#f4f1fa] cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      </div>

      {/* Mode switcher */}
      <div className="px-3.5 py-2 border-b border-[#f0ecf7] flex items-center gap-1 overflow-x-auto">
        {MODES.map((m) => (
          <button
            key={m.id}
            type="button"
            onClick={() => onModeChange(m.id)}
            className={`px-2.5 py-1 rounded-[8px] text-[12px] font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
              mode === m.id
                ? 'bg-[#f4f1fa] text-[#6d28d9]'
                : 'text-[#6d6988] hover:text-[#1a1a2e] hover:bg-[#f9f7fc]'
            }`}
          >
            {m.label}
          </button>
        ))}
      </div>

      {mode === 'image' && (
        <div className="mx-3.5 mt-3 px-3 py-2 rounded-[10px] bg-[#f7f4fc] border border-[#e7dff6] text-[12px] text-[#5c5178] leading-snug">
          Direct raster image generation isn&apos;t enabled on this server config. Qibroo will craft a detailed visual brief and ready-to-use prompt instead.
        </div>
      )}

      {/* Messages area */}
      <div className="flex-1 overflow-y-auto qibroo-scroll px-4 py-4 space-y-4">
        {messages.length === 0 && !loading && (
          <div className="pt-8 text-center space-y-2">
            <p className="text-[14px] font-medium text-[#1a1a2e]">How can Qibroo AI help?</p>
            <p className="text-[12.5px] leading-relaxed text-[#8a8aa3] max-w-[270px] mx-auto">
              Powered by Qibroo&apos;s server-side proxy. Only your question and optional page title or selected text are sent.
            </p>
          </div>
        )}

        {messages.map((msg) => (
          <div
            key={msg.id}
            className={msg.role === 'user' ? 'flex justify-end' : 'flex flex-col items-start'}
          >
            {msg.role === 'user' ? (
              <div className="max-w-[85%] px-3.5 py-2.5 rounded-[16px] rounded-br-[4px] bg-[#f4f1fa] text-[#1a1a2e] text-[13.5px] leading-relaxed">
                {msg.text}
              </div>
            ) : msg.isError ? (
              <div className="w-full p-3 rounded-[12px] bg-[#fdf4f6] border border-[#f5d5dc] flex items-start gap-2 text-[12.5px] text-rose-700">
                <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
                <span>{msg.text}</span>
              </div>
            ) : (
              <div className="w-full space-y-2">
                <SafeMarkdown text={msg.text} onOpenLink={onOpenUrl} />

                {msg.sources && msg.sources.length > 0 && (
                  <div className="pt-1 flex flex-wrap gap-1.5">
                    {msg.sources.slice(0, 4).map((src) => (
                      <a
                        key={src.url}
                        href={src.url}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex items-center gap-1 px-2 py-1 rounded-[7px] bg-[#f7f4fc] text-[11.5px] text-[#5b21b6] hover:bg-[#ece4fa] max-w-full truncate"
                      >
                        <span className="truncate">{src.title}</span>
                        <ExternalLink className="w-2.5 h-2.5 shrink-0" />
                      </a>
                    ))}
                  </div>
                )}

                <button
                  type="button"
                  onClick={() => onSaveMarkdown(`qibroo-${msg.mode}-note.md`, msg.text)}
                  className="inline-flex items-center gap-1 text-[11.5px] text-[#8a8aa3] hover:text-[#1a1a2e] pt-0.5 cursor-pointer"
                >
                  <Download className="w-3 h-3" />
                  <span>Save note</span>
                </button>
              </div>
            )}
          </div>
        ))}

        {loading && (
          <div className="space-y-2 py-1" aria-busy="true">
            <p className="text-[12px] text-[#8a8aa3]">Thinking...</p>
            <div className="h-3.5 w-4/5 rounded bg-[#f4f1fa] animate-pulse" />
            <div className="h-3.5 w-3/5 rounded bg-[#f4f1fa] animate-pulse" />
          </div>
        )}
        <div ref={endRef} />
      </div>

      {/* Composer */}
      <div className="p-3 border-t border-[#eee9f7] bg-white">
        {hasWebPage && (
          <label className="flex items-center gap-2 px-1 pb-2 text-[12px] text-[#6d6988] cursor-pointer">
            <input
              type="checkbox"
              checked={includePage}
              onChange={(e) => setIncludePage(e.target.checked)}
              className="accent-[#7c3aed]"
            />
            <span className="truncate">
              Share title &amp; selection: {activeTitle || extractDomainLabel(activeUrl)}
            </span>
          </label>
        )}

        <div className="flex items-end gap-2 p-2 rounded-[16px] bg-[#f6f3fb] border border-[#eae4f5] focus-within:bg-white focus-within:border-[#7c3aed]/35 transition-colors">
          <textarea
            ref={inputRef}
            rows={2}
            value={draftPrompt}
            onChange={(e) => onDraftChange(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Enter' && !e.shiftKey) {
                e.preventDefault();
                submit();
              }
            }}
            placeholder={mode === 'image' ? 'Describe the visual concept...' : 'Ask Qibroo AI...'}
            aria-label="Ask AI message"
            className="flex-1 resize-none bg-transparent text-[13.5px] text-[#1a1a2e] placeholder:text-[#8a8aa3] focus:outline-none px-1.5 py-0.5 max-h-28"
          />
          <button
            type="button"
            onClick={submit}
            disabled={!draftPrompt.trim() || loading}
            aria-label="Send message"
            className="w-8 h-8 rounded-full bg-[#7c3aed] hover:bg-[#6d28d9] disabled:bg-[#d8d1e8] text-white flex items-center justify-center shrink-0 transition-colors cursor-pointer disabled:cursor-default"
          >
            <Send className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>
    </aside>
  );
}
