// Renders every screen of direction E to PNG and measures contrast of every text run and
// essential icon against the rendered backdrop at its worst pixel, light and dark.
// Usage: NODE_PATH=$(npm root -g) node render.js [filter]
'use strict';
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');

const OUT = path.resolve(__dirname, '..');
const HTML = '/tmp/zuhause/direction-e/html';
fs.mkdirSync(HTML, { recursive: true });

const screens = require('./screens.js');

const COLLECT = () => {
  const out = [];
  const skip = (el) => el.closest('[data-nocheck]');
  const vis = (el) => {
    const cs = getComputedStyle(el);
    return cs.visibility !== 'hidden' && cs.display !== 'none' && parseFloat(cs.opacity) > 0.05;
  };
  const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  let n;
  while ((n = walker.nextNode())) {
    if (!n.textContent.trim()) continue;
    const el = n.parentElement;
    if (!el || skip(el) || !vis(el)) continue;
    const cs = getComputedStyle(el);
    const r = document.createRange();
    r.selectNodeContents(n);
    for (const rect of r.getClientRects()) {
      if (rect.width < 2 || rect.height < 2) continue;
      if (rect.bottom < 0 || rect.top > innerHeight || rect.right < 0 || rect.left > innerWidth) continue;
      out.push({ kind: 'text', text: n.textContent.trim().slice(0, 40), x: rect.left, y: rect.top, w: rect.width, h: rect.height, color: cs.color, size: parseFloat(cs.fontSize), weight: parseInt(cs.fontWeight, 10) });
    }
  }
  for (const svg of document.querySelectorAll('svg.essential')) {
    if (skip(svg) || !vis(svg)) continue;
    const rect = svg.getBoundingClientRect();
    if (rect.bottom < 0 || rect.top > innerHeight) continue;
    const cs = getComputedStyle(svg);
    let label = svg.closest('[data-card]') ? svg.closest('[data-card]').getAttribute('data-card') : (svg.getAttribute('class') || '');
    // the stroke covers only part of the icon box: measure the inner 70 %
    out.push({ kind: 'icon', text: label.slice(0, 40), x: rect.left + rect.width * 0.15, y: rect.top + rect.height * 0.15, w: rect.width * 0.7, h: rect.height * 0.7, color: cs.color, size: rect.width, weight: 400 });
  }
  return out;
};

const ANALYSE = async ({ png, boxes, dpr }) => {
  const img = new Image();
  img.src = 'data:image/png;base64,' + png;
  await img.decode();
  const cv = document.createElement('canvas');
  cv.width = img.width; cv.height = img.height;
  const ctx = cv.getContext('2d');
  ctx.drawImage(img, 0, 0);
  const lin = (c) => { c /= 255; return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4); };
  const lum = (r, g, b) => 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b);
  const parse = (s) => { const m = s.match(/[\d.]+/g).map(Number); return { r: m[0], g: m[1], b: m[2], a: m.length > 3 ? m[3] : 1 }; };
  return boxes.map((b) => {
    const fg = parse(b.color);
    const x0 = Math.max(0, Math.floor(b.x * dpr)), y0 = Math.max(0, Math.floor(b.y * dpr));
    const x1 = Math.min(cv.width, Math.ceil((b.x + b.w) * dpr)), y1 = Math.min(cv.height, Math.ceil((b.y + b.h) * dpr));
    if (x1 <= x0 || y1 <= y0) return { ...b, ratio: null };
    const d = ctx.getImageData(x0, y0, x1 - x0, y1 - y0).data;
    let worst = Infinity, worstBg = null;
    for (let i = 0; i < d.length; i += 4) {
      const br = d[i], bg = d[i + 1], bb = d[i + 2];
      const fr = fg.r * fg.a + br * (1 - fg.a), fgg = fg.g * fg.a + bg * (1 - fg.a), fb = fg.b * fg.a + bb * (1 - fg.a);
      const l1 = lum(fr, fgg, fb), l2 = lum(br, bg, bb);
      const ratio = (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
      if (ratio < worst) { worst = ratio; worstBg = [br, bg, bb]; }
    }
    return { ...b, ratio: worst, bg: worstBg };
  });
};

