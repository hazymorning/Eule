// Colour maths for direction B: OKLCH <-> sRGB, WCAG contrast, and the palette algorithm.
// Every colour role used by the mockups is computed here; no raw colour lives in the screens.

const clamp01 = (x) => Math.min(1, Math.max(0, x));

export function oklchToLinear(L, C, h) {
  const hr = (h * Math.PI) / 180;
  const a = C * Math.cos(hr);
  const b = C * Math.sin(hr);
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

const inGamut = (rgb) => rgb.every((v) => v >= -1e-4 && v <= 1 + 1e-4);
const encode = (x) => (x <= 0.0031308 ? 12.92 * x : 1.055 * Math.pow(x, 1 / 2.4) - 0.055);
const decode = (x) => (x <= 0.04045 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4));

// OKLCH to hex; chroma is reduced until the colour fits sRGB (hue and lightness are kept).
export function oklch(L, C, h) {
  let c = C;
  let lin = oklchToLinear(L, c, h);
  while (!inGamut(lin) && c > 0) {
    c = Math.max(0, c - 0.002);
    lin = oklchToLinear(L, c, h);
  }
  const rgb = lin.map((v) => Math.round(clamp01(encode(clamp01(v))) * 255));
  return '#' + rgb.map((v) => v.toString(16).padStart(2, '0')).join('');
}

export function hexToRgb(hex) {
  const n = parseInt(hex.slice(1), 16);
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
}

export function rgbToOklch([r, g, b]) {
  const [lr, lg, lb] = [r, g, b].map((v) => decode(v / 255));
  const l = Math.cbrt(0.4122214708 * lr + 0.5363325363 * lg + 0.0514459929 * lb);
  const m = Math.cbrt(0.2119034982 * lr + 0.6806995451 * lg + 0.1073969566 * lb);
  const s = Math.cbrt(0.0883024619 * lr + 0.2817188376 * lg + 0.6299787005 * lb);
  const L = 0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s;
  const a = 1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s;
  const bb = 0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s;
  const C = Math.hypot(a, bb);
  let h = (Math.atan2(bb, a) * 180) / Math.PI;
  if (h < 0) h += 360;
  return { L, C, h };
}

