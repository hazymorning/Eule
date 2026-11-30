// Colour maths for direction C: OKLab/OKLCH <-> sRGB, WCAG contrast, light colours.
// Reference: Björn Ottosson, "A perceptual color space for image processing" (2020),
// https://bottosson.github.io/posts/oklab/ ; WCAG 2.2 relative luminance and contrast ratio.

const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));

function srgbToLinear(c) {
  return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
}
function linearToSrgb(c) {
  return c <= 0.0031308 ? 12.92 * c : 1.055 * Math.pow(c, 1 / 2.4) - 0.055;
}

export function oklabToLinear([L, a, b]) {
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
export function linearToOklab([r, g, b]) {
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

export function oklchToOklab([L, C, h]) {
  const r = (h * Math.PI) / 180;
  return [L, C * Math.cos(r), C * Math.sin(r)];
}
export function oklabToOklch([L, a, b]) {
  const C = Math.hypot(a, b);
  let h = (Math.atan2(b, a) * 180) / Math.PI;
  if (h < 0) h += 360;
  return [L, C, h];
}

function inGamut(lin) {
  return lin.every((c) => c >= -1e-4 && c <= 1 + 1e-4);
}

// OKLCH -> sRGB 0..1, reducing chroma until the colour is in gamut (keeps L and h).
export function oklchToRgb([L, C, h]) {
  let c = C;
  let lin = oklabToLinear(oklchToOklab([L, c, h]));
  let guard = 0;
  while (!inGamut(lin) && guard < 60) {
    c *= 0.95;
    lin = oklabToLinear(oklchToOklab([L, c, h]));
    guard++;
  }
  return lin.map((x) => clamp(linearToSrgb(clamp(x))));
}

export function rgbToOklch([r, g, b]) {
  return oklabToOklch(linearToOklab([r, g, b].map(srgbToLinear)));
}

export function hex(rgb) {
  return (
    '#' +
    rgb
      .map((x) => Math.round(clamp(x) * 255).toString(16).padStart(2, '0'))
      .join('')
  );
}
export function rgbFromHex(h) {
  const s = h.replace('#', '');
  return [0, 2, 4].map((i) => parseInt(s.slice(i, i + 2), 16) / 255);
}

// The one entry point used by the palette: OKLCH triple -> '#rrggbb'.
export function ok(L, C, h) {
  return hex(oklchToRgb([L, C, h]));
}

export function luminance(rgb) {
  const [r, g, b] = rgb.map(srgbToLinear);
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}
export function contrast(hexA, hexB) {
  const a = luminance(rgbFromHex(hexA));
  const b = luminance(rgbFromHex(hexB));
  const [hi, lo] = a > b ? [a, b] : [b, a];
  return (hi + 0.05) / (lo + 0.05);
}

// Colour temperature (Kelvin) -> sRGB 0..1. Tanner Helland's fit of the Planckian locus,
// good to a few percent between 1000 K and 40000 K; we only need its hue and chroma.
export function kelvinToRgb(k) {
  const t = k / 100;
  let r, g, b;
  if (t <= 66) {
    r = 255;
    g = 99.4708025861 * Math.log(t) - 161.1195681661;
    b = t <= 19 ? 0 : 138.5177312231 * Math.log(t - 10) - 305.0447927307;
  } else {
    r = 329.698727446 * Math.pow(t - 60, -0.1332047592);
    g = 288.1221695283 * Math.pow(t - 60, -0.0755148492);
    b = 255;
  }
  return [r, g, b].map((x) => clamp(x / 255));
}

// Hue/saturation as Home Assistant reports them (h 0..360, s 0..100) -> sRGB 0..1.
export function hsToRgb(h, s) {
  const S = s / 100, V = 1;
  const f = (n) => {
    const k = (n + h / 60) % 6;
    return V - V * S * Math.max(0, Math.min(k, 4 - k, 1));
  };
  return [f(5), f(3), f(1)];
}
