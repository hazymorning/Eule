"""Runs the option 2 prototype and writes evidence.

usage: python3 -I run.py <photos dir> <evidence dir>
Committable output (no photo pixels): sweep.log, metrics.log, generated-*.png, swatches.png, checks.log
Local output (contains photo pixels, never committed): <evidence dir>/local/*.png
"""
import sys, os, time, json, math
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageOps
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import palette2 as p

PHOTOS, OUT = sys.argv[1], sys.argv[2]
LOCAL = os.path.join(OUT, "local")
os.makedirs(LOCAL, exist_ok=True)
W, H = 360, 800                     # mock screen in dp, drawn at 1 px per dp
SW, SH = W // p.SOFT_DP_PER_PX, H // p.SOFT_DP_PER_PX
FONT = "/usr/share/fonts/opentype/inter/Inter-%s.otf"
def font(weight, size): return ImageFont.truetype(FONT % weight, size)

log_lines = []
def log(*a):
    s = " ".join(str(x) for x in a); print(s); log_lines.append(s)

def upscale(rgb8, w, h):
    return np.asarray(Image.fromarray(rgb8).resize((w, h), Image.BILINEAR))

# ------------------------------------------------------------------ 1. contrast guarantee sweep
def sweep():
    out = []
    worst = {}
    fails = 0
    for theme in ("light", "dark"):
        lo, hi = p.BAND[theme]
        for hue in range(0, 360, 5):
            for chroma in (0.0, 0.02, 0.05, 0.1, 0.2, 0.3):
                # the band's extreme pixels at any hue and the soft chroma cap bound every soft image
                ext = []
                for bh in range(0, 360, 30):
                    for L in (lo, hi):
                        ext.append(p.luminance(p.tone(L, p.SOFT_CHROMA_CAP, bh)))
                roles = p.palette_of((hue, chroma), theme, (min(ext), max(ext)))
                checks = p.check_palette(roles, theme)
                bg = min(ext) if theme == "light" else max(ext)
                checks["onBackdrop/worst"] = p.ratio(p.luminance(roles["onBackdrop"]), bg)
                checks["onBackdropMuted/worst"] = p.ratio(p.luminance(roles["onBackdropMuted"]), bg)
                for k, v in checks.items():
                    need = p.ICON_RATIO if k.startswith("outline") else p.TEXT_RATIO
                    key = (theme, k)
                    if key not in worst or v < worst[key][0]: worst[key] = (v, hue, chroma)
                    if v < need: fails += 1
    out.append("Contrast guarantee sweep: 72 hues x 6 seed chromas x 2 themes, soft backdrop bounded by its band")
    for (theme, k), (v, hue, c) in sorted(worst.items()):
        out.append(f"  {theme:5} {k:26} worst {v:5.2f}:1 at hue {hue:3} chroma {c}")
    for theme in ("light", "dark"):
        for name, hue in p.ACCENTS.items():
            acc, on, L = p.accent_of(theme, hue)
            surf = p.palette_of((0, 0), theme)["surface"]
            worst_surf = min(p.ratio(p.luminance(acc), p.luminance(p.palette_of((h, 0.3), theme)["surface"])) for h in range(0, 360, 5))
            out.append(f"  {theme:5} accent {name:8} L={L:.3f} {p.hex8(acc)} on-accent {p.ratio(p.luminance(acc), p.luminance(on)):.2f}:1, "
                       f"accent vs any surface >= {worst_surf:.2f}:1")
            if worst_surf < p.ICON_RATIO: fails += 1
        warn, on, L = p.accent_of(theme, p.WARNING_HUE)
        out.append(f"  {theme:5} warning  L={L:.3f} {p.hex8(warn)} on-warning {p.ratio(p.luminance(warn), p.luminance(on)):.2f}:1")
    out.append(f"  failures: {fails}")
    return out

# ------------------------------------------------------------------ drawing a mock screen
def rr(d, box, r, fill): d.rounded_rectangle(box, r, fill=tuple(int(x) for x in fill))

