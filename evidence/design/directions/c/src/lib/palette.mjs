// Palette algorithm for direction C ("light as material").
// Every value here is a named token; the numbers are the specification proposal.
import { ok, rgbToOklch, kelvinToRgb, hsToRgb, contrast } from './color.mjs';

// Ten natural hues for generated backdrops. A room's hue is picked by a stable hash of its
// RoomId into this list, so the same room always gets the same backdrop on every phone.
export const NATURAL_HUES = {
  clay: 48, ochre: 72, sand: 88, olive: 112, sage: 142,
  pine: 172, lagoon: 208, slate: 242, heather: 338, rose: 14,
};

// A room's backdrop hue: from the kind of room when Home Assistant's area icon names one,
// else a stable hash of its RoomId into the ten natural hues.
export const HUE_BY_KIND = { living: 'clay', kitchen: 'olive', dining: 'rose', hallway: 'slate', bedroom: 'heather',
  kids: 'lagoon', bathroom: 'pine', office: 'sand', garden: 'sage', more: 'ochre' };
export function hueForRoomKind(kind, roomId) {
  return HUE_BY_KIND[kind] ? NATURAL_HUES[HUE_BY_KIND[kind]] : hueForRoom(roomId);
}

export function hueForRoom(roomId) {
  const names = Object.keys(NATURAL_HUES);
  let h = 2166136261;
  for (const ch of roomId) h = Math.imul(h ^ ch.charCodeAt(0), 16777619) >>> 0;
  return NATURAL_HUES[names[h % names.length]];
}

// Chroma caps (OKLCH C). Seeds above the cap are pulled down so tones stay natural.
export const CHROMA = {
  seedGenerated: 0.045, // generated backdrop seed
  backdrop: 0.038,
  neutral: 0.014,       // card surfaces, text
  roomCard: 0.042,
  litBase: 0.035,
  litLevel: 0.105,
};

// Accent swatches offered in edit mode. Moss is the default.
export const ACCENTS = {
  moss: { h: 158, name: 'Moss' },
  lagoon: { h: 222, name: 'Lagoon' },
  slate: { h: 262, name: 'Slate', c: 0.05 },
  clay: { h: 42, name: 'Clay' },
  berry: { h: 2, name: 'Berry' },
  olive: { h: 118, name: 'Olive' },
};

const TONES = {
  light: {
    bdTop: 0.952, bdBottom: 0.905, bdGlow: 0.975,
    surface: 0.982, surfacePressed: 0.948, surfaceSunk: 0.935,
    sheet: 0.985,
    onSurface: 0.25, onSurface2: 0.44,
    outline: 0.875, outlineStrong: 0.6,
    roomTop: 0.885, roomBottom: 0.815, onRoom: 0.24, onRoom2: 0.40,
    accent: 0.5, onAccent: 0.985, accentCt: 0.925, onAccentCt: 0.3,
    litBase: 0.962, litLevel: 0.885, litInk: 0.25,
    error: 0.46, errorCt: 0.935, onErrorCt: 0.36,
    scrim: 'rgba(28,24,20,0.34)',
  },
  dark: {
    bdTop: 0.255, bdBottom: 0.175, bdGlow: 0.3,
    surface: 0.3, surfacePressed: 0.355, surfaceSunk: 0.235,
    sheet: 0.27,
    onSurface: 0.955, onSurface2: 0.8,
    outline: 0.37, outlineStrong: 0.62,
    roomTop: 0.37, roomBottom: 0.27, onRoom: 0.965, onRoom2: 0.84,
    accent: 0.8, onAccent: 0.21, accentCt: 0.355, onAccentCt: 0.93,
    litBase: 0.76, litLevel: 0.875, litInk: 0.2,
    error: 0.78, errorCt: 0.33, onErrorCt: 0.92,
    scrim: 'rgba(0,0,0,0.5)',
  },
};

// Roles derived from one backdrop seed (hue h, chroma c) for one theme.
export function palette({ h, c = CHROMA.seedGenerated, photo = false }, theme = 'light', accentKey = 'moss') {
  const t = { ...TONES[theme] };
  // Over a photo the secondary text moves one step towards the primary, so it holds 4.5:1 at
  // the worst spot of the toned image (measured on the renders).
  if (photo) t.onSurface2 = theme === 'light' ? 0.36 : 0.86;
  const cb = Math.min(c, h >= 190 && h <= 300 ? 0.026 : CHROMA.backdrop);
  const cn = Math.min(c, CHROMA.neutral);
  // cool hues look more saturated at the same chroma, so their cap is lower
  const cool = h >= 190 && h <= 300;
  const cr = Math.min(c * 1.15, cool ? 0.028 : CHROMA.roomCard);
  const acc = ACCENTS[accentKey];
  const ca = acc.c ?? 0.085;
  const p = {
    theme,
    bdTop: ok(t.bdTop, cb * 0.8, h),
    bdBottom: ok(t.bdBottom, cb, h),
    bdGlow: ok(t.bdGlow, cb * 0.6, h + 8),
    surface: ok(t.surface, cn * 0.5, h),
    surfacePressed: ok(t.surfacePressed, cn * 0.7, h),
    surfaceSunk: ok(t.surfaceSunk, cn, h),
    sheet: ok(t.sheet, cn * 0.5, h),
    onSurface: ok(t.onSurface, cn, h),
    onSurface2: ok(t.onSurface2, cn, h),
    outline: ok(t.outline, cn, h),
    outlineStrong: ok(t.outlineStrong, cn, h),
    roomTop: ok(t.roomTop, cr, h),
    roomLight: ok(Math.min(0.97, t.roomTop + 0.06), cr * 0.7, h + 10),
    roomBottom: ok(t.roomBottom, cr, h + 6),
    onRoom: ok(t.onRoom, cn, h),
    onRoom2: ok(t.onRoom2, cn, h),
    accent: ok(t.accent, ca, acc.h),
    onAccent: ok(t.onAccent, 0.01, acc.h),
    accentCt: ok(t.accentCt, ca * (theme === 'dark' ? 0.36 : 0.42), acc.h),
    onAccentCt: ok(t.onAccentCt, ca * 0.7, acc.h),
    error: ok(t.error, 0.15, 28),
    errorCt: ok(t.errorCt, 0.045, 28),
    onErrorCt: ok(t.onErrorCt, 0.09, 28),
    scrim: t.scrim,
  };
  return p;
}

