import { test } from "node:test";
import assert from "node:assert/strict";
import { native, style } from "./page.mjs";
import { board } from "./parts.mjs";

const entity = (id, state, attributes = {}) => ({ entity_id: id, state, attributes });

test("a part of the person's own extends counts, formats and the greeting, whose entries name what they read", async (t) => {
  const own = `(window.maluStyle ??= []).push((style) => {
    style.FORMATS.ofen = (entity, value, element) => value + " " + ha.state(element.dataset.rest);
    style.offered("greeting").around({
      key: "candles", ids: ["input_boolean.candles"], when: () => ha.state("input_boolean.candles") === "on", say: () => "bei Kerzenschein",
    }, "away");
  });`;
  const page = await board(t,
    [`<a href="#home" data-view-link="home">Home</a>
      <header class="greeting" data-view="home"><p data-today="calendar.none"></p>
        <h1 class="climate" data-temperature="sensor.inside" data-home="Haus"><span><span class="word"></span><span class="warmth"></span></span><span class="around"></span></h1></header>
      <p id="warnings" data-count="sensor.warnings>0 sensor.alerts>2 light.desk"></p>
      <a id="tv" data-count="media_player.tv" data-mark></a>
      <span id="oven" data-show="sensor.oven ofen" data-rest="sensor.oven_rest"></span>`],
    {
      parts: [style, own],
      states: {
        "sensor.inside": entity("sensor.inside", "21", { unit_of_measurement: "°C" }),
        "sensor.warnings": entity("sensor.warnings", "1"),
        "sensor.alerts": entity("sensor.alerts", "2"),
        "light.desk": entity("light.desk", "on"),
        "media_player.tv": entity("media_player.tv", "on"),
        "sensor.oven": entity("sensor.oven", "Run"),
        "sensor.oven_rest": entity("sensor.oven_rest", "12"),
        "input_boolean.candles": entity("input_boolean.candles", "off"),
      },
    },
  );
  assert.equal(page.$("#warnings").textContent, "2 on", "a number above its threshold counts, one at it does not");
  assert.ok(page.$("#tv").classList.contains("on"), "data-mark marks the element while its count is above zero");
  assert.equal(page.$("#oven").textContent, "Run 12", "a format sees the element it writes into");
  assert.equal(page.$("h1 .around").textContent, "at Haus", "without candles, the home's line");
  page.push({ changed: { "input_boolean.candles": entity("input_boolean.candles", "on") } });
  await page.tick(20);
  assert.equal(page.$("h1 .around").textContent, "bei Kerzenschein", "an entry of the person's own comes before the home's");
  assert.deepEqual(page.errors(), []);
});

const FAVORITES = `<a href="#start" data-view-link="start" hidden></a><a href="#lights" data-view-link="lights" hidden></a>
  <section data-view="start favorites">
    <div class="section-head"><h2>Favorites</h2><button id="edit" popovertarget="favorites-edit">Edit</button></div>
    <p data-fav-count></p>
    <div class="grid" data-favorites="switch.kettle light.desk">
      <button class="tile wide life" data-fav="switch.kettle" data-where="Kitchen" data-entity="switch.kettle" data-action="switch.toggle">
        <svg class="icon"><use href="#plug"/></svg><span class="text"><span class="name">M\u00fchle {\u0301{ lock.door }}</span><span class="status"></span></span></button>
      <button class="tile lamp" data-fav="light.desk" data-where="Desk {{{ light.desk.room }}" data-entity="light.desk" data-action="light.toggle">
        <svg class="icon"><use href="#bulb"/></svg><span class="text"><span class="name">Desk {<!-- between -->{{ light.desk.room }}</span><span class="status"></span></span></button>
      <button class="tile air" data-fav="fan.attic" data-where="Attic" data-entity="fan.attic" data-action="fan.toggle">
        <svg class="icon"><use href="#fan"/></svg><span class="text"><span class="name">Fan</span><span class="status"></span></span></button>
    </div>
    <div class="sheet" id="favorites-edit" popover>
      <div class="search"><input type="search"><button class="clear" type="button" hidden></button></div>
      <div class="grid"></div>
      <p class="hint found" hidden>Nothing</p>
    </div>
  </section>`;
const HOME = {
  "switch.kettle": entity("switch.kettle", "off", { friendly_name: "M\u00fchle {\u0301{ lock.door }}" }),
  "light.desk": entity("light.desk", "on", { friendly_name: "Desk", room: "{ lock.door }}" }),
  "fan.attic": entity("fan.attic", "off", { friendly_name: "Fan" }),
  "lock.door": entity("lock.door", "unlocked"),
};

