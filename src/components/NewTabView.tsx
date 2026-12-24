import { useEffect, useRef, useState } from 'react';
import {
  Activity,
  ArrowRight,
  FileText,
  Globe,
  Image as ImageIcon,
  Mic,
  Plus,
  Search,
  Sparkles,
  Zap,
} from 'lucide-react';
import type { SuggestionItem, TaskMode } from '../types';
import { TASK_CHIPS } from '../data/seed';
import { QibrooMark } from './SiteIcons';

interface NewTabViewProps {
  suggestions: SuggestionItem[];
  onQueryChange: (q: string) => void;
  onNavigate: (raw: string) => void;
  onOpenAiTask: (mode: TaskMode, prompt?: string) => void;
  onVoiceInput: (onResult: (transcript: string) => void) => void;
  isListening: boolean;
}

function TaskChipIcon({ id }: { id: 'action' | 'report' | 'webpage' | 'image' }) {
  switch (id) {
    case 'action':
      return <Activity className="w-3.5 h-3.5 text-[#5b5675]" />;
    case 'report':
      return <FileText className="w-3.5 h-3.5 text-[#5b5675]" />;
    case 'webpage':
      return <Globe className="w-3.5 h-3.5 text-[#5b5675]" />;
    case 'image':
      return <ImageIcon className="w-3.5 h-3.5 text-[#5b5675]" />;
  }
}

