// Direction E components: every value below is a named token (see direction.md).
'use strict';
const fs = require('fs');
const C = require('./color.js');

const ASSETS = '/tmp/zuhause/direction-e';
const PHOTOS = '/tmp/zuhause/photos/use';
const ICON_DIR = `${ASSETS}/icons/pkg/package/icons`;

// ---------- tokens ----------
const TOK = {
  space: { s1: 4, s2: 8, s3: 12, s4: 16, s5: 20, s6: 24, s8: 32, s10: 40, s12: 48, s16: 64 },
  margin: 20, gap: 12,
  card: { small: 104, large: 220, radius: 20, padX: 16, padY: 14 },
  room: { width: 300, height: 236, radius: 28, peek: 80 },
  sheet: { radius: 28 },
  touch: { min: 48, main: 64 },
  icon: { inline: 20, card: 24, wide: 28, large: 32, stroke: 1.75 },
  // text styles: size / line height / weight / tracking (em)
  text: {
    display: [30, 36, 600, -0.012], headline: [34, 40, 600, -0.015], title: [24, 30, 600, -0.01],
    value: [28, 32, 500, -0.01], name: [17, 22, 600, 0], body: [16, 22, 400, 0], state: [15, 20, 400, 0.005],
    label: [15, 20, 600, 0.01], small: [14, 18, 500, 0.01], big: [44, 48, 500, -0.02],
  },
};

// ---------- icons (Lucide, one stroke weight at every size) ----------
const iconCache = {};
function icon(name, size = TOK.icon.card, extra = '') {
  if (!iconCache[name]) {
    const raw = fs.readFileSync(`${ICON_DIR}/${name}.svg`, 'utf8');
    iconCache[name] = raw.replace(/<!--.*?-->/s, '').replace(/^[\s\S]*?<svg[^>]*>/, '').replace(/<\/svg>\s*$/, '');
  }
  const sw = (TOK.icon.stroke * 24) / size; // constant rendered stroke of 1.75 dp
  return `<svg class="icon ${extra}" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw.toFixed(3)}" stroke-linecap="round" stroke-linejoin="round">${iconCache[name]}</svg>`;
}

// ---------- numbers and copy ----------
const minus = (s) => s.replace('-', '−');
function num(n, lang, d = 1) {
  const s = Number(n).toFixed(d);
  return minus(lang === 'de' ? s.replace('.', ',') : s);
}
function roundHalfAway(n) { return Math.sign(n) * Math.round(Math.abs(n)); }
const deg = (n, lang, d = 1) => `${num(n, lang, d)}°`;
const pctTxt = (n, lang) => (lang === 'de' ? `${n} %` : `${n}%`);

const COPY = {
  en: {
    on: 'On', off: 'Off', open: 'Open', closed: 'Closed', locked: 'Locked', unlocked: 'Unlocked', playing: 'Playing', paused: 'Paused', idle: 'Nothing playing',
    motion: 'Motion', noMotion: 'No motion', unreachable: 'Not reachable', noResponse: 'Light didn’t respond', noResponseGeneric: 'Didn’t respond',
    heatingTo: (t) => `Heating to ${t}`, setTo: (t) => `Set to ${t}`, coverOpen: (p) => `${p} open`, holdUnlock: 'Hold to unlock', keepHolding: 'Keep holding',
    unlocking: 'Unlocking', still: 'Still', favourites: 'Favourites', rooms: 'Rooms', allRooms: 'All rooms', lightsOn: (n) => (n === 1 ? '1 light on' : `${n} lights on`),
    lightsOff: 'Lights off', lightOff: 'Light off', ofOn: (a, b) => `${a} of ${b} on`, lights: 'Lights', starting: 'Starting', done: 'Done', switching: 'Switching on',
    days: ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'], tv: 'Live TV',
    cond: { cloudy: 'Cloudy', rainy: 'Rain', partlycloudy: 'Partly cloudy', sunny: 'Sunny', snowy: 'Snow', fog: 'Fog', 'snowy-rainy': 'Sleet' },
  },
  de: {
    on: 'An', off: 'Aus', open: 'Offen', closed: 'Zu', locked: 'Abgeschlossen', unlocked: 'Aufgeschlossen', playing: 'Spielt', paused: 'Pausiert', idle: 'Spielt nichts',
    motion: 'Bewegung', noMotion: 'Keine Bewegung', unreachable: 'Nicht erreichbar', noResponse: 'Lampe reagiert nicht', noResponseGeneric: 'Reagiert nicht',
    heatingTo: (t) => `Heizt auf ${t}`, setTo: (t) => `Soll ${t}`, coverOpen: (p) => `${p} offen`, holdUnlock: 'Zum Aufschließen halten', keepHolding: 'Weiter halten',
    unlocking: 'Schließt auf', still: 'Standbild', favourites: 'Favoriten', rooms: 'Räume', allRooms: 'Alle Räume', lightsOn: (n) => (n === 1 ? '1 Licht an' : `${n} Lichter an`),
    lightsOff: 'Licht aus', lightOff: 'Licht aus', ofOn: (a, b) => `${a} von ${b} an`, lights: 'Licht', starting: 'Startet', done: 'Erledigt', switching: 'Schaltet ein',
    days: ['So', 'Mo', 'Di', 'Mi', 'Do', 'Fr', 'Sa'], tv: 'Live-TV',
    cond: { cloudy: 'Bewölkt', rainy: 'Regen', partlycloudy: 'Wolkig', sunny: 'Sonnig', snowy: 'Schnee', fog: 'Nebel', 'snowy-rainy': 'Schneeregen' },
  },
};
const WX_ICON = { cloudy: 'cloud', rainy: 'cloud-rain', partlycloudy: 'cloud-sun', sunny: 'sun', snowy: 'cloud-snow', fog: 'cloud-fog', 'snowy-rainy': 'cloud-snow', 'clear-night': 'moon' };