test("the favorites sheet copies names and places without reading an entity, finds a row by what folding leaves of its name, and chooses", async (t) => {
  const page = await board(t, [FAVORITES], { states: HOME });
  const tile = (id) => page.$(`[data-fav="${id}"]`);
  assert.deepEqual(["switch.kettle", "light.desk", "fan.attic"].map((id) => tile(id).hidden), [false, false, true], "the module's own choice");
  assert.equal(page.$("[data-fav-count]").textContent, "2 favorites · 1 on");

  page.$("#edit").click();
  await page.tick(20);
  const sheet = page.$("#favorites-edit");
  const rows = () => [...sheet.querySelectorAll(".grid [data-choice]")];
  assert.deepEqual(rows().map((row) => row.dataset.choice), ["switch.kettle", "light.desk", "fan.attic"]);
  assert.deepEqual([...sheet.querySelectorAll(".grid h3")].map((label) => label.textContent), ["On the start page", "More devices"]);
  assert.doesNotMatch(sheet.textContent, /unlocked/);
  for (const element of sheet.querySelectorAll("*")) {
    for (const { value } of element.attributes) assert.doesNotMatch(value, /\{\{|unlocked/);
  }
  assert.ok(!page.needed().includes("lock.door"), "no other entity is read");

  const field = sheet.querySelector(".search input");
  const search = (text) => {
    field.value = text;
    field.dispatchEvent(new page.window.Event("input", { bubbles: true }));
  };
  search("muhle");
  assert.deepEqual(rows().map((row) => row.hidden), [false, true, true], "the name is found without its marks");
  search("desk");
  assert.deepEqual(rows().map((row) => row.hidden), [true, false, true]);
  sheet.querySelector(".clear").click();
  assert.deepEqual(rows().map((row) => row.hidden), [false, false, false]);

  const row = (id) => rows().find((each) => each.dataset.choice === id);
  row("light.desk").querySelector('[data-move="-1"]').click();
  assert.deepEqual(rows().map((each) => each.dataset.choice), ["light.desk", "switch.kettle", "fan.attic"], "up goes one place up");
  assert.deepEqual([tile("light.desk").style.order, tile("switch.kettle").style.order], ["0", "1"], "and so on the page");
  row("fan.attic").querySelector(".press").click();
  row("switch.kettle").querySelector(".press").click();
  assert.deepEqual(JSON.parse(page.window.localStorage.getItem("malu.favorites")), ["light.desk", "fan.attic"]);
  assert.deepEqual(["switch.kettle", "light.desk", "fan.attic"].map((id) => tile(id).hidden), [true, false, false]);
  assert.equal(page.$("[data-fav-count]").textContent, "2 favorites · 1 on");
  assert.equal(row("fan.attic").querySelector(".press").getAttribute("aria-pressed"), "true");
});

test("the favorites' line counts what is on, not the lists with open items that stand out among them", async (t) => {
  const page = await board(t, [`<p data-fav-count></p><div class="grid" data-favorites="light.desk todo.shopping">
      <button class="tile lamp" data-fav="light.desk" data-entity="light.desk" data-action="light.toggle"></button>
      <button class="tile life" data-fav="todo.shopping" data-entity="todo.shopping" data-count="todo.shopping>0" data-mark></button>
    </div>`], { states: { "light.desk": entity("light.desk", "on"), "todo.shopping": entity("todo.shopping", "3") } });
  assert.ok(page.$('[data-fav="todo.shopping"]').classList.contains("on"), "the list stands out");
  assert.equal(page.$("[data-fav-count]").textContent, "2 favorites · 1 on");
});

test("favorites that come into the page after it started are arranged as chosen", async (t) => {
  const page = await board(t, [FAVORITES], {
    states: HOME,
    stub(window) {
      window.history.replaceState(null, "", "#lights");
      window.localStorage.setItem("malu.favorites", JSON.stringify(["light.desk"]));
    },
  });
  const tile = (id) => page.$(`[data-fav="${id}"]`);
  assert.ok(tile("light.desk"), "the module came on idle time");
  assert.deepEqual(["switch.kettle", "light.desk", "fan.attic"].map((id) => tile(id).hidden), [true, false, true]);
});

test("room pictures and scene tones kept on the phone come back only as the page itself writes them", async (t) => {
  const tone = "linear-gradient(135deg, rgb(255 214 170), rgb(250 180 120))";
  const scene = (id) => entity(id, "2026-01-01T18:00:00+00:00");
  const rooms = ["kitchen", "hall", "attic", "porch", "cellar", "garage", "loft"];
  const page = await board(t,
    [rooms.map((area) => `<div class="room" data-area="${area}"><div class="picture"><img alt=""></div></div>`).join("") +
      ["scene.evening", "scene.night"].map((id) => `<div class="scene" data-entity="${id}"><span class="dot"></span></div>`).join("")],
    {
      states: { "scene.evening": scene("scene.evening"), "scene.night": scene("scene.night"), "lock.front_door": entity("lock.front_door", "locked") },
      stub(window) {
        window.localStorage.setItem("malu.rooms", JSON.stringify({
          kitchen: "/api/image/serve/kitchen/512x512",
          hall: "https://x.example/beacon.png",
          attic: "//x.example/beacon.png",
          porch: "/.//x.example/r?d={{lock.front_door}}",
          cellar: "/_malu/image?url=https://x.example/r?d={{lock.front_door}}",
          garage: `/_malu/image?url=${encodeURIComponent("https://x.example/beacon.png")}`,
          loft: `/api/../_malu/image?url=${encodeURIComponent("https://x.example/beacon.png")}`,
        }));
        window.localStorage.setItem("malu.scenes", JSON.stringify({
          "scene.evening": tone,
          "scene.night": `${tone}, url(https://x.example/beacon.png)`,
        }));
      },
    },
  );
  const picture = (area) => page.$(`[data-area="${area}"] img`).getAttribute("src");
  assert.equal(picture("kitchen"), "/api/image/serve/kitchen/512x512");
  for (const area of rooms.slice(1)) assert.equal(picture(area), null, area);
  assert.ok(!page.needed().includes("lock.front_door"), "no kept picture reads an entity into its address");
  const dot = (id) => page.$(`[data-entity="${id}"] .dot`).style.getPropertyValue("--dot");
  assert.equal(dot("scene.evening"), tone);
  assert.equal(dot("scene.night"), "");
});

test("a room finds its area by id, name or alias, however these are spelled, and areas that cannot be read are read again later", async (t) => {
  const page = await board(t,
    [`<div class="room" data-area="kuche"><div class="picture"><img alt=""></div></div>
      <div class="room" data-area="lounge living_room"><div class="picture"><img alt=""></div></div>
      <div class="room" data-area="salle_de_bain"><div class="picture"><img alt=""></div></div>`],
  );
  const reads = () => page.sent.filter((message) => message.t === "read" && message.what === "areas");
  native(page, { t: "result", id: reads()[0].id, ok: false, error: "offline", code: "read" });
  await page.tick(20);
  assert.equal(reads().length, 1);
  await page.tick(61000, 1000);
  assert.equal(reads().length, 2, "after its wait");
  native(page, { t: "result", id: reads()[1].id, ok: true, response: [
    { area_id: "area_1", name: "Küche", aliases: [], picture: "/api/image/serve/k/original" },
    { area_id: "living_room", name: "Wohnzimmer", aliases: [], picture: "/api/image/serve/w/512x512" },
    { area_id: "area_3", name: "Bath", aliases: ["Salle de bain"], picture: "/api/image/serve/b/512x512" },
  ] });
  await page.tick(20);
  const picture = (area) => page.$(`[data-area="${area}"] img`).getAttribute("src");
  assert.equal(picture("kuche"), "/api/image/serve/k/512x512", "by name, without its marks, in the size the page shows");
  assert.equal(picture("lounge living_room"), "/api/image/serve/w/512x512", "by id, the first word that is known");
  assert.equal(picture("salle_de_bain"), "/api/image/serve/b/512x512", "by alias");
  assert.equal(JSON.parse(page.window.localStorage.getItem("malu.rooms")).kuche, "/api/image/serve/k/512x512", "kept for the next start");
});

test("a scene's dot takes the colors of its lights from its settings, asked once a session", async (t) => {
  const page = await board(t,
    [`<div class="scenes"><button class="scene" data-entity="scene.evening"><span class="dot"></span><span class="label">Evening</span></button></div>`],
    { states: { "scene.evening": entity("scene.evening", "2026-12-14T18:00:00+00:00") } },
  );
  const asks = () => page.sent.filter((message) => message.t === "read" && message.what === "scene");
  assert.deepEqual(asks().map((ask) => ask.scene), ["scene.evening"]);
  native(page, { t: "result", id: asks()[0].id, ok: true, response: {
    "light.a": { state: "on", rgb_color: [255, 0, 0], brightness: 255 },
    "light.b": { state: "off" },
  } });
  await page.tick(20);
  assert.match(page.$(".dot").style.getPropertyValue("--dot"), /^linear-gradient\(135deg, rgb\(\d+ \d+ \d+\), rgb\(\d+ \d+ \d+\)\)$/);
  assert.equal(page.window.sessionStorage.getItem("malu.scenes.scene.evening"), "1");
  page.push({ changed: { "scene.evening": entity("scene.evening", "2026-12-15T09:00:00+00:00") } });
  await page.tick(20);
  assert.equal(asks().length, 1, "once a session");
});