export function NewTabView({
  suggestions,
  onQueryChange,
  onNavigate,
  onOpenAiTask,
  onVoiceInput,
  isListening,
}: NewTabViewProps) {
  const [query, setQuery] = useState('');
  const [focused, setFocused] = useState(false);
  const [activeIdx, setActiveIdx] = useState(-1);
  const [plusOpen, setPlusOpen] = useState(false);
  const [selectedMode, setSelectedMode] = useState<TaskMode>('general');

  const inputRef = useRef<HTMLInputElement | null>(null);
  const boxRef = useRef<HTMLDivElement | null>(null);

  const showDropdown = query.trim().length > 0 && suggestions.length > 0;
  const hasQuery = query.trim().length > 0;

  useEffect(() => {
    const handleOutside = (e: MouseEvent) => {
      if (boxRef.current && !boxRef.current.contains(e.target as Node)) {
        setPlusOpen(false);
        setFocused(false);
        setActiveIdx(-1);
      }
    };
    window.addEventListener('mousedown', handleOutside);
    return () => window.removeEventListener('mousedown', handleOutside);
  }, []);

  const submitQuery = (raw: string, kind?: SuggestionItem['kind']) => {
    const trimmed = raw.trim();
    if (!trimmed) return;
    setQuery('');
    onQueryChange('');
    setActiveIdx(-1);
    setFocused(false);
    if (kind === 'ai' || selectedMode !== 'general') {
      const mode = selectedMode !== 'general' ? selectedMode : 'general';
      setSelectedMode('general');
      onOpenAiTask(mode, trimmed);
    } else {
      onNavigate(trimmed);
    }
  };

  const activeChipDef = TASK_CHIPS.find((c) => c.id === selectedMode);

  return (
    <section
      aria-label="New Tab"
      className="qibroo-newtab-glow relative w-full h-full flex flex-col items-center justify-center px-6 pb-20 overflow-y-auto"
    >
      {/* Center brand mark + pill prompt input + task chips */}
      <div className="w-full max-w-[540px] flex flex-col items-center -mt-6">
        <div className="mb-10 flex items-center justify-center">
          <QibrooMark className="w-12 h-12" subtle />
        </div>

        {/* Single morphing white card for pill input and attached suggestions dropdown */}
        <div ref={boxRef} className="relative w-full">
          <div
            className={`w-full bg-white/95 backdrop-blur-md transition-shadow duration-150 ${
              showDropdown
                ? 'rounded-[18px] border border-[#e5dff2] qibroo-pill-shadow'
                : 'rounded-[27px] border border-[#ebe6f4] qibroo-pill-shadow'
            } ${focused && !showDropdown ? 'border-[#7c3aed]/35' : ''}`}
          >
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (activeIdx >= 0 && suggestions[activeIdx]) {
                  const chosen = suggestions[activeIdx];
                  submitQuery(chosen.target, chosen.kind);
                } else {
                  submitQuery(query);
                }
              }}
              className="flex items-center gap-2 h-[54px] px-3"
            >
              <div className="relative shrink-0">
                <button
                  type="button"
                  onClick={() => setPlusOpen((v) => !v)}
                  aria-label="Choose task mode"
                  aria-expanded={plusOpen}
                  title="Quick task mode"
                  className="w-8 h-8 rounded-full flex items-center justify-center text-[#3d3a55] hover:bg-[#f4f1fa] transition-colors cursor-pointer"
                >
                  <Plus className="w-[18px] h-[18px]" />
                </button>

                {plusOpen && (
                  <div className="absolute left-0 top-10 w-48 rounded-[14px] bg-white border border-[#e7e1f3] qibroo-pill-shadow p-1.5 z-40">
                    <button
                      type="button"
                      onClick={() => {
                        setSelectedMode('general');
                        setPlusOpen(false);
                        inputRef.current?.focus();
                      }}
                      className="w-full flex items-center gap-2 px-2.5 py-2 rounded-[8px] text-[13px] text-[#1a1a2e] hover:bg-[#f4f1fa] cursor-pointer"
                    >
                      <Zap className="w-3.5 h-3.5 text-[#7c3aed]" />
                      <span>Standard search</span>
                    </button>
                    {TASK_CHIPS.map((chip) => (
                      <button
                        key={chip.id}
                        type="button"
                        onClick={() => {
                          setSelectedMode(chip.id);
                          setPlusOpen(false);
                          inputRef.current?.focus();
                        }}
                        className="w-full flex items-center gap-2 px-2.5 py-2 rounded-[8px] text-[13px] text-[#1a1a2e] hover:bg-[#f4f1fa] cursor-pointer"
                      >
                        <TaskChipIcon id={chip.id} />
                        <span>Ask AI: {chip.label}</span>
                      </button>
                    ))}
                  </div>
                )}
              </div>

              {selectedMode !== 'general' && (
                <button
                  type="button"
                  onClick={() => setSelectedMode('general')}
                  title="Clear task mode"
                  className="px-2 py-0.5 rounded-full bg-[#f4f1fa] text-[#6d28d9] text-[12px] font-medium whitespace-nowrap shrink-0 hover:bg-[#eae3f8] cursor-pointer"
                >
                  {activeChipDef?.label ?? selectedMode} ×
                </button>
              )}

              <input
                ref={inputRef}
                type="text"
                value={query}
                onFocus={() => setFocused(true)}
                onChange={(e) => {
                  const val = e.target.value;
                  setQuery(val);
                  onQueryChange(val);
                  setActiveIdx(-1);
                }}
                onKeyDown={(e) => {
                  if (!showDropdown) return;
                  if (e.key === 'ArrowDown') {
                    e.preventDefault();
                    setActiveIdx((i) => Math.min(i + 1, suggestions.length - 1));
                  } else if (e.key === 'ArrowUp') {
                    e.preventDefault();
                    setActiveIdx((i) => Math.max(i - 1, -1));
                  } else if (e.key === 'Escape') {
                    setActiveIdx(-1);
                    inputRef.current?.blur();
                  }
                }}
                placeholder={activeChipDef?.placeholder ?? 'Ask anything...'}
                aria-label="Ask anything or search"
                className="flex-1 min-w-0 bg-transparent text-[14.5px] text-[#1a1a2e] placeholder:text-[#8a8aa3] focus:outline-none"
              />

              {hasQuery ? (
                <button
                  type="submit"
                  aria-label="Submit search"
                  className="w-8 h-8 rounded-full bg-[#1a1a2e] hover:bg-[#2d2b45] text-white flex items-center justify-center shrink-0 transition-colors cursor-pointer"
                >
                  <ArrowRight className="w-4 h-4" />
                </button>
              ) : (
                <button
                  type="button"
                  onClick={() =>
                    onVoiceInput((transcript) => {
                      setQuery(transcript);
                      onQueryChange(transcript);
                      inputRef.current?.focus();
                    })
                  }
                  aria-label={isListening ? 'Stop voice input' : 'Speak a query'}
                  title="Voice input"
                  className={`w-8 h-8 rounded-full flex items-center justify-center shrink-0 transition-colors cursor-pointer ${
                    isListening
                      ? 'bg-[#7c3aed]/14 text-[#7c3aed]'
                      : 'text-[#3d3a55] hover:bg-[#f4f1fa]'
                  }`}
                >
                  <Mic className="w-[17px] h-[17px]" />
                </button>
              )}
            </form>

            {showDropdown && (
              <div
                role="listbox"
                aria-label="Search suggestions"
                className="py-1.5 px-1.5 before:block before:h-px before:bg-[#f0ecf7] before:mx-2.5 before:mb-1.5"
              >
                {suggestions.map((item, idx) => (
                  <button
                    key={item.id}
                    type="button"
                    role="option"
                    aria-selected={idx === activeIdx}
                    onMouseDown={(e) => {
                      e.preventDefault();
                      submitQuery(item.target, item.kind);
                    }}
                    onMouseEnter={() => setActiveIdx(idx)}
                    className={`w-full flex items-center gap-2.5 px-3 py-2 rounded-[10px] text-left text-[13.5px] transition-colors cursor-pointer ${
                      idx === activeIdx
                        ? 'bg-[#f4f1fa] text-[#1a1a2e]'
                        : 'text-[#2c2a42] hover:bg-[#f8f6fc]'
                    }`}
                  >
                    {item.kind === 'ai' ? (
                      <Sparkles className="w-4 h-4 text-[#7c3aed] shrink-0" />
                    ) : item.kind === 'search' ? (
                      <Search className="w-4 h-4 text-[#9a96b2] shrink-0" />
                    ) : (
                      <Globe className="w-4 h-4 text-[#9a96b2] shrink-0" />
                    )}
                    <span className="truncate font-medium">{item.label}</span>
                    {item.meta && (
                      <span className="text-[13px] text-[#8a8aa3] shrink-0">- {item.meta}</span>
                    )}
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Try these task row with 4 interactive chips */}
        <div className="mt-5 flex flex-wrap items-center justify-center gap-2">
          <span className="text-[12.5px] text-[#6d6988] mr-1">Try these task:</span>
          {TASK_CHIPS.map((chip) => (
            <button
              key={chip.id}
              type="button"
              onClick={() => {
                if (hasQuery) {
                  submitQuery(query, 'ai');
                } else {
                  onOpenAiTask(chip.id, chip.starterPrompt);
                }
              }}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-[10px] bg-white/85 border border-[#ebe6f4] text-[12.5px] font-medium text-[#2c2a42] hover:bg-white hover:border-[#d5cbe8] hover:shadow-xs transition-all duration-150 whitespace-nowrap shrink-0 cursor-pointer"
            >
              <TaskChipIcon id={chip.id} />
              <span>{chip.label}</span>
            </button>
          ))}
        </div>
      </div>
    </section>
  );
}
