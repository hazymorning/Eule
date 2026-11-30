// Renders every screen of direction B to PNG (412 x 915 CSS px, device scale 2) and measures
// the contrast of every text and icon against the rendered backdrop.
// Usage: node build.mjs [screen-name-filter ...]
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { baseCss } from './lib/tokens.mjs';
import { CSS } from './lib/ui.mjs';
import { SCREENS } from './screens.mjs';

const require = createRequire(import.meta.url);
const { chromium } = require('playwright');
const OUT = path.resolve(path.dirname(new URL(import.meta.url).pathname), '..');
const TMP = '/tmp/zuhause/direction-b/render';
fs.mkdirSync(TMP, { recursive: true });

function doc(body, { fontScale = 1, bg = '#7d7a74' } = {}) {
  return `<!doctype html><html><head><meta charset="utf-8"><style>${baseCss(fontScale)}${CSS}
  body{background:${bg};width:max-content}</style></head><body>${body}</body></html>`;
}

// collect text runs and essential icons with their colour and box
const COLLECT = () => {
  // only what is actually on top is checked: content under a scrim, a sheet or a growing card is not meant to be read
  const onTop = (el, r) => {
    const x = r.left + r.width / 2, y = r.top + r.height / 2;
    if (x < 0 || y < 0 || x > innerWidth || y > innerHeight) return false;
    const hit = document.elementFromPoint(x, y);
    return !!hit && (hit === el || el.contains(hit) || hit === el.parentElement);
  };
  const out = [];
  const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  let n;
  while ((n = walker.nextNode())) {
    const txt = n.textContent.trim();
    if (!txt || txt === '·') continue;
    const el = n.parentElement;
    if (el.closest('[data-nocheck]')) continue;
    const cs = getComputedStyle(el);
    if (cs.visibility === 'hidden' || parseFloat(cs.opacity) === 0) continue;
    const range = document.createRange();
    range.selectNodeContents(n);
    for (const r of range.getClientRects()) {
      if (r.width < 2 || r.height < 2) continue;
      if (!onTop(el, r)) continue;
      out.push({ kind: 'text', text: txt.slice(0, 40), color: cs.color, size: parseFloat(cs.fontSize), weight: parseInt(cs.fontWeight, 10), x: r.left, y: r.top, w: r.width, h: r.height });
    }
  }
  for (const svg of document.querySelectorAll('svg.ic')) {
    if (svg.closest('[data-nocheck]')) continue;
    const r = svg.getBoundingClientRect();
    if (r.width < 2) continue;
    if (!onTop(svg, r)) continue;
    out.push({ kind: 'icon', text: svg.dataset.icon, color: getComputedStyle(svg).color, size: r.width, weight: 0, x: r.left, y: r.top, w: r.width, h: r.height });
  }
  return out;
};

