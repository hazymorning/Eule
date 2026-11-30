// Palette algorithm for direction D ("Picture book").
// Every colour is defined in OKLCH and converted to sRGB here, so that
// contrast can be computed on the same numbers the CSS uses.

const DEG = Math.PI / 180;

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
const gamma = (x) => (x <= 0.0031308 ? 12.92 * x : 1.055 * Math.pow(x, 1 / 2.4) - 0.055);
const inGamut = (rgb) => rgb.every((v) => v >= -0.0005 && v <= 1.0005);

// OKLCH -> sRGB [0..255], reducing chroma until the colour is in gamut.
function oklch(L, C, h) {
  let c = C;
  for (let i = 0; i < 60; i++) {
    const lin = oklabToLinear(L, c * Math.cos(h * DEG), c * Math.sin(h * DEG));
    if (inGamut(lin)) return lin.map((v) => Math.round(Math.min(1, Math.max(0, gamma(v))) * 255));
    c *= 0.94;
  }
  const lin = oklabToLinear(L, 0, 0);
  return lin.map((v) => Math.round(Math.min(1, Math.max(0, gamma(v))) * 255));
}
const hex = (rgb) => '#' + rgb.map((v) => v.toString(16).padStart(2, '0')).join('');
const col = (L, C, h) => hex(oklch(L, C, h));

function srgbToOklch([r, g, b]) {
  const lin = [r, g, b].map((v) => { v /= 255; return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4); });
  const l = Math.cbrt(0.4122214708 * lin[0] + 0.5363325363 * lin[1] + 0.0514459929 * lin[2]);
  const m = Math.cbrt(0.2119034982 * lin[0] + 0.6806995451 * lin[1] + 0.1073969566 * lin[2]);
  const s = Math.cbrt(0.0883024619 * lin[0] + 0.2817188376 * lin[1] + 0.6299787005 * lin[2]);
  const L = 0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s;
  const a = 1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s;
  const bb = 0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s;
  return { L, C: Math.hypot(a, bb), h: (Math.atan2(bb, a) / DEG + 360) % 360 };
}

function luminance(hexStr) {
  const v = hexStr.replace('#', '');
  const rgb = [0, 2, 4].map((i) => parseInt(v.slice(i, i + 2), 16) / 255)
    .map((c) => (c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4)));
  return 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2];
}
function contrast(a, b) {
  const la = luminance(a), lb = luminance(b);
  return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
}

// ---- Tokens: tone steps (OKLCH lightness) per colour role, light and dark.
// Chroma caps keep tones natural: backdrops <= 0.040, room fields <= 0.065.
const CAP = { backdrop: 0.04, field: 0.065, neutral: 0.012, accent: 0.16 };
const TONES = {
  light: {
    backdropTop: 0.925, backdropBottom: 0.885, backdropChroma: 0.034,
    field: 0.80, fieldChroma: 0.058, fieldIcon: 0.40, fieldDeep: 0.74,
    surface: 0.985, surfacePressed: 0.935, surfaceSunken: 0.955, outline: 0.78,
    onSurface: 0.23, onSurfaceVariant: 0.43, onImageVariant: 0.30, scrim: 0.18,
  },
  dark: {
    backdropTop: 0.255, backdropBottom: 0.205, backdropChroma: 0.03,
    field: 0.40, fieldChroma: 0.055, fieldIcon: 0.80, fieldDeep: 0.34,
    surface: 0.315, surfacePressed: 0.37, surfaceSunken: 0.27, outline: 0.48,
    onSurface: 0.97, onSurfaceVariant: 0.83, onImageVariant: 0.92, scrim: 0.12,
  },
};

