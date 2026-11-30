"""Render mock room screens and room cards for option 3, and measure contrast on the result.

usage: python3 -I render.py <out_dir> <log> [photo ...]   (no photos: generated backdrops only)
Screen: 448 x 997 dp at 1 px per dp (the harness's large phone). Analysis scale 1/4.
"""
import sys, json, time, pathlib
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from colour import decode, encode, to8, luminance, tone_of_y, contrast, hex8
from backdrop import role_colour as colour_at
import backdrop as B

W, H = 448, 997
AW, AH = W // B.ANALYSIS_SCALE, H // B.ANALYSIS_SCALE
CARD_W, CARD_H = 340, 430
FONT = "/usr/share/fonts/opentype/inter/Inter-%s.otf"
f_name = ImageFont.truetype(FONT % "SemiBold", 32)
f_card_name = ImageFont.truetype(FONT % "SemiBold", 28)
f_body = ImageFont.truetype(FONT % "Medium", 16)
f_small = ImageFont.truetype(FONT % "Medium", 14)
f_title = ImageFont.truetype(FONT % "SemiBold", 16)

out_dir = pathlib.Path(sys.argv[1]); out_dir.mkdir(parents=True, exist_ok=True)
log = open(sys.argv[2], "a")
photos = sys.argv[3:]
MODE = __import__("os").environ.get("SHARP", "knee")   # "knee" (proposal) or "scrim" (comparison)


def p(*a):
    s = " ".join(str(x) for x in a)
    print(s); log.write(s + "\n"); log.flush()


