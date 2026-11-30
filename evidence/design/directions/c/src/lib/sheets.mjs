// Details sheets over a room: light, climate, cover, media. Opaque surface, no glass.
import { icon, esc, litTones } from './components.mjs';
import { ok, kelvinToRgb, hsToRgb, rgbToOklch } from './color.mjs';
import { fmtTemp, fmtPct } from './data.mjs';

export function sheetFrame({ lead, title, sub, body, height = null, top = null }) {
  return `<div class="scrim"></div><div class="sheet" style="${height ? `min-height:${height}px;` : ''}${top != null ? `top:${top}px;` : ''}">
    <div class="grabber"></div>
    <div class="sheet-head">${lead}<div style="flex:1;min-width:0"><div class="t-sheet">${esc(title)}</div><div class="t-state" style="color:var(--on-surface-2)">${esc(sub)}</div></div>
      <span class="iconbtn filled">${icon('x', 22)}</span></div>
    ${body}</div>`;
}

const sectionLabel = (t) => `<div class="t-section" style="color:var(--on-surface-2);margin:18px 0 10px">${esc(t)}</div>`;

// A swatch: 56 dp disc in a 64 dp target, name below. Selected: 3 dp accent ring.
function swatch(colour, name, selected, theme) {
  const ring = selected ? `box-shadow:0 0 0 3px var(--sheet), 0 0 0 6px var(--accent);` : 'box-shadow:inset 0 0 0 1px color-mix(in srgb, var(--on-surface) 14%, transparent);';
  return `<div style="width:64px;display:flex;flex-direction:column;align-items:center;gap:8px">
    <div style="width:56px;height:56px;border-radius:28px;background:${colour};${ring};display:grid;place-items:center;color:${theme === 'dark' ? '#2a2018' : '#2a2018'}">${selected ? icon('check', 22) : ''}</div>
    ${name ? `<div class="t-caption" style="color:var(--on-surface-2);text-align:center">${esc(name)}</div>` : ''}</div>`;
}

// The brightness control in the sheet: the same lit material as the card, 120 dp high.
export function brightnessSlab(light, theme, lang, pctOverride) {
  const lt = litTones(light, theme);
  const lv = (pctOverride ?? light.brightness) / 100;
  return `<div class="card wide lit" style="--lit-base:${lt.base};--lit-level:${lt.level};--lit-ink:${lt.ink};--lit-glow:${lt.glow};--lv:${lv};min-height:120px;border-radius:28px">
    <div class="level"></div>
    <div class="inner" style="flex-direction:row;align-items:center;justify-content:space-between;padding:20px 24px">
      <div><div class="value t-value-l">${fmtPct(Math.round(lv * 100), lang)}</div><div class="state t-state">${lang === 'de' ? 'Helligkeit' : 'Brightness'}</div></div>
      <span class="ic-main">${icon('bulb', 32)}</span></div></div>`;
}

export const WHITES = [[2200, 'Candle'], [2700, 'Warm'], [3500, 'Soft'], [4300, 'Neutral'], [6500, 'Daylight']];
export const COLOURS = [[0, 'Red'], [22, 'Coral'], [40, 'Amber'], [58, 'Yellow'], [110, 'Green'], [165, 'Mint'], [190, 'Teal'], [215, 'Blue'], [255, 'Violet'], [320, 'Pink']];

// Swatches show the light as the card will: whites at 0.6 of their chroma, colours capped at 0.10.
function swatchColour(rgb, theme, white = false) {
  const [, C, h] = rgbToOklch(rgb);
  return ok(theme === 'light' ? 0.86 : 0.8, white ? Math.min(C * 0.6, 0.1) : Math.min(C * 0.9, 0.1), h);
}

