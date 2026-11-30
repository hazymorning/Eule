// Real names, values and units from the Home Assistant fixtures.
const fs = require('fs');
const FIX = process.env.FIXTURES || '/home/user/Eule-workspace/evidence/ha-lab/fixtures';

function load(inst) {
  const states = {};
  for (const s of JSON.parse(fs.readFileSync(`${FIX}/${inst}/get_states.json`, 'utf8'))) states[s.entity_id] = s;
  const forecast = JSON.parse(fs.readFileSync(`${FIX}/${inst}/weather_subscribe_forecast.json`, 'utf8'));
  return { states, forecast, images: `${FIX}/${inst}/images` };
}
const tidy = load('tidy');
const grown = load('grown');

function st(inst, id) {
  const s = inst.states[id];
  if (!s) throw new Error('no state ' + id);
  return s;
}

// Number formats: en "21.3°", de "21,3°"; percent en "75%", de "75 %".
function num(v, lang, digits = 1) {
  const s = Number(v).toFixed(digits);
  return lang === 'de' ? s.replace('.', ',') : s;
}
function temp(v, lang, digits = 1) {
  let r = num(v, lang, digits);
  if (/^-0([.,]0)?$/.test(r)) r = r.slice(1);
  return r + '°';
}
function pct(v, lang) {
  return lang === 'de' ? `${Math.round(v)} %` : `${Math.round(v)}%`;
}
function bri(b) { return Math.max(1, Math.round((b / 255) * 100)); }

module.exports = { tidy, grown, st, num, temp, pct, bri, FIX };
