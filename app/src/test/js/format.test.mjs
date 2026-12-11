import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { JSDOM } from "jsdom";

const runtime = readFileSync(new URL("../../main/assets/web/runtime.js", import.meta.url), "utf8");

function light(state, brightness) {
  return { entity_id: "light.kitchen", state, attributes: { brightness, friendly_name: "Kitchen" } };
}

/** A dashboard page as the app builds it, with the runtime running against a recording stand-in for the app. */
function dashboard(modules, { states = {}, missing = [] } = {}) {
  const boot = JSON.stringify({ states, missing }).replaceAll("<", "\\u003c");
  const dom = new JSDOM(
    `<!doctype html><html><body><main class="board" data-balm-root>` +
      modules.map((html) => `<section class="module">${html}</section>`).join("") +
      `</main><script id="balm-boot" type="application/json">${boot}</script></body></html>`,
    { runScripts: "outside-only", pretendToBeVisual: true },
  );
  const window = dom.window;
  const sent = [];
  window.balmNative = { postMessage: (message) => sent.push(JSON.parse(message)), onmessage: null };
  window.eval(runtime);
  return {
    window,
    document: window.document,
    sent,
    calls: () => sent.filter((message) => message.t === "call"),
    problems: () => sent.filter((message) => message.t === "problem"),
    push: (message) => window.balmNative.onmessage({ data: JSON.stringify({ t: "states", ...message }) }),
    $: (selector) => window.document.querySelector(selector),
  };
}

test("placeholders show state and attributes in text and attribute values, and stay live", async () => {
  const page = dashboard(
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
  await new Promise((resolve) => setTimeout(resolve, 0));

  assert.equal(page.$("#text").textContent, "Inside 21.5 °C, lamp ");
  assert.equal(page.$("#text").firstChild, textNode, "the text node is updated in place");
  assert.equal(page.$("#card").getAttribute("class"), "lamp off");
  assert.equal(page.$("#card").getAttribute("title"), "");
  assert.equal(page.$("#card").getAttribute("data-state"), "off");
  assert.equal(page.$("#card").textContent, "off");
  assert.ok(mutations.every((record) => record.type !== "childList"), "no element is replaced");
  assert.ok(mutations.every((record) => !page.$("#other").contains(record.target)), "unaffected parts stay untouched");
});

test("a tap calls the action for data-entity with data-params", () => {
  const page = dashboard(
    [`<button id="toggle" data-entity="light.kitchen" data-action="light.toggle" data-params='{"transition": 2}'>Toggle</button>`],
    { states: { "light.kitchen": light("off", null) } },
  );
  page.$("#toggle").click();
  assert.deepEqual(page.calls(), [
    { t: "call", id: 1, action: "light.toggle", data: { transition: 2 }, target: { entity_id: "light.kitchen" } },
  ]);
  assert.ok(page.$("#toggle").hasAttribute("data-pending"), "feedback before the server answers");
  assert.equal(page.$("#toggle").getAttribute("data-state"), "on", "the expected state shows at once");
});

test("$value stands for the current value of an input element", () => {
  const page = dashboard(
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

test("broken data-params are refused visibly and nothing is called", () => {
  const page = dashboard(
    [`<button id="bad" data-entity="light.kitchen" data-action="light.turn_on" data-params='{brightness: 10}'>On</button>`],
    { states: { "light.kitchen": light("off", null) } },
  );
  page.$("#bad").click();
  assert.equal(page.calls().length, 0);
  assert.equal(page.problems()[0].code, "params");
  assert.equal(page.$("#bad").getAttribute("data-error"), "params");
});

test("an unknown entity is marked where it is used and cannot be switched", () => {
  const page = dashboard(
    [
      `<p id="text">{{ sensor.ghost }} / {{ sensor.ghost.unit_of_measurement }}</p>`,
      `<button id="ghost" data-entity="switch.ghost" data-action="switch.toggle" title="{{ switch.ghost }}">Ghost</button>`,
    ],
    { missing: ["sensor.ghost", "switch.ghost"] },
  );
  assert.equal(page.$("#text").textContent, "⚠ sensor.ghost / ⚠ sensor.ghost.unit_of_measurement");
  assert.equal(page.$("#ghost").getAttribute("title"), "⚠ switch.ghost");
  assert.equal(page.$("#ghost").getAttribute("data-state"), "missing");
  page.$("#ghost").click();
  assert.equal(page.calls().length, 0);
  assert.deepEqual(page.problems().map((problem) => [problem.code, problem.detail]), [["entity", "switch.ghost"]]);
});
