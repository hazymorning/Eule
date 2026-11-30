// 11 edit Home (+ backdrop and accent, + reset), 12 edit room (+ card editor), 13 add card.
import { page, screen, card, icon, esc, palette, sectionTitle, weather } from '../lib/components.mjs';
import { tidy } from '../lib/model.mjs';
import { roomPalette, roomLight } from '../lib/room.mjs';
import { editCard, editTopBar, editToolbar, roomEditRow, slot, handle } from '../lib/edit.mjs';
import { sheetFrame } from '../lib/sheets.mjs';
import { NATURAL_HUES, ACCENTS } from '../lib/palette.mjs';
import { ok } from '../lib/color.mjs';
import { HOME_SEED } from './10-home.mjs';

const R = tidy.byId;
const find = (room, id) => room.groups.flatMap((g) => g.cards).find((c) => c.id === id);
const LEVEL = { living_room: 'Ground Floor', kitchen: 'Ground Floor', dining_room: 'Ground Floor', hallway: 'Ground Floor', bedroom: 'First Floor', kids_room: 'First Floor', bathroom: 'First Floor', office: 'First Floor', garden: 'No level' };

const HOME_TOOLS = [['square-plus', 'Add card'], ['home-plus', 'New room'], ['photo', 'Backdrop'], ['restore', 'Reset'], ['settings', 'Settings']];

function editHomeContent() {
  const f = tidy.favourites;
  const favs = [
    editCard(f[0], { room: f[0].room, pinned: true }),
    editCard(f[1], { room: f[1].room }),
    editCard(f[2], { room: f[2].room, pinned: true }),
    editCard(f[3], { room: f[3].room }),
  ].join('');
  const rooms = tidy.rooms.slice(0, 6).map((r, i) => roomEditRow({ ...r, levelName: LEVEL[r.id], photoShown: false }, { theme: 'light', lang: 'en', hidden: r.id === 'dining_room', lifted: false })).join('');
  return `${editTopBar('Edit Home', 'en')}
   ${sectionTitle('Favourites', '<span class="t-caption" style="color:var(--on-surface-2)">Pinned first, then by use</span>')}
   <div class="grid" style="row-gap:14px">${favs}</div>
   <div style="height:4px"></div>
   ${sectionTitle('Weather', `<span class="iconbtn" style="margin-right:-12px">${icon('eye-off', 22)}</span>`)}
   ${weather(tidy.weather, 'en')}
   <div style="height:6px"></div>
   ${sectionTitle('Rooms', '<span class="t-caption" style="color:var(--on-surface-2)">Drag to order</span>')}
   ${rooms}`;
}

function backdropSheet() {
  const hues = Object.entries(NATURAL_HUES).map(([n, h], i) => `<span style="width:56px;height:56px;border-radius:18px;flex:none;background:linear-gradient(160deg, ${ok(0.9, 0.035, h)}, ${ok(0.83, 0.045, h + 6)});${n === 'sand' ? 'box-shadow:0 0 0 3px var(--sheet), 0 0 0 6px var(--accent)' : 'box-shadow:inset 0 0 0 1px var(--outline)'}"></span>`).join('');
  const accents = Object.entries(ACCENTS).map(([k, a]) => `<div style="width:56px;display:flex;flex-direction:column;align-items:center;gap:8px">
      <span style="width:48px;height:48px;border-radius:24px;background:${ok(0.5, a.c ?? 0.085, a.h)};display:grid;place-items:center;color:#fff;${k === 'moss' ? 'box-shadow:0 0 0 3px var(--sheet), 0 0 0 6px ' + ok(0.5, 0.085, a.h) : ''}">${k === 'moss' ? icon('check', 22) : ''}</span>
      <span class="t-caption" style="color:var(--on-surface-2)">${esc(a.name)}</span></div>`).join('');
  const lead = `<span style="width:48px;height:48px;border-radius:24px;background:var(--surface-sunk);display:grid;place-items:center;flex:none">${icon('photo', 24)}</span>`;
  const body = `
    <div class="t-section" style="color:var(--on-surface-2);margin:10px 0 10px">Backdrop</div>
    <div style="display:flex;gap:10px">
      <div style="flex:1;min-height:64px;border-radius:20px;display:flex;align-items:center;gap:12px;padding:0 14px;background:var(--accent-ct);color:var(--on-accent-ct);box-shadow:inset 0 0 0 2px var(--accent)">${icon('check', 20)}<span class="t-button">Generated</span></div>
      <div style="flex:1;min-height:64px;border-radius:20px;display:flex;align-items:center;gap:12px;padding:0 14px;background:var(--surface-sunk)">${icon('photo', 20)}<span class="t-button">Choose image</span></div></div>
    <div class="t-caption" style="color:var(--on-surface-2);margin:14px 0 8px">Tone</div>
    <div style="display:flex;gap:10px;overflow:hidden;margin-right:-16px">${hues}</div>
    <div class="t-section" style="color:var(--on-surface-2);margin:22px 0 10px">Accent</div>
    <div style="display:flex;justify-content:space-between">${accents}</div>
    <div style="display:flex;align-items:center;gap:10px;min-height:56px;margin-top:16px;color:var(--on-surface)">${icon('restore', 20)}<span class="t-button">Back to automatic</span></div>`;
  return sheetFrame({ lead, title: 'Backdrop and accent', sub: 'Home', body });
}