// ---------- palettes as CSS custom properties ----------
function themeVars({ room, accent = 'lamp', theme }) {
  const p = C.roomPalette({ h: room.h, cs: room.cs, theme });
  const a = C.accentPalette({ accent, theme });
  const w = C.warningPalette(theme, [p.panel, p.sheet, p.wallTop, p.wallBottom, p.panelPressed]);
  const neutralLit = C.oklch(theme === 'light' ? 0.95 : 0.76, 0.006, room.h);
  const neutralFill = C.oklch(theme === 'light' ? 0.885 : 0.69, 0.008, room.h);
  const v = {
    wallTop: p.wallTop, wallBottom: p.wallBottom, panel: p.panel, panelPressed: p.panelPressed, sheet: p.sheet, field: p.field,
    cardTop: p.cardTop, cardBottom: p.cardBottom, ink: p.ink, ink2: p.ink2, line: p.line, outline: p.outline,
    lit: a.lit, litFill: a.litFill, litPressed: a.litPressed, litInk: a.litInk, accentInk: a.accentInk, action: a.action, onAction: a.onAction, mark: a.mark,
    litOff: neutralLit, fillOff: neutralFill, warnInk: w.warnInk, warnSurface: w.warnSurface, onWarn: w.onWarn,
    blind: C.oklch(theme === 'light' ? 0.885 : 0.84, 0.008, room.h),
    warnOnLit: C.solveInk(0.5, 0.17, C.WARNING_HUE, [a.lit, a.litFill, a.litPressed, neutralLit], 4.6, -1),
    scrim: theme === 'light' ? 'rgba(24,20,16,0.36)' : 'rgba(0,0,0,0.55)',
    wallTopA: C.rgba(p.wallTop, theme === 'light' ? 0.76 : 0.8), wallBottomA: C.rgba(p.wallBottom, theme === 'light' ? 0.82 : 0.82),
    wallTopH: C.rgba(p.wallTop, theme === 'light' ? 0.6 : 0.62), wallBottomH: C.rgba(p.wallBottom, theme === 'light' ? 0.7 : 0.7),
  };
  return { css: Object.entries(v).map(([k, x]) => `--${k}:${x}`).join(';'), v, p, a };
}

