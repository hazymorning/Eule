import { test } from "node:test";
import assert from "node:assert/strict";
import { light, plain, scriptPart, style } from "./page.mjs";
import { NOW, board } from "./parts.mjs";

const entity = (id, state, attributes = {}) => ({ entity_id: id, state, attributes });
const lamp = (id, brightness) => entity(id, brightness ? "on" : "off", { brightness: brightness ?? null, friendly_name: id });
const INFO = `<a href="#home" data-view-link="home">Home</a>
  <section class="info" data-view="info"><a href="#info" data-view-link="info" hidden></a>
    <header class="greeting"><p class="info-where"></p><h1 class="info-name"></h1></header><div class="info-body"></div>
  </section>`;
const calls = (page) => page.calls().map(({ action, data, target }) => [action, data, target?.entity_id]);

test("the parts of the Malu script work in either order: a part that comes before the core waits for it", async (t) => {
  const day = new Intl.DateTimeFormat("en", { weekday: "long", day: "numeric", month: "long" }).format(NOW);
  for (const order of [["script-core.js", "script-views.js"], ["script-views.js", "script-core.js"]]) {
    const page = await board(t,
      [`<header class="greeting"><p data-today="calendar.none"></p></header>
        <div class="grid"><button class="tile" id="lamp" data-entity="light.desk"><span class="status"><span data-show="light.desk light"></span></span></button></div>`],
      { parts: order.map(scriptPart), states: { "light.desk": lamp("light.desk", 255) } },
    );
    assert.equal(page.$("#lamp .status").textContent, "100 %", `the core draws the values, ${order.join(" then ")}`);
    assert.equal(page.$("[data-today]").textContent, day, `the views write the day, ${order.join(" then ")}`);
    assert.deepEqual(page.errors(), []);
  }
});

test("a change from Home Assistant draws again what shows that entity, and what was never drawn", async (t) => {
  const page = await board(t,
    [`<div class="grid">
      <button class="tile" data-entity="light.desk"><span class="status" id="desk"><span data-show="light.desk light"></span></span></button>
      <button class="tile" data-entity="light.hall"><span class="status" id="hall"><span data-show="light.hall light"></span></span></button>
      <p id="lit" data-count="light.desk light.hall"></p>
    </div>`],
    { states: { "light.desk": lamp("light.desk", 255), "light.hall": lamp("light.hall") } },
  );
  assert.equal(page.$("#desk").textContent, "100 %");
  assert.equal(page.$("#hall").textContent, "Off");
  assert.equal(page.$("#lit").textContent, "1 on");
  page.$("#hall span").textContent = "untouched";
  page.push({ changed: { "light.desk": lamp("light.desk", 128) } });
  await page.tick(20);
  assert.equal(page.$("#desk").textContent, "50 %", "the changed entity's value is drawn again");
  assert.equal(page.$("#hall").textContent, "untouched", "another entity's value is left alone");
  page.push({ changed: { "light.hall": lamp("light.hall", 255) } });
  await page.tick(20);
  assert.equal(page.$("#hall").textContent, "100 %");
  assert.equal(page.$("#lit").textContent, "2 on", "a count is drawn again when an entity it counts changes");
  page.$(".grid").insertAdjacentHTML("beforeend", `<span id="late" data-show="light.desk light"></span>`);
  page.push({ changed: { "light.hall": lamp("light.hall") } });
  await page.tick(20);
  assert.equal(page.$("#late").textContent, "50 %");
});

test("entities joined by commas show as one number, their mean or with low or high their lowest or highest; one without a number does not count", async (t) => {
  const sensor = (id, state) => entity(id, state, { unit_of_measurement: "°C" });
  const list = "sensor.a,sensor.b,sensor.c";
  const page = await board(t,
    [`<p><span id="mean" data-show="${list} temp"></span><span id="low" data-show="${list} temp low"></span>
      <span id="high" data-show="${list} temp high"></span><span id="none" data-show="sensor.c,sensor.d state"></span></p>`],
    { states: { "sensor.a": sensor("sensor.a", "20"), "sensor.b": sensor("sensor.b", "23"), "sensor.c": sensor("sensor.c", "unavailable"),
      "sensor.d": sensor("sensor.d", "unknown") } },
  );
  const shown = () => ["mean", "low", "high", "none"].map((id) => page.$(`#${id}`).textContent);
  assert.deepEqual(shown(), ["21.5°", "20°", "23°", "Unavailable"]);
  page.push({ changed: { "sensor.c": sensor("sensor.c", "26") } });
  await page.tick(20);
  assert.deepEqual(shown(), ["23°", "20°", "26°", "26"], "a change of any of them draws it again");
});

test("values and counts in a view that does not show wait for it, and show what holds once it does", async (t) => {
  const page = await board(t,
    [`<a href="#home" data-view-link="home">Home</a><a href="#hall" data-view-link="hall">Hall</a>
      <p id="here" data-view="home"><span data-show="light.hall light"></span></p>`,
    `<div data-view="hall"><p id="there"><span data-show="light.hall light"></span></p><p id="lit" data-count="light.hall"></p></div>`],
    { states: { "light.hall": lamp("light.hall", 255) } },
  );
  assert.ok(page.$("#there"), "the hall's module came on idle time");
  assert.deepEqual([page.$("#there").textContent, page.$("#lit").textContent], ["", ""], "nothing is drawn while its view does not show");
  page.push({ changed: { "light.hall": lamp("light.hall", 128) } });
  await page.tick(20);
  assert.equal(page.$("#here").textContent, "50 %");
  assert.deepEqual([page.$("#there").textContent, page.$("#lit").textContent], ["", ""]);
  page.window.location.hash = "#hall";
  await page.tick(40);
  assert.deepEqual([page.$("#there").textContent, page.$("#lit").textContent], ["50 %", "1 on"]);
});

test("what says how long ago something was moves on with the clock, while other values wait for their entity", async (t) => {
  const page = await board(t,
    [`<p id="ago"><span data-show="sensor.door_opened ago"></span></p><p id="desk"><span data-show="light.desk light"></span></p>`],
    { states: { "sensor.door_opened": entity("sensor.door_opened", new Date(NOW - 10 * 6e4).toISOString()), "light.desk": lamp("light.desk", 255) } },
  );
  assert.equal(page.$("#ago").textContent, "10 min ago");
  page.$("#desk span").textContent = "untouched";
  await page.tick(5 * 6e4, 1000);
  assert.equal(page.$("#ago").textContent, "15 min ago");
  assert.equal(page.$("#desk span").textContent, "untouched");
});

test("a format of a part moves on with the clock once the part names it among the TIMED ones", async (t) => {
  const part = `(window.maluStyle ??= []).push(({ FORMATS, TIMED, moment }) => {
    FORMATS.minutes = (entity, value) => \`\${Math.round((Date.now() - moment(value)) / 6e4)} min\`;
    FORMATS.frozen = FORMATS.minutes;
    TIMED.add("minutes");
  });`;
  const page = await board(t,
    [`<p id="timed"><span data-show="sensor.door_opened minutes"></span></p><p id="still"><span data-show="sensor.door_opened frozen"></span></p>`],
    { parts: [style, part], states: { "sensor.door_opened": entity("sensor.door_opened", new Date(NOW - 10 * 6e4).toISOString()) } },
  );
  assert.equal(page.$("#timed").textContent, "10 min");
  assert.equal(page.$("#still").textContent, "10 min");
  await page.tick(5 * 6e4, 1000);
  assert.equal(page.$("#timed").textContent, "15 min", "the format it named moves on");
  assert.equal(page.$("#still").textContent, "10 min", "another waits for its entity");
  assert.deepEqual(page.errors(), []);
});