async function main() {
  const filter = process.argv[2];
  const browser = await chromium.launch();
  const report = [];
  for (const s of screens.list()) {
    if (filter && !s.name.includes(filter)) continue;
    const file = path.join(HTML, s.name + '.html');
    fs.writeFileSync(file, s.html());
    const vp = { width: s.width || 412, height: s.height || 915 };
    const page = await browser.newPage({ viewport: vp, deviceScaleFactor: 2 });
    await page.goto('file://' + file);
    await page.evaluate(() => document.fonts.ready);
    await page.waitForTimeout(150);
    const pngPath = path.join(OUT, s.name + '.png');
    await page.screenshot({ path: pngPath, fullPage: !!s.fullPage });
    let res = [];
    if (s.check !== false) {
      const boxes = await page.evaluate(COLLECT);
      await page.addStyleTag({ content: '*{-webkit-text-fill-color:transparent!important;text-shadow:none!important;caret-color:transparent!important} svg.icon{visibility:hidden!important} .ring{visibility:hidden!important} .statusbar,.navbar,[data-touch]{visibility:hidden!important}' });
      await page.waitForTimeout(50);
      const bg = await page.screenshot({ fullPage: !!s.fullPage });
      const ap = await browser.newPage();
      res = await ap.evaluate(ANALYSE, { png: bg.toString('base64'), boxes, dpr: 2 });
      await ap.close();
    }
    await page.close();
    const checked = res.filter((r) => r.ratio != null).map((r) => {
      const large = r.kind === 'icon' || r.size >= 24 || (r.size >= 18.66 && r.weight >= 700);
      const need = large ? 3 : 4.5;
      return { ...r, need, pass: r.ratio >= need - 0.005 };
    });
    const fails = checked.filter((r) => !r.pass);
    const min = checked.length ? Math.min(...checked.map((r) => r.ratio / r.need)) : null;
    const worst = checked.slice().sort((a, b) => a.ratio / a.need - b.ratio / b.need)[0];
    report.push({ name: s.name, checked: checked.length, fails: fails.map((f) => ({ text: f.text, kind: f.kind, ratio: +f.ratio.toFixed(2), need: f.need })), worst: worst ? { text: worst.text, kind: worst.kind, ratio: +worst.ratio.toFixed(2), need: worst.need } : null });
    console.log(`${s.name}: ${checked.length} checked, ${fails.length} below, worst ${worst ? worst.ratio.toFixed(2) + ':1 (' + worst.kind + ' "' + worst.text + '", needs ' + worst.need + ')' : '-'}`);
    for (const f of fails.slice(0, 8)) console.log(`   FAIL ${f.kind} "${f.text}" ${f.ratio.toFixed(2)} < ${f.need} bg ${f.bg} fg ${f.color} at ${Math.round(f.x)},${Math.round(f.y)}`);
  }
  await browser.close();
  if (!filter) writeReport(report);
}

function writeReport(report) {
  const lines = ['# Computed contrast, direction E', '', 'Every text run and every essential icon on every render, measured against the rendered backdrop at its worst pixel (text hidden with a transparent text fill, icons hidden, page re-rendered at 2x, then each glyph box scanned). Needed: 4.5:1 for text, 3:1 for text of 24 dp and above (18.66 dp bold) and for essential icons. Status bar and gesture bar are system UI and not checked; storyboard captions are annotations.', '', '| render | checked | below | worst (ratio / needed) |', '|---|---|---|---|'];
  for (const r of report) lines.push(`| ${r.name} | ${r.checked} | ${r.fails.length} | ${r.worst ? `${r.worst.ratio}:1 / ${r.worst.need} (${r.worst.kind} "${r.worst.text.replace(/\|/g, '/')}")` : '-'} |`);
  const total = report.reduce((s, r) => s + r.checked, 0), fails = report.reduce((s, r) => s + r.fails.length, 0);
  lines.push('', `Total: ${total} measured, ${fails} below the requirement.`);
  if (fails) {
    lines.push('', '## Below requirement', '');
    for (const r of report) for (const f of r.fails) lines.push(`- ${r.name}: ${f.kind} "${f.text}" ${f.ratio}:1, needs ${f.need}`);
  }
  fs.writeFileSync(path.join(OUT, 'contrast.md'), lines.join('\n') + '\n');
}

main().catch((e) => { console.error(e); process.exit(1); });
