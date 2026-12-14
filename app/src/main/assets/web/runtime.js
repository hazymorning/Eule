"use strict";
(() => {
  // Home Assistant's entity ID format. One invalid ID would make it refuse the whole subscription.
  const ENTITY_ID = /^(?!.+__)(?!_)[\da-z_]+(?<!_)\.(?!_)[\da-z_]+(?<!_)$/;
  const ACTION = ENTITY_ID;
  const SEGMENT = /^[\w-]+$/;
  const PLACEHOLDER = /\{\{\s*([^{}]*?)\s*\}\}/g;
  const INACTIVE = new Set(["off", "closed", "locked", "idle", "standby", "paused", "docked", "not_home",
    "disarmed", "unavailable", "unknown", "false", "0", ""]);
  const SLIDER_INTERVAL = 250;
  const ECHO_GRACE = 1500;
  const OPTIMISTIC_TIMEOUT = 5000;
  // A slow device may report its new state seconds after Home Assistant ran the action.
  const CONFIRM_WAIT = 6000;
  const ERROR_FLAG_TIME = 2500;
  const PENDING_LIMIT = 10000;
  const OWN_ATTRIBUTES = new Set(["data-state", "data-pending", "data-error", "aria-pressed"]);
  const READ_ONLY = new Set(["weather.get_forecasts", "calendar.get_events", "todo.get_items"]);
  // The longest history a page may read at once, in hours (one week).
  const HISTORY_HOURS = 168;
  // Modules of hidden views are bound while the page is idle, as long as IDLE_LEFT ms of the idle period remain, and
  // at the latest after IDLE_WAIT ms.
  const IDLE_LEFT = 4;
  const IDLE_WAIT = 600;
  // Live values that arrive this many ms after the page appeared still only replace the last known ones.
  const SETTLING = 1500;
  // How long the page stays hidden for pictures in sight that are still loading, so that it appears with them.
  const PICTURE_WAIT = 150;

  const native = window.maluNative;
  // A page being replaced may still send messages; the app accepts only those of the page it loaded last.
  const mark = document.querySelector('meta[name="malu-load"]');
  const load = Number(mark?.content) || 0;
  // The page the app opens with is uncovered by the system's start screen once it is drawn. It appears whole and at
  // once: a fade of its own would leave that first frame empty.
  const opening = mark?.dataset.opening !== undefined;
  const send = (message) => native && native.postMessage(JSON.stringify({ ...message, load }));

  const boot = document.getElementById("malu-boot");
  const initial = boot ? JSON.parse(boot.textContent) : {};
  // What pages kept under the dashboard's former address, put where nothing is kept under the key yet.
  try {
    for (const [key, value] of Object.entries(initial.carry || {})) {
      if (localStorage.getItem(key) === null) localStorage.setItem(key, value);
    }
  } catch (error) {
    // Without storage the page starts without it.
  }
  // What Home Assistant reports may come from anyone, such as a feed's title or a player's cover, and a script may show
  // it; so no value ever holds "{{", and none becomes a template that reads other entities into the page or a URL. A
  // brace is also each form that the URL parser turns into one in a server's name, and two braces are two even with
  // what a parser drops between them: NUL in HTML; tabs, line breaks and invisible characters in a URL; a backslash
  // before a line break in CSS. The first of them gets a ZWNJ, which none of these parsers drops: a server's name that
  // holds it is invalid, and elsewhere in an address it is escaped. So does a brace at the end, so that two values side
  // by side never meet as "{{", and a backslash that starts a CSS escape of a brace, also one that the value after it
  // could complete; the backslash then escapes the ZWNJ instead.
  const BRACE = /[{\ufe37\ufe5b\uff5b](?=(?:\\(?:[\n\r\f]|$)|(?!\u200c)[\0\t\n\r\p{Default_Ignorable_Code_Point}])*(?:[{\ufe37\ufe5b\uff5b]|$))/gu;
  const ESCAPED_BRACE = /\\(?=\{|0{0,3}7b(?![\da-f])|00007b|0{0,4}7?$)/gi;
  function inert(value) {
    if (typeof value === "string") return value.replace(BRACE, "$&\u200c").replace(ESCAPED_BRACE, "\\\u200c");
    if (value === null || typeof value !== "object") return value;
    let touched = false;
    const kept = (before, after) => {
      if (after !== before) touched = true;
      return after;
    };
    if (Array.isArray(value)) {
      const items = value.map((item) => kept(item, inert(item)));
      return touched ? items : value;
    }
    const entries = Object.entries(value).map(([key, inner]) => [kept(key, inert(key)), kept(inner, inert(inner))]);
    return touched ? Object.fromEntries(entries) : value;
  }

  const states = new Map(Object.entries(inert(initial.states || {})));
  const missing = new Set(initial.missing || []);
  const overlays = new Map();
  const requested = new Set();
  const bindings = new Map();
  const listeners = new Map();
  const bound = new WeakSet();
  const elementBindings = new WeakMap();
  const locks = new WeakMap();
  const pendingCalls = new Map();
  let callId = 0;
  let root = null;
  let revealedAt = -Infinity;

  const current = (id) => (overlays.has(id) ? overlays.get(id).entity : states.get(id));
  // The attributes a device had when it was last on, which it returns to when switched on again.
  const lastOn = new Map();
  const remember = (id, entity) => {
    if (entity && entity.state === "on") lastOn.set(id, entity.attributes);
  };
  for (const [id, entity] of states) remember(id, entity);
  const absent = (id) => !ENTITY_ID.test(id) || missing.has(id);

  function parse(source) {
    const parts = [];
    const ids = new Set();
    let last = 0;
    for (const match of source.matchAll(PLACEHOLDER)) {
      const path = match[1].split(".");
      if (path.length < 2 || !SEGMENT.test(path[0]) || !SEGMENT.test(path[1]) || path.slice(2).some((key) => key === "")) {
        continue;
      }
      const id = `${path[0]}.${path[1]}`;
      if (match.index > last) parts.push(source.slice(last, match.index));
      parts.push({ id, path: path.slice(2), source: match[1] });
      ids.add(id);
      last = match.index + match[0].length;
    }
    if (!ids.size) return null;
    if (last < source.length) parts.push(source.slice(last));
    return { parts, ids };
  }

  function format(value) {
    if (value === undefined || value === null) return "";
    return typeof value === "object" ? JSON.stringify(value) : String(value);
  }

  function lookup(ref) {
    const entity = current(ref.id);
    if (!ref.path.length) return entity.state;
    let value = entity.attributes;
    for (const key of ref.path) {
      if (value === undefined || value === null) break;
      value = value[key];
    }
    return value;
  }

  function resolve(ref) {
    if (!current(ref.id)) return absent(ref.id) ? `⚠ ${ref.source}` : "";
    return format(lookup(ref));
  }

  const render = (template) => template.parts.map((part) => (typeof part === "string" ? part : resolve(part))).join("");
  // In a style a value stays within its declaration: it can neither end it nor open or close a rule.
  const renderStyle = (template) =>
    template.parts.map((part) => (typeof part === "string" ? part : resolve(part).replace(/[;{}\\\n\r\f]/g, ""))).join("");

  // In an action's parameters each value stays one value: escaped inside quotes, written as JSON outside them. So a
  // name cannot add a key such as entity_id; a number in a state, such as "21.5", is still a number.
  const LITERAL = /^(?:-?(?:0|[1-9]\d*)(?:\.\d+)?(?:[eE][+-]?\d+)?|true|false|null)$/;

  function renderParams(template) {
    let out = "";
    let quoted = false;
    for (const part of template.parts) {
      if (typeof part === "string") {
        for (let index = 0; index < part.length; index += 1) {
          if (quoted && part[index] === "\\") index += 1;
          else if (part[index] === '"') quoted = !quoted;
        }
        out += part;
      } else if (quoted) {
        out += JSON.stringify(resolve(part)).slice(1, -1);
      } else {
        const value = current(part.id) ? lookup(part) : undefined;
        if (value === undefined) out += resolve(part);
        else if (typeof value === "string") out += LITERAL.test(value) ? value : JSON.stringify(value);
        else out += JSON.stringify(value) ?? "null";
      }
    }
    return out;
  }

  function attach(binding) {
    binding.detached = false;
    for (const id of binding.ids) {
      if (!bindings.has(id)) bindings.set(id, new Set());
      bindings.get(id).add(binding);
      need(id);
    }
    update(binding);
  }

  function register(binding, ids) {
    binding.ids = ids;
    const node = binding.node;
    if (!elementBindings.has(node)) elementBindings.set(node, []);
    elementBindings.get(node).push(binding);
    attach(binding);
  }

  function drop(binding) {
    binding.dropped = true;
    for (const id of binding.ids) bindings.get(id)?.delete(binding);
    const list = elementBindings.get(binding.node);
    if (list && list.includes(binding)) list.splice(list.indexOf(binding), 1);
  }

  function unregister(node) {
    for (const binding of [...(elementBindings.get(node) || [])]) drop(binding);
    elementBindings.delete(node);
    bound.delete(node);
  }

  // A node that leaves the page keeps its templates, so that it is live again when a script puts it back.
  function detach(node) {
    bound.delete(node);
    for (const binding of elementBindings.get(node) || []) {
      binding.detached = true;
      for (const id of binding.ids) bindings.get(id)?.delete(binding);
    }
  }

  function bindText(node) {
    if (bound.has(node)) return;
    bound.add(node);
    const kept = elementBindings.get(node);
    if (kept && kept.length) {
      for (const binding of [...kept]) if (binding.detached) attach(binding);
      return;
    }
    const parent = node.parentNode;
    if (!parent || parent.nodeName === "SCRIPT" || !node.data.includes("{{")) return;
    const template = parse(node.data);
    if (template && !namesServer(template)) register({ kind: "text", node, template }, template.ids);
  }

  // A placeholder never names the server of an address, as in "https://{{ … }}", wherever it stands. A script may
  // reshape an address from elsewhere with new URL, whose parser turns what such a name spells, such as "%7B" or a
  // full-width brace, into a real brace; the page would then load from a server named after what an entity holds.
  const SERVER = /\/\/[^/?#\s]*$/;
  const namesServer = (template) => template.parts.some((part, index) => typeof part !== "string"
    && SERVER.test(template.parts.slice(0, index).map((before) => (typeof before === "string" ? before : "x")).join("")));

  // Entity values may come from anyone, such as a feed's link, so they never become script.
  const SCRIPTED = /^(?:on|srcdoc$)/i;
  const URL_ATTRIBUTES = new Set(["href", "xlink:href", "src", "action", "formaction", "data"]);
  // Read as the URL parser does: tabs and line breaks removed, leading controls and spaces ignored.
  const runsScript = (url) => /^javascript:/i.test(url.replace(/[\t\n\r]/g, "").replace(/^[\u0000-\u0020]+/, ""));
  const safe = (name, value) => (URL_ATTRIBUTES.has(name.toLowerCase()) && runsScript(value) ? "" : value);

  function bindAttribute(element, name) {
    if (SCRIPTED.test(name)) return;
    const value = element.getAttribute(name);
    if (value === null || !value.includes("{{")) return;
    const template = parse(value);
    if (template && !namesServer(template)) register({ kind: "attribute", node: element, name, template }, template.ids);
  }

  function bindElement(element) {
    if (bound.has(element)) return;
    bound.add(element);
    const kept = [...(elementBindings.get(element) || [])];
    for (const attribute of Array.from(element.attributes)) {
      const binding = kept.find((candidate) => candidate.kind === "attribute" && candidate.name === attribute.name);
      if (!binding) bindAttribute(element, attribute.name);
      else if (binding.detached) attach(binding);
    }
    // An attribute a script removed while the element was away takes its template with it.
    for (const binding of kept) if (binding.kind === "attribute" && binding.detached) drop(binding);
    rebindEntity(element);
    makeOperable(element);
    if (element.hasAttribute("popovertarget")) linkPopover(element);
  }

  function makeOperable(element) {
    if (!element.hasAttribute("data-action") || isNativelyInteractive(element)) return;
    if (!element.hasAttribute("role")) element.setAttribute("role", "button");
    if (!element.hasAttribute("tabindex")) element.setAttribute("tabindex", "0");
  }

  function bindTree(top) {
    if (waitsUnbound(top)) return;
    if (top.nodeType === Node.TEXT_NODE) return bindText(top);
    if (top.nodeType !== Node.ELEMENT_NODE) return;
    bindElement(top);
    const walker = document.createTreeWalker(top, NodeFilter.SHOW_ELEMENT | NodeFilter.SHOW_TEXT, waiting.size ? passWaiting : null);
    for (let node = walker.nextNode(); node; node = walker.nextNode()) {
      if (node.nodeType === Node.TEXT_NODE) bindText(node);
      else bindElement(node);
    }
  }

  function unbindTree(top) {
    detach(top);
    if (top.nodeType !== Node.ELEMENT_NODE) return;
    const walker = document.createTreeWalker(top, NodeFilter.SHOW_ELEMENT | NodeFilter.SHOW_TEXT);
    for (let node = walker.nextNode(); node; node = walker.nextNode()) detach(node);
  }

  // A value that differs from what was rendered last came from a script: the script's value wins.
  function update(binding) {
    if (binding.dropped || binding.detached) return;
    const node = binding.node;
    if (binding.kind === "text") {
      if (binding.rendered !== undefined && node.data !== binding.rendered) return textChanged(node);
      const text = node.parentNode?.localName === "style" ? renderStyle(binding.template) : render(binding.template);
      binding.rendered = text;
      if (node.data !== text) node.data = text;
      if (node.parentNode && node.parentNode.nodeName === "TEXTAREA") syncControl(node.parentNode, "value", text);
    } else if (binding.kind === "attribute") {
      if (binding.rendered !== undefined && !holds(binding)) return attributeChanged(node, binding.name);
      const rendered = binding.name === "data-params" ? renderParams(binding.template)
        : binding.name.toLowerCase() === "style" ? renderStyle(binding.template) : render(binding.template);
      const value = safe(binding.name, rendered);
      writeAttribute(binding, value);
      if (binding.name === "data-entity") rebindEntity(node);
      else if (binding.name === "value") syncControl(node, "value", value);
      else if (LIMITS.has(binding.name)) resyncValue(node);
    } else {
      const entity = current(binding.id);
      const state = entity ? entity.state : absent(binding.id) ? "missing" : null;
      if (state === null) node.removeAttribute("data-state");
      else if (node.getAttribute("data-state") !== state) node.setAttribute("data-state", state);
      if (entity) syncFromState(node, entity.state);
      markPressed(node, state);
    }
  }

  // A button that toggles its entity tells screen readers whether it is on.
  function markPressed(element, state) {
    if (isControl(element) || !/\.toggle$/.test(element.getAttribute("data-action") || "")) return;
    if (state === "on" || state === "off") element.setAttribute("aria-pressed", String(state === "on"));
    else element.removeAttribute("aria-pressed");
  }

  // Scripts may add classes and style properties of their own; only the template's part is compared and written.
  const tokens = (value) => value.split(/\s+/).filter(Boolean);

  function declarations(value) {
    const style = document.createElement("div").style;
    style.cssText = value;
    const found = new Map();
    for (let index = 0; index < style.length; index += 1) {
      const property = style.item(index);
      found.set(property, [style.getPropertyValue(property), style.getPropertyPriority(property)]);
    }
    return found;
  }

  // Whether the attribute still carries what the template wrote last.
  function holds(binding) {
    const element = binding.node;
    const value = element.getAttribute(binding.name);
    if (value === binding.rendered) return true;
    if (value === null || value.includes("{{")) return false;
    if (binding.name === "class") return tokens(binding.rendered).every((token) => element.classList.contains(token));
    if (binding.name !== "style") return false;
    return [...declarations(binding.rendered)].every(([property, [text, priority]]) =>
      element.style.getPropertyValue(property) === text && element.style.getPropertyPriority(property) === priority);
  }

  function writeAttribute(binding, value) {
    const element = binding.node;
    const before = binding.rendered;
    binding.rendered = value;
    const attribute = element.getAttribute(binding.name);
    if (before === undefined || attribute === before || (binding.name !== "class" && binding.name !== "style")) {
      if (attribute !== value) element.setAttribute(binding.name, value);
    } else if (binding.name === "class") {
      const next = tokens(value);
      const gone = tokens(before).filter((token) => !next.includes(token) && element.classList.contains(token));
      const added = next.filter((token) => !element.classList.contains(token));
      if (gone.length) element.classList.remove(...gone);
      if (added.length) element.classList.add(...added);
    } else {
      const next = declarations(value);
      for (const property of declarations(before).keys()) if (!next.has(property)) element.style.removeProperty(property);
      for (const [property, [text, priority]] of next) {
        if (element.style.getPropertyValue(property) !== text || element.style.getPropertyPriority(property) !== priority) {
          element.style.setProperty(property, text, priority);
        }
      }
    }
  }

  function textChanged(node) {
    const binding = (elementBindings.get(node) || []).find((candidate) => candidate.kind === "text");
    if (binding && node.data === binding.rendered) return;
    unregister(node);
    bindText(node);
  }

  function attributeChanged(element, name) {
    if (OWN_ATTRIBUTES.has(name) || !bound.has(element)) return;
    const binding = (elementBindings.get(element) || [])
      .find((candidate) => candidate.kind === "attribute" && candidate.name === name);
    if (binding) {
      if (holds(binding)) return;
      drop(binding);
    }
    bindAttribute(element, name);
    if (name === "data-entity") rebindEntity(element);
    else if (name === "data-action") makeOperable(element);
  }

  function rebindEntity(element) {
    const id = (element.getAttribute("data-entity") || "").trim();
    const old = (elementBindings.get(element) || []).find((binding) => binding.kind === "entity");
    if (old && old.id === id) {
      if (old.detached) attach(old);
      return;
    }
    if (old) drop(old);
    if (id) register({ kind: "entity", node: element, id }, new Set([id]));
    else if (old) element.removeAttribute("data-state");
  }

  const hasTemplate = (element, name) =>
    (elementBindings.get(element) || []).some((binding) => binding.kind === "attribute" && binding.name === name);

  function isControl(element) {
    if (element instanceof HTMLInputElement) return !["button", "submit", "reset", "image", "hidden"].includes(element.type);
    return element instanceof HTMLSelectElement || element instanceof HTMLTextAreaElement;
  }

  function isNativelyInteractive(element) {
    return element instanceof HTMLButtonElement || element instanceof HTMLInputElement ||
      element instanceof HTMLSelectElement || element instanceof HTMLTextAreaElement ||
      (element instanceof HTMLAnchorElement && element.hasAttribute("href")) || element.nodeName === "SUMMARY";
  }

  function syncFromState(element, state) {
    if (!isControl(element)) return;
    const checkable = element.type === "checkbox" || element.type === "radio";
    if (hasTemplate(element, checkable ? "checked" : "value")) return;
    if (element.type === "checkbox") syncControl(element, "checked", !INACTIVE.has(state));
    else if (element.type === "radio") syncControl(element, "checked", element.value === state);
    else syncControl(element, "value", state);
  }

  const LIMITS = new Set(["min", "max", "step"]);

  // A value written while min, max or step were missing got clamped to the defaults, so it is written again once they
  // exist. A select whose options a script adds shows the state once they exist.
  function resyncValue(element) {
    if (!element || !isControl(element)) return;
    for (const binding of elementBindings.get(element) || []) {
      if (binding.detached || binding.dropped) continue;
      if (binding.kind === "attribute" && binding.name === "value") syncControl(element, "value", binding.rendered);
      else if (binding.kind === "entity" && current(binding.id)) syncFromState(element, current(binding.id).state);
    }
  }

  // A control shows the state, but never while someone is using it; the update waits until the lock ends.
  function syncControl(element, property, value) {
    if (!isControl(element)) return;
    if (isLocked(element)) {
      element.maluDeferred = true;
      return;
    }
    if (property === "checked") {
      if (element.checked !== value) element.checked = value;
      return;
    }
    if (element.type === "range" && (value === "" || Number.isNaN(Number(value)))) value = element.min || "0";
    if (element.value !== value) element.value = value;
  }

  function isLocked(element) {
    const until = locks.get(element);
    return until !== undefined && until > performance.now();
  }

  function lock(element, duration) {
    const until = duration === Infinity ? Infinity : performance.now() + duration;
    const held = locks.get(element);
    // A shorter grace period never ends a longer one early.
    if (held !== undefined && held !== Infinity && held > until) return;
    locks.set(element, until);
    if (duration !== Infinity) setTimeout(() => release(element), duration + 20);
  }

  function release(element) {
    if (isLocked(element)) return;
    locks.delete(element);
    if (!element.maluDeferred) return;
    element.maluDeferred = false;
    for (const binding of elementBindings.get(element) || []) update(binding);
    for (const child of element.childNodes) for (const binding of elementBindings.get(child) || []) update(binding);
  }

  let pressed = null;
  document.addEventListener("pointerdown", (event) => {
    const control = event.target instanceof Element && event.target.closest("input, select, textarea");
    if (control && isControl(control)) {
      pressed = control;
      lock(control, Infinity);
    }
  }, true);
  const lift = () => {
    if (!pressed) return;
    const control = pressed;
    pressed = null;
    if (document.activeElement === control && control.type !== "range" && control.type !== "checkbox") return;
    lock(control, ECHO_GRACE);
  };
  document.addEventListener("pointerup", lift, true);
  document.addEventListener("pointercancel", lift, true);
  document.addEventListener("focusin", (event) => {
    if (isControl(event.target)) lock(event.target, Infinity);
  });
  // After Enter in a text field the answer may still be on its way when the user leaves it.
  document.addEventListener("focusout", (event) => {
    if (isControl(event.target) && event.target !== pressed) lock(event.target, ECHO_GRACE);
  });

  function valueOf(element) {
    if (element instanceof HTMLInputElement) {
      if (element.type === "checkbox") return element.checked;
      if (element.type === "range" || element.type === "number") {
        return Number.isNaN(element.valueAsNumber) ? null : element.valueAsNumber;
      }
      return element.value;
    }
    if ("value" in element && typeof element.value === "string") return element.value;
    return undefined;
  }

  function substituteValue(source, value) {
    let out = "";
    let inString = false;
    for (let i = 0; i < source.length;) {
      const char = source[i];
      if (source.startsWith("$value", i)) {
        out += inString ? JSON.stringify(String(value)).slice(1, -1) : JSON.stringify(value);
        i += 6;
        continue;
      }
      if (inString && char === "\\") {
        out += source.slice(i, i + 2);
        i += 2;
        continue;
      }
      if (char === "\"") inString = !inString;
      out += char;
      i += 1;
    }
    return out;
  }

  function readParams(element) {
    const source = element.getAttribute("data-params");
    if (source === null || source.trim() === "") return { params: {} };
    const value = valueOf(element);
    if (value === undefined && source.includes("$value")) return { problem: "params_value" };
    let params;
    try {
      params = JSON.parse(substituteValue(source, value));
    } catch (error) {
      return { problem: "params_json" };
    }
    if (params === null || typeof params !== "object" || Array.isArray(params)) return { problem: "params_object" };
    return { params };
  }

  // Only a code goes to the app, which words the problem in the user's language.
  function problem(element, code, detail, message) {
    element.setAttribute("data-error", code);
    clearTimeout(element.maluErrorTimer);
    element.maluErrorTimer = setTimeout(() => element.removeAttribute("data-error"), ERROR_FLAG_TIME);
    send({ t: "problem", code, detail: String(detail), message: message === undefined ? "" : String(message) });
  }

  function invoke(element, tapped) {
    // No action runs while the dashboard is edited, however the page was touched.
    if (editing) return;
    const action = (element.getAttribute("data-action") || "").trim();
    const id = (element.getAttribute("data-entity") || "").trim();
    if (!ACTION.test(action)) return problem(element, "action", action);
    if (id) {
      if (absent(id)) return problem(element, "entity", id);
      if (current(id)?.state === "unavailable") return problem(element, "unavailable", id);
    }
    const read = readParams(element);
    if (read.problem) return problem(element, read.problem, action);
    const params = read.params;
    const target = id && !("entity_id" in params) && !("target" in params) ? { entity_id: id } : undefined;
    if (tapped) send({ t: "tap" });
    const done = busy(element);
    const undo = predictAll(id ? [id] : params.entity_id, action, params);
    call(action, params, target).then(
      () => {
        done();
        undo.settle();
      },
      (error) => {
        done();
        undo.revert();
        problem(element, "failed", action, error.message);
      },
    );
  }

  // Every entity an action names shows its expected state, such as all lights off after "all off".
  function predictAll(ids, action, params) {
    const list = (Array.isArray(ids) ? ids : [ids]).filter((id) => typeof id === "string" && ENTITY_ID.test(id));
    const undos = list.map((id) => predict(id, action, params)).filter(Boolean);
    return {
      settle: () => undos.forEach((undo) => undo.settle()),
      revert: () => undos.forEach((undo) => undo.revert()),
    };
  }

  // Marks the element as pending at once, but for no longer than PENDING_LIMIT, however long the action runs.
  function busy(element) {
    element.maluBusy = (element.maluBusy || 0) + 1;
    element.setAttribute("data-pending", "");
    let open = true;
    let limit = 0;
    const done = () => {
      if (!open) return;
      open = false;
      clearTimeout(limit);
      element.maluBusy -= 1;
      if (element.maluBusy <= 0) element.removeAttribute("data-pending");
    };
    limit = setTimeout(done, PENDING_LIMIT);
    return done;
  }

  // The expected entity after an action whose outcome is plain: switching, choosing a mode or an option, and setting a
  // level. Other actions show nothing ahead of Home Assistant.
  function expect(entity, action, params) {
    const [domain, service] = action.split(".");
    const state = entity.state;
    const number = (key) => typeof params[key] === "number";
    if ((state === "on" || state === "off") && ["toggle", "turn_on", "turn_off"].includes(service)) {
      let next = service === "toggle" ? (state === "on" ? "off" : "on") : service === "turn_on" ? "on" : "off";
      // Home Assistant turns a light off when asked for a brightness of 0.
      if (service === "turn_on" && (params.brightness === 0 || params.brightness_pct === 0)) next = "off";
      const attributes = next === "on" ? { ...params } : {};
      if (next === "on" && number("brightness_pct")) attributes.brightness = Math.round(params.brightness_pct * 2.55);
      return { state: next, attributes, restore: next === "on" && state === "off" };
    }
    if (service === "set_hvac_mode" && typeof params.hvac_mode === "string") return { state: params.hvac_mode, attributes: {} };
    if (service === "select_option" && typeof params.option === "string") return { state: params.option, attributes: {} };
    if (service === "set_value" && (domain === "input_number" || domain === "number") && number("value")) {
      return { state: String(params.value), attributes: {} };
    }
    if (service === "set_temperature" && number("temperature")) return { state, attributes: { temperature: params.temperature } };
    if (domain === "fan" && service === "set_percentage" && number("percentage")) {
      return { state: params.percentage > 0 ? "on" : "off", attributes: { percentage: params.percentage } };
    }
    if (domain === "media_player") {
      if (service === "volume_set" && number("volume_level")) return { state, attributes: { volume_level: params.volume_level } };
      if (service === "select_source" && typeof params.source === "string") return { state, attributes: { source: params.source } };
      const playing = state === "playing";
      if (service === "media_play_pause" && (playing || state === "paused")) {
        return { state: playing ? "paused" : "playing", attributes: {} };
      }
    }
    return null;
  }

  // Shows the expected state at once and keeps it until Home Assistant reports it, so that older states still on their
  // way cannot pull it back. Only a failed action, or a device that stays silent too long, ends it early.
  function predict(id, action, params) {
    const entity = current(id);
    const outcome = entity && expect(entity, action, params);
    if (!outcome) return null;
    const attributes = { ...entity.attributes };
    // A light that comes back on shows its last brightness and color at once, as the device will.
    if (outcome.restore) {
      for (const [key, value] of Object.entries(lastOn.get(id) || {})) {
        if (attributes[key] === null || attributes[key] === undefined) attributes[key] = value;
      }
    }
    const expected = {};
    for (const [key, value] of Object.entries(outcome.attributes)) {
      if (!(key in attributes)) continue;
      attributes[key] = value;
      expected[key] = value;
    }
    const overlay = { entity: { ...entity, state: outcome.state, attributes }, expected, timer: 0 };
    const drop = () => {
      if (overlays.get(id) !== overlay) return;
      overlays.delete(id);
      changed([id]);
      notify(id, overlay.entity);
    };
    overlay.timer = setTimeout(drop, OPTIMISTIC_TIMEOUT);
    overlays.set(id, overlay);
    changed([id]);
    // Scripts see the expected state as the page shows it.
    notify(id, entity);
    return {
      settle() {
        clearTimeout(overlay.timer);
        overlay.timer = setTimeout(drop, CONFIRM_WAIT);
      },
      revert() {
        clearTimeout(overlay.timer);
        drop();
      },
    };
  }

  function request(message) {
    return new Promise((resolve, reject) => {
      const id = ++callId;
      pendingCalls.set(id, { resolve, reject });
      send({ ...message, id });
    });
  }

  const call = (action, data, target) => request({ t: "call", action, data: data || {}, target: target || null });
  // Reads what the states do not hold through the app: the areas, an entity's history, a scene's settings.
  const read = (what, details) => request({ t: "read", what, ...details });

  const sliders = new WeakMap();

  function slide(element) {
    let slider = sliders.get(element);
    if (!slider) {
      slider = { last: -Infinity, timer: 0, sent: undefined };
      sliders.set(element, slider);
    }
    const now = performance.now();
    const fire = () => {
      slider.timer = 0;
      slider.last = performance.now();
      slider.sent = element.value;
      invoke(element);
    };
    if (now - slider.last >= SLIDER_INTERVAL) fire();
    else if (!slider.timer) slider.timer = setTimeout(fire, SLIDER_INTERVAL - (now - slider.last));
  }

  function settleSlider(element) {
    const slider = sliders.get(element);
    if (slider) {
      clearTimeout(slider.timer);
      slider.timer = 0;
      if (slider.sent === element.value) return;
      slider.sent = element.value;
    }
    invoke(element);
  }

  document.addEventListener("click", (event) => {
    const element = event.target instanceof Element && event.target.closest("[data-action]");
    if (!element || isControl(element)) return;
    if (element instanceof HTMLAnchorElement || element.type === "submit") event.preventDefault();
    invoke(element, true);
  });
  document.addEventListener("keydown", (event) => {
    const element = event.target;
    if (!(element instanceof Element) || !element.hasAttribute("data-action") || isNativelyInteractive(element)) return;
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      element.click();
    }
  });
  document.addEventListener("input", (event) => {
    const element = event.target;
    if (element instanceof HTMLInputElement && element.type === "range" && element.hasAttribute("data-action")) {
      slide(element);
    }
  });
  // Someone who pressed Enter in a text field may go on typing; the field stays theirs until they leave it.
  const TYPED = new Set(["text", "search", "email", "tel", "url", "password", "number"]);
  const typed = (element) => element instanceof HTMLTextAreaElement ||
    (element instanceof HTMLInputElement && TYPED.has(element.type));

  document.addEventListener("change", (event) => {
    const element = event.target;
    if (!(element instanceof Element) || !element.hasAttribute("data-action") || !isControl(element)) return;
    if (!typed(element) || document.activeElement !== element) lock(element, ECHO_GRACE);
    if (element.type === "range") settleSlider(element);
    else invoke(element, element.type === "checkbox" || element.type === "radio");
  });
  document.addEventListener("submit", (event) => event.preventDefault());

  // An element with the ID or class malu-settings opens the app's settings; while the page has one, the app shows no
  // settings button of its own.
  const SETTINGS = "#malu-settings, .malu-settings";
  let ownSettings = null;
  // The body is searched again only once the element found last is gone, or when a change may add one.
  let settingsElement = null;

  function hasOwnSettings() {
    settingsElement = document.body && document.body.querySelector(SETTINGS);
    return Boolean(settingsElement);
  }

  function touchesSettings(records) {
    const found = settingsElement;
    if (found) return !(document.body && document.body.contains(found) && found.matches(SETTINGS));
    const brings = (node) => node.nodeType === Node.ELEMENT_NODE && (node.matches(SETTINGS) || Boolean(node.querySelector(SETTINGS)));
    return records.some((record) => (record.type === "childList"
      ? [...record.addedNodes].some(brings)
      : (record.attributeName === "class" || record.attributeName === "id") && record.target.matches(SETTINGS)));
  }

  function reportSettings() {
    const own = hasOwnSettings();
    if (own === ownSettings) return;
    ownSettings = own;
    send({ t: "settings", own });
  }

  document.addEventListener("click", (event) => {
    const trigger = event.target instanceof Element && event.target.closest(SETTINGS);
    if (!trigger) return;
    event.preventDefault();
    if (!editing) send({ t: "settings", open: true });
  }, true);

  // A duplicated module repeats the IDs of its popups; its buttons open its own popups, not the first ones.
  function popoverTarget(invoker) {
    const id = invoker.getAttribute("popovertarget");
    const first = id ? document.getElementById(id) : null;
    const module = invoker.closest("[data-module]");
    if (!first || !module || module.contains(first)) return first;
    return Array.from(module.querySelectorAll("[id]")).find((element) => element.id === id) || first;
  }

  function linkPopover(invoker) {
    if (!("popoverTargetElement" in invoker)) return;
    const target = popoverTarget(invoker);
    if (target && target !== document.getElementById(invoker.getAttribute("popovertarget"))) {
      invoker.popoverTargetElement = target;
    }
  }

  // Older WebViews lack the popover attribute; this covers its declarative use.
  if (!("popover" in HTMLElement.prototype)) {
    document.documentElement.classList.add("malu-popover-fallback");
    const shown = new Set();
    const isAuto = (element) => element.getAttribute("popover") !== "manual";
    const hide = (element) => {
      element.classList.remove("malu-popover-open");
      shown.delete(element);
      reportPopups();
    };
    const show = (element) => {
      for (const other of shown) if (isAuto(other) && isAuto(element) && !other.contains(element)) hide(other);
      element.classList.add("malu-popover-open");
      shown.add(element);
      reportPopups();
    };
    document.addEventListener("click", (event) => {
      const invoker = event.target instanceof Element && event.target.closest("[popovertarget]");
      const target = invoker && popoverTarget(invoker);
      if (target && target.hasAttribute("popover")) {
        const action = invoker.getAttribute("popovertargetaction") || "toggle";
        if (action === "hide" || (action === "toggle" && shown.has(target))) hide(target);
        else show(target);
        return;
      }
      for (const element of [...shown]) if (isAuto(element) && !element.contains(event.target)) hide(element);
    });
    document.addEventListener("keydown", (event) => {
      if (event.key === "Escape") for (const element of [...shown]) if (isAuto(element)) hide(element);
    });
  }

  // While a popup is open, the app holds back its own gestures and its back key closes the popup.
  let popupsOpen = false;

  function openPopups() {
    const open = [...document.querySelectorAll(".malu-popover-open")];
    try {
      open.push(...document.querySelectorAll(":popover-open"));
    } catch (error) {
      // Older WebViews do not know :popover-open.
    }
    return open;
  }

  function reportPopups() {
    const open = openPopups().length > 0;
    if (open === popupsOpen) return;
    popupsOpen = open;
    send({ t: "popups", open });
  }

  function closePopups() {
    for (const popup of openPopups()) {
      if (popup.classList.contains("malu-popover-open")) popup.classList.remove("malu-popover-open");
      else popup.hidePopover();
    }
    reportPopups();
  }

  document.addEventListener("toggle", reportPopups, true);

  // The app's own screens, such as its settings, take the colors and card radius the page declares on :root. The page's
  // engine resolves them, so any color it knows reaches the app as sRGB.
  const LOOK_COLORS = [
    ["page", "--malu-page"], ["surface", "--malu-surface"], ["raised", "--malu-raised"],
    ["ink", "--malu-ink"], ["inkMuted", "--malu-ink-muted"],
  ];
  // Inks and the page must be opaque, or text may be unreadable on them. WHOLE is the alpha the app treats as opaque.
  const LOOK_INKS = new Set(["ink", "inkMuted"]);
  const WHOLE = 0.99;
  // A script that switches the design changes it in bursts: the look is read LOOK_SETTLE ms after the first change, and
  // at most that often while changes keep coming, as from a clock on the root.
  const LOOK_SETTLE = 200;
  const SHEETS = "style, link";
  const RGB = /^rgba?\(\s*([\d.]+)[\s,]+([\d.]+)[\s,]+([\d.]+)\s*(?:[,/]\s*([\d.]+)(%?)\s*)?\)$/;
  const SRGB = /^color\(\s*srgb\s+([\d.e+-]+)\s+([\d.e+-]+)\s+([\d.e+-]+)\s*(?:\/\s*([\d.]+)(%?)\s*)?\)$/;
  let darkScheme = null;
  try {
    darkScheme = matchMedia("(prefers-color-scheme: dark)");
  } catch (error) {
    // Without matchMedia the page counts as light.
  }
  let lookSent = null;
  let lookTimer = 0;
  let canvas;

  function reportLook() {
    clearTimeout(lookTimer);
    lookTimer = 0;
    let look = null;
    try {
      look = readLook();
    } catch (error) {
      // A look that cannot be read counts as none.
    }
    const dark = Boolean(darkScheme && darkScheme.matches);
    const text = JSON.stringify([dark, look]);
    if (text === lookSent) return;
    lookSent = text;
    send({ t: "look", dark, look });
  }

  // Changes while a read is pending are covered by that read.
  function lookLater() {
    if (!lookTimer) lookTimer = setTimeout(reportLook, LOOK_SETTLE);
  }

  // Light and dark switch the look at once; whatever else may restyle :root is read after LOOK_SETTLE. Stylesheets in
  // the body reach it through the binding observer (restyles); changes made only through the CSSOM go unseen.
  function watchLook() {
    if (darkScheme && darkScheme.addEventListener) darkScheme.addEventListener("change", reportLook);
    new MutationObserver(lookLater).observe(document.documentElement, { attributes: true });
    new MutationObserver(lookLater).observe(document.body, { attributes: true, attributeFilter: ["class", "style"] });
    if (document.head) {
      new MutationObserver(lookLater).observe(document.head, { childList: true, subtree: true, characterData: true, attributes: true });
    }
    // The load event does not bubble, but a capturing listener on the document sees it.
    document.addEventListener("load", (event) => {
      if (event.target instanceof Element && event.target.matches(SHEETS)) lookLater();
    }, true);
  }

  const holdsSheets = (node) => node.nodeType === Node.ELEMENT_NODE && (node.matches(SHEETS) || Boolean(node.querySelector(SHEETS)));

  function restyles(record) {
    const target = record.target;
    if (record.type === "characterData") return target.parentNode?.localName === "style";
    if (record.type === "attributes") return target.matches(SHEETS);
    return target.localName === "style" || [...record.addedNodes, ...record.removedNodes].some(holdsSheets);
  }

  function readLook() {
    const declared = getComputedStyle(document.documentElement);
    const names = [...LOOK_COLORS, ["radius", "--malu-radius"]];
    const values = new Map(names.map(([key, name]) => [key, declared.getPropertyValue(name).trim()]));
    // Most pages declare nothing and skip the probe.
    if (![...values.values()].some(Boolean)) return null;
    // A hidden probe outside the board resolves each value; without transitions it reads final values at once.
    const probe = document.createElement("malu-probe");
    probe.style.cssText = "display:none!important;transition:none!important;animation:none!important";
    document.documentElement.append(probe);
    try {
      const look = {};
      let page = null;
      for (const [key] of LOOK_COLORS) {
        let color = colorOf(probe, values.get(key));
        if (!color) continue;
        // A translucent surface shows mixed with the page under it; a translucent page or ink is left out.
        const alpha = color[3];
        if (alpha < WHOLE) {
          if (!page || LOOK_INKS.has(key)) continue;
          const over = color;
          color = page.map((under, index) => (index < 3 ? over[index] * alpha + under * (1 - alpha) : 1));
        }
        if (key === "page") page = color;
        look[key] = `rgb(${color.slice(0, 3).map(Math.round).join(", ")})`;
      }
      const radius = pixelsOf(probe, values.get("radius"));
      if (radius !== null) look.radius = radius;
      return Object.keys(look).length ? look : null;
    } finally {
      probe.remove();
    }
  }

  // Red, green and blue from 0 to 255 and alpha from 0 to 1, or null for a color the page's engine does not know.
  function colorOf(probe, text) {
    if (!text) return null;
    try {
      probe.style.removeProperty("color");
      probe.style.setProperty("color", text, "important");
      if (!probe.style.getPropertyValue("color")) return null;
      const resolved = getComputedStyle(probe).color;
      return channels(resolved) || painted(resolved);
    } catch (error) {
      return null;
    }
  }

  function channels(text) {
    let match = RGB.exec(text);
    let scale = 1;
    if (!match) {
      match = SRGB.exec(text);
      scale = 255;
    }
    if (!match) return null;
    const alpha = match[4] === undefined ? 1 : Number(match[4]) / (match[5] ? 100 : 1);
    const color = [Number(match[1]) * scale, Number(match[2]) * scale, Number(match[3]) * scale, alpha];
    if (!color.every(Number.isFinite)) return null;
    return color.map((channel, index) => Math.min(Math.max(channel, 0), index < 3 ? 255 : 1));
  }

  // A color in another color space, such as oklch(), is painted on a 1×1 canvas and read back as sRGB.
  function painted(text) {
    if (canvas === undefined) {
      canvas = null;
      try {
        const element = document.createElement("canvas");
        element.width = 1;
        element.height = 1;
        canvas = element.getContext("2d", { willReadFrequently: true });
      } catch (error) {
        // Without a canvas such colors are left out.
      }
    }
    if (!canvas) return null;
    // An invalid color leaves fillStyle unchanged, which shows when it is set over two different colors.
    canvas.fillStyle = "#000";
    canvas.fillStyle = text;
    const read = canvas.fillStyle;
    canvas.fillStyle = "#fff";
    canvas.fillStyle = text;
    if (canvas.fillStyle !== read) return null;
    canvas.clearRect(0, 0, 1, 1);
    canvas.fillRect(0, 0, 1, 1);
    const [r, g, b, a] = canvas.getImageData(0, 0, 1, 1).data;
    return [r, g, b, a / 255];
  }

  // A length in CSS pixels, or null where it is none or negative. Chrome writes a million pixels or more in exponent
  // notation, such as 1e+06px.
  function pixelsOf(probe, text) {
    if (!text) return null;
    try {
      probe.style.removeProperty("width");
      probe.style.setProperty("width", text, "important");
      if (!probe.style.getPropertyValue("width")) return null;
      const match = /^([\d.]+(?:e[+-]?\d+)?)px$/i.exec(getComputedStyle(probe).width);
      return match ? Math.round(Number(match[1]) * 100) / 100 : null;
    } catch (error) {
      return null;
    }
  }

  let needQueue = null;

  // Every ID in use is reported once per page, so that the app follows exactly what this page needs.
  function need(id) {
    if (requested.has(id) || !ENTITY_ID.test(id)) return;
    requested.add(id);
    if (!needQueue) {
      needQueue = new Set();
      queueMicrotask(() => {
        const ids = Array.from(needQueue);
        needQueue = null;
        send({ t: "need", ids });
      });
    }
    needQueue.add(id);
  }

  function changed(ids) {
    const due = new Set();
    for (const id of ids) for (const binding of bindings.get(id) || []) due.add(binding);
    for (const binding of due) {
      if (binding.node.isConnected) update(binding);
    }
  }

  function apply(message) {
    const touched = new Set();
    const before = new Map();
    for (const [id, reported] of Object.entries(message.changed || {})) {
      const entity = inert(reported);
      before.set(id, states.get(id));
      states.set(id, entity);
      remember(id, entity);
      const overlay = overlays.get(id);
      if (overlay && agrees(overlay, entity)) {
        clearTimeout(overlay.timer);
        overlays.delete(id);
      }
      touched.add(id);
    }
    for (const id of message.removed || []) {
      before.set(id, states.get(id));
      states.delete(id);
      touched.add(id);
    }
    if (message.missing) {
      const next = new Set(message.missing);
      for (const id of missing) if (!next.has(id)) touched.add(id);
      for (const id of next) if (!missing.has(id)) touched.add(id);
      missing.clear();
      for (const id of next) missing.add(id);
    }
    changed(touched);
    for (const id of touched) notify(id, before.get(id));
  }

  // Devices round what they are sent: a brightness of 128 may come back as 127, a color a few steps off.
  function agrees(overlay, entity) {
    const expected = overlay.entity.state;
    const numeric = expected !== "" && entity.state !== "" && !Number.isNaN(Number(expected)) && !Number.isNaN(Number(entity.state));
    if (numeric ? !near(Number(expected), Number(entity.state), 1) : expected !== entity.state) return false;
    return Object.entries(overlay.expected).every(([key, value]) => near(value, entity.attributes[key], 1));
  }

  function near(expected, actual, steps) {
    if (typeof expected === "number" && typeof actual === "number") {
      return Math.abs(actual - expected) <= Math.max(Number.isInteger(expected) ? steps : 0, Math.abs(expected) * 0.02);
    }
    if (Array.isArray(expected) && Array.isArray(actual) && expected.length === actual.length) {
      return expected.every((value, index) => near(value, actual[index], 3));
    }
    return format(actual) === format(expected);
  }

  // Entities are replaced, never changed, so each is stringified once; every script still gets its own copy.
  const texts = new WeakMap();

  function copy(entity) {
    if (!entity) return null;
    let text = texts.get(entity);
    if (text === undefined) {
      text = JSON.stringify(entity);
      texts.set(entity, text);
    }
    return JSON.parse(text);
  }

  function notify(id, previous) {
    const entity = current(id);
    for (const key of [id, "*"]) {
      for (const callback of listeners.get(key) || []) {
        try {
          callback(copy(entity), copy(previous));
        } catch (error) {
          reportError(error);
        }
      }
    }
  }

  function settle(message) {
    const pending = pendingCalls.get(message.id);
    if (!pending) return;
    pendingCalls.delete(message.id);
    if (message.ok) pending.resolve(message.response === undefined ? null : inert(message.response));
    else pending.reject(new Error(inert(message.error || "failed")));
  }

  // Edit mode: a frame over each module chooses it with a tap, and nothing on the page itself reacts.
  let editing = null;

  function edit(message) {
    if (!message.on) {
      if (!editing) return;
      cancelAnimationFrame(editing.frame);
      document.removeEventListener("touchmove", holdScroll);
      editing.layer.remove();
      for (const element of editing.unpinned) element.classList.remove("malu-unpinned");
      editing = null;
      document.documentElement.classList.remove("malu-editing");
      return;
    }
    if (!editing) {
      closePopups();
      // Outside the body, so that the page's own rules and observers leave it alone, and positioned on the document, so
      // that the frames scroll with the page as smoothly as the page itself.
      const layer = document.createElement("div");
      layer.id = "malu-edit";
      layer.addEventListener("click", (event) => {
        const frame = event.target instanceof Element && event.target.closest("[data-frame]");
        if (frame && performance.now() > quietUntil) chooseModule(frame.dataset.frame);
      });
      layer.addEventListener("pointerdown", holdCard);
      layer.addEventListener("keydown", (event) => {
        if ((event.key === "Enter" || event.key === " ") && event.target.dataset.frame) {
          event.preventDefault();
          event.target.click();
        }
      });
      document.documentElement.append(layer);
      // Only while editing: a touch listener that may cancel makes every scroll wait for the page's script.
      document.addEventListener("touchmove", holdScroll, { passive: false });
      editing = { layer, frames: new Map(), frame: 0, selected: null, unpinned: new Set(), checked: new WeakSet() };
      document.documentElement.classList.add("malu-editing");
      getSelection()?.removeAllRanges();
      follow();
    }
    const selected = message.selected || null;
    if (selected && selected !== editing.selected) bringIntoView(selected);
    editing.selected = selected;
  }

  // The chosen module scrolls into view above the app's sheet, which covers the lower part of the page. A hidden page,
  // such as one behind the card list, scrolls once it is visible again.
  function bringIntoView(id) {
    if (document.hidden) {
      document.addEventListener("visibilitychange", () => editing && editing.selected === id && bringIntoView(id), { once: true });
      return;
    }
    const section = document.getElementById(`module-${id}`);
    const box = section && bounds(section);
    if (!box || getComputedStyle(section.firstElementChild || section).position === "fixed") return;
    const top = innerHeight * 0.16 + NAME_ROOM;
    if (box.top >= top * 0.5 && box.bottom <= innerHeight * 0.45) return;
    scrollBy({ top: box.top - top, behavior: "smooth" });
  }

  // Frames stand OUTSET px outside their modules, with NAME_ROOM px above for the module's name.
  const OUTSET = 8;
  const NAME_ROOM = 32;

  function follow() {
    if (!editing) return;
    // Read all boxes first: a read after a frame moved would force another layout.
    const boxes = [];
    for (const section of root.children) {
      if (!section.hasAttribute("data-module")) continue;
      let box = bounds(section);
      if (box && !editing.checked.has(section)) {
        editing.checked.add(section);
        if (unpin(section)) box = bounds(section);
      }
      boxes.push([section, box]);
    }
    const scrolledX = scrollX;
    const scrolledY = scrollY;
    const seen = new Set();
    for (const [section, box] of boxes) {
      const id = section.id.replace(/^module-/, "");
      let frame = editing.frames.get(id);
      if (!box) {
        if (frame) frame.hidden = true;
        continue;
      }
      if (!frame) {
        frame = document.createElement("div");
        frame.className = "malu-frame";
        frame.dataset.frame = id;
        frame.setAttribute("role", "button");
        frame.setAttribute("tabindex", "0");
        frame.setAttribute("aria-label", section.dataset.module);
        const label = document.createElement("span");
        label.textContent = section.dataset.module;
        frame.append(label);
        editing.layer.append(frame);
        editing.frames.set(id, frame);
      }
      seen.add(id);
      frame.hidden = false;
      // A module fixed to the screen, such as a bar at its bottom, gets a fixed frame.
      frame.classList.toggle("malu-fixed", box.fixed);
      const x = (box.fixed ? box.left : box.left + scrolledX) - OUTSET;
      const y = (box.fixed ? box.top : box.top + scrolledY) - OUTSET;
      frame.style.transform = `translate(${x}px, ${y}px)`;
      frame.style.width = `${box.width + 2 * OUTSET}px`;
      frame.style.height = `${box.height + 2 * OUTSET}px`;
      frame.classList.toggle("malu-selected", id === editing.selected);
    }
    for (const [id, frame] of editing.frames) {
      if (seen.has(id)) continue;
      frame.remove();
      editing.frames.delete(id);
    }
    editing.frame = requestAnimationFrame(follow);
  }

  const fixedToScreen = (element) => getComputedStyle(element).position === "fixed";

  // While editing, a fixed or sticky module or child, such as a bar at the bottom, lies in the page flow so that it
  // covers no other module. Returns whether anything was unpinned.
  const PINNED = new Set(["fixed", "sticky"]);

  function unpin(section) {
    let any = false;
    for (const element of [section, ...section.children]) {
      if (element.hasAttribute("popover") || !PINNED.has(getComputedStyle(element).position)) continue;
      element.classList.add("malu-unpinned");
      editing.unpinned.add(element);
      any = true;
    }
    return any;
  }

  // A module's box on the screen, or the box around its children where it has none itself, and whether it is fixed
  // to the screen.
  function bounds(section) {
    const own = section.getBoundingClientRect();
    if (own.width && own.height) {
      return { left: own.left, top: own.top, right: own.right, bottom: own.bottom, width: own.width, height: own.height, fixed: fixedToScreen(section) };
    }
    let left = Infinity;
    let top = Infinity;
    let right = -Infinity;
    let bottom = -Infinity;
    let fixed = true;
    for (const child of section.children) {
      if (child.hasAttribute("popover")) continue;
      const box = child.getBoundingClientRect();
      if (!box.width || !box.height) continue;
      left = Math.min(left, box.left);
      top = Math.min(top, box.top);
      right = Math.max(right, box.right);
      bottom = Math.max(bottom, box.bottom);
      fixed = fixed && fixedToScreen(child);
    }
    return left === Infinity ? null : { left, top, right, bottom, width: right - left, height: bottom - top, fixed };
  }

  // While editing, nothing on the page reacts to a finger or a key; a tap in a module chooses it. Links to the page's
  // views are listed by name in the app's module actions, and the page follows one only from there.
  const LEADS = "a[href^='#'], [data-view-link]";
  // Gesture ends pass through while a card is held, so that the drag can end.
  const ENDS = new Set(["pointerup", "mouseup", "touchend"]);
  let leading = false;

  // Links hidden from view or from assistive technology are not offered.
  const shown = (element) => (typeof element.checkVisibility === "function" ? element.checkVisibility() : !element.closest("[hidden]"))
    && !element.closest("[aria-hidden='true']");

  function leadsOf(section) {
    const found = [];
    const seen = new Set();
    for (const lead of section.querySelectorAll(LEADS)) {
      if (lead.hasAttribute("data-action") || lead.closest(SETTINGS) || !shown(lead)) continue;
      const to = lead.dataset.viewLink ?? lead.getAttribute("href");
      // The link's label, or else its first line of text, such as the name on a room's card.
      const text = lead.innerText ?? lead.textContent;
      const name = (lead.getAttribute("aria-label") || lead.title || text.split("\n").map((line) => line.trim()).find(Boolean) || "").trim();
      if (!name || seen.has(to)) continue;
      seen.add(to);
      found.push({ lead, name });
    }
    return found;
  }

  function chooseModule(id) {
    const section = document.getElementById(`module-${id}`);
    send({ t: "module", id, leads: section ? leadsOf(section).map((each) => each.name) : [] });
  }

  // Follows a link chosen in the app's module actions, as a tap on it would.
  function lead(message) {
    const section = editing && document.getElementById(`module-${message.id}`);
    const chosen = section && leadsOf(section)[message.index];
    if (!chosen) return;
    leading = true;
    try {
      chosen.lead.click();
    } finally {
      leading = false;
    }
  }

  function stillWhileEdited(event) {
    if (!editing || !document.body || leading) return;
    const target = event.target instanceof Element ? event.target : event.target && event.target.parentElement;
    if (!target || !document.body.contains(target)) return;
    if (ENDS.has(event.type) && grab) return;
    event.stopImmediatePropagation();
    // Also keeps the long-press menu away.
    if (event.type === "contextmenu") event.preventDefault();
    if (event.type !== "click") return;
    event.preventDefault();
    const section = target.closest("[data-module]");
    if (section && section.parentElement === root && performance.now() > quietUntil) {
      chooseModule(section.id.replace(/^module-/, ""));
    }
  }

  for (const type of ["click", "dblclick", "auxclick", "contextmenu", "pointerdown", "pointerup", "mousedown", "mouseup",
    "touchstart", "touchend", "keydown", "keyup", "input", "change"]) {
    addEventListener(type, stillWhileEdited, { capture: true, passive: type === "touchstart" || type === "touchend" });
  }

  // Held for a moment, a card follows the finger and the others make room; dropped on the app's bin at the bottom, it
  // is removed.
  const HOLD_TO_DRAG = 380;
  const EDGE = 72;
  let grab = null;
  let quietUntil = 0;

  const inset = (side) => parseFloat(getComputedStyle(document.documentElement).getPropertyValue(`--malu-inset-${side}`)) || 0;
  const binTop = () => innerHeight - inset("bottom");

  function holdCard(event) {
    const frame = event.target instanceof Element && event.target.closest("[data-frame]");
    if (!frame || !event.isPrimary || event.button > 0) return;
    const held = { frame, id: frame.dataset.frame, pointer: event.pointerId, x: event.clientX, y: event.clientY, startX: event.clientX, startY: event.clientY };
    held.timer = setTimeout(() => liftCard(held), HOLD_TO_DRAG);
    grab = held;
  }

  function liftCard(held) {
    if (grab !== held || !editing) return;
    const section = document.getElementById(`module-${held.id}`);
    const box = section && section.getBoundingClientRect();
    // A module without a box of its own, such as a bar fixed to the screen, keeps its place.
    if (!box || !box.width || !box.height) {
      grab = null;
      return;
    }
    Object.assign(held, { section, lifted: true, moved: false, bin: false, offsetX: held.x - box.left, offsetY: held.y - box.top });
    section.classList.add("malu-lifted");
    getSelection()?.removeAllRanges();
    try {
      held.frame.setPointerCapture(held.pointer);
    } catch (error) {
      // The finger already left; the drop follows at once.
    }
    send({ t: "tap" });
    send({ t: "drag", phase: "start" });
    held.loop = requestAnimationFrame(() => glideCard(held));
  }

  // Where a card lies, without the shift that keeps it under the finger.
  function layoutBox(section) {
    const shift = section.style.translate;
    section.style.translate = "";
    const box = section.getBoundingClientRect();
    section.style.translate = shift;
    return box;
  }

  function cardAt(x, y, dragged) {
    for (const section of root.querySelectorAll(":scope > [data-module]:not([hidden])")) {
      if (section === dragged) continue;
      const box = section.getBoundingClientRect();
      if (!box.width || !box.height || x < box.left || x > box.right || y < box.top || y > box.bottom) continue;
      const wide = box.width > root.clientWidth * 0.6;
      return { section, after: wide ? y > box.top + box.height / 2 : x > box.left + box.width / 2 };
    }
    return null;
  }

  // The card moves in the document at once; the others animate from their old positions to their new ones.
  function reorderCards(held, before) {
    const others = Array.from(root.querySelectorAll(":scope > [data-module]:not([hidden])")).filter((section) => section !== held.section);
    const from = new Map(others.map((section) => [section, section.getBoundingClientRect()]));
    for (const section of others) for (const animation of section.getAnimations()) animation.cancel();
    root.insertBefore(held.section, before);
    for (const section of others) {
      const was = from.get(section);
      const now = section.getBoundingClientRect();
      const dx = was.left - now.left;
      const dy = was.top - now.top;
      if (dx || dy) section.animate([{ translate: `${dx}px ${dy}px` }, { translate: "0 0" }], { duration: 200, easing: "cubic-bezier(0.2, 0, 0, 1)" });
    }
    held.moved = true;
  }

  function placeCard(held) {
    const section = held.section;
    const target = cardAt(held.x, held.y, section);
    if (target) {
      const before = target.after ? target.section.nextElementSibling : target.section;
      if (before !== section && section.nextElementSibling !== before) reorderCards(held, before);
    }
    const box = layoutBox(section);
    section.style.translate = `${held.x - held.offsetX - box.left}px ${held.y - held.offsetY - box.top}px`;
    const bin = held.y > binTop();
    if (bin !== held.bin) {
      held.bin = bin;
      section.classList.toggle("malu-binned", bin);
      send({ t: "drag", phase: "over", bin });
    }
  }

  // Near the top or the bottom the page scrolls along, faster the closer the finger is to the edge.
  function glideCard(held) {
    if (grab !== held) return;
    const top = inset("top") + EDGE;
    const bottom = binTop() - EDGE;
    let speed = 0;
    if (held.y < top) speed = -Math.ceil((top - held.y) / 5);
    else if (held.y > bottom && !held.bin) speed = Math.ceil((held.y - bottom) / 5);
    if (speed) {
      const before = scrollY;
      scrollBy(0, speed);
      if (scrollY !== before) placeCard(held);
    }
    held.loop = requestAnimationFrame(() => glideCard(held));
  }

  function dropCard(event, cancelled) {
    const held = grab;
    if (!held || event.pointerId !== held.pointer) return;
    grab = null;
    clearTimeout(held.timer);
    if (!held.lifted) return;
    cancelAnimationFrame(held.loop);
    // The click that ends a drag does not open the card's actions.
    quietUntil = performance.now() + 300;
    const section = held.section;
    section.classList.remove("malu-lifted", "malu-binned");
    if (held.bin && !cancelled) {
      section.hidden = true;
      section.style.translate = "";
      send({ t: "remove", id: held.id });
    } else {
      const shift = section.style.translate;
      section.style.translate = "";
      if (shift) section.animate([{ translate: shift }, { translate: "0 0" }], { duration: 180, easing: "cubic-bezier(0.2, 0, 0, 1)" });
      if (held.moved) send({ t: "order", ids: Array.from(root.querySelectorAll(":scope > [data-module]"), (each) => each.id.replace(/^module-/, "")) });
    }
    send({ t: "drag", phase: "end" });
  }

  addEventListener("pointermove", (event) => {
    const held = grab;
    if (!held || event.pointerId !== held.pointer) return;
    if (!held.lifted) {
      // A finger that moves before the card lifts scrolls the page.
      if (Math.hypot(event.clientX - held.startX, event.clientY - held.startY) > 10) {
        clearTimeout(held.timer);
        grab = null;
      }
      return;
    }
    held.x = event.clientX;
    held.y = event.clientY;
    placeCard(held);
  });
  addEventListener("pointerup", (event) => dropCard(event, false));
  addEventListener("pointercancel", (event) => dropCard(event, true));
  // A lifted card takes the finger: the page does not scroll under it, and no menu comes up.
  const holdScroll = (event) => {
    if (grab && grab.lifted) event.preventDefault();
  };
  addEventListener("contextmenu", (event) => {
    if (editing) event.preventDefault();
  });
  // A long press must not start a text selection that the drag would stretch.
  document.addEventListener("selectstart", (event) => {
    if (editing) event.preventDefault();
  });

  if (native) {
    native.onmessage = (event) => {
      const message = JSON.parse(event.data);
      if (message.t === "states") {
        apply(message);
        if (performance.now() - revealedAt < SETTLING) settleTransitions();
      } else if (message.t === "result") settle(message);
      else if (message.t === "editing") edit(message);
      else if (message.t === "scroll") scrollTo({ top: message.top, behavior: "instant" });
      else if (message.t === "close") closePopups();
      else if (message.t === "back") back();
      else if (message.t === "lead") lead(message);
    };
  }

  // The app's back key while the page shows a view of its own: the page's script may handle it first, for example to
  // return to the previous view; otherwise the page returns to its start.
  function back() {
    if (dispatchEvent(new Event("malu-back", { cancelable: true }))) location.replace("#");
  }

  function reportError(error, source, line) {
    const refusal = error && error.malu;
    if (refusal) {
      if (refusal.reported) return;
      refusal.reported = true;
      send({ t: "problem", code: refusal.code, detail: refusal.detail, message: refusal.message });
      return;
    }
    send({
      t: "error",
      source: source || "",
      line: line || 0,
      message: String(error && error.message ? error.message : error),
    });
  }

  window.addEventListener("error", (event) => {
    if (event.target !== window) return;
    reportError(event.error || event.message, event.filename, event.lineno);
  });
  window.addEventListener("unhandledrejection", (event) => reportError(event.reason));

  // An error that also carries the problem the app shows, in the user's language, if no script catches it.
  function refused(Type, text, code, detail, message) {
    return Object.assign(new Type(text), { malu: { code, detail: String(detail), message: message || "", reported: false } });
  }

  function checkId(id) {
    if (typeof id !== "string" || !ENTITY_ID.test(id)) throw refused(TypeError, `Not an entity ID: ${id}`, "entity_id", id);
    need(id);
    return id;
  }

  window.ha = Object.freeze({
    state(id) {
      const entity = current(checkId(id));
      return entity ? entity.state : undefined;
    },
    attr(id, name) {
      const entity = current(checkId(id));
      return entity ? entity.attributes[name] : undefined;
    },
    entity(id) {
      return copy(current(checkId(id)));
    },
    // Text that does not come through ha, such as a feed's, may hold placeholders too; written into the page as
    // returned here, it stays what it says.
    literal(text) {
      return inert(String(text));
    },
    // An address for src or href, from ha or from elsewhere, as literal gives it, if it leads to the web: any other,
    // such as a javascript: address, would run in the page, an iframe's at once and a link's on a tap.
    address(text) {
      const value = String(text);
      let url;
      try {
        url = new URL(value, document.baseURI);
      } catch (error) {
        return "";
      }
      return url.protocol === "https:" || url.protocol === "http:" ? inert(value) : "";
    },
    call(action, data, target) {
      if (typeof action !== "string" || !ACTION.test(action)) {
        return Promise.reject(refused(TypeError, `Not an action: ${action}`, "action", action));
      }
      // The preview reloads while the user types, so a script must not switch devices on every keystroke. Actions
      // that only read, such as a forecast, may run.
      if (initial.preview && !READ_ONLY.has(action) && !(navigator.userActivation && navigator.userActivation.isActive)) {
        const error = refused(Error, `Runs in the preview only after a tap: ${action}`, "preview", action);
        reportError(error);
        return Promise.reject(error);
      }
      const params = data && typeof data === "object" && !Array.isArray(data) ? data : {};
      const undo = predictAll((target && target.entity_id) || params.entity_id, action, params);
      return call(action, data, target).then(
        (response) => {
          undo.settle();
          return response;
        },
        (error) => {
          undo.revert();
          throw refused(Error, `${action}: ${error.message}`, "failed", action, error.message);
        },
      );
    },
    areas() {
      return read("areas").then(
        (areas) => (Array.isArray(areas) ? areas : []),
        (error) => {
          throw refused(Error, `areas: ${error.message}`, "failed", "areas", error.message);
        },
      );
    },
    history(ids, hours) {
      const list = (Array.isArray(ids) ? ids : [ids]).map(checkId);
      const span = Math.min(Math.max(Number(hours) || 24, 1), HISTORY_HOURS);
      return read("history", { ids: list, hours: span }).then(
        (answer) => {
          const past = {};
          for (const id of list) {
            past[id] = (Array.isArray(answer && answer[id]) ? answer[id] : []).map((entry) => ({
              state: String(entry.s ?? entry.state ?? ""),
              at: Math.round(Number(entry.lu ?? entry.lc ?? 0) * 1000),
            }));
          }
          return past;
        },
        (error) => {
          throw refused(Error, `history: ${error.message}`, "failed", "history", error.message);
        },
      );
    },
    scene(id) {
      if (!checkId(id).startsWith("scene.")) return Promise.reject(refused(TypeError, `Not a scene: ${id}`, "entity_id", id));
      return read("scene", { scene: id }).then(
        (entities) => (entities && typeof entities === "object" && !Array.isArray(entities) ? entities : null),
        (error) => {
          throw refused(Error, `${id}: ${error.message}`, "failed", id, error.message);
        },
      );
    },
    on(ids, callback) {
      const list = (Array.isArray(ids) ? ids : [ids]).map((id) => (id === "*" ? id : checkId(id)));
      for (const id of list) {
        if (!listeners.has(id)) listeners.set(id, new Set());
        listeners.get(id).add(callback);
      }
      return () => list.forEach((id) => listeners.get(id)?.delete(callback));
    },
    // The haptic tick of a tap on an action, for buttons the page's own script handles; only right after a touch, so
    // that no script ticks on its own, and not while editing.
    haptic() {
      if (!editing && (!navigator.userActivation || navigator.userActivation.isActive)) send({ t: "tap" });
    },
  });

  // Each module is parsed on its own, so that an unclosed comment or tag cannot swallow the modules after it.
  function insertModules() {
    const sections = Array.from(root.children).filter((element) => element.hasAttribute("data-module"));
    (initial.modules || []).forEach((html, index) => {
      const section = sections[index];
      if (!section) return;
      const range = document.createRange();
      range.selectNodeContents(section);
      section.append(range.createContextualFragment(html));
    });
  }

  // Module scripts run after the page was parsed, where document.write would replace the whole dashboard.
  const write = (text) => {
    const script = document.currentScript;
    if (script && root && root.contains(script)) script.insertAdjacentHTML("beforebegin", text);
  };
  document.write = (...parts) => write(parts.join(""));
  document.writeln = (...parts) => write(`${parts.join("")}\n`);

  const observer = new MutationObserver((records) => {
    for (const record of records) {
      if (record.type === "attributes") {
        if (record.attributeName === "hidden" && waiting.has(record.target)) {
          if (!record.target.hidden) wake(record.target);
        } else if (record.target.isConnected) {
          attributeChanged(record.target, record.attributeName);
        }
      } else if (record.type === "characterData") {
        if (record.target.isConnected && bound.has(record.target)) textChanged(record.target);
      } else {
        for (const node of record.removedNodes) {
          if (node.isConnected) continue;
          waiting.delete(node);
          unbindTree(node);
        }
        for (const node of record.addedNodes) if (node.isConnected) bindTree(node);
        if (record.target instanceof Element && record.target.isConnected) resyncValue(record.target.closest("select"));
      }
    }
    if (ownSettings !== null && touchesSettings(records)) reportSettings();
    // Once the look has been reported, a module's stylesheet may change it.
    if (lookSent !== null && records.some(restyles)) lookLater();
  });

  // A module whose first element has data-view shows only in those views; #name picks the view, else the first link
  // with data-view-link. Hidden modules stay unbound until shown or until the page is idle, so large pages open fast.
  const waiting = new Set();
  const passWaiting = (node) => (waiting.has(node) ? NodeFilter.FILTER_REJECT : NodeFilter.FILTER_ACCEPT);

  function waitsUnbound(node) {
    if (!waiting.size) return false;
    const element = node.nodeType === Node.ELEMENT_NODE ? node : node.parentElement;
    const section = element && element.closest("[data-module]");
    return Boolean(section) && waiting.has(section);
  }

  function wake(section) {
    if (!waiting.delete(section)) return;
    if (section.isConnected) bindTree(section);
  }

  function viewInSight() {
    const names = [...new Set(Array.from(document.querySelectorAll("[data-view-link]"), (link) => link.dataset.viewLink))];
    if (!names.length) return null;
    let named = location.hash.slice(1);
    try {
      named = decodeURIComponent(named);
    } catch (error) {
      named = "";
    }
    return names.includes(named) ? named : names[0];
  }

  function showView(holding) {
    const name = viewInSight();
    if (name === null) return;
    for (const section of root.querySelectorAll(":scope > [data-module]")) {
      const tagged = section.querySelector(":scope > [data-view]");
      const hide = Boolean(tagged) && !tagged.dataset.view.split(/\s+/).includes(name);
      if (section.hidden !== hide) section.hidden = hide;
      if (hide && holding) waiting.add(section);
      else if (!hide) wake(section);
    }
  }

  function wakeWhenIdle() {
    if (!waiting.size) return;
    const idle = window.requestIdleCallback || ((callback) => setTimeout(() => callback({ didTimeout: true, timeRemaining: () => 0 }), 100));
    idle((deadline) => {
      for (const section of waiting) {
        wake(section);
        if (deadline.timeRemaining() < IDLE_LEFT) break;
      }
      wakeWhenIdle();
    }, { timeout: IDLE_WAIT });
  }

  // Binding starts once the document is parsed, ahead of deferred scripts, so that they find the page live.
  function start() {
    if (root) return;
    root = document.querySelector("[data-malu-root]") || document.body;
    insertModules();
    showView(true);
    // What scripts add outside the board, such as a dialog on the body, follows the same rules as the modules.
    bindTree(document.body);
    observer.observe(document.body, { childList: true, subtree: true, attributes: true, characterData: true });
  }

  // While the page shows a view of its own (#name), the app's back key returns it to its start before leaving.
  const away = () => location.hash.length > 1;
  addEventListener("hashchange", () => {
    if (root) showView(false);
    send({ t: "view", away: away() });
  });

  // A transition plays a change as it happens. What the first render and the first live values change is no change to
  // watch: played as the page appears, it would look like a second load. Those transitions end at once; the board's
  // own fade plays on, except on the page the app opens with.
  function settleTransitions(again = true) {
    if (!document.getAnimations) return;
    for (const animation of document.getAnimations()) {
      if (animation instanceof CSSTransition && (opening || animation.effect?.target !== root)) animation.finish();
    }
    // A script may draw what it was told in the next frame.
    if (again) requestAnimationFrame(() => settleTransitions(false));
  }

  // The pictures in sight that are still on their way. A page that appeared without them would change a moment later.
  function picturesInSight() {
    return Array.from(document.images).filter((picture) => {
      if (picture.complete) return false;
      const box = picture.getBoundingClientRect();
      return box.width > 0 && box.height > 0 && box.bottom > 0 && box.right > 0 && box.top < innerHeight && box.left < innerWidth;
    });
  }

  // The page appears once the document and its scripts are through, and the pictures in sight with them, should they
  // come within PICTURE_WAIT.
  function reveal() {
    start();
    const pictures = picturesInSight();
    if (!pictures.length) return appear();
    let hidden = true;
    const show = () => {
      if (!hidden) return;
      hidden = false;
      appear();
    };
    let left = pictures.length;
    const arrived = () => {
      left -= 1;
      if (!left) show();
    };
    for (const picture of pictures) {
      picture.addEventListener("load", arrived, { once: true });
      picture.addEventListener("error", arrived, { once: true });
    }
    setTimeout(show, PICTURE_WAIT);
  }

  function appear() {
    document.documentElement.classList.add("malu-ready");
    revealedAt = performance.now();
    settleTransitions();
    ownSettings = hasOwnSettings();
    send({ t: "ready", background: getComputedStyle(document.body).backgroundColor, away: away(), settings: ownSettings });
    reportLook();
    watchLook();
    wakeWhenIdle();
  }

  if (document.readyState === "loading") {
    document.addEventListener("readystatechange", start, { once: true });
    document.addEventListener("DOMContentLoaded", reveal, { once: true });
  } else {
    reveal();
  }
})();
