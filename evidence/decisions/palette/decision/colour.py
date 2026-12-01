"""Prototype of the palette decision (E's role table + challenge amendments).

Usage: python3 -I proto.py <photo dir> <out dir>
Writes report.json, generated-*.png (no third-party content) and local/*.jpg (photo renders).
Geometry in dp; the phone is 412 x 915 dp at density 2.625 (1081 x 2402 px).
"""
import json, math, os, sys
import numpy as np
from PIL import Image

W_DP, H_DP, DENS = 412, 915, 2.625

# ---------- colour maths (Ottosson OKLab, WCAG 2.2 luminance) ----------
M1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929], [0.2119034982, 0.6806995451, 0.1073969566], [0.0883024619, 0.2817188376, 0.6299787005]])
M2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468], [1.9779984951, -2.4285922050, 0.4505937099], [0.0259040371, 0.7827717662, -0.8086757660]])
M2i = np.linalg.inv(M2); M1i = np.linalg.inv(M1)
def lin(v): v = np.asarray(v, float); return np.where(v <= 0.04045, v / 12.92, ((v + 0.055) / 1.055) ** 2.4)
def gam(v): v = np.clip(np.asarray(v, float), 0, 1); return np.where(v <= 0.0031308, 12.92 * v, 1.055 * v ** (1 / 2.4) - 0.055)
def srgb_to_oklab(rgb): return np.cbrt(lin(rgb) @ M1.T) @ M2.T
def oklab_to_lin(lab): return ((lab @ M2i.T) ** 3) @ M1i.T
def Y(rgb): l = lin(rgb); return l[..., 0] * 0.2126 + l[..., 1] * 0.7152 + l[..., 2] * 0.0722
def ratio(y1, y2): a, b = np.maximum(y1, y2), np.minimum(y1, y2); return (a + 0.05) / (b + 0.05)

def oklch(L, C, h):
    """Gamut-mapped by chroma bisection (keeps L and h); returns encoded sRGB in 0..1."""
    def tolin(c): r = math.radians(h); return oklab_to_lin(np.array([L, c * math.cos(r), c * math.sin(r)]))
    rgb = tolin(C)
    if rgb.min() < -1e-4 or rgb.max() > 1 + 1e-4:
        lo, hi = 0.0, C
        for _ in range(24):
            mid = (lo + hi) / 2
            x = tolin(mid)
            if x.min() >= -1e-4 and x.max() <= 1 + 1e-4: lo = mid
            else: hi = mid
        rgb = tolin(lo)
    return gam(rgb)
def q8(rgb): return np.round(np.asarray(rgb) * 255) / 255

def solve_ink(L, C, h, bgs, target, d):
    l = L
    for _ in range(200):
        c = q8(oklch(l, C, h))
        if all(ratio(Y(c), Y(b)) >= target for b in bgs): return c, l
        l += d * 0.005
    return q8(oklch(l, C, h)), l

# ---------- chroma cap, hue dependent (challenge 5) ----------
CAP, CAP_VIOLET = 0.05, 0.018
def chroma_cap(h):
    h %= 360
    if 290 <= h <= 310: return CAP_VIOLET
    if 260 < h < 290: return CAP + (CAP_VIOLET - CAP) * (h - 260) / 30
    if 310 < h < 330: return CAP_VIOLET + (CAP - CAP_VIOLET) * (h - 310) / 20
    return CAP

