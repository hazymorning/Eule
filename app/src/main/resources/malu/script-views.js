// Malu script: views. The start view and what belongs to it: the day and the climate in the greeting, the people, the
// weather, the cameras, the rooms' pictures, the scenes' colors and the favorites. Runs with the Malu script's core,
// whichever of the two comes first on the page.
(window.maluStyle ??= []).push((style) => {
  const { ACTIVE, SAND, T, TINTS, WEATHER, all, clamp, clock, colorOf, degrees, domainOf, esc, exists, friendly, gradient, html, later, listOf, mix, moment, number, onServer, percent, quiet, setPicture, setText, startView, today, valid, word, names, offer } = style;


  // A scene's state is when it last ran; the one started last today shows as on.
  function scenes(row) {
    const started = all("[data-entity]", row).map((scene) => ({ scene, at: new Date(ha.state(scene.dataset.entity)) }));
    const latest = started.filter(({ at }) => at.toDateString() === new Date().toDateString()).sort((a, b) => b.at - a.at)[0];
    for (const { scene } of started) scene.classList.toggle("on", scene === latest?.scene);
  }

  // Where each band of T.bands begins, in degrees Celsius, and the color of its temperature.
  const BANDS = [-Infinity, 17, 18, 19, 19.5, 22, 23.5, 26];
  const TONES = ["cold", "cold", "cold", "cold", "mild", "mild", "warm", "hot"];

  // Line 2 of the greeting is the first entry that holds; it never judges the temperature, so that it suits any line 1.
  // Missing readings are NaN, and every comparison with NaN is false.
  const AROUND = [
    { key: "window", when: (s) => s.window, say: () => T.window },
    { key: "air", when: (s) => s.humidity >= 70, say: () => T.air },
    { key: "vacuum", when: (s) => s.vacuum, say: (s) => T.cleaning(s.vacuum) },
    { key: "away", when: (s) => s.away, say: () => T.away },
    { key: "dry", when: (s) => s.humidity < 40, say: (s) => T.dry(percent(s.humidity)) },
    { key: "humid", when: (s) => s.humidity > 60, say: (s) => T.humid(percent(s.humidity)) },
    { key: "outside", when: (s) => s.outside <= 0 || s.outside >= 30, say: (s) => T.outside(degrees(s.outsideShown)) },
    { key: "humidity", when: (s) => !isNaN(s.humidity), say: (s) => T.humidity(percent(s.humidity)) },
    { key: "home", when: () => true, say: (s) => T.home(s.home) },
  ];
  // Another part, such as one of the person's own, adds an entry before the one named, or before the last.
  const around = (entry, before = "home") => {
    const at = AROUND.findIndex((each) => each.key === before);
    AROUND.splice(at < 0 ? AROUND.length - 1 : at, 0, entry);
    later();
  };
  offer("greeting", { around });

  const celsius = (value, unit) => (/F$/i.test(String(unit ?? "")) ? ((value - 32) * 5) / 9 : value);
  // Values are compared as they show, to a tenth of a degree and a whole percent, so that the same display always
  // makes the same sentence.
  const tenth = (value) => Math.round(value * 10) / 10 + 0;
  const average = (values) => (values.length ? values.reduce((sum, value) => sum + value, 0) / values.length : NaN);
  // Readings outside 5 to 40 °C, such as from a fridge, do not count.
  function indoor(heading) {
    const readings = listOf(heading.dataset.temperature).filter(exists)
      .map((id) => ({ value: number(ha.state(id)), unit: ha.attr(id, "unit_of_measurement") }))
      .filter(({ value }) => value !== null)
      .filter(({ value, unit }) => celsius(value, unit) >= 5 && celsius(value, unit) <= 40);
    if (!readings.length) return null;
    const mean = average(readings.map(({ value, unit }) => celsius(value, unit)));
    const fahrenheit = /F$/i.test(String(readings[0].unit ?? ""));
    const shown = tenth(fahrenheit ? mean * 1.8 + 32 : mean);
    return { shown, celsius: fahrenheit ? (shown - 32) / 1.8 : shown };
  }
  function circumstances(heading) {
    const states = (key) => listOf(heading.dataset[key]).filter(exists).map((id) => ha.state(id));
    const humidity = average(listOf(heading.dataset.humidity).filter(exists).map((id) => number(ha.state(id))).filter((value) => value !== null));
    const cleaning = listOf(heading.dataset.vacuums).find((id) => exists(id) && ha.state(id) === "cleaning");
    const people = states("people");
    // Outside is the temperature of a weather entity, or a sensor's own.
    const [weather] = listOf(heading.dataset.outside).filter(exists);
    const sensor = weather && domainOf(weather) !== "weather";
    const outside = weather ? number(sensor ? ha.state(weather) : ha.attr(weather, "temperature")) : null;
    const outsideShown = outside === null ? NaN : tenth(outside);
    return {
      window: states("windows").includes("on"),
      humidity: isNaN(humidity) ? NaN : Math.round(humidity) + 0,
      vacuum: cleaning ? String(friendly(cleaning)) : "",
      away: people.length > 0 && people.every((state) => !["home", "unknown", "unavailable"].includes(state)),
      outside: isNaN(outsideShown) ? NaN : celsius(outsideShown, ha.attr(weather, sensor ? "unit_of_measurement" : "temperature_unit")),
      outsideShown,
      home: heading.dataset.home || "",
    };
  }

  // The greeting is written again when an entity it names changes, and on every pass for the whole page, which comes at
  // least every half minute and keeps the day and the time of an event current.
  function greet(only) {
    for (const line of all("[data-today]")) {
      if (only && !names(line, only)) continue;
      const calendar = valid(line.dataset.today) ? ha.entity(line.dataset.today) : null;
      const start = calendar && moment(calendar.attributes.start_time);
      const end = calendar && moment(calendar.attributes.end_time);
      const now = new Date();
      let event = null;
      if (calendar?.state === "on" && calendar.attributes.message && !isNaN(end)) event = T.eventUntil(calendar.attributes.message, clock.format(end));
      else if (start && calendar.attributes.message && start.toDateString() === now.toDateString() && start > now) {
        event = T.eventAt(calendar.attributes.message, clock.format(start));
      }
      setText(line, [today.format(now), event].filter(Boolean).join(" · "));
    }
    for (const heading of all("h1.climate")) {
      if (only && !names(heading, only)) continue;
      const warmth = indoor(heading);
      const band = warmth && BANDS.findLastIndex((from) => tenth(warmth.celsius) >= from);
      const state = circumstances(heading);
      const span = heading.querySelector(".warmth");
      setText(heading.querySelector(".word"), warmth ? `${T.bands[band]} ` : T.noReading[0]);
      setText(span, warmth ? degrees(warmth.shown) : "");
      setText(heading.querySelector(".around"), warmth ? AROUND.find((entry) => entry.when(state)).say(state) : T.noReading[1]);
      const color = warmth ? `var(--temp-${TONES[band]})` : "";
      if (span && span.style.getPropertyValue("--warmth") !== color) {
        if (color) span.style.setProperty("--warmth", color);
        else span.style.removeProperty("--warmth");
      }
      fit(heading);
    }
  }

  // Shrinks the greeting to fit its width, also with Android's larger text; the stylesheet's size is the largest. Its
  // width is noted when it changes, so that a pass with the same words measures nothing.
  const fitted = new WeakMap();
  const widths = new WeakMap();
  // Without ResizeObserver the width is measured on every pass, as before.
  const resized = typeof ResizeObserver === "function" ? new ResizeObserver((entries) => {
    for (const entry of entries) widths.set(entry.target, entry.target.clientWidth);
    later();
  }) : null;
  let typeface = 0;
  function fit(heading) {
    if (resized && !widths.has(heading)) {
      widths.set(heading, heading.clientWidth);
      resized.observe(heading);
    }
    const room = resized ? widths.get(heading) : heading.clientWidth;
    const lines = all(":scope > span", heading).filter((line) => !line.hidden);
    const key = `${room} ${typeface} ${lines.map((line) => line.textContent).join("|")}`;
    if (!room || fitted.get(heading) === key) return;
    fitted.set(heading, key);
    const range = document.createRange();
    const widest = () => Math.max(0, ...lines.map((line) => {
      range.selectNodeContents(line);
      return range.getBoundingClientRect().width;
    }));
    heading.style.removeProperty("font-size");
    if (widest() <= room) return;
    heading.style.fontSize = "20px";
    const needed = widest();
    if (needed > 0) heading.style.fontSize = `${Math.floor((200 * room) / needed) / 10}px`;
  }

  function cameras() {
    const slot = Math.floor(Date.now() / 10000);
    for (const image of all("img[data-camera]")) {
      if (image.closest("[data-module]")?.hidden || !valid(image.dataset.camera)) continue;
      const source = ha.attr(image.dataset.camera, "entity_picture");
      setPicture(image, source ? `${source}${source.includes("?") ? "&" : "?"}t=${slot}` : null);
    }
  }

  function faces() {
    for (const face of all("[data-person]")) {
      const id = face.dataset.person;
      if (!valid(id)) continue;
      setPicture(face.querySelector("img"), ha.attr(id, "entity_picture"));
      const state = ha.state(id);
      if (face.classList.contains("face")) face.classList.toggle("away", state !== undefined && state !== "home");
    }
    for (const people of all(".people")) {
      const names = all("[data-person]", people).map((face) => `${friendly(face.dataset.person)} ${String(word(ha.state(face.dataset.person))).toLowerCase()}`);
      const label = T.people(names.join(", "));
      if (people.getAttribute("aria-label") !== label) people.setAttribute("aria-label", label);
    }
  }

  function weather(icon) {
    const id = WEATHER[ha.state(icon.dataset.weather)] || "cloud";
    const use = icon.querySelector("use");
    if (use && use.getAttribute("href") !== `#${id}`) use.setAttribute("href", `#${id}`);
  }

  // Favorites are kept on the phone; until the user chooses, the module's data-favorites apply.
  const KEY = "malu.favorites";
  const HOME = 6;
  const pool = document.querySelector("[data-favorites]");
  // The sheet to choose them in is the favorites' own, whatever the module calls it.
  const favoritesSheet = () => pool?.closest("section")?.querySelector(".sheet[popover]") || document.getElementById("favorites-edit");
  const chosen = () => {
    let list = null;
    try {
      const saved = JSON.parse(localStorage.getItem(KEY));
      if (Array.isArray(saved)) list = saved;
    } catch (error) {
      // Unreadable: the module's own choice applies.
    }
    list ??= listOf(pool.dataset.favorites);
    const known = new Set(all("[data-fav]", pool).map((tile) => tile.dataset.fav));
    return list.filter((id) => known.has(id));
  };
  function arrange() {
    if (!pool) return;
    const list = chosen();
    const limit = html.dataset.view === startView() ? HOME : Infinity;
    for (const tile of all("[data-fav]", pool)) {
      const place = list.indexOf(tile.dataset.fav);
      const hidden = place < 0 || place >= limit;
      if (tile.hidden !== hidden) tile.hidden = hidden;
      tile.style.order = place;
    }
  }
  function favoritesLine() {
    const line = document.querySelector("[data-fav-count]");
    if (!line || !pool) return;
    const list = chosen();
    const tiles = list.map((id) => pool.querySelector(`[data-fav="${CSS.escape(id)}"]`)).filter(Boolean);
    const on = tiles.filter((tile) => tile.classList.contains("on") || ACTIVE.has(tile.dataset.state)).length;
    setText(line, list.length ? `${T.favorites(list.length)} · ${on ? T.count(on) : T.allOff}` : T.noFavorites);
  }
  function choose(list) {
    localStorage.setItem(KEY, JSON.stringify(list));
    arrange();
    fill();
    later();
  }
  function fill() {
    const sheet = favoritesSheet();
    if (!sheet || !pool) return;
    const list = chosen();
    const at = (tile) => (list.includes(tile.dataset.fav) ? list.indexOf(tile.dataset.fav) : list.length);
    const tiles = all("[data-fav]", pool).sort((a, b) => at(a) - at(b));
    const rows = [];
    const label = (text) => Object.assign(document.createElement("h3"), { textContent: text });
    let rest = false;
    tiles.forEach((tile) => {
      const id = tile.dataset.fav;
      const place = list.indexOf(id);
      if (place === 0) rows.push(label(T.onStart));
      if (place === HOME) rows.push(label(T.onlyFavorites));
      if (place < 0 && !rest) {
        rest = true;
        rows.push(label(T.moreDevices));
      }
      const row = document.createElement("div");
      const tint = TINTS.find((name) => tile.classList.contains(name)) || "";
      row.className = ["tile", tint, place >= 0 && "on"].filter(Boolean).join(" ");
      row.innerHTML = `<button class="press"><span class="text"><span class="name"></span><span class="status"></span></span></button>
        <span class="keys"><button aria-label="${esc(T.moveUp)}"><svg class="icon"><use href="#up"/></svg></button>
        <button aria-label="${esc(T.moveDown)}"><svg class="icon"><use href="#down"/></svg></button></span>`;
      const press = row.querySelector(".press");
      const icon = tile.querySelector(".icon");
      if (icon) press.prepend(icon.cloneNode(true));
      // A name's text joins all its parts, which may each come from somewhere else.
      row.querySelector(".name").textContent = quiet(tile.querySelector(".name")?.textContent ?? String(friendly(id)));
      row.querySelector(".status").textContent = quiet(tile.dataset.where);
      press.setAttribute("aria-pressed", String(place >= 0));
      press.addEventListener("click", () => choose(place >= 0 ? list.filter((item) => item !== id) : [...list, id]));
      const [up, down] = row.querySelectorAll(".keys button");
      const move = (by) => {
        const next = [...list];
        next.splice(place, 1);
        next.splice(place + by, 0, id);
        choose(next);
      };
      up.disabled = place <= 0;
      down.disabled = place < 0 || place === list.length - 1;
      up.addEventListener("click", () => move(-1));
      down.addEventListener("click", () => move(1));
      row.querySelector(".keys").hidden = place < 0;
      row.toggleAttribute("data-chosen", place >= 0);
      finds.set(row, folded([row.querySelector(".name").textContent, tile.dataset.where, id].join(" ")));
      rows.push(row);
    });
    sheet.querySelector(".grid").replaceChildren(...rows);
    search();
  }

  // During a search the move arrows hide: they move within the whole list, also past rows the search hides. What a row
  // is found by stays off the page: folding drops the marks between two braces of a name, which then reads an entity.
  const finds = new WeakMap();
  const folded = (text) => String(text ?? "").normalize("NFD").replace(/[̀-ͯ]/g, "").replace(/ß/g, "ss").toLowerCase();
  function search() {
    const sheet = favoritesSheet();
    const field = sheet?.querySelector(".search input");
    if (!field) return;
    const words = folded(field.value).split(/\s+/).filter(Boolean);
    let found = 0;
    let label = null;
    let under = 0;
    const close = () => {
      if (label) label.hidden = !under;
    };
    for (const child of sheet.querySelector(".grid").children) {
      if (child.tagName === "H3") {
        close();
        label = child;
        under = 0;
        continue;
      }
      const keys = child.querySelector(".keys");
      const resting = words.length > 0 || !child.hasAttribute("data-chosen");
      if (keys && keys.hidden !== resting) keys.hidden = resting;
      const hit = words.every((part) => (finds.get(child) || "").includes(part));
      if (child.hidden === hit) child.hidden = !hit;
      if (hit) {
        under += 1;
        found += 1;
      }
    }
    close();
    const empty = sheet.querySelector(".found");
    if (empty) empty.hidden = found > 0;
    const clear = sheet.querySelector(".search .clear");
    if (clear) clear.hidden = !field.value;
  }

  // Area pictures are kept on the phone so that they show at once the next time.
  const AREAS = "malu.rooms";
  // A smaller picture is enough for a room's card.
  const sized = (picture) => String(picture).replace(/\/original$/, "/512x512");
  // Any script on the page can write here, so only what this script itself keeps is taken back: a path on Home
  // Assistant, as an area's picture is. Anything else waits for the areas.
  const kept = (key, keep) => {
    const found = {};
    try {
      const saved = JSON.parse(localStorage.getItem(key));
      if (saved && typeof saved === "object") for (const [name, value] of Object.entries(saved)) if (keep(name, value)) found[name] = value;
    } catch (error) {
      // Unreadable: nothing is kept.
    }
    return found;
  };
  let rooms = kept(AREAS, (area, picture) => onServer(picture));
  // A room names its area by the area's ID, or by its name or one of its aliases, as several words of which the first
  // that Home Assistant knows counts; names are compared without accents and case, as an ID would spell them.
  const slug = (text) => String(text ?? "").normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase()
    .replace(/ß/g, "ss").replace(/[^a-z0-9]+/g, "_").replace(/^_|_$/g, "");
  function roomPictures() {
    for (const room of all(".room[data-area]")) {
      setPicture(room.querySelector(".picture img"), room.dataset.area.split(/\s+/).map((name) => rooms[name]).find(Boolean));
    }
  }
  let areasWait = 0;
  let areasTimer = 0;
  function areas() {
    if (!document.querySelector(".room[data-area]")) return;
    clearTimeout(areasTimer);
    ha.areas().then((list) => {
      areasWait = 0;
      const next = {};
      for (const area of list) {
        if (!area?.picture) continue;
        const names = [area.area_id, slug(area.name), ...(Array.isArray(area.aliases) ? area.aliases.map(slug) : [])];
        for (const name of names) if (name) next[name] ??= sized(area.picture);
      }
      rooms = next;
      localStorage.setItem(AREAS, JSON.stringify(next));
      roomPictures();
    }).catch(() => {
      // Not connected yet: try again later, waiting longer each time, at most ten minutes.
      areasWait = Math.min(areasWait ? areasWait * 3 : 5000, 600000);
      areasTimer = setTimeout(areas, areasWait);
    });
  }

  // Scene colors come from the scenes' settings in Home Assistant, kept on the phone and asked again once a
  // session. Scenes without settings (YAML) keep their tone.
  const SCENES = "malu.scenes";
  // Only a gradient as sceneGradient writes it is taken back.
  const TONE = /^linear-gradient\(135deg(?:, rgb\(\d{1,3} \d{1,3} \d{1,3}\)){2,3}\)$/;
  let sceneColors = kept(SCENES, (id, tone) => valid(id) && typeof tone === "string" && TONE.test(tone));
  const asked = new Set();
  const queue = [];
  let asking = false;
  function sceneGradient(entities) {
    const colors = [];
    for (const [id, settings] of Object.entries(entities || {})) {
      if (domainOf(id) !== "light" || !settings || typeof settings !== "object") continue;
      if ((settings.state ?? "on") !== "on") continue;
      const brightness = number(settings.brightness);
      const color = mix(colorOf(settings), SAND, 0.12).map((v) => clamp(v * (brightness === null ? 1 : 0.62 + 0.38 * (brightness / 255))));
      if (!colors.some((known) => Math.hypot(...known.map((v, i) => v - color[i])) < 28)) colors.push(color);
    }
    if (!colors.length) return null;
    const sorted = colors.sort((a, b) => a.reduce((s, v) => s + v, 0) - b.reduce((s, v) => s + v, 0)).reverse();
    return gradient(sorted.slice(0, 3));
  }
  function paintScenes() {
    for (const dot of all(".scene[data-entity^='scene.'] .dot")) {
      const wanted = sceneColors[dot.closest(".scene").dataset.entity] || "";
      if (dot.style.getPropertyValue("--dot") !== wanted) {
        if (wanted) dot.style.setProperty("--dot", wanted);
        else dot.style.removeProperty("--dot");
      }
    }
  }
  function askScenes() {
    // Visible scenes first
    const dots = all(".scene[data-entity^='scene.'] .dot").sort((a, b) => Number(Boolean(a.closest("[data-module]")?.hidden)) - Number(Boolean(b.closest("[data-module]")?.hidden)));
    for (const dot of dots) {
      const id = dot.closest(".scene").dataset.entity;
      if (!valid(id) || asked.has(id) || sessionStorage.getItem(`${SCENES}.${id}`)) continue;
      asked.add(id);
      queue.push(id);
    }
    next();
  }
  function next() {
    if (asking || !queue.length) return;
    asking = true;
    const id = queue.shift();
    ha.scene(id).then((entities) => {
      const painted = entities ? sceneGradient(entities) : null;
      if (painted) sceneColors[id] = painted;
      else delete sceneColors[id];
      localStorage.setItem(SCENES, JSON.stringify(sceneColors));
      sessionStorage.setItem(`${SCENES}.${id}`, "1");
      paintScenes();
    }).catch(() => {}).finally(() => {
      asking = false;
      next();
    });
  }

  style.step(() => all("[data-scenes]").forEach(scenes), 40);
  style.step(() => all("[data-weather]").forEach(weather), 50);
  style.step(cameras, 60);
  style.step(roomPictures, 70);
  style.step(faces, 80);
  style.step(greet, 90);
  style.step(favoritesLine, 100);
  style.on("view", arrange);
  style.on("navigate", askScenes);
  style.on("again", () => {
    if (areasWait) areas();
  });
  setInterval(cameras, 10000);
  document.fonts?.addEventListener("loadingdone", () => {
    typeface += 1;
  });
  if (pool) {
    arrange();
    const sheet = favoritesSheet();
    const field = sheet?.querySelector(".search input");
    sheet?.addEventListener("toggle", (event) => {
      if (event.newState !== "open") return;
      if (field) field.value = "";
      fill();
    });
    field?.addEventListener("input", search);
    field?.addEventListener("keydown", (event) => {
      if (event.key === "Enter") field.blur();
    });
    sheet?.querySelector(".search .clear")?.addEventListener("click", () => {
      field.value = "";
      search();
      field.focus();
    });
  }
  roomPictures();
  areas();
  paintScenes();
  askScenes();
});