function resetSheet() {
  const lead = `<span style="width:48px;height:48px;border-radius:24px;background:var(--error-ct);color:var(--error);display:grid;place-items:center;flex:none">${icon('restore', 24)}</span>`;
  const body = `<div class="t-body" style="margin:8px 0 18px">Home goes back to what Home Assistant knows: 14 changes are dropped, including names, order, hidden cards, pins and backdrops. Nothing changes in Home Assistant.</div>
    <div style="display:flex;flex-direction:column;gap:10px">
      <span class="mainbtn t-button" style="background:var(--error);color:var(--on-accent)">Reset everything</span>
      <span class="btn t-button" style="min-height:64px;border-radius:32px">Keep my changes</span></div>`;
  return sheetFrame({ lead, title: 'Reset Home?', sub: 'Everything automatic again', body });
}

function editRoomContent() {
  const room = R.living_room;
  const lights = room.groups[0].cards;
  const climate = room.groups[1].cards;
  const open = room.groups[2].cards;
  const groupTitle = (t) => `<div class="section-title" style="padding-right:4px"><span style="display:flex;align-items:center;gap:4px"><span style="color:var(--on-surface-2);display:grid;place-items:center;width:24px">${icon('grip-vertical', 18)}</span><span class="t-section">${esc(t)}</span><span class="iconbtn" style="color:var(--on-surface-2);width:40px">${icon('pencil', 18)}</span></span><span class="iconbtn" style="color:var(--on-surface-2)">${icon('eye-off', 20)}</span></div>`;
  return `${editTopBar('Living Room', 'en', { rename: true })}
    ${roomLight(room, { theme: 'light', lang: 'en' })}
    <div style="height:6px"></div>
    ${groupTitle('Lights')}
    <div class="grid" style="row-gap:14px;position:relative">
      ${editCard(lights[0], { size: 'wide' })}
      ${slot(1)}
      ${editCard(lights[2], { hidden: true })}
      <div style="position:absolute;left:16px;top:126px;width:184px">${editCard(lights[1], { lifted: true, size: 'small' })}</div>
    </div>
    ${groupTitle('Climate')}
    <div class="grid" style="row-gap:14px">${editCard(climate[0])}${editCard(climate[1])}</div>
    ${groupTitle('Windows and doors')}
    <div class="grid" style="row-gap:14px">${editCard(open[0])}${editCard(open[1])}</div>`;
}

function cardEditorSheet(c) {
  const icons = ['bulb', 'lamp', 'lamp-2', 'sun-low', 'moon', 'sofa'].map((n, i) => `<span style="width:52px;height:52px;border-radius:16px;display:grid;place-items:center;${i === 1 ? 'background:var(--accent-ct);color:var(--on-accent-ct);box-shadow:inset 0 0 0 2px var(--accent)' : 'background:var(--surface-sunk)'}">${icon(n, 24)}</span>`).join('');
  const seg = ['Small', 'Wide', 'Large'].map((t) => `<span class="btn t-button" style="flex:1;${t === 'Small' ? 'background:var(--accent-ct);color:var(--on-accent-ct);box-shadow:inset 0 0 0 2px var(--accent)' : ''}">${t}</span>`).join('');
  const row = (ic, label, right) => `<div style="display:flex;align-items:center;gap:14px;min-height:56px">${icon(ic, 22)}<span class="t-button" style="flex:1">${label}</span>${right}</div>`;
  const toggle = (on) => `<span style="width:52px;height:32px;border-radius:16px;position:relative;${on ? 'background:var(--accent)' : 'background:var(--surface-sunk);box-shadow:inset 0 0 0 1.5px var(--outline-strong)'}"><span style="position:absolute;top:4px;${on ? 'right:4px;background:var(--on-accent)' : 'left:4px;background:var(--outline-strong)'};width:24px;height:24px;border-radius:12px"></span></span>`;
  const lead = `<span style="width:48px;height:48px;border-radius:24px;background:var(--accent-ct);color:var(--on-accent-ct);display:grid;place-items:center;flex:none">${icon('lamp', 24)}</span>`;
  const body = `
    <div class="t-caption" style="color:var(--on-surface-2);margin:8px 0 6px">Name</div>
    <div style="min-height:56px;border-radius:16px;background:var(--surface);box-shadow:inset 0 0 0 2px var(--accent);display:flex;align-items:center;padding:0 16px;gap:8px"><span class="t-body" style="flex:1">Reading Lamp</span><span style="color:var(--on-surface-2)">${icon('x', 20)}</span></div>
    <div class="t-caption" style="color:var(--on-surface-2);margin:6px 0 0">Automatic: Floor Lamp</div>
    <div class="t-caption" style="color:var(--on-surface-2);margin:16px 0 8px">Symbol</div>
    <div style="display:flex;justify-content:space-between">${icons}</div>
    <div class="t-caption" style="color:var(--on-surface-2);margin:16px 0 8px">Size</div>
    <div style="display:flex;gap:8px">${seg}</div>
    <div style="height:8px"></div>
    ${row('pinned', 'Pin to favourites', toggle(true))}
    ${row('eye-off', 'Hide this card', toggle(false))}
    ${row('restore', 'Back to automatic', '')}`;
  return sheetFrame({ lead, title: 'Floor Lamp', sub: 'Living Room · 4 changes', body });
}

