import type { ReactNode } from 'react';

function isSafeLink(url: string): boolean {
  try {
    const parsed = new URL(url);
    return parsed.protocol === 'https:' || parsed.protocol === 'http:';
  } catch {
    return false;
  }
}

function renderInline(text: string, onOpenLink?: (url: string) => void): ReactNode[] {
  // Tokenize **bold**, `code`, and [label](url) safely without raw HTML injection
  const pattern = /(\*\*[^*]+\*\*|`[^`]+`|\[[^\]]+\]\(https?:\/\/[^)\s]+\))/g;
  const parts = text.split(pattern);

  return parts.map((part, idx) => {
    if (part.startsWith('**') && part.endsWith('**') && part.length > 4) {
      return (
        <strong key={idx} className="font-semibold text-[#1a1a2e]">
          {part.slice(2, -2)}
        </strong>
      );
    }
    if (part.startsWith('`') && part.endsWith('`') && part.length > 2) {
      return (
        <code
          key={idx}
          className="font-mono text-[12px] px-1.5 py-0.5 rounded bg-[#f4f1fa] text-[#5b21b6]"
        >
          {part.slice(1, -1)}
        </code>
      );
    }
    const linkMatch = part.match(/^\[([^\]]+)\]\((https?:\/\/[^)\s]+)\)$/);
    if (linkMatch && isSafeLink(linkMatch[2])) {
      const [, label, href] = linkMatch;
      if (onOpenLink) {
        return (
          <button
            key={idx}
            type="button"
            onClick={() => onOpenLink(href)}
            className="text-[#7c3aed] underline underline-offset-2 decoration-[#7c3aed]/40 hover:decoration-[#7c3aed] cursor-pointer"
          >
            {label}
          </button>
        );
      }
      return (
        <a
          key={idx}
          href={href}
          target="_blank"
          rel="noopener noreferrer"
          className="text-[#7c3aed] underline underline-offset-2 decoration-[#7c3aed]/40 hover:decoration-[#7c3aed]"
        >
          {label}
        </a>
      );
    }
    return <span key={idx}>{part}</span>;
  });
}

export function SafeMarkdown({
  text,
  onOpenLink,
}: {
  text: string;
  onOpenLink?: (url: string) => void;
}) {
  const lines = text.split(/\r?\n/);
  const blocks: ReactNode[] = [];
  let listItems: string[] = [];
  let orderedItems: string[] = [];

  const flushLists = (keyPrefix: string) => {
    if (listItems.length > 0) {
      blocks.push(
        <ul key={`${keyPrefix}-ul`} className="list-disc pl-5 space-y-1.5 my-2 text-[13.5px] leading-relaxed text-[#2d2b42]">
          {listItems.map((item, i) => (
            <li key={i}>{renderInline(item, onOpenLink)}</li>
          ))}
        </ul>,
      );
      listItems = [];
    }
    if (orderedItems.length > 0) {
      blocks.push(
        <ol key={`${keyPrefix}-ol`} className="list-decimal pl-5 space-y-1.5 my-2 text-[13.5px] leading-relaxed text-[#2d2b42]">
          {orderedItems.map((item, i) => (
            <li key={i}>{renderInline(item, onOpenLink)}</li>
          ))}
        </ol>,
      );
      orderedItems = [];
    }
  };

  lines.forEach((rawLine, index) => {
    const line = rawLine.trim();
    if (!line) {
      flushLists(`b-${index}`);
      return;
    }

    const bulletMatch = line.match(/^[-*•]\s+(.+)/);
    if (bulletMatch) {
      if (orderedItems.length > 0) flushLists(`b-${index}`);
      listItems.push(bulletMatch[1]);
      return;
    }

    const numMatch = line.match(/^\d+\.\s+(.+)/);
    if (numMatch) {
      if (listItems.length > 0) flushLists(`b-${index}`);
      orderedItems.push(numMatch[1]);
      return;
    }

    flushLists(`b-${index}`);

    const headingMatch = line.match(/^#{1,3}\s+(.+)/);
    if (headingMatch) {
      blocks.push(
        <h4 key={`h-${index}`} className="font-semibold text-[14px] text-[#1a1a2e] mt-3 mb-1">
          {renderInline(headingMatch[1], onOpenLink)}
        </h4>,
      );
      return;
    }

    blocks.push(
      <p key={`p-${index}`} className="text-[13.5px] leading-relaxed text-[#2d2b42] my-1.5">
        {renderInline(line, onOpenLink)}
      </p>,
    );
  });

  flushLists('end');

  return <div className="space-y-0.5">{blocks}</div>;
}
