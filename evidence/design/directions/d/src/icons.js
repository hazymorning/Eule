// Lucide icons (ISC licence), drawn at one stroke weight at every size.
// The stroke is constant in dp (vector-effect: non-scaling-stroke), so a 24 dp
// and a 112 dp icon carry the same 2 dp line.
const fs = require('fs');
const path = require('path');
const ICON_DIR = process.env.LUCIDE_DIR || '/tmp/zuhause/design-d/lucide-pkg/package/icons';

const cache = {};
function inner(name) {
  if (cache[name]) return cache[name];
  const file = path.join(ICON_DIR, name + '.svg');
  if (!fs.existsSync(file)) throw new Error('missing icon ' + name);
  const s = fs.readFileSync(file, 'utf8');
  const body = s.replace(/^[\s\S]*?<svg[^>]*>/, '').replace(/<\/svg>\s*$/, '').replace(/<!--[\s\S]*?-->/g, '');
  cache[name] = body;
  return body;
}

// size in dp; cls for colour roles
function icon(name, size = 24, cls = '') {
  return `<svg class="ic ${cls}" viewBox="0 0 24 24" width="${size}" height="${size}" aria-hidden="true">${inner(name)}</svg>`;
}

module.exports = { icon };