test("a robot's status shows how far it got while it cleans or pauses, else its battery, from the sensors its card lists", async (t) => {
  const rover = (state) => entity("vacuum.rover", state, { friendly_name: "Rover", battery_level: 90 });
  const share = (id, value, more = {}) => entity(id, String(value), { unit_of_measurement: "%", ...more });
  const battery = (value) => share("sensor.rover_battery", value, { device_class: "battery" });
  const card = (id, info) => `<button class="tile life" id="${id}" data-entity="vacuum.rover" ${info}><span class="text">
    <span class="name">Rover</span><span class="status"><span data-show="vacuum.rover vacuum"></span></span></span></button>`;
  const page = await board(t,
    [`<div class="grid">${card("listed", `data-info="sensor.rover_battery sensor.rover_done image.rover_map"`)}
      ${card("battery", `data-info="sensor.rover_battery"`)}${card("bare", "data-info")}</div>`],
    { states: { "vacuum.rover": rover("docked"), "sensor.rover_battery": battery(100), "sensor.rover_done": share("sensor.rover_done", 0) } },
  );
  const shown = () => ["listed", "battery", "bare"].map((id) => page.$(`#${id} .status`).textContent);
  assert.deepEqual(shown(), ["Docked", "Docked", "Docked"], "at its dock, its state alone");

  page.push({ changed: { "vacuum.rover": rover("cleaning"), "sensor.rover_done": share("sensor.rover_done", 40) } });
  await page.tick(20);
  assert.deepEqual(shown(), ["Cleaning · 40 %", "Cleaning · 100 %", "Cleaning · 90 %"],
    "a card that lists no progress shows the battery, one that lists nothing the robot's own");
  page.push({ changed: { "sensor.rover_done": share("sensor.rover_done", 55), "sensor.rover_battery": battery(80) } });
  await page.tick(20);
  assert.deepEqual(shown(), ["Cleaning · 55 %", "Cleaning · 80 %", "Cleaning · 90 %"], "a sensor its card lists draws it again");
  page.push({ changed: { "vacuum.rover": rover("paused") } });
  await page.tick(20);
  assert.equal(page.$("#listed .status").textContent, "Paused · 55 %");
  page.push({ changed: { "vacuum.rover": rover("returning") } });
  await page.tick(20);
  assert.deepEqual(shown(), ["Returning · 80 %", "Returning · 80 %", "Returning · 90 %"], "on its way home, its battery");
  assert.deepEqual(page.errors(), []);
});

test("a step of a part that fails is reported to the app, and the other steps of the pass still draw", async (t) => {
  const broken = `(window.maluStyle ??= []).push((style) => style.step(() => { throw new Error("broken step"); }, "views"));`;
  const page = await board(t,
    [`<div class="grid"><div class="tile" id="desk" data-entity="light.desk" data-drag="light"><span class="fill"></span>
      <span class="status"><span data-show="light.desk light"></span></span></div></div>`],
    { parts: [style, broken], states: { "light.desk": lamp("light.desk", 128) } },
  );
  const failures = () => page.errors().map((error) => error.message);
  assert.ok(failures().length > 0 && failures().every((message) => message === "broken step"), failures().join());
  const before = failures().length;
  page.push({ changed: { "light.desk": lamp("light.desk", 255) } });
  await page.tick(20);
  assert.equal(page.$("#desk .status").textContent, "100 %", "the values before it");
  assert.equal(page.$("#desk .fill").style.getPropertyValue("--level"), "255", "and the levels after it");
  assert.equal(failures().length, before + 1, "it fails again in the next pass, and says so again");
});

test("a slider says its status as it shows it, braces and all, after each change, and reads no entity they name", async (t) => {
  const tv = (title) => entity("media_player.tv", "playing", { volume_level: 0.3, media_artist: "Band {", media_title: title });
  const page = await board(t,
    [`<div class="grid">
      <div class="tile meter media" id="joined" role="slider" data-entity="media_player.tv" data-drag="volume">
        <span class="fill" style="--level: {{ media_player.tv.volume_level }}; --max: 1"></span><span class="text"><span class="name">TV</span>
        <span class="status"><span>{{ media_player.tv.media_artist }}</span><span>{{ media_player.tv.media_title }}</span></span></span></div>
      <div class="tile meter media" id="own" role="slider" data-entity="media_player.tv" data-drag="volume">
        <span class="fill" style="--level: {{ media_player.tv.volume_level }}; --max: 1"></span><span class="text"><span class="name">TV</span>
        <span class="status">Now {<!-- between -->{{ media_player.tv.media_title }}</span></span></div>
    </div>`],
    { states: { "media_player.tv": tv("{ lock.door }}"), "lock.door": entity("lock.door", "unlocked") } },
  );
  for (const id of ["#joined", "#own"]) {
    const spoken = page.$(id).getAttribute("aria-valuetext");
    assert.equal(spoken, page.$(`${id} .status`).textContent, id);
    assert.match(spoken, /\{\{ lock\.door \}\}/, id);
  }
  assert.ok(!page.needed().includes("lock.door"), "no other entity is read");
  page.push({ changed: { "media_player.tv": tv("Song") } });
  await page.tick(40);
  assert.equal(page.$("#own").getAttribute("aria-valuetext"), "Now {Song", "it follows what the slider shows");
});

test("minus and plus beside a volume step it by a percent at once and bring back a muted speaker; at an end they refuse", async (t) => {
  const speaker = (id, volume, muted = false) => entity(id, "playing", { volume_level: volume, is_volume_muted: muted });
  const row = (id) => `<div class="level-row">
      <button class="step-key" data-step="${id} -1" aria-label="Quieter"></button>
      <div class="tile meter media wide" data-entity="${id}" data-drag="volume" role="slider">
        <span class="fill" style="--level: {{ ${id}.volume_level }}; --max: 1"></span>
        <span class="text"><span class="name">Volume</span><span class="status"><span data-show="${id} volume"></span></span></span></div>
      <button class="step-key" data-step="${id} 1" aria-label="Louder"></button></div>`;
  const page = await board(t, [`<div class="grid">${["media_player.tv", "media_player.den", "media_player.hall"].map(row).join("")}</div>`], {
    states: {
      "media_player.tv": speaker("media_player.tv", 0.3, true),
      "media_player.den": speaker("media_player.den", 1),
      "media_player.hall": speaker("media_player.hall", 0),
    },
  });
  const key = (id, direction) => page.$(`[data-step="${id} ${direction}"]`);
  const status = (id) => page.$(`[data-entity="${id}"] .status`).textContent;

  key("media_player.tv", 1).click();
  assert.deepEqual(calls(page), [
    ["media_player.volume_mute", { is_volume_muted: false }, "media_player.tv"],
    ["media_player.volume_set", { volume_level: 0.31 }, "media_player.tv"],
  ], "plus brings the sound back and steps up");
  assert.equal(status("media_player.tv"), "31 %", "the new level shows at once");

  page.push({ changed: { "media_player.tv": speaker("media_player.tv", 0.31) } });
  await page.tick(20);
  key("media_player.tv", 1).click();
  key("media_player.tv", 1).click();
  key("media_player.tv", -1).click();
  assert.deepEqual(calls(page).slice(2).map(([, data]) => data.volume_level), [0.32, 0.33, 0.32], "quick taps add up");
  assert.equal(status("media_player.tv"), "32 %");

  key("media_player.den", 1).click();
  key("media_player.hall", -1).click();
  assert.equal(calls(page).length, 5, "at an end a tap sends nothing");
  assert.equal(key("media_player.den", 1).getAttribute("data-error"), "failed", "the key shakes instead");
  assert.equal(key("media_player.hall", -1).getAttribute("data-error"), "failed");
});

