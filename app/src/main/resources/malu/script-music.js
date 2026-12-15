// Malu script: music. The player of the media view and the view that groups speakers: which speaker the player shows,
// what it plays, its keys, its volume, its sources, the choice of speaker and its group. Everything comes from the
// players themselves and goes to them through Home Assistant's own media player actions; what a player cannot do, such
// as shuffling or playing in a group, does not show. The player module names its speakers in data-speakers, the
// choice of speaker their names.
(window.maluStyle ??= []).push((style) => {
  const { html, all, editing, valid, exists, friendly, listOf, setText, throughApp, LANG, word, number, percent, esc, svg,
    tile, live, show, value, later, step, on, cover, failed, RETRY, dragAs, opens, leaderOf, runProgress } = style;
  const player = document.querySelector(".player[data-speakers]");
  if (!player) return;

  const TEXTS = {
    de: {
      nothing: "Nichts läuft", music: "Musik", play: "Wiedergabe", pause: "Pause", turnOn: "Einschalten",
      chooseNow: (name) => `Lautsprecher wählen, gerade ${name}`, group: "Gruppieren",
      groupCount: (n) => `Gruppieren, ${n} Lautsprecher spielen zusammen`, volume: "Lautstärke", all: "Alle",
      allVolume: (n) => `Lautstärke aller ${n} Lautsprecher`, volumeOf: (name) => `Lautstärke ${name}`, muted: "Stumm",
      mute: "Stumm schalten", unmute: "Ton wieder an", repeat: (how) => `Wiederholen: ${how}`,
      repeats: { off: "aus", all: "alle", one: "einen Titel" }, party: "Partymodus", partyHint: "Alle Lautsprecher zusammen",
      gathering: "Gruppiert …", dissolving: "Wird aufgelöst …", speakers: (n) => `${n} Lautsprecher`,
      everyone: (n) => `Alle ${n} Lautsprecher`, allBut: (names) => `Alle außer ${names}`, edit: "Bearbeiten",
      chooseRooms: "Räume wählen", editGroup: (name, n) => `${name}, ${n} Lautsprecher: Gruppe bearbeiten`,
      only: (name) => `Nur ${name}`, togetherWith: (name) => `Zusammen mit ${name}`, joining: "Kommt dazu …",
      leaving: "Geht …", leads: "Gibt den Ton an", along: "Spielt mit", with: (names) => `Mit ${names}`, and: "und",
      source: "Quelle wählen", sourceNow: (name) => `Quelle wählen, gerade ${name}`,
    },
    en: {
      nothing: "Nothing playing", music: "Music", play: "Play", pause: "Pause", turnOn: "Turn on",
      chooseNow: (name) => `Choose speaker, now ${name}`, group: "Group speakers",
      groupCount: (n) => `Group speakers, ${n} play together`, volume: "Volume", all: "All",
      allVolume: (n) => `Volume of all ${n} speakers`, volumeOf: (name) => `Volume of ${name}`, muted: "Muted",
      mute: "Mute", unmute: "Unmute", repeat: (how) => `Repeat: ${how}`, repeats: { off: "off", all: "all", one: "one title" },
      party: "Party mode", partyHint: "All speakers together", gathering: "Grouping …", dissolving: "Ungrouping …",
      speakers: (n) => `${n} speakers`, everyone: (n) => `All ${n} speakers`, allBut: (names) => `All but ${names}`,
      edit: "Edit", chooseRooms: "Choose rooms", editGroup: (name, n) => `${name}, ${n} speakers: edit group`,
      only: (name) => `Only ${name}`, togetherWith: (name) => `Together with ${name}`, joining: "Joining …",
      leaving: "Leaving …", leads: "Leads the group", along: "Plays along", with: (names) => `With ${names}`, and: "and",
      source: "Choose source", sourceNow: (name) => `Choose source, now ${name}`,
    },
  };
  const T = TEXTS[LANG];

  // The views: the player's own and the one with the groups, as the modules name them.
  const VIEW = player.dataset.view?.split(/\s+/)[0] || "media";
  const GROUP_VIEW = document.querySelector("[data-joins]")?.closest("[data-view]")?.dataset.view.split(/\s+/)[0] || "";

  // What a player can do, as its supported_features say. One that says nothing may do anything, but play in a group.
  const FEATURES = { pause: 1, volume: 4, mute: 8, previous: 16, next: 32, turnOn: 128, source: 2048, play: 16384, shuffle: 32768, repeat: 262144, group: 524288 };
  const can = (id, what) => {
    const said = ha.attr(id, "supported_features");
    return said === undefined || said === null || said === "" || !Number.isFinite(Number(said)) ? what !== "group" : (Number(said) & FEATURES[what]) !== 0;
  };
  const BUSY = new Set(["playing", "paused", "buffering"]);
  const GONE = new Set(["unavailable", "unknown"]);
  const usable = (id) => exists(id) && !GONE.has(ha.state(id));
  // At most this many sources show, so that a receiver with many inputs stays calm.
  const MOST_SOURCES = 12;

  // The speakers in the order of the rooms, named as the choice names them, else as Home Assistant does.
  const SPEAKERS = listOf(player.dataset.speakers);
  if (!SPEAKERS.length) return;
  const rowOf = (id) => document.querySelector(`[data-speaker="${CSS.escape(id)}"]`);
  const nameOf = (id) => rowOf(id)?.querySelector(".name")?.textContent.trim() || String(friendly(id));
  const namesOf = (ids) => {
    const names = ids.map(nameOf);
    return names.length > 1 ? `${names.slice(0, -1).join(", ")} ${T.and} ${names[names.length - 1]}` : names[0] || "";
  };
  const groupable = (id) => usable(id) && can(id, "group");
  // Attributes are written only when they change: an unchanged one costs the page nothing to draw again.
  const put = (element, name, text) => {
    if (element && element.getAttribute(name) !== text) element.setAttribute(name, text);
  };
  const flag = (element, name, on) => {
    if (element && element.hasAttribute(name) !== on) element.toggleAttribute(name, on);
  };

  // A group as its leader names it: the leader first, then the others in the order of the rooms, then any others.
  const groupOf = (id) => {
    const lead = leaderOf(id);
    const members = ha.attr(lead, "group_members");
    const list = Array.isArray(members) && members.length > 1 && members.includes(lead) ? members.filter(exists) : [];
    return [lead, ...SPEAKERS.filter((each) => each !== lead && list.includes(each)), ...list.filter((each) => each !== lead && !SPEAKERS.includes(each))];
  };

  // What a speaker plays, as the leader of its group says. Read once per pass, attribute by attribute, without copying
  // whole entities: this runs with every change.
  const nows = new Map();
  const nowOf = (id) => {
    if (!nows.has(id)) nows.set(id, readNow(id));
    return nows.get(id);
  };
  const fresh = () => nows.clear();
  function readNow(id) {
    const lead = leaderOf(id);
    const group = groupOf(id);
    const state = ha.state(lead);
    const tv = ha.attr(lead, "device_class") === "tv";
    const base = { id, lead, group, tv, kind: "quiet", state: state ?? "unavailable", title: T.nothing, artist: "", picture: null };
    if (state === undefined || state === null || GONE.has(state)) {
      return { ...base, kind: "gone", state: "unavailable", title: word("unavailable"), artist: nameOf(id) };
    }
    const text = (...names) => names.map((name) => ha.attr(lead, name)).map((each) => (each === undefined || each === null ? "" : String(each).trim()))
      .find(Boolean) || "";
    if (BUSY.has(state)) {
      return {
        ...base, kind: "track", state,
        title: text("media_title", "app_name", "source") || T.music,
        artist: text("media_artist", "media_album_artist", "media_series_title") || (text("media_title") ? text("app_name", "source") : ""),
        picture: cover({ entity_picture_local: ha.attr(lead, "entity_picture_local"), entity_picture: ha.attr(lead, "entity_picture") }) || null,
        shuffle: ha.attr(lead, "shuffle"), repeat: ha.attr(lead, "repeat"),
      };
    }
    const app = text("app_name");
    if (app && state !== "off") return { ...base, title: app, artist: word(state) };
    return { ...base, artist: state === "off" ? word("off") : "" };
  }
  const sounding = (now) => now.kind === "track";

  // The speaker shown, remembered on this phone; without a choice the one that plays, else the first.
  const PICKED = "malu.music";
  let pickedId = null;
  let pickedByTap = false;
  const picked = () => {
    if (pickedId === null) {
      try {
        pickedId = localStorage.getItem(PICKED) || "";
      } catch (error) {
        pickedId = "";
      }
    }
    return SPEAKERS.includes(pickedId) ? pickedId : SPEAKERS.find((id) => sounding(nowOf(id))) || SPEAKERS[0];
  };
  function pick(id) {
    if (!SPEAKERS.includes(id)) return;
    pickedId = id;
    try {
      localStorage.setItem(PICKED, id);
    } catch (error) {
      // Without storage the choice holds until the page loads again.
    }
  }

  // Pause or play on: the key changes at once and stays so until the speaker confirms it, five seconds at most.
  let flip = null;
  function shownState(now) {
    if (flip && (flip.lead !== now.lead || flip.from !== now.state || performance.now() > flip.until)) {
      if (flip.lead === now.lead) flip = null;
      return now.state;
    }
    return flip ? (now.state === "playing" ? "paused" : "playing") : now.state;
  }
  document.addEventListener("click", (event) => {
    const main = event.target.closest?.(".player .main");
    if (!main || editing() || main.disabled || main.dataset.mode === "power") return;
    fresh();
    const now = nowOf(picked());
    if (now.kind === "gone") return;
    flip = { lead: now.lead, from: now.state, until: performance.now() + 5000 };
    later();
  });

  // Who makes music right now: playing before paused, then the speaker shown, then the larger group, then the order of
  // the rooms.
  function playingNow() {
    const mine = leaderOf(picked());
    const rank = (now) => [now.state === "paused" ? 1 : 0, now.lead === mine ? 0 : 1, -now.group.length, SPEAKERS.indexOf(now.lead)];
    const order = (a, b) => {
      const [x, y] = [rank(a), rank(b)];
      const at = x.findIndex((each, i) => each !== y[i]);
      return at < 0 ? 0 : x[at] - y[at];
    };
    return [...new Set(SPEAKERS.map(leaderOf))].map((lead) => nowOf(lead)).filter(sounding).sort(order)[0] || null;
  }

  // Coming to the player by the menu shows the speaker chosen while it does something, else the one that makes music. A
  // speaker tapped elsewhere, in a room, in the mini player or in the choice, shows as it is.
  function arrive() {
    if (pickedByTap) {
      pickedByTap = false;
      return;
    }
    fresh();
    if (BUSY.has(nowOf(picked()).state)) return;
    const playing = playingNow();
    if (playing) pick(SPEAKERS.includes(playing.id) ? playing.id : playing.lead);
  }
  function listenTo(id) {
    pick(id);
    pickedByTap = true;
    if (html.dataset.view === VIEW) later();
    else location.hash = VIEW;
  }
  // A speaker's card elsewhere opens the player with it; a long press still opens its more-info view.
  opens((card) => {
    const id = card.dataset.entity;
    if (!card.matches(".tile") || !SPEAKERS.includes(id) || card.closest(".player, .info, .sheet")) return false;
    listenTo(id);
    return true;
  });
  document.addEventListener("click", (event) => {
    const open = event.target.closest?.(".mini-card .mini-open");
    const id = open?.closest(".mini-card")?.dataset.hold;
    if (!open || editing() || !SPEAKERS.includes(id)) return;
    pick(id);
    pickedByTap = true;
  });

  // The cover in two layers: a new picture loads in the hidden one and fades in over the old one once it is there, so that
  // no empty surface ever shows, and one loaded before stands there at once. Without a picture the surface shows its icon.
  function showCover(art, picture) {
    const layers = [...art.querySelectorAll("img")];
    const front = layers.find((image) => image.classList.contains("shown")) || null;
    const source = picture ? throughApp(String(picture)) : null;
    const wanted = source && !(performance.now() - (failed.get(source) ?? -Infinity) < RETRY) ? source : null;
    art.classList.toggle("pictured", Boolean(wanted));
    if (!wanted) {
      if (front) front.classList.remove("shown");
      tintFrom(null);
      return false;
    }
    if (front && front.getAttribute("src") === wanted) return false;
    const back = layers.find((image) => image !== front);
    if (!back) return false;
    const reveal = () => {
      if (back.getAttribute("src") !== wanted || !back.naturalWidth) return;
      back.classList.add("shown");
      if (front && front !== back) front.classList.remove("shown");
      tintFrom(back);
      speak();
    };
    back.onload = reveal;
    // One that does not load still lets the waiting line through.
    back.onerror = speak;
    if (back.getAttribute("src") !== wanted) back.src = wanted;
    if (back.complete && back.naturalWidth) {
      reveal();
      return false;
    }
    return true;
  }

  // Title and cover change together: while the new cover loads, the new line waits for it, 0.7 seconds at most.
  let waiting = null;
  function sayWhenReady(said, apply, loading) {
    if (waiting?.said === said) return;
    clearTimeout(waiting?.timer);
    waiting = null;
    if (!loading) {
      apply();
      return;
    }
    waiting = { said, apply, timer: setTimeout(speak, 700) };
  }
  function speak() {
    const due = waiting;
    if (!due) return;
    clearTimeout(due.timer);
    waiting = null;
    due.apply();
  }

  // The color of the cover, averaged from an 8 × 8 copy of it, tints the background at the top lightly (.tint). The
  // gradient lies outside the modules behind everything, so that it covers nothing when the view changes.
  const tint = document.createElement("div");
  tint.className = "tint";
  tint.setAttribute("aria-hidden", "true");
  document.body.prepend(tint);
  let sampler = null;
  function tintFrom(image) {
    let color = "";
    if (image) {
      try {
        sampler ??= Object.assign(document.createElement("canvas"), { width: 8, height: 8 }).getContext("2d", { willReadFrequently: true });
        sampler.drawImage(image, 0, 0, 8, 8);
        const data = sampler.getImageData(0, 0, 8, 8).data;
        const sum = [0, 0, 0];
        for (let i = 0; i < data.length; i += 4) for (let c = 0; c < 3; c += 1) sum[c] += data[i + c];
        color = `rgb(${sum.map((part) => Math.round(part / 64)).join(" ")})`;
      } catch (error) {
        // A picture the page may not read tints nothing.
      }
    }
    if (tint.style.getPropertyValue("--cover-tone") === color) return;
    if (color) tint.style.setProperty("--cover-tone", color);
    else tint.style.removeProperty("--cover-tone");
  }

  // The ring: on the right the half disc turns in during the first half of the title, on the left during the second, and
  // the round end turns along all the time. Where the title runs past the middle, each half gets a stop there.
  const ringMoves = (ring) => (from, to) => {
    const [right, left] = ring.querySelectorAll(".sweep");
    const turn = (share) => ({ transform: `rotate(${(share * 360).toFixed(3)}deg)` });
    const through = (shareOf) => {
      const frames = [{ ...turn(shareOf(from)), offset: 0 }];
      if (from < .5 && to > .5) frames.push({ ...turn(shareOf(.5)), offset: (.5 - from) / (to - from) });
      frames.push({ ...turn(shareOf(to)), offset: 1 });
      return frames;
    };
    return [
      [right, through((share) => Math.min(share, .5))],
      [left, through((share) => Math.max(share - .5, 0))],
      [ring.querySelector(".head"), [turn(from), turn(to)]],
    ];
  };

  const REPEATS = ["off", "all", "one"];
  const still = () => editing() || Boolean(window.matchMedia?.("(prefers-reduced-motion: reduce)").matches);

  // The player: cover, title, artist, progress, keys and the volume of the speaker, in a group that of all. Only the keys
  // the speaker can use show; their places stay where they are.
  function stage(now) {
    const state = shownState(now);
    const art = player.querySelector(":scope > .art");
    if (art) {
      art.classList.toggle("wide", now.tv);
      const icon = now.tv ? "tv" : sounding(now) ? "music" : "speaker";
      const use = art.querySelector(".icon use");
      if (use && use.getAttribute("href") !== `#${icon}`) use.setAttribute("href", `#${icon}`);
    }
    const loading = art ? showCover(art, now.picture) : false;
    // Title and artist: when they change, the new line fades in briefly instead of just jumping. The ring belongs to the
    // title: it changes with title and cover, not before.
    const words = player.querySelector(".words");
    const said = `${now.title}\n${now.artist}`;
    const ring = player.querySelector(".ring");
    const turn = () => ring && runProgress(ring, sounding(now) ? now.lead : "", ringMoves(ring), html.dataset.view === VIEW);
    if (words && words.dataset.said !== said) {
      sayWhenReady(said, () => {
        const before = words.dataset.said;
        words.dataset.said = said;
        setText(player.querySelector(".title"), now.title);
        setText(player.querySelector(".artist"), now.artist);
        turn();
        skipped();
        if (before !== undefined && html.dataset.view === VIEW && !still()) {
          words.animate?.([{ opacity: 0 }, { opacity: 1 }], { duration: 260, easing: "ease-out" });
        }
      }, loading && words.dataset.said !== undefined);
    } else {
      turn();
      // Back to the start of the same title: the speaker reports a new position, the title stays.
      if (skipping && ha.attr(skipping.id, "media_position_updated_at") !== skipping.since) skipped();
    }
    const has = (what) => now.kind !== "gone" && can(now.lead, what);
    const power = now.state === "off" && has("turnOn");
    const shuffle = expected(now, "shuffle", now.shuffle === true);
    const repeat = expected(now, "repeat", REPEATS.includes(now.repeat) ? now.repeat : "off");
    const keys = {
      "media_player.shuffle_set": { shows: sounding(now) && has("shuffle") && typeof now.shuffle === "boolean", data: { shuffle: !shuffle } },
      "media_player.media_previous_track": { shows: sounding(now) && has("previous") },
      "media_player.media_play_pause": { shows: true, works: power || (now.state !== "off" && (has("pause") || has("play"))) },
      "media_player.media_next_track": { shows: sounding(now) && has("next") },
      "media_player.repeat_set": {
        shows: sounding(now) && has("repeat") && typeof now.repeat === "string", data: { repeat: REPEATS[(REPEATS.indexOf(repeat) + 1) % 3] },
      },
    };
    // The keys get their action only here, together with the speaker: without it they do nothing.
    for (const key of all("[data-do]", player)) {
      const how = keys[key.dataset.do];
      if (!how) continue;
      const main = key.classList.contains("main");
      const action = main && power ? "media_player.turn_on" : key.dataset.do;
      const params = JSON.stringify({ entity_id: now.lead, ...(how.data || {}) });
      if (key.dataset.action !== action) key.dataset.action = action;
      if (key.dataset.params !== params) key.dataset.params = params;
      flag(key, "disabled", now.kind === "gone" || how.works === false);
      key.classList.toggle("away", !how.shows);
    }
    const main = player.querySelector(".main");
    if (main) {
      if (main.dataset.state !== state) main.dataset.state = state;
      if ((main.dataset.mode || "") !== (power ? "power" : "")) main.dataset.mode = power ? "power" : "";
      const label = power ? T.turnOn : state === "playing" || state === "buffering" ? T.pause : T.play;
      if (main.getAttribute("aria-label") !== label) main.setAttribute("aria-label", label);
    }
    const shuffleKey = player.querySelector(".shuffle");
    put(shuffleKey, "aria-pressed", String(shuffle));
    const repeatKey = player.querySelector(".repeat");
    if (repeatKey) {
      put(repeatKey, "aria-pressed", String(repeat !== "off"));
      put(repeatKey, "aria-label", T.repeat(T.repeats[repeat]));
      const loop = repeatKey.querySelector("use");
      const icon = repeat === "one" ? "#repeat-one" : "#repeat";
      if (loop && loop.getAttribute("href") !== icon) loop.setAttribute("href", icon);
    }
    level(player.querySelector(".level"), now);
  }

  // Shuffle and repeat show what comes right after a tap, until the speaker reports it, four seconds at most.
  const expectations = new Map();
  function expected(now, what, actual) {
    const wish = expectations.get(`${now.lead} ${what}`);
    if (!wish) return actual;
    if (wish.from !== actual || performance.now() > wish.until) {
      expectations.delete(`${now.lead} ${what}`);
      return actual;
    }
    return wish.value;
  }
  document.addEventListener("click", (event) => {
    const key = event.target.closest?.(".player :is(.shuffle, .repeat)");
    if (!key || editing() || key.disabled) return;
    fresh();
    const now = nowOf(picked());
    if (key.classList.contains("shuffle")) {
      const actual = now.shuffle === true;
      expectations.set(`${now.lead} shuffle`, { from: actual, value: !expected(now, "shuffle", actual), until: performance.now() + 4000 });
    } else {
      const actual = REPEATS.includes(now.repeat) ? now.repeat : "off";
      const next = REPEATS[(REPEATS.indexOf(expected(now, "repeat", actual)) + 1) % 3];
      expectations.set(`${now.lead} repeat`, { from: actual, value: next, until: performance.now() + 4000 });
    }
    later();
  });

  // Next and previous: until the speaker reports the new title, title and cover step back a little. So a tap shows at once
  // that it arrived and does not get a second one. Four seconds at most.
  let skipping = null;
  function skipped() {
    if (!skipping) return;
    clearTimeout(skipping.timer);
    skipping = null;
    player.classList.remove("skipping");
  }
  document.addEventListener("click", (event) => {
    const key = event.target.closest?.(".player [data-do$='_track']");
    if (!key || editing() || key.disabled) return;
    fresh();
    const id = nowOf(picked()).lead;
    clearTimeout(skipping?.timer);
    skipping = { id, since: ha.attr(id, "media_position_updated_at"), timer: setTimeout(skipped, 4000) };
    player.classList.add("skipping");
  });

  // The volume in the player: alone that of the speaker, in a group "All", as an average that a drag takes along for all in
  // the same proportion. While a finger drags, nothing writes in between. A speaker that sets no volume shows none.
  const volumes = (now) => (now.group.length > 1 ? now.group : [now.id]).filter((id) => usable(id) && can(id, "volume"));
  function level(holder, now) {
    if (!holder || holder.classList.contains("sliding") || holder.style.getPropertyValue("--drag")) return;
    const together = now.group.length > 1;
    const ids = volumes(now);
    const hide = !ids.length && now.kind !== "gone";
    if (holder.hidden !== hide) holder.hidden = hide;
    const levels = ids.map((id) => number(ha.attr(id, "volume_level")) ?? 0);
    const average = levels.length ? levels.reduce((sum, each) => sum + each, 0) / levels.length : 0;
    const muted = ids.length > 0 && ids.every((id) => ha.attr(id, "is_volume_muted") === true);
    if (together) {
      if (holder.hasAttribute("data-entity")) holder.removeAttribute("data-entity");
      if (holder.dataset.drag !== "group") holder.dataset.drag = "group";
    } else {
      if (holder.dataset.entity !== now.id) holder.dataset.entity = now.id;
      if (holder.dataset.drag !== "volume") holder.dataset.drag = "volume";
    }
    holder.classList.toggle("on", together && now.group.some((id) => ha.state(id) === "playing"));
    const fill = holder.querySelector(".fill");
    const share = String(Math.round(average * 100) / 100);
    if (fill && fill.style.getPropertyValue("--level") !== share) fill.style.setProperty("--level", share);
    setText(holder.querySelector(".name"), together ? T.all : T.volume);
    setText(holder.querySelector(".status"), !ids.length ? word("unavailable") : muted ? T.muted : percent(average * 100));
    const label = together ? T.allVolume(now.group.length) : T.volume;
    if (holder.getAttribute("aria-label") !== label) holder.setAttribute("aria-label", label);
    const mute = holder.querySelector(".mute");
    if (mute) {
      const able = ids.some((id) => can(id, "mute"));
      if (mute.hidden !== !able) mute.hidden = !able;
      put(mute, "aria-pressed", String(muted));
      put(mute, "aria-label", muted ? T.unmute : T.mute);
      flag(mute, "disabled", !ids.length);
    }
    value(holder);
  }
  document.addEventListener("click", (event) => {
    const key = event.target.closest?.(".player .level .mute");
    if (!key || editing()) return;
    fresh();
    const ids = volumes(nowOf(picked())).filter((id) => can(id, "mute"));
    if (!ids.length) return refuse(key);
    const muted = ids.every((id) => ha.attr(id, "is_volume_muted") === true);
    ha.haptic();
    for (const id of ids) ha.call("media_player.volume_mute", { is_volume_muted: !muted }, { entity_id: id }).catch(() => refuse(key));
  });

  // A drag across "All": each speaker in the same proportion as the levels stood to each other when the drag began; one
  // at 0 stays there, a quiet one never falls silent, unless all are to go to 0.
  let leveling = null;
  dragAs("group", {
    set: (share, holder, last) => {
      if (!leveling || performance.now() - leveling.at > 1500) {
        fresh();
        const levels = volumes(nowOf(picked())).map((id) => [id, number(ha.attr(id, "volume_level")) ?? 0]);
        leveling = { levels, average: levels.reduce((sum, [, each]) => sum + each, 0) / (levels.length || 1) };
      }
      leveling.at = performance.now();
      for (const [id, before] of leveling.levels) {
        const scaled = leveling.average > 0 ? (before * share) / leveling.average : share;
        const set = share === 0 ? 0 : Math.min(1, Math.max(scaled, before > 0 ? 0.01 : 0));
        ha.call("media_player.volume_set", { volume_level: Math.round(set * 100) / 100 }, { entity_id: id }).catch(() => {});
      }
      if (last) leveling = null;
    },
  });

  // When Home Assistant refuses something or a speaker cannot be reached, its card shakes briefly.
  const REFUSED_TIME = 2500;
  const refusals = new WeakMap();
  function refuse(element) {
    if (!element) return;
    element.setAttribute("data-error", "failed");
    clearTimeout(refusals.get(element));
    refusals.set(element, setTimeout(() => element.removeAttribute("data-error"), REFUSED_TIME));
  }
  const waitFor = (test, most) => new Promise((resolve) => {
    if (test()) return resolve(true);
    let stop = () => {};
    const timer = setTimeout(() => {
      stop();
      resolve(test());
    }, most);
    stop = ha.on("*", () => {
      if (!test()) return;
      clearTimeout(timer);
      stop();
      resolve(true);
    });
  });

  // Under the player the group, as a single tile. Alone it is the party mode, which brings all speakers together; while it
  // gathers them, it waits. In a group it says who plays together and has a key that dissolves the group; a tap on it
  // opens the group view, where rooms come and go and their volumes are balanced. Only a speaker that can play in a
  // group, with another one that can, has it.
  const gatheringUntil = new Map();
  const dissolving = new Map();
  const canGroup = (id) => can(id, "group") && SPEAKERS.some((other) => other !== id && can(other, "group"));
  function company(now) {
    const section = document.querySelector(".together");
    const party = section?.querySelector("[data-party]");
    const group = section?.querySelector("[data-group]");
    if (!party || !group) return;
    const able = canGroup(now.id);
    if (section.hidden !== !able) section.hidden = !able;
    if (!able) return;
    const busy = (gatheringUntil.get(now.lead) ?? 0) > performance.now();
    const grouped = now.group.length > 1 && !busy;
    setText(section.querySelector("[data-together-link]"), now.group.length > 1 ? T.edit : T.chooseRooms);
    if (party.hidden !== grouped) party.hidden = grouped;
    if (group.hidden !== !grouped) group.hidden = !grouped;
    party.classList.toggle("busy", busy);
    if (party.getAttribute("aria-disabled") !== String(busy)) party.setAttribute("aria-disabled", String(busy));
    setText(party.querySelector(".status"), busy ? T.gathering : T.partyHint);
    if (!grouped) return;
    // Where only one or two are missing from a large group, the tile names those: shorter than the whole list.
    const missing = SPEAKERS.filter((id) => !now.group.includes(id) && groupable(id));
    const name = !missing.length ? T.party : now.group.length >= 4 && missing.length <= 2 ? T.allBut(namesOf(missing)) : namesOf(now.group);
    setText(group.querySelector(".name"), name);
    const leaving = (dissolving.get(now.lead) ?? 0) > performance.now();
    setText(group.querySelector(".status"), leaving ? T.dissolving : missing.length ? T.speakers(now.group.length) : T.everyone(now.group.length));
    const press = group.querySelector(".press");
    const label = T.editGroup(name, now.group.length);
    if (press && press.getAttribute("aria-label") !== label) press.setAttribute("aria-label", label);
  }
  // Party mode: every speaker that can comes to the music. Where the speaker shown is quiet and another one plays, all
  // come to that one, and the player shows it.
  document.addEventListener("click", async (event) => {
    const party = event.target.closest?.("[data-party]");
    if (!party || editing()) return;
    if (party.getAttribute("aria-disabled") === "true") return;
    fresh();
    const mine = nowOf(picked());
    const playing = playingNow();
    const lead = !sounding(mine) && playing && can(playing.lead, "group") && usable(playing.lead) ? playing.lead : mine.lead;
    const members = SPEAKERS.filter((id) => id !== lead && !groupOf(lead).includes(id) && groupable(id));
    if (!members.length || !groupable(lead)) return refuse(party);
    ha.haptic();
    if (SPEAKERS.includes(lead)) pick(lead);
    gatheringUntil.set(lead, performance.now() + 15000);
    later();
    let done = false;
    try {
      await ha.call("media_player.join", { group_members: members }, { entity_id: lead });
      done = await waitFor(() => groupOf(lead).length > 1, 15000);
    } catch (error) {
      done = false;
    }
    gatheringUntil.delete(lead);
    if (!done) refuse(party);
    later();
  });
  // Dissolving the group: those that play along leave it, one after the other; the one that leads plays on. Where the
  // player shows one that played along, it then shows the one the music stays with, instead of standing silent. Without
  // an answer after 15 seconds the tile shakes and shows again what is.
  document.addEventListener("click", async (event) => {
    const key = event.target.closest?.("[data-dissolve]");
    if (!key || editing()) return;
    fresh();
    const { group, lead } = nowOf(picked());
    if (group.length < 2 || (dissolving.get(lead) ?? 0) > performance.now()) return;
    ha.haptic();
    dissolving.set(lead, performance.now() + 15000);
    later();
    let done = false;
    try {
      for (const id of group) if (id !== lead) await ha.call("media_player.unjoin", {}, { entity_id: id });
      done = await waitFor(() => groupOf(lead).length === 1, 15000);
    } catch (error) {
      done = false;
    }
    dissolving.delete(lead);
    if (!done) refuse(key.closest(".tile"));
    else if (picked() !== lead && group.includes(picked())) pick(lead);
    later();
  });

  // The group view: the volume of each room of the group, to balance them; alone that of the speaker shown. Each slider is
  // as wide as the page, for fine steps. Those already there stay put, also under a finger; when a room comes or goes,
  // the others move softly to their places. A tap opens the speaker, as everywhere.
  function balance(now, arrived) {
    const holder = document.querySelector("[data-balance]");
    const list = holder?.querySelector(".grid");
    if (!list) return;
    const rooms = (now.group.length > 1 ? now.group : [now.id]).filter((id) => can(id, "volume"));
    const key = rooms.join(" ");
    if (holder.dataset.shown === key) return;
    const smooth = !arrived && !still() && holder.dataset.shown !== undefined;
    // How tall the place is right now and where each tile stands, also in the middle of a movement.
    const from = smooth ? holder.getBoundingClientRect().height : 0;
    const spots = new Map(smooth ? all(":scope > [data-entity]", list).map((row) => [row, row.getBoundingClientRect()]) : []);
    holder.dataset.shown = key;
    holder.getAnimations?.({ subtree: true }).forEach((animation) => animation.cancel());
    holder.classList.remove("moving");
    const have = new Map(all(":scope > [data-entity]", list).map((row) => [row.dataset.entity, row]));
    for (const [id, row] of have) if (!rooms.includes(id)) row.remove();
    const added = [];
    rooms.forEach((id, index) => {
      let row = have.get(id);
      if (!row) {
        const made = document.createElement("template");
        made.innerHTML = tile({
          id, tint: "media", icon: "volume", name: nameOf(id), status: live(id, "volume"), meter: true, drag: "volume",
          fill: `--level: {{ ${id}.volume_level }}; --max: 1`, extra: { "aria-label": T.volumeOf(nameOf(id)), "data-info": true },
        });
        row = made.content.firstElementChild;
        added.push(row);
      }
      if (list.children[index] !== row) list.insertBefore(row, list.children[index] || null);
    });
    // New tiles show their volume at once, not only when Home Assistant reports something again.
    for (const row of added) {
      all("[data-show]", row).forEach(show);
      value(row);
    }
    if (!smooth) return;
    // Measured only once the page has bound the new tiles to their state; before that they would be gray for a moment.
    queueMicrotask(() => {
      if (holder.dataset.shown !== key) return;
      const to = holder.getBoundingClientRect().height;
      for (const row of added) row.animate?.([{ opacity: 0, scale: .96 }, { opacity: 1, scale: 1 }], { duration: 220, delay: 160, easing: "ease-out", fill: "backwards" });
      // One that changes its place, because a room before it came or went, glides there instead of jumping.
      for (const [row, was] of spots) {
        if (!row.isConnected) continue;
        const at = row.getBoundingClientRect();
        const dx = was.left - at.left;
        const dy = was.top - at.top;
        if (Math.abs(dx) + Math.abs(dy) > 0.5) row.animate?.([{ translate: `${dx}px ${dy}px` }, { translate: "0 0" }], { duration: 320, easing: "cubic-bezier(.4, 0, .2, 1)" });
      }
      if (Math.abs(to - from) < 1 || !holder.animate) return;
      holder.classList.add("moving");
      holder.animate([{ height: `${from}px` }, { height: `${to}px` }], { duration: 320, easing: "cubic-bezier(.4, 0, .2, 1)" }).onfinish = () => holder.classList.remove("moving");
    });
  }

  // The sources of the leader: a key beside the volume opens them as a small menu above it, the one in use with a
  // check. Only a speaker that can choose one has the key. A choice goes through the runtime, which shows that it waits
  // and shakes if Home Assistant refuses; the menu closes at once.
  function feeds(now) {
    const key = player.querySelector(".level .source");
    const menu = key && document.getElementById(key.getAttribute("popovertarget") || "");
    const holder = menu?.querySelector("[data-inputs]");
    if (!holder) return;
    const list = ha.attr(now.lead, "source_list");
    const found = now.kind === "gone" || !can(now.lead, "source") || !Array.isArray(list)
      ? [] : [...new Set(list.map((source) => String(source ?? "").trim()).filter(Boolean))].slice(0, MOST_SOURCES);
    if (key.hidden !== !found.length) key.hidden = !found.length;
    const shown = `${now.lead}\n${found.join("\n")}`;
    if (holder.dataset.shown !== shown) {
      holder.dataset.shown = shown;
      holder.innerHTML = found.map((source) => `<button class="option"${style.attributes({ "data-action": "media_player.select_source", "data-params": { source, entity_id: now.lead } })}`
        + ` aria-pressed="false"><span class="label">${esc(source)}</span>${svg("check", "check")}</button>`).join("");
    }
    const current = String(ha.attr(now.lead, "source") ?? "");
    for (const option of all(".option", holder)) put(option, "aria-pressed", String(option.querySelector(".label")?.textContent === current));
    put(key, "aria-label", current && found.includes(current) ? T.sourceNow(current) : T.source);
  }
  document.addEventListener("click", (event) => {
    const option = event.target.closest?.(".sources .option");
    if (!option || editing()) return;
    const menu = option.closest("[popover]");
    if (menu?.classList.contains("malu-popover-open")) menu.classList.remove("malu-popover-open");
    else menu?.hidePopover?.();
  });

  // What a row says about a speaker, in the choice and in the group view: with whom it plays, and what.
  function sayOf(now, id) {
    if (now.kind === "gone") return word("unavailable");
    const what = sounding(now) ? (now.state === "paused" ? `${word("paused")} · ${now.title}` : now.title) : "";
    const partners = now.group.filter((member) => member !== id);
    return [partners.length ? T.with(namesOf(partners)) : "", what].filter(Boolean).join(" · ") || word(now.state);
  }

  // The choice: every speaker in the order of the rooms, the one shown lifted and with a check; one that plays with its
  // cover. It is drawn when it opens and while it is open.
  const sheet = document.querySelector("[data-speaker]")?.closest(".sheet") || null;
  const sheetOpen = () => {
    if (!sheet) return false;
    try {
      return sheet.matches(":popover-open") || sheet.classList.contains("malu-popover-open");
    } catch (error) {
      return sheet.classList.contains("malu-popover-open");
    }
  };
  document.addEventListener("load", (event) => {
    if (event.target instanceof HTMLImageElement && event.target.closest(".pick-list")) event.target.classList.add("ready");
  }, true);
  sheet?.addEventListener("beforetoggle", (event) => {
    if (event.newState !== "open") return;
    fresh();
    chooser();
  });
  // The small covers of the choice load already while the player is open: when the sheet opens, they are there.
  const warmed = new Map();
  function warm() {
    for (const id of SPEAKERS) {
      const now = nowOf(id);
      if (!now.picture || !sounding(now)) continue;
      const source = throughApp(String(now.picture));
      if (!source || warmed.has(source) || performance.now() - (failed.get(source) ?? -Infinity) < RETRY) continue;
      const image = new Image();
      image.decoding = "async";
      image.src = source;
      warmed.set(source, image);
      if (warmed.size > 12) warmed.delete(warmed.keys().next().value);
    }
  }
  function chooser() {
    const mine = picked();
    for (const row of all("[data-speaker]")) {
      const id = row.dataset.speaker;
      const now = nowOf(id);
      row.classList.toggle("on", id === mine);
      put(row, "aria-pressed", String(id === mine));
      if (now.kind === "gone") put(row, "data-state", "unavailable");
      else if (row.hasAttribute("data-state")) row.removeAttribute("data-state");
      setText(row.querySelector(".status"), sayOf(now, id));
      const small = row.querySelector(".art img");
      if (!small) continue;
      const was = small.getAttribute("src");
      const source = sounding(now) && now.picture ? throughApp(String(now.picture)) : null;
      if (source && !(performance.now() - (failed.get(source) ?? -Infinity) < RETRY)) {
        if (was !== source) small.src = source;
      } else if (small.hasAttribute("src")) {
        small.removeAttribute("src");
      }
      if (small.getAttribute("src") !== was) small.classList.toggle("ready", small.complete && small.naturalWidth > 0);
    }
  }
  document.addEventListener("click", (event) => {
    const row = event.target.closest?.("[data-speaker]");
    if (!row || editing()) return;
    // The new speaker stands there at once, under the sheet that slides away; only the cover fades.
    ha.haptic();
    pick(row.dataset.speaker);
    fresh();
    listening();
    if (sheet?.classList.contains("malu-popover-open")) sheet.classList.remove("malu-popover-open");
    else sheet?.hidePopover?.();
    later();
  });

  // The group view: those that play with the speaker shown lie lifted, with a filled check. A tap brings one in or lets
  // it go, by media_player.join and unjoin. One that still plays in another group leaves that first. Where the speaker
  // shown is quiet and alone and the one tapped is in the middle of music, the music does not stop: the speaker shown goes
  // to it instead. Until the speakers report it, the tile shows where it goes; without an answer after 15 seconds it
  // shakes and shows again what is.
  const moving = new Map();
  function gathering(now) {
    const holder = document.querySelector("[data-joins]");
    if (!holder) return;
    const anchor = now.id;
    setText(document.querySelector("[data-together-line]"), now.group.length > 1 ? namesOf(now.group) : T.only(nameOf(anchor)));
    setText(document.querySelector("[data-together-title]"), T.togetherWith(nameOf(anchor)));
    const others = can(anchor, "group") ? SPEAKERS.filter((id) => id !== anchor && can(id, "group")) : [];
    const key = `${anchor} ${others.join(" ")}`;
    if (holder.dataset.shown !== key) {
      holder.dataset.shown = key;
      holder.innerHTML = others.map((id) => `<button class="tile media join" data-join="${esc(id)}" aria-pressed="false">`
        + `${svg("check", "tick")}<span class="text"><span class="name">${esc(nameOf(id))}</span><span class="status"></span></span></button>`).join("");
    }
    for (const row of all("[data-join]", holder)) {
      const id = row.dataset.join;
      const inside = now.group.includes(id);
      let move = moving.get(id);
      if (move && (move.join === inside || performance.now() > move.until)) {
        moving.delete(id);
        if (move.join !== inside) refuse(row);
        move = null;
      }
      const shown = move ? move.join : inside;
      row.classList.toggle("on", shown);
      put(row, "aria-pressed", String(shown));
      flag(row, "data-pending", Boolean(move));
      const them = nowOf(id);
      if (them.kind === "gone") put(row, "data-state", "unavailable");
      else if (row.hasAttribute("data-state")) row.removeAttribute("data-state");
      setText(row.querySelector(".status"), move ? (move.join ? T.joining : T.leaving)
        : inside ? (id === now.lead ? T.leads : T.along) : sayOf(them, id));
    }
  }
  async function together(id, row) {
    fresh();
    const anchor = picked();
    const lead = leaderOf(anchor);
    const inside = groupOf(anchor).includes(id);
    if (!usable(id) || !usable(lead)) return refuse(row);
    ha.haptic();
    moving.set(id, { join: !inside, until: performance.now() + 15000 });
    later();
    const theirs = nowOf(id);
    try {
      if (inside) {
        // The one that leads stays in its group; where it is to go, the speaker shown goes instead.
        await ha.call("media_player.unjoin", {}, { entity_id: id === lead ? anchor : id });
      } else if (groupOf(anchor).length === 1 && !sounding(nowOf(anchor)) && sounding(theirs) && can(theirs.lead, "group")) {
        await ha.call("media_player.join", { group_members: [anchor] }, { entity_id: theirs.lead });
      } else {
        if (groupOf(id).length > 1) {
          await ha.call("media_player.unjoin", {}, { entity_id: id });
          await waitFor(() => groupOf(id).length === 1, 5000);
        }
        await ha.call("media_player.join", { group_members: [id] }, { entity_id: lead });
      }
    } catch (error) {
      moving.delete(id);
      refuse(row);
      later();
    }
  }
  document.addEventListener("click", (event) => {
    const row = event.target.closest?.("[data-join]");
    if (!row || editing() || moving.has(row.dataset.join)) return;
    together(row.dataset.join, row);
  });

  // Back from the group view leads to the player, not to the start.
  const backToPlayer = (event) => {
    if (!GROUP_VIEW || html.dataset.view !== GROUP_VIEW) return;
    event.preventDefault();
    location.replace(`#${VIEW}`);
  };
  addEventListener("malu-back", backToPlayer);
  document.addEventListener("click", (event) => {
    if (event.target.closest?.("[data-back]")) backToPlayer(event);
  });

  // At the top: the speaker shown and, where it plays in a group, how many play together. The player is drawn also while
  // another view is open: so it stands there at once, with its cover, when the view opens.
  let seen = "";
  function listening(only) {
    if (only && ![...only].some((id) => valid(id) && id.startsWith("media_player."))) return;
    fresh();
    const now = nowOf(picked());
    const name = nameOf(now.id);
    setText(document.querySelector("[data-picked]"), name);
    const pill = document.querySelector(".pick");
    if (pill && pill.getAttribute("aria-label") !== T.chooseNow(name)) pill.setAttribute("aria-label", T.chooseNow(name));
    const badge = document.querySelector("[data-together]");
    const key = badge?.closest("a, button");
    if (key) {
      key.classList.toggle("cannot-group", !canGroup(now.id));
      setText(badge, now.group.length > 1 ? String(now.group.length) : "");
      const label = now.group.length > 1 ? T.groupCount(now.group.length) : T.group;
      if (key.getAttribute("aria-label") !== label) key.setAttribute("aria-label", label);
    }
    stage(now);
    // Coming into the view, everything stands there at once; only what changes before the eyes moves.
    const arrived = seen !== html.dataset.view;
    seen = html.dataset.view;
    if (html.dataset.view === VIEW) {
      company(now);
      feeds(now);
      warm();
      if (sheetOpen()) chooser();
    } else if (GROUP_VIEW && html.dataset.view === GROUP_VIEW) {
      gathering(now);
      balance(now, arrived);
    }
  }
  step(listening, 145);

  // Entering the player picks its speaker; the background takes the cover's color only there.
  let inPlayer = false;
  const viewed = () => {
    const now = html.dataset.view === VIEW;
    html.classList.toggle("music", now);
    if (now && !inPlayer) arrive();
    inPlayer = now;
  };
  on("view", viewed);
  viewed();
});
