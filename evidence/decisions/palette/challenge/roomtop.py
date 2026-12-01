"""Room top in the jury's Direction E geometry, light and dark, on real photos.
E (lib/ui.js): soft layer = blur 30 dp, saturate .85, wall overlay .76/.80 -> .82;
sharp wrap 360 dp, masked 1 -> 0 from 42 % to 100 %, inner tone ramp 0 (28 %) -> wallTopA (62 %);
top scrim 72 dp black .34 -> 0. Title block 0.64..0.86 of 360 dp.
Compares (a) E: title in theme ink, no extra scrim, with (b) the favourite's rule
'image text is light in both themes' + solved black gradient scrim in the title zone.
Usage: python -I roomtop.py <out_dir> <photo>..."""
import sys, json
from pathlib import Path
import numpy as np
from PIL import Image, ImageFilter, ImageDraw, ImageFont

S = 2  # px per dp
W, H = 412 * S, 520 * S
FONT = "/usr/share/fonts/opentype/inter/Inter-SemiBold.otf"
M1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929], [0.2119034982, 0.6806995451, 0.1073969566], [0.0883024619, 0.2817188376, 0.6299787005]])
M2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468], [1.9779984951, -2.4285922050, 0.4505937099], [0.0259040371, 0.7827717662, -0.8086757660]])

def lin(c8):
    c = np.asarray(c8, float) / 255
    return np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)

def enc(l):
    l = np.clip(l, 0, 1)
    return np.where(l <= 0.0031308, l * 12.92, 1.055 * l ** (1 / 2.4) - 0.055) * 255

def lum(c8):
    l = lin(c8); return l[..., 0] * .2126 + l[..., 1] * .7152 + l[..., 2] * .0722

def to_lab(c8):
    return np.cbrt(lin(c8) @ M1.T) @ M2.T

def oklch(L, C, h):
    for _ in range(30):
        a, b = C * np.cos(np.radians(h)), C * np.sin(np.radians(h))
        lms = np.array([L, a, b]) @ np.linalg.inv(M2).T
        rgb = (lms ** 3) @ np.linalg.inv(M1).T
        if rgb.min() >= -1e-4 and rgb.max() <= 1 + 1e-4: break
        C *= 0.9
    return enc(rgb)

def seed(img):
    px = to_lab(np.asarray(img.convert("RGB").resize((64, 48), Image.BILINEAR), float).reshape(-1, 3))
    cen = px[np.linspace(0, len(px) - 1, 6).astype(int)].copy()
    for _ in range(10):
        lab = np.argmin(((px[:, None] - cen[None]) ** 2).sum(-1), 1)
        cen = np.array([px[lab == k].mean(0) if (lab == k).any() else cen[k] for k in range(6)])
    cnt = np.bincount(lab, minlength=6)
    for k in np.argsort(-cnt):
        L, a, b = cen[k]; C = np.hypot(a, b)
        if C > 0.02 and 0.25 < L < 0.92:
            return min(C, 0.05), np.degrees(np.arctan2(b, a)) % 360
    return 0.01, 60.0

def cover(img, w, h, ybias=0.5):
    iw, ih = img.size; s = max(w / iw, h / ih)
    img = img.resize((round(iw * s) + 1, round(ih * s) + 1), Image.LANCZOS)
    iw, ih = img.size; x = (iw - w) // 2; y = int((ih - h) * ybias)
    return np.asarray(img.crop((x, y, x + w, y + h)).convert("RGB"), float)

def over(dst, src, a):
    return dst * (1 - a[..., None]) + src * a[..., None]

def ramp(y, stops):  # stops: [(pos, value)] linear in y fraction
    ys, vs = zip(*stops); return np.interp(y, ys, vs)

def compose(photo, theme):
    cs, h = seed(photo)
    wt = oklch(*(.935, .55 * cs) if theme == "light" else (.275, .5 * cs), h)
    wb = oklch(*(.90, .75 * cs) if theme == "light" else (.215, .55 * cs), h)
    ink = oklch(.20 if theme == "light" else .97, 0.01, h)
    yy = np.arange(H)[:, None] / (915 * S)  # full-screen fraction for wall/tone
    wall = wt[None, None] * (1 - yy[..., None]) + wb[None, None] * yy[..., None]
    wall = np.broadcast_to(wall, (H, W, 3)).copy()
    # soft layer from a full-screen cover (915 dp) cropped to our window
    full = Image.fromarray(cover(photo, W, 915 * S).astype(np.uint8))
    soft = full.filter(ImageFilter.GaussianBlur(30 * S))
    g = np.asarray(soft.convert("L"), float)[..., None]
    soft = np.asarray(soft, float); soft = g + (soft - g) * 0.85
    soft = soft[:H]
    a0 = .76 if theme == "light" else .80
    ta = ramp(yy[:, 0], [(0, a0), (1, .82)])[:, None] * np.ones((1, W))
    tone = wall  # E uses wallTop->wallBottom gradient for the tone too
    soft_toned = over(soft, tone, ta)
    # sharp wrap, 360 dp
    sh = cover(photo, W, 360 * S, 0.35)
    fy = np.arange(360 * S)[:, None] / (360 * S) * np.ones((1, W))
    tone_a = ramp(fy, [(0, 0), (.28, 0), (.62, a0), (1, a0)])
    sharp_t = over(sh, np.broadcast_to(wt, sh.shape), tone_a)
    mask = ramp(fy, [(0, 1), (.42, 1), (1, 0)])
    out = soft_toned.copy()
    out[:360 * S] = over(soft_toned[:360 * S], sharp_t, mask)
    ty = np.arange(72 * S)[:, None] / (72 * S) * np.ones((1, W))
    out[:72 * S] = over(out[:72 * S], np.zeros(3), ramp(ty, [(0, .34), (1, 0)]))
    return out, ink, (cs, h)

