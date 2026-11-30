"""Prototype for palette option 1: Celebi + Score + HCT tonal palettes, a soft backdrop baked once
into a small bitmap, and the contrast guarantee measured on the rendered pixels.

Run with a venv that has materialyoucolor (a Python port of Material Color Utilities whose quantiser
is MCU's own C++), numpy and pillow:
    venv/bin/python -I proto/palette_proto.py <out dir> <image dir> [<image dir> ...]
"""
import json
import math
import sys
import time
import zlib
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from materialyoucolor.hct import Hct
from materialyoucolor.palettes.tonal_palette import TonalPalette
from materialyoucolor.quantize import QuantizeCelebi
from materialyoucolor.score.score import Score

# ------------------------------------------------------------------ parameters (proposed tokens)
SCREEN = (1080, 2400)            # px; a 20:9 phone at 2.625 px per dp
ANALYSIS_AREA = 112 * 112        # android.app.WallpaperColors MAX_WALLPAPER_EXTRACTION_AREA
CLUSTERS = 128                   # WallpaperColors and MDC DynamicColorsOptions use 128
SOFT_DIVISOR = 8                 # soft bitmap = screen / 8 per axis = 135 x 300 px
BLUR_SIGMA = 4.0                 # soft-bitmap px; = 32 screen px = 12 dp
SATURATION = 0.75                # android.graphics.ColorMatrix.setSaturation
NEUTRAL_DIVISOR = 8.0            # MCU CONTENT/FIDELITY neutral: source chroma / 8
NEUTRAL_CAP = 6.0
VARIANT_ADD, VARIANT_CAP = 4.0, 10.0   # MCU CONTENT neutral variant: chroma / 8 + 4
TINT_DIVISOR, TINT_CAP = 3.0, 12.0     # scrim tint and generated backdrops
THEMES = {
    "light": dict(scrim=94, min_alpha=0.40, text=10, variant=30, surface=98, raised=100,
                  gen_base=88.0, gen_span=6.0, gen_pool=4.0, accent=40, on_accent=100, warning=40, on_warning=100),
    "dark": dict(scrim=8, min_alpha=0.50, text=94, variant=80, surface=18, raised=24,
                 gen_base=10.0, gen_span=4.0, gen_pool=3.0, accent=80, on_accent=20, warning=80, on_warning=20),
}
IMAGE_TEXT_TONE, IMAGE_SCRIM_TONE = 99, 6   # text on sharp images: light, both themes
TEXT_RATIO, LARGE_RATIO = 4.5, 3.0
MARGIN = 0.1                     # solve for 4.6:1
GENERATED = [  # (name, HCT hue, chroma); no hue in 250..330 (blue-violet to magenta)
    ("stone", 60.0, 3.0), ("sand", 75.0, 8.0), ("linen", 90.0, 5.0), ("olive", 105.0, 8.0),
    ("sage", 140.0, 7.0), ("eucalyptus", 175.0, 6.0), ("slate", 220.0, 5.0), ("clay", 50.0, 8.0),
]
ACCENTS = [("amber", 70.0, 40.0), ("moss", 130.0, 36.0), ("teal", 190.0, 32.0),
           ("ocean", 235.0, 36.0), ("graphite", 60.0, 4.0)]
WARNING = (28.0, 60.0)           # fixed: red-orange
INTER = "/usr/share/fonts/opentype/inter/Inter-{}.otf"


def font(weight, size):
    return ImageFont.truetype(INTER.format(weight), size)


# ------------------------------------------------------------------ WCAG 2.2 maths
def to_linear(c):
    c = np.asarray(c, dtype=np.float64)
    return np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)


def luminance(rgb):
    lin = to_linear(rgb)
    return lin[..., 0] * 0.2126 + lin[..., 1] * 0.7152 + lin[..., 2] * 0.0722


def ratio(y1, y2):
    return (max(y1, y2) + 0.05) / (min(y1, y2) + 0.05)