test("minus and plus without an entity step the slider beside them, as its entity's level or as its part sets it", async (t) => {
  const own = `(window.maluStyle ??= []).push((style) => style.dragAs("all", { set: (share, slider, last) => (window.set ??= []).push([share, last]) }));`;
  const speaker = (level) => entity("media_player.tv", "on", { volume_level: level, is_volume_muted: false, supported_features: 4 });
  const page = await board(t,
    [`<div class="level" id="tv"><button class="round key" data-step="-1"></button>
        <div class="tile meter media wide" data-entity="media_player.tv" data-drag="volume" role="slider"><span class="fill"></span>
          <span class="text"><span class="name">TV</span><span class="status"><span data-show="media_player.tv volume"></span></span></span></div>
        <button class="round key" data-step="1"></button></div>
      <div class="level" id="all"><button class="round key" data-step="-1"></button>
        <div class="tile meter media wide" data-drag="all" role="slider"><span class="fill" style="--level: 0.5; --max: 1"></span>
          <span class="text"><span class="name">All</span><span class="status"></span></span></div>
        <button class="round key" data-step="1"></button></div>
      <div class="level" id="none"><div class="tile meter" data-drag="nothing"><span class="fill"></span></div>
        <button class="round key" data-step="1"></button></div>`],
    { parts: [style, own], states: { "media_player.tv": speaker(0.3) } },
  );
  const key = (row, direction) => page.$(`#${row} [data-step="${direction}"]`);
  key("tv", 1).click();
  key("tv", 1).click();
  assert.deepEqual(calls(page), [
    ["media_player.volume_set", { volume_level: 0.31 }, "media_player.tv"],
    ["media_player.volume_set", { volume_level: 0.32 }, "media_player.tv"],
  ], "the entity of the slider beside them, and quick taps add up");
  assert.equal(page.$("#tv .status").textContent, "32 %", "the new level shows at once");

  key("all", -1).click();
  await page.tick(20);
  assert.deepEqual(plain(page.window.set), [[0.49, true]], "a slider without an entity steps as its part sets it");
  assert.equal(page.$("#all .status").textContent, "49 %");
  assert.equal(calls(page).length, 2, "and nothing goes to Home Assistant on its own");

  key("none", 1).click();
  assert.equal(key("none", 1).getAttribute("data-error"), "failed", "a slider that nothing sets shakes its key instead");
  assert.deepEqual(page.errors(), []);
});

test("a tile asks first on the start page and among the favorites before anything it does, elsewhere before it starts something", async (t) => {
  const page = await board(t, [`<a href="#home" data-view-link="home">Home</a><a href="#lights" data-view-link="lights">Lights</a>
    <div class="grid">
      <button class="tile media" id="watch" data-entity="script.watch" data-action="script.turn_on"><svg class="icon"><use href="#tv"/></svg>
        <span class="text"><span class="name">Watch TV</span><span class="status">Live</span></span></button>
      <button class="tile lamp" id="lamp" data-entity="light.kitchen" data-action="light.toggle">
        <span class="text"><span class="name">Kitchen</span><span class="status"></span></span></button>
      <button class="tile life" id="pc" data-entity="switch.pc" data-action="script.pc_on_off">
        <span class="text"><span class="name">PC</span><span class="status"></span></span></button>
    </div>
    <div class="grid" data-favorites="switch.printer"><button class="tile life" id="printer" data-entity="switch.printer" data-action="switch.toggle">
      <span class="text"><span class="name">Printer</span><span class="status"></span></span></button></div>
    <div class="sheet" popover><button class="tile" id="inside" data-entity="script.watch" data-action="script.turn_on">
      <span class="text"><span class="name">Watch TV</span></span></button></div>`], {
    states: {
      "script.watch": entity("script.watch", "off", { friendly_name: "Watch" }),
      "light.kitchen": light("off", null),
      "switch.pc": entity("switch.pc", "on", { friendly_name: "PC" }),
      "switch.printer": entity("switch.printer", "on", { friendly_name: "Printer" }),
    },
  });
  const actions = () => page.calls().map((call) => `${call.action} ${call.target.entity_id}`);

  page.$("#watch").click();
  const sheet = page.$("#malu-ask");
  assert.deepEqual(actions(), [], "a tap only asks");
  assert.ok(sheet.matches(":popover-open"), "in a popover");
  assert.equal(sheet.querySelector(".name").textContent, "Watch TV");
  assert.equal(sheet.querySelector(".status").textContent, "Live");
  assert.equal(sheet.querySelector(".sign use").getAttribute("href"), "#tv", "with the tile's own icon");
  assert.equal(sheet.querySelector(".sign").className, "sign media", "gray, as the tile shows what is off");
  assert.equal(sheet.querySelector(".yes").textContent, "Start");
  assert.equal(sheet.querySelector(".yes").className, "answer yes", "muted, as the tile is off");
  sheet.querySelector(".yes").click();
  assert.deepEqual(actions(), [], "a second tap right away answers nothing");
  await page.tick(420);
  sheet.querySelector('[data-answer="no"]').click();
  assert.deepEqual(actions(), [], "no starts nothing");
  assert.ok(!sheet.matches(":popover-open"), "and closes the sheet");

  page.$("#watch").click();
  await page.tick(420);
  sheet.querySelector(".yes").click();
  assert.deepEqual(actions(), ["script.turn_on script.watch"], "yes starts it");
  assert.ok(!sheet.matches(":popover-open"));

  page.$("#lamp").click();
  assert.equal(sheet.querySelector(".yes").textContent, "Turn on");
  page.push({ changed: { "light.kitchen": light("on", 200) } });
  await page.tick(20);
  assert.equal(sheet.querySelector(".yes").textContent, "Turn off", "while it is open, the sheet says what a tap does now");
  assert.equal(sheet.querySelector(".sign").className, "sign lamp on");
  sheet.hidePopover();
  await page.tick(20);
  await page.tick(420);
  sheet.querySelector(".yes").click();
  assert.deepEqual(actions(), ["script.turn_on script.watch"], "a sheet closed another way answers nothing");
  page.push({ changed: { "light.kitchen": light("off", null) } });
  await page.tick(20);

  const answer = async (tile) => {
    page.$(tile).click();
    const said = sheet.querySelector(".yes").textContent;
    await page.tick(420);
    sheet.querySelector(".yes").click();
    return said;
  };
  assert.equal(await answer("#lamp"), "Turn on", "on the start page, a switch asks too, and says what it will do");
  assert.equal(sheet.querySelector(".sign").className, "sign lamp");
  assert.equal(await answer("#pc"), "Turn off", "a script on the tile of another device switches that device");
  assert.equal(sheet.querySelector(".sign").className, "sign life on", "lit in the tile's tint, as the tile shows what is on");
  assert.equal(sheet.querySelector(".yes").className, "answer yes on", "filled with the ink, as the tile is on");
  assert.deepEqual(actions().slice(1), ["light.toggle light.kitchen", "script.pc_on_off switch.pc"]);

  page.window.location.hash = "#lights";
  await page.tick(20);
  page.$("#lamp").click();
  assert.deepEqual(actions().slice(3), ["light.toggle light.kitchen"], "away from the start page, a switch acts at once");
  assert.equal(await answer("#printer"), "Turn off", "among the favorites, it asks wherever they show");
  page.$("#inside").click();
  assert.deepEqual(actions().slice(4), ["switch.toggle switch.printer", "script.turn_on script.watch"],
    "a start in a sheet opened on purpose acts at once");
  assert.deepEqual(page.errors(), []);
});