export function cssVars(p) {
  const map = {
    '--bd-top': p.bdTop, '--bd-bottom': p.bdBottom, '--bd-glow': p.bdGlow,
    '--surface': p.surface, '--surface-pressed': p.surfacePressed, '--surface-sunk': p.surfaceSunk,
    '--sheet': p.sheet, '--on-surface': p.onSurface, '--on-surface-2': p.onSurface2,
    '--outline': p.outline, '--outline-strong': p.outlineStrong,
    '--room-top': p.roomTop, '--room-bottom': p.roomBottom, '--on-room': p.onRoom, '--on-room-2': p.onRoom2,
    '--accent': p.accent, '--on-accent': p.onAccent, '--accent-ct': p.accentCt, '--on-accent-ct': p.onAccentCt,
    '--error': p.error, '--error-ct': p.errorCt, '--on-error-ct': p.onErrorCt, '--scrim': p.scrim,
  };
  return Object.entries(map).map(([k, v]) => `${k}:${v}`).join(';');
}

// The colour a light gives off, from its state: colour temperature, hue/saturation, or none
// (brightness-only lights glow in a neutral warm white, 3000 K).
export function lightColour(state) {
  let rgb;
  if (state.hs) rgb = hsToRgb(state.hs[0], state.hs[1]);
  else if (state.kelvin) rgb = kelvinToRgb(state.kelvin);
  else rgb = kelvinToRgb(3000);
  const [, C, h] = rgbToOklch(rgb);
  return { h, c: C };
}

// Lit tones for a light card. The level region is where the light reaches (brightness),
// the base is the rest of the lit card. Both stay light enough for dark ink at 4.5:1.
export function litTones(light, theme = 'light') {
  const t = TONES[theme];
  const { h, c } = lightColour(light);
  const base = ok(t.litBase, Math.min(c * (theme === 'dark' ? 0.5 : 0.3), theme === 'dark' ? 0.06 : CHROMA.litBase), h);
  const level = ok(t.litLevel, Math.min(c * 0.7, CHROMA.litLevel), h);
  const ink = ok(t.litInk, Math.min(c * 0.25, 0.045), h);
  const ink2 = ok(t.litInk + 0.14, Math.min(c * 0.3, 0.05), h);
  const glow = ok(theme === 'light' ? 0.93 : 0.8, Math.min(c, CHROMA.litLevel), h);
  return { base, level, ink, ink2, glow, h, c, minContrast: Math.min(contrast(ink, base), contrast(ink, level)) };
}

// Mix of several lights for a room (room card glow and room-light switch).
export function roomLightTones(lights, theme) {
  const on = lights.filter((l) => l.on);
  if (!on.length) return null;
  // average in OKLab-ish space using hue vectors weighted by brightness
  let x = 0, y = 0, w = 0, cc = 0;
  for (const l of on) {
    const { h, c } = lightColour(l);
    const wt = (l.brightness ?? 100) / 100;
    x += Math.cos((h * Math.PI) / 180) * wt; y += Math.sin((h * Math.PI) / 180) * wt;
    cc += c * wt; w += wt;
  }
  const h = ((Math.atan2(y, x) * 180) / Math.PI + 360) % 360;
  const c = cc / w;
  const avgB = on.reduce((s, l) => s + (l.brightness ?? 100), 0) / on.length;
  const t = TONES[theme];
  return {
    level: avgB / 100,
    base: ok(t.litBase, Math.min(c * (theme === 'dark' ? 0.5 : 0.3), theme === 'dark' ? 0.06 : CHROMA.litBase), h),
    lit: ok(t.litLevel, Math.min(c * 0.7, CHROMA.litLevel), h),
    ink: ok(t.litInk, Math.min(c * 0.25, 0.045), h),
    glow: ok(theme === 'light' ? 0.94 : 0.86, Math.min(c * 1.2, 0.12), h),
    // the lit room-light switch: the strongest light tone, so lit reads at a glance in both themes
    switch: ok(theme === 'light' ? 0.86 : 0.9, Math.min(c * 1.2, 0.12), h),
    h, c
  };
}