def room_palette(h, cs, theme):
    cs = min(cs, chroma_cap(h))
    p = {}
    if theme == 'light':
        p['wallTop'] = q8(oklch(.935, .55 * cs, h)); p['wallBottom'] = q8(oklch(.90, .75 * cs, h))
        p['panel'] = q8(oklch(.865, .7 * cs, h)); p['panelPressed'] = q8(oklch(.82, .75 * cs, h))
        p['sheet'] = q8(oklch(.97, .3 * cs, h)); p['field'] = q8(oklch(.915, .45 * cs, h))
        p['cardTop'] = q8(oklch(.85, cs, h)); p['cardBottom'] = q8(oklch(.79, 1.1 * cs, h))
        p['ink'] = q8(oklch(.20, min(.03, .5 * cs), h))
        p['ink2'], p['ink2L'] = solve_ink(.46, min(.03, .6 * cs), h, [p[k] for k in ('panel', 'panelPressed', 'wallBottom', 'sheet', 'cardBottom', 'field')], 4.6, -1)
        p['outline'], _ = solve_ink(.6, .3 * cs, h, [p[k] for k in ('panel', 'wallTop', 'wallBottom', 'sheet')], 3.0, -1)
    else:
        p['wallTop'] = q8(oklch(.275, .5 * cs, h)); p['wallBottom'] = q8(oklch(.215, .55 * cs, h))
        p['panel'] = q8(oklch(.325, .45 * cs, h)); p['panelPressed'] = q8(oklch(.375, .5 * cs, h))
        p['sheet'] = q8(oklch(.255, .4 * cs, h)); p['field'] = q8(oklch(.33, .4 * cs, h))
        p['cardTop'] = q8(oklch(.43, .85 * cs, h)); p['cardBottom'] = q8(oklch(.355, .85 * cs, h))
        p['ink'] = q8(oklch(.97, min(.012, .3 * cs), h))
        p['ink2'], p['ink2L'] = solve_ink(.80, min(.02, .4 * cs), h, [p[k] for k in ('panel', 'panelPressed', 'wallTop', 'sheet', 'cardTop', 'field')], 4.6, +1)
        p['outline'], _ = solve_ink(.6, .3 * cs, h, [p[k] for k in ('panel', 'wallTop', 'wallBottom', 'sheet')], 3.0, +1)
    p['cs'] = cs
    return p

# ---------- seed: E's k-means rule ----------
def seed_of(img):
    small = np.asarray(img.convert('RGB').resize((64, 48), Image.BILINEAR), float) / 255
    px = srgb_to_oklab(small.reshape(-1, 3))
    order = np.lexsort((px[:, 2], px[:, 1], px[:, 0]))
    k = 6
    cent = px[order[[int((i + 0.5) * len(px) / k) for i in range(k)]]].copy()
    for _ in range(20):
        d = ((px[:, None, :] - cent[None]) ** 2).sum(-1); lab = d.argmin(1)
        new = np.array([px[lab == i].mean(0) if (lab == i).any() else cent[i] for i in range(k)])
        if np.allclose(new, cent): break
        cent = new
    n = np.bincount(lab, minlength=k)
    cl = [(n[i], cent[i][0], math.hypot(cent[i][1], cent[i][2]), math.degrees(math.atan2(cent[i][2], cent[i][1])) % 360) for i in range(k)]
    cl.sort(key=lambda c: -c[0])
    ok = [c for c in cl if c[2] > 0.02 and 0.25 < c[1] < 0.92]
    if ok: return ok[0][3], ok[0][2]
    return cl[0][3], 0.01

# ---------- soft layer (baked at 4 dp per soft pixel) ----------
SOFT_DP = 4
def box_blur(a, r, axis):
    pad = [(0, 0)] * a.ndim; pad[axis] = (r, r)
    b = np.pad(a, pad, mode='edge'); c = np.cumsum(b, axis=axis, dtype=float)
    c = np.concatenate([np.zeros_like(np.take(c, [0], axis=axis)), c], axis=axis)
    n = a.shape[axis]
    return (np.take(c, np.arange(2 * r + 1, 2 * r + 1 + n), axis=axis) - np.take(c, np.arange(0, n), axis=axis)) / (2 * r + 1)
def gauss_box(a, sigma_px):
    # three box passes approximating a Gaussian of the given sigma (Kovesi/Wells)
    wi = math.sqrt(12 * sigma_px ** 2 / 3 + 1); r = max(1, int(round((wi - 1) / 2)))
    for _ in range(3):
        a = box_blur(box_blur(a, r, 0), r, 1)
    return a, r
def cover(img, w, h, focus_y=0.5):
    iw, ih = img.size; s = max(w / iw, h / ih)
    nw, nh = int(math.ceil(iw * s)), int(math.ceil(ih * s))
    im = img.resize((nw, nh), Image.LANCZOS)
    x0 = (nw - w) // 2; y0 = int((nh - h) * focus_y)
    return np.asarray(im.crop((x0, y0, x0 + w, y0 + h)).convert('RGB'), float) / 255
