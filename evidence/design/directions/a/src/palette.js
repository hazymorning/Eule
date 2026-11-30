// Direction A palette: one seed (hue, chroma) per backdrop, tonal roles in OKLCH,
// chroma capped so tones stay natural. One app-wide accent; fixed warning colours.
'use strict';
const { oklch, contrast } = require('./color');

const CAP = 0.06; // chroma cap for any backdrop-derived role

// Roles: [lightness, chroma factor of seed, chroma ceiling] per theme.
const ROLES = {
  light: {
    bg:            [0.930, 0.50, 0.030],
    field:         [0.865, 1.00, 0.046],
    surface:       [0.980, 0.40, 0.009],
    surfacePressed:[0.950, 0.20, 0.012],
    sunk:          [0.945, 0.25, 0.014],
    line:          [0.850, 0.30, 0.016],
    ink:           [0.250, 0.35, 0.022],
    inkMuted:      [0.460, 0.35, 0.022],
    fieldInk:      [0.235, 0.80, 0.045],
    fieldInkMuted: [0.395, 0.80, 0.045],
  },
  dark: {
    bg:            [0.205, 0.40, 0.024],
    field:         [0.330, 0.85, 0.050],
    surface:       [0.270, 0.20, 0.012],
    surfacePressed:[0.310, 0.25, 0.014],
    sunk:          [0.235, 0.25, 0.014],
    line:          [0.370, 0.30, 0.016],
    ink:           [0.950, 0.15, 0.010],
    inkMuted:      [0.790, 0.25, 0.016],
    fieldInk:      [0.960, 0.20, 0.012],
    fieldInkMuted: [0.840, 0.35, 0.020],
  },
};

// App-wide accent options (user-selectable). One is active at a time.
const ACCENTS = {
  brass:  { name: 'Brass',  de: 'Messing', H: 82,  C: 0.100 },
  sage:   { name: 'Sage',   de: 'Salbei',  H: 140, C: 0.085 },
  lagoon: { name: 'Lagoon', de: 'Lagune',  H: 200, C: 0.075 },
  sky:    { name: 'Sky',    de: 'Himmel',  H: 245, C: 0.070 },
  lilac:  { name: 'Lilac',  de: 'Flieder', H: 305, C: 0.070 },
  chalk:  { name: 'Chalk',  de: 'Kreide',  H: 85,  C: 0.012 },
};
const ACCENT_TONES = {
  light: { accent: 0.800, accentSoft: [0.895, 0.55], accentPressed: 0.745, onAccent: 0.235, accentLine: 0.640 },
  dark:  { accent: 0.810, accentSoft: [0.665, 0.75], accentPressed: 0.760, onAccent: 0.200, accentLine: 0.900 },
};
// Warning colours are fixed: never derived, never the accent.
const WARNING = {
  light: { warning: oklch(0.560, 0.170, 29), onWarning: oklch(0.990, 0.005, 29), warningInk: oklch(0.500, 0.165, 29), warningSoft: oklch(0.935, 0.035, 29) },
  dark:  { warning: oklch(0.700, 0.150, 29), onWarning: oklch(0.180, 0.030, 29), warningInk: oklch(0.790, 0.120, 29), warningSoft: oklch(0.320, 0.060, 29) },
};

function palette(seed, theme = 'light', accentKey = 'brass') {
  const Cs = Math.min(seed.C, CAP), H = seed.H;
  const p = { theme, seedH: H, seedC: Cs };
  for (const [role, [L, f, max]] of Object.entries(ROLES[theme])) p[role] = oklch(L, Math.min(Cs * f, max), H);
  const a = ACCENTS[accentKey], t = ACCENT_TONES[theme];
  p.accent = oklch(t.accent, a.C, a.H);
  p.accentSoft = oklch(t.accentSoft[0], a.C * t.accentSoft[1], a.H);
  p.accentPressed = oklch(t.accentPressed, a.C, a.H);
  p.onAccent = oklch(t.onAccent, Math.min(a.C * 0.4, 0.05), a.H);
  p.accentLine = oklch(t.accentLine, a.C * 0.8, a.H);
  Object.assign(p, WARNING[theme]);
  p.scrim = theme === 'light' ? 'rgba(28,24,20,0.32)' : 'rgba(0,0,0,0.52)';
  return p;
}

// CSS custom properties for a scope.
function vars(p) {
  return Object.entries(p).filter(([k]) => !['theme', 'seedH', 'seedC'].includes(k))
    .map(([k, v]) => `--${k}:${v}`).join(';');
}

// Generated backdrops: curated natural hues; rooms take them in order so neighbours differ.
const HUES = {
  paper:  { H: 75,  C: 0.024, name: 'Paper' },
  clay:   { H: 55,  C: 0.044, name: 'Clay' },
  ochre:  { H: 86,  C: 0.054, name: 'Ochre' },
  olive:  { H: 112, C: 0.042, name: 'Olive' },
  stone:  { H: 70,  C: 0.022, name: 'Stone' },
  slate:  { H: 252, C: 0.032, name: 'Slate' },
  rose:   { H: 8,   C: 0.030, name: 'Rose' },
  teal:   { H: 205, C: 0.030, name: 'Teal' },
  heather:{ H: 305, C: 0.027, name: 'Heather' },
  putty:  { H: 80,  C: 0.020, name: 'Putty' },
  fern:   { H: 150, C: 0.044, name: 'Fern' },
};

module.exports = { palette, vars, HUES, ACCENTS, contrast, ROLES, ACCENT_TONES, WARNING, CAP };

if (require.main === module) {
  for (const theme of ['light', 'dark']) {
    for (const k of Object.keys(HUES)) {
      const p = palette(HUES[k], theme);
      const r = (a, b) => contrast(p[a], p[b]).toFixed(2);
      console.log(theme.padEnd(5), k.padEnd(8), 'ink/bg', r('ink', 'bg'), 'muted/bg', r('inkMuted', 'bg'), 'muted/surface', r('inkMuted', 'surface'),
        'fieldInk/field', r('fieldInk', 'field'), 'fieldMuted/field', r('fieldInkMuted', 'field'), 'onAcc/acc', r('onAccent', 'accent'), 'onAcc/soft', r('onAccent', 'accentSoft'),
        'warnInk/surface', r('warningInk', 'surface'), 'onWarn/warn', r('onWarning', 'warning'), 'surface/bg', r('surface', 'bg'), 'line/surface', r('line','surface'));
    }
    for (const a of Object.keys(ACCENTS)) {
      const p = palette(HUES.paper, theme, a);
      console.log(theme, a.padEnd(7), 'onAcc/acc', contrast(p.onAccent, p.accent).toFixed(2), 'onAcc/soft', contrast(p.onAccent, p.accentSoft).toFixed(2), 'acc/surface', contrast(p.accent, p.surface).toFixed(2), p.accent, p.accentSoft);
    }
  }
}
