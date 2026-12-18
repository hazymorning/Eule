import { test } from "node:test";
import assert from "node:assert/strict";
import { dashboard, light, native, settle } from "./page.mjs";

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
