import { useEffect, useRef, useState } from 'react';
import { ExternalLink, Globe, Sparkles } from 'lucide-react';
import type { TaskMode } from '../types';
import {
  extractDomainLabel,
  extractSearchQuery,
  isGoogleSearchUrl,
  isLikelyFrameBlocked,
  isNewTabUrl,
  isSearchUrl,
  makeSearchUrl,
} from '../utils/browserEngine';

interface WebViewportProps {
  tabId: string;
  url: string;
  reloadNonce: number;
  onNavigate: (url: string) => void;
  onAskAi: (mode: TaskMode, prompt: string) => void;
}

export function WebViewport({
  tabId,
  url,
  reloadNonce,
  onNavigate,
  onAskAi,
}: WebViewportProps) {
  const [forceFrame, setForceFrame] = useState(false);
  const [frameLoading, setFrameLoading] = useState(true);
  const nativeHostRef = useRef<HTMLDivElement | null>(null);
  const desktop = typeof window !== 'undefined' ? window.qibrooDesktop : undefined;
  const isLegacySearch = isSearchUrl(url);
  const effectiveUrl = isLegacySearch ? makeSearchUrl(extractSearchQuery(url)) : url;
  const isWebUrl = !isNewTabUrl(effectiveUrl);

  // Redirect any legacy qibroo://search URL straight to Google
  useEffect(() => {
    if (isLegacySearch) {
      onNavigate(effectiveUrl);
    }
  }, [isLegacySearch, effectiveUrl, onNavigate]);

  useEffect(() => {
    setForceFrame(false);
    setFrameLoading(true);
  }, [effectiveUrl, reloadNonce]);

  // Mount and sync Electron's native WebContentsView bounds with this slot
  useEffect(() => {
    if (!desktop || !isWebUrl) return;
    const host = nativeHostRef.current;
    if (!host) return;

    const pushBounds = () => {
      const rect = host.getBoundingClientRect();
      void desktop.setWebviewBounds({
        x: rect.left,
        y: rect.top,
        width: rect.width,
        height: rect.height,
      });
    };

    void desktop.loadTabUrl(tabId, effectiveUrl);
    void desktop.setActiveWebview(tabId, true);
    pushBounds();

    const observer = new ResizeObserver(pushBounds);
    observer.observe(host);
    window.addEventListener('resize', pushBounds);

    return () => {
      observer.disconnect();
      window.removeEventListener('resize', pushBounds);
      void desktop.setActiveWebview(null, false);
    };
  }, [desktop, isWebUrl, tabId, effectiveUrl]);

  if (isNewTabUrl(effectiveUrl)) {
    return null;
  }

  // Inside Electron desktop shell: Electron places the native WebContentsView right over this slot
  if (desktop) {
    return (
      <div
        ref={nativeHostRef}
        data-native-webview-slot={tabId}
        className="w-full h-full bg-white"
        aria-label={extractDomainLabel(effectiveUrl)}
      />
    );
  }

  // Regular browser web preview: sites blocking iframe embedding get an honest fallback card
  const likelyBlocked = isLikelyFrameBlocked(effectiveUrl);
  if (likelyBlocked && !forceFrame) {
    const isGoogleQuery = isGoogleSearchUrl(effectiveUrl);
    const domain = isGoogleQuery ? 'Google Search' : extractDomainLabel(effectiveUrl);
    const queryLabel = isGoogleQuery ? extractSearchQuery(effectiveUrl) : '';

    return (
      <div className="qibroo-newtab-glow w-full h-full flex items-center justify-center p-6">
        <div className="max-w-[460px] w-full bg-white/95 backdrop-blur-md rounded-[22px] border border-[#e7e1f3] qibroo-pill-shadow p-7">
          <div className="w-10 h-10 rounded-[12px] bg-[#f4f1fa] flex items-center justify-center mb-4">
            <Globe className="w-5 h-5 text-[#7c3aed]" />
          </div>
          <h2 className="text-[17px] font-semibold tracking-[-0.015em] text-[#1a1a2e]">
            {isGoogleQuery
              ? `Open "${queryLabel}" on Google`
              : `${domain} blocks browser iframes`}
          </h2>
          <p className="mt-2 text-[13.5px] leading-relaxed text-[#5c5875]">
            {isGoogleQuery
              ? 'Google blocks web previews from embedding search results in an iframe. Open it directly below, or run Qibroo PC in Electron (npm run desktop) to browse Google directly inside this tab.'
              : 'This website sets security headers (X-Frame-Options / CSP) that block web previews from embedding it. Run Qibroo PC with Electron (npm run desktop) to open it in a native WebContentsView.'}
          </p>
          <p className="mt-2 text-[12px] font-mono text-[#8a8aa3] truncate">{effectiveUrl}</p>

          <div className="mt-6 flex flex-wrap items-center gap-2.5">
            <a
              href={effectiveUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-[10px] bg-[#1a1a2e] text-white text-[13px] font-medium hover:bg-[#2d2b45] transition-colors whitespace-nowrap"
            >
              <span>{isGoogleQuery ? 'Open Google Search' : 'Open site directly'}</span>
              <ExternalLink className="w-3.5 h-3.5" />
            </a>
            <button
              type="button"
              onClick={() =>
                onAskAi(
                  'general',
                  isGoogleQuery ? queryLabel : `Summarize what ${effectiveUrl} offers.`,
                )
              }
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-[10px] bg-[#f4f1fa] text-[#6d28d9] text-[13px] font-medium hover:bg-[#e9e2f8] transition-colors whitespace-nowrap cursor-pointer"
            >
              <Sparkles className="w-3.5 h-3.5" />
              <span>Ask Qibroo AI</span>
            </button>
          </div>

          <button
            type="button"
            onClick={() => setForceFrame(true)}
            className="mt-4 text-[12px] text-[#8a8aa3] hover:text-[#1a1a2e] underline underline-offset-2 cursor-pointer"
          >
            Try loading in frame anyway
          </button>
        </div>
      </div>
    );
  }

  return (
    <iframe
      key={`${effectiveUrl}-${reloadNonce}`}
      src={effectiveUrl}
      title={extractDomainLabel(effectiveUrl)}
      onLoad={() => setFrameLoading(false)}
      referrerPolicy="no-referrer"
      sandbox="allow-scripts allow-same-origin allow-forms allow-popups"
      data-loading={frameLoading ? 'true' : 'false'}
      className="w-full h-full border-0 bg-white block"
    />
  );
}