def worst(img, z0, z1, text):
    yl = lum(img[z0:z1, 20 * S:W - 20 * S]); yt = float(lum(np.asarray(text)))
    hi = np.maximum(yl, yt); lo = np.minimum(yl, yt)
    return float(((hi + .05) / (lo + .05)).min())

def solve_scrim(img, z0, z1, text, target=4.6):
    lo_a, hi_a = 0.0, 1.0
    for _ in range(30):
        a = (lo_a + hi_a) / 2
        test = img.copy(); test[z0:z1] = over(test[z0:z1], np.zeros(3), np.full(test[z0:z1].shape[:2], a))
        if worst(test, z0, z1, text) >= target: hi_a = a
        else: lo_a = a
    return hi_a

def text(img, s, xy, size, fill):
    im = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)); d = ImageDraw.Draw(im)
    d.text(xy, s, font=ImageFont.truetype(FONT, size), fill=tuple(int(v) for v in fill)); return np.asarray(im, float)

out_dir = Path(sys.argv[1]); out_dir.mkdir(parents=True, exist_ok=True)
z0, z1 = int(360 * S * .64), int(360 * S * .86)
white = enc(np.full(3, ((98 + 16) / 116) ** 3))
rows, report = [], {}
for p in sys.argv[2:]:
    name = Path(p).stem; photo = Image.open(p)
    tiles = []
    for theme in ("light", "dark"):
        img, ink, sd = compose(photo, theme)
        r_ink = worst(img, z0, z1, ink); r_white = worst(img, z0, z1, white)
        rec = {"theme": theme, "seed_C": round(float(sd[0]), 4), "seed_h": round(float(sd[1]), 1), "E_ink_worst": round(r_ink, 2), "white_no_scrim_worst": round(r_white, 2)}
        t = text(img, "Living Room", (20 * S, z0 + 4 * S), 34 * S, ink)
        t = text(t, "21.3° · 46 %", (20 * S, z0 + 48 * S), 16 * S, ink)
        tiles.append((f"{name} {theme}: E, ink, worst {r_ink:.2f}", t))
        if theme == "light":
            a = solve_scrim(img, z0, z1, white)
            fav = img.copy()
            # favourite: E's gradient profile shape over the zone, feathered 40 dp above
            f0 = z0 - 40 * S
            fy = np.arange(f0, z1)[:, None] * np.ones((1, W))
            prof = ramp(fy, [(f0, 0), (z0, a), (z1, a)])
            fav[f0:z1] = over(fav[f0:z1], np.zeros(3), prof)
            rec["fav_light_scrim_alpha"] = round(a, 3); rec["fav_light_worst"] = round(worst(fav, z0, z1, white), 2)
            ft = text(fav, "Living Room", (20 * S, z0 + 4 * S), 34 * S, white)
            ft = text(ft, "21.3° · 46 %", (20 * S, z0 + 48 * S), 16 * S, white)
            pass
        report.setdefault(name, []).append(rec); print(name, rec, flush=True)
        if theme == "light":
            tiles.append((f"{name} light: favourite, white + scrim {a:.2f}", ft))
    rows.append(tiles)
tw, th = W // 2, H // 2
sheet = Image.new("RGB", (tw * 3 + 40, (th + 30) * len(rows)), (240, 240, 236)); d = ImageDraw.Draw(sheet)
for r, tiles in enumerate(rows):
    for c, (cap, im) in enumerate(tiles):
        x, y = c * (tw + 20), r * (th + 30)
        sheet.paste(Image.fromarray(np.clip(im, 0, 255).astype(np.uint8)).resize((tw, th), Image.LANCZOS), (x, y + 24))
        d.text((x, y + 4), cap, font=ImageFont.truetype(FONT, 14), fill=(20, 20, 20))
sheet.save(out_dir / "local" / "room-top-E-geometry.jpg", quality=88)
(out_dir / "room-top-report.json").write_text(json.dumps(report, indent=1))