def draw_ui(img, roles, accent, title, status, image_header=None):
    d = ImageDraw.Draw(img)
    c = lambda k: tuple(int(x) for x in roles[k])
    on_head = c("onImage") if image_header else c("onBackdrop")
    muted_head = c("onImage") if image_header else c("onBackdropMuted")
    d.text((20, 128), title, font=font("SemiBold", 30), fill=on_head)
    d.text((20, 168), status, font=font("Medium", 15), fill=muted_head)
    y0 = 380
    d.text((20, y0 - 34), "Licht", font=font("SemiBold", 17), fill=c("onBackdrop"))
    for i, (name, state, on) in enumerate([("Deckenlampe", "An · 70 %", True), ("Stehlampe", "Aus", False),
                                            ("Leselicht", "Aus", False), ("Fenster", "Geschlossen", False)]):
        x = 20 + (i % 2) * 166; y = y0 + (i // 2) * 106
        fill = accent[0] if on else roles["surface"]
        rr(d, (x, y, x + 154, y + 94), 20, fill)
        tc = tuple(int(v) for v in accent[1]) if on else c("text")
        mc = tuple(int(v) for v in accent[1]) if on else c("textMuted")
        d.ellipse((x + 14, y + 14, x + 38, y + 38), outline=tc, width=2)
        d.text((x + 14, y + 48), name, font=font("SemiBold", 15), fill=tc)
        d.text((x + 14, y + 68), state, font=font("Medium", 13), fill=mc)
    rr(d, (20, 612, 340, 700), 20, roles["surfaceRaised"])
    d.text((36, 628), "Raumtemperatur", font=font("Medium", 13), fill=c("textMuted"))
    d.text((36, 648), "21,5 °C", font=font("SemiBold", 24), fill=c("text"))

def mask_column(h):
    """Sharp at the top of the room: 1 down to 30 % of the height, smooth fall to 0 at 46 %."""
    y = np.arange(h) / (h - 1)
    t = np.clip((y - 0.30) / 0.16, 0, 1)
    return (1 - t * t * (3 - 2 * t))[:, None, None]

def room_view(sharp, soft_up, roles, theme):
    """Sharp image on top fading into the soft image; scrim over the header band; returns image and metrics."""
    m = mask_column(H)
    comp = np.round(sharp * m + soft_up * (1 - m)).astype(np.uint8)
    region = (0.0, 0.0, 1.0, 0.30)
    a, r = p.scrim_for(comp, region, roles["scrim"], roles["onImage"], p.TEXT_RATIO + 0.1)
    ys = np.arange(H) / (H - 1)
    alpha = np.where(ys < 0.30, a, np.clip(a * (1 - (ys - 0.30) / 0.08), 0, a))[:, None, None]
    comp = np.round(comp * (1 - alpha) + np.asarray(roles["scrim"]) * alpha).astype(np.uint8)
    return comp, a, r

# ------------------------------------------------------------------ 2. generated backdrops
def generated_sheet(theme):
    tiles = []
    metrics = []
    accent = p.accent_of(theme, p.ACCENTS["moss"])
    names = ["wohnzimmer", "kueche", "schlafzimmer", "bad", "flur", "garten", "buero", "kinderzimmer"]
    for i, (hue, chroma) in enumerate(p.GENERATED_SEEDS):
        seed = (float(hue), chroma)
        field = p.generated_field(seed, theme, SW, SH)
        small = p.lab_to_rgb8(field)
        up = upscale(small, W, H)
        y_small = p.worst_spot(small); y_up = p.worst_spot(up)
        roles = p.palette_of(seed, theme, y_small)
        img = Image.fromarray(up)
        draw_ui(img, roles, accent, ["Wohnzimmer", "Küche", "Schlafzimmer", "Bad", "Flur", "Garten", "Büro", "Kinderzimmer"][i],
                "2 Lichter an · 21,5 °C")
        bg = y_up[0] if theme == "light" else y_up[1]
        r_on = p.ratio(p.luminance(roles["onBackdrop"]), bg)
        r_mu = p.ratio(p.luminance(roles["onBackdropMuted"]), bg)
        chk = p.check_palette(roles, theme)
        d = ImageDraw.Draw(img)
        d.text((20, 724), f"hue {hue} C {chroma}  text on backdrop {r_on:.1f}:1  muted {r_mu:.1f}:1", font=font("Medium", 11), fill=tuple(int(x) for x in roles["onBackdropMuted"]))
        d.text((20, 742), f"card text {chk['text/surface']:.1f}:1  muted {chk['textMuted/surface']:.1f}:1", font=font("Medium", 11), fill=tuple(int(x) for x in roles["onBackdropMuted"]))
        tiles.append(img)
        metrics.append((hue, r_on, r_mu, chk["text/surface"], chk["textMuted/surface"], chk["outline/surface"],
                        len(np.unique(up[:, W // 2, 0])), y_small, y_up))
    sheet = Image.new("RGB", (W * 4 + 30, H * 2 + 10), (128, 128, 128))
    for i, t in enumerate(tiles):
        sheet.paste(t, ((i % 4) * (W + 10), (i // 4) * (H + 10)))
    sheet.save(os.path.join(OUT, f"generated-{theme}.png"))
    return metrics

# ------------------------------------------------------------------ 3. photos
def crop_to(img, aspect):
    w, h = img.size
    if w / h > aspect:
        nw = int(h * aspect); x = (w - nw) // 2; return img.crop((x, 0, x + nw, h))
    nh = int(w / aspect); y = (h - nh) // 2; return img.crop((0, y, w, y + nh))

def min_alpha(rgb8, region, scrim, on, need):
    """Continuous smallest alpha (bisection), for comparison with the token steps."""
    h, w = rgb8.shape[:2]
    x0, y0, x1, y1 = region
    sub = rgb8[int(y0 * h):int(y1 * h), int(x0 * w):int(x1 * w)].astype(np.float64)
    y_on = p.luminance(on)
    def ok(a):
        return p.ratio(y_on, float(p.luminance(np.round(sub * (1 - a) + np.asarray(scrim) * a).astype(np.uint8)).max())) >= need \
            if p.luminance(on) > 0.5 else \
            p.ratio(y_on, float(p.luminance(np.round(sub * (1 - a) + np.asarray(scrim) * a).astype(np.uint8)).min())) >= need
    lo, hi = 0.0, 1.0
    if ok(0): return 0.0
    for _ in range(14):
        mid = (lo + hi) / 2
        if ok(mid): hi = mid
        else: lo = mid
    return round(hi, 3)

def scrim_alternatives(card, screen, roles):
    """Room card band and room header band: proposed (band, light text) against three alternatives."""
    top = np.asarray(screen.resize((W, H), Image.LANCZOS))
    light_scrim, dark_text = p.tone(0.97, 0.01, 0), p.tone(0.20, 0.01, 0)
    need = p.TEXT_RATIO + 0.1
    out = {}
    for name, img, band, block in (("card", card, (0, 0.58, 1, 1), (0.05, 0.74, 0.75, 0.93)),
                                   ("header", top, (0, 0, 1, 0.30), (0.05, 0.15, 0.75, 0.23))):
        out[name] = {
            "band_light_text_step": p.scrim_for(img, band, roles["scrim"], roles["onImage"], need)[0],
            "band_light_text_continuous": min_alpha(img, band, roles["scrim"], roles["onImage"], need),
            "text_block_light_text_continuous": min_alpha(img, block, roles["scrim"], roles["onImage"], need),
            "band_dark_text_continuous": min_alpha(img, band, light_scrim, dark_text, need),
        }
    return out

def run_photo(path, swatch_rows, transitions):
    name = os.path.splitext(os.path.basename(path))[0]
    src = ImageOps.exif_transpose(Image.open(path)).convert("RGB")
    screen = crop_to(src, W / H)
    sharp = np.asarray(screen.resize((W, H), Image.LANCZOS))
    t0 = time.perf_counter()
    small = np.asarray(screen.resize((SW, SH), Image.BOX))          # ImageDecoder target size stands in
    lab = p.rgb8_to_lab(small)
    centres, weights = p.quantise(lab)
    seed = p.seed_of_image(centres, weights)
    t_q = time.perf_counter() - t0
    res = {"photo": name, "seed_hue": round(seed[0], 1), "seed_chroma": round(seed[1], 4),
           "clusters": [[round(float(x), 3) for x in c] + [round(float(w), 3)] for c, w in zip(centres, weights)]}
    panels = [Image.fromarray(sharp)]
    row = {"name": name, "clusters": (centres, weights), "seed": seed}
    for theme in ("light", "dark"):
        t1 = time.perf_counter()
        soft = p.lab_to_rgb8(p.soften(lab, theme))
        t_s = time.perf_counter() - t1
        up = upscale(soft, W, H)
        big = upscale(soft, 1080, 2400)
        y_small, y_up, y_big = p.worst_spot(soft), p.worst_spot(up), p.worst_spot(big)
        roles = p.palette_of(seed, theme, y_small)
        accent = p.accent_of(theme, p.ACCENTS["ochre"])
        bg = y_big[0] if theme == "light" else y_big[1]
        res[theme] = {
            "soft_Y_min_max": [round(y_small[0], 4), round(y_small[1], 4)],
            "rendered_1080x2400_Y_min_max": [round(y_big[0], 4), round(y_big[1], 4)],
            "onBackdrop_vs_rendered_worst": round(p.ratio(p.luminance(roles["onBackdrop"]), bg), 2),
            "onBackdropMuted_vs_rendered_worst": round(p.ratio(p.luminance(roles["onBackdropMuted"]), bg), 2),
            **{k: round(v, 2) for k, v in p.check_palette(roles, theme).items()},
            "roles": {k: p.hex8(v) for k, v in roles.items()},
            "soften_ms_python": round(t_s * 1000, 1),
        }
        home = Image.fromarray(up.copy())
        draw_ui(home, roles, accent, "Guten Abend", "4 Lichter an · Terrassentür offen")
        room, a, r = room_view(sharp.astype(np.float64), up.astype(np.float64), roles, theme)
        res[theme]["room_header_scrim"] = a
        res[theme]["room_header_ratio"] = round(r, 2)
        room_img = Image.fromarray(room)
        draw_ui(room_img, roles, accent, name.capitalize(), "3 Lichter an · 21,5 °C", image_header=True)
        panels += [home, room_img]
        row[theme] = roles
        transitions.append((name, theme, roles))
    # room card: sharp, card aspect 4:5, text band = bottom 42 %
    card = np.asarray(crop_to(screen, 312 / 390).resize((312, 390), Image.LANCZOS))
    roles = row["light"]
    a, r = p.scrim_for(card, (0, 0.58, 1, 1), roles["scrim"], roles["onImage"], p.TEXT_RATIO + 0.1)
    res["room_card_scrim"], res["room_card_ratio"] = a, round(r, 2)
    res["scrim_alternatives"] = scrim_alternatives(card, screen, roles)
    ys = np.arange(390) / 389
    alpha = np.where(ys >= 0.58, a, np.clip(a * (ys - 0.46) / 0.12, 0, a))[:, None, None]
    card_img = Image.fromarray(np.round(card * (1 - alpha) + np.asarray(roles["scrim"]) * alpha).astype(np.uint8))
    d = ImageDraw.Draw(card_img)
    on = tuple(int(x) for x in roles["onImage"])
    d.text((20, 300), name.capitalize(), font=font("SemiBold", 26), fill=on)
    d.text((20, 338), "21,5 °C · 2 Lichter an", font=font("Medium", 14), fill=on)
    res["quantise_ms_python"] = round(t_q * 1000, 1)
    sheet = Image.new("RGB", (W * 5 + 40, H), (128, 128, 128))
    for i, pnl in enumerate(panels): sheet.paste(pnl, (i * (W + 8), 0))
    sheet.paste(card_img, (5 * (W + 8) - 8 - 330 + 8, 40)) if False else None
    full = Image.new("RGB", (W * 6 + 50, H), (128, 128, 128))
    full.paste(sheet, (0, 0)); full.paste(card_img, (W * 5 + 48, 40))
    full.save(os.path.join(LOCAL, f"photo-{name}.png"))
    swatch_rows.append(row)
    return res

def swatches(rows):
    chip = 36
    roles_order = ["backdrop", "surface", "surfaceRaised", "text", "textMuted", "outline", "onBackdrop", "onBackdropMuted", "scrim"]
    img = Image.new("RGB", (40 + 230 + 60 + 2 * (len(roles_order) * chip + 20) + 40, 60 + len(rows) * (chip + 16)), (255, 255, 255))
    d = ImageDraw.Draw(img)
    f = font("Medium", 12)
    d.text((20, 14), "photo       k-means clusters (width = weight)      seed     light roles" + " " * 50 + "dark roles", font=f, fill=(0, 0, 0))
    for i, row in enumerate(rows):
        y = 44 + i * (chip + 16)
        d.text((20, y + 10), row["name"], font=f, fill=(0, 0, 0))
        x = 100
        centres, weights = row["clusters"]
        for c, w in sorted(zip(centres, weights), key=lambda t: -t[1]):
            ww = max(2, int(w * 200)); d.rectangle((x, y, x + ww, y + chip), fill=tuple(int(v) for v in p.lab_to_rgb8(c)))
            x += ww
        x = 320
        hue, ch = row["seed"]
        d.rectangle((x, y, x + chip, y + chip), fill=tuple(int(v) for v in p.tone(0.6, ch, hue)))
        x = 380
        for theme in ("light", "dark"):
            for k in roles_order:
                d.rectangle((x, y, x + chip - 2, y + chip), fill=tuple(int(v) for v in row[theme][k])); x += chip
            x += 20
    img.save(os.path.join(OUT, "swatches.png"))

# ------------------------------------------------------------------ main
if __name__ == "__main__":
    sw = sweep()
    open(os.path.join(OUT, "sweep.log"), "w").write("\n".join(sw) + "\n")
    print("\n".join(sw))
    checks = []
    for theme in ("light", "dark"):
        for m in generated_sheet(theme):
            hue, r_on, r_mu, t, tm, ol, levels, ys, yu = m
            checks.append(f"generated {theme:5} hue {hue:3}: onBackdrop {r_on:.2f} muted {r_mu:.2f} card text {t:.2f} muted {tm:.2f} "
                          f"outline {ol:.2f}; 8-bit levels down the centre column {levels}; Y soft {ys[0]:.4f}..{ys[1]:.4f} rendered {yu[0]:.4f}..{yu[1]:.4f}")
    rows, transitions, results = [], [], []
    for f in sorted(os.listdir(PHOTOS)):
        if f.endswith(".jpg"):
            results.append(run_photo(os.path.join(PHOTOS, f), rows, transitions))
    swatches(rows)
    import palette2_v1 as v1
    cmp = Image.new("RGB", (8 * (W // 2 + 6), 3 * (H // 2 + 6)), (128, 128, 128))
    for i, f in enumerate(sorted(x for x in os.listdir(PHOTOS) if x.endswith(".jpg"))):
        screen = crop_to(ImageOps.exif_transpose(Image.open(os.path.join(PHOTOS, f))).convert("RGB"), W / H)
        small = np.asarray(screen.resize((SW, SH), Image.BOX)); lab = p.rgb8_to_lab(small)
        cmp.paste(screen.resize((W // 2, H // 2)), (i * (W // 2 + 6), 0))
        cmp.paste(Image.fromarray(upscale(v1.lab_to_rgb8(v1.soften(lab, "light")), W // 2, H // 2)), (i * (W // 2 + 6), H // 2 + 6))
        cmp.paste(Image.fromarray(upscale(p.lab_to_rgb8(p.soften(lab, "light")), W // 2, H // 2)), (i * (W // 2 + 6), 2 * (H // 2 + 6)))
    cmp.save(os.path.join(LOCAL, "soft-light-before-after.png"))
    # transition: Oklab lerp between consecutive rooms' palettes keeps card text legible mid-way?
    worst_mid = (99, None)
    by_theme = {"light": [t for t in transitions if t[1] == "light"], "dark": [t for t in transitions if t[1] == "dark"]}
    for theme, lst in by_theme.items():
        for (n1, _, r1), (n2, _, r2) in zip(lst, lst[1:] + lst[:1]):
            for t in (0.25, 0.5, 0.75):
                mid = {k: p.lab_to_rgb8(p.rgb8_to_lab(r1[k]) * (1 - t) + p.rgb8_to_lab(r2[k]) * t) for k in r1}
                v = p.ratio(p.luminance(mid["text"]), p.luminance(mid["surface"]))
                v2 = p.ratio(p.luminance(mid["textMuted"]), p.luminance(mid["surface"]))
                if min(v, v2) < worst_mid[0]: worst_mid = (min(v, v2), f"{theme} {n1}->{n2} t={t}")
    checks.append(f"transition: worst text or textMuted on surface while lerping palettes in OKLab: {worst_mid[0]:.2f}:1 ({worst_mid[1]})")
    dips = []
    for r in results:
        for theme in ("light", "dark"):
            s, b = r[theme]["soft_Y_min_max"], r[theme]["rendered_1080x2400_Y_min_max"]
            dips.append((s[0] - b[0], b[1] - s[1], r["photo"], theme))
    checks.append(f"bilinear upscale 45x100 -> 1080x2400: largest drop of min Y below the soft image's min {max(d[0] for d in dips):.5f}, "
                  f"largest rise of max Y above its max {max(d[1] for d in dips):.5f}")
    open(os.path.join(OUT, "checks.log"), "w").write("\n".join(checks) + "\n")
    print("\n".join(checks))
    with open(os.path.join(OUT, "metrics.log"), "w") as fh:
        for r in results:
            fh.write(json.dumps(r) + "\n")
    for r in results:
        print(r["photo"], "seed", r["seed_hue"], r["seed_chroma"], "| light onBackdrop", r["light"]["onBackdrop_vs_rendered_worst"],
              "muted", r["light"]["onBackdropMuted_vs_rendered_worst"], "header scrim", r["light"]["room_header_scrim"],
              "| dark onBackdrop", r["dark"]["onBackdrop_vs_rendered_worst"], "muted", r["dark"]["onBackdropMuted_vs_rendered_worst"],
              "header scrim", r["dark"]["room_header_scrim"], "| card scrim", r["room_card_scrim"], r["room_card_ratio"],
              "| q ms", r["quantise_ms_python"])
        print("   scrims", json.dumps(r["scrim_alternatives"]))
