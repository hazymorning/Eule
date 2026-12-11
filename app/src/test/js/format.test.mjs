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
    `<!doctype html><html><head><script id="balm-boot" type="application/json">${boot}</script>` +
      `<script>${runtime}</script></head><body><main class="board" data-balm-root>` +
      modules.map((_, index) => `<section class="module" data-module="Module ${index}"></section>`).join("") +
      `</main></body></html>`,
    {
      url: "https://balm.localhost/?load=1",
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

test("inputs show the state but are not overwritten while in use; sliders send while dragging and on release", async () => {
  const level = (state) => ({ entity_id: "input_number.level", state, attributes: { min: 0, max: 200 } });
  const mode = (state) => ({ entity_id: "input_select.mode", state, attributes: { options: ["Day", "Movie", "Night"] } });
  const note = (state, edited) => ({ entity_id: "input_text.note", state, attributes: { edited } });
  const page = await dashboard(
    [
      `<input id="level" type="range" value="{{ input_number.level }}" min="{{ input_number.level.min }}"
              max="{{ input_number.level.max }}" data-entity="input_number.level" data-action="input_number.set_value"
              data-params='{"value": $value}'>`,
      `<select id="mode" data-entity="input_select.mode" data-action="input_select.select_option"
               data-params='{"option": $value}'></select>
       <script>
         const mode = document.getElementById("mode");
         const fill = () => mode.replaceChildren(...ha.attr("input_select.mode", "options").map((name) => new Option(name)));
         fill();
         ha.on("input_select.mode", fill);
       </script>`,
      `<input id="note" data-entity="input_text.note" data-action="input_text.set_value" data-params='{"value": $value}'>`,
    ],
    { states: { "input_number.level": level("150"), "input_select.mode": mode("Movie"), "input_text.note": note("", 0) } },
  );
  const { window } = page;
  const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
  const fire = (element, type) => element.dispatchEvent(new window.Event(type, { bubbles: true }));
  const sent = (action) => page.calls().filter((call) => call.action === action).map((call) => call.data.value);

  assert.equal(page.$("#level").value, "150", "a value above the default maximum waits for its own limits");
  assert.equal(page.$("#mode").value, "Movie", "options a script builds show the state");
  page.push({ changed: { "input_select.mode": mode("Night") } });
  await settle();
  assert.equal(page.$("#mode").value, "Night", "also when a listener builds them anew");

  const slider = page.$("#level");
  fire(slider, "pointerdown");
  for (const value of ["20", "30", "40"]) {
    slider.value = value;
    fire(slider, "input");
  }
  page.push({ changed: { "input_number.level": level("150") } });
  await wait(400);
  assert.equal(slider.value, "40", "a slider in the hand is not moved by the state");
  slider.value = "50";
  fire(slider, "pointerup");
  fire(slider, "change");
  assert.deepEqual(sent("input_number.set_value"), [20, 40, 50], "at once, then throttled, then the value on release");

  const field = page.$("#note");
  field.focus();
  field.value = "Hello";
  fire(field, "change");
  page.push({ changed: { "input_text.note": note("Hello", 1) } });
  field.value = "Hello Wo";
  await wait(1700);
  page.push({ changed: { "input_text.note": note("Hello", 2) } });
  await settle();
  assert.equal(field.value, "Hello Wo", "after Enter the field stays with the one typing");
  field.blur();
  page.push({ changed: { "input_text.note": note("Hello there", 3) } });
  await wait(1700);
  assert.equal(field.value, "Hello there", "once left, the field shows the state again");
  assert.deepEqual(sent("input_text.set_value"), ["Hello"]);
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
