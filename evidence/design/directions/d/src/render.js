// Renders every screen of direction D to PNG (412 x 915 CSS px, device scale factor 2).
// Usage: node render.js [screen-id ...]
const fs = require('fs');
const path = require('path');
const { chromium } = require(process.env.PW || 'playwright');
const screens = require('./screens');

const OUT = path.resolve(__dirname, '..');
const TMP = '/tmp/zuhause/design-d/html';
fs.mkdirSync(TMP, { recursive: true });
const css = fs.readFileSync(path.join(__dirname, 'style.css'), 'utf8');

function page(body, opts = {}) {
  return `<!doctype html><html lang="${opts.lang || 'en'}"><head><meta charset="utf-8"><style>${css}</style></head><body>${body}</body></html>`;
}

(async () => {
  const want = process.argv.slice(2);
  const list = Object.entries(screens).filter(([id]) => !want.length || want.some((w) => id.startsWith(w)));
  const browser = await chromium.launch();
  const ctx = await browser.newContext({ viewport: { width: 412, height: 915 }, deviceScaleFactor: 2 });
  const pg = await ctx.newPage();
  for (const [id, fn] of list) {
    const s = await fn();
    const file = path.join(TMP, id + '.html');
    fs.writeFileSync(file, page(s.html, s));
    await pg.goto('file://' + file);
    await pg.evaluate(() => document.fonts.ready);
    await pg.waitForTimeout(150);
    await pg.screenshot({ path: path.join(OUT, id + '.png'), fullPage: !!s.full });
    if (s.audit !== false) {
      const els = await pg.evaluate(() => {
        const out = [];
        const rgb = (c) => { const m = c.match(/[\d.]+/g).map(Number); return [m[0], m[1], m[2], m.length > 3 ? m[3] : 1]; };
        const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
        let n;
        while ((n = walker.nextNode())) {
          if (!n.textContent.trim()) continue;
          const el = n.parentElement;
          if (el.closest('.audit-skip')) continue;
          const cs = getComputedStyle(el);
          if (cs.visibility === 'hidden' || +cs.opacity === 0) continue;
          const c = rgb(cs.color);
          if (c[3] === 0) continue;
          const fsz = parseFloat(cs.fontSize), fw = +cs.fontWeight;
          const r = document.createRange(); r.selectNodeContents(n);
          for (const b of r.getClientRects()) {
            if (b.width < 1 || b.bottom < 0 || b.top > 915 * 4) continue;
            const hit = document.elementFromPoint(b.x + b.width / 2, b.y + b.height / 2 - window.scrollY);
            if (hit && !(el.contains(hit) || hit.contains(el))) continue; // covered by a sheet, scrim or lifted card
            out.push({ kind: 'text', text: n.textContent.trim(), x: b.x, y: b.y + b.height * 0.12, w: b.width, h: b.height * 0.76, rgb: c.slice(0, 3), large: fsz >= 24 || (fsz >= 18.66 && fw >= 700) });
          }
        }
        for (const sv of document.querySelectorAll('svg.ic')) {
          if (sv.closest('.audit-skip')) continue;
          const b = sv.getBoundingClientRect();
          const cs = getComputedStyle(sv);
          if (cs.visibility === 'hidden') continue;
          const hit = document.elementFromPoint(b.x + b.width / 2, b.y + b.height / 2);
          if (hit && !(sv.contains(hit) || hit.contains(sv))) continue;
          const inset = b.width * 0.12;
          out.push({ kind: 'icon', text: (sv.closest('[class]') || sv).className.baseVal || sv.parentElement.className || 'icon', x: b.x + inset, y: b.y + inset, w: b.width - 2 * inset, h: b.height - 2 * inset, rgb: rgb(cs.color).slice(0, 3), large: false });
        }
        return out;
      });
      const ADIR = '/tmp/zuhause/design-d/audit';
      fs.mkdirSync(ADIR, { recursive: true });
      fs.writeFileSync(path.join(ADIR, id + '.json'), JSON.stringify({ elements: els }));
      await pg.addStyleTag({ content: '*{color:transparent!important;-webkit-text-fill-color:transparent!important} svg.ic{visibility:hidden!important}' });
      await pg.screenshot({ path: path.join(ADIR, id + '-bg.png'), fullPage: !!s.full });
    }
    console.log('rendered', id);
  }
  await browser.close();
})();
