import { test } from "node:test";
import assert from "node:assert/strict";
import { dashboard } from "./page.mjs";

const kitchen = { "light.kitchen": { entity_id: "light.kitchen", state: "on", attributes: { brightness: 100 } } };
const modules = [
  `<nav><a id="to-home" href="#home" data-view-link="home">Home</a><a id="to-lights" href="#lights" data-view-link="lights">Lights</a>
    <span id="in-lights" data-in="lights">Lights only</span></nav>`,
  `<section data-view="home"><p id="home">{{ light.kitchen }}</p></section>`,
  `<section data-view="lights"><p id="level">{{ light.kitchen.brightness }}</p></section>`,
];

// Notes each batch of modules and each change of view, as a script of the page would hear them.
function listen() {
  window.told = { batches: [], views: [] };
  addEventListener("malu-modules", (event) => window.told.batches.push({
    modules: Array.from(event.detail.modules, (section) => section.id),
    appeared: window.maluNative.sent.some((message) => message.t === "ready"),
  }));
  addEventListener("malu-view", (event) => window.told.views.push({
    ...event.detail,
    level: document.getElementById("level")?.textContent,
    shown: !document.getElementById("module-m2").hidden,
    transition: document.documentElement.matches(":active-view-transition"),
  }));
}

test("the modules of the view in sight are in the page as it appears, the others come once it is idle, each batch told", async () => {
  const board = await dashboard(modules, { states: kitchen, script: listen });
  await board.page.waitForFunction(() => document.getElementById("level"));
  const told = await board.page.evaluate(() => window.told);
  assert.deepEqual(told.batches, [
    { modules: ["module-m0", "module-m1"], appeared: false },
    { modules: ["module-m2"], appeared: true },
  ]);
  assert.equal(await board.page.evaluate(() => document.documentElement.dataset.view), "home");
  assert.equal(await board.page.textContent("#level"), "100", "bound as it came in");
  assert.ok(!(await board.page.isVisible("#level")), "and hidden until its view is shown");
  assert.deepEqual(told.views, []);
});

test("a view opens inside a view transition, with its modules in and bound when scripts hear of it", async () => {
  const board = await dashboard(modules, { states: kitchen, script: listen });
  await board.page.evaluate(() => (location.hash = "#lights"));
  await board.page.waitForFunction(() => window.told.views.length);
  const told = await board.page.evaluate(() => window.told.views);
  assert.deepEqual(told, [{ view: "lights", previous: "home", level: "100", shown: true, transition: true }]);
  const marks = await board.page.evaluate(() => ({
    atStart: document.documentElement.classList.contains("at-start"),
    inLights: !document.getElementById("in-lights").hidden,
    current: document.getElementById("to-lights").getAttribute("aria-current"),
    home: document.getElementById("to-home").getAttribute("aria-current"),
  }));
  assert.deepEqual(marks, { atStart: false, inLights: true, current: "page", home: null });
  assert.equal((await board.told("view")).at(-1).away, true);
});

test("with reduced motion, a view opens without a transition", async () => {
  const board = await dashboard(modules, { states: kitchen, script: listen, reducedMotion: "reduce" });
  await board.page.evaluate(() => (location.hash = "#lights"));
  await board.page.waitForFunction(() => window.told.views.length);
  assert.equal(await board.page.evaluate(() => window.told.views[0].transition), false);
});