def saturate(rgb, s):
    l = lin(rgb); y = (l @ np.array([0.2126, 0.7152, 0.0722]))[..., None]
    return gam(y + (l - y) * s)  # saturation in linear light around luminance (ColorMatrix-like)

def soft_layer(img, theme, pal, kind):
    sw, sh = math.ceil(W_DP / SOFT_DP), math.ceil(H_DP / SOFT_DP)
    a = cover(img, sw, sh)
    sigma_dp = 30 if kind == 'room' else 22
    a, r = gauss_box(a, sigma_dp / SOFT_DP)
    a = saturate(a, 0.85 if kind == 'room' else 0.95)
    if kind == 'room': f0, f1 = (0.76, 0.82) if theme == 'light' else (0.80, 0.82)
    else: f0, f1 = 0.60, 0.70
    return a, (f0, f1), r

def tone(a, pal, floor_top, floor_bot, uplift):
    sh = a.shape[0]; t = np.linspace(0, 1, sh)[:, None, None]
    wall = pal['wallTop'] * (1 - t) + pal['wallBottom'] * t   # live gradient lerp in encoded sRGB
    alpha = np.maximum(floor_top + (floor_bot - floor_top) * t, uplift)
    return q8(a * (1 - alpha) + wall * alpha)                # stored 8-bit

def worst(img_rgb, ink):
    y = Y(img_rgb); yi = Y(ink)
    return float(ratio(yi, y.min() if yi > y.max() else y.max()).min()) if False else float(min(ratio(yi, y.min()), ratio(yi, y.max())))

def solve_uplift(a, pal, f0, f1, inks, target=4.6):
    """Smallest uniform alpha a* so that alpha(y) = max(floor(y), a*) holds every ink at target."""
    def ok(u): t = tone(a, pal, f0, f1, u); return all(worst(t, i) >= target for i in inks)
    if ok(0): return 0.0
    lo, hi = 0.0, 1.0
    for _ in range(12):
        m = (lo + hi) / 2
        if ok(m): hi = m
        else: lo = m
    return hi

# ---------- sharp image zones ----------
def scrim_profile(t):  # E's card scrim 0 -> 62% -> 78% as a shape, normalised to 1 at the bottom
    return np.interp(t, [0, 0.5, 1], [0, 0.62 / 0.78, 1])

def solve_card_scrim(sharp_px, text_top_frac, target=4.6):
    """sharp_px: card image at device px. Text zone = bottom (1 - text_top_frac). Scrim black, profile scaled by s."""
    h = sharp_px.shape[0]; t = np.linspace(0, 1, h)[:, None, None]
    prof = scrim_profile(t)
    zone = slice(int(text_top_frac * h), h)
    white = np.array([0.98, 0.98, 0.98]); yw = Y(white)
    def ok(s):
        comp = q8(sharp_px * (1 - s * prof))
        return ratio(yw, Y(comp[zone]).max()) >= target
    lo, hi = 0.0, 1.0 / 0.78 * 0.78 / 1.0 * 1.0
    if ok(0): return 0.0
    for _ in range(14):
        m = (lo + hi) / 2
        if ok(m): hi = m
        else: lo = m
    return hi  # alpha at the bottom of the card

def room_top_composite(sharp, soft_toned, pal, theme, ramp_end_alpha):
    """E's geometry: sharp 360 dp, tone ramp 28%->62% to wallTop at ramp_end_alpha, mask 1 until 42% then to 0 at 100%."""
    hpx = sharp.shape[0]; t = np.linspace(0, 1, hpx)[:, None, None]
    ramp = np.clip((t - 0.28) / (0.62 - 0.28), 0, 1) * ramp_end_alpha
    top = sharp * (1 - ramp) + pal['wallTop'] * ramp
    mask = np.clip(1 - (t - 0.42) / (1 - 0.42), 0, 1) * (t >= 0.42) + (t < 0.42)
    return q8(top * mask + soft_toned * (1 - mask))

def upscale(a, w, h):
    im = Image.fromarray((np.clip(a, 0, 1) * 255).round().astype(np.uint8))
    return np.asarray(im.resize((w, h), Image.BILINEAR), float) / 255

