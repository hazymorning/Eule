// OKLab / OKLCH <-> sRGB, gamut mapping, WCAG contrast, and the palette algorithm of direction E.
'use strict';

const toLin = (c) => (c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4));
const toGam = (c) => (c <= 0.0031308 ? 12.92 * c : 1.055 * Math.pow(c, 1 / 2.4) - 0.055);

function oklabToLinear(L, a, b) {
  const l_ = L + 0.3963377774 * a + 0.2158037573 * b;
  const m_ = L - 0.1055613458 * a - 0.0638541728 * b;
  const s_ = L - 0.0894841775 * a - 1.291485548 * b;
  const l = l_ ** 3, m = m_ ** 3, s = s_ ** 3;
  return [
    4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
    -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
    -0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s,
  ];
}
function linearToOklab(r, g, b) {
  const l = 0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b;
  const m = 0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b;
  const s = 0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b;
  const l_ = Math.cbrt(l), m_ = Math.cbrt(m), s_ = Math.cbrt(s);
  return [
    0.2104542553 * l_ + 0.793617785 * m_ - 0.0040720468 * s_,
    1.9779984951 * l_ - 2.428592205 * m_ + 0.4505937099 * s_,
    0.0259040371 * l_ + 0.7827717662 * m_ - 0.808675766 * s_,
  ];
}
function oklchToLinear(L, C, h) {
  const r = (h * Math.PI) / 180;
  return oklabToLinear(L, C * Math.cos(r), C * Math.sin(r));
}
const inGamut = (rgb) => rgb.every((v) => v >= -1e-4 && v <= 1 + 1e-4);

// Reduce chroma until the colour fits sRGB (keeps lightness and hue).
function oklch(L, C, h) {
  let lo = 0, hi = C, rgb = oklchToLinear(L, C, h);
  if (!inGamut(rgb)) {
    for (let i = 0; i < 24; i++) {
      const mid = (lo + hi) / 2;
      if (inGamut(oklchToLinear(L, mid, h))) lo = mid; else hi = mid;
    }
    rgb = oklchToLinear(L, lo, h);
  }
  return hex(rgb.map((v) => toGam(Math.min(1, Math.max(0, v)))));
}
function hex(rgb) {
  return '#' + rgb.map((v) => Math.round(v * 255).toString(16).padStart(2, '0')).join('');
}
function parseHex(h) {
  h = h.replace('#', '');
  return [0, 2, 4].map((i) => parseInt(h.slice(i, i + 2), 16) / 255);
}
function hexToOklch(h) {
  const [r, g, b] = parseHex(h).map(toLin);
  const [L, a, bb] = linearToOklab(r, g, b);
  return { L, C: Math.hypot(a, bb), h: ((Math.atan2(bb, a) * 180) / Math.PI + 360) % 360 };
}
function luminance(h) {
  const [r, g, b] = parseHex(h).map(toLin);
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}
function contrast(a, b) {
  const la = luminance(a), lb = luminance(b);
  return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
}
// Move lightness away from the backgrounds until every pair reaches the ratio.
function solveInk(L, C, h, bgs, ratio, dir) {
  let l = L;
  for (let i = 0; i < 200; i++) {
    const c = oklch(l, C, h);
    if (bgs.every((bg) => contrast(c, bg) >= ratio)) return c;
    l += dir * 0.005;
    if (l < 0 || l > 1) break;
  }
  return oklch(Math.max(0, Math.min(1, l)), C, h);
}
function mix(a, b, t) {
  const A = parseHex(a), B = parseHex(b);
  return hex(A.map((v, i) => v + (B[i] - v) * t));
}
function rgba(h, a) {
  const [r, g, b] = parseHex(h).map((v) => Math.round(v * 255));
  return `rgba(${r},${g},${b},${a})`;
}

// ---- Palette algorithm (direction E) ----
// A room palette comes from one seed: hue h and seed chroma cs (capped at CHROMA_CAP).
// Generated backdrops take h from the room name (FNV-1a), cs = GENERATED_CHROMA.
// Photo backdrops take h, cs from the most populous chromatic k-means cluster in OKLab.
const CHROMA_CAP = 0.05;
const GENERATED_CHROMA = 0.032;

function fnv1a(s) {
  let h = 0x811c9dc5;
  for (const ch of s) { h ^= ch.codePointAt(0); h = Math.imul(h, 0x01000193) >>> 0; }
  return h;
}
function hueFromName(name) { return fnv1a(name.toLowerCase()) % 360; }
// Generated hues sit on 12 slots (30 degrees apart, offset 15). A room prefers the slot of its
// name hash; if an earlier room (registry order) holds it, it steps by 5 slots (150 degrees)
// until a free slot is found, so neighbours in the room row never share a colour family.
function assignHues(names) {
  const used = new Set(), out = {};
  for (const n of names) {
    let slot = fnv1a(n.toLowerCase()) % 12;
    for (let i = 0; i < 12 && used.has(slot); i++) slot = (slot + 5) % 12;
    used.add(slot);
    out[n] = slot * 30 + 15;
  }
  return out;
}

