import { test } from "node:test";
import assert from "node:assert/strict";
import { dashboard, finger, insetsCss } from "./page.mjs";

const card = (name, height = 120) => `<div class="card" style="height: ${height}px">${name}</div>`;
const styles = ".card { background: #ddd; }";

const order = (board) => board.page.evaluate(() => Array.from(document.querySelectorAll("[data-module]"), (section) => section.id));
const frameAt = async (board, id) => board.center(`[data-frame="${id}"]`);
const boxOf = (board, selector) => board.page.evaluate((query) => {
  const box = document.querySelector(query).getBoundingClientRect();
  return { top: Math.round(box.top + scrollY), height: Math.round(box.height) };
}, selector);

// A card held long enough lifts, and the app hears so.
const lifted = (board) => board.page.waitForFunction(() =>
  window.maluNative.sent.some((message) => message.t === "drag" && message.phase === "start"));
const settled = async (board) => {
  await board.page.waitForFunction(() => document.getAnimations().every((animation) => animation.playState !== "running"));
  await board.frames();
};

test("a held card follows the finger while the others make room, and the app hears the new order", async () => {
  const board = await dashboard([card("A"), card("B"), card("C")], { styles });
  await board.native({ t: "editing", on: true });
  const hand = await finger(board.page);

  await hand.down(...(await frameAt(board, "m0")));
  await lifted(board);
  assert.deepEqual((await board.told("drag")).map((message) => message.phase), ["start"]);
  const [x, y] = await frameAt(board, "m2");
  await hand.move(x, y + 40, 12);
  await board.frames();
  assert.deepEqual(await order(board), ["module-m1", "module-m2", "module-m0"]);
  const held = await boxOf(board, "#module-m0");
  const frame = await boxOf(board, '[data-frame="m0"]');
  assert.equal(frame.top, held.top - 8, "its frame goes along with it");

  await hand.up();
  await settled(board);
  assert.deepEqual((await board.told("order")).map((message) => message.ids), [["m1", "m2", "m0"]]);
  assert.deepEqual((await board.told("drag")).map((message) => message.phase), ["start", "end"]);
  assert.deepEqual(await board.told("module"), [], "a card that was held chooses nothing");
  assert.equal(await board.page.evaluate(() => document.querySelector("[data-module]:is(.malu-lifted, [style*='translate'])")), null);
  const dropped = await boxOf(board, "#module-m0");
  assert.equal((await boxOf(board, '[data-frame="m0"]')).top, dropped.top - 8, "frames settle where their cards settle");
});

test("a card dropped on the app's bin leaves the page", async () => {
  const board = await dashboard([card("A"), card("B")], { styles, insets: { bottom: 120 } });
  await board.native({ t: "editing", on: true });
  const hand = await finger(board.page);

  await hand.down(...(await frameAt(board, "m1")));
  await lifted(board);
  await hand.move(200, 740, 12);
  await board.frames();
  assert.deepEqual((await board.told("drag")).map((message) => [message.phase, message.bin]), [["start", undefined], ["over", true]]);
  await hand.up();
  await board.frames();
  assert.deepEqual(await board.told("remove"), [{ t: "remove", id: "m1", load: 1 }]);
  assert.ok(await board.page.evaluate(() => document.getElementById("module-m1").hidden));
  assert.ok(!(await board.page.isVisible('[data-frame="m1"]')), "and so does its frame");
});

test("a card still held when editing ends goes back to its place, and the app hears the drag end but no order", async () => {
  const board = await dashboard([card("A"), card("B"), card("C")], { styles });
  await board.native({ t: "editing", on: true });
  const hand = await finger(board.page);

  await hand.down(...(await frameAt(board, "m0")));
  await lifted(board);
  const [x, y] = await frameAt(board, "m2");
  await hand.move(x, y + 40, 12);
  await board.frames();
  assert.deepEqual(await order(board), ["module-m1", "module-m2", "module-m0"]);

  await board.native({ t: "editing", on: false });
  assert.deepEqual(await order(board), ["module-m0", "module-m1", "module-m2"]);
  assert.equal(await board.page.evaluate(() => document.querySelector("[data-module]:is(.malu-lifted, .malu-binned, [style*='translate']), #malu-edit")), null);
  await hand.move(x, y + 200, 4);
  await hand.up();
  await board.frames();
  assert.deepEqual(await order(board), ["module-m0", "module-m1", "module-m2"], "the finger moves nothing any more");
  assert.deepEqual((await board.told("drag")).map((message) => message.phase), ["start", "end"]);
  assert.deepEqual([...(await board.told("order")), ...(await board.told("remove"))], []);
});

