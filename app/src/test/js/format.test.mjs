import { after, test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { JSDOM } from "jsdom";

const runtime = readFileSync(new URL("../../main/assets/web/runtime.js", import.meta.url), "utf8");

function light(state, brightness) {
  return { entity_id: "light.kitchen", state, attributes: { brightness, friendly_name: "Kitchen" } };
}

/**
 * A dashboard page as the app builds it: modules as data in the head, parsed one by one into their sections, with
 * the runtime talking to a recording stand-in for the app. Resolves once the page reported that it is ready.
 */
async function dashboard(modules, { states = {}, missing = [] } = {}) {
  const boot = JSON.stringify({ states, missing, modules, preview: false }).replaceAll("<", "\\u003c");
  const sent = [];
  const dom = new JSDOM(
    `<!doctype html><html><head><meta name="balm-load" content="1">` +
      `<script id="balm-boot" type="application/json">${boot}</script>` +
      `<script>${runtime}</script></head><body><main class="board" data-balm-root>` +
      modules.map((_, index) => `<section class="module" id="module-m${index}" data-module="Module ${index}"></section>`).join("") +
      `</main></body></html>`,
    {
      url: "https://balm.localhost/",
      runScripts: "dangerously",
      pretendToBeVisual: true,
      beforeParse(window) {
        window.balmNative = { postMessage: (message) => sent.push(JSON.parse(message)), onmessage: null };
      },
    },
  );
  const window = dom.window;
  opened.push(window);
  while (!sent.some((message) => message.t === "ready")) await settle();
  return {
    window,
    document: window.document,
    sent,
    calls: () => sent.filter((message) => message.t === "call"),
    problems: () => sent.filter((message) => message.t === "problem"),
    needed: () => sent.filter((message) => message.t === "need").flatMap((message) => message.ids),
    push: (message) => window.balmNative.onmessage({ data: JSON.stringify({ t: "states", ...message }) }),
    $: (selector) => window.document.querySelector(selector),
  };
}

const settle = () => new Promise((resolve) => setTimeout(resolve, 0));

const opened = [];
after(() => opened.forEach((window) => window.close()));

test("placeholders show state and attributes in text and attribute values, and stay live", async () => {
  const page = await dashboard(
    [
      `<p id="text">Inside {{ sensor.temperature }} °C, lamp {{light.kitchen.brightness}}</p>`,
      `<div id="card" class="lamp {{ light.kitchen }}" title="{{ light.kitchen.brightness }}"
            data-entity="light.kitchen">{{ light.kitchen }}</div>`,
      `<p id="other">Unrelated</p>`,
    ],
    {
      states: {
        "sensor.temperature": { entity_id: "sensor.temperature", state: "21.5", attributes: {} },
        "light.kitchen": light("on", 128),
      },
    },
  );
  const textNode = page.$("#text").firstChild;
  assert.equal(page.$("#text").textContent, "Inside 21.5 °C, lamp 128");
  assert.equal(page.$("#card").getAttribute("class"), "lamp on");
  assert.equal(page.$("#card").getAttribute("title"), "128");
  assert.equal(page.$("#card").getAttribute("data-state"), "on");
  assert.equal(page.$("#card").textContent, "on");

  const mutations = [];
  new page.window.MutationObserver((records) => mutations.push(...records)).observe(page.document.body, {
    subtree: true, childList: true, attributes: true, characterData: true,
  });
  page.push({ changed: { "light.kitchen": light("off", null) } });
  await settle();

  assert.equal(page.$("#text").textContent, "Inside 21.5 °C, lamp ");
  assert.equal(page.$("#text").firstChild, textNode, "the text node is updated in place");
  assert.equal(page.$("#card").getAttribute("class"), "lamp off");
  assert.equal(page.$("#card").getAttribute("title"), "");
  assert.equal(page.$("#card").getAttribute("data-state"), "off");
  assert.equal(page.$("#card").textContent, "off");
  assert.ok(mutations.every((record) => record.type !== "childList"), "no element is replaced");
  assert.ok(mutations.every((record) => !page.$("#other").contains(record.target)), "unaffected parts stay untouched");
});

test("a tap calls the action for data-entity with data-params", async () => {
  const page = await dashboard(
    [`<button id="toggle" data-entity="light.kitchen" data-action="light.toggle" data-params='{"transition": 2}'>Toggle</button>`],
    { states: { "light.kitchen": light("off", null) } },
  );
  page.$("#toggle").click();
  assert.deepEqual(page.calls(), [
    { t: "call", id: 1, action: "light.toggle", data: { transition: 2 }, target: { entity_id: "light.kitchen" }, load: 1 },
  ]);
  assert.ok(page.$("#toggle").hasAttribute("data-pending"), "feedback before the server answers");
  assert.equal(page.$("#toggle").getAttribute("data-state"), "on", "the expected state shows at once");
});

test("$value stands for the current value of an input element", async () => {
  const page = await dashboard(
    [
      `<input id="slider" type="range" min="0" max="255" value="{{ light.kitchen.brightness }}"
              data-entity="light.kitchen" data-action="light.turn_on" data-params='{"brightness": $value}'>`,
      `<select id="mode" data-entity="input_select.mode" data-action="input_select.select_option"
               data-params='{"option": $value}'><option>Day</option><option>Movie</option></select>`,
      `<input id="switch" type="checkbox" data-entity="input_boolean.guest" data-action="input_boolean.turn_on"
              data-params='{"wanted": $value, "note": "now $value"}'>`,
    ],
    {
      states: {
        "light.kitchen": light("on", 100),
        "input_select.mode": { entity_id: "input_select.mode", state: "Day", attributes: {} },
        "input_boolean.guest": { entity_id: "input_boolean.guest", state: "off", attributes: {} },
      },
    },
  );
  const { window } = page;
  assert.equal(page.$("#slider").value, "100", "the slider shows the current brightness");
  page.$("#slider").value = "200";
  page.$("#slider").dispatchEvent(new window.Event("change", { bubbles: true }));
  page.$("#mode").value = "Movie";
  page.$("#mode").dispatchEvent(new window.Event("change", { bubbles: true }));
  page.$("#switch").checked = true;
  page.$("#switch").dispatchEvent(new window.Event("change", { bubbles: true }));

  const calls = page.calls();
  assert.deepEqual(calls.map((call) => call.data), [
    { brightness: 200 },
    { option: "Movie" },
    { wanted: true, note: "now true" },
  ]);
  assert.deepEqual(calls.map((call) => call.target), [
    { entity_id: "light.kitchen" },
    { entity_id: "input_select.mode" },
    { entity_id: "input_boolean.guest" },
  ]);
});

test("broken data-params are refused visibly and nothing is called", async () => {
  const page = await dashboard(
    [
      `<button id="json" data-entity="light.kitchen" data-action="light.turn_on" data-params='{brightness: 10}'>On</button>`,
      `<button id="list" data-entity="light.kitchen" data-action="light.turn_on" data-params='[10]'>On</button>`,
      `<span id="value" data-entity="light.kitchen" data-action="light.turn_on" data-params='{"brightness": $value}'>On</span>`,
    ],
    { states: { "light.kitchen": light("off", null) } },
  );
  for (const id of ["#json", "#list", "#value"]) page.$(id).click();
  assert.equal(page.calls().length, 0);
  assert.deepEqual(page.problems().map((problem) => [problem.code, problem.detail]), [
    ["params_json", "light.turn_on"],
    ["params_object", "light.turn_on"],
    ["params_value", "light.turn_on"],
  ]);
  assert.equal(page.$("#json").getAttribute("data-error"), "params_json");
});

test("an unknown entity is marked where it is used and cannot be switched", async () => {
  const page = await dashboard(
    [
      `<p id="text">{{ sensor.ghost }} / {{ sensor.ghost.unit_of_measurement }}</p>`,
      `<button id="ghost" data-entity="switch.ghost" data-action="switch.toggle" title="{{ switch.ghost }}">Ghost</button>`,
      `<p id="malformed">{{ sensor.temp_ }}</p><button id="upper" data-entity="Switch.Hall" data-action="switch.toggle">Hall</button>`,
    ],
    { missing: ["sensor.ghost", "switch.ghost"] },
  );
  assert.equal(page.$("#text").textContent, "⚠ sensor.ghost / ⚠ sensor.ghost.unit_of_measurement");
  assert.equal(page.$("#ghost").getAttribute("title"), "⚠ switch.ghost");
  assert.equal(page.$("#ghost").getAttribute("data-state"), "missing");
  page.$("#ghost").click();
  assert.equal(page.calls().length, 0);
  assert.deepEqual(page.problems().map((problem) => [problem.code, problem.detail]), [["entity", "switch.ghost"]]);

  // Home Assistant refuses a whole subscription for one malformed ID, so such IDs count as unknown and are never asked for.
  assert.equal(page.$("#malformed").textContent, "⚠ sensor.temp_");
  assert.equal(page.$("#upper").getAttribute("data-state"), "missing");
  assert.deepEqual(page.needed().sort(), ["sensor.ghost", "switch.ghost"]);
});

test("each module is parsed on its own, so a broken one cannot swallow the next", async () => {
  const page = await dashboard(
    [
      `<p id="first">{{ light.kitchen }}</p><!-- never closed`,
      `<p id="second">{{ light.kitchen }}</p><textarea>never closed`,
      `<p id="third">{{ light.kitchen }}</p>`,
    ],
    { states: { "light.kitchen": light("on", 100) } },
  );
  assert.equal(page.$("#first").textContent, "on");
  assert.equal(page.$("#second").textContent, "on");
  assert.equal(page.$("#third").textContent, "on");
  assert.equal(page.document.querySelectorAll("[data-module]").length, 3);
});

test("elements that scripts add or change later follow the same rules", async () => {
  const page = await dashboard(
    [`<div id="card" class="lamp {{ light.kitchen }}">Lamp</div><div id="later"></div>`],
    {
      states: {
        "light.kitchen": light("on", 100),
        "switch.fan": { entity_id: "switch.fan", state: "off", attributes: {} },
      },
    },
  );
  const { document } = page;
  const added = document.createElement("button");
  added.setAttribute("data-entity", "light.kitchen");
  added.setAttribute("data-action", "light.toggle");
  added.textContent = "{{ light.kitchen.brightness }}";
  page.$("#later").append(added);
  page.$("#card").setAttribute("data-entity", "switch.fan");
  await settle();
  assert.equal(added.getAttribute("data-state"), "on");
  assert.equal(added.textContent, "100");
  assert.equal(page.$("#card").getAttribute("data-state"), "off");

  page.$("#card").classList.add("pressed");
  added.remove();
  await settle();
  page.push({ changed: { "light.kitchen": light("off", 20) } });
  await settle();
  assert.equal(page.$("#card").getAttribute("class"), "lamp pressed off", "a class a script adds sits next to the template");
  page.$("#later").append(added);
  await settle();
  assert.equal(added.textContent, "20", "an element a script puts back is live again");
  assert.equal(added.getAttribute("data-state"), "off");

  page.$("#card").setAttribute("class", "lamp chosen-by-script");
  await settle();
  page.push({ changed: { "light.kitchen": light("on", 100) } });
  await settle();
  assert.equal(page.$("#card").getAttribute("class"), "lamp chosen-by-script", "a whole value from a script wins");
  assert.equal(added.getAttribute("data-state"), "on");
  assert.equal(added.textContent, "100");
});

const native = (page, message) => page.window.balmNative.onmessage({ data: JSON.stringify(message) });
// What the page holds, as plain data of this side.
const plain = (value) => JSON.parse(JSON.stringify(value));

test("an element of the page's own opens the settings, and the app hears whether the page has one", async () => {
  const page = await dashboard([`<nav><a id="dots" class="balm-settings" href="#more">More</a></nav>`, `<div id="later"></div>`]);
  const told = () => page.sent.filter((message) => message.t === "settings");
  assert.equal(page.sent.find((message) => message.t === "ready").settings, true);

  page.$("#dots").click();
  await settle();
  assert.deepEqual(told(), [{ t: "settings", open: true, load: 1 }]);
  assert.equal(page.window.location.hash, "", "the element itself leads nowhere");

  page.$("#dots").remove();
  await settle();
  assert.deepEqual(told().at(-1), { t: "settings", own: false, load: 1 });
  const own = page.document.createElement("button");
  own.id = "balm-settings";
  page.$("#later").append(own);
  await settle();
  assert.deepEqual(told().at(-1), { t: "settings", own: true, load: 1 });
});

test("a page without an element of its own for the settings says so", async () => {
  const page = await dashboard([`<p>Home</p>`]);
  assert.equal(page.sent.find((message) => message.t === "ready").settings, false);
});

test("while the dashboard is edited, nothing on the page reacts but the links between its views", async () => {
  const page = await dashboard(
    [`<a id="link" href="#lights" data-view-link="lights">Lights</a>
      <button id="lamp" data-entity="light.kitchen" data-action="light.toggle">Lamp</button>
      <a id="settings" class="balm-settings" href="#">Settings</a>`],
    { states: { "light.kitchen": light("off", null) } },
  );
  let heard = 0;
  page.$("#lamp").addEventListener("click", () => heard++);
  page.$("#lamp").addEventListener("pointerdown", () => heard++);
  native(page, { t: "editing", on: true });

  page.$("#lamp").dispatchEvent(new page.window.Event("pointerdown", { bubbles: true }));
  page.$("#lamp").click();
  page.$("#settings").click();
  await settle();
  assert.equal(page.calls().length, 0, "no device switches");
  assert.equal(heard, 0, "the page's own script hears nothing either");
  assert.ok(!page.sent.some((message) => message.t === "settings" && message.open), "nor do the settings open");
  assert.deepEqual(page.sent.filter((message) => message.t === "module").map((message) => message.id), ["m0", "m0"]);

  page.$("#link").click();
  await settle();
  assert.equal(page.window.location.hash, "#lights", "a link to another view still leads there");

  native(page, { t: "editing", on: false });
  page.$("#lamp").click();
  assert.equal(page.calls().length, 1, "after editing, the lamp switches again");
});

test("while the dashboard is edited, an action on or inside a link keeps still, and so does the end of a gesture", async () => {
  const page = await dashboard(
    [`<a id="evening" href="#" data-entity="scene.evening" data-action="scene.turn_on">Evening</a>
      <a id="kitchen" href="#kitchen" data-view-link="kitchen">Kitchen
        <button id="inner" data-entity="light.kitchen" data-action="light.toggle">Lamp</button></a>
      <div id="lamp" class="lamp">Lamp</div>`],
    { states: { "light.kitchen": light("off", null), "scene.evening": { entity_id: "scene.evening", state: "unknown", attributes: {} } } },
  );
  let heard = 0;
  for (const type of ["pointerup", "mouseup", "touchend", "contextmenu", "keyup"]) {
    page.$("#lamp").addEventListener(type, () => heard++);
  }
  native(page, { t: "editing", on: true });

  page.$("#evening").click();
  page.$("#inner").click();
  for (const type of ["pointerup", "mouseup", "touchend", "contextmenu", "keyup"]) {
    page.$("#lamp").dispatchEvent(new page.window.Event(type, { bubbles: true, cancelable: true }));
  }
  await settle();
  assert.equal(page.calls().length, 0, "neither the scene nor the lamp inside the link switches");
  assert.equal(heard, 0, "the page's own script hears no end of a gesture");
  assert.notEqual(page.window.location.hash, "#kitchen", "a tap on the lamp inside the link does not follow it");

  page.$("#kitchen").click();
  await settle();
  assert.equal(page.window.location.hash, "#kitchen", "the link itself still leads to its view");

  native(page, { t: "editing", on: false });
  page.$("#evening").click();
  assert.equal(page.calls().length, 1, "after editing, the scene starts again");
});

test("a page reads the areas, a past and a scene's settings through the app", async () => {
  const scene = { entity_id: "scene.evening", state: "2026-01-01T18:00:00+00:00", attributes: { id: "1700" } };
  const page = await dashboard([`<p>Home</p>`], { states: { "scene.evening": scene } });
  const reads = () => page.sent.filter((message) => message.t === "read");
  const answer = (id, response) => native(page, { t: "result", id, ok: true, response });

  const areas = page.window.ha.areas();
  assert.deepEqual(reads().at(-1), { t: "read", id: 1, what: "areas", load: 1 });
  answer(1, [{ area_id: "kitchen", name: "Kitchen", picture: "/api/image/serve/a1/512x512" }]);
  assert.deepEqual(plain(await areas), [{ area_id: "kitchen", name: "Kitchen", picture: "/api/image/serve/a1/512x512" }]);

  const past = page.window.ha.history("sensor.temperature", 6);
  assert.deepEqual(reads().at(-1), { t: "read", id: 2, what: "history", ids: ["sensor.temperature"], hours: 6, load: 1 });
  answer(2, { "sensor.temperature": [{ s: "21.5", lu: 1700000000.25 }, { s: "22", lu: 1700000600 }] });
  assert.deepEqual(plain(await past), {
    "sensor.temperature": [{ state: "21.5", at: 1700000000250 }, { state: "22", at: 1700000600000 }],
  });

  const settings = page.window.ha.scene("scene.evening");
  assert.deepEqual(reads().at(-1), { t: "read", id: 3, what: "scene", scene: "scene.evening", load: 1 });
  answer(3, { "light.kitchen": { state: "on", rgb_color: [255, 160, 80] } });
  assert.deepEqual(plain(await settings), { "light.kitchen": { state: "on", rgb_color: [255, 160, 80] } });

  await assert.rejects(page.window.ha.scene("light.kitchen"), "only a scene has scene settings");
  const failed = page.window.ha.areas();
  native(page, { t: "result", id: reads().at(-1).id, ok: false, error: "not connected" });
  await assert.rejects(failed);
});

test("the app's back key returns to the start, unless the page takes it itself", async () => {
  const page = await dashboard([`<a href="#lights" data-view-link="lights">Lights</a>`]);
  page.window.location.hash = "#lights";
  await settle();
  native(page, { t: "back" });
  await settle();
  assert.equal(page.window.location.hash, "");

  page.window.location.hash = "#lights";
  await settle();
  page.window.addEventListener("balm-back", (event) => event.preventDefault());
  native(page, { t: "back" });
  await settle();
  assert.equal(page.window.location.hash, "#lights");
});