// Accent: one hue, user-selectable. Container = whole "on" card, Strong = brightness/position band.
const ACCENTS = {
  marigold: { h: 78, C: 0.15 },
  coral: { h: 36, C: 0.13 },
  leaf: { h: 138, C: 0.13 },
  lagoon: { h: 192, C: 0.10 },
  sky: { h: 232, C: 0.10 },
};
function accentRoles(name, theme) {
  const a = ACCENTS[name];
  const t = theme === 'light'
    ? { container: 0.885, strong: 0.80, on: 0.24, onC: 0.05 }
    : { container: 0.80, strong: 0.72, on: 0.21, onC: 0.05 };
  return {
    accent: col(t.strong, Math.min(a.C, CAP.accent), a.h),
    accentContainer: col(t.container, Math.min(a.C * 0.8, CAP.accent), a.h),
    onAccent: col(t.on, t.onC, a.h),
    accentOutline: col(theme === 'light' ? 0.58 : 0.80, a.C, a.h),
  };
}

// Warning colours are fixed, never derived and never the accent.
const WARNING = {
  light: { warning: col(0.52, 0.17, 29), onWarning: '#ffffff', warningContainer: col(0.94, 0.03, 29) },
  dark: { warning: col(0.80, 0.11, 29), onWarning: col(0.22, 0.05, 29), warningContainer: col(0.33, 0.05, 29) },
};

// Seed -> palette. A seed is {h, C} from a room (generated) or from an image (quantised).
function palette(seed, theme) {
  const t = TONES[theme];
  const h = seed.h;
  const cb = Math.min(seed.C, CAP.backdrop, t.backdropChroma);
  // cool hues read more saturated at equal chroma: damp 160..260 by 0.72
  const damp = h >= 160 && h <= 260 ? 0.72 : 1;
  const cf = Math.min(seed.C * 1.7, CAP.field, t.fieldChroma) * damp;
  const cn = Math.min(seed.C * 0.3, CAP.neutral);
  return {
    backdropTop: col(t.backdropTop, cb, h),
    backdropBottom: col(t.backdropBottom, cb, h),
    field: col(t.field, cf, h),
    fieldDeep: col(t.fieldDeep, cf, h),
    fieldIcon: col(t.fieldIcon, cf * 0.9, h),
    surface: col(t.surface, cn, h),
    surfacePressed: col(t.surfacePressed, cn * 1.4, h),
    surfaceSunken: col(t.surfaceSunken, cn * 1.4, h),
    outline: col(t.outline, cn * 1.5, h),
    onSurface: col(t.onSurface, Math.min(cn * 2, 0.025), h),
    onSurfaceVariant: col(t.onSurfaceVariant, Math.min(cn * 2, 0.03), h),
    onImageVariant: col(t.onImageVariant, Math.min(cn * 2, 0.03), h),
    scrim: col(t.scrim, cn, h),
  };
}

// Room seeds for generated backdrops: hue from the room's kind, else from a hash of its name.
const ROOM_SEEDS = {
  home: { h: 70, C: 0.018 },
  living_room: { h: 42, C: 0.04 },
  kitchen: { h: 120, C: 0.04 },
  dining_room: { h: 78, C: 0.04 },
  hallway: { h: 60, C: 0.02 },
  bedroom: { h: 222, C: 0.035 },
  kids_room: { h: 18, C: 0.04 },
  bathroom: { h: 192, C: 0.035 },
  office: { h: 100, C: 0.035 },
  utility_room: { h: 55, C: 0.02 },
  garden: { h: 142, C: 0.045 },
  more: { h: 70, C: 0.012 },
};
function hashHue(name) {
  // Hues 250..330 (purple-blue) are skipped on purpose.
  let x = 0;
  for (const ch of name) x = (x * 31 + ch.codePointAt(0)) >>> 0;
  const allowed = [0, 250, 330, 360];
  const span = 360 - (allowed[2] - allowed[1]);
  let hh = x % span;
  if (hh >= 250) hh += 80;
  return hh;
}

module.exports = { oklch, col, hex, srgbToOklch, contrast, luminance, palette, accentRoles, WARNING, ROOM_SEEDS, ACCENTS, TONES, CAP, hashHue };