export function lightSheet(c, { theme, lang, room }) {
  const l = c.light;
  const whites = WHITES.filter(([k]) => k >= (l.minK || 2200) && k <= (l.maxK || 6500))
    .map(([k, n]) => swatch(swatchColour(kelvinToRgb(k), theme, true), n, !l.hs && l.kelvin === k, theme)).join('');
  const colours = l.colour ? COLOURS.map(([h]) => swatch(swatchColour(hsToRgb(h, 70), theme), '', l.hs && Math.abs(l.hs[0] - h) < 8, theme)).join('') : '';
  const lt = litTones(l, theme);
  const lead = `<span style="width:48px;height:48px;border-radius:24px;background:${lt.level};color:${lt.ink};display:grid;place-items:center;flex:none">${icon('bulb', 26)}</span>`;
  const body = `${brightnessSlab(l, theme, lang)}
    ${sectionLabel(lang === 'de' ? 'Weiß' : 'White')}<div style="display:flex;justify-content:space-between">${whites}</div>
    ${colours ? `${sectionLabel(lang === 'de' ? 'Farbe' : 'Colour')}<div style="display:grid;grid-template-columns:repeat(5,64px);justify-content:space-between;row-gap:12px">${colours}</div>` : ''}`;
  return sheetFrame({ lead, title: c.name, sub: room, body });
}

const round = (inner, { main = false, filled = false, accent = false } = {}) =>
  `<span style="width:${main ? 64 : 48}px;height:${main ? 64 : 48}px;border-radius:50%;display:grid;place-items:center;flex:none;${accent ? 'background:var(--accent);color:var(--on-accent);' : filled ? 'background:var(--surface-sunk);color:var(--on-surface);' : 'box-shadow:inset 0 0 0 1.5px var(--outline-strong);color:var(--on-surface);'}">${inner}</span>`;

function segmented(items, selected) {
  return `<div style="display:flex;gap:8px">${items.map((it) => `<span class="btn t-button" style="flex:1;${it === selected ? 'background:var(--accent-ct);color:var(--on-accent-ct);box-shadow:inset 0 0 0 2px var(--accent)' : ''}">${esc(it)}</span>`).join('')}</div>`;
}

export function climateSheet(c, { theme, lang, room }) {
  const lead = `<span style="width:48px;height:48px;border-radius:24px;background:var(--accent-ct);color:var(--accent);display:grid;place-items:center;flex:none">${icon('flame', 26)}</span>`;
  const body = `<div style="display:flex;align-items:center;justify-content:space-between;padding:18px 4px 6px">
      ${round(icon('minus', 28), { main: true, filled: true })}
      <div style="text-align:center"><div class="t-caption" style="color:var(--on-surface-2)">${lang === 'de' ? 'Ziel' : 'Target'}</div>
        <div class="num" style="font-size:64px;line-height:68px;font-weight:500;letter-spacing:-1.5px">${fmtTemp(c.target, lang, "auto")}</div>
        <div class="t-state" style="color:var(--on-surface-2)">${lang === 'de' ? 'Jetzt' : 'Now'} ${fmtTemp(c.current, lang)} · ${lang === 'de' ? 'heizt' : 'heating'}</div></div>
      ${round(icon('plus', 28), { main: true, filled: true })}</div>
    <div style="margin:22px 0 0">${thermoScale(c, lang)}</div>
    ${sectionLabel(lang === 'de' ? 'Betrieb' : 'Mode')}${segmented(lang === 'de' ? ['Heizen', 'Aus'] : ['Heat', 'Off'], lang === 'de' ? 'Heizen' : 'Heat')}`;
  return sheetFrame({ lead, title: c.name, sub: room, body });
}

// A quiet scale from 16 to 26 °C: current as a dot, target as the accent mark.
function thermoScale(c, lang) {
  const x = (t) => ((t - 16) / 10) * 100;
  return `<div style="position:relative;height:40px;margin:0 8px">
    <div style="position:absolute;left:0;right:0;top:18px;height:4px;border-radius:2px;background:var(--surface-sunk)"></div>
    <div style="position:absolute;left:${x(c.current)}%;width:${x(c.target) - x(c.current)}%;top:18px;height:4px;background:var(--accent);opacity:0.5"></div>
    <div style="position:absolute;left:calc(${x(c.current)}% - 6px);top:14px;width:12px;height:12px;border-radius:6px;background:var(--on-surface-2)"></div>
    <div style="position:absolute;left:calc(${x(c.target)}% - 3px);top:8px;width:6px;height:24px;border-radius:3px;background:var(--accent)"></div>
    <div class="t-caption num" style="position:absolute;left:0;top:28px;color:var(--on-surface-2)">16°</div>
    <div class="t-caption num" style="position:absolute;right:0;top:28px;color:var(--on-surface-2)">26°</div></div>`;
}

