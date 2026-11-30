// Screen compositions of direction A.
'use strict';
const { palette, HUES, vars } = require('./palette');
const { card, roomCard, weather, homeHeader, phone, photoBackdrop, photo, esc, icon } = require('./ui');
const { T, weather: wx, st } = require('./data');
const { build, TIDY_ROOMS, roomSummary, B } = require('./model');
const fs = require('fs');

let SEEDS = {};
try { SEEDS = JSON.parse(fs.readFileSync('/tmp/zuhause/design-a/photo-seeds.json', 'utf8')); } catch (e) { /* photos not fetched */ }
const seedOf = (id) => { const s = SEEDS[`u-${id}.jpg`]; return s ? { H: s.H, C: s.C } : HUES.stone; };
const PH = { home: '1600585154340-be6161a56a0c', living: '1502672260266-1c1ef2d93688', kitchen: '1556911220-bff31c812dba', bedroom: '1505693416388-ac5ce068fe85', garden: '1558904541-efa843a96f01' };

// ---------- Home ----------
function tidyFavourites(lang, extra = {}) {
  const b = build('tidy', lang, null);
  return [
    b('light', 'light.living_room_ceiling', 's', extra.ceiling),
    b('light', 'light.kitchen_ceiling', 's', extra.kitchen),
    b('scene', 'scene.movie_night', 's', extra.scene),
    b('lock', 'lock.front_door_lock', 's', Object.assign({ name: 'Front Door' }, extra.lock)),
  ];
}
function homeTidy({ theme = 'light', accent = 'brass', withPhotos = false, fs: fsc = 1, lang = 'en', notice = '', favExtra = {}, cardsOverride, time, roomOpts = {}, overlay = '', homeStyle = '' } = {}) {
  const t = T[lang];
  const seed = withPhotos ? seedOf(PH.home) : HUES.paper;
  const p = palette(seed, theme, accent);
  const rooms = TIDY_ROOMS.map((r) => roomSummary('tidy', lang, r));
  if (withPhotos) {
    rooms[0].photo = photo(PH.living); rooms[0].seed = seedOf(PH.living);
    rooms[1].photo = photo(PH.kitchen); rooms[1].seed = seedOf(PH.kitchen);
  }
  const favs = cardsOverride || tidyFavourites(lang, favExtra);
  const body = `${notice}
    ${homeHeader(t.greeting, ['4 lights on', 'Patio door open'])}
    <div class="section" style="margin-top:24px"><div class="section-head"><span class="t-heading">${t.favourites}</span></div>
      <div class="grid">${favs.map(card).join('')}</div></div>
    <div class="section" style="margin-top:28px">${weather(wx('tidy', lang))}</div>
    <div class="section" style="margin-top:20px"><div class="section-head"><span class="t-heading">${t.rooms}</span>
      <span class="link t-label">${t.allRooms}${icon('chevron-right', 20)}</span></div>
      <div class="roomrow">${rooms.slice(0, 3).map((r, i) => roomCard(r, theme, accent, lang, i === 0 ? roomOpts : { disabled: roomOpts.disabled })).join('')}</div></div>`;
  // Tone alpha: the lowest value in [0.70, 0.92] at which every text box on Home passes at its worst spot (found by measuring: 0.86 for this image in light).
  const backdrop = withPhotos ? photoBackdrop(photo(PH.home), theme === 'light' ? 0.86 : 0.76) : '';
  return phone({ p, body: homeStyle ? `<div style="${homeStyle}">${body}</div>` : body, fs: fsc, backdrop, time, overlay });
}



// ---------- Home, grown instance (German) ----------
function homeGrown({ theme = 'light', accent = 'brass' } = {}) {
  const lang = 'de', t = T[lang];
  const p = palette(HUES.paper, theme, accent);
  const b = build('grown', lang, null);
  const favs = [
    b('light', 'light.wohnzimmer_lichter', 's'),
    b('light', 'light.kuche_spots', 's'),
    b('scene', 'script.kaffee', 's'),
    b('media', 'media_player.sonos_arc', 's'),
  ];
  const rooms = [
    { name: 'Wohnzimmer', hue: 'clay', icon: 'sofa', temp: null, lightsOn: 3, hasLights: true },
    { name: 'Küche', hue: 'ochre', icon: 'cooking-pot', temp: null, lightsOn: 3, hasLights: true },
    { name: 'Schlafzimmer', hue: 'slate', icon: 'bed-double', temp: t.deg(parseFloat(st('grown', 'sensor.temp_schlafzimmer_temperature').state)), lightsOn: 1, hasLights: true },
    { name: 'Weitere', hue: 'stone', icon: 'house', temp: null, lightsOn: 1, hasLights: true },
  ];
  const body = `${homeHeader(t.greeting, ['8 Lichter an', 'Terrassentür offen', 'Fenster WZ rechts offen'])}
    <div class="section" style="margin-top:24px"><div class="section-head"><span class="t-heading">${t.favourites}</span></div>
      <div class="grid">${favs.map(card).join('')}</div></div>
    <div class="section" style="margin-top:28px">${weather(wx('grown', lang))}</div>
    <div class="section" style="margin-top:20px"><div class="section-head"><span class="t-heading">${t.rooms}</span></div>
      <div class="roomrow">${rooms.slice(0, 2).map((r) => roomCard(r, theme, accent, lang)).join('')}</div></div>`;
  return phone({ p, body });
}