async function render(browser, name, spec) {
  const scale = 2;
  const ctx = await browser.newContext({ viewport: { width: spec.width || 412, height: spec.height || 915 }, deviceScaleFactor: scale });
  const page = await ctx.newPage();
  // a file page, so the font, the photos and the fixture images (all file://) may load
  const htmlFile = path.join(TMP, `${name}.html`);
  fs.writeFileSync(htmlFile, doc(spec.html, spec));
  await page.goto(`file://${htmlFile}`, { waitUntil: 'load' });
  await page.evaluate(() => document.fonts.ready);
  const fontOk = await page.evaluate(() => document.fonts.check("600 16px 'Figtree'") && [...document.fonts].some((f) => f.family.includes('Figtree') && f.status === 'loaded'));
  if (!fontOk) throw new Error(`${name}: Figtree did not load`);
  await page.waitForTimeout(150);
  if (spec.fullPage) {
    // grow the viewport to the whole sheet so every part can be measured
    const dims = await page.evaluate(() => ({ w: document.body.scrollWidth, h: document.body.scrollHeight }));
    await page.setViewportSize({ width: Math.max(dims.w, spec.width || 412), height: dims.h });
    await page.waitForTimeout(50);
  }
  // Computed scrims: every [data-scrim] layer gets the lowest opacity at which the text it serves
  // (the [data-scrim-target] with the same id) meets its contrast need at the worst pixel.
  const scrimIds = await page.evaluate(() => [...new Set([...document.querySelectorAll('[data-scrim]')].map((e) => e.dataset.scrim))]);
  let scrims = null;
  if (scrimIds.length) {
    const hide = await page.addStyleTag({ content: '*{color:transparent !important;text-decoration-color:transparent !important} svg.ic{visibility:hidden !important}' });
    await page.evaluate(() => document.querySelectorAll('[data-scrim]').forEach((e) => { e.style.opacity = 0; }));
    await page.waitForTimeout(30);
    const s0 = path.join(TMP, `${name}.scrim0.png`);
    await page.screenshot({ path: s0 });
    await page.evaluate(() => document.querySelectorAll('[data-scrim]').forEach((e) => { e.style.opacity = 1; }));
    await page.waitForTimeout(30);
    const s1 = path.join(TMP, `${name}.scrim1.png`);
    await page.screenshot({ path: s1 });
    await hide.evaluate((n) => n.remove());
    const targets = await page.evaluate(() => {
      const out = [];
      for (const t of document.querySelectorAll('[data-scrim-target]')) {
        const walker = document.createTreeWalker(t, NodeFilter.SHOW_TEXT);
        let n;
        while ((n = walker.nextNode())) {
          if (!n.textContent.trim()) continue;
          const cs = getComputedStyle(n.parentElement);
          const r = document.createRange();
          r.selectNodeContents(n);
          for (const b of r.getClientRects()) {
            const x = b.left + b.width / 2, y = b.top + b.height / 2;
            const hit = document.elementFromPoint(x, y);
            if (!hit || !(hit === n.parentElement || n.parentElement.contains(hit) || hit === n.parentElement.parentElement)) continue;
            out.push({ id: t.dataset.scrimTarget, color: cs.color, size: parseFloat(cs.fontSize), weight: parseInt(cs.fontWeight, 10), x: b.left, y: b.top, w: b.width, h: b.height });
          }
        }
      }
      return out;
    });
    const tf = path.join(TMP, `${name}.scrim.json`);
    fs.writeFileSync(tf, JSON.stringify({ scale, items: targets }));
    scrims = JSON.parse(execFileSync('python3', ['-I', path.join(path.dirname(new URL(import.meta.url).pathname), 'contrast.py'), '--scrim', s0, s1, tf], { encoding: 'utf8' }));
    await page.evaluate((a) => document.querySelectorAll('[data-scrim]').forEach((e) => { e.style.opacity = a[e.dataset.scrim] ?? 1; }), scrims);
    await page.waitForTimeout(30);
  }
  const file = path.join(OUT, `${name}.png`);
  await page.screenshot({ path: file });
  let report = null;
  if (spec.check !== false) {
    const items = await page.evaluate(COLLECT);
    // the gesture handle is system UI drawn over content; it is left out of the measured backdrop
    await page.addStyleTag({ content: '*{color:transparent !important;text-decoration-color:transparent !important;caret-color:transparent !important} svg.ic{visibility:hidden !important} .nav-bar{visibility:hidden !important}' });
    await page.waitForTimeout(50);
    const bgFile = path.join(TMP, `${name}.bg.png`);
    await page.screenshot({ path: bgFile });
    const itemsFile = path.join(TMP, `${name}.items.json`);
    fs.writeFileSync(itemsFile, JSON.stringify({ scale, items }));
    const res = execFileSync('python3', ['-I', path.join(path.dirname(new URL(import.meta.url).pathname), 'contrast.py'), bgFile, itemsFile], { encoding: 'utf8' });
    report = JSON.parse(res);
    if (scrims) report.scrims = scrims;
  }
  await ctx.close();
  return report;
}

const filters = process.argv.slice(2);
const browser = await chromium.launch();
const summary = {};
for (const [name, fn] of Object.entries(SCREENS)) {
  if (filters.length && !filters.some((f) => name.includes(f))) continue;
  const spec = await fn();
  const rep = await render(browser, name, spec);
  if (rep) {
    summary[name] = rep;
    const fails = rep.items.filter((i) => !i.pass);
    console.log(`${name}: ${rep.items.length} checked, worst text ${rep.worstText?.toFixed(2)}, worst icon ${rep.worstIcon?.toFixed(2)}, failures ${fails.length}${rep.scrims ? `, scrims ${JSON.stringify(rep.scrims)}` : ''}`);
    for (const f of fails.slice(0, 8)) console.log(`   FAIL ${f.kind} "${f.text}" ${f.ratio.toFixed(2)} < ${f.need}`);
  } else console.log(`${name}: rendered`);
}
await browser.close();
const sumFile = path.join(OUT, 'src', 'contrast-report.json');
const prev = fs.existsSync(sumFile) ? JSON.parse(fs.readFileSync(sumFile, 'utf8')) : {};
for (const [k, v] of Object.entries(summary)) prev[k] = { checked: v.items.length, worstText: v.worstText, worstIcon: v.worstIcon, scrims: v.scrims, failures: v.items.filter((i) => !i.pass).map((i) => ({ kind: i.kind, text: i.text, ratio: +i.ratio.toFixed(2), need: i.need })) };
fs.writeFileSync(sumFile, JSON.stringify(Object.fromEntries(Object.entries(prev).sort()), null, 1));
