// Lucide icons (ISC), one stroke weight: 1.75 dp at every size (absolute stroke width).
'use strict';
const fs = require('fs');
const path = require('path');
const DIR = process.env.LUCIDE_DIR || '/tmp/zuhause/design-a/lucide/pkg/package/icons';
const STROKE_DP = 1.75;
const cache = {};
function inner(name) {
  if (!cache[name]) {
    const f = path.join(DIR, name + '.svg');
    if (!fs.existsSync(f)) throw new Error('missing icon ' + name);
    cache[name] = fs.readFileSync(f, 'utf8').replace(/^[\s\S]*?<svg[^>]*>/, '').replace(/<\/svg>\s*$/, '');
  }
  return cache[name];
}
// size in dp; colour defaults to currentColor. Class "i" marks it for the contrast check.
function icon(name, size = 24, extra = '') {
  const sw = (STROKE_DP * 24) / size;
  return `<svg class="i" ${extra} width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${sw.toFixed(3)}" stroke-linecap="round" stroke-linejoin="round">${inner(name)}</svg>`;
}
module.exports = { icon, STROKE_DP };