// ---------- All rooms ----------
function allRooms({ theme = 'light', accent = 'brass' } = {}) {
  const lang = 'en';
  const p = palette(HUES.paper, theme, accent);
  const rooms = TIDY_ROOMS.map((r) => roomSummary('tidy', lang, r));
  const levels = [['Ground Floor', rooms.filter((r) => r.level === 'Ground Floor')], ['First Floor', rooms.filter((r) => r.level === 'First Floor')],
    ['Basement', rooms.filter((r) => r.level === 'Basement')], ['Outside', rooms.filter((r) => !r.level)]];
  const tile = (r) => {
    const rp = palette(HUES[r.hue], theme, accent);
    const meta = [r.temp, r.hasLights ? T.en.lightsOn(r.lightsOn) : null].filter(Boolean).join(' · ');
    return `<div class="roomtile" style="${vars(rp)}"><div class="rt-top">${icon(r.icon, 28)}${r.hasLights ? `<span class="lightdisc sm ${r.lightsOn ? 'on' : ''}">${icon('lightbulb', 24)}</span>` : ''}</div>
      <div><div class="t-name" style="font-size:calc(19px*var(--fs));line-height:calc(24px*var(--fs))">${esc(r.name)}</div><div class="t-state" style="color:var(--fieldInkMuted)">${esc(meta)}</div></div></div>`;
  };
  // Levels are shown only on this screen; "Outside" is how a room without a level is grouped (copy key all_rooms_outside).
  const body = `<div class="edit-head" style="padding-left:8px"><span class="iconbtn">${icon('arrow-left', 24)}</span><span class="t-title" style="flex:1;margin-left:4px">${T.en.allRooms}</span></div>
    ${levels.map(([lv, rs]) => `<div class="group-title t-heading" style="margin-top:12px">${lv}</div><div class="grid" style="margin-top:4px">${rs.map(tile).join('')}</div>`).join('')}`;
  return phone({ p, body });
}

