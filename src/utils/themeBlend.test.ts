import test from 'node:test';
import assert from 'node:assert/strict';
import {
  DEFAULT_CHROME_PALETTE,
  computeChromePalette,
  parseCssColor,
  relativeLuminance,
} from './themeBlend';

test('parseCssColor supports hex, rgb, rgba, and rejects transparent values', () => {
  assert.deepEqual(parseCssColor('#0f0f0f'), { r: 15, g: 15, b: 15 });
  assert.deepEqual(parseCssColor('#fff'), { r: 255, g: 255, b: 255 });
  assert.deepEqual(parseCssColor('rgb(24, 30, 42)'), { r: 24, g: 30, b: 42 });
  assert.deepEqual(parseCssColor('rgba(20, 20, 20, 0.8)'), { r: 20, g: 20, b: 20 });
  assert.equal(parseCssColor('rgba(0, 0, 0, 0)'), null);
  assert.equal(parseCssColor('transparent'), null);
  assert.equal(parseCssColor(''), null);
});

test('computeChromePalette returns default lavender chrome when color is missing', () => {
  assert.deepEqual(computeChromePalette(null), DEFAULT_CHROME_PALETTE);
  assert.deepEqual(computeChromePalette('transparent'), DEFAULT_CHROME_PALETTE);
});

test('dark website lifts chrome ~10% lighter and flips text to light', () => {
  const site = parseCssColor('#0f0f0f')!;
  const palette = computeChromePalette('#0f0f0f');
  const chrome = parseCssColor(palette.frameBg)!;

  assert.equal(palette.isDark, true);
  assert.ok(relativeLuminance(chrome) > relativeLuminance(site));
  assert.ok(relativeLuminance(parseCssColor(palette.ink)!) > 0.7);
});

test('light website darkens/tints chrome ~9% and keeps dark readable ink', () => {
  const site = parseCssColor('#ffffff')!;
  const palette = computeChromePalette('#ffffff');
  const chrome = parseCssColor(palette.frameBg)!;

  assert.equal(palette.isDark, false);
  assert.ok(relativeLuminance(chrome) < relativeLuminance(site));
  assert.ok(relativeLuminance(parseCssColor(palette.ink)!) < 0.08);
});