test("with ASK.everywhere on, a tile that switches through a script on the page asks too, data-yes names the yes key, and yes taps the tile again", async (t) => {
  const tile = (id, more) => `<button class="tile life" id="${id}"${more}><span class="text"><span class="name">${id}</span><span class="status"></span></span></button>`;
  const page = await board(t, [`<a href="#hall" data-view-link="hall">Hall</a><div data-view="hall"><div class="grid">
      ${tile("swing", ' data-oscillate="fan.hall" aria-pressed="false"')}
      ${tile("home", ` data-entity="vacuum.robot" data-action="script.turn_on" data-params='{"entity_id": "script.robot"}' data-yes="Send home"`)}
      ${tile("dock", ' data-entity="vacuum.robot" data-action="vacuum.return_to_base"')}
      ${tile("party", ' aria-pressed="true" aria-disabled="true"')}
    </div></div>`], {
    states: {
      "fan.hall": entity("fan.hall", "on", { friendly_name: "Hall", oscillating: false }),
      "vacuum.robot": entity("vacuum.robot", "cleaning", { friendly_name: "Robot" }),
      "script.robot": entity("script.robot", "off"),
    },
  });
  page.window.eval("(window.maluStyle ??= []).push(({ ASK }) => { ASK.everywhere = true; });");
  page.window.location.hash = "#hall";
  await page.tick(20);
  const actions = () => page.calls().map((call) => call.action);
  const ask = () => page.$("#malu-ask");
  const asked = async (id) => {
    page.$(`#${id}`).click();
    await page.tick(20);
    return ask()?.matches(":popover-open") ? ask().querySelector(".yes").textContent : "";
  };
  const answer = async (key) => {
    await page.tick(420);
    ask().querySelector(`[data-answer="${key}"]`).click();
    await page.tick(20);
  };

  assert.equal(await asked("swing"), "Turn on", "a tile that switches without data-action asks, as its pressed state says");
  await answer("no");
  assert.deepEqual(actions(), [], "its script waits for the answer");
  await asked("swing");
  await answer("yes");
  assert.deepEqual(actions(), ["fan.oscillate"], "yes taps the tile again, and its script acts");
  assert.equal(await asked("home"), "Send home", "a tile names its yes key where its action does not tell");
  await answer("yes");
  assert.equal(await asked("dock"), "Dock", "a robot sent to its dock asks too");
  await answer("yes");
  assert.deepEqual(actions().slice(1), ["script.turn_on", "vacuum.return_to_base"]);
  assert.equal(await asked("party"), "", "a tile that waits asks nothing");
  assert.deepEqual(page.errors(), []);
});

test("with ASK.everywhere on, a tile that switches or starts something asks in a view, a more-info view and a sheet, which stays open; a command acts", async (t) => {
  const tile = (id, entity, action, more = "") => `<button class="tile life" id="${id}"${entity ? ` data-entity="${entity}"` : ""} data-action="${action}"${more}>
    <span class="text"><span class="name">${id}</span><span class="status"></span></span></button>`;
  const page = await board(t, [INFO, `<a href="#hall" data-view-link="hall">Hall</a>
    <div data-view="hall"><div class="grid">
      ${tile("motion", "input_boolean.motion", "input_boolean.toggle")}
      ${tile("night", "automation.night", "automation.toggle")}
      ${tile("left", "", "remote.send_command", ` data-params='{"entity_id": "remote.tv", "command": "DPAD_LEFT"}'`)}
      ${tile("louder", "media_player.tv", "media_player.volume_up")}
      ${tile("calm", "input_select.mode", "input_select.select_option", ` data-params='{"option": "Calm"}'`)}
      ${tile("warm", "climate.hall", "climate.set_temperature", ` data-params='{"temperature": 21}'`)}
    </div>
    <button id="open" popovertarget="more">More</button>
    <div class="sheet" id="more" popover><div class="grid">
      ${tile("inner", "input_boolean.motion", "input_boolean.toggle")}
      ${tile("inner-left", "", "remote.send_command", ` data-params='{"entity_id": "remote.tv", "command": "DPAD_LEFT"}'`)}
    </div></div></div>`], {
    states: {
      "input_boolean.motion": entity("input_boolean.motion", "on", { friendly_name: "Motion" }),
      "automation.night": entity("automation.night", "off", { friendly_name: "Night" }),
      "remote.tv": entity("remote.tv", "on"),
      "media_player.tv": entity("media_player.tv", "on"),
      "input_select.mode": entity("input_select.mode", "Bright", { options: ["Bright", "Calm"] }),
      "climate.hall": entity("climate.hall", "heat", { temperature: 20 }),
    },
  });
  const actions = () => page.calls().map((call) => call.action);
  const asks = () => Boolean(page.$("#malu-ask")?.matches(":popover-open"));
  const tap = async (id) => {
    page.$(`#${id}`).click();
    await page.tick(20);
    return asks();
  };
  const yes = async () => {
    await page.tick(420);
    page.$("#malu-ask .yes").click();
    await page.tick(20);
  };
  page.window.location.hash = "#hall";
  await page.tick(20);
  for (const id of ["motion", "night", "left"]) assert.equal(await tap(id), false, `${id} acts at once while the setting is off`);
  page.$("#open").click();
  assert.equal(await tap("inner"), false, "also in a sheet");
  page.$("#more").hidePopover();
  assert.deepEqual(actions(), ["input_boolean.toggle", "automation.toggle", "remote.send_command", "input_boolean.toggle"]);

  page.window.eval("(window.maluStyle ??= []).push(({ ASK }) => { ASK.everywhere = true; });");
  await page.tick(20);
  assert.equal(await tap("motion"), true, "a switch in a view asks");
  await yes();
  assert.equal(await tap("night"), true);
  await yes();
  assert.deepEqual(actions().slice(4), ["input_boolean.toggle", "automation.toggle"], "and acts once the answer is yes");
  for (const id of ["left", "louder", "calm", "warm"]) assert.equal(await tap(id), false, `${id} sends a command or sets a value and acts`);
  assert.deepEqual(actions().slice(6), ["remote.send_command", "media_player.volume_up", "input_select.select_option", "climate.set_temperature"]);

  const sheet = page.$("#more");
  page.$("#open").click();
  assert.equal(await tap("inner"), true, "a switch in a sheet asks");
  const ask = page.$("#malu-ask");
  assert.equal(ask.parentElement, sheet, "over the sheet, nested in it");
  assert.ok(sheet.matches(":popover-open"), "which stays open");
  for (const each of [ask, sheet]) Object.defineProperty(each, "offsetHeight", { value: 400 });
  page.touch("touchstart", ask.querySelector(".what"), 100, 100);
  page.touch("touchmove", ask.querySelector(".what"), 100, 140);
  assert.ok(ask.classList.contains("pulled") && !sheet.classList.contains("pulled"), "a pull on the question moves only the question");
  page.touch("touchend", ask.querySelector(".what"), 100, 140);
  await yes();
  assert.equal(actions().at(-1), "input_boolean.toggle");
  assert.ok(!asks() && sheet.matches(":popover-open"), "after the answer, the sheet is still open");
  assert.equal(await tap("inner-left"), false, "a D-pad key in a sheet acts");
  assert.equal(actions().at(-1), "remote.send_command");
  sheet.hidePopover();
  await page.tick(20);

  page.window.sessionStorage.setItem("malu.info", JSON.stringify({ from: "hall", ids: ["input_boolean.motion"] }));
  page.window.location.hash = "#info";
  await page.tick(40);
  page.$(".info .tile[data-action]").click();
  await page.tick(20);
  assert.ok(asks(), "a switch in a more-info view asks");
  assert.equal(ask.parentElement, page.document.body, "over the page");
  await yes();
  assert.equal(actions().at(-1), "input_boolean.toggle");
  assert.deepEqual(page.errors(), []);
});