// ---------- base CSS ----------
function baseCss(fs = 1) {
  const t = (name) => {
    const [s, lh, w, tr] = TOK.text[name];
    return `font-size:${s * fs}px;line-height:${lh * fs}px;font-weight:${w};letter-spacing:${tr}em;`;
  };
  return `
@font-face{font-family:'Figtree';src:url('file://${ASSETS}/fonts/figtree-latin.woff2') format('woff2');font-weight:300 900;unicode-range:U+0000-00FF,U+0131,U+0152-0153,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+0304,U+0308,U+0329,U+2000-206F,U+20AC,U+2122,U+2191,U+2193,U+2212,U+2215,U+FEFF,U+FFFD;}
@font-face{font-family:'Figtree';src:url('file://${ASSETS}/fonts/figtree-latin-ext.woff2') format('woff2');font-weight:300 900;unicode-range:U+0100-02BA,U+02BD-02C5,U+02C7-02CC,U+02CE-02D7,U+02DD-02FF,U+1E00-1E9F,U+20A0-20AB,U+20AD-20C4,U+2113,U+A720-A7FF;}
*{box-sizing:border-box;margin:0;padding:0}
html,body{background:#888}
body{font-family:'Figtree',sans-serif;-webkit-font-smoothing:antialiased;font-feature-settings:'tnum' 0;}
.t-display{${t('display')}} .t-headline{${t('headline')}} .t-title{${t('title')}} .t-value{${t('value')}}
.t-name{${t('name')}} .t-body{${t('body')}} .t-state{${t('state')}} .t-label{${t('label')}} .t-small{${t('small')}} .t-big{${t('big')}}
.num{font-variant-numeric:tabular-nums}
.icon{display:block;flex:none}
.phone{position:relative;width:412px;height:915px;overflow:hidden;color:var(--ink);background:var(--wallBottom)}
.phone.tall{height:auto;min-height:915px}
.bd{position:absolute;inset:0;background:linear-gradient(180deg,var(--wallTop) 0%,var(--wallBottom) 100%)}
.phone.tall .bd{position:absolute}
.bd-photo{position:absolute;inset:-60px;background-size:cover;background-position:center;filter:blur(30px) saturate(0.85);}
.bd-tone{position:absolute;inset:0;background:linear-gradient(180deg,var(--wallTopA),var(--wallBottomA))}
.bd-photo.home{filter:blur(22px) saturate(.95)}
.bd-tone.home{background:linear-gradient(180deg,var(--wallTopH),var(--wallBottomH))}
.bd-sharpwrap{position:absolute;left:0;right:0;top:0;height:360px;-webkit-mask-image:linear-gradient(180deg,#000 0%,#000 42%,transparent 100%);}
.bd-sharp{position:absolute;inset:0;background-size:cover;background-position:center 35%;}
.bd-sharp-tone{position:absolute;inset:0;background:linear-gradient(180deg,rgba(0,0,0,0) 0%,rgba(0,0,0,0) 28%,var(--wallTopA) 62%,var(--wallTopA) 100%)}
.bd-topscrim{position:absolute;left:0;right:0;top:0;height:72px;background:linear-gradient(180deg,rgba(0,0,0,.34),rgba(0,0,0,0))}
.statusbar{position:absolute;left:0;right:0;top:0;height:32px;display:flex;align-items:center;justify-content:space-between;padding:0 20px 0 24px;z-index:20;color:var(--ink);font-size:14px;font-weight:600;letter-spacing:.01em}
.statusbar.light{color:#fff}
.statusbar .sys{display:flex;gap:6px;align-items:center}
.navbar{position:absolute;left:0;right:0;bottom:0;height:24px;z-index:20;display:flex;justify-content:center;align-items:center}
.navbar span{width:108px;height:4px;border-radius:2px;background:var(--ink);opacity:.5}
.scroll{position:relative;z-index:1;padding:32px 20px 24px}

/* header */
.greeting{color:var(--ink2);padding-top:12px;display:flex;align-items:center;justify-content:space-between;min-height:24px}
.status{margin-top:4px}
.status a{display:block;min-height:48px;padding:6px 0;color:var(--ink);text-decoration:none}
.status a .icon{color:var(--ink2);display:inline-block;vertical-align:-0.06em;margin-left:6px}
.status .quiet{min-height:48px;display:flex;align-items:center}
.label-row{display:flex;align-items:center;justify-content:space-between;min-height:40px;margin-top:20px;color:var(--ink2)}
.label-row .link{display:flex;align-items:center;gap:2px;color:var(--ink);min-height:48px;padding-left:12px}

/* grid */
.grid{display:grid;grid-template-columns:1fr 1fr;gap:${TOK.gap}px}
.grid.one{grid-template-columns:1fr}
.group-title{color:var(--ink2);min-height:40px;display:flex;align-items:flex-end;padding-bottom:10px;margin-top:20px}

/* card */
.card{position:relative;border-radius:${TOK.card.radius}px;min-height:${TOK.card.small}px;padding:${TOK.card.padY}px ${TOK.card.padX}px;display:flex;flex-direction:column;justify-content:space-between;gap:8px;background:var(--panel);color:var(--ink);overflow:hidden}
.card.size-wide{grid-column:span 2}
.card.size-large{grid-column:span 2;min-height:${TOK.card.large * Math.max(1, fs * 0.85)}px;padding:18px 20px}
.card .fill{position:absolute;left:0;top:0;bottom:0;background:var(--litFill)}
.card .band{position:absolute;left:0;right:0;top:0;background:var(--blind)}
.card .band:after{content:'';position:absolute;left:0;right:0;bottom:0;height:2px;background:var(--litInk);opacity:.18}
.card>*:not(.fill):not(.band):not(.still):not(.scrimb):not(.handle):not(.dash){position:relative}
.card .top{display:flex;align-items:flex-start;justify-content:space-between;min-height:28px}
.card .top .icon{margin-top:2px}
.card .aside{text-align:right}
.card .name{${t('name')}}
.card .state{${t('state')};color:var(--ink2);display:flex;align-items:center;gap:6px}
.card.size-large .name{${t('title')}}
.card .handle{position:absolute;top:4px;right:4px;width:48px;height:48px;display:flex;align-items:center;justify-content:center}
.card .handle i{width:36px;height:36px;border-radius:18px;display:flex;align-items:center;justify-content:center;background:color-mix(in oklab,currentColor 10%,transparent)}
.card.lit{background:var(--lit);color:var(--litInk)}
.card.lit .state{color:var(--litInk)}
.card.lit .icon.main{color:var(--accentInk)}
.card.pressed{transform:scale(.97);background:var(--panelPressed)}
.card.lit.pressed{background:var(--litPressed)}
.card.disabled{background:var(--panel)}
.card.disabled.lit{background:var(--litOff);color:var(--litInk)}
.card.disabled.lit .fill{background:var(--fillOff)}
.card.disabled.lit .state{color:var(--litInk)}
.card.disabled .icon.main{color:var(--ink2)}
.card.disabled.lit .icon.main{color:var(--litInk)}
.card.unavailable{background:transparent;box-shadow:inset 0 0 0 1.5px var(--outline);background-image:none}
.card.unavailable .dash{position:absolute;inset:0;border-radius:${TOK.card.radius}px;border:1.5px dashed var(--outline)}
.card.unavailable{box-shadow:none}
.card.unavailable .icon.main{color:var(--ink2)}
.card.error{box-shadow:inset 0 0 0 2px var(--warnInk)}
.card.error .state{color:var(--warnInk);font-weight:600}
.card.lit.error{box-shadow:inset 0 0 0 2px var(--warnOnLit)}
.card.lit.error .state{color:var(--warnOnLit)}
.card.lit.error .warnicon{color:var(--warnOnLit)!important}
.card.warn{background:var(--warnSurface);color:var(--onWarn)}
.card.warn .state,.card.warn .icon.main{color:var(--onWarn)}
.ring{width:16px;height:16px;flex:none}
.card .art{width:64px;height:64px;border-radius:12px;background-size:cover;background-position:center;flex:none}
.card .still{position:absolute;inset:0;background-size:cover;background-position:center}
.card .scrimb{position:absolute;left:0;right:0;bottom:0;height:70%;background:linear-gradient(180deg,rgba(10,10,10,0),rgba(10,10,10,.72))}
.card.camera{color:#fff;justify-content:flex-end}
.card.camera .state{color:rgba(255,255,255,.92)}
.card .bigv{${t('value')}}
.card.size-large .bigv{${t('big')}}
.card .sub{${t('state')};color:inherit;opacity:1}
.card.edit{outline:0}

/* room card */
.roomrow{display:flex;gap:${TOK.gap}px;margin:0 -20px;padding:0 20px;overflow:visible}
.roomcard{position:relative;flex:none;width:${TOK.room.width}px;min-height:${TOK.room.height * Math.max(1, fs * 0.8)}px;border-radius:${TOK.room.radius}px;overflow:hidden;color:var(--ink);background:linear-gradient(160deg,var(--cardTop) 0%,var(--cardBottom) 100%);display:flex;flex-direction:column;justify-content:flex-end;padding:20px 18px 18px 22px}
.roomcard .photo{position:absolute;inset:0;background-size:cover;background-position:center}
.roomcard .pscrim{position:absolute;inset:0;background:linear-gradient(180deg,rgba(12,10,8,0) 0%,rgba(12,10,8,0) 30%,rgba(12,10,8,.62) 62%,rgba(12,10,8,.78) 100%)}
.roomcard.photo-face{color:#fff}
.roomcard>*:not(.photo):not(.pscrim){position:relative}
.roomcard .meta{color:var(--ink2);margin-top:2px}
.roomcard .info{min-width:0}
.roomcard.photo-face .meta{color:rgba(255,255,255,.94)}
.roomcard .bottom{display:flex;align-items:flex-end;justify-content:space-between;gap:12px}
.roomlight{width:64px;height:64px;border-radius:32px;display:flex;align-items:center;justify-content:center;flex:none;background:var(--panel);color:var(--ink)}
.roomlight.lit{background:var(--lit);color:var(--accentInk)}
.offline .roomlight.lit{background:var(--litOff);color:var(--litInk)}
.roomcard.photo-face .roomlight:not(.lit){background:#2b2724;color:#fff}

/* weather */
.weather{margin-top:16px;border-radius:${TOK.card.radius}px;background:var(--panel);padding:14px 16px;display:flex;justify-content:space-between;align-items:center;gap:12px;min-height:96px}
.weather .now{display:flex;align-items:center;gap:12px}
.weather .days{display:flex;gap:2px}
.weather .day{width:46px;display:flex;flex-direction:column;align-items:center;gap:3px}
.weather .day .lo{color:var(--ink2)}

/* room screen */
.topbar{display:flex;align-items:center;justify-content:space-between;height:56px;margin:0 -8px}
.iconbtn{width:48px;height:48px;border-radius:24px;display:flex;align-items:center;justify-content:center;color:var(--ink)}
.iconbtn.solid{background:var(--panel)}
.roomlightbar{position:relative;margin-top:20px;border-radius:${TOK.card.radius}px;min-height:80px;background:var(--panel);display:flex;align-items:center;gap:14px;padding:0 20px;overflow:hidden}
.roomlightbar.lit{background:var(--lit);color:var(--litInk)}
.roomlightbar.lit .icon.main{color:var(--accentInk)}
.roomlightbar .fill{position:absolute;left:0;top:0;bottom:0;background:var(--litFill)}
.roomlightbar>*:not(.fill){position:relative}
.roomlightbar .pc{margin-left:auto}
.roomlightbar.hidebar{visibility:hidden}

/* sheet */
.sheet-scrim{position:absolute;inset:0;background:var(--scrim);z-index:30}
.sheet{position:absolute;left:0;right:0;bottom:0;z-index:31;background:var(--sheet);border-radius:${TOK.sheet.radius}px ${TOK.sheet.radius}px 0 0;padding:0 20px 40px;color:var(--ink)}
.sheet .grab{height:28px;display:flex;justify-content:center;align-items:center}
.sheet .grab span{width:40px;height:4px;border-radius:2px;background:var(--ink2);opacity:.5}
.sheet .head{display:flex;align-items:flex-start;justify-content:space-between;gap:12px;margin-bottom:16px}
.sheet .sub{color:var(--ink2)}
.sheet h3{${t('label')};color:var(--ink2);margin:22px 0 10px}
.slab{position:relative;border-radius:22px;min-height:96px;background:var(--panel);overflow:hidden;display:flex;align-items:center;gap:14px;padding:0 22px}
.slab.lit{background:var(--lit);color:var(--litInk)}
.slab .fill{position:absolute;left:0;top:0;bottom:0;background:var(--litFill)}
.slab .knob{position:absolute;top:22px;bottom:22px;width:4px;border-radius:2px;background:var(--litInk);opacity:.55}
.slab>*:not(.fill):not(.knob){position:relative}
.slab .pc{margin-left:auto}
.swatches{display:flex;gap:8px;justify-content:space-between}
.swatch{display:flex;flex-direction:column;align-items:center;gap:6px;width:60px}
.swatch .dot{width:52px;height:52px;border-radius:26px;box-shadow:inset 0 0 0 1px rgba(0,0,0,.08)}
.swatch.sel .dot{box-shadow:0 0 0 3px var(--sheet),0 0 0 6px var(--mark)}
.swatch .lab{color:var(--ink2)}
.swatch.sel .lab{color:var(--ink);font-weight:600}
.strip{position:relative;height:48px;border-radius:24px}
.strip .thumb{position:absolute;top:-4px;width:56px;height:56px;margin-left:-28px;border-radius:28px;box-shadow:0 0 0 4px var(--sheet),0 0 0 5px rgba(0,0,0,.12)}
.btn{min-height:48px;border-radius:999px;padding:0 20px;display:inline-flex;align-items:center;justify-content:center;gap:8px;background:var(--panel);color:var(--ink);${t('name')}}
.btn.main{background:var(--action);color:var(--onAction)}
.btn.big{min-height:64px;min-width:64px;padding:0 22px}
.btn.round{width:64px;padding:0}
.seg{display:flex;gap:6px;background:var(--field);border-radius:999px;padding:4px}
.seg>div{flex:1;min-height:48px;border-radius:999px;display:flex;align-items:center;justify-content:center;gap:6px;${t('name')};color:var(--ink)}
.seg>div.sel{background:var(--action);color:var(--onAction)}
.field{min-height:56px;border-radius:16px;background:var(--field);display:flex;align-items:center;gap:10px;padding:0 16px;${t('body')}}
.notice{position:absolute;left:12px;right:12px;bottom:36px;z-index:25;border-radius:20px;background:var(--ink);color:var(--wallTop);min-height:56px;display:flex;align-items:center;gap:12px;padding:0 16px;${t('body')}}
.notice .icon{color:var(--wallTop)}

/* edit mode */
.editbar{position:absolute;left:0;right:0;bottom:0;z-index:24;background:var(--sheet);border-radius:28px 28px 0 0;padding:10px 8px 30px;display:flex;justify-content:space-around}
.editbar .it{width:76px;min-height:64px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;color:var(--ink);text-align:center}
.ctl{position:absolute;z-index:3;width:48px;height:48px;display:flex;align-items:center;justify-content:center}
.ctl i{width:32px;height:32px;border-radius:16px;background:var(--sheet);color:var(--ink);display:flex;align-items:center;justify-content:center;box-shadow:0 0 0 1px var(--line)}
.editwrap{position:relative}
.lifted{transform:scale(1.04) rotate(0deg);box-shadow:0 14px 30px rgba(0,0,0,.22),0 2px 6px rgba(0,0,0,.12);z-index:5}
.slot{border-radius:${TOK.card.radius}px;border:2px dashed var(--outline);min-height:${TOK.card.small}px}
.ghost{opacity:.55}
.hiddenmark{position:absolute;inset:0;border-radius:${TOK.card.radius}px;border:1.5px dashed var(--outline)}
.caption{font-size:13px;line-height:16px;font-weight:600;color:#3d3a36;letter-spacing:.01em}
`;
}

