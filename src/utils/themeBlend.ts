// Adaptive chrome color blending computed from an open website's background color.

export interface Rgb {
  r: number;
  g: number;
  b: number;
}

export interface ChromePalette {
  isDark: boolean;
  isDefault: boolean;
  sourceHex: string | null;
  frameBg: string;
  sidebarBg: string;
  topBarBg: string;
  ink: string;
  inkSoft: string;
  muted: string;
  surface: string;
  surfaceActive: string;
  surfaceHover: string;
  border: string;
  divider: string;
  accent: string;
  ring: string;
  shadowSoft: string;
  buttonPrimaryBg: string;
  buttonPrimaryInk: string;
}

export const DEFAULT_CHROME_PALETTE: ChromePalette = {
  isDark: false,
  isDefault: true,
  sourceHex: null,
  frameBg: '#f4f1fa',
  sidebarBg: '#f4f1fa',
  topBarBg: '#f4f1fa',
  ink: '#1a1a2e',
  inkSoft: '#4b4764',
  muted: '#8a8aa3',
  surface: 'rgba(255, 255, 255, 0.85)',
  surfaceActive: '#ffffff',
  surfaceHover: 'rgba(255, 255, 255, 0.68)',
  border: '#e6e0f2',
  divider: '#e4ddf1',
  accent: '#7c3aed',
  ring: '#e6e0f2',
  shadowSoft: '0 4px 16px -6px rgba(26, 26, 46, 0.1), 0 1px 3px rgba(26, 26, 46, 0.04)',
  buttonPrimaryBg: '#1a1a2e',
  buttonPrimaryInk: '#ffffff',
};

function clampByte(n: number): number {
  return Math.max(0, Math.min(255, Math.round(n)));
}

export function rgbToHex({ r, g, b }: Rgb): string {
  const toHex = (v: number) => clampByte(v).toString(16).padStart(2, '0');
  return `#${toHex(r)}${toHex(g)}${toHex(b)}`;
}

export function parseCssColor(raw: string | null | undefined): Rgb | null {
  if (!raw || typeof raw !== 'string') return null;
  const s = raw.trim().toLowerCase();
  if (!s || s === 'transparent') return null;

  // Hex: #rgb, #rrggbb, #rrggbbaa
  const hexMatch = s.match(/^#([0-9a-f]{3}|[0-9a-f]{6}|[0-9a-f]{8})$/);
  if (hexMatch) {
    const h = hexMatch[1];
    if (h.length === 3) {
      return {
        r: parseInt(h[0] + h[0], 16),
        g: parseInt(h[1] + h[1], 16),
        b: parseInt(h[2] + h[2], 16),
      };
    }
    if (h.length === 8) {
      const alpha = parseInt(h.slice(6, 8), 16) / 255;
      if (alpha < 0.08) return null;
    }
    return {
      r: parseInt(h.slice(0, 2), 16),
      g: parseInt(h.slice(2, 4), 16),
      b: parseInt(h.slice(4, 6), 16),
    };
  }

  // rgb() / rgba()
  const rgbMatch = s.match(
    /^rgba?\(\s*(\d{1,3})\s*[,\s]\s*(\d{1,3})\s*[,\s]\s*(\d{1,3})(?:\s*[,/]\s*([0-9.]+))?\s*\)$/,
  );
  if (rgbMatch) {
    const alpha = rgbMatch[4] !== undefined ? Number(rgbMatch[4]) : 1;
    if (!Number.isFinite(alpha) || alpha < 0.08) return null;
    return {
      r: clampByte(Number(rgbMatch[1])),
      g: clampByte(Number(rgbMatch[2])),
      b: clampByte(Number(rgbMatch[3])),
    };
  }

  return null;
}

export function relativeLuminance({ r, g, b }: Rgb): number {
  const channel = (v: number) => {
    const c = v / 255;
    return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
  };
  return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b);
}

export function mixRgb(base: Rgb, target: Rgb, amount: number): Rgb {
  const t = Math.max(0, Math.min(1, amount));
  return {
    r: base.r + (target.r - base.r) * t,
    g: base.g + (target.g - base.g) * t,
    b: base.b + (target.b - base.b) * t,
  };
}

// Compute chrome colors from a site's background:
// - Dark sites: lift chrome ~10% lighter so sidebar/top bar stay clearly separated.
// - Light sites: tint/darken chrome ~9% so white pages stand cleanly inside the frame.
export function computeChromePalette(rawSiteColor: string | null | undefined): ChromePalette {
  const base = parseCssColor(rawSiteColor);
  if (!base) return DEFAULT_CHROME_PALETTE;

  const lum = relativeLuminance(base);
  const isDark = lum < 0.34;
  const sourceHex = rgbToHex(base);

  if (isDark) {
    const lifted = mixRgb(base, { r: 255, g: 255, b: 255 }, 0.1);
    const frameHex = rgbToHex(lifted);
    const ringHex = rgbToHex(mixRgb(base, { r: 255, g: 255, b: 255 }, 0.16));

    return {
      isDark: true,
      isDefault: false,
      sourceHex,
      frameBg: frameHex,
      sidebarBg: frameHex,
      topBarBg: frameHex,
      ink: '#f3f4f8',
      inkSoft: '#c9cbd8',
      muted: '#969ab0',
      surface: 'rgba(255, 255, 255, 0.09)',
      surfaceActive: 'rgba(255, 255, 255, 0.16)',
      surfaceHover: 'rgba(255, 255, 255, 0.12)',
      border: 'rgba(255, 255, 255, 0.12)',
      divider: 'rgba(255, 255, 255, 0.1)',
      accent: '#a78bfa',
      ring: ringHex,
      shadowSoft: '0 4px 16px -6px rgba(0, 0, 0, 0.45), 0 1px 2px rgba(0, 0, 0, 0.25)',
      buttonPrimaryBg: '#f3f4f8',
      buttonPrimaryInk: '#14141c',
    };
  }

  // Light site: darken ~9% toward deep slate so it stays softly tinted and distinct from the page
  const tinted = mixRgb(base, { r: 26, g: 26, b: 46 }, 0.09);
  const frameHex = rgbToHex(tinted);
  const ringHex = rgbToHex(mixRgb(base, { r: 26, g: 26, b: 46 }, 0.15));

  return {
    isDark: false,
    isDefault: false,
    sourceHex,
    frameBg: frameHex,
    sidebarBg: frameHex,
    topBarBg: frameHex,
    ink: '#1a1a2e',
    inkSoft: '#43415c',
    muted: '#6c6a85',
    surface: 'rgba(255, 255, 255, 0.72)',
    surfaceActive: 'rgba(255, 255, 255, 0.94)',
    surfaceHover: 'rgba(255, 255, 255, 0.56)',
    border: 'rgba(26, 26, 46, 0.1)',
    divider: 'rgba(26, 26, 46, 0.1)',
    accent: '#7c3aed',
    ring: ringHex,
    shadowSoft: '0 4px 16px -6px rgba(26, 26, 46, 0.1), 0 1px 3px rgba(26, 26, 46, 0.05)',
    buttonPrimaryBg: '#1a1a2e',
    buttonPrimaryInk: '#ffffff',
  };
}
