// HTML builders for every component of direction D.
const { icon } = require('./icons');
const P = require('./palette');

const STR = {
  en: {
    on: 'On', off: 'Off', open: 'Open', closed: 'Closed', locked: 'Locked', unlocked: 'Unlocked',
    playing: 'Playing', paused: 'Paused', idle: 'Idle', motion: 'Motion', noMotion: 'No motion',
    unavailable: 'Not reachable', unknown: 'Unknown', error: 'Didn’t respond', running: 'Running', done: 'Done',
    heatingTo: (t) => `Heating to ${t}`, setTo: (t) => `Set to ${t}`, docked: 'Docked', cleaning: 'Cleaning',
    hold: 'Hold to unlock', holdLock: 'Hold to lock', keepHolding: 'Keep holding', unlocking: 'Unlocking',
    rooms: 'Rooms', allRooms: 'All rooms', quiet: 'All quiet',
  },
  de: {
    on: 'An', off: 'Aus', open: 'Offen', closed: 'Geschlossen', locked: 'Abgeschlossen', unlocked: 'Aufgeschlossen',
    playing: 'Spielt', paused: 'Pausiert', idle: 'Bereit', motion: 'Bewegung', noMotion: 'Keine Bewegung',
    unavailable: 'Nicht erreichbar', unknown: 'Unbekannt', error: 'Hat nicht reagiert', running: 'Läuft', done: 'Fertig',
    heatingTo: (t) => `Heizt auf ${t}`, setTo: (t) => `Auf ${t} gestellt`, docked: 'In der Station', cleaning: 'Saugt',
    hold: 'Halten zum Aufschließen', holdLock: 'Halten zum Abschließen', keepHolding: 'Weiter halten', unlocking: 'Schließt auf',
    rooms: 'Räume', allRooms: 'Alle Räume', quiet: 'Alles ruhig',
  },
};

// CSS custom properties for one palette + accent + warning.
function vars(seed, theme, accent = 'marigold') {
  const p = P.palette(seed, theme);
  const a = P.accentRoles(accent, theme);
  const w = P.WARNING[theme];
  const m = {
    '--bd-top': p.backdropTop, '--bd-bottom': p.backdropBottom, '--field': p.field, '--field-deep': p.fieldDeep, '--field-icon': p.fieldIcon,
    '--surface': p.surface, '--surface-pressed': p.surfacePressed, '--surface-sunken': p.surfaceSunken, '--outline': p.outline,
    '--on-surface': p.onSurface, '--on-surface-variant': p.onSurfaceVariant, '--on-image-variant': p.onImageVariant, '--scrim': p.scrim,
    '--accent': a.accent, '--accent-container': a.accentContainer, '--on-accent': a.onAccent, '--accent-outline': a.accentOutline,
    '--warning': w.warning, '--on-warning': w.onWarning, '--warning-container': w.warningContainer, '--warning-on-image': P.WARNING.dark.warning,
  };
  return Object.entries(m).map(([k, v]) => `${k}:${v}`).join(';');
}

function statusbar(time = '18:42') {
  return `<div class="statusbar"><span>${time}</span><span class="sys"><span class="sig"></span><span class="bat"></span></span></div>`;
}
const navhandle = () => '<div class="navhandle"></div>';