def smoothstep(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


def text_rect(draw, xy, text, font):
    l, t, r, b = draw.textbbox(xy, text, font=font)
    return (l, t, r, b)


def measure(img8, rect, colour_lin, ratio, label, results):
    """Strict worst pixel under the rect of the composite before the text is drawn."""
    x0, y0, x1, y1 = (int(v) for v in rect)
    region = decode(img8[max(y0, 0):y1, max(x0, 0):x1])
    y = luminance(region)
    yt = luminance(colour_lin)
    worst_y = y.max() if yt > y.mean() else y.min()
    c = float(contrast(yt, worst_y))
    results.append(dict(label=label, ratio=ratio, measured=round(c, 2), ok=c >= ratio))
    return c


def u8(lin):
    return to8(lin)


def grain(shape, seed=7, amp=0.75):
    """Triangular dither noise in 8-bit code values, as a tiled overlay would add it."""
    rng = np.random.default_rng(seed)
    return (rng.random(shape[:2]) - rng.random(shape[:2]))[..., None] * amp


def soft_for(blurred_lin, theme, room):
    treated, stats = B.treat(blurred_lin, theme, room)
    t8 = u8(treated)
    disp = np.asarray(Image.fromarray(t8).resize((W, H), Image.BILINEAR)).astype(np.float64)
    disp = np.clip(np.round(disp + grain(disp.shape)), 0, 255).astype(np.uint8)
    return t8, disp, stats


def room_screen(sharp8, soft8, theme, room, roles, polarity, name, results):
    """Top of the room: sharp image with a solved scrim; below, the soft backdrop."""
    yy = np.arange(H)[:, None, None]
    m = 1 - smoothstep(200, 270, yy)                        # sharp layer alpha (baked into its bitmap)
    base = sharp8 * m + soft8 * (1 - m)
    header_texts = []
    d0 = ImageDraw.Draw(Image.new("RGB", (W, H)))
    r_name = text_rect(d0, (24, 72), name, f_name)
    r_count = text_rect(d0, (24, 142), "3 lights on", f_body)
    r_switch = (360, 134, 424, 170)
    r_bar = (24, 186, 424, 196)
    r_status = (16, 8, 432, 30)
    header_texts = [(r_name, 3.0), (r_count, 4.5), (r_switch, 3.0), (r_bar, 3.0)]
    if MODE == "scrim":
        lmap = B.luminance_map(np.round(base).astype(np.uint8), 4)
        alpha, text_lin, scrim8 = B.solve_scrim(lmap, 4, header_texts, polarity, None, room)
        sa = alpha * (1 - smoothstep(196, 270, yy))
        comp = base * (1 - sa) + scrim8[None, None, :] * sa
        treat_info = dict(scrim=round(alpha, 3))
    else:
        treated, treat_info = B.treat_sharp(np.round(sharp8).astype(np.uint8), header_weight(), polarity, 4.5, room)
        comp = u8(treated).astype(np.float64) * m + soft8 * (1 - m)
        text_lin = colour_at(B.text_tone(polarity), room["neutral_chroma"], room["hue"])
        alpha = treat_info
    comp8 = np.clip(np.round(comp), 0, 255).astype(np.uint8)
    # status bar icon polarity from the measured top band
    top = luminance(decode(comp8[8:30])).mean()
    status_dark_icons = top > 0.18
    # measure header items
    for (r, ratio), label in zip(header_texts, ["room name (large)", "count (text)", "switch (icon)", "brightness (icon)"]):
        measure(comp8, r, text_lin, ratio, f"{theme} header {label}", results)
    # content on the soft backdrop
    tones = B.TONES[theme]
    nc, hue = room["neutral_chroma"], room["hue"]
    on_bd = colour_at(roles["onBackdrop"], nc, hue)
    on_bdv = colour_at(roles["onBackdropVariant"], nc, hue)
    surf = colour_at(tones["surface"], nc, hue)
    on_s = colour_at(tones["onSurface"], nc, hue)
    on_sv = colour_at(tones["onSurfaceVariant"], nc, hue)
    img = Image.fromarray(comp8)
    d = ImageDraw.Draw(img)
    groups = [("Lights", 286, [(16, 312, 216, 412), (232, 312, 432, 412), (16, 424, 216, 524), (232, 424, 432, 524)]),
              ("Climate", 556, [(16, 582, 432, 682)]),
              ("Doors and windows", 714, [(16, 740, 216, 840), (232, 740, 432, 840)])]
    for title, ty, cards in groups:
        r = text_rect(d, (24, ty), title, f_title)
        measure(comp8, r, on_bd, 4.5, f"{theme} group title '{title}'", results)
        d.text((24, ty), title, font=f_title, fill=hex8(on_bd))
        for (x0, y0, x1, y1) in cards:
            d.rounded_rectangle((x0, y0, x1, y1), radius=20, fill=hex8(surf))
            d.text((x0 + 16, y1 - 48), "Ceiling", font=f_body, fill=hex8(on_s))
            d.text((x0 + 16, y1 - 26), "Off", font=f_small, fill=hex8(on_sv))
    r = text_rect(d, (24, 872), "Updated a minute ago", f_small)
    measure(comp8, r, on_bdv, 4.5, f"{theme} secondary text on backdrop", results)
    d.text((24, 872), "Updated a minute ago", font=f_small, fill=hex8(on_bdv))
    # header
    tc = hex8(text_lin)
    d.text((24, 72), name, font=f_name, fill=tc)
    d.text((24, 142), "3 lights on", font=f_body, fill=tc)
    d.rounded_rectangle(r_switch, radius=18, outline=tc, width=3)
    d.ellipse((r_switch[2] - 32, r_switch[1] + 4, r_switch[2] - 4, r_switch[3] - 4), fill=tc)
    d.rounded_rectangle(r_bar, radius=5, outline=tc, width=2)
    d.rounded_rectangle((r_bar[0], r_bar[1], r_bar[0] + 260, r_bar[3]), radius=5, fill=tc)
    sc = "#1b1b1b" if status_dark_icons else "#f4f4f4"
    d.text((24, 10), "9:41", font=f_small, fill=sc)
    d.rectangle((392, 14, 420, 26), outline=sc, width=2)
    return img, dict(header=treat_info, status_dark_icons=bool(status_dark_icons))


def card_weight():
    return smoothstep(0.56 * CARD_H, 0.71 * CARD_H, np.arange(CARD_H))[:, None] * np.ones((1, CARD_W))


def header_weight():
    return (1 - smoothstep(204, 236, np.arange(H)))[:, None] * np.ones((1, W))


def choose_backdrop_polarity(card8, sharp8u, room, bias=10.0):
    """Polarity per zone (room card, top of the room): least change wins, light text preferred.
    The name's colour then shifts with the palette during the room transition."""
    costs, pols = {}, {}
    for zone, img, wgt in (("card", card8, card_weight()), ("top", sharp8u, header_weight())):
        c = {pol: B.treat_sharp(img, wgt, pol, 4.5, room)[1]["cost"] for pol in ("light", "dark")}
        pols[zone] = "dark" if c["dark"] + bias < c["light"] else "light"
        costs[zone] = c
    return pols, costs


def room_card(card8, theme, room, name, polarity_hint=None, results=None):
    """Room card: the image sharp, text at the bottom, scrim solved at the worst spot."""
    d0 = ImageDraw.Draw(Image.new("RGB", (CARD_W, CARD_H)))
    r_name = text_rect(d0, (20, 318), name, f_card_name)
    r_meta = text_rect(d0, (20, 362), "21.5°  ·  2 lights on", f_body)
    r_switch = (264, 360, 320, 396)
    texts = [(r_name, 3.0), (r_meta, 4.5), (r_switch, 3.0)]
    if MODE == "scrim":
        lmap = B.luminance_map(card8, 4)
        pol, alpha, text_lin, scrim8, both = B.choose_polarity(lmap, 4, texts, room)
        yy = np.arange(CARD_H)[:, None, None]
        sa = alpha * smoothstep(0.42 * CARD_H, 0.70 * CARD_H, yy)
        comp8 = np.clip(np.round(card8 * (1 - sa) + scrim8 * sa), 0, 255).astype(np.uint8)
        cinfo = dict(polarity=pol, scrim=round(alpha, 3), scrim_light_text=round(both[0], 3), scrim_dark_text=round(both[1], 3))
    else:
        pol = polarity_hint
        treated, info = B.treat_sharp(card8, card_weight(), pol, 4.5, room)
        comp8 = u8(treated)
        text_lin = colour_at(B.text_tone(pol), room["neutral_chroma"], room["hue"])
        cinfo = dict(polarity=pol, **info)
    for (r, ratio), label in zip(texts, ["name (large)", "meta (text)", "switch (icon)"]):
        measure(comp8, r, text_lin, ratio, f"{theme} card {label}", results)
    img = Image.fromarray(comp8)
    d = ImageDraw.Draw(img)
    tc = hex8(text_lin)
    d.text((20, 318), name, font=f_card_name, fill=tc)
    d.text((20, 362), "21.5°  ·  2 lights on", font=f_body, fill=tc)
    d.rounded_rectangle(r_switch, radius=18, outline=tc, width=3)
    d.ellipse((r_switch[0] + 4, r_switch[1] + 4, r_switch[0] + 32, r_switch[3] - 4), fill=tc)
    mask = Image.new("L", (CARD_W, CARD_H), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, CARD_W - 1, CARD_H - 1), radius=28, fill=255)
    return img, mask, cinfo