// ---------- pieces ----------
function statusbar(time = '18:40', light = false) {
  return `<div class="statusbar ${light ? 'light' : ''}" data-nocheck>${time}<span class="sys">${icon('wifi', 16)}${icon('battery-medium', 18)}</span></div>`;
}
const navbar = () => `<div class="navbar" data-nocheck><span></span></div>`;

function ring(p = 0.35, cls = '') {
  const r = 6.5, c = 2 * Math.PI * r;
  return `<svg class="ring ${cls}" viewBox="0 0 16 16"><circle cx="8" cy="8" r="${r}" fill="none" stroke="currentColor" stroke-opacity=".25" stroke-width="2"/><circle cx="8" cy="8" r="${r}" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-dasharray="${c * p} ${c}" transform="rotate(-90 8 8)"/></svg>`;
}

// state line text for a card
function stateText(c, lang, opts = {}) {
  const L = COPY[lang];
  if (c.ui === 'unavailable') return L.unreachable;
  switch (c.type) {
    case 'light': return c.on ? (c.dimmable ? pctTxt(c.brightness, lang) : L.on) : L.off;
    case 'switch': return c.on ? (c.power ? `${L.on} · ${c.power.replace('.', lang === 'de' ? ',' : '.')}` : L.on) : L.off;
    case 'climate': return c.action === 'heating' ? L.heatingTo(deg(c.target, lang, c.target % 1 ? 1 : 0)) : c.mode === 'off' ? L.off : L.setTo(deg(c.target, lang, c.target % 1 ? 1 : 0));
    case 'cover': return c.position >= 100 ? L.open : c.position <= 0 ? L.closed : L.coverOpen(pctTxt(c.position, lang));
    case 'media': return c.mstate === 'playing' ? (c.title || L.playing) : c.mstate === 'paused' ? L.paused : c.mstate === 'on' ? (c.source === 'Live TV' ? L.tv : L.on) : c.mstate === 'off' ? L.off : L.idle;
    case 'detector':
      if (['motion', 'occupancy'].includes(c.kind)) return c.on ? L.motion : L.noMotion;
      return c.on ? L.open : L.closed;
    case 'lock': return c.on ? L.unlocked : L.locked;
    case 'sensor': return '';
    case 'generic': return c.text || (c.on ? L.on : L.off);
    case 'scene': return '';
    case 'camera': return `${L.still} · ${c.time || ''}`;
    default: return '';
  }
}

