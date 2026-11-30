// 14 room transition storyboard, 15 states, 17 lock press and hold.
import { page, screen, card, icon, esc, palette, roomCard, lockRing } from '../lib/components.mjs';
import { tidy, grown } from '../lib/model.mjs';
import { roomScreen, roomContent, roomPalette } from '../lib/room.mjs';
import { homeContent, HOME_SEED } from './10-home.mjs';
import { sheetFrame } from '../lib/sheets.mjs';
import { tidyRaw, grownRaw, lightOf } from '../lib/data.mjs';

const BUILD = process.env.BUILD_DIR || '/tmp/zuhause/design-c/build';
const R = tidy.byId;
const lerp = (a, b, t) => a + (b - a) * t;
const clamp = (x) => Math.max(0, Math.min(1, x));

// ------------------------------------------------------------ 14 transition
// Bounds follow a spring (damping ratio 0.9, stiffness 380); these frames sample its progress.
// Home fades out over progress 0-0.4, the palette crossfades over 0-0.6, the room content
// fades and rises 24 dp over 0.55-1. The name travels and grows from 26 to 34 sp.
function transitionFrame(p, theme = 'dark') {
  const room = R.living_room;
  const homePal = palette(HOME_SEED, theme);
  const roomPal = roomPalette(room, theme);
  const from = { x: 16, y: 608, w: 316, h: 256, r: 32 };
  const to = { x: 0, y: 0, w: 412, h: 915, r: 0 };
  const b = { x: lerp(from.x, to.x, p), y: lerp(from.y, to.y, p), w: lerp(from.w, to.w, p), h: lerp(from.h, to.h, p), r: lerp(from.r, to.r, p) };
  const homeOpacity = 1 - clamp(p / 0.4);
  const palMix = clamp(p / 0.6);
  const content = clamp((p - 0.55) / 0.45);
  const pressed = p === 0;
  // the card itself (as on Home), fading into the room backdrop
  const cardLayer = roomCard(room, { theme, lang: 'en', bare: true, width: b.w, height: b.h, style: `border-radius:${b.r}px;` });
  // the name rides with the card's corner and eases to its place in the room header
  const nameX = b.x + lerp(20, 16, p), nameY = b.y + lerp(20, 96, p), nameSize = lerp(26, 34, p);
  const roomInner = roomContent(room, { theme, lang: 'en' });
  const overlay = p === 0 ? '' : `
    <div style="position:absolute;left:${b.x}px;top:${b.y}px;width:${b.w}px;height:${b.h}px;border-radius:${b.r}px;overflow:hidden;z-index:10" data-nocheck>
      <div style="position:absolute;inset:0;opacity:${1 - palMix}">${cardLayer}</div>
      <div style="position:absolute;inset:0;opacity:${palMix};background:radial-gradient(120% 60% at 18% 0%, ${roomPal.bdGlow} 0%, transparent 62%), linear-gradient(180deg, ${roomPal.bdTop}, ${roomPal.bdBottom})"></div>
      <div class="theme-${theme}" style="position:absolute;left:0;top:${36 + (1 - content) * 24}px;width:412px;opacity:${content};--on-surface:${roomPal.onSurface};--on-surface-2:${roomPal.onSurface2};--surface:${roomPal.surface};--outline:${roomPal.outline};--accent-ct:${roomPal.accentCt};--on-accent-ct:${roomPal.onAccentCt};--accent:${roomPal.accent};--surface-sunk:${roomPal.surfaceSunk};--surface-pressed:${roomPal.surfacePressed};color:${roomPal.onSurface}"><style>.tf .t-display{visibility:hidden}</style><div class="tf">${roomInner}</div></div>
    </div>
    <div class="t-display" data-nocheck style="position:absolute;z-index:11;left:${nameX}px;top:${nameY}px;font-size:${nameSize}px;line-height:${nameSize * 1.2}px;color:${palMix > 0.5 ? roomPal.onSurface : homePal.onSurface}">Living Room</div>`;
  const homeHtml = homeContent(tidy, { theme });
  const home = `<div style="opacity:${homeOpacity};transform:scale(${lerp(1, 0.94, clamp(p / 0.4))});transform-origin:50% 70%">${p > 0 ? homeHtml.replace('<div class="roomcard"', '<div class="roomcard" data-gone style="visibility:hidden" ') : homeHtml}</div>`;
  let html = screen({ theme, pal: homePal, content: home, overlay });
  if (pressed) html = html.replace('class="roomcard"', 'class="roomcard" style="transform:scale(0.97)"').replace(/class="roomcard" style="transform:scale\(0.97\)" style="/, 'class="roomcard" style="transform:scale(0.97);');
  if (p === 1) html = roomScreen(room, { theme });
  return html;
}

function storyboard(frames) {
  const cells = frames.map((f, i) => `<div><div style="width:181px;height:402px;border-radius:14px;overflow:hidden;box-shadow:0 0 0 1px var(--outline)"><img src="file://${BUILD}/_14-frame-${i + 1}.png" style="width:181px;height:402px;display:block"></div>
      <div class="t-caption" style="margin-top:6px;color:var(--on-surface)">${esc(f.title)}</div><div class="t-caption" style="color:var(--on-surface-2)">${esc(f.text)}</div></div>`).join('');
  return `<div style="padding:4px 16px 8px"><div class="t-name">Room transition: the card becomes the room</div></div>
    <div style="display:grid;grid-template-columns:181px 181px;gap:14px 18px;padding:0 16px">${cells}</div>`;
}

// ------------------------------------------------------------ 17 lock hold
function lockFrames() {
  const lock = tidy.favourites.find((c) => c.type === 'lock');
  const frame = (caption, sub, opts) => `<div style="margin:0 16px 14px"><div class="t-caption" style="color:var(--on-surface);margin-bottom:2px">${esc(caption)}</div><div class="t-caption" style="color:var(--on-surface-2);margin-bottom:8px">${esc(sub)}</div>${opts}</div>`;
  const touch = (x, y) => `<span style="position:absolute;left:${x}px;top:${y}px;width:44px;height:44px;border-radius:22px;background:rgba(40,30,20,0.16);box-shadow:0 0 0 2px rgba(40,30,20,0.25);z-index:9" data-nocheck></span>`;
  const wide = (o) => card(lock, { size: 'wide', theme: 'light', room: 'Hallway', ...o });
  return `<div style="padding:4px 16px 14px"><div class="t-name">Lock: press and hold on the disc</div></div>
    ${frame('0 s · at rest', 'A tap on the card shows “Hold to unlock” for 2 s.', wide({}))}
    ${frame('0.1 s · touch on the disc', 'The ring starts at once; light tick.', `<div style="position:relative">${wide({ hold: 0.08, state: 'pressed' })}${touch(22, 34)}</div>`)}
    ${frame('0.7 s · keep holding', 'Ring at 58 %; the card says so.', `<div style="position:relative">${wide({ hold: 0.58, state: 'pressed' })}${touch(22, 34)}</div>`)}
    ${frame('1.2 s · unlocked', 'Strong tick; the card takes the accent; command sent.', wide({ state: 'on' }))}
    ${frame('Released early', 'The ring runs back in 200 ms. Nothing is sent.', wide({ hold: 0.3 }))}
    <div class="t-caption" style="color:var(--on-surface-2);margin:2px 16px 0">A long press anywhere else on the card opens edit mode.</div>`;
}

// ------------------------------------------------------------ 15 states
const notice = (ic, text, { ring = false, action = '' } = {}) => `<div class="notice" style="margin-top:6px">${ring ? '<span class="pending-ring" style="width:16px;height:16px;margin:0;color:var(--on-surface-2)"></span>' : `<span style="color:var(--on-surface-2)">${icon(ic, 20)}</span>`}<span class="t-state" style="flex:1">${esc(text)}</span>${action}</div>`;

function unavailableRoom() {
  const G = grownRaw;
  const L = (id, name) => ({ type: 'light', id, name, light: lightOf(G, id) });
  const room = {
    id: 'weitere', name: 'Weitere', icon: 'more', temp: null,
    groups: [
      { title: 'lights', cards: [L('light.steckdose_weihnachtsbaum', 'Steckdose Weihnachtsbaum'), L('light.hue_color_lamp_3', 'Hue color lamp 3'), L('light.hue_go', 'Hue Go'), L('light.tradfri_bulb_e14_w_op_ch_400lm', 'Nachtlicht Flur')] },
      { title: 'openings', cards: [{ type: 'detector', id: 'binary_sensor.kellerfenster', name: 'Kellerfenster', kind: 'window', on: false }, { type: 'detector', id: 'binary_sensor.terrassentur', name: 'Terrassentür', kind: 'door', on: true }] },
    ],
  };
  const cardState = { 'light.hue_color_lamp_3': { state: 'unavailable' }, 'binary_sensor.kellerfenster': { state: 'unavailable' } };
  return { room, cardState };
}

function unavailableSheet() {
  const lead = `<span style="width:48px;height:48px;border-radius:24px;background:var(--surface-sunk);display:grid;place-items:center;flex:none">${icon('bulb-off', 24)}</span>`;
  const body = `<div class="t-body" style="margin:10px 0 6px">Home Assistant erreicht diese Lampe seit 03:32 nicht.</div>
    <div class="t-body" style="color:var(--on-surface-2);margin-bottom:18px">Meist hilft es, den Schalter an der Wand einzuschalten oder die Lampe kurz vom Strom zu trennen.</div>
    <div class="t-caption" style="color:var(--on-surface-2);margin-bottom:6px">Zuletzt bekannt</div>
    <div class="t-name" style="margin-bottom:22px">Aus</div>
    <span class="btn t-button" style="width:100%;min-height:64px;border-radius:32px">${icon('eye-off', 20)}Kachel ausblenden</span>`;
  return sheetFrame({ lead, title: 'Hue color lamp 3', sub: 'Weitere · Nicht erreichbar', body });
}

function emptyRoom() {
  return `<div style="display:flex;align-items:center;padding:0 4px;height:56px"><span class="iconbtn">${icon('chevron-left', 26)}</span></div>
   <div class="t-display" style="padding:4px var(--margin) 16px">Reading Corner</div>
   <div style="margin:40px var(--margin) 0;padding:28px 24px;border-radius:28px;border:2px dashed var(--outline-strong);display:flex;flex-direction:column;align-items:center;gap:14px;text-align:center">
     <span style="color:var(--on-surface-2)">${icon('layout-grid-add', 40)}</span>
     <div class="t-name">No cards in this room yet</div>
     <div class="t-state" style="color:var(--on-surface-2)">Any light, switch or sensor can go here.</div>
     <span class="mainbtn t-button" style="margin-top:8px;align-self:stretch">${icon('plus', 22)}Add card</span></div>`;
}

function firstStart() {
  return `<div style="padding:72px var(--margin) 0">
     <div class="t-display">Zuhause</div>
     <div class="t-body" style="color:var(--on-surface-2);margin-top:8px">Found on this network:</div>
     <div class="card wide" style="--hair:var(--outline);margin-top:28px;min-height:96px"><div class="inner" style="flex-direction:row;align-items:center;justify-content:flex-start;gap:16px">
       <span style="width:56px;height:56px;border-radius:28px;background:var(--surface-sunk);display:grid;place-items:center">${icon('home', 28)}</span>
       <div><div class="t-sheet">Maple House</div><div class="t-state" style="color:var(--on-surface-2)">Home Assistant 2026.11.3 · 192.168.1.20</div></div></div></div>
     <span class="mainbtn t-button" style="margin-top:20px">Sign in to Maple House</span>
     <span class="btn t-button" style="width:100%;margin-top:10px;min-height:56px;border-radius:28px;background:transparent;box-shadow:inset 0 0 0 1.5px var(--outline-strong)">Enter an address</span>
     <div class="t-caption" style="color:var(--on-surface-2);margin-top:28px;text-align:center">Signing in opens Home Assistant’s own page.</div></div>`;
}

export default function () {
  const out = [];
  const frames = [
    { p: 0, title: '0 ms · press', text: 'Card presses in to 0.97; tick.' },
    { p: 0.35, title: '110 ms · grows', text: 'Home fades; palette shifts.' },
    { p: 0.75, title: '230 ms · becomes the room', text: 'Name travels; cards rise in.' },
    { p: 1, title: '380 ms · settled', text: 'Back gesture runs it in reverse.' },
  ];
  frames.forEach((f, i) => out.push({ name: `_14-frame-${i + 1}`, intermediate: true, check: false, html: page({ body: transitionFrame(f.p) }) }));
  out.push({ name: '14-transition', check: false, html: page({ body: screen({ theme: 'light', pal: palette(HOME_SEED, 'light'), content: storyboard(frames) }) }) });

  const homePal = palette(HOME_SEED, 'light');
  out.push({ name: '15-states-1-reconnecting', html: page({ body: screen({ theme: 'light', pal: homePal, content: homeContent(tidy, { theme: 'light', notice: notice('refresh', 'Connection to Maple House lost. Reconnecting.', { ring: true }) }) }) }) });
  out.push({ name: '15-states-2-offline', html: page({ body: screen({ theme: 'dark', pal: palette(HOME_SEED, 'dark'), content: homeContent(tidy, { theme: 'dark', notice: notice('wifi-off', 'No network. This is the state from 19:32.') }) }) }) });
  out.push({ name: '15-states-3-error', html: page({ body: roomScreen(R.kitchen, { theme: 'light', cardState: { 'switch.coffee_machine': { state: 'error' } } }) }) });
  const ua = unavailableRoom();
  out.push({ name: '15-states-4-unavailable', html: page({ body: roomScreen(ua.room, { theme: 'light', lang: 'de', cardState: ua.cardState }) }) });
  out.push({ name: '15-states-5-unavailable-sheet', html: page({ body: roomScreen(ua.room, { theme: 'light', lang: 'de', cardState: ua.cardState, overlay: unavailableSheet() }) }) });
  out.push({ name: '15-states-6-empty-room', html: page({ body: screen({ theme: 'light', pal: palette({ h: 88, c: 0.045 }, 'light'), content: emptyRoom() }) }) });
  out.push({ name: '15-states-7-first-start', html: page({ body: screen({ theme: 'light', pal: homePal, content: firstStart() }) }) });

  out.push({ name: '17-lock-hold', html: page({ body: screen({ theme: 'light', pal: homePal, content: lockFrames() }) }) });
  return out;
}
