// 05 all rooms, 06 room (light, generated backdrop), 07 room (dark, photo backdrop).
import { page, screen, roomCard, icon, palette, esc } from '../lib/components.mjs';
import { tidy } from '../lib/model.mjs';
import { roomScreen } from '../lib/room.mjs';
import { S } from '../lib/strings.mjs';
import { HOME_SEED } from './10-home.mjs';

export function allRoomsContent(home, theme) {
  const s = S[home.lang];
  const cards = home.rooms.map((r) => roomCard(r, { theme, lang: home.lang, width: 184, height: 168, small: true })).join('');
  return `<div style="display:flex;align-items:center;padding:0 4px;height:56px"><span class="iconbtn">${icon('chevron-left', 26)}</span></div>
   <div class="t-display" style="padding:4px var(--margin) 20px">${esc(s.all_rooms)}</div>
   <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;padding:0 var(--margin)">${cards}</div>`;
}

export default function () {
  const out = [];
  out.push({ name: '05-all-rooms', html: page({ body: screen({ theme: 'light', pal: palette(HOME_SEED, 'light'), content: allRoomsContent(tidy, 'light') }) }) });
  out.push({ name: '06-room-light', html: page({ body: roomScreen(tidy.byId.living_room, { theme: 'light' }) }) });
  out.push({ name: '07-room-dark-photo', html: page({ body: roomScreen(tidy.byId.kitchen, { theme: 'dark', photo: true }) }) });
  return out;
}