def swatches(room, theme, roles, w=W, h=44):
    img = Image.new("RGB", (w, h), (255, 255, 255))
    d = ImageDraw.Draw(img)
    nc, hue = room["neutral_chroma"], room["hue"]
    cells = [colour_at(t, nc, hue) for t in (10, 20, 30, 40, 50, 60, 70, 80, 90, 95, 98)]
    cells += [colour_at(t, room["room_chroma"], hue) for t in (30, 50, 70, 90)]
    cw = w / len(cells)
    for i, c in enumerate(cells):
        d.rectangle((i * cw, 0, (i + 1) * cw, h), fill=hex8(c))
    return img


def compose(name, card_imgs, screens, sw, home_soft):
    pad = 16
    total_w = (CARD_W + pad) * 2 + (W + pad) * 2 + pad
    canvas = Image.new("RGB", (total_w, H + 2 * pad + 60), (235, 235, 235))
    x = pad
    for (img, mask), soft in zip(card_imgs, home_soft):
        bg = Image.fromarray(soft).crop((54, 200, 54 + CARD_W, 200 + CARD_H))
        bg.paste(img, (0, 0), mask)
        canvas.paste(Image.fromarray(soft).crop((0, 0, CARD_W, H)), (x, pad))
        canvas.paste(img, (x, pad + 260), mask)
        x += CARD_W + pad
    for s in screens:
        canvas.paste(s, (x, pad)); x += W + pad
    x = pad
    for s in sw:
        canvas.paste(s.resize((CARD_W * 2 + pad, 44)), (x, H + pad + 8)) if False else None
    canvas.paste(sw[0].resize((total_w - 2 * pad, 40)), (pad, H + pad + 10))
    d = ImageDraw.Draw(canvas)
    d.text((pad, H + pad + 52 - 4), name, font=f_small, fill="#333333")
    return canvas