// ---------- device card ----------
// o: {type, size, name, sub, icon, on, level, value, valueSmall, state, more, flags[], art, still, hold, swatch, lang}
function card(o) {
  const L = STR[o.lang || 'en'];
  const size = o.size || 'small';
  const flags = o.flags || [];
  const cls = ['card', size === 'small' ? '' : size, o.on ? 'on' : '', ...flags].filter(Boolean).join(' ');
  const unavailable = flags.includes('unavailable');
  const icSize = size === 'large' ? (o.value || o.art || o.type === 'camera' ? 48 : 96) : 32;
  let stateHtml = o.state ?? '';
  if (unavailable) stateHtml = L.unavailable;
  if (flags.includes('error')) stateHtml = `${icon('triangle-alert', 20)}<span>${L.error}</span>`;
  if (flags.includes('disabled') && o.on) stateHtml = `<span class="dot"></span>${stateHtml}`;
  const band = o.on && o.level != null && !unavailable ? `<div class="band" style="width:${o.level}%"></div>` : '';
  const more = o.more && !unavailable && !flags.includes('disabled') ? `<div class="more"><i>${icon('ellipsis', 24)}</i></div>` : '';
  const pending = flags.includes('pending') ? '<div class="pending"></div>' : '';
  const sub = o.sub ? `<div class="t-state room" style="opacity:1">${o.sub}</div>` : '';
  const mainIcon = unavailable ? icon('unplug', icSize) : icon(o.icon || 'cctv', icSize);

  if (o.type === 'camera') {
    return `<div class="${cls} camera" style="${o.style || ''}"><div class="still" style="background-image:url('${o.still}')${unavailable ? ';opacity:0' : ''}"></div>
      ${unavailable ? `<div style="position:absolute;inset:0;background:var(--surface-sunken)"></div><div style="position:relative;padding:16px;color:var(--on-surface-variant)">${icon('cctv-off', icSize)}</div>` : ''}
      <div class="cap" ${unavailable ? 'style="background:none;color:var(--on-surface-variant)"' : ''}><div class="name t-name">${o.name}</div><div class="state t-state">${stateHtml}</div></div>${pending}</div>`;
  }

  let top = '';
  let right = '';
  if (o.type === 'lock') {
    const prog = o.hold || 0;
    const r = 34, circ = 2 * Math.PI * r;
    top = `<div class="hold"><svg class="ring" viewBox="0 0 72 72" width="72" height="72"><circle class="track" cx="36" cy="36" r="${r}"/>${prog > 0 ? `<circle class="prog" cx="36" cy="36" r="${r}" stroke-dasharray="${circ * prog} ${circ}"/>` : ''}</svg><div class="disc">${icon(unavailable ? 'unplug' : o.icon, 32)}</div></div>`;
  } else {
    top = mainIcon;
  }
  if (unavailable) o = { ...o, value: null };
  if (o.value && size === 'small') right = `<div class="t-value value-r">${o.value}</div>`;
  let body = '';
  if (size === 'small') {
    body = `<div class="top">${top}${right}</div>${more}<div class="grow"></div><div class="name t-name">${o.name}</div>${sub}<div class="state t-state ${o.strong ? 'strong' : ''}">${stateHtml}</div>`;
  } else if (size === 'wide') {
    const val = o.value && !o.art ? `<div class="t-value-xl" style="position:absolute;right:20px;bottom:14px">${o.value}</div>` : '';
    if (o.art) {
      body = `<div style="display:flex;gap:16px;align-items:stretch;flex:1"><div class="art" style="width:112px;min-height:112px;background-image:url('${o.art}')"></div><div style="display:flex;flex-direction:column;flex:1;min-width:0;padding-right:36px">${top}<div class="grow"></div><div class="name t-name">${o.name}</div>${sub}<div class="state t-state">${stateHtml}</div></div></div>${more}`;
    } else {
      body = `<div class="top">${top}</div>${more}<div class="grow"></div><div style="max-width:220px"><div class="name t-name">${o.name}</div>${sub}<div class="state t-state ${o.strong ? 'strong' : ''}">${stateHtml}</div></div>${val}`;
    }
  } else {
    const art = o.art ? `<div class="art" style="width:100%;height:172px;background-image:url('${o.art}');margin:4px 0 0"></div>` : '';
    const val = o.value && !o.art ? `<div class="t-value-xl" style="margin-top:8px">${o.value}</div>` : '';
    const lockTop = o.type === 'lock' ? `<div style="display:flex;justify-content:center;flex:1;align-items:center;transform:scale(1.5)">${top}</div>` : '';
    body = `${o.type === 'lock' ? '' : `<div class="top">${top}</div>`}${more}${lockTop}${art}${val}<div class="grow"></div><div class="name t-title">${o.name}</div>${sub}<div class="state t-state ${o.strong ? 'strong' : ''}">${stateHtml}</div>`;
  }
  return `<div class="${cls}" style="${o.style || ''}">${band}${body}${pending}</div>`;
}

// ---------- room card ----------
function roomCard(o) {
  const L = STR[o.lang || 'en'];
  const style = `${o.vars || ''};${o.style || ''}`;
  const photo = o.photo ? `<div class="photo" style="background-image:url('${o.photo}')"></div><div class="scrim"></div>` : '';
  const big = o.photo ? '' : `<div class="big-ic">${icon(o.icon, o.bigSize || 96)}</div>`;
  const facts = [];
  if (o.temp) facts.push(`<span class="fact">${icon('thermometer', 22)}<span class="t-name">${o.temp}</span></span>`);
  if (o.lights != null) facts.push(`<span class="fact">${icon('lightbulb', 22)}<span class="t-name">${o.lights}</span></span>`);
  const sw = o.hasLights === false ? '' : `<div class="switch"><div class="light-switch ${o.lightOn ? 'on' : ''} ${o.disabled ? 'disabled' : ''}">${icon('lightbulb', 30)}</div></div>`;
  return `<div class="room-card ${o.photo ? 'photo-card' : ''} ${o.cls || ''}" style="${style}">${photo}${big}
    <div class="info"><div class="t-room name">${o.name}</div><div class="facts">${facts.join('')}</div></div>${sw}</div>`;
}

// ---------- weather ----------
function weather(o) {
  const days = o.days.map((d) => `<div class="day"><span class="t-label" style="color:var(--on-surface-variant)">${d.day}</span>${icon(d.icon, 28)}<span class="hl"><span class="t-name">${d.hi}</span><span class="t-label lo">${d.lo}</span></span></div>`).join('');
  return `<div class="weather"><div class="now">${icon(o.icon, 44)}<div><div class="t-value">${o.temp}</div><div class="t-label" style="color:var(--on-surface-variant)">${o.cond}</div></div></div><div class="days">${days}</div></div>`;
}

const COND_ICON = { cloudy: 'cloud', rainy: 'cloud-rain', partlycloudy: 'cloud-sun', sunny: 'sun', snowy: 'cloud-snow', 'snowy-rainy': 'cloud-snow', fog: 'cloud-fog', pouring: 'cloud-rain', 'clear-night': 'moon', windy: 'wind', lightning: 'cloud-lightning', hail: 'cloud-hail' };
const COND_TEXT = {
  en: { cloudy: 'Cloudy', rainy: 'Rain', partlycloudy: 'Partly cloudy', sunny: 'Sunny', snowy: 'Snow', 'snowy-rainy': 'Sleet', fog: 'Fog' },
  de: { cloudy: 'Bewölkt', rainy: 'Regen', partlycloudy: 'Teils bewölkt', sunny: 'Sonnig', snowy: 'Schnee', 'snowy-rainy': 'Schneeregen', fog: 'Nebel' },
};

module.exports = { STR, vars, statusbar, navhandle, card, roomCard, weather, COND_ICON, COND_TEXT, icon };