export function luminance(hex) {
  const [r, g, b] = hexToRgb(hex).map((v) => decode(v / 255));
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

export function contrast(a, b) {
  const la = luminance(a), lb = luminance(b);
  return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
}

export function rgba(hex, alpha) {
  const [r, g, b] = hexToRgb(hex);
  return `rgba(${r},${g},${b},${alpha})`;
}

// ---------------------------------------------------------------------------
// Palette algorithm (direction B, "atmosphere first")
//
// Input: one key colour per backdrop. For an image: the dominant cluster of a
// k-means quantisation in OKLab (k = 6, 64 x 64 sample, clusters weighted by
// population x (0.5 + chroma)). For a generated backdrop: the room's seed hue.
// The key chroma is capped (CHROMA_CAP_KEY) so tones stay natural; neutrals
// (surfaces, text) take an even lower cap (CHROMA_CAP_NEUTRAL).
// Every role is a fixed OKLCH lightness per theme; only hue and chroma follow
// the backdrop. So contrast is a property of the ramp, and the image only has
// to be tamed under text (scrim computed at the worst spot).
// ---------------------------------------------------------------------------
export const CHROMA_CAP_KEY = 0.06;
export const CHROMA_CAP_NEUTRAL = 0.022;

// lightness ramp per role and theme (OKLCH L), chroma factor of the key chroma
export const ROLE_TONES = {
  //               light   dark   chroma factor
  wallTop:        [0.935, 0.300, 0.70],
  wallLow:        [0.895, 0.235, 1.00],
  floorTop:       [0.850, 0.185, 1.15],
  floorLow:       [0.805, 0.140, 1.20],
  glow:           [0.975, 0.370, 0.55],
  settle:         [0.932, 0.178, 'n'],
  surface:        [0.868, 0.262, 'n'],
  surfacePressed: [0.815, 0.335, 'n'],
  surfaceRaised:  [0.830, 0.318, 'n'],
  sheet:          [0.968, 0.218, 'n'],
  sheetRaised:    [0.918, 0.282, 'n'],
  lit:            [0.992, 0.940, 0.30],
  litDim:         [0.958, 0.872, 0.45],
  litPressed:     [0.935, 0.860, 0.30],
  onBackdrop:     [0.215, 0.965, 0.25],
  onBackdropVar:  [0.385, 0.815, 0.35],
  onSurface:      [0.215, 0.955, 0.25],
  onSurfaceVar:   [0.400, 0.800, 0.35],
  onLit:          [0.200, 0.200, 0.25],
  onLitVar:       [0.385, 0.385, 0.35],
  scrimTone:      [0.160, 0.110, 0.40],
};

// The one accent. User-selectable; Moss is the default.
export const ACCENTS = {
  moss:     { name: 'Moss', h: 150, c: 0.105 },
  teal:     { name: 'Teal', h: 195, c: 0.090 },
  fjord:    { name: 'Fjord', h: 245, c: 0.105 },
  plum:     { name: 'Plum', h: 345, c: 0.100 },
  olive:    { name: 'Olive', h: 118, c: 0.095 },
  graphite: { name: 'Graphite', h: 250, c: 0.008 },
};

export function accentRoles(key = 'moss') {
  const a = ACCENTS[key];
  return {
    accent: oklch(0.50, a.c, a.h),        // on light surfaces (lit cards, light sheets, light backdrop)
    accentOnDark: oklch(0.80, a.c * 0.85, a.h), // on dark surfaces
    onAccent: oklch(0.985, 0.005, a.h),
    onAccentOnDark: oklch(0.20, 0.03, a.h),
    accentSoft: oklch(0.90, a.c * 0.35, a.h),
    accentSoftDark: oklch(0.34, a.c * 0.45, a.h),
  };
}

// Fixed warning colours, never derived, never the accent.
export const WARN = {
  alert: oklch(0.44, 0.15, 27),
  alertOnDark: oklch(0.79, 0.115, 27),
  caution: oklch(0.585, 0.125, 70),
  cautionOnDark: oklch(0.84, 0.115, 80),
};

export function palette({ h, c }, theme = 'light', accent = 'moss') {
  const ck = Math.min(c, CHROMA_CAP_KEY);
  const cn = Math.min(c, CHROMA_CAP_NEUTRAL);
  const i = theme === 'dark' ? 1 : 0;
  const roles = {};
  for (const [role, spec] of Object.entries(ROLE_TONES)) {
    const L = spec[i];
    const f = spec[2];
    const C = f === 'n' ? cn : ck * f;
    let hh = h;
    if (role.startsWith('floor')) hh = h - 8;
    roles[role] = oklch(L, C, hh);
  }
  return { theme, h, c: ck, ...roles, ...accentRoles(accent), ...WARN };
}

// Seed hue for a generated backdrop: the room name picks one of twelve natural hues,
// with the purple-blue band (255-330) left out. Neighbours on Home are nudged apart.
export const SEED_HUES_NOTE = 'twelve natural hues, purple-blue (250-330) left out';
export const SEED_HUES = [20, 45, 65, 80, 95, 110, 128, 146, 165, 185, 205, 225];
export const SEED_CHROMA = 0.032;
export function seedFor(name) {
  let x = 2166136261;
  for (const ch of name) { x ^= ch.codePointAt(0); x = Math.imul(x, 16777619) >>> 0; }
  x = (x ^ (x >>> 16)) >>> 0; x = Math.imul(x, 0x45d9f3b) >>> 0; x = (x ^ (x >>> 16)) >>> 0; // avalanche, so similar names spread
  const h = SEED_HUES[x % SEED_HUES.length];
  return { h, c: h >= 185 ? SEED_CHROMA * 0.75 : SEED_CHROMA, side: (x >> 8) % 2 ? 'left' : 'right', horizon: 58 + ((x >> 4) % 8) };
}
