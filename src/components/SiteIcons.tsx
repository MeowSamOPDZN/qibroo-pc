import { Globe, Map as MapIcon, Play, Search } from 'lucide-react';
import type { PinnedSite } from '../types';
import { extractDomainLabel, isNewTabUrl, isSearchUrl } from '../utils/browserEngine';

export function QibrooMark({ className = 'w-10 h-10', subtle = false }: { className?: string; subtle?: boolean }) {
  const stroke = subtle ? '#bfbad1' : '#7c3aed';

  return (
    <svg
      viewBox="0 0 48 48"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
    >
      {/* Clean geometric rounded-aperture mark unique to Qibroo */}
      <rect
        x="9"
        y="9"
        width="30"
        height="30"
        rx="11"
        stroke={stroke}
        strokeWidth="2.8"
        fill={stroke}
        fillOpacity={subtle ? 0.1 : 0.12}
      />
      <path
        d="M24 15.5L27.4 20.6L32.5 24L27.4 27.4L24 32.5L20.6 27.4L15.5 24L20.6 20.6L24 15.5Z"
        stroke={stroke}
        strokeWidth="2.2"
        strokeLinejoin="round"
        fill={stroke}
        fillOpacity={subtle ? 0.25 : 0.35}
      />
    </svg>
  );
}

export function PinnedSiteIcon({ iconKey, color }: { iconKey: PinnedSite['iconKey']; color: string }) {
  switch (iconKey) {
    case 'dribbble':
      return (
        <svg viewBox="0 0 24 24" className="w-[18px] h-[18px]" fill="none" stroke={color} strokeWidth="1.9" aria-hidden="true">
          <circle cx="12" cy="12" r="9" />
          <path d="M5.6 5.6c4.2 3.3 7.5 8.2 9.4 15.1" strokeLinecap="round" />
          <path d="M3.2 12.8c5.2-.2 10.6-1.8 14.6-6.2" strokeLinecap="round" />
          <path d="M7.6 19.7c2.4-4.7 6.8-7.4 13.1-6.5" strokeLinecap="round" />
        </svg>
      );
    case 'reddit':
      return (
        <svg viewBox="0 0 24 24" className="w-[19px] h-[19px]" fill="none" stroke={color} strokeWidth="1.8" aria-hidden="true">
          <circle cx="12" cy="14" r="6.2" />
          <path d="M12 7.8l1.2-3.3 3.3.7" strokeLinecap="round" strokeLinejoin="round" />
          <circle cx="17.5" cy="5.5" r="1.2" fill={color} stroke="none" />
          <circle cx="9.8" cy="13.2" r="1" fill={color} stroke="none" />
          <circle cx="14.2" cy="13.2" r="1" fill={color} stroke="none" />
          <path d="M9.6 16.4c.7.7 1.5 1 2.4 1s1.7-.3 2.4-1" strokeLinecap="round" />
          <path d="M6.4 11.4a1.6 1.6 0 1 0-.9 2.3M17.6 11.4a1.6 1.6 0 1 1 .9 2.3" strokeLinecap="round" />
        </svg>
      );
    case 'youtube':
      return (
        <div
          className="w-[20px] h-[14px] rounded-[4px] flex items-center justify-center"
          style={{ backgroundColor: color }}
          aria-hidden="true"
        >
          <Play className="w-2.5 h-2.5 fill-white text-white ml-[1px]" />
        </div>
      );
    case 'wikipedia':
      return (
        <span className="font-serif font-bold text-[15px] leading-none" style={{ color }} aria-hidden="true">
          W
        </span>
      );
    case 'maps':
      return <MapIcon className="w-[18px] h-[18px]" style={{ color }} aria-hidden="true" />;
    case 'github':
      return (
        <svg viewBox="0 0 24 24" className="w-[18px] h-[18px]" fill={color} aria-hidden="true">
          <path d="M12 2.5a9.5 9.5 0 0 0-3 18.5c.47.08.65-.2.65-.46v-1.6c-2.64.57-3.2-1.27-3.2-1.27-.43-1.1-1.05-1.4-1.05-1.4-.86-.59.06-.58.06-.58.95.07 1.45.97 1.45.97.85 1.45 2.22 1.03 2.76.79.09-.61.33-1.03.6-1.27-2.1-.24-4.32-1.05-4.32-4.68 0-1.03.37-1.88.97-2.54-.1-.24-.42-1.2.09-2.5 0 0 .8-.25 2.61.97a9.06 9.06 0 0 1 4.75 0c1.82-1.22 2.61-.97 2.61-.97.52 1.3.2 2.26.1 2.5.6.66.97 1.51.97 2.54 0 3.64-2.22 4.44-4.34 4.67.34.3.64.88.64 1.77v2.62c0 .26.18.55.66.46A9.5 9.5 0 0 0 12 2.5Z" />
        </svg>
      );
  }
}

export function TabFavicon({ url }: { url: string }) {
  if (isNewTabUrl(url)) {
    return <QibrooMark className="w-3.5 h-3.5 shrink-0" />;
  }
  if (isSearchUrl(url)) {
    return <Search className="w-3.5 h-3.5 text-[#7c3aed] shrink-0" />;
  }
  const host = extractDomainLabel(url).toLowerCase();
  if (host.includes('nytimes.com')) {
    return (
      <span className="w-4 h-4 rounded-[4px] bg-[#1a1a2e] text-white font-serif font-bold text-[10px] leading-none flex items-center justify-center shrink-0">
        T
      </span>
    );
  }
  if (host.includes('wikipedia.org')) {
    return (
      <span className="w-4 h-4 rounded-[4px] bg-[#e9e6f3] text-[#1a1a2e] font-serif font-bold text-[10px] leading-none flex items-center justify-center shrink-0">
        W
      </span>
    );
  }
  if (host.includes('dribbble.com')) {
    return <span className="w-2.5 h-2.5 rounded-full bg-[#ea4c89] shrink-0" aria-hidden="true" />;
  }
  if (host.includes('reddit.com')) {
    return <span className="w-2.5 h-2.5 rounded-full bg-[#ff4500] shrink-0" aria-hidden="true" />;
  }
  if (host.includes('youtube.com')) {
    return <span className="w-3 h-2 rounded-[2px] bg-[#e11d48] shrink-0" aria-hidden="true" />;
  }
  if (host.includes('github.com')) {
    return <span className="w-2.5 h-2.5 rounded-full bg-[#1a1a2e] shrink-0" aria-hidden="true" />;
  }
  return <Globe className="w-3.5 h-3.5 text-[#6e6b85] shrink-0" />;
}
