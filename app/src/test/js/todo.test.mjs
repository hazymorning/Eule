import { test } from "node:test";
import assert from "node:assert/strict";
import { native } from "./page.mjs";
import { board } from "./parts.mjs";

const entity = (id, state, attributes = {}) => ({ entity_id: id, state, attributes });
const shopping = (open) => entity("todo.shopping", String(open), { friendly_name: "Shopping", supported_features: 15 });
const item = (uid, summary, status = "needs_action") => ({ uid, summary, status });

// A list on the page, and Home Assistant's side of it: what the page asked last, and the answer the test gives.
async function list(t, items) {
  const page = await board(t, [`<div class="todo" data-todo="todo.shopping" data-done></div>`], { states: { "todo.shopping": shopping(2) } });
  const asked = (action) => page.calls().filter((call) => call.action === action);
  const answer = async (call, response, ok = true) => {
    native(page, ok ? { t: "result", id: call.id, ok, response } : { t: "result", id: call.id, ok, error: "refused", code: "call" });
    await page.tick(20);
  };
  const read = (items) => answer(asked("todo.get_items").at(-1), { "todo.shopping": { items } });
  const rows = (part) => [...page.document.querySelectorAll(`.todo-${part} .todo-item`)].map((row) => row.querySelector(".name").textContent);
  const checked = (name) => [...page.document.querySelectorAll(".todo-item")].find((row) => row.textContent === name)
    .querySelector(".check").getAttribute("aria-checked");
  const check = (name) => [...page.document.querySelectorAll(".todo-item")].find((row) => row.textContent === name).querySelector(".check").click();
  await read(items);
  return { page, asked, answer, read, rows, checked, check };
}

test("a ticked item shows as done at once, and moves to the finished ones once Home Assistant says so and a moment passed", async (t) => {
  const { page, asked, answer, read, rows, checked, check } = await list(t, [item("1", "Milk"), item("2", "Eggs"), item("3", "Bread", "completed")]);
  assert.deepEqual([rows("open"), rows("done")], [["Milk", "Eggs"], ["Bread"]]);

  check("Milk");
  assert.equal(checked("Milk"), "true", "the tick shows at once");
  assert.deepEqual(rows("open"), ["Milk", "Eggs"], "where it stood");
  assert.deepEqual(asked("todo.update_item").map((call) => call.data), [{ item: "1", status: "completed" }]);
  await answer(asked("todo.update_item")[0]);
  await read([item("1", "Milk", "completed"), item("2", "Eggs"), item("3", "Bread", "completed")]);
  assert.deepEqual(rows("open"), ["Milk", "Eggs"], "a moment, also once Home Assistant has it");
  await page.tick(1000);
  assert.deepEqual([rows("open"), rows("done")], [["Eggs"], ["Milk", "Bread"]]);
  assert.equal(checked("Milk"), "true");
  assert.equal(page.sent.filter((message) => message.t === "tap").length, 1, "with a tick under the finger");
});

test("a tick Home Assistant refuses goes back once the list is read again", async (t) => {
  const { page, asked, answer, read, rows, checked, check } = await list(t, [item("1", "Milk"), item("2", "Eggs")]);
  check("Eggs");
  assert.equal(checked("Eggs"), "true");
  await answer(asked("todo.update_item")[0], null, false);
  await read([item("1", "Milk"), item("2", "Eggs")]);
  await page.tick(1000);
  assert.equal(checked("Eggs"), "false");
  assert.deepEqual(rows("open"), ["Milk", "Eggs"]);
});

test("rows that stay are kept as they are, in the order Home Assistant gives", async (t) => {
  const { page, read, rows } = await list(t, [item("1", "Milk"), item("2", "Eggs"), item("3", "Tea")]);
  const row = (name) => [...page.document.querySelectorAll(".todo-open .todo-item")].find((each) => each.textContent === name);
  const [milk, eggs] = [row("Milk"), row("Eggs")];
  page.push({ changed: { "todo.shopping": shopping(3) } });
  await page.tick(20);
  await read([item("2", "Eggs"), item("1", "Milk"), item("4", "Jam")]);
  assert.deepEqual(rows("open"), ["Eggs", "Milk", "Jam"], "a changed count reads the list again");
  assert.ok(row("Eggs") === eggs && row("Milk") === milk, "the same rows, moved");
});

test("a list that cannot be read is read again after its wait", async (t) => {
  const page = await board(t, [`<div class="todo" data-todo="todo.shopping"></div>`], { states: { "todo.shopping": shopping(2) } });
  const reads = () => page.calls().filter((call) => call.action === "todo.get_items");
  native(page, { t: "result", id: reads()[0].id, ok: false, error: "offline", code: "call" });
  await page.tick(20);
  page.push({ changed: { "todo.shopping": shopping(3) } });
  await page.tick(20);
  assert.equal(reads().length, 1, "within its wait, not even a change reads it");
  await page.tick(61000, 1000);
  assert.equal(reads().length, 2);
});

test("a to-do item or an event whose text holds braces with a NUL between them shows that text, not an entity", async (t) => {
  const summary = "Milk {\u0000{lock.door}}";
  const page = await board(t,
    [`<a href="#home" data-view-link="home">Home</a>
      <section class="info" data-view="info"><a href="#info" data-view-link="info" hidden></a>
        <header class="greeting"><p class="info-where"></p><h1 class="info-name"></h1></header><div class="info-body"></div>
      </section>`,
    `<div class="todo" data-todo="todo.shopping"></div>`],
    {
      states: {
        "lock.door": entity("lock.door", "locked"),
        "todo.shopping": shopping(1),
        "calendar.family": entity("calendar.family", "off", { friendly_name: "Family" }),
      },
    },
  );
  page.window.sessionStorage.setItem("malu.info", JSON.stringify({ from: "home", ids: ["calendar.family"] }));
  page.window.location.hash = "#info";
  await page.tick(40);
  const answer = (action, response) => {
    const call = page.calls().findLast((message) => message.action === action);
    native(page, { t: "result", id: call.id, ok: true, response });
  };
  answer("todo.get_items", { "todo.shopping": { items: [{ uid: "1", summary, status: "needs_action" }] } });
  answer("calendar.get_events", { "calendar.family": { events: [{ summary, start: "2026-12-15T10:00:00+00:00", end: "2026-12-15T11:00:00+00:00" }] } });
  await page.tick(40);

  const shown = [page.$(".todo-item .name"), page.$("[data-events] .name")];
  assert.ok(shown.every(Boolean), "both show");
  for (const element of shown) assert.doesNotMatch(element.textContent, /locked/, "the text, not the lock");
  assert.ok(!page.needed().includes("lock.door"), "no other entity is read");
});