def worst_ratio(bg, text_rgb):
    """Contrast of text over the worst pixel of bg; bg is what is on screen."""
    y = luminance(bg)
    yt = float(luminance(text_rgb))
    if yt <= y.min():
        return ratio(yt, float(y.min()))
    if yt >= y.max():
        return ratio(yt, float(y.max()))
    return 1.0


def argb_to_rgb(argb):
    return np.array([(argb >> 16) & 255, (argb >> 8) & 255, argb & 255], dtype=np.float64) / 255.0


def rgb_hex(rgb):
    r, g, b = np.clip(np.round(np.asarray(rgb) * 255), 0, 255).astype(int)
    return f"#{r:02x}{g:02x}{b:02x}"


def tone(palette, t):
    return argb_to_rgb(palette.tone(t))


def quantise8(arr, dither=False, seed=0):
    if dither:
        arr = arr + (np.random.default_rng(seed).random(arr.shape) - 0.5) / 255.0
    return np.clip(np.round(arr * 255.0), 0, 255) / 255.0


# ------------------------------------------------------------------ image steps
def crop_to_screen(img):
    w, h = img.size
    target = SCREEN[0] / SCREEN[1]
    if w / h > target:
        nw = int(h * target)
        img = img.crop(((w - nw) // 2, 0, (w - nw) // 2 + nw, h))
    else:
        nh = int(w / target)
        img = img.crop((0, (h - nh) // 2, w, (h - nh) // 2 + nh))
    return img.resize(SCREEN, Image.LANCZOS)


def seed_of(img):
    w, h = img.size
    scale = math.sqrt(ANALYSIS_AREA / (w * h))
    small = np.asarray(img.resize((round(w * scale), round(h * scale)), Image.BOX), dtype=np.uint32)
    pixels = [int(v) for v in ((0xFF << 24) | (small[..., 0] << 16) | (small[..., 1] << 8) | small[..., 2]).ravel()]
    t0 = time.perf_counter()
    counts = QuantizeCelebi(pixels, CLUSTERS)
    t1 = time.perf_counter()
    dominant = max(counts.items(), key=lambda kv: kv[1])[0]
    ranked = Score.score(counts, desired=4, fallback_color_argb=dominant, filter=True)
    return dict(seed=ranked[0], ranked=ranked, dominant=dominant, clusters=len(counts),
                size=[small.shape[1], small.shape[0]], quantise_ms=(t1 - t0) * 1e3)


def gaussian_blur(arr, sigma):
    radius = int(math.ceil(sigma * 3))
    x = np.arange(-radius, radius + 1)
    k = np.exp(-(x * x) / (2 * sigma * sigma))
    k /= k.sum()
    out = arr
    for axis in (0, 1):
        pad = [(0, 0)] * arr.ndim
        pad[axis] = (radius, radius)
        p = np.pad(out, pad, mode="edge")
        acc = np.zeros_like(out)
        for i, wt in enumerate(k):
            sl = [slice(None)] * arr.ndim
            sl[axis] = slice(i, i + out.shape[axis])
            acc += wt * p[tuple(sl)]
        out = acc
    return out


def saturate(arr, s):
    lum = arr[..., 0] * 0.213 + arr[..., 1] * 0.715 + arr[..., 2] * 0.072
    return lum[..., None] + s * (arr - lum[..., None])


def bilinear_up(arr, factor):
    """What the GPU draws when the soft bitmap is scaled up with bilinear filtering."""
    h, w, _ = arr.shape
    ys = (np.arange(h * factor) + 0.5) / factor - 0.5
    xs = (np.arange(w * factor) + 0.5) / factor - 0.5
    y0 = np.clip(np.floor(ys).astype(int), 0, h - 1)
    x0 = np.clip(np.floor(xs).astype(int), 0, w - 1)
    y1, x1 = np.clip(y0 + 1, 0, h - 1), np.clip(x0 + 1, 0, w - 1)
    fy = np.clip(ys - np.floor(ys), 0, 1)[:, None, None]
    fx = np.clip(xs - np.floor(xs), 0, 1)[None, :, None]
    a, b, c, d = arr[y0][:, x0], arr[y0][:, x1], arr[y1][:, x0], arr[y1][:, x1]
    return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy


# ------------------------------------------------------------------ palette
def palettes(hue, chroma):
    return dict(
        hue=hue, chroma=chroma,
        neutral=TonalPalette.from_hue_and_chroma(hue, min(chroma / NEUTRAL_DIVISOR, NEUTRAL_CAP)),
        variant=TonalPalette.from_hue_and_chroma(hue, min(chroma / NEUTRAL_DIVISOR + VARIANT_ADD, VARIANT_CAP)),
        tint=TonalPalette.from_hue_and_chroma(hue, min(chroma / TINT_DIVISOR, TINT_CAP)),
    )


def roles(pal, theme):
    p = THEMES[theme]
    return dict(
        backdrop_scrim=tone(pal["tint"], p["scrim"]),
        on_backdrop=tone(pal["neutral"], p["text"]),
        surface=tone(pal["neutral"], p["surface"]),
        surface_raised=tone(pal["neutral"], p["raised"]),
        on_surface=tone(pal["neutral"], p["text"]),
        on_surface_variant=tone(pal["variant"], p["variant"]),
        image_scrim=tone(pal["tint"], IMAGE_SCRIM_TONE),
        on_image=tone(pal["neutral"], IMAGE_TEXT_TONE),
    )


# ------------------------------------------------------------------ the contrast guarantee
def solve_alpha(base, scrim_rgb, text_rgb, min_alpha, need):
    """Smallest scrim alpha >= min_alpha for which text passes at the worst pixel (bisection)."""
    def ok(a):
        return worst_ratio(quantise8((1 - a) * base + a * scrim_rgb), text_rgb) >= need
    if ok(min_alpha):
        return min_alpha
    if not ok(1.0):
        return None
    lo, hi = min_alpha, 1.0
    for _ in range(12):
        mid = (lo + hi) / 2
        lo, hi = (lo, mid) if ok(mid) else (mid, hi)
    return hi


def soft_backdrop(crop, r, theme):
    t0 = time.perf_counter()
    w, h = SCREEN[0] // SOFT_DIVISOR, SCREEN[1] // SOFT_DIVISOR
    small = np.asarray(crop.resize((w, h), Image.BOX), dtype=np.float64) / 255.0
    base = np.clip(saturate(gaussian_blur(small, BLUR_SIGMA), SATURATION), 0, 1)
    t1 = time.perf_counter()
    alpha = solve_alpha(base, r["backdrop_scrim"], r["on_backdrop"], THEMES[theme]["min_alpha"], TEXT_RATIO + MARGIN)
    t2 = time.perf_counter()
    return quantise8((1 - alpha) * base + alpha * r["backdrop_scrim"]), alpha, (t1 - t0) * 1e3, (t2 - t1) * 1e3


def generated_backdrop(hue, chroma, theme, room_key):
    """A calm field in one hue: light falls from the top, one soft pool of light; dithered."""
    w, h = SCREEN[0] // SOFT_DIVISOR, SCREEN[1] // SOFT_DIVISOR
    p = THEMES[theme]
    pal = TonalPalette.from_hue_and_chroma(hue, chroma)
    key = zlib.crc32(room_key.encode())
    px, py = 0.2 + 0.6 * ((key & 0xFF) / 255.0), 0.08 + 0.22 * (((key >> 8) & 0xFF) / 255.0)
    yy, xx = np.mgrid[0:h, 0:w]
    d = np.sqrt(((xx / (w - 1)) - px) ** 2 * (w / h) ** 2 + ((yy / (h - 1)) - py) ** 2)
    t = p["gen_base"] + p["gen_span"] * (0.5 - yy / (h - 1)) + p["gen_pool"] * np.exp(-(d / 0.35) ** 2)
    steps = np.arange(0, 100.25, 0.25)
    lut = to_linear(np.array([argb_to_rgb(pal.tone(float(s))) for s in steps]))
    idx = np.clip(t / 0.25, 0, len(steps) - 1)
    i0 = np.floor(idx).astype(int)
    i1 = np.minimum(i0 + 1, len(steps) - 1)
    lin = lut[i0] * (1 - (idx - i0))[..., None] + lut[i1] * (idx - i0)[..., None]
    rgb = np.where(lin <= 0.0031308, lin * 12.92, 1.055 * np.power(lin, 1 / 2.4) - 0.055)
    return quantise8(rgb, dither=True, seed=key)


def protection_profile(length, band, fade):
    """Alpha multiplier from an edge: 1 across the text band, then a smoothstep fade to 0."""
    d = np.arange(length, dtype=np.float64)
    t = np.clip((d - band) / fade, 0, 1)
    return 1 - (3 * t * t - 2 * t * t * t)


# ------------------------------------------------------------------ renders
def to_img(arr):
    return Image.fromarray((np.clip(arr, 0, 1) * 255).round().astype(np.uint8))


def rgbt(rgb):
    return tuple(int(round(c * 255)) for c in rgb)


TOP_BAND = (130, 420)            # room title and its line, px from the top
CARD = (860, 1160)               # room card size on Home, px
CARD_BAND = 300                  # name and line, px from the card's bottom


def draw_room(sharp, soft_low, r, image_backdrop, a_top, title):
    W, H = SCREEN
    soft = bilinear_up(soft_low, SOFT_DIVISOR)
    s = np.asarray(sharp, dtype=np.float64) / 255.0
    text_top = r["on_image"] if image_backdrop else r["on_backdrop"]
    if image_backdrop and a_top:
        prof = protection_profile(H, TOP_BAND[1], 0.12 * H)[:, None, None] * a_top
        s = (1 - prof) * s + prof * r["image_scrim"]
    m = np.ones((H, 1, 1))
    m0, m1 = int(H * 0.26), int(H * 0.40)
    t = np.linspace(0, 1, m1 - m0)
    m[m0:m1, 0, 0] = 1 - (3 * t * t - 2 * t ** 3)
    m[m1:] = 0
    img = to_img(m * s + (1 - m) * soft)
    d = ImageDraw.Draw(img)
    d.text((64, 190), title, font=font("SemiBold", 92), fill=rgbt(text_top))
    d.text((66, 312), "21,5 °C · 2 lights on", font=font("Medium", 42), fill=rgbt(text_top))
    y = 1040
    for group, cards in (("Lights", ["Ceiling", "Floor lamp", "Shelf"]), ("Climate", ["Radiator", "Window"])):
        d.text((64, y), group, font=font("SemiBold", 42), fill=rgbt(r["on_backdrop"]))
        y += 72
        for i, name in enumerate(cards):
            x = 48 + (i % 2) * 504
            if i and i % 2 == 0:
                y += 300
            d.rounded_rectangle((x, y, x + 480, y + 270), radius=56, fill=rgbt(r["surface"]))
            d.text((x + 40, y + 150), name, font=font("SemiBold", 42), fill=rgbt(r["on_surface"]))
            d.text((x + 40, y + 205), "Off" if i % 2 else "60 %", font=font("Medium", 36), fill=rgbt(r["on_surface_variant"]))
        y += 340
    return img


def card_image(sharp, r, image_backdrop, a_card, name):
    W, H = CARD
    sx, sy = (SCREEN[0] - W) // 2, (SCREEN[1] - H) // 2
    c = np.asarray(sharp, dtype=np.float64)[sy:sy + H, sx:sx + W] / 255.0
    text = r["on_image"] if image_backdrop else r["on_backdrop"]
    if image_backdrop and a_card:
        prof = protection_profile(H, CARD_BAND, 0.30 * H)[::-1][:, None, None] * a_card
        c = (1 - prof) * c + prof * r["image_scrim"]
    img = to_img(c)
    d = ImageDraw.Draw(img)
    d.text((56, H - 260), name, font=font("SemiBold", 84), fill=rgbt(text))
    d.text((58, H - 140), "21,5 °C · 2 lights on", font=font("Medium", 42), fill=rgbt(text))
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, W, H), radius=72, fill=255)
    return img, mask


def draw_home(home_soft_low, r_home, cards, theme):
    """Home: greeting and status line on the Home backdrop, room cards with the next one showing."""
    img = to_img(bilinear_up(home_soft_low, SOFT_DIVISOR))
    d = ImageDraw.Draw(img)
    d.text((64, 200), "Good evening", font=font("Medium", 48), fill=rgbt(r_home["on_backdrop"]))
    d.text((64, 268), "4 lights on · Patio door open", font=font("SemiBold", 64), fill=rgbt(r_home["on_backdrop"]))
    x = 72
    for card, mask in cards:
        img.paste(card, (x, 720), mask)
        x += CARD[0] + 32
    d.text((64, 1950), "Weather and favourites follow here", font=font("Medium", 40), fill=rgbt(r_home["on_backdrop"]))
    return img


def sheet(panels, labels, scale=0.25):
    ims = [p.resize((int(p.width * scale), int(p.height * scale)), Image.LANCZOS) for p in panels]
    s = Image.new("RGB", (sum(i.width for i in ims) + 12 * (len(ims) + 1), max(i.height for i in ims) + 48), (246, 246, 244))
    d = ImageDraw.Draw(s)
    x = 12
    for im, lab in zip(ims, labels):
        s.paste(im, (x, 40))
        d.text((x, 10), lab, font=font("Medium", 17), fill=(20, 20, 20))
        x += im.width + 12
    return s


# ------------------------------------------------------------------ main
def analyse(path, theme_results):
    crop = crop_to_screen(Image.open(path).convert("RGB"))
    s = seed_of(crop)
    seed = Hct.from_int(s["seed"])
    pal = palettes(seed.hue, seed.chroma)
    entry = dict(image=path.name, seed=f"#{s['seed'] & 0xFFFFFF:06x}",
                 seed_hct=[round(seed.hue, 1), round(seed.chroma, 1), round(seed.tone, 1)],
                 dominant=f"#{s['dominant'] & 0xFFFFFF:06x}",
                 dominant_hct=[round(v, 1) for v in (Hct.from_int(s["dominant"]).hue, Hct.from_int(s["dominant"]).chroma, Hct.from_int(s["dominant"]).tone)],
                 ranked=[f"#{c & 0xFFFFFF:06x}" for c in s["ranked"]], clusters=s["clusters"], analysis_px=s["size"],
                 quantise_ms=round(s["quantise_ms"], 1))
    panels, labels = [crop], [f"{path.stem}: seed H{seed.hue:.0f} C{seed.chroma:.0f}"]
    sharp = np.asarray(crop, dtype=np.float64) / 255.0
    for theme in ("light", "dark"):
        r = roles(pal, theme)
        soft, alpha, blur_ms, solve_ms = soft_backdrop(crop, r, theme)
        rendered = quantise8(bilinear_up(soft, SOFT_DIVISOR))
        top_band = sharp[TOP_BAND[0]:TOP_BAND[1], 40:SCREEN[0] - 40]
        a_top = solve_alpha(top_band, r["image_scrim"], r["on_image"], 0.0, TEXT_RATIO + MARGIN)
        sx, sy = (SCREEN[0] - CARD[0]) // 2, (SCREEN[1] - CARD[1]) // 2
        card_band = sharp[sy + CARD[1] - CARD_BAND: sy + CARD[1] - 60, sx + 40: sx + CARD[0] - 40]
        a_card = solve_alpha(card_band, r["image_scrim"], r["on_image"], 0.0, TEXT_RATIO + MARGIN)
        # measured after applying, on the pixels as drawn
        top_after = quantise8((1 - a_top) * top_band + a_top * r["image_scrim"])
        card_after = quantise8((1 - a_card) * card_band + a_card * r["image_scrim"])
        entry[theme] = dict(
            backdrop_scrim=rgb_hex(r["backdrop_scrim"]), on_backdrop=rgb_hex(r["on_backdrop"]),
            surface=rgb_hex(r["surface"]), image_scrim=rgb_hex(r["image_scrim"]),
            soft_alpha=round(alpha, 3), soft_worst_bitmap=round(worst_ratio(soft, r["on_backdrop"]), 2),
            soft_worst_rendered=round(worst_ratio(rendered, r["on_backdrop"]), 2),
            top_alpha=round(a_top, 3), top_worst=round(worst_ratio(top_after, r["on_image"]), 2),
            card_alpha=round(a_card, 3), card_worst=round(worst_ratio(card_after, r["on_image"]), 2),
            blur_ms=round(blur_ms, 1), solve_ms=round(solve_ms, 1))
        theme_results.setdefault(theme, []).append((crop, soft, r, a_card))
        to_img(soft).save(SOFT_OUT / f"{path.stem}-soft-{theme}.png")
        panels += [to_img(rendered), draw_room(crop, soft, r, True, a_top, "Living room")]
        labels += [f"soft {theme} a={alpha:.2f} worst {entry[theme]['soft_worst_rendered']}",
                   f"room {theme} top a={a_top:.2f} worst {entry[theme]['top_worst']}"]
        card, mask = card_image(crop, r, True, a_card, "Living room")
        bg = Image.new("RGB", card.size, (246, 246, 244))
        bg.paste(card, (0, 0), mask)
        panels.append(bg)
        labels.append(f"room card {theme} a={a_card:.2f} worst {entry[theme]['card_worst']}")
    return entry, sheet(panels, labels)


def main(out_dir, *image_dirs):
    out = Path(out_dir)
    out.mkdir(parents=True, exist_ok=True)
    global SOFT_OUT
    SOFT_OUT = out / "soft"
    SOFT_OUT.mkdir(exist_ok=True)
    report = dict(parameters=dict(screen=SCREEN, analysis_area=ANALYSIS_AREA, clusters=CLUSTERS, soft_divisor=SOFT_DIVISOR,
                                  blur_sigma=BLUR_SIGMA, saturation=SATURATION, themes=THEMES, margin=MARGIN),
                  images=[], generated=[], pairs=[])
    for image_dir in image_dirs:
        cards_by_theme = {}
        for path in sorted(list(Path(image_dir).glob("*.jpg")) + list(Path(image_dir).glob("*.png"))):
            entry, sh = analyse(path, cards_by_theme)
            sh.save(out / f"{Path(image_dir).name}-{path.stem}.png")
            report["images"].append(entry)
            print(json.dumps(entry))
    # generated backdrops: rooms and Home, light and dark
    for theme in ("light", "dark"):
        panels, labels = [], []
        gen = {}
        for name, hue, chroma in GENERATED:
            low = generated_backdrop(hue, chroma, theme, name)
            r = roles(palettes(hue, chroma * TINT_DIVISOR), theme)
            rendered = quantise8(bilinear_up(low, SOFT_DIVISOR))
            gen[name] = (low, r)
            w_text = worst_ratio(rendered, r["on_backdrop"])
            report["generated"].append(dict(theme=theme, name=name, hue=hue, chroma=chroma, worst_text=round(w_text, 2),
                                            surface=rgb_hex(r["surface"]), on_backdrop=rgb_hex(r["on_backdrop"])))
            panels.append(draw_room(to_img(rendered), low, r, False, None, name.capitalize()))
            labels.append(f"{theme} {name} H{hue:.0f} C{chroma:.0f} worst {w_text:.1f}")
        sheet(panels, labels, scale=0.22).save(out / f"generated-{theme}.png")
        # Home: generated stone backdrop, one image card (tidy living room) and one generated card
        home_low, r_home = gen["stone"]
        pic = crop_to_screen(Image.open(Path(image_dirs[0]) / "living.jpg").convert("RGB")) if (Path(image_dirs[0]) / "living.jpg").exists() else None
        cards = []
        if pic is not None:
            pal = palettes(Hct.from_int(seed_of(pic)["seed"]).hue, Hct.from_int(seed_of(pic)["seed"]).chroma)
            r = roles(pal, theme)
            sharp = np.asarray(pic, dtype=np.float64) / 255.0
            sx, sy = (SCREEN[0] - CARD[0]) // 2, (SCREEN[1] - CARD[1]) // 2
            band = sharp[sy + CARD[1] - CARD_BAND: sy + CARD[1] - 60, sx + 40: sx + CARD[0] - 40]
            a = solve_alpha(band, r["image_scrim"], r["on_image"], 0.0, TEXT_RATIO + MARGIN)
            cards.append(card_image(pic, r, True, a, "Living room"))
        low, r = gen["sage"]
        cards.append(card_image(to_img(quantise8(bilinear_up(low, SOFT_DIVISOR))), r, False, None, "Kitchen"))
        draw_home(home_low, r_home, cards, theme).save(out / f"home-{theme}.png")
    # fixed tone pairs: true for every room because roles are fixed tones of per-room palettes
    for theme in ("light", "dark"):
        p = THEMES[theme]
        def tr(a, b):
            return round(ratio(float(luminance(tone(TonalPalette.from_hue_and_chroma(0, 0), a))),
                               float(luminance(tone(TonalPalette.from_hue_and_chroma(0, 0), b)))), 2)
        report["pairs"].append(dict(theme=theme, on_surface_vs_surface=tr(p["text"], p["surface"]),
                                    on_surface_vs_raised=tr(p["text"], p["raised"]),
                                    variant_vs_surface=tr(p["variant"], p["surface"]),
                                    accent_vs_surface=tr(p["accent"], p["surface"]), accent_vs_raised=tr(p["accent"], p["raised"]),
                                    on_accent_vs_accent=tr(p["on_accent"], p["accent"]),
                                    warning_vs_surface=tr(p["warning"], p["surface"]), on_warning_vs_warning=tr(p["on_warning"], p["warning"]),
                                    on_image_vs_image_scrim=tr(IMAGE_TEXT_TONE, IMAGE_SCRIM_TONE)))
    # accent swatches on two room surfaces per theme
    sw = Image.new("RGB", (1200, 420), (246, 246, 244))
    d = ImageDraw.Draw(sw)
    for row, theme in enumerate(("light", "dark")):
        p = THEMES[theme]
        for col, (name, hue, chroma) in enumerate(ACCENTS + [("warning", *WARNING)]):
            tp = TonalPalette.from_hue_and_chroma(hue, chroma)
            surface = tone(palettes(105.0, 40.0)["neutral"], p["surface"])
            x, y = 20 + col * 196, 20 + row * 200
            d.rounded_rectangle((x, y, x + 180, y + 150), radius=28, fill=rgbt(surface))
            d.rounded_rectangle((x + 20, y + 30, x + 160, y + 100), radius=35,
                                fill=rgbt(tone(tp, p["warning" if name == "warning" else "accent"])))
            d.text((x + 34, y + 48), "On", font=font("SemiBold", 26),
                   fill=rgbt(tone(tp, p["on_warning" if name == "warning" else "on_accent"])))
            d.text((x + 20, y + 112), f"{name}", font=font("Medium", 20), fill=rgbt(tone(palettes(105.0, 40.0)["neutral"], p["text"])))
    sw.save(out / "accents.png")
    (out / "report.json").write_text(json.dumps(report, indent=1))
    print(json.dumps(report["pairs"], indent=1))
    for g in report["generated"]:
        print(json.dumps(g))


if __name__ == "__main__":
    main(sys.argv[1], *sys.argv[2:])