function cardIcon(c) {
  if (c.type === 'detector') {
    if (['door', 'garage_door'].includes(c.kind)) return c.on ? 'door-open' : 'door-closed';
    if (c.kind === 'window') return 'grid-2x2';
    if (c.kind === 'smoke') return 'alarm-smoke';
    if (c.kind === 'moisture') return 'droplets';
    return 'footprints';
  }
  if (c.type === 'lock') return c.on ? 'lock-open' : 'lock';
  if (c.type === 'climate' && c.icon === 'heater') return c.on ? 'flame' : 'thermometer';
  if (c.type === 'media' && c.icon === 'speaker') return 'speaker';
  return c.icon || 'circle';
}

// One card. opts: lang, ui ('rest','pressed','pending','error','disabled','unavailable'), room (for favourites), hold (0..1)
function cardHtml(c, opts = {}) {
  const lang = opts.lang || 'en';
  const L = COPY[lang];
  const ui = opts.ui || c.ui || 'rest';
  const size = opts.size || c.size || 'small';
  const isize = size === 'large' ? TOK.icon.large : size === 'wide' ? TOK.icon.wide : TOK.icon.card;
  let cls = ['card', `size-${size}`, c.type];
  let lit = !!c.on && ui !== 'unavailable';
  if (c.type === 'scene' || c.type === 'sensor' || c.type === 'camera') lit = false;
  if (c.type === 'scene' && (ui === 'pending' || opts.done)) lit = true;
  let state = opts.stateOverride != null ? opts.stateOverride : stateText(ui === 'unavailable' ? { ...c, ui } : c, lang, opts);
  if (opts.room && c.type !== 'camera') state = state ? `${opts.room} · ${state}` : opts.room;
  let inner = '';
  let fill = '';
  if (lit && c.type === 'light' && c.dimmable) fill = `<div class="fill" style="width:${Math.max(c.brightness, 3)}%"></div>`;
  if (lit && c.type === 'cover' && c.position < 100) fill = `<div class="band" style="height:${100 - c.position}%"></div>`;
  if (c.type === 'lock' && opts.hold != null) { fill = `<div class="fill" style="width:${Math.round(opts.hold * 100)}%"></div>`; }
  if (c.type === 'lock' && opts.hold != null && opts.hold < 1) lit = true;
  if (lit) cls.push('lit');
  if (ui === 'pressed') cls.push('pressed');
  if (ui === 'disabled') cls.push('disabled');
  if (ui === 'unavailable') cls.push('unavailable');
  if (ui === 'error') cls.push('error');
  if (c.type === 'detector' && c.on && ['smoke', 'moisture'].includes(c.kind)) cls.push('warn');
  let stateHtml = state;
  if (ui === 'pending') stateHtml = `${ring(0.35)}<span>${opts.pendingText || state}</span>`;
  if (ui === 'error') stateHtml = `<span>${c.type === 'light' ? L.noResponse : L.noResponseGeneric}</span>`;
  const hasHandle = !!c.details && !['unavailable', 'disabled', 'error'].includes(ui) && !opts.noHandle && c.type !== 'climate';
  const handle = hasHandle ? `<div class="handle" aria-label="details"><i>${icon('sliders-horizontal', 18)}</i></div>` : '';
  const topRight = ui === 'error' ? `<span class="warnicon" style="color:var(--warnInk)">${icon('triangle-alert', 22, 'essential')}</span>` : '';

  if (c.type === 'camera') {
    cls.push('camera');
    const st = ui === 'unavailable' ? '' : `<div class="still" style="background-image:url('${c.still}')"></div><div class="scrimb"></div>`;
    if (ui === 'unavailable') { cls = cls.filter((x) => x !== 'camera'); }
    inner = `${st}${ui === 'unavailable' ? '<div class="dash"></div><div class="top">' + icon('cctv', isize, 'main essential') + '</div>' : ''}<div class="text"><div class="name">${c.name}</div><div class="state">${ui === 'unavailable' ? L.unreachable : state}</div></div>`;
    return `<div class="${cls.join(' ')}" data-card="${c.id}">${inner}</div>`;
  }

  // right side of the top row
  let aside = '';
  if (c.type === 'climate' && ui !== 'unavailable') aside = `<div class="aside ${size === 'small' ? 't-title' : 't-headline'} num">${deg(c.current, lang)}</div>`;
  if (c.type === 'sensor' && size !== 'small') aside = '';
  if (c.type === 'light' && size !== 'small' && lit && c.dimmable) aside = `<div class="aside ${size === 'large' ? 't-big' : 't-title'} num" style="margin-right:${hasHandle ? 52 : 0}px">${pctTxt(c.brightness, lang)}</div>`;
  if (c.type === 'light' && size !== 'small' && lit && c.dimmable) stateHtml = ui === 'pending' ? stateHtml : (opts.room || L.on);

  let lead = icon(cardIcon(c), isize, 'main essential');
  if (c.type === 'media' && c.art && size !== 'small' && ui !== 'unavailable') lead = `<div class="art" style="background-image:url('${c.art}');${size === 'large' ? 'width:120px;height:120px;border-radius:16px' : ''}"></div>`;

  let textBlock;
  if (c.type === 'sensor') {
    const v = ui === 'unavailable' ? '' : `<div class="bigv num">${fmtValue(c, lang)}</div>`;
    textBlock = `<div class="text">${v}<div class="state">${ui === 'unavailable' ? c.name + ' · ' + L.unreachable : c.name}</div></div>`;
  } else {
    const nm = c.type === 'media' && c.title && size !== 'small' && c.mstate !== 'off' && ui !== 'unavailable' ? c.title : c.name;
    let st = stateHtml;
    if (c.type === 'media' && size !== 'small' && c.title && ui !== 'unavailable' && ui !== 'error' && ui !== 'pending') st = `${c.artist} · ${c.name}`;
    textBlock = `<div class="text"><div class="name">${nm}</div>${st ? `<div class="state">${st}</div>` : ''}</div>`;
  }
  if (c.type === 'media' && size !== 'small' && c.art && ui !== 'unavailable') {
    inner = `${fill}<div style="display:flex;gap:14px;align-items:${size === 'large' ? 'flex-start' : 'center'};${size === 'large' ? 'flex-direction:column' : ''}">${lead}${textBlock}</div>${handle}`;
    if (size === 'large') inner = `${fill}<div class="top">${lead}${topRight}</div>${textBlock}${handle}`;
  } else {
    inner = `${fill}${ui === 'unavailable' ? '<div class="dash"></div>' : ''}<div class="top">${lead}${aside || topRight}</div>${textBlock}${handle}`;
  }
  return `<div class="${cls.join(' ')}" data-card="${c.id}">${inner}</div>`;
}

