// Components of direction B. Pure functions returning HTML; all values come from tokens and the palette.
import { icon, KIND_ICON, WEATHER_ICON } from './icons.mjs';
import { rgba } from './color.mjs';
import { layout as Lt, radius as R, scrim as SC, elevation } from './tokens.mjs';

export const esc = (s) => String(s ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

// ------------------------------------------------------------------ palette -> CSS variables
export function vars(p) {
  return Object.entries(varsObj(p)).map(([k, x]) => `${k}:${x}`).join(';');
}

// Palette shift of the room transition: every role mixes in OKLCH with the same progress.
export function mixVars(a, b, t) {
  const A = varsObj(a), B = varsObj(b);
  return Object.keys(A).map((k) => `${k}:${A[k].startsWith('#') ? `color-mix(in oklch, ${B[k]} ${Math.round(t * 100)}%, ${A[k]})` : (t < 0.5 ? A[k] : B[k])}`).join(';');
}

export function varsObj(p) {
  const dark = p.theme === 'dark';
  const v = {
    '--wall-top': p.wallTop, '--wall-low': p.wallLow, '--floor-top': p.floorTop, '--floor-low': p.floorLow, '--glow': p.glow,
    '--settle': p.settle, '--sf': p.surface, '--sf-press': p.surfacePressed, '--sf-raised': p.surfaceRaised,
    '--sheet': p.sheet, '--sheet-raised': p.sheetRaised, '--lit': p.lit, '--lit-dim': p.litDim, '--lit-press': p.litPressed,
    '--on-bd': p.onBackdrop, '--on-bd-var': p.onBackdropVar, '--on-sf': p.onSurface, '--on-sf-var': p.onSurfaceVar,
    '--on-lit': p.onLit, '--on-lit-var': p.onLitVar,
    '--acc-sf': dark ? p.accentOnDark : p.accent, '--on-acc-sf': dark ? p.onAccentOnDark : p.onAccent,
    '--acc-lit': p.accent, '--on-acc-lit': p.onAccent,
    '--acc-soft': dark ? p.accentSoftDark : p.accentSoft,
    '--alert-sf': dark ? p.alertOnDark : p.alert, '--alert-lit': p.alert,
    '--caution-sf': dark ? p.cautionOnDark : p.caution,
    '--scrim': rgba(p.scrimTone, dark ? SC.sheetDark : SC.sheetLight),
    '--scrim-tone': p.scrimTone,
    '--outline': rgba(p.onSurface, 0.28),
    '--outline-bd': rgba(p.onBackdrop, 0.32),
  };
  return v;
}

export const CSS = `
.bd-grain{opacity:.05;mix-blend-mode:overlay;background-image:url("data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='160' height='160'><filter id='n'><feTurbulence type='fractalNoise' baseFrequency='.9' numOctaves='2' stitchTiles='stitch'/></filter><rect width='160' height='160' filter='url(%23n)'/></svg>");}
.sb-bar{position:absolute;left:0;right:0;top:0;height:${Lt.statusBar}px;display:flex;align-items:center;justify-content:space-between;padding:0 20px 0 24px;font-size:14px;font-weight:560;letter-spacing:.01em;z-index:50}
.sb-bar .r{display:flex;gap:6px;align-items:center}
.nav-bar{position:absolute;left:50%;bottom:9px;width:108px;height:4px;margin-left:-54px;border-radius:2px;z-index:50}

/* cards */
.card{position:relative;border-radius:${R.card}px;overflow:hidden;background:var(--sf);flex:none}
.card .lvl{position:absolute;left:0;top:0;bottom:0;background:var(--lit)}
.card .lvl.v{left:0;right:0;bottom:0;top:auto}
.card .ico{position:absolute;color:var(--on-sf)}
.card .nm{color:var(--on-sf)}
.card .val{color:var(--on-sf-var)}
.card .txt{position:absolute}
.card.on{background:var(--lit-dim)}
.card.on.full{background:var(--lit)}
.card.on .ico{color:var(--acc-lit)}
.card.on .nm{color:var(--on-lit)}
.card.on .val{color:var(--on-lit-var)}
.card.pressed{transform:scale(.97);background:var(--sf-press)}
.card.on.pressed{background:var(--lit-press)}
.card.disabled .ico,.card.disabled .nm{color:var(--on-sf-var)}
.card.on.disabled .ico,.card.on.disabled .nm{color:var(--on-lit-var)}
.card.unavail{background:var(--settle);box-shadow:inset 0 0 0 1.5px var(--outline)}
.card.unavail .ico{color:var(--on-sf-var)}
.card.unavail .nm{color:var(--on-sf)}
.card.error{box-shadow:inset 0 0 0 2px var(--alert-sf)}
.card.error .val{color:var(--alert-sf);font-weight:600}
.card.on.error .val{color:var(--alert-lit)}
.card .sb{position:absolute;top:6px;right:6px;width:48px;height:48px;display:grid;place-items:center;color:var(--on-sf-var)}
.card .sb i{position:absolute;inset:6px;border-radius:18px;background:color-mix(in oklch, currentColor 11%, transparent)}
.card .sb svg{position:relative}
.card.on .sb{color:var(--on-lit-var)}
.card .warn{position:absolute;top:14px;right:14px;color:var(--alert-sf)}
.card.on .warn{color:var(--alert-lit)}
.card .pend{position:absolute;left:16px;right:16px;bottom:8px;height:3px;border-radius:2px;background:var(--outline)}
.card .pend b{position:absolute;left:0;top:0;bottom:0;width:38%;border-radius:2px;background:var(--acc-lit)}
.card:not(.on) .pend b{background:var(--acc-sf)}
.card .fig{color:var(--on-sf)}
.card.on .fig{color:var(--on-lit)}
.card .img{position:absolute;inset:0;background-size:cover;background-position:center}
.card .imgscrim{position:absolute;left:0;right:0;bottom:0;height:72px}
.card.cam .nm,.card.cam .val{color:#fff}
.card .ring{position:absolute;border-radius:50%;box-shadow:inset 0 0 0 1.75px var(--outline)}
.card .stepper{position:absolute;width:64px;height:64px;border-radius:32px;display:grid;place-items:center;background:var(--sf-raised);color:var(--on-sf)}
.card.on .stepper{background:var(--lit-dim);color:var(--on-lit)}
.card .art{position:absolute;border-radius:14px;background-size:cover;background-position:center}
.card.edit{transform:scale(.965)}

/* room card */
.room{position:relative;flex:none;overflow:hidden;border-radius:${R.room}px}
.room .rtxt{position:absolute;left:20px;top:18px;right:84px}
.room .rbtn{position:absolute;top:12px;right:12px;width:64px;height:64px;display:grid;place-items:center}
.room .rbtn i{position:absolute;inset:4px;border-radius:28px;background:var(--sf)}
.room .rbtn.on i{background:var(--acc-lit)}
.room .rbtn span{position:relative;color:var(--on-sf)}
.room .rbtn.on span{color:var(--on-acc-lit)}

/* common */
.sec{display:flex;align-items:center;justify-content:space-between;height:28px;color:var(--on-bd)}
.sec .lnk{display:flex;align-items:center;gap:2px;height:48px;color:var(--on-bd);font-weight:600}
.grid{display:flex;flex-wrap:wrap;gap:${Lt.gap}px}
.btn{display:inline-flex;align-items:center;justify-content:center;gap:8px;height:48px;padding:0 20px;border-radius:24px;font-size:16px;font-weight:620;letter-spacing:0}
.btn.main{background:var(--acc-sf);color:var(--on-acc-sf);height:56px;border-radius:28px;padding:0 28px}
.btn.main.lit{background:var(--acc-lit);color:var(--on-acc-lit)}
.btn.tonal{background:var(--sheet-raised);color:var(--on-sf)}
.btn.quiet{color:var(--on-sf)}
.disc{display:grid;place-items:center;border-radius:50%}
.sw{position:relative;width:56px;height:32px;border-radius:16px;background:var(--sheet-raised);box-shadow:inset 0 0 0 1.5px var(--outline)}
.sw b{position:absolute;top:4px;left:4px;width:24px;height:24px;border-radius:12px;background:var(--on-sf-var)}
.sw.on{background:var(--acc-sf);box-shadow:none}
.sw.on b{left:28px;background:var(--on-acc-sf)}

/* sheet */
.scrim{position:absolute;inset:0;background:var(--scrim);z-index:20}
.sheet{position:absolute;left:0;right:0;bottom:0;background:var(--sheet);border-radius:${R.sheet}px ${R.sheet}px 0 0;z-index:30;color:var(--on-sf);padding:0 20px 40px}
.sheet .handle{width:36px;height:4px;border-radius:2px;background:var(--outline);margin:10px auto 14px}
.sheet .row{display:flex;align-items:center;gap:14px}
.slider{position:relative;height:64px;border-radius:20px;background:var(--sheet-raised);overflow:hidden}
.slider .f{position:absolute;left:0;top:0;bottom:0;background:var(--acc-sf)}
.slider .lab{position:absolute;left:18px;top:0;bottom:0;display:flex;align-items:center;gap:10px;color:var(--on-acc-sf)}
.seg{display:flex;gap:6px;padding:4px;border-radius:24px;background:var(--sheet-raised)}
.seg div{flex:1;height:48px;border-radius:20px;display:flex;align-items:center;justify-content:center;gap:8px;font-weight:600;font-size:16px;color:var(--on-sf)}
.seg div.sel{background:var(--acc-sf);color:var(--on-acc-sf)}
.notice{position:absolute;left:16px;right:16px;height:48px;border-radius:24px;display:flex;align-items:center;gap:10px;padding:0 16px;background:var(--sf);color:var(--on-sf);z-index:40}
`;

// ------------------------------------------------------------------ chrome
export function statusBar(fg = 'var(--on-bd)', time = '18:42', attrs = '') {
  return `<div class="sb-bar" style="color:${fg}" ${attrs}><span class="num">${time}</span><span class="r">${icon('wifi', 16)}${icon('battery-full', 18)}</span></div>`;
}
export function navBar(fg = 'var(--on-bd)') {
  return `<div class="nav-bar" style="background:${fg};opacity:.55"></div>`;
}

// ------------------------------------------------------------------ backdrops
// Generated backdrop: an empty room in soft focus. Wall above, floor below a soft horizon,
// daylight from one side. Hue, side and horizon are seeded from the room name.
export function generatedBackground(seed, horizon, { lit = false } = {}) {
  const x = seed.side === 'left' ? 14 : 86;
  const hz = horizon ?? seed.horizon;
  return [
    ...(lit ? [`radial-gradient(ellipse 58% 26% at ${100 - x}% ${hz + 14}%, color-mix(in oklch, var(--glow) 80%, transparent) 0%, transparent 72%)`] : []),
    `radial-gradient(ellipse 72% 42% at ${x}% 16%, var(--glow) 0%, transparent 72%)`,
    `radial-gradient(ellipse 60% 14% at ${x}% ${hz + 9}%, color-mix(in oklch, var(--glow) 55%, transparent) 0%, transparent 70%)`,
    `linear-gradient(180deg, var(--wall-top) 0%, var(--wall-low) ${hz - 5}%, var(--floor-top) ${hz + 5}%, var(--floor-low) 100%)`,
  ].join(',');
}

// sharp: height of the sharp zone (0 = soft everywhere, as on Home). settle: alpha of the toned layer under controls.
export function backdrop({ seed, photo, sharp = 0, settle = 0.62, ramp = Lt.settleRamp, extraScale = 1, horizon }) {
  const start = sharp;
  const end = sharp + ramp;
  const settleGrad = `linear-gradient(180deg, transparent 0px, transparent ${start}px, color-mix(in oklch, var(--settle) ${Math.round(settle * 100)}%, transparent) ${end}px, color-mix(in oklch, var(--settle) ${Math.round(settle * 100)}%, transparent) 100%)`;
  if (photo) {
    const mask = sharp ? `-webkit-mask-image:linear-gradient(180deg, transparent ${start}px, #000 ${end}px);` : '';
    return `<div class="layer" style="background:url('${photo}') center/cover"></div>
      <div class="layer" style="background:url('${photo}') center/cover;filter:blur(32px);transform:scale(${1.12 * extraScale});${mask}"></div>
      <div class="layer" style="background:${settleGrad}"></div>`;
  }
  return `<div class="layer" style="background:${generatedBackground(seed, horizon)}"></div><div class="layer bd-grain"></div>
    <div class="layer" style="background:${settleGrad}"></div>`;
}

// ------------------------------------------------------------------ cards
const SIZE = { small: [184, 124], wide: [380, 124], large: [380, 260] };
export { SIZE };

function iconFor(c, state) {
  if (c.type === 'lock') return state === 'on' ? KIND_ICON.unlocked : KIND_ICON.lock;
  if (c.type === 'detector' && c.kind === 'door' && state === 'on') return KIND_ICON.doorOpen;
  return KIND_ICON[c.kind] || KIND_ICON.generic;
}

// state: rest | pressed | on | off | disabled | unavailable | pending | error
// The card's own status decides lit vs. not when state is rest/pressed/disabled.
export function card(c, o = {}) {
  const size = o.size || c.size || 'small';
  const [w, h] = o.dims || SIZE[size];
  const state = o.state || 'rest';
  const lang = o.lang || 'en';
  let status = c.status; // on | off | rest | unavailable
  if (state === 'on') status = 'on';
  if (state === 'off') status = c.status === 'rest' ? 'rest' : 'off';
  if (state === 'unavailable') status = 'unavailable';
  let value = o.value ?? c.value;
  let level = o.level ?? c.level;
  const lit = status === 'on';
  const cls = ['card', size];
  if (lit) cls.push('on');
  if (lit && (level == null || c.type === 'lock' || c.type === 'detector')) cls.push('full');
  if (state === 'pressed') cls.push('pressed');
  if (state === 'disabled') cls.push('disabled');
  if (status === 'unavailable') cls.push('unavail');
  if (state === 'error') cls.push('error');
  if (o.edit) cls.push('edit');
  if (c.type === 'camera' && status !== 'unavailable') cls.push('cam');
  const ic = iconFor(c, status);
  const valText = o.fav && c.room && size !== 'small' ? `${value} · ${c.room}` : value;
  const showSheet = c.sheet && status !== 'unavailable' && state !== 'error' && state !== 'disabled' && !o.edit && !(c.type === 'light' && !lit && size === 'small' && o.hideSheetOff);
  const sheetIc = c.type === 'camera' ? 'maximize-2' : 'sliders-horizontal';
  const sheetBtn = showSheet ? `<div class="sb"><i></i>${icon(sheetIc, 20)}</div>` : '';
  const warn = state === 'error'
    ? (c.type === 'camera' ? `<div class="warn" style="top:8px;right:8px;width:40px;height:40px;border-radius:20px;background:var(--sheet);display:grid;place-items:center">${icon('triangle-alert', 22)}</div>` : `<div class="warn">${icon('triangle-alert', 24)}</div>`)
    : '';
  const pend = state === 'pending' ? `<div class="pend"><b></b></div>` : '';
  const fill = lit && level != null && c.type !== 'lock' && c.type !== 'detector' && state !== 'disabled'
    ? (size === 'large' && c.type === 'cover' ? `<div class="lvl v" style="height:${level}%"></div>` : `<div class="lvl" style="width:${level}%"></div>`)
    : (lit && state === 'disabled' ? '' : '');
  const style = `width:${w}px;height:${h}px;${o.style || ''}`;
  const attrs = o.attrs || '';
  let inner = '';

  // ---- camera: the still fills the card
  if (c.type === 'camera' && status !== 'unavailable') {
    inner = `<div class="img" style="background-image:url('${c.image}')"></div>
      <div class="imgscrim" data-scrim="cam-${size}" style="height:${size === 'small' ? 96 : 100}px;background:linear-gradient(180deg, transparent, ${rgba('#0d0b08', 0.9)} 58%)"></div>
      <div class="txt" style="left:16px;right:60px;bottom:13px" data-scrim-target="cam-${size}">${o.fav && size === 'small' ? `<div class="val t-label clip1">${esc(c.room)}</div>` : ''}<div class="nm t-name clip1">${esc(c.name)}</div><div class="val t-label clip1">${esc(o.fav && size === 'small' ? value : valText)}</div></div>
      ${showSheet ? `<div class="sb" style="top:auto;bottom:6px;color:#fff"><i style="background:${rgba('#0d0b08', 0.55)}"></i>${icon(sheetIc, 20)}</div>` : ''}${warn}${pend}`;
    return `<div class="${cls.join(' ')}" style="${style}" ${attrs}>${inner}</div>`;
  }

  // ---- lock: icon inside a hold ring (the ring is the hold affordance; it fills during the hold)
  if (c.type === 'lock') {
    const icSize = size === 'large' ? 36 : 28;
    const icX = size === 'large' ? 24 : size === 'wide' ? 22 : 16, icY = size === 'large' ? 24 : size === 'wide' ? (h - icSize) / 2 : 12;
    const ringSize = size === 'large' ? 68 : size === 'small' ? 44 : 52;
    const ringX = icX + icSize / 2 - ringSize / 2, ringY = icY + icSize / 2 - ringSize / 2;
    const progress = o.hold ?? null;
    const holding = progress != null;
    const holdFill = holding ? `<div class="lvl" style="width:${progress}%;background:var(--lit)"></div>` : '';
    const r = ringSize / 2 - 1.75;
    const ringArc = holding
      ? `<svg width="${ringSize}" height="${ringSize}" style="position:absolute;left:${ringX}px;top:${ringY}px;transform:rotate(-90deg)"><circle cx="${ringSize / 2}" cy="${ringSize / 2}" r="${r}" fill="none" stroke="var(--acc-lit)" stroke-width="3.5" stroke-linecap="round" stroke-dasharray="${(2 * Math.PI * r * progress) / 100} 999"/></svg>`
      : '';
    inner = `${holdFill}<div class="ring" style="left:${ringX}px;top:${ringY}px;width:${ringSize}px;height:${ringSize}px;${holding ? 'box-shadow:inset 0 0 0 3.5px var(--lit-dim)' : ''}"></div>${ringArc}
      <div class="ico" style="left:${icX}px;top:${icY}px;${holding ? 'color:var(--acc-lit)' : ''}">${icon(ic, icSize)}</div>`;
    const txtPos = size === 'small' ? `left:16px;right:14px;bottom:13px` : size === 'large' ? `left:24px;right:24px;bottom:22px` : `left:${ringX + ringSize + 14}px;right:20px;top:50%;transform:translateY(-50%)`;
    const nmSt = holding ? 'style="color:var(--on-lit)"' : '';
    const vlSt = holding ? 'style="color:var(--on-lit-var)"' : '';
    const lockRoom = o.fav && c.room && size === 'small' ? `<div class="val t-label clip1" ${vlSt}>${esc(c.room)}</div>` : '';
    inner += `<div class="txt" style="${txtPos}">${lockRoom}<div class="nm ${size === 'large' ? 't-title' : 't-name'} ${o.fav ? 'clip1' : 'clip2'}" ${nmSt}>${esc(c.name)}</div><div class="val t-label clip1" ${vlSt}>${esc(o.fav && size === 'small' ? value : valText)}</div></div>${warn}${pend}`;
    return `<div class="${cls.join(' ')}${holding ? ' holding' : ''}" style="${style}" ${attrs}>${inner}</div>`;
  }

  const disabledNote = '';
  if (size === 'small') {
    const isValue = c.type === 'sensor' && status !== 'unavailable';
    const roomLine = o.fav && c.room ? `<div class="val t-label clip1">${esc(c.room)}</div>` : '';
    const nameLine = `<div class="nm t-name ${o.fav || isValue ? 'clip1' : 'clip2'}">${esc(c.name)}</div>`;
    const valLine = isValue
      ? `<div class="fig t-figure num clip1">${esc(String(value).split(' ')[0])}<span class="t-label" style="margin-left:4px">${esc(String(value).split(' ').slice(1).join(' '))}</span></div>`
      : `<div class="val t-label clip1">${esc(value)}</div>`;
    const block = isValue ? `${roomLine}${valLine}${nameLine}` : `${roomLine}${nameLine}${valLine}`;
    inner = `${fill}<div class="ico" style="left:16px;top:16px">${icon(ic, 28)}</div>${sheetBtn}${warn}
      <div class="txt" style="left:16px;right:14px;bottom:15px">${block}</div>${pend}${disabledNote}`;
  } else if (size === 'wide') {
    let right = '';
    let textRight = showSheet || warn ? 64 : 20;
    if (c.type === 'climate' && status !== 'unavailable') { right = `<div class="fig t-figure num" style="position:absolute;right:${textRight}px;top:50%;transform:translateY(-50%)">${esc(c.currentShort)}</div>`; textRight += 84; }
    if (c.type === 'sensor' && status !== 'unavailable') { right = ''; }
    if (c.type === 'media' && c.art && status !== 'unavailable') {
      inner = `${fill}<div class="art" style="left:12px;top:12px;width:100px;height:100px;background-image:url('${c.art}')"></div>${sheetBtn}${warn}
        <div class="txt" style="left:128px;right:${textRight}px;top:50%;transform:translateY(-50%)"><div class="nm t-name clip1">${esc(c.title || c.name)}</div><div class="val t-label clip1">${esc(c.artist ? `${c.artist}` : valText)}</div><div class="val t-label clip1" style="margin-top:2px">${esc(o.fav ? c.room : c.name)}</div></div>${pend}`;
    } else {
      inner = `${fill}<div class="ico" style="left:20px;top:48px">${icon(ic, 28)}</div>${sheetBtn}${warn}${right}
        <div class="txt" style="left:64px;right:${textRight}px;top:50%;transform:translateY(-50%)"><div class="nm t-name clip2">${esc(c.name)}</div><div class="val t-label clip1">${esc(valText)}</div></div>${pend}`;
    }
  } else {
    // large
    let body = '';
    if (c.type === 'climate' && status !== 'unavailable') {
      body = `<div class="fig t-figureXL num" style="position:absolute;left:20px;top:64px">${esc(c.currentShort)}</div>
        <div class="stepper" style="right:92px;bottom:20px">${icon('minus', 24)}</div><div class="stepper" style="right:20px;bottom:20px">${icon('plus', 24)}</div>`;
      inner = `${fill}<div class="ico" style="left:20px;top:20px">${icon(ic, 28)}</div>${sheetBtn}${warn}${body}
        <div class="txt" style="left:20px;right:176px;bottom:20px"><div class="nm t-name clip2">${esc(c.name)}</div><div class="val t-label clip1">${esc(valText)}</div></div>${pend}`;
    } else if (c.type === 'media' && c.art && status !== 'unavailable') {
      inner = `${fill}<div class="art" style="left:16px;top:16px;width:156px;height:156px;background-image:url('${c.art}')"></div>${sheetBtn}${warn}
        <div class="ico" style="left:188px;top:24px">${icon(c.playState === 'playing' ? 'pause' : 'play', 28)}</div>
        <div class="txt" style="left:188px;right:20px;top:78px"><div class="nm t-title clip2">${esc(c.title || c.name)}</div><div class="val t-label clip1" style="margin-top:2px">${esc(c.artist || valText)}</div></div>
        <div class="txt" style="left:20px;right:20px;bottom:18px"><div class="val t-label clip1">${esc(o.fav ? `${c.name} · ${c.room}` : c.name)}</div></div>${pend}`;
    } else if (c.type === 'sensor' && status !== 'unavailable') {
      inner = `<div class="ico" style="left:20px;top:20px">${icon(ic, 28)}</div>${warn}
        <div class="fig t-figureXL num" style="position:absolute;left:20px;top:72px">${esc(String(value).split(' ')[0])}<span class="t-title" style="margin-left:6px">${esc(String(value).split(' ').slice(1).join(' '))}</span></div>
        <div class="txt" style="left:20px;right:20px;bottom:20px"><div class="nm t-name clip2">${esc(c.name)}</div><div class="val t-label clip1">${esc(c.room)}</div></div>${pend}`;
    } else {
      const big = (c.type === 'light' || c.type === 'cover') && lit && level != null && state !== 'pending'
        ? `<div class="fig t-figureXL num" style="position:absolute;left:20px;top:68px">${level}<span class="t-title" style="margin-left:2px">%</span></div>` : '';
      inner = `${fill}${big}<div class="ico" style="left:20px;top:20px">${icon(ic, 36)}</div>${sheetBtn}${warn}
        <div class="txt" style="left:20px;right:20px;bottom:20px"><div class="nm t-title clip2">${esc(c.name)}</div><div class="val t-label clip1" style="margin-top:2px">${esc(valText)}</div></div>${pend}`;
    }
  }
  return `<div class="${cls.join(' ')}" style="${style}" ${attrs}>${inner}</div>`;
}

// ------------------------------------------------------------------ room card
// The backdrop is shown sharp here. Text sits at the top on a computed scrim when the backdrop is a photo.
export function roomCard(room, o = {}) {
  const [w, h] = o.dims || [304, 320];
  const p = o.palette;
  const photo = room.photo;
  const lightOn = room.lightsOn > 0;
  const compact = w < 240;
  const meta = [room.temp, room.lightsText].filter(Boolean).join(' · ');
  const sid = `room-${room.id}-${w}`;
  // photo: the scrim's opacity is computed so the white text meets 4.5:1 at the worst pixel
  const textBottom = compact ? 120 : 96;
  const bg = photo
    ? `<div class="layer" style="background:url('${photo}') center/cover"></div>
       <div class="layer" data-scrim="${sid}" style="background:linear-gradient(180deg, ${rgba(p.scrimTone, 0.92)} 0px, ${rgba(p.scrimTone, 0.8)} ${textBottom - 20}px, transparent ${textBottom + 56}px)"></div>`
    : `<div class="layer" style="background:${generatedBackground(room.seed, undefined, { lit: lightOn })}"></div><div class="layer bd-grain"></div>`;
  const fg = photo ? '#ffffff' : 'var(--on-bd)';
  const fg2 = photo ? 'rgba(255,255,255,.92)' : 'var(--on-bd-var)';
  const txt = compact
    ? `<div style="position:absolute;left:16px;top:14px;right:14px" data-scrim-target="${sid}"><div class="t-title clip2" style="color:${fg}">${esc(room.name)}</div><div class="t-label clip2" style="color:${fg2};margin-top:2px">${esc(meta)}</div></div>`
    : `<div class="rtxt" data-scrim-target="${sid}"><div class="t-headline clip2" style="color:${fg}">${esc(room.name)}</div><div class="t-label clip2" style="color:${fg2};margin-top:2px">${esc(meta)}</div></div>`;
  const btnPos = compact ? 'top:auto;bottom:8px;right:8px' : '';
  return `<div class="room" style="width:${w}px;height:${h}px;${vars(p)};${o.style || ''}" ${o.attrs || ''}>${bg}${txt}
    ${o.noButton ? '' : `<div class="rbtn ${lightOn && !o.disabled ? 'on' : ''}" style="${btnPos}"><i></i><span style="${o.disabled ? 'color:var(--on-sf-var)' : ''}">${icon('lightbulb', 26)}</span></div>`}
    ${o.extra || ''}
  </div>`;
}

// ------------------------------------------------------------------ Home parts
export function sectionLabel(text, right = '', o = {}) {
  return `<div class="sec" style="${o.style || ''}"><span class="t-section">${esc(text)}</span>${right ? `<span class="lnk t-label">${esc(right)}${icon('chevron-right', 20)}</span>` : ''}</div>`;
}

export function statusLine(parts, o = {}) {
  const cls = o.cls || 't-headline';
  return `<div class="${cls}" style="color:var(--on-bd);${o.style || ''}">${parts
    .map((p, i, a) => `<span style="text-decoration:underline;text-decoration-thickness:2px;text-underline-offset:6px;text-decoration-color:var(--outline-bd)">${esc(p.text)}</span>${i < a.length - 1 ? '<span style="color:var(--on-bd-var);white-space:nowrap">\u00a0· </span>' : ''}`)
    .join('')}</div>`;
}

export function weather(w, o = {}) {
  const width = o.width || 380;
  const days = (o.days ?? 4);
  return `<div style="position:relative;width:${width}px;min-height:88px;border-radius:${R.card}px;background:var(--sf);display:flex;align-items:center;padding:12px 16px 12px 18px;gap:14px;color:var(--on-sf);${o.style || ''}">
    <div style="display:flex;align-items:center;gap:12px;flex:none">
      <div style="color:var(--on-sf)">${icon(WEATHER_ICON[w.now.condition], 32)}</div>
      <div><div class="t-figure num" style="color:var(--on-sf)">${esc(w.now.temp)}</div><div class="t-label" style="color:var(--on-sf-var)">${esc(w.now.text)}</div></div>
    </div>
    <div style="flex:1;display:flex;justify-content:flex-end;gap:${o.dayGap ?? 6}px">
      ${w.days.slice(0, days).map((d) => `<div style="width:${o.dayW || 50}px;display:flex;flex-direction:column;align-items:center;gap:3px">
        <div class="t-label" style="color:var(--on-sf-var)">${esc(d.day)}</div>
        <div style="color:var(--on-sf)">${icon(WEATHER_ICON[d.condition], 22)}</div>
        <div class="t-label num" style="color:var(--on-sf);white-space:nowrap">${esc(d.hi)} <span style="color:var(--on-sf-var)">${esc(d.lo)}</span></div></div>`).join('')}
    </div></div>`;
}

export function homeHeader(home, o = {}) {
  return `<div style="padding:${o.top ?? 56}px 20px 0;${o.style || ''}">
    <div class="t-greeting" style="color:var(--on-bd-var)">${esc(home.greeting)}</div>
    ${statusLine(home.status, { style: 'margin-top:4px', cls: o.statusCls })}
  </div>`;
}

// ------------------------------------------------------------------ room parts
export function backButton(o = {}) {
  return `<div style="position:absolute;left:8px;top:${o.top ?? 36}px;width:48px;height:48px;display:grid;place-items:center;z-index:5">
    <div class="disc" style="width:40px;height:40px;background:var(--sf);color:var(--on-sf)">${icon('arrow-left', 22)}</div></div>`;
}

// The room light: one 64 dp control. Tap switches every light of the room; a sideways drag sets brightness.
export function roomLight(room, o = {}) {
  const on = room.lightsOn > 0;
  const level = o.level ?? 75;
  const lang = o.lang || 'en';
  const label = lang === 'de' ? 'Licht' : 'Light';
  const val = on ? (lang === 'de' ? `${room.lightsOn} von ${room.lightCount} an · ${level} %` : `${room.lightsOn} of ${room.lightCount} on · ${level}%`) : (lang === 'de' ? 'Alle aus' : 'All off');
  return `<div class="card ${on ? 'on' : ''} ${o.disabled ? 'disabled' : ''}" style="width:${o.width || 380}px;height:${o.height || 72}px;border-radius:${R.card}px;${o.style || ''}">
    ${on && !o.disabled ? `<div class="lvl" style="width:${level}%"></div>` : ''}
    <div class="ico" style="left:20px;top:${((o.height || 72) - 28) / 2}px">${icon('lightbulb', 28)}</div>
    <div class="txt" style="left:64px;right:20px;top:50%;transform:translateY(-50%);display:flex;align-items:baseline;justify-content:space-between;gap:8px">
      <div class="nm t-name">${label}</div><div class="val t-label num">${esc(val)}</div></div>
  </div>`;
}

export function groupBlock(g, o = {}) {
  const cards = g.cards.map((c) => card(c, { ...(o.cardOpts || {}), ...(o.override?.[c.id] || {}) })).join('');
  return `<div style="margin-top:${o.top ?? 28}px">${sectionLabel(g.name)}<div class="grid" style="margin-top:10px">${cards}</div></div>`;
}

export function toggle(on) {
  return `<div style="width:64px;height:64px;display:grid;place-items:center;flex:none"><div class="sw ${on ? 'on' : ''}"><b></b></div></div>`;
}

export function sheetHeader({ ic, title, sub, right = '', lit = false }) {
  return `<div class="row" style="min-height:64px">
    <div class="disc" style="width:48px;height:48px;flex:none;background:${lit ? 'var(--acc-soft)' : 'var(--sheet-raised)'};color:${lit ? 'var(--acc-sf)' : 'var(--on-sf)'}">${icon(ic, 26)}</div>
    <div style="flex:1;min-width:0"><div class="t-title clip2" style="color:var(--on-sf)">${esc(title)}</div><div class="t-label clip1" style="color:var(--on-sf-var)">${esc(sub)}</div></div>${right}</div>`;
}

export { elevation };