test("a lifted card holds the page still, and outside editing no listener of a moving finger holds up the page's scrolling", async () => {
  const board = await dashboard([card("A", 500), card("B", 500), card("C", 500)], { styles });
  const holding = async () => {
    const cdp = await board.page.context().newCDPSession(board.page);
    const listeners = [];
    for (const target of ["window", "document"]) {
      const { result } = await cdp.send("Runtime.evaluate", { expression: target });
      listeners.push(...(await cdp.send("DOMDebugger.getEventListeners", { objectId: result.objectId })).listeners);
    }
    return listeners.filter((listener) => listener.type === "touchmove" && !listener.passive).length;
  };
  assert.equal(await holding(), 0);

  await board.native({ t: "editing", on: true });
  const hand = await finger(board.page);
  const [x, y] = await frameAt(board, "m0");
  await board.page.evaluate(() => addEventListener("scrollend", () => (window.scrolled = scrollY), { once: true }));
  await hand.down(x, y);
  await hand.move(x, y - 200, 8);
  await hand.up();
  const scrolled = await (await board.page.waitForFunction(() => window.scrolled)).jsonValue();
  assert.ok(scrolled > 100, "a card that is not held lets the page scroll");

  const [heldX, heldY] = await frameAt(board, "m1");
  await hand.down(heldX, heldY);
  await lifted(board);
  const still = await board.page.evaluate(() => scrollY);
  await hand.move(heldX, heldY - 120, 8);
  await board.frames();
  assert.equal(await board.page.evaluate(() => scrollY), still, "a lifted card holds the page still");
  await hand.up();

  await board.native({ t: "editing", on: false });
  assert.equal(await holding(), 0);
});

test("frames follow their modules as one grows and as the insets change, also on a page shorter than the screen", async () => {
  const board = await dashboard([card("A"), card("B")], { styles });
  await board.native({ t: "editing", on: true });
  const gap = async (id) => (await boxOf(board, `[data-frame="${id}"]`)).top - (await boxOf(board, `#module-${id}`)).top;

  await board.page.evaluate(() => (document.querySelector("#module-m0 .card").style.height = "220px"));
  await board.frames(3);
  assert.equal(await gap("m1"), -8);
  assert.equal((await boxOf(board, '[data-frame="m0"]')).height, 236);

  await board.page.evaluate((css) => (document.getElementById("malu-insets").textContent = css), insetsCss({ top: 60 }));
  await board.frames(3);
  assert.equal(await gap("m0"), -8);

  const short = await dashboard([card("A")], { styles });
  await short.native({ t: "editing", on: true });
  await short.page.evaluate((css) => (document.getElementById("malu-insets").textContent = css), insetsCss({ top: 60 }));
  await short.frames(3);
  const frame = await boxOf(short, '[data-frame="m0"]');
  assert.equal(frame.top, (await boxOf(short, "#module-m0")).top - 8);
});

test("a tap on a frame chooses its module, and so does a key, but a card that was held does not", async () => {
  const board = await dashboard([card("A"), card("B"), card("C")], { styles });
  await board.native({ t: "editing", on: true });

  await board.tap(...(await frameAt(board, "m1")));
  const hand = await finger(board.page);
  await hand.down(...(await frameAt(board, "m0")));
  await lifted(board);
  await hand.up();
  await board.page.focus('[data-frame="m2"]');
  await board.page.keyboard.press("Enter");
  await board.frames();
  assert.deepEqual((await board.told("module")).map((message) => message.id), ["m1", "m2"]);
});