test("a key in the menu bar keeps its name beside its count; one without a name of its own is named by what it holds", async (t) => {
  const page = await board(t,
    [`<nav class="menu-bar">
      <a href="#lights" id="named" aria-label="Lights"><span class="badge" data-count="light.a light.b"></span></a>
      <a href="#fans" id="plain"><span class="badge" data-count="fan.a"></span></a>
    </nav>`],
    { states: { "light.a": lamp("light.a", 100), "light.b": lamp("light.b"), "fan.a": entity("fan.a", "on") } },
  );
  assert.equal(page.$("#named").getAttribute("aria-label"), "Lights, 1 on");
  assert.equal(page.$("#named").dataset.label, "Lights", "the name to show under it");
  assert.equal(page.$("#plain").getAttribute("aria-label"), null);
  assert.equal(page.$("#plain").textContent, "1");
  page.push({ changed: { "light.a": lamp("light.a") } });
  await page.tick(20);
  assert.equal(page.$("#named").getAttribute("aria-label"), "Lights");
  assert.ok(!page.$("#named").classList.contains("on"));
});

test("a level tile's fill shows its entity's level as a share of the most it can be, also in a tile a script makes", async (t) => {
  const page = await board(t,
    [`<div class="grid">
      <div class="tile" id="lamp" data-entity="light.desk" data-drag="light"><span class="fill"></span></div>
      <div class="tile meter" id="volume" data-entity="media_player.tv" data-drag="volume"><span class="fill"></span></div>
      <div class="tile" id="fan" data-entity="fan.bed" data-drag="fan"><span class="fill"></span></div>
      <div class="tile" id="blind" data-entity="cover.blind" data-drag="cover"><span class="fill"></span></div>
      <div class="tile" id="own" data-drag="group"><span class="fill" style="--level: 0.5"></span></div>
    </div>`],
    {
      states: {
        "light.desk": entity("light.desk", "on", { brightness: 128 }),
        "media_player.tv": entity("media_player.tv", "playing", { volume_level: 0.35 }),
        "fan.bed": entity("fan.bed", "on", { percentage: 40 }),
        "cover.blind": entity("cover.blind", "open", { current_position: 70 }),
      },
    },
  );
  const level = (id) => ["--level", "--max"].map((name) => page.$(`#${id} > .fill`).style.getPropertyValue(name).trim());
  assert.deepEqual(["lamp", "volume", "fan", "blind"].map(level), [["128", "255"], ["0.35", "1"], ["40", "100"], ["70", "100"]]);
  assert.deepEqual(level("own"), ["0.5", ""], "a kind of another part keeps its own level");

  page.push({ changed: { "light.desk": entity("light.desk", "off", { brightness: null }) } });
  page.$(".grid").insertAdjacentHTML("beforeend", `<div class="tile" id="made" data-entity="media_player.tv" data-drag="volume"><span class="fill"></span></div>`);
  page.push({ changed: { "media_player.tv": entity("media_player.tv", "playing", { volume_level: 0.5 }) } });
  await page.tick(20);
  assert.deepEqual(level("lamp"), ["", "255"], "a light that is off has no level");
  assert.deepEqual(level("made"), ["0.5", "1"]);
  assert.deepEqual(level("volume"), ["0.5", "1"]);
});

// A blind's tile 200 pixels wide, filled half, under a finger at its middle; the level follows the finger from there. Home
// Assistant reports what a blind does as it moves, with no state expected ahead of it.
async function slider(t) {
  const blind = (position) => entity("cover.blind", "open", { current_position: position });
  const page = await board(t,
    [`<div class="grid"><div class="tile" id="blind" data-entity="cover.blind" data-drag="cover"><span class="fill"></span>
      <span class="text"><span class="name">Blind</span><span class="status"><span data-show="cover.blind cover"></span></span></span></div></div>`],
    { states: { "cover.blind": blind(50) } },
  );
  const tile = page.$("#blind");
  Object.defineProperty(tile, "offsetWidth", { value: 200 });
  Object.defineProperty(tile.querySelector(".fill"), "offsetWidth", { value: 100 });
  await page.tick(300);
  const sent = () => calls(page).map(([action, data]) => `${action} ${data.position}`);
  return { page, tile, sent, blind };
}

test("a drag sets a level from where it stood, shows it until a moment after the finger lifts, and swallows the click", async (t) => {
  const { page, tile, sent, blind } = await slider(t);
  let clicks = 0;
  tile.addEventListener("click", () => clicks++);
  page.finger("pointerdown", tile, 100);
  page.finger("pointermove", tile, 120);
  assert.ok(tile.classList.contains("sliding"));
  assert.equal(tile.style.getPropertyValue("--drag"), "0.6");
  assert.equal(tile.querySelector(".status").textContent, "60 %");
  page.finger("pointermove", tile, 140);
  page.finger("pointerup", tile, 150);
  tile.click();
  assert.deepEqual(sent(), ["cover.set_cover_position 60", "cover.set_cover_position 75"], "a quick move between sends nothing, the end is sent");
  assert.equal(clicks, 0, "the click that ends the drag presses nothing");

  page.push({ changed: { "cover.blind": blind(60) } });
  await page.tick(420);
  assert.equal(tile.querySelector(".status").textContent, "75 %", "while it settles, what Home Assistant reports on the way waits");
  tile.click();
  assert.equal(clicks, 1);
  await page.tick(1200);
  assert.ok(!tile.classList.contains("sliding"));
  assert.equal(tile.style.getPropertyValue("--drag"), "");
  assert.equal(tile.querySelector(".status").textContent, "Open · 60 %", "then the level is Home Assistant's again");
  page.push({ changed: { "cover.blind": blind(75) } });
  await page.tick(20);
  assert.equal(tile.querySelector(".status").textContent, "Open · 75 %");
});

test("a drag the system cancels sends the level where the finger was, and settles as one that ends", async (t) => {
  const { page, tile, sent } = await slider(t);
  page.finger("pointerdown", tile, 100);
  page.finger("pointermove", tile, 130);
  page.finger("pointermove", tile, 140);
  page.finger("pointercancel", tile, 140);
  assert.deepEqual(sent(), ["cover.set_cover_position 65", "cover.set_cover_position 70"]);
  assert.ok(!tile.classList.contains("sliding"));
  assert.equal(tile.style.getPropertyValue("--drag"), "0.7", "the level shows until it settles");
  page.finger("pointermove", tile, 180);
  assert.equal(sent().length, 2, "a finger that moves on drags nothing");
  await page.tick(1600);
  assert.equal(tile.style.getPropertyValue("--drag"), "");
  assert.equal(tile.querySelector(".status").textContent, "Open · 50 %");
});

test("a long press opens a card's more-info view with a tick, and the click as the finger lifts presses nothing", async (t) => {
  const page = await board(t,
    [INFO, `<div class="grid"><button id="card" class="tile lamp" data-entity="light.desk" data-action="light.toggle">
      <span class="text"><span class="name">Desk</span><span class="status"></span></span></button></div>`],
    { states: { "light.desk": lamp("light.desk", 128) } },
  );
  page.finger("pointerdown", page.$("#card"), 100);
  await page.tick(500);
  assert.deepEqual(page.sent.filter((message) => message.t === "tap").length, 1, "the haptic tick of the app");
  page.finger("pointerup", page.$("#card"), 100);
  page.$("#card").click();
  await page.tick(20);
  assert.equal(page.$("#malu-ask"), null, "no question");
  assert.deepEqual(page.calls(), []);
  assert.equal(page.document.documentElement.dataset.view, "info");
  assert.equal(page.$(".info-name").textContent, "Desk");
});

