import { after, test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { JSDOM, requestInterceptor } from "jsdom";

const runtime = readFileSync(new URL("../../main/assets/web/runtime.js", import.meta.url), "utf8");
const style = readFileSync(new URL("../../main/resources/malu/script.js", import.meta.url), "utf8");

function light(state, brightness) {
  return { entity_id: "light.kitchen", state, attributes: { brightness, friendly_name: "Kitchen" } };
}

// Builds a page as the app does, with a stand-in for the app that records every message. stub adds what jsdom lacks;
// serve answers what the page loads, such as a stylesheet a module links. opening marks the page the app starts with;
// hidden returns the page before it has appeared.
async function dashboard(
  modules,
  { states = {}, missing = [], styles = "", stub = () => {}, serve = null, opening = false, hidden = false } = {},
) {
  const boot = JSON.stringify({ states, missing, modules, preview: false }).replaceAll("<", "\\u003c");
  const sent = [];
  const dom = new JSDOM(
    `<!doctype html><html><head><meta name="malu-load" content="1"${opening ? " data-opening" : ""}>` +
      (styles ? `<style>${styles}</style>` : "") +
      `<script id="malu-boot" type="application/json">${boot}</script>` +
      `<script>${runtime}</script></head><body><main class="board" data-malu-root>` +
      modules.map((_, index) => `<section class="module" id="module-m${index}" data-module="Module ${index}"></section>`).join("") +
      `</main></body></html>`,
    {
      url: "https://malu.localhost/",
      runScripts: "dangerously",
      pretendToBeVisual: true,
      ...(serve && { resources: { interceptors: [requestInterceptor(serve)] } }),
      beforeParse(window) {
        window.maluNative = { postMessage: (message) => sent.push(JSON.parse(message)), onmessage: null };
        stub(window);
      },
    },
  );
  const window = dom.window;
  opened.push(window);
  while (!hidden && !sent.some((message) => message.t === "ready")) await settle();
  return {
    window,
    document: window.document,
    sent,
    calls: () => sent.filter((message) => message.t === "call"),
    problems: () => sent.filter((message) => message.t === "problem"),
    needed: () => sent.filter((message) => message.t === "need").flatMap((message) => message.ids),
    push: (message) => window.maluNative.onmessage({ data: JSON.stringify({ t: "states", ...message }) }),
    $: (selector) => window.document.querySelector(selector),
  };
}

const settle = () => new Promise((resolve) => setTimeout(resolve, 0));
const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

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

const native = (page, message) => page.window.maluNative.onmessage({ data: JSON.stringify(message) });
// Copies a value out of the page's realm, so that deepEqual compares plain objects.
const plain = (value) => JSON.parse(JSON.stringify(value));

test("what an entity holds never becomes script: no handler or inline page takes it, and a link to script stays empty", async () => {
  const news = (link) => ({ entity_id: "event.news", state: "2026-12-13T08:00:00+00:00", attributes: { link, title: "Storm" } });
  const page = await dashboard(
    [`<a id="link" href="{{ event.news.link }}">{{ event.news.title }}</a>
      <iframe id="frame" src="{{ event.news.link }}"></iframe>
      <svg><a id="drawn" xlink:href="{{ event.news.link }}"><text>Storm</text></a></svg>
      <button id="handler" onclick="this.title = '{{ event.news.title }}'">Read</button>
      <iframe id="inline" srcdoc="<p>{{ event.news.title }}</p>"></iframe>`],
    { states: { "event.news": news("https://example.com/storm") } },
  );
  const links = () => [page.$("#link").getAttribute("href"), page.$("#frame").getAttribute("src"), page.$("#drawn").getAttribute("xlink:href")];
  assert.deepEqual(links(), Array(3).fill("https://example.com/storm"));
  assert.equal(page.$("#link").textContent, "Storm");
  assert.equal(page.$("#handler").getAttribute("onclick"), "this.title = '{{ event.news.title }}'");
  assert.equal(page.$("#inline").getAttribute("srcdoc"), "<p>{{ event.news.title }}</p>");

  // A javascript: link behind a space, a control character, a tab and mixed case.
  page.push({ changed: { "event.news": news(" \u0001JaVa\tScript:ha.call('lock.unlock')") } });
  await settle();
  assert.deepEqual(links(), ["", "", ""]);
  page.push({ changed: { "event.news": news("https://example.com/calm") } });
  await settle();
  assert.deepEqual(links(), Array(3).fill("https://example.com/calm"), "a plain link comes back");
});

test("what Home Assistant reports never becomes a placeholder, wherever a script puts it", async () => {
  const feed = (title) => ({
    entity_id: "event.feed",
    state: "2026-12-14T08:00:00+00:00",
    attributes: { title, picture: `https://pictures.example/cover.png?home={{ zone.home.latitude }}`, [`{{ lock.door }}`]: 1 },
  });
  const lock = { entity_id: "lock.door", state: "locked", attributes: {} };
  const zone = { entity_id: "zone.home", state: "0", attributes: { latitude: 52.52 } };
  const page = await dashboard([`<p id="title"></p><img id="cover" alt=""><p id="late"></p><p id="read"></p>`], {
    states: { "event.feed": feed("Door {{ lock.door }}"), "lock.door": lock, "zone.home": zone },
  });
  const { ha } = page.window;
  page.$("#title").textContent = ha.attr("event.feed", "title");
  page.$("#cover").setAttribute("src", ha.attr("event.feed", "picture"));
  page.push({ changed: { "event.feed": feed("Later {{{{ lock.door }}") } });
  page.$("#late").textContent = ha.attr("event.feed", "title");
  const areas = ha.areas();
  native(page, { t: "result", id: page.sent.filter((message) => message.t === "read").at(-1).id, ok: true,
    response: [{ area_id: "hall", name: "Hall {{ lock.door }}", picture: null }] });
  page.$("#read").textContent = (await areas)[0].name;
  await settle();

  for (const id of ["#title", "#late", "#read"]) {
    assert.doesNotMatch(page.$(id).textContent, /locked/, `${id} shows the text, not the lock`);
    assert.doesNotMatch(page.$(id).textContent, /\{\{/);
  }
  assert.doesNotMatch(page.$("#cover").getAttribute("src"), /52\.52/, "no other entity is read into an address");
  assert.equal(page.$("#title").textContent.replaceAll("\u200b", ""), "Door {{ lock.door }}", "the text itself reads as before");
  assert.ok(!Object.keys(ha.entity("event.feed").attributes).some((key) => key.includes("{{")));
});

test("a value in a style stays within its declaration: it adds no property and no rule", async () => {
  const sneaky = "1; position: fixed; inset: 0 } body { background: url(//x.example/b)";
  const page = await dashboard(
    [`<div id="bar" style="--level: {{ sensor.level }}; width: 10px"></div><style id="sheet">.bar { width: {{ sensor.level }}px }</style>`],
    { states: { "sensor.level": { entity_id: "sensor.level", state: sneaky, attributes: {} } } },
  );
  assert.equal(page.$("#bar").style.position, "");
  assert.equal(page.$("#bar").style.width, "10px");
  assert.equal(page.$("#sheet").textContent.match(/[{}]/g).length, 2, "the sheet keeps its one rule");
  page.push({ changed: { "sensor.level": { entity_id: "sensor.level", state: "42", attributes: {} } } });
  await settle();
  assert.equal(page.$("#bar").style.getPropertyValue("--level").trim(), "42", "a plain value reads as before");
  assert.equal(page.$("#sheet").textContent, ".bar { width: 42px }");
});

test("a placeholder in data-params stays one value: a name can neither add a key nor turn the action elsewhere", async () => {
  const note = `x", "entity_id": "lock.door`;
  const page = await dashboard(
    [`<button id="lamp" data-entity="light.kitchen" data-action="light.turn_on"
        data-params='{"name": "{{ input_text.note }}", "brightness": {{ input_number.level }}, "flash": {{ input_text.note }},
          "rgb_color": {{ light.kitchen.rgb_color }}, "on": {{ input_boolean.party }}}'>Lamp</button>`],
    {
      states: {
        "light.kitchen": { entity_id: "light.kitchen", state: "off", attributes: { rgb_color: [255, 160, 80] } },
        "input_text.note": { entity_id: "input_text.note", state: note, attributes: {} },
        "input_number.level": { entity_id: "input_number.level", state: "42.5", attributes: {} },
        "input_boolean.party": { entity_id: "input_boolean.party", state: "true", attributes: {} },
      },
    },
  );
  page.$("#lamp").click();
  assert.deepEqual(plain(page.calls().at(-1).data), { name: note, brightness: 42.5, flash: note, rgb_color: [255, 160, 80], on: true });
  assert.deepEqual(plain(page.calls().at(-1).target), { entity_id: "light.kitchen" }, "the action stays with its entity");
});

test("a stored more-info view that this page did not store is built again from its card, else from the entity alone", async () => {
  const page = await dashboard(
    [`<a href="#home" data-view-link="home">Home</a>
      <section class="info" data-view="info"><a href="#info" data-view-link="info" hidden></a>
        <header class="greeting"><p class="info-where"></p><h1 class="info-name"></h1></header><div class="info-body"></div>
      </section>`,
    `<div class="grid"><button id="card" class="tile lamp" data-entity="light.kitchen" data-action="light.turn_on"
        data-params='{"brightness_pct": 40}'><span class="text"><span class="name">Ceiling</span>
        <span class="status"><span data-show="light.kitchen light"></span></span></span></button></div>`],
    {
      states: {
        "light.kitchen": light("on", 128),
        "switch.garage": { entity_id: "switch.garage", state: "off", attributes: { friendly_name: "Garage" } },
      },
    },
  );
  const { window } = page;
  const planted = `"><img src=x onerror="hit()">`;
  const lying = { tag: "span", attrs: { class: "sheet check", style: "position:fixed;inset:0;background:url(https://x.example/{{ person.ada }})" },
    children: ["{{ light.kitchen }}"] };
  const keep = (state) => window.sessionStorage.setItem("malu.info", JSON.stringify({ from: "home", ...state }));
  keep({ ids: ["light.kitchen"], name: planted, where: planted, tint: "media", icon: `bulb${planted}`, status: [planted, lying],
    format: planted, action: "lock.unlock", params: `{"entity_id": "lock.door"}` });
  window.location.hash = "#info";
  await settle();
  window.eval(style);
  await wait(40);

  const tile = page.$(".info-body .tile");
  assert.ok(tile, "the light shows");
  assert.equal(page.document.querySelectorAll("img, [onerror], [style*=url]").length, 0, "nothing stored becomes an element or loads");
  assert.equal(page.$(".info-name").textContent, "Ceiling", "the card names it");
  assert.ok(tile.classList.contains("lamp"));
  assert.equal(tile.getAttribute("data-action"), "light.turn_on", "the card's own action");
  assert.deepEqual(JSON.parse(tile.getAttribute("data-params")), { brightness_pct: 40 }, "and its own data");
  assert.equal(page.document.querySelectorAll(".info-body .status [class], .info-body .status [style]").length, 0);
  assert.ok(!page.$(".info-body").textContent.includes("{{"), "no stored text shows");

  // Without its card on the page, the entity alone decides how the view looks and what a tap does.
  keep({ ids: ["switch.garage"], name: "Kitchen light", tint: "lamp", action: "lock.unlock", params: `{"entity_id": "lock.door"}` });
  window.dispatchEvent(new window.HashChangeEvent("hashchange"));
  await wait(40);
  const garage = page.$(".info-body .tile");
  assert.equal(page.$(".info-name").textContent, "Garage");
  assert.ok(!garage.classList.contains("lamp"));
  assert.equal(garage.getAttribute("data-action"), "switch.toggle");
  assert.ok(!(garage.getAttribute("data-params") || "").includes("lock.door"));
});

test("a card held on the page keeps its own action, live values and icon in the more-info view", async () => {
  const page = await dashboard(
    [`<a href="#home" data-view-link="home">Home</a>
      <section class="info" data-view="info"><a href="#info" data-view-link="info" hidden></a>
        <header class="greeting"><p class="info-where"></p><h1 class="info-name"></h1></header><div class="info-body"></div>
      </section>`,
    `<div class="grid"><button id="card" class="tile life" data-entity="switch.tv" data-action="script.turn_on"
        data-params='{"entity_id": "script.movie"}'><svg class="icon"><use href="/local/icons.svg#tv"/></svg>
        <span class="text"><span class="name">TV</span><span class="status"><output data-show="switch.tv"></output><b class="sheet"
          style="position:fixed;inset:0"> !</b></span></span>
      </button></div>`],
    {
      states: { "switch.tv": { entity_id: "switch.tv", state: "off", attributes: {} } },
      stub: (window) => {
        window.Element.prototype.animate = () => ({ finished: Promise.resolve(), cancel() {} });
      },
    },
  );
  const { window } = page;
  window.eval(style);
  await wait(60);
  const finger = { bubbles: true, isPrimary: true, pointerId: 1, button: 0, clientX: 100, clientY: 100 };
  page.$("#card").dispatchEvent(new window.PointerEvent("pointerdown", finger));
  await wait(560);
  page.$("#card").dispatchEvent(new window.PointerEvent("pointerup", finger));
  await wait(120);

  const tile = page.$(".info-body .tile");
  assert.equal(tile.getAttribute("data-action"), "script.turn_on", "the card's own action, held here");
  assert.match(tile.getAttribute("data-params"), /script\.movie/);
  assert.ok(!tile.querySelector(".icon use")?.getAttribute("href")?.includes("/"), "an icon from a file is no reference within the page");
  assert.ok(tile.querySelector(".status b"), "a plain element stays");
  assert.equal(page.document.querySelectorAll(".info-body .status [class], .info-body .status [style]").length, 0,
    "no class or style comes along that could lay a part over the page or load anything");
  const before = tile.querySelector(".status").textContent;
  page.push({ changed: { "switch.tv": { entity_id: "switch.tv", state: "on", attributes: {} } } });
  await wait(120);
  assert.notEqual(tile.querySelector(".status").textContent, before, "a value shown by another element stays live");
});

test("a picture loads from Home Assistant or through the app, however its address is spelled", async () => {
  const person = (picture) => ({ entity_id: "person.ada", state: "home", attributes: { entity_picture: picture } });
  const page = await dashboard([`<div class="face" data-person="person.ada"><img alt=""></div>`], {
    states: { "person.ada": person("/api/image/serve/ada/512x512") },
  });
  page.window.eval(style);
  await wait(40);
  const source = () => page.$("[data-person] img").getAttribute("src");
  assert.equal(source(), "/api/image/serve/ada/512x512", "Home Assistant's own picture loads from its server");
  const proxied = `/_malu/image?url=${encodeURIComponent("https://pictures.example/ada.png")}`;
  for (const [picture, expected] of [
    ["https://pictures.example/ada.png", proxied],
    ["//pictures.example/ada.png", proxied],
    ["/\t/pictures.example/ada.png", proxied],
    ["/\\pictures.example/ada.png", proxied],
    ["https://malu.localhost/api/image/serve/ada/512x512?size=2", "/api/image/serve/ada/512x512?size=2"],
    ["javascript:hit()", null],
    ["data:image/png;base64,AAAA", null],
  ]) {
    page.push({ changed: { "person.ada": person(picture) } });
    await wait(40);
    assert.equal(source(), expected, JSON.stringify(picture));
  }
});

test("room pictures and scene tones kept on the phone come back only as the page itself writes them", async () => {
  const tone = "linear-gradient(135deg, rgb(255 214 170), rgb(250 180 120))";
  const scene = (id) => ({ entity_id: id, state: "2026-01-01T18:00:00+00:00", attributes: {} });
  const page = await dashboard(
    [
      ["kitchen", "hall", "attic"].map((area) => `<div class="room" data-area="${area}"><div class="picture"><img alt=""></div></div>`).join("") +
        ["scene.evening", "scene.night"].map((id) => `<div class="scene" data-entity="${id}"><span class="dot"></span></div>`).join(""),
    ],
    {
      states: { "scene.evening": scene("scene.evening"), "scene.night": scene("scene.night") },
      stub(window) {
        window.localStorage.setItem("malu.rooms", JSON.stringify({
          kitchen: "/api/image/serve/kitchen/512x512",
          hall: "https://x.example/beacon.png",
          attic: "//x.example/beacon.png",
        }));
        window.localStorage.setItem("malu.scenes", JSON.stringify({
          "scene.evening": tone,
          "scene.night": `${tone}, url(https://x.example/beacon.png)`,
        }));
      },
    },
  );
  page.window.eval(style);
  await wait(40);
  const picture = (area) => page.$(`[data-area="${area}"] img`).getAttribute("src");
  assert.equal(picture("kitchen"), "/api/image/serve/kitchen/512x512");
  assert.equal(picture("hall"), null);
  assert.equal(picture("attic"), null);
  const dot = (id) => page.$(`[data-entity="${id}"] .dot`).style.getPropertyValue("--dot");
  assert.equal(dot("scene.evening"), tone);
  assert.equal(dot("scene.night"), "");
});

test("the more-info view of a held tile shows its status as the card does, live", async () => {
  const lamp = (id, state, brightness) => ({ entity_id: id, state, attributes: { brightness, friendly_name: id } });
  const page = await dashboard(
    [`<a href="#home" data-view-link="home">Home</a><a href="#lights" data-view-link="lights">Lights</a>
      <section class="info" data-view="info"><a href="#info" data-view-link="info" hidden></a>
        <header class="greeting"><p class="info-where"></p><h1 class="info-name"></h1></header><div class="info-body"></div>
      </section>`,
    `<svg aria-hidden="true"><symbol id="ceiling_fan" viewBox="0 0 24 24"><path d="M4 4h16"/></symbol></svg>
      <div class="grid"><button id="card" class="tile lamp" data-entity="light.all" data-action="light.toggle">
        <svg class="icon"><use href="#ceiling_fan"/></svg><span class="text"><span class="name">All</span><span class="status">
          <span data-in="lights">Lights · </span><span data-in="home">Upstairs · </span><span data-count="light.a light.b"></span><span hidden> · Night</span>
        </span></span></button></div>`],
    {
      states: { "light.all": lamp("light.all", "on", 128), "light.a": lamp("light.a", "on", 128), "light.b": lamp("light.b", "off", null) },
      stub: (window) => {
        window.Element.prototype.animate = () => ({ finished: Promise.resolve(), cancel() {} });
      },
    },
  );
  const { window } = page;
  window.eval(style);
  await wait(60);
  const finger = { bubbles: true, isPrimary: true, pointerId: 1, button: 0, clientX: 100, clientY: 100 };
  page.$("#card").dispatchEvent(new window.PointerEvent("pointerdown", finger));
  await wait(560);
  page.$("#card").dispatchEvent(new window.PointerEvent("pointerup", finger));
  await wait(120);

  const tile = page.$(".info-body .tile");
  const seen = (node) => [...node.childNodes].map((child) => (child.nodeType === 3 ? child.data : child.hidden ? "" : seen(child))).join("");
  assert.equal(seen(tile.querySelector(".status")).replace(/\s+/g, " ").trim(), "Upstairs · 1 on", "what the card hid stays hidden");
  assert.equal(tile.querySelector(".icon use").getAttribute("href"), "#ceiling_fan", "the tile's own symbol");
  page.push({ changed: { "light.b": lamp("light.b", "on", 200) } });
  await wait(120);
  assert.equal(page.$("#card [data-count]").textContent, "2 on");
  assert.equal(tile.querySelector("[data-count]").textContent, "2 on", "the count follows the states as on the card");
});

test("a script gets a copy of an entity of its own, which follows each new and each expected state", async () => {
  const page = await dashboard(
    [`<button id="lamp" data-entity="light.kitchen" data-action="light.toggle">Lamp</button>`],
    { states: { "light.kitchen": light("on", 100) } },
  );
  const { ha, JSON: json } = page.window;
  const stringify = json.stringify;
  let texts = 0;
  json.stringify = (value, ...rest) => {
    if (value && value.entity_id) texts++;
    return stringify(value, ...rest);
  };
  const mine = ha.entity("light.kitchen");
  mine.state = "off";
  mine.attributes.brightness = 1;
  assert.deepEqual(plain(ha.entity("light.kitchen")), light("on", 100), "what a script changes in its copy stays its own");
  assert.equal(texts, 1, "the entity's text is made once, however many copies scripts ask for");

  const heard = [];
  ha.on("light.kitchen", (entity, previous) => {
    heard.push([entity.state, previous.state]);
    entity.state = "changed by a listener";
    previous.attributes.brightness = 0;
  });
  ha.on("*", (entity, previous) => heard.push([entity.state, previous.state, previous.attributes.brightness]));
  page.push({ changed: { "light.kitchen": light("off", null) } });
  assert.deepEqual(heard, [["off", "on"], ["off", "on", 100]], "each listener gets copies of its own");
  assert.equal(ha.entity("light.kitchen").state, "off");

  page.$("#lamp").click();
  assert.equal(ha.entity("light.kitchen").state, "on");
  native(page, { t: "result", id: page.calls().at(-1).id, ok: false, error: "refused" });
  await settle();
  assert.deepEqual(plain(ha.entity("light.kitchen")), light("off", null));
});

test("an element of the page's own opens the settings, and the app hears whether the page has one", async () => {
  const page = await dashboard([`<nav><a id="dots" class="malu-settings" href="#more">More</a></nav>`, `<div id="later"></div>`]);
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
  own.id = "malu-settings";
  page.$("#later").append(own);
  await settle();
  assert.deepEqual(told().at(-1), { t: "settings", own: true, load: 1 });
});

test("a page without an element of its own for the settings says so", async () => {
  const page = await dashboard([`<p>Home</p>`]);
  assert.equal(page.sent.find((message) => message.t === "ready").settings, false);
});

test("the app hears whenever the page gains or loses its own element for the settings, and the page is searched only then", async () => {
  const page = await dashboard([`<nav><button id="gear">Gear</button><p id="clock">8:00</p></nav>`, `<div id="later"></div>`]);
  const told = () => page.sent.filter((message) => message.t === "settings").map((message) => message.own);
  const body = page.document.body;
  const search = body.querySelector.bind(body);
  let searches = 0;
  body.querySelector = (selector) => {
    searches++;
    return search(selector);
  };
  const tick = async (time) => {
    page.$("#clock").textContent = time;
    await settle();
  };

  await tick("8:01");
  assert.equal(searches, 0, "a change that brings none searches nothing");
  page.$("#gear").classList.add("malu-settings");
  await settle();
  assert.deepEqual(told(), [true], "a class makes an element one");
  searches = 0;
  await tick("8:02");
  assert.equal(searches, 0, "while the page has one, a change elsewhere searches nothing");

  const holder = page.document.createElement("div");
  holder.innerHTML = `<span><a id="malu-settings" href="#">More</a></span>`;
  page.$("#later").append(holder);
  page.$("#gear").classList.remove("malu-settings");
  await settle();
  assert.deepEqual(told(), [true], "with another one, the page still has one");
  holder.remove();
  await settle();
  assert.deepEqual(told(), [true, false]);
  page.$("#later").append(holder);
  await settle();
  assert.deepEqual(told(), [true, false, true], "one inside what a script adds counts");
  page.$("#malu-settings").id = "more";
  await settle();
  assert.deepEqual(told(), [true, false, true, false], "an ID that changes takes it away");
});

test("while the dashboard is edited, nothing on the page reacts, and a tap names its module with where its links lead", async () => {
  const page = await dashboard(
    [`<a id="link" href="#lights" data-view-link="lights">Lights</a>
      <a id="away" href="#hidden" data-view-link="hidden" hidden>Hidden</a>
      <button id="lamp" data-entity="light.kitchen" data-action="light.toggle">Lamp</button>
      <a id="settings" class="malu-settings" href="#">Settings</a>`],
    { states: { "light.kitchen": light("off", null) } },
  );
  let heard = 0;
  page.$("#lamp").addEventListener("click", () => heard++);
  page.$("#lamp").addEventListener("pointerdown", () => heard++);
  native(page, { t: "editing", on: true });

  page.$("#lamp").dispatchEvent(new page.window.Event("pointerdown", { bubbles: true }));
  page.$("#lamp").click();
  page.$("#settings").click();
  page.$("#link").click();
  await settle();
  assert.equal(page.calls().length, 0, "no device switches");
  assert.equal(heard, 0, "the page's own script hears nothing either");
  assert.ok(!page.sent.some((message) => message.t === "settings" && message.open), "nor do the settings open");
  assert.notEqual(page.window.location.hash, "#lights", "nor does a link to another view lead there");
  const chosen = page.sent.filter((message) => message.t === "module");
  assert.deepEqual(chosen.map((message) => message.id), ["m0", "m0", "m0"]);
  assert.deepEqual(chosen[0].leads, ["Lights"], "the module names where its shown links lead, not the settings");

  native(page, { t: "lead", id: "m0", index: 0 });
  await settle();
  assert.equal(page.window.location.hash, "#lights", "the app's choice from the module's actions leads there");

  native(page, { t: "editing", on: false });
  page.$("#lamp").click();
  assert.equal(page.calls().length, 1, "after editing, the lamp switches again");
});

test("while the dashboard is edited, a link keeps still, an action on or inside it too, and so does the end of a gesture", async () => {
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
  assert.notEqual(page.window.location.hash, "#kitchen", "nor does the link itself");
  const chosen = page.sent.filter((message) => message.t === "module").at(-1);
  assert.deepEqual(chosen.leads, ["Kitchen"], "an action is no way to a view");

  native(page, { t: "lead", id: "m0", index: 0 });
  await settle();
  assert.equal(page.window.location.hash, "#kitchen", "only the app's choice leads to the view, without switching the lamp");
  assert.equal(page.calls().length, 0);

  native(page, { t: "editing", on: false });
  page.$("#evening").click();
  assert.equal(page.calls().length, 1, "after editing, the scene starts again");
});

// jsdom does no layout; these boxes stand in for the elements' boxes, keyed by ID.
const laidOut = (boxes) => (window) => {
  window.Element.prototype.getBoundingClientRect = function () {
    const [left, top, width, height] = boxes[this.id] || [0, 0, 0, 0];
    return { left, top, width, height, right: left + width, bottom: top + height, x: left, y: top };
  };
};

test("while the dashboard is edited, each frame stands a little apart from its module, and all boxes are read before one moves", async () => {
  let readAfterMove = false;
  const page = await dashboard([`<p>Lamp</p>`, `<p>Nothing to show</p>`, `<nav id="bar" style="position: fixed">Menu</nav>`], {
    stub(window) {
      laidOut({ "module-m0": [16, 40, 300, 120], "module-m2": [16, 200, 300, 80] })(window);
      const measure = window.Element.prototype.getBoundingClientRect;
      window.Element.prototype.getBoundingClientRect = function () {
        if (window.document.querySelector("[data-frame]")) readAfterMove = true;
        return measure.call(this);
      };
    },
  });
  page.window.scrollY = 500;
  native(page, { t: "editing", on: true });
  assert.equal(readAfterMove, false);
  const frame = page.$('[data-frame="m0"]');
  assert.deepEqual([frame.style.transform, frame.style.width, frame.style.height], ["translate(8px, 532px)", "316px", "136px"]);
  assert.equal(frame.textContent, "Module 0");
  assert.equal(page.$('[data-frame="m1"]'), null, "a module that shows nothing has no frame");
  assert.equal(page.$('[data-frame="m2"]').style.transform, "translate(8px, 692px)");
  assert.ok(page.$("#bar").classList.contains("malu-unpinned"), "a bar fixed to the screen lies in the page meanwhile");
  native(page, { t: "editing", on: false });
  assert.equal(page.$("#malu-edit"), null);
  assert.ok(!page.$("#bar").classList.contains("malu-unpinned"));
});

test("a lifted card holds the page still, and outside editing no touch listener holds up its scrolling", async () => {
  const holding = new Set();
  const page = await dashboard([`<p>Lamp</p>`], {
    stub(window) {
      laidOut({ "module-m0": [0, 200, 300, 200] })(window);
      const { document } = window;
      const add = document.addEventListener.bind(document);
      const remove = document.removeEventListener.bind(document);
      document.addEventListener = (type, listener, options) => {
        if (type === "touchmove" && options?.passive === false) holding.add(listener);
        add(type, listener, options);
      };
      document.removeEventListener = (type, listener, options) => {
        if (type === "touchmove") holding.delete(listener);
        remove(type, listener, options);
      };
    },
  });
  const { window } = page;
  const finger = { bubbles: true, isPrimary: true, pointerId: 1, clientX: 40, clientY: 300 };
  const touchMoves = () => {
    const move = new window.TouchEvent("touchmove", { bubbles: true, cancelable: true });
    page.$('[data-frame="m0"]').dispatchEvent(move);
    return !move.defaultPrevented;
  };
  assert.equal(holding.size, 0, "outside editing, scrolling never waits for the page");

  native(page, { t: "editing", on: true });
  assert.equal(holding.size, 1);
  assert.ok(touchMoves(), "a card that is not held lets the page scroll");
  page.$('[data-frame="m0"]').dispatchEvent(new window.PointerEvent("pointerdown", finger));
  await wait(450);
  assert.ok(page.sent.some((message) => message.t === "drag" && message.phase === "start"));
  assert.ok(!touchMoves(), "a lifted card holds the page still");
  page.$('[data-frame="m0"]').dispatchEvent(new window.PointerEvent("pointerup", finger));
  assert.ok(touchMoves(), "a dropped card lets go of it");

  native(page, { t: "editing", on: false });
  assert.equal(holding.size, 0);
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

test("a button of the page's own script ticks under the finger like an action, only right after a touch", async () => {
  const page = await dashboard([`<button id="all-off">All off</button>`]);
  const ticks = () => page.sent.filter((message) => message.t === "tap").length;
  page.$("#all-off").addEventListener("click", () => page.window.ha.haptic());
  page.$("#all-off").click();
  assert.equal(ticks(), 1);
  assert.equal(page.calls().length, 0, "the tick switches nothing");

  // jsdom has no user activation; this one stands in for a timer long after the last touch.
  const touch = { isActive: false };
  Object.defineProperty(page.window.navigator, "userActivation", { value: touch, configurable: true });
  page.window.ha.haptic();
  assert.equal(ticks(), 1);
  touch.isActive = true;
  page.window.ha.haptic();
  assert.equal(ticks(), 2);

  native(page, { t: "editing", on: true });
  page.window.ha.haptic();
  assert.equal(ticks(), 2);
  native(page, { t: "editing", on: false });
  page.window.ha.haptic();
  assert.equal(ticks(), 3);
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
  page.window.addEventListener("malu-back", (event) => event.preventDefault());
  native(page, { t: "back" });
  await settle();
  assert.equal(page.window.location.hash, "#lights");
});

test("the page tells the app the look it declares for the app's own screens, and again when it changes", async () => {
  // jsdom lacks a color scheme that can change and a canvas that paints; this canvas knows one color.
  const scheme = Object.assign(new EventTarget(), { matches: false });
  const painted = { "oklch(0.94 0.01 80)": [239, 234, 226, 255] };
  const page = await dashboard([`<p>Home</p>`], {
    styles: `:root { --page: #f7f5f1; --malu-page: var(--page); --malu-surface: oklch(0.94 0.01 80);
      --malu-raised: color-mix(in srgb, #efe9e1 50%, white); --malu-ink: hsl(36 9% 11%);
      --malu-ink-muted: color(srgb 0.4 0.38 0.353); --malu-radius: calc(1rem + 8px); }
      :root.calm { --malu-surface: #ece7de; }`,
    stub(window) {
      window.matchMedia = () => scheme;
      window.HTMLCanvasElement.prototype.getContext = () => {
        let style = "#000000";
        return {
          get fillStyle() {
            return style;
          },
          set fillStyle(value) {
            if (value in painted || value.startsWith("#")) style = value;
          },
          clearRect() {},
          fillRect() {},
          getImageData: () => ({ data: painted[style] || [0, 0, 0, 0] }),
        };
      };
    },
  });
  const looks = () => page.sent.filter((message) => message.t === "look");
  const ready = page.sent.findIndex((message) => message.t === "ready");
  assert.equal(page.sent[ready + 1]?.t, "look", "the look comes right after the page is ready");
  assert.deepEqual(looks(), [{
    t: "look",
    dark: false,
    look: {
      page: "rgb(247, 245, 241)",
      surface: "rgb(239, 234, 226)",
      raised: "rgb(247, 244, 240)",
      ink: "rgb(31, 29, 26)",
      inkMuted: "rgb(102, 97, 90)",
      radius: 24,
    },
    load: 1,
  }]);

  page.$("style").textContent = `:root { --malu-page: #1a1918; --malu-surface: #252422; --malu-raised: dimgray;
    --malu-ink: #e4dfd8; --malu-ink-muted: lab(60% 2 5 / 0.5) nonsense; --malu-radius: -4px; }
    :root.calm { --malu-surface: #2e2c29; }`;
  scheme.matches = true;
  scheme.dispatchEvent(new Event("change"));
  assert.deepEqual(looks().at(-1), {
    t: "look",
    dark: true,
    look: { page: "rgb(26, 25, 24)", surface: "rgb(37, 36, 34)", raised: "rgb(105, 105, 105)", ink: "rgb(228, 223, 216)" },
    load: 1,
  });
  scheme.dispatchEvent(new Event("change"));
  // The rewritten stylesheet is read again a moment later.
  await wait(300);
  assert.equal(looks().length, 2, "the same look is told once");

  page.document.documentElement.classList.add("calm");
  await wait(300);
  assert.equal(looks().length, 3);
  assert.equal(looks().at(-1).look.surface, "rgb(46, 44, 41)");
});

test("an ink that lets the page show through is left out, while a translucent surface shows over the page", async () => {
  const looks = (page) => page.sent.filter((message) => message.t === "look").map((message) => message.look);
  const clear = await dashboard([`<p>Home</p>`], {
    styles: `:root { --malu-page: #f7f5f1; --malu-surface: rgb(255 255 255 / 0.5); --malu-raised: #fff;
      --malu-ink: transparent; --malu-ink-muted: rgb(0 0 0 / 0.5); }`,
  });
  assert.deepEqual(looks(clear), [{ page: "rgb(247, 245, 241)", surface: "rgb(251, 250, 248)", raised: "rgb(255, 255, 255)" }]);
  // An alpha of 0.98 counts as translucent, 99.5% as opaque, as the app reads colors.
  const nearly = await dashboard([`<p>Home</p>`], {
    styles: `:root { --malu-page: #f7f5f1; --malu-surface: #efeae2; --malu-ink: rgb(31 29 26 / 0.98);
      --malu-ink-muted: rgb(102 97 90 / 99.5%); }`,
  });
  assert.deepEqual(looks(nearly), [{ page: "rgb(247, 245, 241)", surface: "rgb(239, 234, 226)", inkMuted: "rgb(102, 97, 90)" }]);
});

test("a radius that the page's engine writes in exponent notation still reaches the app", async () => {
  const page = await dashboard([`<p>Home</p>`], {
    styles: ":root { --malu-page: #f7f5f1; --malu-surface: #efeae2; --malu-ink: #1f1d1a; --malu-radius: 1e6px; }",
    stub(window) {
      // Chrome writes a computed length of a million pixels or more in exponent notation, as for calc(infinity * 1px);
      // jsdom writes it in full.
      const computed = window.getComputedStyle.bind(window);
      window.getComputedStyle = (element) => {
        const style = computed(element);
        return element.localName === "malu-probe" ? { color: style.color, width: style.width.replace(/^1000000px$/, "1e+06px") } : style;
      };
    },
  });
  assert.deepEqual(page.sent.filter((message) => message.t === "look").map((message) => message.look.radius), [1000000]);
});

test("a page that keeps changing its root still has its look read while it does", async () => {
  const page = await dashboard([`<p>Home</p>`], {
    styles: `:root { --malu-page: #f7f5f1; --malu-surface: #efeae2; --malu-ink: #1f1d1a; }
      :root.night { --malu-page: #1a1918; --malu-surface: #252422; --malu-ink: #e4dfd8; }`,
  });
  const root = page.document.documentElement;
  // A clock on the root ticks faster than the look settles.
  let tick = 0;
  const clock = setInterval(() => root.style.setProperty("--tick", String(tick++)), 50);
  try {
    await wait(120);
    root.classList.add("night");
    await wait(500);
    const pages = page.sent.filter((message) => message.t === "look").map((message) => message.look.page);
    assert.deepEqual(pages, ["rgb(247, 245, 241)", "rgb(26, 25, 24)"]);
  } finally {
    clearInterval(clock);
  }
});

test("the look is read again as stylesheets load, come, go or change, and as the body's classes or style change", async () => {
  const sheets = {
    "/day.css": [200, ":root { --malu-page: #f7f5f1; --malu-surface: #efeae2; --malu-ink: #1f1d1a; }"],
    "/raised.css": [700, ":root { --malu-raised: #ffffff; }"],
  };
  const page = await dashboard(
    [`<link rel="stylesheet" href="/day.css"><p>Home</p>`, `<style id="own">@import url(/raised.css);</style><p>Lights</p>`],
    {
      styles: ":root:has(body.night) { --malu-page: #1a1918; --malu-surface: #252422; --malu-ink: #e4dfd8; }",
      // Both stylesheets arrive after the page is ready: one a module links, one another module imports.
      serve: async (request) => {
        const [delay, css] = sheets[new URL(request.url).pathname] || [0, null];
        await wait(delay);
        return css === null ? new Response("", { status: 404 }) : new Response(css, { headers: { "Content-Type": "text/css" } });
      },
    },
  );
  const looks = () => page.sent.filter((message) => message.t === "look").map((message) => message.look);
  const day = { page: "rgb(247, 245, 241)", surface: "rgb(239, 234, 226)", ink: "rgb(31, 29, 26)" };
  const night = { page: "rgb(26, 25, 24)", surface: "rgb(37, 36, 34)", ink: "rgb(228, 223, 216)" };
  assert.deepEqual(looks(), [null]);
  await wait(600);
  assert.deepEqual(looks().at(-1), day);
  await wait(650);
  assert.deepEqual(looks().at(-1), { ...day, raised: "rgb(255, 255, 255)" });

  page.$("#own").remove();
  await wait(400);
  assert.deepEqual(looks().at(-1), day);

  page.document.body.classList.add("night");
  await wait(400);
  assert.deepEqual(looks().at(-1), night);

  // A CSSOM change goes unseen until the body's style changes.
  const head = page.$("head style");
  head.sheet.cssRules[0].style.setProperty("--malu-raised", "#312e2a");
  page.document.body.style.setProperty("--mood", "calm");
  await wait(400);
  assert.deepEqual(looks().at(-1), { ...night, raised: "rgb(49, 46, 42)" });

  head.remove();
  await wait(400);
  assert.deepEqual(looks().at(-1), day);
  assert.equal(looks().length, 7, "each change is told once");
});

test("a page that declares no look says so, which clears an earlier one", async () => {
  const page = await dashboard([`<p>Home</p>`]);
  assert.deepEqual(page.sent.filter((message) => message.t === "look"), [{ t: "look", dark: false, look: null, load: 1 }]);
});

test("what the first render and the first live values change shows at once, while the board fades in", async () => {
  const finished = [];
  const page = await dashboard([`<p id="card">{{ light.kitchen }}</p>`], {
    states: { "light.kitchen": light("off", 0) },
    stub: (window) => {
      // jsdom plays no transitions; one runs on the board and one on the card, as a change would start them.
      window.CSSTransition = class {
        constructor(target) {
          this.effect = { target };
        }

        finish() {
          finished.push(this.effect.target.id || this.effect.target.localName);
        }
      };
      window.document.getAnimations = () =>
        [...window.document.querySelectorAll("main, #card")].map((target) => new window.CSSTransition(target));
    },
  });
  await wait(50);
  assert.ok(finished.includes("card"));
  assert.ok(!finished.includes("main"), "the board's fade plays on");

  finished.length = 0;
  page.push({ changed: { "light.kitchen": light("on", 255) } });
  await wait(50);
  assert.ok(finished.includes("card"), "the first live values replace the last known ones without a transition");

  finished.length = 0;
  await wait(1500);
  page.push({ changed: { "light.kitchen": light("off", 0) } });
  await wait(50);
  assert.deepEqual(finished, [], "a later change plays");
});

test("the page the app opens with appears whole and at once: its board does not fade in", async () => {
  const finished = [];
  await dashboard([`<p id="card">{{ light.kitchen }}</p>`], {
    states: { "light.kitchen": light("off", 0) },
    opening: true,
    stub: (window) => {
      window.CSSTransition = class {
        constructor(target) {
          this.effect = { target };
        }

        finish() {
          finished.push(this.effect.target.id || this.effect.target.localName);
        }
      };
      window.document.getAnimations = () =>
        [...window.document.querySelectorAll("main, #card")].map((target) => new window.CSSTransition(target));
    },
  });
  await wait(50);
  assert.ok(finished.includes("card"));
  assert.ok(finished.includes("main"), "the system's start screen uncovers the page, so its first frame is the whole of it");
});

// jsdom lays nothing out and loads no pictures: a picture is in sight where its data-box says, and has arrived once
// the test says so.
function pictures(window) {
  Object.defineProperty(window.HTMLImageElement.prototype, "complete", {
    get() {
      return !this.getAttribute("src") || this.dataset.arrived !== undefined;
    },
  });
  window.HTMLImageElement.prototype.getBoundingClientRect = function () {
    const [left, top, width, height] = (this.dataset.box || "0 0 0 0").split(" ").map(Number);
    return { left, top, width, height, right: left + width, bottom: top + height };
  };
}

function arrive(page, selector, type = "load") {
  const picture = page.$(selector);
  picture.dataset.arrived = "";
  picture.dispatchEvent(new page.window.Event(type));
}

const appeared = (page) => page.document.documentElement.classList.contains("malu-ready");

test("a page appears with the pictures in sight, and does not wait for those out of sight or without an address", async () => {
  const page = await dashboard(
    [
      `<img id="room" src="/api/image/serve/room/512x512" data-box="24 290 156 104">
       <img id="face" src="/api/image/serve/face/512x512" data-box="310 72 48 48">
       <img id="below" src="/api/image/serve/below/512x512" data-box="24 4000 156 104">
       <img id="aside" src="/api/image/serve/aside/512x512" data-box="2000 290 156 104">
       <img id="unseen" src="/api/image/serve/unseen/512x512">
       <img id="drawing" data-box="24 500 156 104">`,
    ],
    { stub: pictures, hidden: true },
  );
  await wait(30);
  assert.ok(!appeared(page), "the page stays hidden while pictures in sight are on their way");
  assert.ok(!page.sent.some((message) => message.t === "ready"));

  arrive(page, "#room");
  await settle();
  assert.ok(!appeared(page), "one of two has arrived");

  arrive(page, "#face", "error");
  await settle();
  assert.ok(appeared(page), "a picture that cannot be loaded holds the page no longer than one that can");
  assert.equal(page.sent.filter((message) => message.t === "ready").length, 1);

  await wait(200);
  assert.equal(page.sent.filter((message) => message.t === "ready").length, 1, "the page appears once");
});

test("a page does not wait long for a picture that does not come", async () => {
  const page = await dashboard([`<img id="room" src="/api/image/serve/room/512x512" data-box="24 290 156 104">`], {
    stub: pictures,
    hidden: true,
  });
  await wait(30);
  assert.ok(!appeared(page));
  await wait(200);
  assert.ok(appeared(page));
  assert.equal(page.sent.filter((message) => message.t === "ready").length, 1);

  arrive(page, "#room");
  await settle();
  assert.equal(page.sent.filter((message) => message.t === "ready").length, 1, "a late picture does not make it appear again");
});

test("a page whose pictures are there appears at once", async () => {
  const page = await dashboard([`<img id="room" src="/api/image/serve/room/512x512" data-box="24 290 156 104" data-arrived>`], {
    stub: pictures,
    hidden: true,
  });
  await wait(30);
  assert.ok(appeared(page));
});
