// Edit mode: one mode, opened by a long press anywhere. Handles sit on the cards themselves.
import { card, icon, esc, palette, hueForRoomKind, roomLightTones } from './components.mjs';
import { roomLights } from './model.mjs';

// A handle: 40 dp visible disc inside a 48 dp target, opaque, with a hairline.
export const handle = (name, pos, { accent = false } = {}) =>
  `<span style="position:absolute;${pos};width:48px;height:48px;display:grid;place-items:center;z-index:6">
     <span style="width:40px;height:40px;border-radius:20px;display:grid;place-items:center;${accent ? 'background:var(--accent);color:var(--on-accent);' : 'background:var(--sheet);color:var(--on-surface);box-shadow:inset 0 0 0 1px var(--outline-strong);'}">${icon(name, 20)}</span></span>`;

// A card in edit mode: hide at the top left, resize at the bottom right, pin badge when pinned.
// The whole card moves when dragged; a tap opens the card editor.
export function editCard(c, o = {}) {
  const hidden = o.hidden;
  const over = [
    handle(hidden ? 'eye' : 'eye-off', 'right:-4px;top:-4px'),
    hidden ? '' : handle('arrows-diagonal', 'right:-4px;bottom:-4px'),
  ].join('');
  const inner = card(c, { ...o, hair: true, noMore: true, noValue: true, state: hidden ? 'rest' : o.state, attrs: hidden ? 'data-nocheck' : '' });
  const ghost = hidden ? 'opacity:0.42;outline:1.5px dashed var(--outline-strong);outline-offset:-1px;border-radius:24px;' : '';
  const lifted = o.lifted ? 'transform:translate(10px,-14px) rotate(-1.5deg) scale(1.03);box-shadow:0 18px 32px -10px rgba(20,16,12,0.35);border-radius:24px;z-index:8;' : '';
  return `<div style="position:relative;grid-column:span ${(o.size || c.size) === 'small' || !(o.size || c.size) ? 1 : 2};${lifted}">
    <div style="${ghost}">${inner}</div>${over}</div>`;
}

export const slot = (span = 1) => `<div style="grid-column:span ${span};min-height:var(--card-h);border-radius:24px;border:2px dashed var(--outline-strong);opacity:0.7"></div>`;

export function editTopBar(title, lang, { rename = false } = {}) {
  return `<div style="display:flex;align-items:center;justify-content:space-between;padding:8px 12px 8px var(--margin);min-height:64px">
    <div style="display:flex;align-items:center;gap:6px;min-width:0"><span class="t-sheet">${esc(title)}</span>${rename ? `<span class="iconbtn" style="color:var(--on-surface-2)">${icon('pencil', 20)}</span>` : ''}</div>
    <span class="mainbtn t-button" style="min-height:48px;border-radius:24px;padding:0 22px">${icon('check', 20)}${lang === 'de' ? 'Fertig' : 'Done'}</span></div>`;
}

// Bottom tool bar: opaque, 76 dp high; every tool is a 64 dp target with icon and label.
export function editToolbar(items) {
  const tools = items.map(([ic, label]) => `<div style="flex:1;min-width:0;min-height:64px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px">
      <span style="color:var(--on-surface)">${icon(ic, 24)}</span><span class="t-caption" style="color:var(--on-surface);white-space:nowrap">${esc(label)}</span></div>`).join('');
  return `<div style="position:absolute;left:12px;right:12px;bottom:28px;z-index:15;border-radius:28px;background:var(--sheet);box-shadow:0 0 0 1px var(--outline), 0 10px 30px -12px rgba(20,16,12,0.3);display:flex;padding:6px 4px">${tools}</div>`;
}

// A room in Home's edit mode: the sideways row becomes a list that moves vertically.
export function roomEditRow(room, { theme, lang, hidden = false, lifted = false }) {
  const pal = palette({ h: hueForRoomKind(room.icon, room.id), c: 0.05 }, theme);
  const rl = roomLightTones(roomLights(room), theme);
  const thumb = room.photoShown
    ? `background-image:url('file://${room.photo}');background-size:cover;background-position:center`
    : `background:linear-gradient(160deg, ${pal.roomTop}, ${pal.roomBottom})`;
  const st = lifted ? 'transform:scale(1.02);box-shadow:0 14px 28px -12px rgba(20,16,12,0.35);' : '';
  return `<div style="display:flex;align-items:center;gap:8px;min-height:68px;margin:0 var(--margin) 8px;padding:0 4px 0 0;border-radius:20px;background:var(--surface);box-shadow:inset 0 0 0 1px var(--outline);${st}${hidden ? 'opacity:0.45' : ''}" ${hidden ? 'data-nocheck' : ''}>
    <span class="iconbtn" style="color:var(--on-surface-2)">${icon('grip-vertical', 22)}</span>
    <span style="width:48px;height:48px;border-radius:14px;flex:none;${thumb};position:relative">${rl ? `<span style="position:absolute;right:-3px;bottom:-3px;width:16px;height:16px;border-radius:8px;background:${rl.lit};box-shadow:0 0 0 2px var(--surface)"></span>` : ''}</span>
    <div style="flex:1;min-width:0;padding-left:6px"><div class="t-name">${esc(room.name)}</div><div class="t-state" style="color:var(--on-surface-2)">${esc(room.levelName || '')}</div></div>
    <span class="iconbtn">${icon(hidden ? 'eye' : 'eye-off', 22)}</span></div>`;
}