function fmtValue(c, lang) {
  const v = Number(c.value);
  if (c.unit === '°C') return deg(v, lang);
  if (c.unit === '%') return pctTxt(Math.round(v), lang);
  if (Number.isFinite(v)) return `${num(v, lang, v % 1 ? 1 : 0)} <span class="t-state">${c.unit || ''}</span>`;
  return c.value;
}

// Room card on Home. room: {name, temp, lightsOn, lightsTotal, palette vars css, photo}
function roomCardHtml(r, opts = {}) {
  const lang = opts.lang || 'en';
  const L = COPY[lang];
  const photo = r.photoUrl;
  const lightsLine = r.lightsTotal === 0 ? '' : r.lightsOn ? L.lightsOn(r.lightsOn) : r.lightsTotal === 1 ? L.lightOff : L.lightsOff;
  const sw = r.lightsTotal ? `<div class="roomlight ${r.lightsOn ? 'lit' : ''}">${icon('lamp-ceiling', 28, 'essential')}</div>` : '';
  const face = photo ? `<div class="photo" style="background-image:url('${photo}')"></div><div class="pscrim"></div>` : '';
  const w = opts.width ? `width:${opts.width}px;` : '';
  const h = opts.height ? `min-height:${opts.height}px;` : '';
  return `<div class="roomcard ${photo ? 'photo-face' : ''} ${opts.cls || ''}" style="${r.vars};${w}${h}${opts.style || ''}">${face}
    <div class="bottom"><div class="info"><div class="t-title name">${r.name}</div><div class="meta t-body num">${[r.temp != null ? deg(r.temp, lang) : null, lightsLine || null].filter(Boolean).join(' · ')}</div></div>${sw}</div></div>`;
}