export function coverSheet(c, { theme, lang, room }) {
  const closed = 100 - c.position;
  const lead = `<span style="width:48px;height:48px;border-radius:24px;background:var(--surface-sunk);display:grid;place-items:center;flex:none">${icon('box-align-top', 26)}</span>`;
  const win = `<div style="position:relative;width:168px;height:220px;border-radius:20px;overflow:hidden;background:var(--bd-glow);box-shadow:inset 0 0 0 2px var(--outline-strong)">
      <div style="position:absolute;inset:0;background:linear-gradient(180deg, ${theme === 'dark' ? '#3a4652' : '#dfe8ef'}, ${theme === 'dark' ? '#2c3640' : '#cbd8e2'})"></div>
      <div style="position:absolute;left:0;right:0;top:0;height:${closed}%;background:repeating-linear-gradient(180deg, var(--surface) 0 10px, var(--outline) 10px 11px);box-shadow:0 2px 0 var(--outline-strong)"></div>
      <div style="position:absolute;left:50%;top:calc(${closed}% - 3px);transform:translateX(-50%);width:44px;height:6px;border-radius:3px;background:var(--on-surface)"></div></div>`;
  const body = `<div style="display:flex;gap:20px;align-items:center;padding:12px 0 4px">${win}
      <div><div class="t-value-l num">${lang === 'de' ? `${c.position} %` : `${c.position}%`}</div><div class="t-state" style="color:var(--on-surface-2)">${lang === 'de' ? 'offen' : 'open'}</div></div></div>
    <div style="display:flex;gap:10px;margin-top:20px">
      <span class="btn t-button" style="flex:1;min-height:64px;border-radius:32px">${icon('chevron-up', 22)}${lang === 'de' ? 'Öffnen' : 'Open'}</span>
      <span class="btn t-button" style="flex:1;min-height:64px;border-radius:32px">${icon('player-stop', 20)}${lang === 'de' ? 'Stopp' : 'Stop'}</span>
      <span class="btn t-button" style="flex:1;min-height:64px;border-radius:32px">${icon('chevron-down', 22)}${lang === 'de' ? 'Schließen' : 'Close'}</span></div>`;
  return sheetFrame({ lead, title: c.name, sub: room, body });
}

export function mediaSheet(c, { theme, lang, room }) {
  const lead = `<span style="width:48px;height:48px;border-radius:24px;background:var(--accent-ct);color:var(--accent);display:grid;place-items:center;flex:none">${icon('device-speaker', 26)}</span>`;
  const vol = Math.round((c.volume ?? 0.3) * 100);
  const body = `<div style="display:flex;gap:18px;align-items:center;padding:12px 0">
      <div class="art" style="width:136px;height:136px;border-radius:20px;background-image:url('file://${c.art}')"></div>
      <div style="min-width:0"><div class="t-sheet">${esc(c.title)}</div><div class="t-body" style="color:var(--on-surface-2)">${esc(c.artist)}</div></div></div>
    <div style="display:flex;align-items:center;justify-content:center;gap:28px;margin:14px 0 8px">
      ${round(icon('player-skip-back', 24))}${round(icon('player-pause', 30), { main: true, accent: true })}${round(icon('player-skip-forward', 24))}</div>
    ${sectionLabel(lang === 'de' ? 'Lautstärke' : 'Volume')}
    <div style="display:flex;align-items:center;gap:14px">${icon('volume-2', 22)}
      <div style="position:relative;flex:1;height:48px"><div style="position:absolute;left:0;right:0;top:20px;height:8px;border-radius:4px;background:var(--surface-sunk)"></div>
        <div style="position:absolute;left:0;width:${vol}%;top:20px;height:8px;border-radius:4px;background:var(--accent)"></div>
        <div style="position:absolute;left:calc(${vol}% - 14px);top:10px;width:28px;height:28px;border-radius:14px;background:var(--sheet);box-shadow:inset 0 0 0 2px var(--accent)"></div></div>
      <span class="t-state num" style="width:40px;text-align:right">${lang === 'de' ? `${vol} %` : `${vol}%`}</span></div>`;
  return sheetFrame({ lead, title: c.name, sub: room, body });
}
