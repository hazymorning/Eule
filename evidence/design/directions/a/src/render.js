// Renders every screen of direction A to PNG and measures text and icon contrast
// against the rendered backdrop (text hidden) at the worst pixel of each box.
// Usage: NODE_PATH=$(npm root -g) node render.js [screen-name-filter]
'use strict';
const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');
const { chromium } = require('playwright');

const OUT = path.resolve(__dirname, '..');
const BUILD = '/tmp/zuhause/design-a/build';
const CSS = 'file://' + path.join(__dirname, 'styles.css');
fs.mkdirSync(BUILD, { recursive: true });

function doc(body, w) {
  return `<!doctype html><html><head><meta charset="utf-8"><link rel="stylesheet" href="${CSS}">
<style>body{width:${w}px}</style></head><body>${body}</body></html>`;
}

const COLLECT = () => {
  const items = [];
  const opacityOf = (el) => { let o = 1; for (let e = el; e; e = e.parentElement) o *= parseFloat(getComputedStyle(e).opacity); return o; };
  // A box counts only where it is on top: text under a scrim, a sheet or a lifted card is not read.
  const onTop = (el, r) => {
    const pts = [[0.5, 0.5], [0.2, 0.5], [0.8, 0.5]];
    return pts.some(([fx, fy]) => { const h = document.elementFromPoint(r.x + r.width * fx, r.y + r.height * fy); return h && (h === el || el.contains(h) || h.contains(el)); });
  };
  const visible = (el) => { for (let e = el; e; e = e.parentElement) { const cs = getComputedStyle(e); if (cs.visibility === 'hidden' || cs.display === 'none') return false; } return true; };
  const w = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  let n;
  while ((n = w.nextNode())) {
    if (!n.textContent.trim()) continue;
    const el = n.parentElement; if (!visible(el) || el.closest('[data-nocheck]')) continue;
    const cs = getComputedStyle(el);
    const range = document.createRange(); range.selectNodeContents(n);
    // Clip to every ancestor that hides overflow (ellipsised text reports its full run).
    let clip = { l: -1e9, t: -1e9, r: 1e9, b: 1e9 };
    for (let e = el; e && e !== document.body; e = e.parentElement) {
      const c = getComputedStyle(e);
      if (c.overflow !== 'visible' || c.overflowX !== 'visible') { const b = e.getBoundingClientRect(); clip = { l: Math.max(clip.l, b.left), t: Math.max(clip.t, b.top), r: Math.min(clip.r, b.right), b: Math.min(clip.b, b.bottom) }; }
    }
    for (const r0 of range.getClientRects()) {
      const r = { x: Math.max(r0.x, clip.l), y: Math.max(r0.y, clip.t) };
      r.width = Math.min(r0.right, clip.r) - r.x; r.height = Math.min(r0.bottom, clip.b) - r.y;
      if (r.width < 2 || r.height < 2) continue;
      if (!onTop(el, r)) continue;
      if (document.querySelector('.gesturebar') && r.y + r.height > innerHeight - 24 && innerHeight === 915) continue; // system gesture zone: content scrolls beneath it
      items.push({ kind: 'text', x: r.x, y: r.y, w: r.width, h: r.height, color: cs.color, op: opacityOf(el), size: parseFloat(cs.fontSize), weight: parseInt(cs.fontWeight, 10), text: n.textContent.trim().slice(0, 48) });
    }
  }
  for (const svg of document.querySelectorAll('svg.i')) {
    if (!visible(svg) || svg.closest('[data-nocheck]')) continue;
    const r = svg.getBoundingClientRect(); const cs = getComputedStyle(svg);
    if (!onTop(svg, r)) continue;
    const host = svg.parentElement.closest('[class]'); items.push({ kind: 'icon', x: r.x, y: r.y, w: r.width, h: r.height, color: cs.color, op: opacityOf(svg), size: r.width, weight: 0, text: 'icon in ' + (host ? host.className : '') + ' @' + Math.round(r.x) + ',' + Math.round(r.y) });
  }
  return items;
};
const HIDE = `*{color:transparent!important;text-decoration-color:transparent!important;caret-color:transparent!important}svg.i{visibility:hidden!important}`;