def run_one(label, src8=None, generated_id=None, hue=None):
    t0 = time.time()
    results = []
    if src8 is not None:
        screen_crop = B.crop_to(src8, W / H)
        sharp8 = np.asarray(Image.fromarray(screen_crop).resize((W, H), Image.LANCZOS)).astype(np.float64)
        card8 = np.asarray(Image.fromarray(B.crop_to(src8, CARD_W / CARD_H)).resize((CARD_W, CARD_H), Image.LANCZOS))
        small = np.asarray(Image.fromarray(screen_crop).resize((AW, AH), Image.BOX))
        lin = decode(small)
        gen = None
    else:
        lin, gen = B.generated(generated_id, AW, AH, hue)
    t_dec = time.time()
    blurred = B.gaussian_like(lin, B.BLUR_SIGMA_DP / B.ANALYSIS_SCALE)
    room = B.room_colour(blurred)
    t_pal = time.time()
    if src8 is None:
        # the generated field is its own sharp image: the card shows it at card-band tones
        g8 = u8(lin)
        sharp8 = np.asarray(Image.fromarray(g8).resize((W, H), Image.BILINEAR)).astype(np.float64)
        sharp8 = np.clip(np.round(sharp8 + grain(sharp8.shape, 3)), 0, 255)
        card8 = np.asarray(Image.fromarray(B.crop_to(g8, CARD_W / CARD_H)).resize((CARD_W, CARD_H), Image.BILINEAR))
        card8 = np.clip(np.round(card8 + grain(card8.shape, 5)), 0, 255).astype(np.uint8)
    name = {"gen": "Kitchen"}.get(label, "Living Room") if src8 is not None else generated_id
    screens, cards, softs, sw, info = [], [], [], [], {}
    card_src, sharp_src = np.asarray(card8, np.float64), np.asarray(sharp8, np.float64)
    pcosts_all = {}
    for theme in ("light", "dark"):
        if src8 is None:      # generated: the sharp layers are the field itself at the theme's base tone
            gl, _ = B.generated(generated_id, AW, AH, hue, theme)
            g8 = u8(gl)
            sharp8 = np.asarray(Image.fromarray(g8).resize((W, H), Image.BILINEAR)).astype(np.float64)
            sharp8 = np.clip(np.round(sharp8 + grain(sharp8.shape, 3)), 0, 255)
            card8 = np.asarray(Image.fromarray(B.crop_to(g8, CARD_W / CARD_H)).resize((CARD_W, CARD_H), Image.BILINEAR))
            card8 = np.clip(np.round(card8 + grain(card8.shape, 5)), 0, 255).astype(np.uint8)
        elif theme == "dark":   # night gain on the sharp layers, in linear light
            card8 = to8(decode(card_src / 255.0) * B.NIGHT_GAIN)
            sharp8 = to8(decode(sharp_src / 255.0) * B.NIGHT_GAIN).astype(np.float64)
        else:
            card8, sharp8 = card_src.astype(np.uint8), sharp_src
        polarity, pcosts = (choose_backdrop_polarity(np.asarray(card8, np.uint8), np.round(sharp8).astype(np.uint8), room)
                            if MODE == "knee" else (None, None))
        pcosts_all[theme] = (polarity, pcosts)
        t8, disp, stats = soft_for(blurred, theme, room)
        roles = B.on_backdrop_roles(t8, theme, room)
        card_img, mask, cinfo = room_card(np.asarray(card8, np.uint8), theme, room, name,
                                          polarity_hint=polarity["card"] if polarity else None, results=results)
        scr, sinfo = room_screen(sharp8, disp.astype(np.float64), theme, room, roles,
                                 polarity["top"] if polarity else cinfo["polarity"], name, results)
        screens.append(scr); cards.append((card_img, mask)); softs.append(disp)
        sw.append(swatches(room, theme, roles))
        info[theme] = dict(tone_map=stats, roles=roles, card=cinfo, room_top=sinfo)
    t_end = time.time()
    canvas = compose(f"{label}  hue {room['hue']:.0f}  neutral C {room['neutral_chroma']:.3f}  room C {room['room_chroma']:.3f}",
                     cards, screens, sw, softs)
    canvas.save(out_dir / f"{label}.jpg", quality=88)
    fails = [r for r in results if not r["ok"]]
    p(f"## {label}" + (f" (generated: hue {gen['hue']}, lit from {'left' if gen['from_left'] else 'right'})" if gen else ""))
    for theme, (pol, pc) in pcosts_all.items():
        if pc:
            p(f"{theme} polarity: card {pol['card']} (cost light {pc['card']['light']}, dark {pc['card']['dark']}), "
              f"top of the room {pol['top']} (cost light {pc['top']['light']}, dark {pc['top']['dark']}); cost = mean |tone change| in the zone")
    p(f"room colour: hue {room['hue']:.1f}  source C {room['source_chroma']:.3f}  neutral C {room['neutral_chroma']:.3f}  room C {room['room_chroma']:.3f}")
    p("clusters:", json.dumps([{k: round(v, 3) for k, v in c.items()} for c in room["clusters"]]))
    for theme in ("light", "dark"):
        p(f"{theme}: {json.dumps(info[theme])}")
    worst_by_ratio = {}
    for r in results:
        key = r["ratio"]
        worst_by_ratio[key] = min(worst_by_ratio.get(key, 99), r["measured"])
    p(f"measured: {len(results)} rects, {len(fails)} below their ratio; lowest per requirement: {worst_by_ratio}")
    for r in fails:
        p("  FAIL", r)
    p(f"time (python, not representative): decode+analysis {t_dec - t0:.2f}s, blur+palette {t_pal - t_dec:.2f}s, rest {t_end - t_pal:.2f}s")
    p("")
    return results


all_results = []
if photos:
    for ph in photos:
        src = np.asarray(Image.open(ph).convert("RGB"))
        all_results += run_one(pathlib.Path(ph).stem, src8=src)
else:
    rooms = ["Living Room", "Kitchen", "Bedroom", "Bathroom", "Garden", "Hallway", "Office", "Kids Room"]
    hues = B.assign_hues(rooms)
    p("assigned hues (creation order):", hues)
    for rid in rooms:
        all_results += run_one("generated-" + rid.lower().replace(" ", "-"), generated_id=rid, hue=hues[rid])
fails = [r for r in all_results if not r["ok"]]
p(f"TOTAL: {len(all_results)} measured rects, {len(fails)} below their required ratio")