function addCardSheet() {
  const results = [
    { ic: 'vacuum-cleaner', name: 'Robot Vacuum', sub: 'Hallway · Docked', added: true },
    { ic: 'battery-3', name: 'Robot Vacuum Battery', sub: 'Hallway · 100%' },
    { ic: 'clock', name: 'Robot Vacuum Filter time left', sub: 'Hallway · 112 h' },
    { ic: 'droplet', name: 'Robot Vacuum Mop intensity', sub: 'Hallway · Off' },
  ];
  const row = (r) => `<div style="display:flex;align-items:center;gap:14px;min-height:64px;border-bottom:1px solid var(--outline)">
      <span style="width:44px;height:44px;border-radius:14px;display:grid;place-items:center;background:var(--surface-sunk);flex:none">${icon(r.ic, 22)}</span>
      <div style="flex:1;min-width:0"><div class="t-name">${esc(r.name)}</div><div class="t-state" style="color:var(--on-surface-2)">${esc(r.sub)}</div></div>
      ${r.added ? `<span class="t-state" style="display:flex;align-items:center;gap:6px;color:var(--on-surface-2);min-height:48px">${icon('check', 18)}Shown</span>`
    : `<span class="btn t-button" style="padding:0 14px;background:var(--accent-ct);color:var(--on-accent-ct)">${icon('plus', 18)}Add</span>`}</div>`;
  const body = `
    <div style="min-height:56px;border-radius:28px;background:var(--surface);box-shadow:inset 0 0 0 2px var(--accent);display:flex;align-items:center;padding:0 8px 0 16px;gap:10px;margin-top:4px">${icon('search', 22)}<span class="t-body" style="flex:1">robot</span><span class="iconbtn" style="color:var(--on-surface-2)">${icon('x', 20)}</span></div>
    <div style="display:flex;align-items:center;gap:8px;min-height:48px;margin-top:8px"><span class="t-state" style="color:var(--on-surface-2)">Add to</span><span class="btn t-button" style="min-height:40px;padding:0 12px">Hallway ${icon('chevron-down', 18)}</span></div>
    <div class="t-section" style="color:var(--on-surface-2);margin:10px 0 2px">On a card</div>
    ${row(results[0])}
    <div class="t-section" style="color:var(--on-surface-2);margin:18px 0 2px">Not shown automatically</div>
    ${results.slice(1).map(row).join('')}
    <div class="t-caption" style="color:var(--on-surface-2);margin-top:14px">4 of 209 controls match.</div>`;
  const lead = `<span style="width:48px;height:48px;border-radius:24px;background:var(--surface-sunk);display:grid;place-items:center;flex:none">${icon('square-plus', 24)}</span>`;
  return sheetFrame({ lead, title: 'Add card', sub: 'Search every control', body, top: 92 });
}

export default function () {
  const out = [];
  const homePal = palette(HOME_SEED, 'light');
  const homeEdit = (overlay = '') => screen({ theme: 'light', pal: homePal, content: editHomeContent(), overlay: overlay || editToolbar(HOME_TOOLS) });
  out.push({ name: '11-edit-home', html: page({ body: homeEdit() }) });
  out.push({ name: '11-edit-home-backdrop', html: page({ body: homeEdit(backdropSheet()) }) });
  out.push({ name: '11-edit-home-reset', html: page({ body: homeEdit(resetSheet()) }) });
  const roomPal = roomPalette(R.living_room, 'light');
  const ROOM_TOOLS = [['square-plus', 'Add card'], ['layout-rows', 'New group'], ['photo', 'Backdrop'], ['restore', 'Reset room']];
  out.push({ name: '12-edit-room', html: page({ body: screen({ theme: 'light', pal: roomPal, content: editRoomContent(), overlay: editToolbar(ROOM_TOOLS) }) }) });
  out.push({ name: '12-edit-room-card', html: page({ body: screen({ theme: 'light', pal: roomPal, content: editRoomContent(), overlay: cardEditorSheet(find(R.living_room, 'light.floor_lamp')) }) }) });
  const hallPal = roomPalette(R.hallway, 'light');
  out.push({ name: '13-add-card', html: page({ body: screen({ theme: 'light', pal: hallPal, content: editTopBar('Hallway', 'en', { rename: true }), overlay: addCardSheet() }) }) });
  return out;
}
