"use strict";
(() => {
  const ENTITY_ID = /^[a-z_][a-z0-9_]*\.[a-z0-9_]+$/;
  const ACTION = /^[a-z_][a-z0-9_]*\.[a-z0-9_]+$/;
  const PLACEHOLDER = /\{\{\s*([^{}]*?)\s*\}\}/g;
  const INACTIVE = new Set(["off", "closed", "locked", "idle", "standby", "paused", "docked", "not_home",
    "disarmed", "unavailable", "unknown", "false", "0", ""]);
  const SLIDER_INTERVAL = 250;
  const ECHO_GRACE = 1500;
  const OPTIMISTIC_TIMEOUT = 5000;
  const ERROR_FLAG_TIME = 2500;

  const native = window.balmNative;
  const send = (message) => native && native.postMessage(JSON.stringify(message));

  const states = new Map();
  const missing = new Set();
  const overlays = new Map();
  const requested = new Set();
  const bindings = new Map();
  const listeners = new Map();
  const bound = new WeakSet();
  const elementBindings = new WeakMap();
  const locks = new WeakMap();
  const pendingCalls = new Map();
  let callId = 0;

  const current = (id) => (overlays.has(id) ? overlays.get(id).entity : states.get(id));

  // Placeholders

  function parse(source) {
    const parts = [];
    const ids = new Set();
    let last = 0;
    for (const match of source.matchAll(PLACEHOLDER)) {
      const path = match[1].split(".");
      const id = path.length >= 2 ? `${path[0]}.${path[1]}` : "";
      if (!ENTITY_ID.test(id) || path.slice(2).some((key) => key === "")) continue;
      if (match.index > last) parts.push(source.slice(last, match.index));
      parts.push({ id, path: path.slice(2), source: match[0] });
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

  function resolve(ref) {
    const entity = current(ref.id);
    if (!entity) return missing.has(ref.id) ? `⚠ ${ref.source.slice(2, -2).trim()}` : "";
    if (!ref.path.length) return entity.state;
    let value = entity.attributes;
    for (const key of ref.path) {
      if (value === undefined || value === null) break;
      value = value[key];
    }
    return format(value);
  }

  const render = (template) => template.parts.map((part) => (typeof part === "string" ? part : resolve(part))).join("");

  // Bindings

  function register(binding, ids) {
    for (const id of ids) {
      if (!bindings.has(id)) bindings.set(id, new Set());
      bindings.get(id).add(binding);
      need(id);
    }
    binding.ids = ids;
    const node = binding.node;
    if (!elementBindings.has(node)) elementBindings.set(node, []);
    elementBindings.get(node).push(binding);
    update(binding);
  }

  function unregister(node) {
    for (const binding of elementBindings.get(node) || []) {
      for (const id of binding.ids) bindings.get(id)?.delete(binding);
    }
    elementBindings.delete(node);
    bound.delete(node);
  }

  function bindText(node) {
    if (bound.has(node)) return;
    bound.add(node);
    const parent = node.parentNode;
    if (!parent || parent.nodeName === "SCRIPT" || !node.data.includes("{{")) return;
    const template = parse(node.data);
    if (template) register({ kind: "text", node, template }, template.ids);
  }

  function bindElement(element) {
    if (bound.has(element)) return;
    bound.add(element);
    for (const attribute of Array.from(element.attributes)) {
      if (!attribute.value.includes("{{")) continue;
      const template = parse(attribute.value);
      if (template) register({ kind: "attribute", node: element, name: attribute.name, template }, template.ids);
    }
    const id = (element.getAttribute("data-entity") || "").trim();
    if (id) register({ kind: "entity", node: element, id }, new Set([id]));
    if (element.hasAttribute("data-action") && !isNativelyInteractive(element)) {
      if (!element.hasAttribute("role")) element.setAttribute("role", "button");
      if (!element.hasAttribute("tabindex")) element.setAttribute("tabindex", "0");
    }
  }

  function bindTree(root) {
    if (root.nodeType === Node.TEXT_NODE) return bindText(root);
    if (root.nodeType !== Node.ELEMENT_NODE) return;
    bindElement(root);
    const walker = document.createTreeWalker(root, NodeFilter.SHOW_ELEMENT | NodeFilter.SHOW_TEXT);
    for (let node = walker.nextNode(); node; node = walker.nextNode()) {
      if (node.nodeType === Node.TEXT_NODE) bindText(node);
      else bindElement(node);
    }
  }

  function unbindTree(root) {
    if (root.nodeType !== Node.ELEMENT_NODE) return unregister(root);
    unregister(root);
    const walker = document.createTreeWalker(root, NodeFilter.SHOW_ELEMENT | NodeFilter.SHOW_TEXT);
    for (let node = walker.nextNode(); node; node = walker.nextNode()) unregister(node);
  }

  function update(binding) {
    const node = binding.node;
    if (binding.kind === "text") {
      const text = render(binding.template);
      if (node.data !== text) node.data = text;
      if (node.parentNode && node.parentNode.nodeName === "TEXTAREA") syncControl(node.parentNode, "value", text);
    } else if (binding.kind === "attribute") {
      const value = render(binding.template);
      if (node.getAttribute(binding.name) !== value) node.setAttribute(binding.name, value);
      if (binding.name === "data-entity") rebindEntity(node);
      else if (binding.name === "value") syncControl(node, "value", value);
    } else {
      const entity = current(binding.id);
      const state = entity ? entity.state : missing.has(binding.id) ? "missing" : null;
      if (state === null) node.removeAttribute("data-state");
      else if (node.getAttribute("data-state") !== state) node.setAttribute("data-state", state);
      if (entity) syncFromState(node, entity.state);
    }
  }

  function rebindEntity(element) {
    const id = (element.getAttribute("data-entity") || "").trim();
    const list = elementBindings.get(element) || [];
    const old = list.find((binding) => binding.kind === "entity");
    if (old && old.id === id) return;
    if (old) {
      for (const key of old.ids) bindings.get(key)?.delete(old);
      list.splice(list.indexOf(old), 1);
    }
    if (id) register({ kind: "entity", node: element, id }, new Set([id]));
  }

  const hasTemplate = (element, name) =>
    (elementBindings.get(element) || []).some((binding) => binding.kind === "attribute" && binding.name === name);

  // Form controls show the state, but never while someone is using them.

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

  function syncControl(element, property, value) {
    if (!isControl(element)) return;
    if (isLocked(element)) {
      element.balmDeferred = true;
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
    locks.set(element, duration === Infinity ? Infinity : performance.now() + duration);
    if (duration !== Infinity) setTimeout(() => release(element), duration + 20);
  }

  function release(element) {
    if (isLocked(element)) return;
    locks.delete(element);
    if (!element.balmDeferred) return;
    element.balmDeferred = false;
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
  document.addEventListener("focusout", (event) => {
    if (isControl(event.target) && event.target !== pressed) lock(event.target, 300);
  });

  // Actions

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
        if (value === undefined) throw new Error("$value");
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
    if (source === null || source.trim() === "") return {};
    let params;
    try {
      params = JSON.parse(substituteValue(source, valueOf(element)));
    } catch (error) {
      throw Object.assign(new Error(error.message === "$value" ? "value" : error.message), { code: "params" });
    }
    if (params === null || typeof params !== "object" || Array.isArray(params)) {
      throw Object.assign(new Error("object"), { code: "params" });
    }
    return params;
  }

  function problem(element, code, detail) {
    if (element) {
      element.setAttribute("data-error", code);
      clearTimeout(element.balmErrorTimer);
      element.balmErrorTimer = setTimeout(() => element.removeAttribute("data-error"), ERROR_FLAG_TIME);
    }
    send({ t: "problem", code, detail: String(detail) });
  }

  function invoke(element, tapped) {
    const action = (element.getAttribute("data-action") || "").trim();
    const id = (element.getAttribute("data-entity") || "").trim();
    if (!ACTION.test(action)) return problem(element, "action", action);
    if (id) {
      if (!ENTITY_ID.test(id) || missing.has(id)) return problem(element, "entity", id);
      if (current(id)?.state === "unavailable") return problem(element, "unavailable", id);
    }
    let params;
    try {
      params = readParams(element);
    } catch (error) {
      return problem(element, "params", `${action}: ${error.message}`);
    }
    const target = id && !("entity_id" in params) && !("target" in params) ? { entity_id: id } : undefined;
    element.setAttribute("data-pending", "");
    if (tapped) send({ t: "tap" });
    const undo = id ? predict(id, action, params) : null;
    call(action, params, target).then(
      () => {
        element.removeAttribute("data-pending");
        if (undo) undo.settle();
      },
      (error) => {
        element.removeAttribute("data-pending");
        if (undo) undo.revert();
        problem(element, "failed", `${action}: ${error.message}`);
      },
    );
  }

  // The tapped element shows the expected state at once; the server's next word replaces it.
  function predict(id, action, params) {
    const entity = current(id);
    if (!entity || (entity.state !== "on" && entity.state !== "off")) return null;
    const service = action.split(".")[1];
    let state;
    if (service === "toggle") state = entity.state === "on" ? "off" : "on";
    else if (service === "turn_on") state = "on";
    else if (service === "turn_off") state = "off";
    else return null;
    const attributes = { ...entity.attributes };
    if (state === "on") for (const key of Object.keys(params)) if (key in attributes) attributes[key] = params[key];
    const expected = {};
    if (state === "on") for (const key of Object.keys(params)) if (key in attributes) expected[key] = params[key];
    const overlay = { entity: { ...entity, state, attributes }, expected, timer: 0 };
    const drop = () => {
      if (overlays.get(id) !== overlay) return;
      overlays.delete(id);
      changed([id]);
    };
    overlay.timer = setTimeout(drop, OPTIMISTIC_TIMEOUT);
    overlays.set(id, overlay);
    changed([id]);
    return {
      settle() {
        clearTimeout(overlay.timer);
        overlay.timer = setTimeout(drop, ECHO_GRACE);
      },
      revert() {
        clearTimeout(overlay.timer);
        drop();
      },
    };
  }

  function call(action, data, target) {
    return new Promise((resolve, reject) => {
      const id = ++callId;
      pendingCalls.set(id, { resolve, reject });
      send({ t: "call", id, action, data: data || {}, target: target || null });
    });
  }

  const sliders = new WeakMap();

  function slide(element) {
    let slider = sliders.get(element);
    if (!slider) {
      slider = { last: 0, timer: 0, sent: undefined };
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
  document.addEventListener("change", (event) => {
    const element = event.target;
    if (!(element instanceof Element) || !element.hasAttribute("data-action") || !isControl(element)) return;
    lock(element, ECHO_GRACE);
    if (element.type === "range") settleSlider(element);
    else invoke(element, element.type === "checkbox" || element.type === "radio");
  });
  document.addEventListener("submit", (event) => event.preventDefault());

  // Older WebViews lack the popover attribute; this covers its declarative use.
  if (!("popover" in HTMLElement.prototype)) {
    document.documentElement.classList.add("balm-popover-fallback");
    const shown = new Set();
    const isAuto = (element) => element.getAttribute("popover") !== "manual";
    const hide = (element) => {
      element.classList.remove("balm-popover-open");
      shown.delete(element);
    };
    const show = (element) => {
      for (const other of shown) if (isAuto(other) && isAuto(element) && !other.contains(element)) hide(other);
      element.classList.add("balm-popover-open");
      shown.add(element);
    };
    document.addEventListener("click", (event) => {
      const invoker = event.target instanceof Element && event.target.closest("[popovertarget]");
      const target = invoker && document.getElementById(invoker.getAttribute("popovertarget"));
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

  // State flow

  let needQueue = null;

  function need(id) {
    if (states.has(id) || missing.has(id) || requested.has(id) || !ENTITY_ID.test(id)) return;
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
    for (const [id, entity] of Object.entries(message.changed || {})) {
      before.set(id, states.get(id));
      states.set(id, entity);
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

  function agrees(overlay, entity) {
    if (overlay.entity.state !== entity.state) return false;
    return Object.entries(overlay.expected).every(([key, value]) => format(entity.attributes[key]) === format(value));
  }

  const copy = (entity) => (entity ? JSON.parse(JSON.stringify(entity)) : null);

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
    if (message.ok) pending.resolve(message.response === undefined ? null : message.response);
    else pending.reject(new Error(message.error || "failed"));
  }

  if (native) {
    native.onmessage = (event) => {
      const message = JSON.parse(event.data);
      if (message.t === "states") apply(message);
      else if (message.t === "result") settle(message);
    };
  }

  function reportError(error, source, line, column) {
    send({
      t: "error",
      source: source || "",
      line: line || 0,
      column: column || 0,
      message: String(error && error.message ? error.message : error),
    });
  }

  window.addEventListener("error", (event) => {
    if (event.target !== window) return;
    reportError(event.error || event.message, event.filename, event.lineno, event.colno);
  });
  window.addEventListener("unhandledrejection", (event) => reportError(event.reason));

  function checkId(id) {
    if (typeof id !== "string" || !ENTITY_ID.test(id)) throw new TypeError(`Not an entity ID: ${id}`);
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
      const entity = current(checkId(id));
      return copy(entity);
    },
    call(action, data, target) {
      if (typeof action !== "string" || !ACTION.test(action)) {
        return Promise.reject(new TypeError(`Not an action: ${action}`));
      }
      // The preview reloads while the user types; a script must not switch the house on every keystroke.
      if (initial.preview && !(navigator.userActivation && navigator.userActivation.isActive)) {
        send({ t: "problem", code: "preview", detail: action });
        return Promise.reject(new Error(`Only after a tap in the preview: ${action}`));
      }
      return call(action, data, target);
    },
    on(ids, callback) {
      const list = (Array.isArray(ids) ? ids : [ids]).map((id) => (id === "*" ? id : checkId(id)));
      for (const id of list) {
        if (!listeners.has(id)) listeners.set(id, new Set());
        listeners.get(id).add(callback);
      }
      return () => list.forEach((id) => listeners.get(id)?.delete(callback));
    },
  });

  // Boot

  const boot = document.getElementById("balm-boot");
  const initial = boot ? JSON.parse(boot.textContent) : {};
  for (const [id, entity] of Object.entries(initial.states || {})) states.set(id, entity);
  for (const id of initial.missing || []) missing.add(id);

  const root = document.querySelector("[data-balm-root]") || document.body;
  bindTree(root);
  new MutationObserver((records) => {
    for (const record of records) {
      for (const node of record.removedNodes) if (!node.isConnected) unbindTree(node);
      for (const node of record.addedNodes) if (node.isConnected) bindTree(node);
    }
  }).observe(root, { childList: true, subtree: true });

  const reveal = () => {
    document.documentElement.classList.add("balm-ready");
    send({ t: "ready", background: getComputedStyle(document.body).backgroundColor });
  };
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", reveal, { once: true });
  else reveal();
})();