function weatherHtml(w, lang, opts = {}) {
  const L = COPY[lang];
  const startDay = 2; // the fixtures' first forecast day after today (Mon 30 Nov 2026) is Tuesday
  const days = w.daily.map((d, i) => `<div class="day"><div class="t-small">${L.days[(startDay + i) % 7]}</div><span>${icon(WX_ICON[d.condition] || 'cloud', 20, 'essential')}</span><div class="t-small num">${roundHalfAway(d.temperature)}°</div><div class="t-small num lo">${minus(String(roundHalfAway(d.templow)))}°</div></div>`).join('');
  return `<div class="weather ${opts.cls || ''}" style="${opts.style || ''}"><div class="now">${icon(WX_ICON[w.condition] || 'cloud', 32, 'essential')}<div><div class="t-headline num">${roundHalfAway(w.now)}°</div><div class="t-state" style="color:var(--ink2)">${L.cond[w.condition]}</div></div></div>${opts.noDays ? '' : `<div class="days">${days}</div>`}</div>`;
}

function page(body, { css = '', fs = 1, width = 412 } = {}) {
  return `<!doctype html><html><head><meta charset="utf-8"><style>${baseCss(fs)}${css}</style></head><body style="width:${width}px">${body}</body></html>`;
}

module.exports = { TOK, icon, COPY, num, deg, pctTxt, roundHalfAway, themeVars, baseCss, statusbar, navbar, ring, cardHtml, roomCardHtml, weatherHtml, page, stateText, PHOTOS, ASSETS, WX_ICON };
