// Room screen and the room light control.
import { screen, card, icon, palette, hueForRoomKind, roomLightTones, esc, sectionTitle } from './components.mjs';
import { roomLights } from './model.mjs';
import { S } from './strings.mjs';
import { fmtTemp, fmtPct } from './data.mjs';
import { photoSeed, photoTone } from './photo.mjs';

export function roomPalette(room, theme, { photo = false } = {}) {
  if (photo && room.photo) return palette({ ...photoSeed(room.photo), photo: true }, theme);
  return palette({ h: hueForRoomKind(room.icon, room.id), c: 0.045 }, theme);
}

// The room light: one main control for all of a room's lights. Tap switches them together,
// a horizontal drag sets their brightness. It is lit like a light card.
export function roomLight(room, { theme, lang, state = 'rest', level = null }) {
  const s = S[lang];
  const lights = roomLights(room);
  const on = lights.filter((l) => l.on);
  const rl = roomLightTones(lights, theme);
  const lv = level ?? (rl ? rl.level : 0);
  const txt = on.length ? `${s.of_on(on.length, lights.length)} · ${fmtPct(Math.round(lv * 100), lang)}` : (lang === 'de' ? 'Alle aus' : 'All off');
  const style = rl
    ? `--lit-base:${rl.base};--lit-level:${rl.lit};--lit-ink:${rl.ink};--lit-glow:${rl.glow};--lv:${lv};`
    : '';
  return `<div class="card wide ${rl ? 'lit' : ''} ${state === 'pressed' ? 'pressed' : ''}" style="${style};min-height:88px;margin:0 var(--margin);${rl ? '' : '--hair:var(--outline);'}">
    ${rl ? '<div class="level"></div>' : ''}
    <div class="inner" style="flex-direction:row;align-items:center;justify-content:flex-start;gap:14px;padding:12px 20px">
      <span class="ic-main" style="width:40px;height:40px;display:grid;place-items:center">${icon('bulb', 28)}</span>
      <div><div class="name t-name">${esc(s.lights)}</div><div class="state t-state">${esc(txt)}</div></div>
    </div></div>`;
}

export function roomContent(room, { theme, lang, photo = false, cardState = {}, groupsOnly = false, editMode = null, notice = '' }) {
  const s = S[lang];
  const meta = [room.temp != null ? fmtTemp(room.temp, lang) : null, room.humidity != null ? (lang === 'de' ? `${room.humidity} %` : `${room.humidity}%`) : null].filter(Boolean).join(' · ');
  const back = `<div style="display:flex;align-items:center;justify-content:space-between;padding:0 4px;height:56px">
     <span class="iconbtn" style="${photo ? 'color:#fff' : ''}">${icon('chevron-left', 26)}</span></div>`;
  const title = `<div style="padding:${photo ? '0' : '4px'} var(--margin) 16px">
     <div class="t-display" style="${photo ? 'color:#fff' : ''}">${esc(room.name)}</div>
     ${meta ? `<div class="t-state num" style="margin-top:4px;${photo ? 'color:#f1ece6' : 'color:var(--on-surface-2)'}">${esc(meta)}</div>` : ''}</div>`;
  const groups = room.groups.map((g) => {
    const cards = g.cards.map((c) => card(c, { lang, theme, ...(cardState[c.id] || {}) })).join('');
    return `${sectionTitle(s[g.title] || g.title)}<div class="grid">${cards}</div><div style="height:8px"></div>`;
  }).join('');
  let head;
  if (photo) {
    head = `<div class="roomtop" style="position:relative;height:300px;margin-top:-36px;padding-top:36px">
       <div style="position:absolute;inset:0;background-image:url('file://${room.photo}');background-size:cover;background-position:center 40%;-webkit-mask-image:linear-gradient(180deg,#000 72%,transparent 100%)"></div>
       <div style="position:absolute;inset:0;background:linear-gradient(180deg, rgba(14,12,10,0.66) 0%, rgba(14,12,10,0.5) 18%, rgba(14,12,10,0.0) 34%, rgba(14,12,10,0.0) 42%, rgba(14,12,10,0.68) 80%, rgba(14,12,10,0.0) 100%)"></div>
       <div style="position:relative;height:100%;display:flex;flex-direction:column;justify-content:space-between">${back}<div style="padding-bottom:28px">${title}</div></div></div>`;
  } else head = back + title;
  return `${notice}${head}${roomLight(room, { theme, lang })}<div style="height:8px"></div>${groups}`;
}

export function roomScreen(room, { theme = 'light', lang = 'en', photo = false, overlay = '', cardState = {}, notice = '', tall = false }) {
  const pal = roomPalette(room, theme, { photo });
  const opts = { theme, pal, content: roomContent(room, { theme, lang, photo, cardState, notice }), overlay, tall, sysOnPhoto: photo };
  if (photo) Object.assign(opts, { backdrop: 'photo', photo: room.photo, tone: photoTone(pal, theme) });
  return screen(opts);
}