const ACCENTS = {
  lamp: { h: 72, c: 1, en: 'Lamp', de: 'Lampe' },
  moss: { h: 135, c: 1, en: 'Moss', de: 'Moos' },
  lagoon: { h: 200, c: 1, en: 'Lagoon', de: 'Lagune' },
  delft: { h: 258, c: 1, en: 'Delft', de: 'Delft' },
  heather: { h: 335, c: 1, en: 'Heather', de: 'Heide' },
  graphite: { h: 72, c: 0, en: 'Graphite', de: 'Graphit' },
};
const WARNING_HUE = 27;

function roomPalette({ h, cs, theme }) {
  cs = Math.min(cs, CHROMA_CAP);
  const p = { h, cs, theme };
  if (theme === 'light') {
    p.wallTop = oklch(0.935, 0.55 * cs, h);
    p.wallBottom = oklch(0.9, 0.75 * cs, h);
    p.panel = oklch(0.865, 0.7 * cs, h);
    p.panelPressed = oklch(0.82, 0.75 * cs, h);
    p.sheet = oklch(0.97, 0.3 * cs, h);
    p.field = oklch(0.915, 0.45 * cs, h);
    p.cardTop = oklch(0.85, 1.0 * cs, h);
    p.cardBottom = oklch(0.79, 1.1 * cs, h);
    p.ink = oklch(0.2, Math.min(0.03, 0.5 * cs), h);
    p.ink2 = solveInk(0.46, Math.min(0.03, 0.6 * cs), h, [p.panel, p.panelPressed, p.wallBottom, p.sheet, p.cardBottom, p.field], 4.6, -1);
    p.scrim = 'rgba(20,18,16,0.38)';
  } else {
    p.wallTop = oklch(0.275, 0.5 * cs, h);
    p.wallBottom = oklch(0.215, 0.55 * cs, h);
    p.panel = oklch(0.325, 0.45 * cs, h);
    p.panelPressed = oklch(0.375, 0.5 * cs, h);
    p.sheet = oklch(0.255, 0.4 * cs, h);
    p.field = oklch(0.33, 0.4 * cs, h);
    p.cardTop = oklch(0.43, 0.85 * cs, h);
    p.cardBottom = oklch(0.355, 0.85 * cs, h);
    p.ink = oklch(0.97, Math.min(0.012, 0.3 * cs), h);
    p.ink2 = solveInk(0.8, Math.min(0.02, 0.4 * cs), h, [p.panel, p.panelPressed, p.wallTop, p.sheet, p.cardTop, p.field], 4.6, +1);
    p.scrim = 'rgba(0,0,0,0.5)';
  }
  p.line = rgba(p.ink, theme === 'light' ? 0.14 : 0.16);
  p.outline = solveInk(theme === 'light' ? 0.6 : 0.6, 0.3 * cs, h, [p.panel, p.wallTop, p.wallBottom, p.sheet], 3.0, theme === 'light' ? -1 : +1);
  return p;
}

function accentPalette({ accent, theme }) {
  const a = ACCENTS[accent];
  const k = a.c; // 0 for graphite
  const p = { name: accent };
  if (theme === 'light') {
    p.lit = oklch(0.965, 0.03 * k, a.h + 8);
    p.litFill = oklch(0.88, 0.085 * k, a.h + 4);
    p.litPressed = oklch(0.84, 0.09 * k, a.h + 4);
    p.litInk = oklch(0.2, 0.03 * k, a.h - 10);
    p.accentInk = solveInk(0.5, 0.13 * k, a.h - 12, [p.lit, p.litFill, p.litPressed], 3.2, -1);
    p.action = solveInk(0.52, 0.13 * k, a.h - 10, ['#ffffff'], 4.6, -1);
    p.onAction = '#ffffff';
    p.mark = p.action; // accent marks on panels and backdrops (selected ring, switch track)
  } else {
    p.lit = oklch(0.93, 0.04 * k, a.h + 8);
    p.litFill = oklch(0.83, 0.1 * k, a.h + 4);
    p.litPressed = oklch(0.79, 0.105 * k, a.h + 4);
    p.litInk = oklch(0.19, 0.03 * k, a.h - 10);
    p.accentInk = solveInk(0.48, 0.13 * k, a.h - 12, [p.lit, p.litFill, p.litPressed], 3.2, -1);
    p.action = oklch(0.82, 0.12 * k, a.h + 2);
    p.onAction = solveInk(0.2, 0.03 * k, a.h, [p.action], 4.6, -1);
    p.mark = p.action;
  }
  p.swatch = oklch(theme === 'light' ? 0.6 : 0.78, 0.13 * k, a.h);
  return p;
}

function warningPalette(theme, bgs) {
  const p = {};
  if (theme === 'light') {
    p.warnInk = solveInk(0.5, 0.17, WARNING_HUE, bgs, 4.6, -1);
    p.warnSurface = solveInk(0.56, 0.18, WARNING_HUE, ['#ffffff'], 4.6, -1);
    p.onWarn = '#ffffff';
  } else {
    p.warnInk = solveInk(0.74, 0.14, WARNING_HUE, bgs, 4.6, +1);
    p.warnSurface = solveInk(0.56, 0.18, WARNING_HUE, ['#ffffff'], 4.6, -1);
    p.onWarn = '#ffffff';
  }
  return p;
}

module.exports = { assignHues, fnv1a, oklch, hexToOklch, contrast, luminance, solveInk, mix, rgba, parseHex, hueFromName, roomPalette, accentPalette, warningPalette, ACCENTS, CHROMA_CAP, GENERATED_CHROMA, WARNING_HUE };