// ---------- Room ----------
function roomScreen({ theme = 'light', accent = 'brass', photoId = null, lang = 'en', groups, edit = false, overlay = '', full = false, cardTweak = {}, topExtra = '' } = {}) {
  const t = T[lang];
  const r = roomSummary('tidy', lang, TIDY_ROOMS[0]);
  const seed = photoId ? seedOf(photoId) : HUES[r.hue];
  const p = palette(seed, theme, accent);
  const b = build('tidy', lang, 'Living Room');
  const tw = (k, c) => Object.assign(c, cardTweak[k] || {});
  const G = groups || [
    [t.groups.lights, [tw('ceiling', b('light', 'light.living_room_ceiling', 'w')), tw('floor', b('light', 'light.floor_lamp', 's')), tw('tv', b('light', 'light.tv_backlight', 's'))]],
    [t.groups.media, [tw('speaker', b('media', 'media_player.living_room_speaker', 'w')), tw('tvset', b('media', 'media_player.living_room_tv', 'w'))]],
    [t.groups.climate, [tw('thermostat', b('climate', 'climate.living_room_thermostat', 's')), tw('blinds', b('cover', 'cover.living_room_blinds', 's'))]],
    [t.groups.openings, [tw('door', b('detector', 'binary_sensor.patio_door', 's')), tw('window', b('detector', 'binary_sensor.living_room_window', 's'))]],
    [t.groups.scenes, [tw('movie', b('scene', 'scene.movie_night', 's')), tw('relax', b('scene', 'scene.relax', 's'))]],
  ];
  const hum = st('tidy', r.hum).state;
  const lightsOnPct = 75;
  const top = `<div class="room-top ${photoId ? 'photo' : ''}">
      <div class="navrow">${photoId ? `<span class="backbtn"><span>${icon('arrow-left', 24)}</span></span>` : `<span class="iconbtn">${icon('arrow-left', 24)}</span>`}</div>
      <h1 class="t-display" style="margin-top:${photoId ? 150 : 28}px">${esc(r.name)}</h1>
      <div class="meta t-state">${r.temp} · ${t.humidity(hum)}</div>
      <div class="roomlight"><span class="lightdisc on">${icon('lightbulb', 28)}</span>
        <div class="slider on" style="--fill:${lightsOnPct}%"><div class="sfill"></div><span class="t-label">${t.lights}</span><span class="t-state">${t.ofOn(1, 3)} · ${t.pct(lightsOnPct)}</span></div></div>
      ${topExtra}
    </div>`;
  const groupsHtml = `<div class="groups">${G.map(([title, cards]) => `<div class="group"><div class="group-title t-heading">${esc(title)}${edit ? `<span class="iconbtn" style="margin-right:-12px">${icon('grip-vertical', 20)}</span>` : ''}</div><div class="grid">${cards.map((c) => card(Object.assign(c, edit && !c.noGrip ? { grip: true } : {}))).join('')}</div></div>`).join('')}</div>`;
  let backdrop = '';
  if (photoId) {
    backdrop = `<div class="backdrop">
      <div class="photo" style="background-image:url('${photo(photoId)}');--blur:40px"></div><div class="tone" style="--tone:${theme === 'light' ? 0.76 : 0.74}"></div>
      <div style="position:absolute;left:0;right:0;top:0;height:480px;background:url('${photo(photoId)}') center 40%/cover;${theme === 'dark' ? 'filter:brightness(.8);' : ''}-webkit-mask-image:linear-gradient(to bottom,#000 0,#000 50%,transparent 90%)"></div>
      <div style="position:absolute;left:0;right:0;top:0;height:112px;background:linear-gradient(to bottom,color-mix(in oklab,var(--bg) 78%,transparent),transparent)"></div>
      <div style="position:absolute;left:0;right:0;top:120px;height:380px;background:linear-gradient(to bottom,transparent 0,color-mix(in oklab,var(--bg) var(--legibility),transparent) 36%,color-mix(in oklab,var(--bg) var(--legibility),transparent) 60%,transparent 100%)"></div></div>`;
  }
  const body = top + groupsHtml;
  const legibility = theme === 'dark' ? '84%' : '80%'; // computed per image: lowest band alpha that passes the contrast guarantee
  return phone({ p: Object.assign({}, p, photoId ? { field: 'transparent' } : {}), body: body.replace('class="room-top', `style="--legibility:${legibility}" class="room-top`), backdrop: backdrop.replace('<div class="backdrop">', `<div class="backdrop" style="--legibility:${legibility}">`), overlay, extraClass: 'edge ' + (edit ? 'editing ' : '') + (full ? 'full' : '') });
}

function catalogSheets() {
  const { sheet } = require('./catalog');
  const mk = (name, o) => Object.assign({ name, full: true, h: 600 }, sheet(o));
  return [
    mk('08-cards-small-light', { size: 's', theme: 'light' }),
    mk('08-cards-small-dark', { size: 's', theme: 'dark' }),
    mk('08-cards-wide-light', { size: 'w', theme: 'light', cols: 4 }),
    mk('08-cards-large-light-1', { size: 'l', theme: 'light', cols: 4, types: ['Light', 'Switch', 'Climate', 'Cover', 'Media', 'Scene', 'Script'] }),
    mk('08-cards-large-light-2', { size: 'l', theme: 'light', cols: 4, types: ['Sensor value', 'Door, window, motion', 'Leak, smoke', 'Lock', 'Camera still', 'Generic'] }),
    mk('08-cards-wide-dark', { size: 'w', theme: 'dark', cols: 4 }),
  ];
}

function all() {
  return [
    { name: '01-home-light', html: homeTidy({ theme: 'light' }) },
    { name: '02-home-dark', html: homeTidy({ theme: 'dark' }) },
    { name: '03-home-photo', html: homeTidy({ theme: 'light', withPhotos: true }) },
    { name: '04-home-grown', html: homeGrown({ theme: 'light' }) },
    { name: '05-all-rooms', html: allRooms({ theme: 'light' }) },
    { name: '06-room-light', html: roomScreen({ theme: 'light' }) },
    { name: '07-room-dark-photo', html: roomScreen({ theme: 'dark', photoId: PH.living }) },
    ...catalogSheets(),
    ...require('./screens3').more(),
  ];
}
module.exports = { all, homeTidy, tidyFavourites, PH, seedOf, roomScreen, homeGrown, allRooms };
