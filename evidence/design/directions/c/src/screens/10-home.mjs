// Home: 01 light, 02 dark, 03 photo, 04 grown (German), 16 at 200 % font size.
import { page, screen, header, sectionTitle, weather, roomCard, card, icon, palette, roomLightTones } from '../lib/components.mjs';
import { ok } from '../lib/color.mjs';
import { tidy, grown, roomLights, PHOTOS } from '../lib/model.mjs';
import { S } from '../lib/strings.mjs';
import { photoSeed, photoTone } from '../lib/photo.mjs';

export const HOME_SEED = { h: 75, c: 0.022 }; // "linen": the generated Home backdrop

export function homeContent(home, { theme, photoRooms = false, favCount = 4, oneColumn = false, notice = '' }) {
  const s = S[home.lang];
  const lit = home.rooms.flatMap((r) => roomLights(r));
  const mix = roomLightTones(lit, theme);
  const favs = home.favourites.slice(0, favCount).map((f) => card(f, { lang: home.lang, theme, room: f.room, size: oneColumn ? 'wide' : 'small' })).join('');
  const allRooms = home.rooms.length >= 6
    ? `<span class="textbutton t-button">${icon('layout-grid', 20)}<span>${s.all_rooms}</span></span>` : '';
  const rooms = home.rooms.map((r) => roomCard(r, { theme, lang: home.lang, photo: photoRooms })).join('');
  return `${notice}${header({ greeting: s.greeting_evening, status: home.status, lang: home.lang, glow: mix ? ok(theme === 'light' ? 0.84 : 0.9, Math.min(mix.c * 1.2, 0.13), mix.h) : '#fff' })}
  <div style="height:8px"></div>
  ${sectionTitle(s.favourites)}
  <div class="grid ${oneColumn ? 'one' : ''}">${favs}</div>
  <div style="height:16px"></div>
  ${weather(home.weather, home.lang, { stacked: oneColumn })}
  <div style="height:8px"></div>
  ${sectionTitle(s.rooms, allRooms)}
  <div class="roomrow">${rooms}</div>`;
}

export default function () {
  const out = [];
  for (const theme of ['light', 'dark']) {
    const pal = palette(HOME_SEED, theme);
    out.push({
      name: theme === 'light' ? '01-home-light' : '02-home-dark',
      html: page({ body: screen({ theme, pal, content: homeContent(tidy, { theme }) }) }),
    });
  }
  // 03: Home and three rooms with a photo backdrop (light theme)
  {
    const seed = photoSeed(`${PHOTOS}/home.jpg`);
    const pal = palette({ ...seed, photo: true }, 'light');
    out.push({
      name: '03-home-photo',
      html: page({ body: screen({ theme: 'light', pal, backdrop: 'photo', photo: `${PHOTOS}/home.jpg`, tone: photoTone(pal, 'light'), content: homeContent(tidy, { theme: 'light', photoRooms: true }) }) }),
    });
  }
  // 04: grown instance, German
  {
    const pal = palette(HOME_SEED, 'light');
    out.push({ name: '04-home-grown', html: page({ body: screen({ theme: 'light', pal, content: homeContent(grown, { theme: 'light' }) }) }) });
  }
  // 16: 200 % font size: favourites become one column of wide cards
  {
    const pal = palette(HOME_SEED, 'light');
    out.push({ name: '16-home-font-200', html: page({ fs: 2, body: screen({ theme: 'light', pal, content: homeContent(tidy, { theme: 'light', oneColumn: true, favCount: 3 }) }) }) });
  }
  return out;
}
