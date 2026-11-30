// 09 light sheet, 10 climate, cover and media sheets, each over its room.
import { page } from '../lib/components.mjs';
import { tidy } from '../lib/model.mjs';
import { roomScreen } from '../lib/room.mjs';
import { lightSheet, climateSheet, coverSheet, mediaSheet } from '../lib/sheets.mjs';

const R = tidy.byId;
const find = (room, id) => room.groups.flatMap((g) => g.cards).find((c) => c.id === id);

export default function () {
  const out = [];
  {
    const lamp = JSON.parse(JSON.stringify(find(R.living_room, 'light.floor_lamp')));
    Object.assign(lamp.light, { on: true, brightness: 60, kelvin: 2700 });
    const overlay = lightSheet(lamp, { theme: 'light', lang: 'en', room: 'Living Room' });
    out.push({ name: '09-light-sheet', html: page({ body: roomScreen(R.living_room, { theme: 'light', overlay, cardState: { 'light.floor_lamp': { state: 'on' } } }) }) });
  }
  {
    const overlay = climateSheet(find(R.living_room, 'climate.living_room_thermostat'), { theme: 'light', lang: 'en', room: 'Living Room' });
    out.push({ name: '10-sheet-climate', html: page({ body: roomScreen(R.living_room, { theme: 'light', overlay }) }) });
  }
  {
    const overlay = coverSheet(find(R.office, 'cover.office_blind'), { theme: 'dark', lang: 'en', room: 'Office' });
    out.push({ name: '10-sheet-cover', html: page({ body: roomScreen(R.office, { theme: 'dark', overlay }) }) });
  }
  {
    const overlay = mediaSheet(find(R.living_room, 'media_player.living_room_speaker'), { theme: 'dark', lang: 'en', room: 'Living Room' });
    out.push({ name: '10-sheet-media', html: page({ body: roomScreen(R.living_room, { theme: 'dark', overlay }) }) });
  }
  return out;
}
