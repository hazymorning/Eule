// Builds every direction C screen as HTML, renders it with Chromium (412 x 915 CSS px, scale 2)
// and measures the contrast of every text and essential icon against its rendered backdrop.
// Usage: node build.mjs [name-filter ...]
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { execFileSync } from 'node:child_process';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { chromium } = require(process.env.PLAYWRIGHT || '/opt/node-tools/node_modules/playwright');

const HERE = path.dirname(fileURLToPath(import.meta.url));
const OUT = path.resolve(HERE, '..');
const BUILD = process.env.BUILD_DIR || '/tmp/zuhause/design-c/build';
fs.mkdirSync(BUILD, { recursive: true });
fs.copyFileSync(path.join(HERE, 'styles.css'), path.join(BUILD, 'styles.css'));

const filters = process.argv.slice(2);
const modules = fs.readdirSync(path.join(HERE, 'screens')).filter((f) => f.endsWith('.mjs')).sort();
let screens = [];
for (const m of modules) {
  const mod = await import(path.join(HERE, 'screens', m));
  screens.push(...(await mod.default()));
}
if (filters.length) screens = screens.filter((s) => filters.some((f) => s.name.includes(f)));

// Collect text runs and essential icons with their colours, then hide them and capture the backdrop.
const COLLECT = () => {
  const out = [];
  const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
  const seen = new Set();
  while (walker.nextNode()) {
    const n = walker.currentNode;
    if (!n.textContent.trim()) continue;
    const el = n.parentElement;
    if (el.closest('[data-nocheck]')) continue;
    const cs = getComputedStyle(el);
    if (cs.visibility === 'hidden' || cs.display === 'none') continue;
    let op = 1; for (let e = el; e; e = e.parentElement) op *= parseFloat(getComputedStyle(e).opacity);
    if (op < 0.99) continue; // disabled content is exempt (WCAG 1.4.3)
    const range = document.createRange(); range.selectNodeContents(n);
    for (const r of range.getClientRects()) {
      if (r.width < 2 || r.height < 2) continue;
      const key = [Math.round(r.x), Math.round(r.y), Math.round(r.width)].join(',');
      if (seen.has(key)) continue; seen.add(key);
      const size = parseFloat(cs.fontSize), weight = parseInt(cs.fontWeight, 10);
      const large = size >= 24 || (size >= 18.66 && weight >= 700) || (size >= 18.66 && weight >= 600);
      out.push({ kind: 'text', text: n.textContent.trim().slice(0, 40), color: cs.color, x: r.x, y: r.y, w: r.width, h: r.height, min: large ? 3 : 4.5 });
    }
  }
  for (const svg of document.querySelectorAll('svg.ic')) {
    if (svg.closest('[data-nocheck]')) continue;
    let op = 1; for (let e = svg; e; e = e.parentElement) op *= parseFloat(getComputedStyle(e).opacity);
    if (op < 0.99) continue;
    const r = svg.getBoundingClientRect();
    if (r.width < 2) continue;
    out.push({ kind: 'icon', text: 'icon', color: getComputedStyle(svg).color, x: r.x + r.width * 0.15, y: r.y + r.height * 0.15, w: r.width * 0.7, h: r.height * 0.7, min: 3 });
  }
  return out;
};

const browser = await chromium.launch();
const ctx = await browser.newContext({ viewport: { width: 412, height: 915 }, deviceScaleFactor: 2 });
const report = [];
for (const s of screens) {
  const file = path.join(BUILD, `${s.name}.html`);
  fs.writeFileSync(file, s.html);
  const page = await ctx.newPage();
  await page.goto('file://' + file);
  await page.evaluate(() => document.fonts.ready);
  await page.waitForTimeout(150);
  const png = path.join(s.intermediate ? BUILD : OUT, `${s.name}.png`);
  await page.screenshot({ path: png, fullPage: !!s.fullPage });
  if (s.check !== false) {
    const items = await page.evaluate(COLLECT);
    await page.addStyleTag({ content: '*{color:transparent !important;text-shadow:none !important;caret-color:transparent !important} svg.ic{opacity:0 !important}' });
    await page.waitForTimeout(50);
    const bgPng = path.join(BUILD, `${s.name}.backdrop.png`);
    await page.screenshot({ path: bgPng, fullPage: !!s.fullPage });
    const itemsFile = path.join(BUILD, `${s.name}.items.json`);
    fs.writeFileSync(itemsFile, JSON.stringify(items));
    const res = JSON.parse(execFileSync('python3', ['-I', path.join(HERE, 'contrast.py'), bgPng, itemsFile]).toString());
    report.push({ name: s.name, ...res });
    const fails = res.fails.map((f) => `   FAIL ${f.kind} "${f.text}" ${f.ratio.toFixed(2)} < ${f.min}`).join('\n');
    console.log(`${s.name}: ${res.count} checked, worst text ${res.worstText?.toFixed(2)}, worst icon ${res.worstIcon?.toFixed(2)}${fails ? '\n' + fails : ''}`);
  } else console.log(`${s.name}: rendered (no check)`);
  await page.close();
}
await browser.close();
// merge into the stored report
const repFile = path.join(OUT, 'contrast.json');
let all = {};
if (fs.existsSync(repFile)) all = JSON.parse(fs.readFileSync(repFile, 'utf8'));
for (const r of report) all[r.name] = { count: r.count, worstText: r.worstText, worstIcon: r.worstIcon, fails: r.fails };
fs.writeFileSync(repFile, JSON.stringify(Object.fromEntries(Object.entries(all).sort()), null, 1));