async function renderOne(browser, s) {
  const w = s.w || 412, h = s.h || 915;
  const file = path.join(BUILD, s.name + '.html');
  fs.writeFileSync(file, doc(s.html, w));
  const page = await browser.newPage({ viewport: { width: w, height: h }, deviceScaleFactor: 2 });
  await page.goto('file://' + file);
  await page.evaluate(() => document.fonts.ready);
  await page.waitForTimeout(150);
  if (s.full) { // measure the whole sheet: the occlusion test only sees what is inside the viewport
    const fullH = await page.evaluate(() => document.documentElement.scrollHeight);
    await page.setViewportSize({ width: w, height: fullH });
    await page.waitForTimeout(50);
  }
  const png = path.join(s.outDir || OUT, s.name + '.png');
  await page.screenshot({ path: png, fullPage: !!s.full });
  let report = null;
  if (s.check !== false) {
    const items = await page.evaluate(COLLECT);
    await page.addStyleTag({ content: HIDE });
    await page.waitForTimeout(50);
    const bare = path.join(BUILD, s.name + '.bare.png');
    await page.screenshot({ path: bare, fullPage: !!s.full });
    const itemsFile = path.join(BUILD, s.name + '.items.json');
    fs.writeFileSync(itemsFile, JSON.stringify(items));
    report = JSON.parse(execFileSync('python3', ['-I', path.join(__dirname, 'contrast.py'), bare, itemsFile], { encoding: 'utf8' }));
  }
  await page.close();
  return { png, report };
}

async function main() {
  const filter = process.argv[2];
  const screens = require('./screens').all().filter((s) => !filter || s.name.includes(filter));
  const browser = await chromium.launch();
  const summary = [];
  for (const s of screens) {
    if (s.frames) {
      // Storyboards: every frame is rendered and checked on its own, then laid out with captions.
      for (const f of s.frames) {
        const r = await renderOne(browser, Object.assign({ outDir: BUILD }, f));
        if (!r.report) { console.log(`  frame ${f.name}: motion frame, not checked`); continue; }
        const fails = r.report.items.filter((i) => !i.pass);
        summary.push({ screen: s.name + '/' + f.name, checked: r.report.items.length, worstText: r.report.worstText, worstIcon: r.report.worstIcon, fails: fails.map((x) => `${x.kind} "${x.text}" ${x.min.toFixed(2)} < ${x.need}`) });
        console.log(`  frame ${f.name}: ${r.report.items.length} boxes, worst text ${r.report.worstText}, worst icon ${r.report.worstIcon}, ${fails.length} below threshold`);
        for (const x of fails.slice(0, 5)) console.log(`     FAIL ${x.kind} "${x.text}" ${x.min.toFixed(2)}`);
      }
      const fw = s.frameW || 412;
      s.w = 40 + s.frames.length * (fw + 24) - 24 + 40;
      s.html = `<div style="background:#ece7df;color:#2b2621;padding:32px 40px 40px;width:${s.w}px"><div class="t-title" style="margin-bottom:6px">${s.title}</div><div class="t-state" style="color:#5b544c;margin-bottom:24px">${s.subtitle || ''}</div>
        <div style="display:flex;gap:24px;align-items:flex-start">${s.frames.map((f) => `<div style="width:${fw}px"><img src="file://${BUILD}/${f.name}.png" style="width:${fw}px;display:block;border-radius:24px;box-shadow:0 0 0 1px rgba(0,0,0,.08)">
        <div class="t-name" style="margin-top:14px">${f.caption}</div><div class="t-state" style="color:#5b544c;margin-top:4px">${f.note || ''}</div></div>`).join('')}</div></div>`;
      s.full = true; s.h = 600; s.check = false;
    }
    const { png, report } = await renderOne(browser, s);
    if (report) {
      const fails = report.items.filter((i) => !i.pass);
      summary.push({ screen: s.name, checked: report.items.length, worstText: report.worstText, worstIcon: report.worstIcon, fails: fails.map((f) => `${f.kind} "${f.text}" ${f.min.toFixed(2)} < ${f.need}`) });
      console.log(`${s.name}: ${report.items.length} boxes, worst text ${report.worstText}, worst icon ${report.worstIcon}, ${fails.length} below threshold`);
      for (const f of fails.slice(0, 8)) console.log(`   FAIL ${f.kind} "${f.text}" ${f.min.toFixed(2)} (need ${f.need})`);
    } else console.log(`${s.name}: rendered`);
    if (s.after) await s.after(browser, renderOne);
  }
  await browser.close();
  const sumFile = path.join(OUT, 'contrast-report.json');
  let prev = {};
  try { prev = Object.fromEntries(JSON.parse(fs.readFileSync(sumFile, 'utf8')).map((x) => [x.screen, x])); } catch (e) { /* first run */ }
  for (const x of summary) prev[x.screen] = x;
  fs.writeFileSync(sumFile, JSON.stringify(Object.values(prev).sort((a, b) => a.screen.localeCompare(b.screen)), null, 1));
}
module.exports = { renderOne, doc };
if (require.main === module) main().catch((e) => { console.error(e); process.exit(1); });