test("a sheet follows a finger that pulls it down and closes when let go far enough, else springs back", async (t) => {
  const page = await board(t,
    [`<button id="open" popovertarget="sheet">Open</button>
      <div class="sheet" id="sheet" popover><div class="grid"><button class="tile" id="row">Row</button>
        <div class="tile" id="level" role="slider" data-drag="volume"></div></div></div>`],
  );
  const sheet = page.$("#sheet");
  Object.defineProperty(sheet, "offsetHeight", { value: 400 });
  page.$("#open").click();
  assert.ok(sheet.matches(":popover-open"));

  page.touch("touchstart", page.$("#row"), 100, 100);
  page.touch("touchmove", page.$("#row"), 100, 130);
  assert.ok(sheet.classList.contains("pulled"));
  assert.equal(sheet.style.translate, "0px 22px", "past a little slack, it follows the finger");
  assert.equal(sheet.style.getPropertyValue("--pull"), "0.055");
  page.touch("touchend", page.$("#row"));
  assert.ok(sheet.matches(":popover-open"), "a short pull springs back");
  assert.ok(!sheet.classList.contains("pulled"));
  assert.equal(sheet.getAttribute("style"), "", "and leaves no style behind");

  page.touch("touchstart", page.$("#level"), 100, 100);
  page.touch("touchmove", page.$("#level"), 100, 300);
  assert.equal(sheet.style.translate, "", "a slider keeps its finger");
  page.touch("touchend", page.$("#level"));

  Object.defineProperty(sheet, "scrollTop", { value: 40, configurable: true });
  page.touch("touchstart", page.$("#row"), 100, 100);
  page.touch("touchmove", page.$("#row"), 100, 300);
  assert.equal(sheet.style.translate, "", "a sheet scrolled down scrolls first");
  page.touch("touchend", page.$("#row"));
  Object.defineProperty(sheet, "scrollTop", { value: 0 });

  page.touch("touchstart", page.$("#row"), 100, 100);
  page.touch("touchmove", page.$("#row"), 100, 150);
  await page.tick(16);
  page.touch("touchmove", page.$("#row"), 100, 300);
  page.touch("touchend", page.$("#row"));
  assert.ok(!sheet.matches(":popover-open"), "a long pull closes it");
  assert.equal(page.sent.filter((message) => message.t === "tap").length, 1, "with a tick");
});

test("a picture loads from Home Assistant or through the app, however its address is spelled", async (t) => {
  const person = (picture) => entity("person.ada", "home", { entity_picture: picture });
  const page = await board(t, [`<div class="face" data-person="person.ada"><img alt=""></div>`], {
    states: { "person.ada": person("/api/image/serve/ada/512x512"), "lock.door": entity("lock.door", "locked") },
  });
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
    ["/.//pictures.example/ada.png", null],
    ["/_malu/image?url=https://pictures.example/a.png?d={\t{lock.door}}", null],
  ]) {
    page.push({ changed: { "person.ada": person(picture) } });
    await page.tick(20);
    assert.equal(source(), expected, JSON.stringify(picture));
  }
  assert.ok(!page.needed().includes("lock.door"), "no picture reads another entity into its address");
});

test("a picture that fails to load is asked for again only after its wait", async (t) => {
  const person = (picture) => entity("person.ada", "home", { entity_picture: picture });
  const page = await board(t, [`<div class="face" data-person="person.ada"><img alt=""></div>`], {
    states: { "person.ada": person("/api/image/serve/ada/512x512") },
  });
  const image = page.$("[data-person] img");
  image.dispatchEvent(new page.window.Event("error"));
  assert.equal(image.getAttribute("src"), null);
  page.push({ changed: { "person.ada": entity("person.ada", "not_home", { entity_picture: "/api/image/serve/ada/512x512" }) } });
  await page.tick(20);
  assert.equal(image.getAttribute("src"), null, "within its wait, it stays away");
  assert.ok(page.$("[data-person]").classList.contains("away"), "while the rest is drawn");
  await page.tick(61000, 1000);
  assert.equal(image.getAttribute("src"), "/api/image/serve/ada/512x512", "after it, the next full pass asks again");
});

test("the first picture from the states the phone kept shows who is home, and a camera once the live states come", async (t) => {
  const camera = (token) => entity("camera.front_door", "idle", {
    friendly_name: "Front Door", access_token: token, entity_picture: token && `/api/camera_proxy/camera.front_door?token=${token}`,
  });
  const page = await board(t,
    [`<figure class="camera" data-entity="camera.front_door"><img data-camera="camera.front_door" alt=""></figure>` +
      `<div class="face" data-person="person.anna"><img alt=""></div><p id="where">{{ sensor.phone_geocoded_location }}` +
      `{{ sensor.phone_geocoded_location.thoroughfare }}</p>`],
    {
      states: {
        "camera.front_door": camera(null),
        "person.anna": entity("person.anna", "home", { friendly_name: "Anna", latitude: null, longitude: null, entity_picture: "/api/image/serve/anna/512x512" }),
        "sensor.phone_geocoded_location": entity("sensor.phone_geocoded_location", "", {
          friendly_name: "Phone Geocoded Location", location: null, thoroughfare: null, postal_code: null,
        }),
      },
    },
  );
  assert.equal(page.$("[data-camera]").getAttribute("src"), null);
  assert.equal(page.$("[data-person] img").getAttribute("src"), "/api/image/serve/anna/512x512");
  assert.ok(!page.$("[data-person]").classList.contains("away"));
  assert.equal(page.$("#where").textContent, "");
  assert.deepEqual(page.problems(), []);
  page.push({ changed: { "camera.front_door": camera("fresh") } });
  await page.tick(20);
  assert.match(page.$("[data-camera]").getAttribute("src"), /^\/api\/camera_proxy\/camera\.front_door\?token=fresh&t=\d+$/);
});

