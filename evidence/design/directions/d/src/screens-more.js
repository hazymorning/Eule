// Further screens: grown home, all rooms, cards, sheets, edit mode, add card,
// transition, states, 200 % font size and the lock hold.
const C = require('./components');
const P = require('./palette');
const D = require('./data');
const { icon, card, roomCard, vars, statusbar, navhandle, STR } = C;

module.exports = (H) => {
  const { T, G, s, g, IMG, R, SEEDS, PHOTO, deg, tidyRooms, roomFacts, seedFor, tidyFavourites, tidyWeather, backdrop, homeTidy, livingCards, livingRoom, roomHeader, roomLight, groups } = H;
  const out = {};

  // ---------------- 04 grown home, German ----------------
  function homeGrown({ theme = 'light' } = {}) {
    const lang = 'de';
    const L = STR.de;
    const wl = g('light.wohnzimmer_lichter'), ks = g('light.kuche_spots');
    const fav = [
      card({ type: 'light', name: 'Lichter', state: `${D.pct(D.bri(wl.attributes.brightness), lang)} · Wohnzimmer`, icon: 'lamp-floor', on: true, level: D.bri(wl.attributes.brightness), more: true, lang }),
      card({ type: 'light', name: 'Spots', state: `${D.pct(D.bri(ks.attributes.brightness), lang)} · Küche`, icon: 'lamp-ceiling', on: true, level: D.bri(ks.attributes.brightness), more: true, lang }),
      card({ type: 'switch', name: 'Kaffeemaschine', state: `${L.off} · Weitere`, icon: 'coffee', on: false, lang }),
      card({ type: 'lock', name: 'Nuki Smart Lock 3.0 Pro', state: `${L.locked} · Weitere`, icon: 'lock', lang }),
    ];
    const w = g('weather.haus_berger_vorhersage');
    const daily = G.forecast['weather.haus_berger_vorhersage'].daily.slice(1, 5);
    const weather = C.weather({
      icon: C.COND_ICON[w.state], temp: deg(w.attributes.temperature), cond: C.COND_TEXT.de[w.state],
      days: daily.map((d, i) => ({ day: ['Di', 'Mi', 'Do', 'Fr'][i], icon: C.COND_ICON[d.condition], hi: deg(d.temperature), lo: deg(d.templow) })),
    });
    const rooms = [
      { name: 'Wohnzimmer', icon: 'sofa', seed: R.living_room, temp: D.temp(g('climate.thermostat_wz').attributes.current_temperature, lang), lights: 1, lightOn: true },
      { name: 'Küche', icon: 'cooking-pot', seed: R.kitchen, temp: null, lights: 1, lightOn: true },
      { name: 'Schlafzimmer', icon: 'bed-double', seed: R.bedroom, temp: D.temp(g('sensor.temp_schlafzimmer_temperature').state, lang), lights: 1, lightOn: true },
      { name: 'Weitere', icon: 'house', seed: R.more, temp: null, lights: 4, lightOn: true },
    ].map((r) => roomCard({ ...r, lang, vars: vars(r.seed, theme) })).join('');
    const html = `<div class="screen" style="${vars(R.home, theme)}">${statusbar()}
      <div class="content">
        <div class="home-header" style="padding-top:4px"><div class="t-greet greeting">Guten Abend</div>
          <div class="status"><span class="chip">${icon('lightbulb', 24)}<span class="t-name">7 Lichter an</span></span><span class="chip">${icon('door-open', 24)}<span class="t-name">2 offen</span></span></div></div>
        <div class="section" style="margin-top:16px"><div class="grid">${fav.join('')}</div></div>
        ${weather}
        <div class="section" style="margin-top:8px"><div class="section-head"><span class="t-title">Räume</span></div></div>
        <div class="room-row">${rooms}</div>
      </div>${navhandle()}</div>`;
    return { html, lang: 'de' };
  }
  out['04-home-grown'] = () => homeGrown();

  // ---------------- 05 all rooms ----------------
  function allRooms({ theme = 'light' } = {}) {
    const levels = [['Ground Floor', tidyRooms.slice(0, 4)], ['First Floor', tidyRooms.slice(4, 8)], ['Outside', tidyRooms.slice(8)]];
    const tile = (r) => {
      const f = roomFacts(r);
      const facts = [f.temp ? `<span class="fact">${icon('thermometer', 20)}<span class="t-name">${f.temp}</span></span>` : '', `<span class="fact">${icon('lightbulb', 20)}<span class="t-name">${f.lights}</span></span>`].join('');
      return `<div class="room-card" style="${vars(seedFor(r.id), theme)};width:var(--card-w);height:212px;border-radius:28px">
        <div class="big-ic" style="left:18px;top:18px">${icon(r.icon, 56)}</div>
        <div style="position:absolute;right:12px;top:12px"><div class="light-switch ${f.lightOn ? 'on' : ''}">${icon('lightbulb', 28)}</div></div>
        <div style="position:absolute;left:18px;right:14px;bottom:16px"><div class="t-title name">${r.name}</div><div class="facts" style="gap:12px;margin-top:6px">${facts}</div></div></div>`;
    };
    const body = levels.map(([lv, rs]) => `<div class="group"><div class="group-head t-label">${lv}</div><div class="grid">${rs.map(tile).join('')}</div></div>`).join('');
    const html = `<div class="screen tall" style="${vars(R.home, theme)}">${statusbar()}
      <div class="content"><div style="display:flex;align-items:center;gap:12px;padding:8px var(--margin) 0"><div class="round-btn">${icon('arrow-left', 24)}</div><span class="t-display">All rooms</span></div>
      <div style="padding:0 var(--margin) 48px">${body}</div></div>${navhandle()}</div>`;
    return { html, full: true };
  }
  out['05-all-rooms'] = () => allRooms();

  // ---------------- 08 card sheets ----------------
  const off = STR.en.off;
  const TYPES = {
    light: { label: 'Light', rest: { name: 'Floor Lamp', icon: 'lamp-floor', state: off, more: true }, on: { name: 'Ceiling', icon: 'lamp-ceiling', on: true, level: 75, state: '75%', more: true }, off: { name: 'Floor Lamp', icon: 'lamp-floor', state: off, more: true } },
    switch: { label: 'Switch', rest: { name: 'Coffee Machine', icon: 'coffee', state: off }, on: { name: 'Desk Plug', icon: 'plug', on: true, state: 'On · 62.5 W' }, off: { name: 'Coffee Machine', icon: 'coffee', state: off } },
    climate: { label: 'Climate', rest: { name: 'Thermostat', icon: 'heater', on: true, value: '20.6°', state: 'Heating to 21°' }, on: { name: 'Thermostat', icon: 'heater', on: true, value: '20.6°', state: 'Heating to 21°' }, off: { name: 'Bedroom Thermostat', icon: 'heater', value: '18.2°', state: off } },
    cover: { label: 'Cover', rest: { name: 'Office Blind', icon: 'blinds', on: true, level: 60, state: '60% open', more: true }, on: { name: 'Office Blind', icon: 'blinds', on: true, level: 60, state: '60% open', more: true }, off: { name: 'Bedroom Shutter', icon: 'blinds', state: 'Closed', more: true } },
    media: { label: 'Media', rest: { name: 'Speaker', icon: 'speaker', on: true, state: 'Weightless · Marconi Union', more: true }, on: { name: 'Speaker', icon: 'speaker', on: true, state: 'Weightless · Marconi Union', more: true }, off: { name: 'Office Speaker', icon: 'speaker', state: 'Paused · So What', more: true } },
    scene: { label: 'Scene', rest: { name: 'Movie Night', icon: 'clapperboard', state: '' }, on: { name: 'Movie Night', icon: 'clapperboard', on: true, state: 'Done' }, off: null },
    script: { label: 'Script', rest: { name: 'Good Night', icon: 'moon', state: '' }, on: { name: 'Good Night', icon: 'moon', on: true, state: 'Running' }, off: null },
    sensor: { label: 'Sensor value', rest: { name: 'Climate Sensor', icon: 'thermometer', value: '21.3°', state: '46% humidity' }, on: null, off: null, noCommand: true },
    detector: { label: 'Door, window, motion', rest: { name: 'Window', icon: 'grid-2x2', state: 'Closed' }, on: { name: 'Patio Door', icon: 'door-open', on: true, state: 'Open' }, off: { name: 'Hallway Motion', icon: 'footprints', state: 'No motion' }, noCommand: true },
    lock: { label: 'Lock', rest: { name: 'Front Door Lock', icon: 'lock', state: 'Locked' }, on: { name: 'Front Door Lock', icon: 'lock-open', on: true, state: 'Unlocked' }, off: { name: 'Front Door Lock', icon: 'lock', state: 'Locked' } },
    camera: { label: 'Camera still', rest: { name: 'Front Door Camera', still: IMG(T, 'camera.front_door_camera.jpg'), state: '18:41' }, on: null, off: null },
    generic: { label: 'Generic', rest: { name: 'Robot Vacuum', icon: 'robot-vacuum', state: 'Docked' }, on: { name: 'Bedroom Fan', icon: 'fan', on: true, state: 'On' }, off: { name: 'Bedroom Fan', icon: 'fan', state: off } },
  };
  const ORDER = ['light', 'switch', 'climate', 'cover', 'media', 'scene', 'script', 'sensor', 'detector', 'lock', 'camera', 'generic'];
  const mk = (type, base, size, flags = [], extra = {}) => card({ type, ...base, size, flags, ...extra });

  function specPage(title, sub, inner, theme = 'light', seed = R.home) {
    return { html: `<div class="screen tall" style="${vars(seed, theme)}"><div class="spec"><div class="t-title">${title}</div><div class="t-body" style="color:var(--on-surface-variant)">${sub}</div>${inner}</div></div>`, full: true };
  }
  function sizeSheet(size, theme, types) {
    const inner = types.map((t) => {
      const d = TYPES[t];
      const base = d.on && t !== 'climate' ? d.on : d.rest;
      const ex = t === 'lock' ? {} : {};
      const o = { ...base };
      if (size !== 'small' && o.state === '75%') { o.value = '75%'; o.state = 'Warm white'; }
      if (size !== 'small' && t === 'cover') { o.value = '60%'; o.state = 'Open'; }
      if (t === 'media' && size !== 'small') o.art = IMG(T, 'media_player.living_room_speaker.jpg');
      if (t === 'sensor' && size !== 'small') { o.value = '21.3°'; }
      if (t === 'climate' && size !== 'small') { o.value = '20.6°'; }
      return `<div class="caption t-label">${d.label}</div>${mk(t, o, size, [], ex)}`;
    }).join('');
    return inner;
  }
  out['08-cards-1-small-light'] = () => {
    const cells = ORDER.map((t) => { const d = TYPES[t]; const b = t === 'switch' || t === 'lock' || t === 'detector' ? d.rest : (d.on || d.rest); return `<div><div class="caption t-label" style="margin:12px 0 6px">${d.label}</div>${mk(t, b, 'small')}</div>`; }).join('');
    return specPage('Cards, small', 'Every card type at 184 × 144 dp, light theme, at rest. Accent fill means on, open, running or playing.', `<div class="grid" style="row-gap:0">${cells}</div>`);
  };
  out['08-cards-2-small-dark'] = () => {
    const cells = ORDER.map((t) => { const d = TYPES[t]; const b = t === 'switch' || t === 'lock' || t === 'detector' ? d.rest : (d.on || d.rest); return `<div><div class="caption t-label" style="margin:12px 0 6px">${d.label}</div>${mk(t, b, 'small')}</div>`; }).join('');
    return specPage('Cards, small, dark', 'The same cards in the dark theme. Lit cards stay bright, like a lamp in a dark room.', `<div class="grid" style="row-gap:0">${cells}</div>`, 'dark');
  };
  out['08-cards-3-wide'] = () => specPage('Cards, wide', 'Every card type at 380 × 144 dp. Wide cards show the value large or a picture first.', sizeSheet('wide', 'light', ORDER));
  out['08-cards-4-large-a'] = () => specPage('Cards, large (1 of 2)', 'Every card type at 380 × 300 dp.', sizeSheet('large', 'light', ORDER.slice(0, 6)));
  out['08-cards-5-large-b'] = () => specPage('Cards, large (2 of 2)', 'Every card type at 380 × 300 dp.', sizeSheet('large', 'light', ORDER.slice(6)));

  const STATES = ['Rest', 'Pressed', 'On', 'Off', 'Disabled', 'Unavailable', 'Pending', 'Error'];
  function stateCell(t, st) {
    const d = TYPES[t];
    const na = (why) => `<div style="width:var(--card-w);min-height:var(--card-h);border-radius:var(--r-card);border:2px dashed var(--outline);display:flex;align-items:center;justify-content:center;padding:16px;text-align:center;color:var(--on-surface-variant)" class="t-state">${why}</div>`;
    switch (st) {
      case 'Rest': return mk(t, d.rest, 'small');
      case 'Pressed': return t === 'lock' ? mk(t, d.rest, 'small', ['pressed'], { hold: 0.35, state: 'Keep holding' }) : mk(t, d.rest, 'small', ['pressed']);
      case 'On': return d.on ? mk(t, d.on, 'small') : na(t === 'camera' ? 'Shows a still, no on or off' : 'Shows a value, no on or off');
      case 'Off': return d.off ? mk(t, d.off, 'small') : na(t === 'scene' || t === 'script' ? 'Runs on tap, no off' : 'No on or off');
      case 'Disabled': return mk(t, d.on && t !== 'camera' ? d.on : d.rest, 'small', ['disabled']);
      case 'Unavailable': return mk(t, d.rest, 'small', ['unavailable']);
      case 'Pending': return d.noCommand ? na('Takes no command') : (t === 'camera' ? mk(t, { ...d.rest, state: 'Refreshing' }, 'small', ['pending']) : mk(t, d.on || d.rest, 'small', ['pending'], t === 'lock' ? { state: 'Unlocking', icon: 'lock-open' } : t === 'scene' ? { state: 'Starting' } : {}));
      case 'Error': return d.noCommand ? na('Takes no command') : mk(t, d.off || d.rest, 'small', ['error']);
      default: return '';
    }
  }
  function statesSheet(types, theme = 'light', title) {
    const inner = types.map((t) => `<div class="t-title" style="margin-top:28px">${TYPES[t].label}</div><div class="grid" style="row-gap:0">${STATES.map((st) => `<div><div class="caption t-label" style="margin:12px 0 6px">${st}</div>${stateCell(t, st)}</div>`).join('')}</div>`).join('');
    return specPage(title, 'Rest, pressed, on, off, disabled (no connection or edit mode), unavailable, pending (effect shown at once, not yet confirmed) and error (returned to the real state, says why).', inner, theme);
  }
  out['08-cards-6-states-a'] = () => statesSheet(['light', 'switch', 'climate'], 'light', 'States (1 of 4)');
  out['08-cards-7-states-b'] = () => statesSheet(['cover', 'media', 'scene'], 'light', 'States (2 of 4)');
  out['08-cards-8-states-c'] = () => statesSheet(['script', 'sensor', 'detector'], 'light', 'States (3 of 4)');
  out['08-cards-9-states-d'] = () => statesSheet(['lock', 'camera', 'generic'], 'light', 'States (4 of 4)');
  out['08-cards-10-states-dark'] = () => statesSheet(['light', 'lock'], 'dark', 'States, dark');

  // ---------------- sheets ----------------
  function sheetHead(ic, name, room, right = '') {
    return `<div class="grabber"></div><div class="sheet-head"><div class="ic-disc" style="width:64px;height:64px">${icon(ic, 32)}</div><div class="grow"><div class="t-title">${name}</div><div class="t-state" style="color:var(--on-surface-variant)">${room}</div></div>${right}</div>`;
  }
  const bigSlider = (lvl, ic, val) => `<div class="slider on" style="height:72px;margin-top:20px"><div class="fill" style="width:${lvl}%"></div><div class="lbl">${icon(ic, 28)}<span class="t-value">${val}</span></div></div>`;
  function overRoom(sheet, theme = 'light') {
    const base = livingRoom({ theme, sheet: `<div class="sheet-scrim"></div><div class="sheet">${sheet}</div>` });
    return base;
  }
  out['09-light-sheet'] = () => {
    const whites = [['Candle', '#ffb45e'], ['Warm', '#ffc987'], ['Soft', '#ffdcb0'], ['Neutral', '#fff0dc'], ['Daylight', '#eef3ff']];
    const colours = ['#ff5a4e', '#ff9a3c', '#ffd23f', '#9fd356', '#3fbf7f', '#2ec4c4', '#3fa7ff', '#5b6cff', '#b45cff', '#ff6fb5'];
    const sw = (c, sel, lab) => `<div><div class="sw ${sel ? 'sel' : ''}" style="background:${c};box-shadow:inset 0 0 0 2px rgba(0,0,0,0.10)">${sel ? `<span style="color:#3a2a10">${icon('check', 28)}</span>` : ''}</div>${lab ? `<div class="sw-label t-label">${lab}</div>` : ''}</div>`;
    const sheet = `${sheetHead('lamp-floor', 'Floor Lamp', 'Living Room', '<div class="big-switch on"></div>')}
      ${bigSlider(60, 'sun-dim', '60%')}
      <div class="label t-label">White</div><div class="swatches">${whites.map((w, i) => sw(w[1], i === 1, w[0])).join('')}</div>
      <div class="label t-label">Colour</div><div class="swatches">${colours.map((c) => sw(c, false)).join('')}</div>`;
    return overRoom(sheet);
  };
  out['10-sheet-climate'] = () => {
    const th = s('climate.living_room_thermostat');
    const sheet = `${sheetHead('heater', 'Thermostat', 'Living Room · now 20.6°')}
      <div style="display:flex;align-items:center;justify-content:space-between;margin:28px 8px 4px">
        <div class="step">${icon('minus', 32)}</div>
        <div style="text-align:center"><div class="t-value-xl" style="font-size:72px;line-height:76px">${D.temp(th.attributes.temperature, 'en', 0)}</div><div class="t-state" style="color:var(--on-surface-variant)">Heating</div></div>
        <div class="step">${icon('plus', 32)}</div></div>
      <div class="label t-label">Mode</div>
      <div class="seg" style="grid-template-columns:repeat(3,1fr)"><div class="opt sel">${icon('flame', 24)}<span class="t-name">Heat</span></div><div class="opt">${icon('calendar-clock', 24)}<span class="t-name">Auto</span></div><div class="opt">${icon('power', 24)}<span class="t-name">Off</span></div></div>`;
    return overRoom(sheet);
  };
  out['10-sheet-cover'] = () => {
    const sheet = `${sheetHead('blinds', 'Blinds', 'Living Room')}
      <div style="display:flex;gap:20px;align-items:stretch;margin-top:20px">
        <div style="position:relative;width:180px;height:260px;border-radius:28px;overflow:hidden;background:var(--accent-container)">
          <div style="position:absolute;left:0;right:0;top:0;height:0%;background:var(--surface-sunken)"></div>
          <div style="position:absolute;left:50%;top:14px;width:56px;height:6px;margin-left:-28px;border-radius:3px;background:var(--on-accent)"></div>
          <div style="position:absolute;left:20px;bottom:18px;color:var(--on-accent)"><div class="t-value-xl">100%</div><div class="t-state">Open</div></div>
        </div>
        <div style="flex:1;display:flex;flex-direction:column;gap:12px">
          <div class="seg"><div class="opt sel" style="height:78px">${icon('arrow-up', 28)}<span class="t-name">Open</span></div></div>
          <div class="seg"><div class="opt" style="height:78px">${icon('square', 24)}<span class="t-name">Stop</span></div></div>
          <div class="seg"><div class="opt" style="height:78px">${icon('arrow-down', 28)}<span class="t-name">Close</span></div></div>
        </div></div>`;
    return overRoom(sheet);
  };
  out['10-sheet-media'] = () => {
    const sp = s('media_player.living_room_speaker');
    const sheet = `${sheetHead('speaker', 'Speaker', 'Living Room')}
      <div style="display:flex;gap:16px;margin-top:16px;align-items:center"><div class="art" style="width:128px;height:128px;background-image:url('${IMG(T, 'media_player.living_room_speaker.jpg')}')"></div>
        <div style="min-width:0"><div class="t-title">${sp.attributes.media_title}</div><div class="t-body" style="color:var(--on-surface-variant)">${sp.attributes.media_artist}</div>
        <div style="height:6px;border-radius:3px;background:var(--surface-sunken);margin-top:16px;width:200px;position:relative"><div style="position:absolute;left:0;top:0;bottom:0;width:${(sp.attributes.media_position / sp.attributes.media_duration) * 100}%;background:var(--on-surface);border-radius:3px"></div></div>
        <div class="t-label" style="color:var(--on-surface-variant);margin-top:6px">2:00 of 8:05</div></div></div>
      <div style="display:flex;align-items:center;justify-content:center;gap:28px;margin-top:24px">
        <div class="step" style="width:64px;height:64px">${icon('skip-back', 28)}</div>
        <div class="step" style="width:96px;height:96px;background:var(--accent);color:var(--on-accent)">${icon('pause', 40)}</div>
        <div class="step" style="width:64px;height:64px">${icon('skip-forward', 28)}</div></div>
      ${bigSlider(25, 'volume-1', '25%')}`;
    return overRoom(sheet);
  };

  // ---------------- 11 / 12 edit mode ----------------
  // Edit mode steps the canvas back to 80 % so every card gets room for its handles;
  // handles are 60 dp in the canvas, 48 dp on screen.
  const hd = (cls, ic, style = '') => `<div class="${cls}" style="${style}">${icon(ic, 24)}</div>`;
  const ec = (inner, o = {}) => `<div class="edit-card ${o.lifted ? 'lifted' : ''}" style="${o.span ? 'grid-column:span 2;' : ''}">${inner}${o.noHide ? '' : hd('h-hide', o.hideIcon || 'eye-off', o.hideStyle || '')}${o.noSize ? '' : hd('h-size', 'move-diagonal-2')}</div>`;
  function editHome({ panel = '' } = {}) {
    const theme = 'light';
    const favs = tidyFavourites('en');
    const favEdit = favs.map((f, i) => ec(f, { hideIcon: 'pin', hideStyle: i < 2 ? 'background:var(--accent);color:var(--on-accent)' : 'background:var(--surface);color:var(--on-surface);box-shadow:inset 0 0 0 2px var(--on-surface)' })).join('');
    const rooms = tidyRooms.slice(0, 3).map((r) => { const f = roomFacts(r); return `<div class="edit-card" style="flex:none">${roomCard({ name: r.name, icon: r.icon, ...f, vars: vars(seedFor(r.id), theme) })}${hd('h-hide', 'eye-off', 'top:12px;right:12px')}${hd('h-size', 'pencil', 'bottom:auto;top:12px;right:84px')}</div>`; }).join('');
    const weather = `<div class="edit-card" style="margin:0 var(--margin)"><div style="position:relative;border:2px dashed var(--on-surface-variant);border-radius:24px;padding:4px 44px 12px 0">${tidyWeather()}</div>${hd('h-hide', 'eye-off')}</div>`;
    const html = `<div class="screen" style="${vars(R.home, theme)}">${statusbar()}
      <div class="content">
        <div class="editbar"><div class="round-btn">${icon('settings', 24)}</div><span class="t-title" style="flex:1;text-align:center">Edit Home</span><span class="pill-btn main" style="padding:0 20px"><span class="t-name">Done</span></span></div>
        <div class="edit-zoom">
          <div class="section" style="margin-top:16px"><div class="group-head t-label">${icon('pin', 18)}Pinned first, then by use</div><div class="grid">${favEdit}</div></div>
          <div style="height:32px"></div>${weather}
          <div class="section" style="margin-top:24px"><div class="group-head t-label">${icon('grip-vertical', 18)}Rooms</div></div>
          <div class="room-row" style="padding-top:8px">${rooms}</div>
        </div>
      </div>
      <div class="toolbar">
        <div class="tool">${icon('image', 28)}<span class="t-label">Backdrop</span></div>
        <div class="tool">${icon('palette', 28)}<span class="t-label">Accent</span></div>
        <div class="tool">${icon('rotate-ccw', 28)}<span class="t-label">Reset Home</span></div>
      </div>${panel}${navhandle()}</div>`;
    return { html };
  }
  out['11-edit-home'] = () => editHome();
  out['11b-edit-home-accent'] = () => {
    const acc = Object.entries(P.ACCENTS).map(([n, a], i) => `<div style="text-align:center"><div class="sw ${i === 0 ? 'sel' : ''}" style="background:${P.accentRoles(n, 'light').accent}">${i === 0 ? `<span style="color:${P.accentRoles(n, 'light').onAccent}">${icon('check', 28)}</span>` : ''}</div><div class="sw-label t-label">${n[0].toUpperCase() + n.slice(1)}</div></div>`).join('');
    const panel = `<div class="sheet-scrim"></div><div class="sheet">
      <div class="grabber"></div><div class="t-title">Backdrop and accent</div>
      <div class="label t-label">Backdrop of Home</div>
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px">
        <div style="position:relative;height:132px;border-radius:24px;background:linear-gradient(180deg,var(--bd-top),var(--bd-bottom));display:flex;flex-direction:column;justify-content:flex-end;padding:14px;box-shadow:inset 0 0 0 3px var(--on-surface)"><span class="t-name">Automatic</span><span class="t-label" style="color:var(--on-surface-variant)">Calm colour</span></div>
        <div style="position:relative;height:132px;border-radius:24px;background:var(--surface-sunken);display:flex;flex-direction:column;justify-content:space-between;padding:14px">${icon('image-plus', 32)}<span class="t-name">Choose image</span></div>
      </div>
      <div class="label t-label">Accent, for everything that is on</div>
      <div class="swatches">${acc}</div>
      <div style="height:12px"></div></div>`;
    return editHome({ panel });
  };
  function editRoom({ sheet = '' } = {}) {
    const theme = 'light';
    const cards = livingCards('en');
    const L = cards.lights;
    const html = `<div class="screen" style="${vars(R.living_room, theme)}">
      <div class="content">
        <div class="room-head" style="height:232px">
          <div class="big-ic" style="top:92px;right:150px">${icon('sofa', 88)}</div>${statusbar()}
          <div class="editbar" style="position:relative;z-index:3"><div class="round-btn">${icon('arrow-left', 24)}</div><span class="t-title" style="flex:1;text-align:center">Edit room</span><span class="pill-btn main" style="padding:0 20px"><span class="t-name">Done</span></span></div>
          <div class="title" style="display:flex;align-items:flex-end;gap:12px"><div class="t-display" style="flex:1">Living Room</div><div class="round-btn">${icon('pencil', 22)}</div><div class="round-btn">${icon('image', 22)}</div></div>
        </div>
        <div class="edit-zoom">
          <div style="padding:0 var(--margin)">
            <div class="group"><div class="group-head t-label" style="justify-content:space-between"><span style="display:flex;align-items:center;gap:8px">${icon('grip-vertical', 20)}Lights</span><span style="display:flex;align-items:center;gap:6px">${icon('pencil', 20)}Rename</span></div>
              <div class="grid">${ec(L[0], { span: true })}<div class="drop-slot"></div>${ec(L[2])}</div></div>
            <div class="group" style="margin-top:36px"><div class="group-head t-label">${icon('grip-vertical', 20)}Scenes</div>
              <div class="grid">${cards.scenes.map((c) => ec(c)).join('')}</div></div>
          </div>
          <div style="position:absolute;left:30px;top:284px;z-index:9">${ec(L[1], { lifted: true })}</div>
        </div>
      </div>
      <div class="toolbar" style="grid-template-columns:repeat(4,1fr)">
        <div class="tool">${icon('plus', 28)}<span class="t-label">Add card</span></div>
        <div class="tool">${icon('list-plus', 28)}<span class="t-label">New group</span></div>
        <div class="tool">${icon('house-plus', 28)}<span class="t-label">New room</span></div>
        <div class="tool">${icon('rotate-ccw', 28)}<span class="t-label">Reset</span></div>
      </div>${sheet}${navhandle()}</div>`;
    return { html };
  }
  out['12-edit-room'] = () => editRoom();
  out['12b-edit-card'] = () => {
    const sizes = [['Small', 'small', 40, 34], ['Wide', 'wide', 84, 34], ['Large', 'large', 84, 72]];
    const sheet = `<div class="sheet-scrim"></div><div class="sheet"><div class="grabber"></div>
      <div class="sheet-head"><div class="ic-disc" style="width:64px;height:64px">${icon('lamp-floor', 32)}</div><div class="grow"><div class="t-title">Floor Lamp</div><div class="t-state" style="color:var(--on-surface-variant)">Light · Living Room</div></div></div>
      <div class="label t-label">Name</div><div class="field">${icon('pencil', 22)}<span class="t-name" style="flex:1">Floor Lamp</span></div>
      <div class="label t-label">Icon</div><div style="display:flex;gap:10px">${['lamp-floor', 'lamp', 'lightbulb', 'lamp-desk', 'lamp-ceiling', 'lamp-wall-up'].map((n, i) => `<div class="ic-disc" style="width:56px;height:56px;${i === 0 ? 'box-shadow:inset 0 0 0 3px var(--on-surface)' : ''}">${icon(n, 28)}</div>`).join('')}</div>
      <div class="label t-label">Size</div><div class="seg" style="grid-template-columns:repeat(3,1fr)">${sizes.map(([n, k, w, h]) => `<div class="opt ${k === 'small' ? 'sel' : ''}" style="height:96px;flex-direction:column;gap:6px"><span style="display:block;width:${w * 0.6}px;height:${h * 0.6}px;border-radius:6px;border:2.5px solid currentColor"></span><span class="t-name">${n}</span></div>`).join('')}</div>
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-top:20px"><div class="pill-btn" style="height:64px;justify-content:center;background:var(--surface-sunken)">${icon('pin', 24)}<span class="t-name">Pin to Home</span></div><div class="pill-btn" style="height:64px;justify-content:center;background:var(--surface-sunken)">${icon('eye-off', 24)}<span class="t-name">Hide</span></div></div>
    </div>`;
    return editRoom({ sheet });
  };

  // ---------------- 13 add card ----------------
  out['13-add-card'] = () => {
    const rows = [
      ['coffee', 'Coffee Machine', 'Kitchen · Off', true],
      ['zap', 'Coffee Machine Power', 'Kitchen · 0.4 W', false],
      ['zap', 'Coffee Machine Energy', 'Kitchen · 41.7 kWh', false],
      ['list', 'Coffee Machine LED indicator', 'Kitchen · Power', false],
      ['download', 'Coffee Machine Firmware', 'Kitchen · Up to date', false],
      ['washing-machine', 'Washing Machine Program phase', 'Utility Room · Finished', false],
      ['timer', 'Washing Machine Remaining time', 'Utility Room · 0 min', false],
    ].map(([ic, n, sub, here]) => `<div class="row-item"><div class="ic-disc">${icon(ic, 26)}</div><div class="grow"><div class="t-name">${n}</div><div class="t-state" style="color:var(--on-surface-variant)">${sub}</div></div>${here ? `<div class="t-label" style="color:var(--on-surface-variant);display:flex;align-items:center;gap:4px;padding-right:12px">${icon('check', 20)}Shown</div>` : `<div class="round-btn" style="background:var(--surface-sunken)">${icon('plus', 26)}</div>`}</div><div class="divider"></div>`).join('');
    const sheet = `<div class="sheet-scrim"></div><div class="sheet" style="padding-top:12px"><div class="grabber"></div>
      <div class="t-title" style="margin-bottom:16px">Add card to Living Room</div>
      <div class="field" style="box-shadow:inset 0 0 0 2px var(--on-surface)">${icon('search', 24)}<span class="t-name" style="flex:1">machine<span style="display:inline-block;width:2px;height:22px;background:var(--on-surface);vertical-align:-4px;margin-left:1px"></span></span><span class="round-btn" style="width:40px;height:40px;background:transparent">${icon('x', 22)}</span></div>
      <div class="t-label" style="color:var(--on-surface-variant);margin:16px 0 4px">7 of 172 controls</div>
      ${rows}</div>`;
    return editRoom({ sheet });
  };

  // ---------------- 14 transition ----------------
  // One spring drives everything: stiffness 380, damping ratio 0.9 (settles in about 340 ms).
  function spring(tMs, k = 380, zeta = 0.9) {
    let x = 0, v = 0; const c = 2 * zeta * Math.sqrt(k), dt = 0.001;
    for (let t = 0; t < tMs / 1000; t += dt) { const a = -k * (x - 1) - c * v; v += a * dt; x += v * dt; }
    return x;
  }
  function mixHex(a, b, p) {
    const pa = [1, 3, 5].map((i) => parseInt(a.slice(i, i + 2), 16)), pb = [1, 3, 5].map((i) => parseInt(b.slice(i, i + 2), 16));
    return '#' + pa.map((v, i) => Math.round(v + (pb[i] - v) * p).toString(16).padStart(2, '0')).join('');
  }
  const clamp = (v) => Math.max(0, Math.min(1, v));
  function frame(tMs) {
    if (tMs <= 0) {
      const h = homeTidy({ theme: 'light' });
      h.html = h.html.replace('<div class="room-card  " style="', '<div class="room-card  " style="transform:scale(0.97);');
      return h;
    }
    const e = spring(tMs);
    if (e > 0.995) return livingRoom({ theme: 'light' });
    const hp = P.palette(R.home, 'light'), rp = P.palette(R.living_room, 'light');
    const lerp = (a, b, k = e) => a + (b - a) * k;
    const from = { x: 16, y: 598, w: 316, h: 264, r: 32 }, to = { x: 0, y: 0, w: 412, h: 296, r: 0 };
    const rect = { x: lerp(from.x, to.x), y: lerp(from.y, to.y), w: lerp(from.w, to.w), h: lerp(from.h, to.h), r: lerp(from.r, to.r) };
    const home = homeTidy({ theme: 'light' }).html.replace(/^<div class="screen[^>]*>/, `<div class="screen" style="${vars(R.home, 'light')};background:none">`).replace('<div class="room-card  " style="', '<div class="room-card  " style="visibility:hidden;').replace('<div class="navhandle"></div>', '');
    const roomVars = vars(R.living_room, 'light');
    const body = `<div style="${roomVars};color:var(--on-surface)">${roomLight({ on: true, level: 75 })}<div style="padding:0 var(--margin)">${groups(livingCards('en'), 'en', ['lights'])}</div></div>`;
    const bodyOpacity = clamp((e - 0.55) / 0.45);
    const chrome = clamp((e - 0.75) / 0.25);
    const html = `<div class="screen" style="${vars(R.home, 'light')};background:linear-gradient(180deg,${mixHex(hp.backdropTop, rp.backdropTop, e)},${mixHex(hp.backdropBottom, rp.backdropBottom, e)})">
      <div class="audit-skip" style="position:absolute;inset:0;opacity:${clamp(1 - e * 1.5).toFixed(2)};transform:scale(${(1 - 0.05 * e).toFixed(3)});transform-origin:50% 70%">${home}</div>
      <div class="room-card audit-skip" style="${roomVars};position:absolute;left:${rect.x}px;top:${rect.y}px;width:${rect.w}px;height:${rect.h}px;border-radius:${rect.r}px">
        <div class="big-ic" style="left:${lerp(22, 412 - 28 - 128)}px;top:${lerp(22, 64)}px">${icon('sofa', Math.round(lerp(96, 128)))}</div>
        <div style="position:absolute;left:${lerp(24, 16)}px;bottom:${lerp(24, 20)}px"><div class="t-room" style="font-size:${lerp(28, 36)}px;line-height:${lerp(32, 40)}px">Living Room</div>
          <div class="facts" style="display:flex;gap:16px;margin-top:8px"><span class="fact" style="display:flex;gap:6px;align-items:center">${icon('thermometer', 22)}<span class="t-name">21.3°</span></span><span class="fact" style="display:flex;gap:6px;align-items:center;opacity:${(1 - chrome).toFixed(2)}">${icon('lightbulb', 22)}<span class="t-name">1</span></span></div></div>
        <div style="position:absolute;right:20px;bottom:20px;opacity:${clamp(1 - e * 2).toFixed(2)}"><div class="light-switch on">${icon('lightbulb', 30)}</div></div>
        <div style="position:absolute;top:0;left:0;right:0;opacity:${chrome.toFixed(2)}">${statusbar()}</div>
        <div class="round-btn" style="position:absolute;left:16px;top:40px;opacity:${chrome.toFixed(2)}">${icon('arrow-left', 24)}</div>
      </div>
      <div class="audit-skip" style="position:absolute;left:0;right:0;top:${rect.y + rect.h}px;opacity:${bodyOpacity.toFixed(2)};transform:translateY(${((1 - bodyOpacity) * 32).toFixed(1)}px)">${body}</div>
      ${navhandle()}</div>`;
    return { html, audit: false };
  }
  const FRAMES = [0, 60, 140, 400];
  FRAMES.forEach((t, i) => { out[`14-transition-frame-${i + 1}`] = () => frame(t); });
  out['14-transition'] = () => {
    const dir = require('path').resolve(__dirname, '..');
    const pct = FRAMES.map((t) => Math.round(spring(t) * 100));
    const caps = [
      ['0 ms', 'Finger down: the room card sinks to 97 %, haptic tick.'],
      [`60 ms · ${pct[1]} %`, 'The card grows from where it was; Home fades and steps back; the backdrop mixes toward the room’s palette.'],
      [`140 ms · ${pct[2]} %`, 'The card becomes the room header; the name travels and grows; the room’s cards rise in.'],
      ['about 340 ms', 'Settled. The back gesture drives the same spring backwards under the finger and can be let go at any point.'],
    ];
    const cells = [1, 2, 3, 4].map((i) => `<div><img src="file://${dir}/14-transition-frame-${i}.png" style="width:190px;height:422px;border-radius:14px;display:block;box-shadow:0 0 0 1px var(--outline)"><div style="font-size:12px;line-height:15px;margin-top:5px"><b>${caps[i - 1][0]}</b><br>${caps[i - 1][1]}</div></div>`).join('');
    return { html: `<div class="screen" style="${vars(R.home, 'light')};background:var(--surface)"><div style="display:grid;grid-template-columns:190px 190px;gap:6px 12px;padding:4px 10px 0">${cells}</div></div>`, audit: false };
  };

  // ---------------- 15 states ----------------
  const notice = (ic, text) => `<div class="notice">${icon(ic, 20)}<span class="t-greet">${text}</span></div>`;
  out['15a-reconnecting'] = () => homeTidy({ theme: 'light', notice: notice('refresh-cw', 'Reconnecting to Home Assistant') });
  out['15b-offline'] = () => homeTidy({ theme: 'dark', notice: notice('wifi-off', 'No network. Showing the last known state.'), offline: true });
  out['15c-error'] = () => livingRoom({ theme: 'light', over: { floor: { flags: ['error'] } } });
  out['15d-unavailable'] = () => {
    const lang = 'de';
    const cards = [
      card({ type: 'light', name: 'Hue ambiance spot 1', icon: 'lightbulb', on: true, level: 86, state: '86 %', more: true, lang }),
      card({ type: 'light', name: 'Hue color lamp 3', icon: 'lightbulb', flags: ['unavailable'], lang }),
      card({ type: 'light', name: 'Steckdose Weihnachtsbaum', icon: 'lightbulb', on: true, state: 'An', lang }),
      card({ type: 'light', name: '0x84fd27fffe6d1a2e', icon: 'lightbulb', state: 'Aus', more: true, lang }),
      card({ type: 'detector', name: 'Kellerfenster', icon: 'grid-2x2', flags: ['unavailable'], lang }),
      card({ type: 'detector', name: 'Terrassentür', icon: 'door-open', on: true, state: 'Offen', lang }),
      card({ type: 'camera', name: 'Reolink E1 Zoom', flags: ['unavailable'], lang }),
      card({ type: 'switch', name: 'tasmota_5F3A21', icon: 'plug', flags: ['unavailable'], lang }),
    ];
    const html = `<div class="screen" style="${vars(R.more, 'light')}">
      <div class="content">${roomHeader({ name: 'Weitere', icon: 'house', facts: [['lightbulb', '4 an']] })}
      ${roomLight({ on: true, level: 86, lang: 'de' })}
      <div style="padding:0 var(--margin)"><div class="group"><div class="group-head t-label">Licht und Geräte</div><div class="grid">${cards.join('')}</div></div></div></div>${navhandle()}</div>`;
    return { html, lang: 'de' };
  };
  out['15e-empty-room'] = () => {
    const seed = { h: P.hashHue('Workshop'), C: 0.035 };
    const html = `<div class="screen" style="${vars(seed, 'light')}"><div class="content">
      ${roomHeader({ name: 'Workshop', icon: 'hammer', facts: [] })}
      <div style="display:flex;flex-direction:column;align-items:center;text-align:center;padding:72px 40px 0;gap:16px">
        <div style="color:var(--on-surface-variant)">${icon('layout-grid', 64)}</div>
        <div class="t-title">No cards yet</div>
        <div class="t-body" style="color:var(--on-surface-variant)">Add any control from Home Assistant.</div>
        <span class="pill-btn main" style="height:64px;padding:0 28px;margin-top:8px">${icon('plus', 26)}<span class="t-name">Add card</span></span>
      </div></div>${navhandle()}</div>`;
    return { html };
  };
  out['15f-first-start'] = () => {
    const html = `<div class="screen" style="${vars(R.home, 'light')}">${statusbar()}<div class="content" style="padding:0 24px">
      <div style="margin-top:120px;color:var(--on-surface)">${icon('house', 96)}</div>
      <div class="t-greet" style="color:var(--on-surface-variant);margin-top:32px">Found on this network</div>
      <div class="t-display" style="margin-top:4px">Maple House</div>
      <div class="t-body" style="color:var(--on-surface-variant);margin-top:6px">homeassistant.local:8123</div>
      <div style="position:absolute;left:24px;right:24px;top:600px;display:flex;flex-direction:column;gap:12px">
        <span class="pill-btn main" style="height:64px;justify-content:center">${icon('log-in', 24)}<span class="t-name">Sign in</span></span>
        <span class="pill-btn" style="height:64px;justify-content:center;background:transparent;box-shadow:inset 0 0 0 2px var(--outline)">${icon('keyboard', 24)}<span class="t-name">Enter address</span></span>
      </div></div>${navhandle()}</div>`;
    return { html };
  };

  // ---------------- 16 200 % ----------------
  out['16-home-font-200'] = () => homeTidy({ theme: 'light', fs: 2 });

  // ---------------- 17 lock hold ----------------
  out['17-lock-hold'] = () => {
    const stages = [
      ['Rest', 'The ring shows that this control is held, not tapped. A tap only nudges the ring.', { state: 'Locked · Hold to unlock' }],
      ['0.4 s', 'Finger on the round control: the ring fills from touch-down, with a light haptic tick at each third.', { flags: ['pressed'], hold: 0.33, state: 'Keep holding' }],
      ['1.0 s', 'Letting go before the end runs the ring back; nothing is sent.', { flags: ['pressed'], hold: 0.83, state: 'Keep holding' }],
      ['1.2 s', 'Complete: strong haptic, the command is sent, the card shows it at once.', { on: true, icon: 'lock-open', hold: 1, flags: ['pending'], state: 'Unlocking' }],
      ['Confirmed', 'Home Assistant confirms. Locking again takes the same hold.', { on: true, icon: 'lock-open', state: 'Unlocked · Hold to lock' }],
    ];
    const inner = stages.map(([t, d, o]) => `<div style="margin-top:18px"><div class="t-name">${t}</div><div class="t-state" style="color:var(--on-surface-variant);margin:2px 0 8px">${d}</div>${card({ type: 'lock', size: 'wide', name: 'Front Door Lock', icon: 'lock', ...o })}</div>`).join('');
    return specPage('Lock: press and hold', 'Only the round control acts, and only after 1.2 s of holding. A long press anywhere else on the card opens edit mode, as everywhere.', inner);
  };

  return out;
};
