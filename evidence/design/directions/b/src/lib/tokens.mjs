// Named tokens for direction B. Every dimension in the mockups comes from here.
export const FONT_DIR = '/tmp/zuhause/direction-b/vendor/figtree/package/files';

export const space = { s1: 4, s2: 8, s3: 12, s4: 16, s5: 20, s6: 24, s7: 28, s8: 32, s10: 40, s12: 48, s16: 64 };

export const layout = {
  phoneW: 412, phoneH: 915, statusBar: 32, navBar: 24,
  margin: 16, gap: 12, sectionGap: 28, labelGap: 12,
  cardSmall: [184, 124], cardWide: [380, 124], cardLarge: [380, 260],
  roomCard: [304, 320], roomCardPeek: 64, allRoomsTile: [184, 200],
  roomSharpZone: 300, settleRamp: 120,
};

export const radius = { control: 16, card: 22, room: 30, sheet: 32, pill: 999 };

export const stroke = { icon: 1.75, focus: 2, editOutline: 1.5, divider: 1 };

export const iconSize = { inline: 20, card: 28, header: 24, hero: 32 };

export const touch = { min: 48, main: 64 };

// one family: Figtree (OFL 1.1). size / line height in sp, weight, tracking in em
export const type = {
  display:   { size: 34, line: 40, weight: 620, track: -0.018 },
  headline:  { size: 26, line: 32, weight: 600, track: -0.012 },
  title:     { size: 20, line: 26, weight: 600, track: -0.006 },
  figure:    { size: 30, line: 34, weight: 520, track: -0.02 },
  figureXL:  { size: 56, line: 60, weight: 480, track: -0.03 },
  name:      { size: 16, line: 21, weight: 600, track: 0 },
  body:      { size: 16, line: 22, weight: 430, track: 0 },
  label:     { size: 14, line: 19, weight: 520, track: 0.004 },
  section:   { size: 15, line: 20, weight: 620, track: 0.006 },
  greeting:  { size: 16, line: 22, weight: 520, track: 0.004 },
};

export const elevation = {
  flat: 'none',
  lifted: '0 14px 34px rgba(20,16,10,0.26), 0 2px 6px rgba(20,16,10,0.18)', // only a card being dragged
};

export const blur = { settle: 32, sheetBackdrop: 0 };
export const scrim = { sheetLight: 0.38, sheetDark: 0.58, roomCardText: 0.74, editDim: 0.18, photoSettleLight: 0.70, photoSettleDark: 0.72 };

export const motion = {
  roomTransition: 'spring(stiffness 380, damping ratio 0.86) ~ 420 ms',
  stateChange: '160 ms, cubic-bezier(0.2, 0, 0, 1)',
  press: '90 ms to scale 0.97, release spring(stiffness 700, damping ratio 0.7)',
  sheet: 'spring(stiffness 500, damping ratio 0.9) ~ 320 ms',
};

function t(name) {
  const s = type[name];
  return `font-size:${s.size}px;line-height:${s.line}px;font-weight:${s.weight};letter-spacing:${s.track}em;`;
}

export function baseCss(fontScale = 1) {
  const ts = Object.keys(type)
    .map((k) => {
      const s = type[k];
      return `.t-${k}{font-size:${s.size * fontScale}px;line-height:${s.line * fontScale}px;font-weight:${s.weight};letter-spacing:${s.track}em;}`;
    })
    .join('\n');
  return `
@font-face{font-family:'Figtree';src:url('file://${FONT_DIR}/figtree-latin-wght-normal.woff2') format('woff2');font-weight:300 900;unicode-range:U+0000-00FF,U+0131,U+0152-0153,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+0304,U+0308,U+0329,U+2000-206F,U+20AC,U+2122,U+2191,U+2193,U+2212,U+2215,U+FEFF,U+FFFD;}
@font-face{font-family:'Figtree';src:url('file://${FONT_DIR}/figtree-latin-ext-wght-normal.woff2') format('woff2');font-weight:300 900;}
*{box-sizing:border-box;margin:0;padding:0}
html,body{background:#888;}
body{font-family:'Figtree',sans-serif;-webkit-font-smoothing:antialiased;font-feature-settings:'tnum' 0;}
.num{font-variant-numeric:tabular-nums;}
${ts}
.ic{display:block;flex:none}
.screen{position:relative;width:${layout.phoneW}px;height:${layout.phoneH}px;overflow:hidden;}
.layer{position:absolute;inset:0}
.clip2{display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}
.clip1{white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
`;
}
export { t as typeCss };