test("a key with data-match is on wherever it stands while its entity is as the match says, in any case, and says so", async (t) => {
  const fan = (percentage, oscillating) => entity("fan.desk", "on", { percentage, oscillating });
  const page = await board(t,
    [`<div class="grid">
        <button class="tile" id="bt" data-entity="media_player.tv" data-action="media_player.select_source" data-params='{"source": "Bluetooth"}'
          data-match='{"attribute": "source", "value": "bluetooth"}'><span class="text"><span class="name">Bluetooth</span></span></button>
        <button class="tile" id="swing" data-match='{"attribute": "oscillating", "value": true, "of": "fan.desk"}'>
          <span class="text"><span class="name">Swing</span></span></button>
        <button class="tile" id="gone" data-match='{"state": "on", "of": "switch.gone"}'><span class="text"><span class="name">Gone</span></span></button>
        <button class="tile" id="away" data-match='{"state": "on", "of": "switch.away"}'><span class="text"><span class="name">Away</span></span></button>
        <button class="tile" id="kettle" data-entity="switch.kettle" data-action="switch.toggle" data-match='{"attribute": "mode", "value": "boil"}'>
          <span class="text"><span class="name">Boil</span></span></button>
        <div class="tile" id="shown" data-match='{"state": "docked", "of": "vacuum.rover"}'><span class="text"><span class="name">Rover</span></span></div>
      </div>
      <div class="chips">
        <button class="chip" id="docked" data-entity="vacuum.rover" data-action="vacuum.return_to_base" data-match='{"state": "Docked"}'>
          <span class="label">Home</span></button>
        <button class="chip" id="half" data-entity="fan.desk" data-match='{"attribute": "percentage", "value": 50, "near": 10}'>
          <span class="label">Half</span></button>
        <button class="chip" id="broken" data-entity="vacuum.rover" data-match='{"state": "docked"'><span class="label">Broken</span></button>
        <button class="chip" id="listed" data-entity="vacuum.rover" data-match='["docked"]'><span class="label">Listed</span></button>
      </div>`,
    `<div class="sheet" id="sheet" popover><div class="chips">
        <button class="chip" id="inside" data-entity="vacuum.rover" data-match='{"state": "docked"}'><span class="label">Home</span></button>
      </div></div>`],
    {
      states: {
        "media_player.tv": entity("media_player.tv", "on", { source: "Bluetooth" }),
        "vacuum.rover": entity("vacuum.rover", "docked"),
        "fan.desk": fan(55, true),
        "switch.away": entity("switch.away", "unavailable"),
        "switch.kettle": entity("switch.kettle", "on", { mode: "warm" }),
      },
      missing: ["switch.gone"],
    },
  );
  const pressed = (id) => page.$(`#${id}`).getAttribute("aria-pressed");
  const on = (id) => page.$(`#${id}`).classList.contains("on");
  assert.deepEqual(["bt", "docked", "half", "swing", "inside"].filter(on), ["bt", "docked", "half", "swing", "inside"],
    "a word matches in any case, a number near its value, and a key in a closed sheet as well");
  assert.ok(!on("broken") && !on("listed"), "a match that does not parse, or is no object, never holds");
  assert.equal(page.$("#swing").getAttribute("data-state"), null);
  assert.equal(page.$("#gone").getAttribute("data-state"), "missing", "an element without an entity of its own shows its other one missing");
  assert.equal(page.$("#away").getAttribute("data-state"), "unavailable");
  assert.equal(page.$("#bt").getAttribute("data-state"), "on", "an element with an entity keeps the state the runtime gives it");
  assert.deepEqual(["bt", "docked", "broken", "kettle", "shown"].map(pressed), ["true", "true", "false", "false", null],
    "a button says whether its match holds, a toggle by its match and not by its state; what is no key says nothing");

  page.push({ changed: {
    "vacuum.rover": entity("vacuum.rover", "cleaning"), "fan.desk": fan(80, false), "switch.away": entity("switch.away", "on"),
    "switch.kettle": entity("switch.kettle", "on", { mode: "boil" }),
  } });
  await page.tick(20);
  assert.deepEqual(["bt", "docked", "half", "swing", "inside", "away"].filter(on), ["bt", "away"], "they follow the states");
  assert.deepEqual(["bt", "docked", "kettle"].map(pressed), ["true", "false", "true"]);
  assert.equal(page.$("#away").getAttribute("data-state"), null);
  assert.deepEqual(page.errors(), []);
});

test("the keys of a choice stand one, two or three to a row as text chips do, the chosen one lit and pressed", async (t) => {
  const mode = (state, options) => entity("input_select.mode", state, { options });
  const page = await board(t,
    [`<div class="chips three" id="row" data-options="input_select.mode"></div>`],
    { states: { "input_select.mode": mode("Away", ["Home", "Away"]) } },
  );
  const row = page.$("#row");
  const keys = () => [...row.children].map((key) => [key.textContent, key.classList.contains("on"), key.getAttribute("aria-pressed")]);
  assert.deepEqual(keys(), [["Home", false, "false"], ["Away", true, "true"]]);
  assert.equal(row.className, "chips two", "two stand two to a row, whatever the markup said");
  page.push({ changed: { "input_select.mode": mode("Night", ["Home", "Away", "Night"]) } });
  await page.tick(20);
  assert.deepEqual(keys(), [["Home", false, "false"], ["Away", false, "false"], ["Night", true, "true"]]);
  assert.equal(row.className, "chips three");
  page.push({ changed: { "input_select.mode": mode("Home", ["Home"]) } });
  await page.tick(20);
  assert.equal(row.className, "chips one", "one alone takes the whole row");
  assert.deepEqual(page.errors(), []);
});

test("a part builds a chip with attributes of its own and marks it chosen as the core does", async (t) => {
  const own = `(window.maluStyle ??= []).push(({ chip, showChosen }) => {
    const row = document.querySelector("#row");
    row.innerHTML = chip({ label: "Kitchen", extra: { "data-room": "kitchen" } });
    showChosen(row.firstElementChild, true);
  });`;
  const page = await board(t, [`<div class="chips one" id="row"></div>`], { parts: [style, own] });
  const key = page.$("#row .chip");
  assert.equal(key.getAttribute("data-room"), "kitchen");
  assert.ok(key.classList.contains("on"));
  assert.equal(key.getAttribute("aria-pressed"), "true");
  assert.deepEqual(page.errors(), []);
});

test("a playing speaker's tile shows its cover, its twin's while the twin plays from its queue; sliders and source keys stay", async (t) => {
  const speaker = (id, state, picture, more = {}) => entity(id, state, {
    friendly_name: id, ...picture && { entity_picture: `/api/media_player_proxy/${id}?token=${picture}` }, ...more,
  });
  const page = await board(t,
    [`<div class="grid">
        <button class="tile media" id="hall" data-entity="media_player.hall" data-info><svg class="icon"><use href="#music"/></svg>
          <span class="text"><span class="name">Hall</span><span class="status"><span data-show="media_player.hall media"></span></span></span></button>
        <div class="tile meter media" id="level" data-entity="media_player.hall" data-drag="volume" role="slider"><span class="fill"></span>
          <span class="text"><span class="name">Volume</span><span class="status"></span></span></div>
        <button class="tile" id="bt" data-entity="media_player.hall" data-action="media_player.select_source" data-params='{"source": "Bluetooth"}'
          data-match='{"attribute": "source", "value": "Bluetooth"}'><span class="text"><span class="name">Bluetooth</span></span></button>
      </div>`,
    `<div class="sheet" id="speakers" popover><div class="grid">
        <button class="tile media" data-speaker="media_player.hall" data-twin="media_player.hall_ma"><span class="text"><span class="name">Hall</span></span></button>
      </div></div>`],
    { states: { "media_player.hall": speaker("media_player.hall", "playing", "a"), "media_player.hall_ma": speaker("media_player.hall_ma", "idle") } },
  );
  const tile = page.$("#hall");
  const art = () => tile.querySelector(":scope > .thumb img")?.getAttribute("src") ?? null;
  assert.equal(art(), "/api/media_player_proxy/media_player.hall?token=a", "small, in the place of its icon");
  assert.equal(tile.style.getPropertyValue("--cover"), 'url("https://malu.localhost/api/media_player_proxy/media_player.hall?token=a")', "and over the whole tile");
  assert.equal(page.$("#level .thumb"), null, "a slider stays as it is");
  assert.equal(page.$("#bt .thumb"), null, "and so does a source key");

  const status = () => tile.querySelector(".status").textContent;
  assert.equal(status(), "Playing");

  page.push({ changed: { "media_player.hall_ma": speaker("media_player.hall_ma", "playing", "b", { app_id: "music_assistant", media_title: "Holocene", media_artist: "Bon Iver" }) } });
  await page.tick(20);
  assert.equal(art(), "/api/media_player_proxy/media_player.hall_ma?token=b", "the twin's cover while it plays from its queue");
  assert.equal(status(), "Holocene · Bon Iver", "and its title, though only the twin changed");

  page.push({ changed: {
    "media_player.hall": speaker("media_player.hall", "paused", "a"), "media_player.hall_ma": speaker("media_player.hall_ma", "idle", "b"),
  } });
  await page.tick(20);
  assert.equal(art(), null, "nothing playing, no cover");
  assert.equal(tile.style.getPropertyValue("--cover"), "");
});

