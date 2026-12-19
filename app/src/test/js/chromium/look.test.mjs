import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { dashboard } from "./page.mjs";

const malu = (name) => readFileSync(new URL(`../../../main/resources/malu/${name}`, import.meta.url), "utf8");

test("the engine paints the look in whatever color space it is declared, and a module's stylesheet that loads later counts", async () => {
  const board = await dashboard([`<link rel="stylesheet" href="/raised.css"><p>Home</p>`], {
    styles: `:root { --malu-page: oklch(0.97 0.006 80); --malu-surface: color-mix(in srgb, #efe9e1 50%, white);
      --malu-ink: hsl(36 9% 11%); --malu-ink-muted: lab(40% 2 5); --malu-radius: calc(1rem + 8px); }`,
    files: { "/raised.css": ["text/css", ":root { --malu-raised: rgb(255 255 255 / 0.5); }", 300] },
  });
  const looks = async () => (await board.told("look")).map((message) => message.look);
  const first = { page: "#f7f5f1", surface: "#f7f4f0", ink: "#1f1d1a", inkMuted: "#645d56", radius: 24 };
  assert.deepEqual((await looks())[0], first);

  await board.page.waitForFunction(() => window.maluNative.sent.filter((message) => message.t === "look").length > 1);
  assert.deepEqual((await looks()).at(-1), { ...first, raised: "#fbfaf8" }, "a translucent surface shows over the page");
});

const parts = ["style-basics.css", "style-parts.css"].map(malu).join("\n");
const pressing = (board) => ({
  scales: (...ids) => board.page.evaluate((list) => list.map((id) => getComputedStyle(document.getElementById(id)).scale), ids),
  async press(id) {
    const [x, y] = await board.center(`#${id}`);
    await board.page.mouse.move(x, y);
    await board.page.mouse.down();
  },
  release: () => board.page.mouse.up(),
});

test("a card with data-press gives way as a whole, unless a key on it takes the press", async () => {
  const board = await dashboard([
    `<a id="dish" href="#dish" data-press style="display: block; height: 80px">Dinner</a>
    <div id="card" data-press><a id="open" href="#media">Hall</a><button id="next">Next</button></div>`,
  ], { styles: `${parts} * { transition: none !important; }`, touch: false });
  const { scales, press, release } = pressing(board);

  await press("dish");
  assert.deepEqual(await scales("dish"), ["0.97"]);
  await release();
  assert.deepEqual(await scales("dish"), ["none"]);

  await press("open");
  assert.deepEqual(await scales("card", "open"), ["0.97", "none"], "the card gives way once, its link with it");
  await release();
  await press("next");
  assert.deepEqual(await scales("card", "next"), ["none", "0.97"]);
  await release();
});

test("a stylesheet's own rules for a card or a key win over the press the parts give it", async () => {
  const board = await dashboard([
    `<a class="room" id="room" href="#kitchen">Kitchen</a>
    <a class="dish" id="dish" href="#dish" data-press style="display: block; height: 80px">Dinner</a>
    <div data-press><a href="#media">Hall</a><button class="round" id="main">Play</button></div>`,
  ], { styles: `${parts} .room, .dish, .round { transition: none; } .room:active, .dish:active, .round:active { scale: 1; }`, touch: false });
  const { scales, press, release } = pressing(board);
  const transitions = await board.page.evaluate(() => ["room", "dish", "main"].map((id) => getComputedStyle(document.getElementById(id)).transitionProperty));
  assert.deepEqual(transitions, ["none", "none", "none"]);
  for (const id of ["room", "dish", "main"]) {
    await press(id);
    assert.deepEqual(await scales(id), ["1"], id);
    await release();
  }
});

test("a line chart's drawing keeps to the card's padding as its head and hours do", async () => {
  const board = await dashboard([
    `<div class="chart heat" id="chart" data-kind="line"><div class="head"><span class="value">22°</span><span class="range">20° to 24°</span></div>
      <svg viewBox="0 0 300 96" preserveAspectRatio="none"><path class="line" d="M0 40 L300 60"/></svg>
      <div class="axis"><span>09:30</span><span>21:30</span><span>Now</span></div></div>`,
  ], { styles: [parts, malu("style-views.css")].join("\n") });
  const sides = await board.page.evaluate(() => {
    const box = (selector) => document.querySelector(selector).getBoundingClientRect();
    const chart = box("#chart");
    return ["#chart > .head", "#chart > svg", "#chart > .axis"].map((selector) => [box(selector).left - chart.left, chart.right - box(selector).right]);
  });
  assert.deepEqual(sides, [[18, 18], [18, 18], [18, 18]]);
});