test("a picture a part names among STAND_INS, such as a logo sent where a title has no cover, counts as none", async (t) => {
  const stand = "(window.maluStyle ??= []).push(({ STAND_INS }) => STAND_INS.push(/[?&]cache=87e43ad50dd158ae(?:&|$)/));";
  const speaker = (cache) => entity("media_player.hall", "playing", {
    friendly_name: "Hall", media_title: "Song", entity_picture: `/api/media_player_proxy/media_player.hall?token=a&cache=${cache}`,
  });
  const page = await board(t,
    [`<div class="grid"><button class="tile media" id="hall" data-entity="media_player.hall" data-info><svg class="icon"><use href="#music"/></svg>
      <span class="text"><span class="name">Hall</span><span class="status"></span></span></button></div>`],
    { parts: [style, stand], states: { "media_player.hall": speaker("87e43ad50dd158ae") } },
  );
  const art = () => page.$("#hall > .thumb img")?.getAttribute("src") ?? null;
  assert.equal(art(), null, "the stand-in shows nothing");
  page.push({ changed: { "media_player.hall": speaker("5f1d0c2a9be47e31") } });
  await page.tick(20);
  assert.equal(art(), "/api/media_player_proxy/media_player.hall?token=a&cache=5f1d0c2a9be47e31", "a cover of its own shows");
});

test("an app a player reports by its package goes by its name: a known one as it calls itself, a part of Google TV by what it is", async (t) => {
  const box = (app) => entity("media_player.box", "playing", { friendly_name: "Box", app_name: app });
  const page = await board(t, [`<p id="box" data-show="media_player.box media"></p>`], { states: { "media_player.box": box("com.netflix.ninja") } });
  const said = async (app) => {
    page.push({ changed: { "media_player.box": box(app) } });
    await page.tick(20);
    return page.$("#box").textContent;
  };
  assert.equal(page.$("#box").textContent, "Playing · Netflix");
  assert.equal(await said("com.google.android.apps.tv.launcherx"), "Playing · Home screen");
  assert.equal(await said("com.google.android.gms:persistent"), "Playing · Google services", "a process after a colon counts as its app");
  assert.equal(await said("de.example.fancyplayer"), "Playing · Fancyplayer", "any other by the last word of its package that says something");
});

test("a group's leader reports group_role master, and a speaker's twin is what plays while it plays from its queue", async (t) => {
  const expose = "(window.maluStyle ??= []).push((style) => { window.core = style; });";
  const speaker = (id, state, more = {}) => entity(id, state, { friendly_name: id, ...more });
  const members = { group_members: ["media_player.den", "media_player.hall", "media_player.attic"] };
  const page = await board(t,
    [`<div class="sheet" id="speakers" popover><div class="grid">
        <button class="tile media" data-speaker="media_player.hall" data-twin="media_player.hall_ma"><span class="text"><span class="name">Hall</span></span></button>
        <button class="tile media" data-speaker="media_player.den"><span class="text"><span class="name">Den</span></span></button>
      </div></div>`],
    {
      parts: [style, expose],
      states: {
        "media_player.den": speaker("media_player.den", "playing", members),
        "media_player.hall": speaker("media_player.hall", "playing", { ...members, group_role: "Master" }),
        "media_player.hall_ma": speaker("media_player.hall_ma", "idle"),
      },
      missing: ["media_player.attic"],
    },
  );
  const { core } = page.window;
  assert.equal(core.leaderOf("media_player.den"), "media_player.hall", "the member that reports master leads, wherever it stands");
  assert.equal(core.leaderOf("media_player.hall_ma"), "media_player.hall_ma", "a player alone leads itself");
  page.push({ changed: { "media_player.hall": speaker("media_player.hall", "playing", members) } });
  await page.tick(20);
  assert.equal(core.leaderOf("media_player.hall"), "media_player.den", "without a master, the first member there is");

  assert.equal(core.twinOf("media_player.hall"), "media_player.hall_ma");
  assert.equal(core.deviceOf("media_player.hall_ma"), "media_player.hall");
  assert.equal(core.twinOf("media_player.den"), null);
  assert.equal(core.deviceOf("media_player.den"), "media_player.den");
  const plays = async (state, more) => {
    page.push({ changed: { "media_player.hall_ma": speaker("media_player.hall_ma", state, more) } });
    await page.tick(20);
    return [core.controlOf("media_player.hall"), core.controlOf("media_player.hall_ma")];
  };
  assert.deepEqual(await plays("idle", {}), ["media_player.hall", "media_player.hall"], "while the twin rests, the device plays");
  assert.deepEqual(await plays("playing", { app_id: "music_assistant" }), ["media_player.hall_ma", "media_player.hall_ma"]);
  assert.deepEqual(await plays("paused", { source: "Music Assistant Queue" }), ["media_player.hall_ma", "media_player.hall_ma"]);
  assert.deepEqual(await plays("playing", {}), ["media_player.hall_ma", "media_player.hall_ma"], "a twin that names no app plays its queue");
  assert.deepEqual(await plays("playing", { app_id: "spotify", source: "Spotify" }), ["media_player.hall", "media_player.hall"],
    "a twin that only mirrors another app leaves it to the device");
});

test("a back key goes back as the app's back key does: a view that takes malu-back goes its own way, else the start shows", async (t) => {
  const page = await board(t,
    [`<a href="#home" data-view-link="home">Home</a><a href="#lights" data-view-link="lights">Lights</a>
      <section data-view="lights"><a id="back" href="#elsewhere" data-back>Back</a></section>`],
  );
  page.window.location.hash = "#lights";
  await page.tick(40);
  page.$("#back").click();
  await page.tick(40);
  assert.equal(page.window.location.hash, "", "the start view shows");
  assert.equal(page.document.documentElement.dataset.view, "home");

  page.window.location.hash = "#lights";
  await page.tick(40);
  let taken = 0;
  page.window.addEventListener("malu-back", (event) => {
    taken += 1;
    event.preventDefault();
  });
  page.$("#back").click();
  await page.tick(40);
  assert.equal(taken, 1);
  assert.equal(page.window.location.hash, "#lights", "a view that takes it stays, and the key's own link goes nowhere");
});

test("a part can make any surface follow a finger down and close it once let go far enough", async (t) => {
  const own = `(window.maluStyle ??= []).push((style) => {
    const card = document.querySelector("#card");
    style.pullable(card, { moved: document.querySelector("#panel"), ready: () => !card.classList.contains("busy"), close: () => card.setAttribute("data-closed", "") });
  });`;
  const page = await board(t, [`<div id="panel"><div id="card"><button id="row">Row</button></div></div>`], { parts: [style, own] });
  const panel = page.$("#panel");
  const row = page.$("#row");
  Object.defineProperty(panel, "offsetHeight", { value: 500 });

  page.touch("touchstart", row, 100, 100);
  page.touch("touchmove", row, 100, 140);
  assert.ok(panel.classList.contains("pulled"), "what moves is the surface it names");
  assert.equal(panel.style.translate, "0px 32px");
  page.touch("touchend", row);
  assert.ok(!page.$("#card").hasAttribute("data-closed"), "a short pull springs back");
  assert.equal(panel.getAttribute("style"), "");

  page.$("#card").classList.add("busy");
  page.touch("touchstart", row, 100, 100);
  page.touch("touchmove", row, 100, 300);
  assert.equal(panel.style.translate, "", "while it is not ready, a pull does not start");
  page.touch("touchend", row);
  page.$("#card").classList.remove("busy");

  page.touch("touchstart", row, 100, 100);
  page.touch("touchmove", row, 100, 150);
  await page.tick(16);
  page.touch("touchmove", row, 100, 300);
  page.touch("touchend", row);
  assert.ok(page.$("#card").hasAttribute("data-closed"), "a long pull closes it");
  assert.ok(!panel.classList.contains("pulled"));
});
