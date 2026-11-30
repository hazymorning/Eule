"""Option 3 prototype: legibility-first backdrop treatment and palette.

Pipeline (one pattern for photos and generated backdrops):
  crop -> analysis image (1/4 scale) -> blur in linear light
       -> quantise (OKLab k-means) -> room hue + chroma (capped)
       -> tone treatment into the theme's tone band, luminance exact
       -> luminance map of the treated image -> on-backdrop roles solved at the worst spot
  sharp layers (room card, top of the room): luminance map of the sharp crop
       -> polarity + scrim alpha solved at the worst spot under each text rect
"""
import numpy as np
from colour import (LUM, decode, encode, to8, luminance, tone_of_y, y_of_tone, contrast,
                    oklab, lch, colour_at)

# ---------------------------------------------------------------- parameters (token candidates)
ANALYSIS_SCALE = 4          # soft backdrop is computed at 1/4 of the screen's size
BLUR_SIGMA_DP = 22.0        # soft = Gaussian sigma 22 dp (3 box passes)
BAND = {                    # tone band of the soft backdrop: [lo, hi], aim (centre)
    "light": (78.0, 93.0, 87.0),
    "dark": (6.0, 20.0, 13.0),
}
KNEE = 3.0                  # soft knee width in tone units inside the band
CONTRAST_KEEP = 0.55        # max fraction of the image's own tone contrast that survives
CHROMA_CAP_SOFT = {"light": 0.026, "dark": 0.032}   # OKLCH chroma cap of soft backdrop pixels
TONING = 0.30               # share of each pixel's colour replaced by the room neutral (same Y)
NEUTRAL_CHROMA = (0.25, 0.004, 0.016)   # factor of source chroma, min, max
ROOM_CHROMA_CAP = 0.065
ROOM_CHROMA_CAP_BLUE = 0.040            # OKLCH hue 250..330: keeps blue-violet from reading purple
GREY_DEFAULT_HUE = 75.0

NIGHT_GAIN = 0.7           # dark theme: sharp layers are dimmed (linear Y x 0.7) before treatment


def taper(t):
    """Chroma factor by tone: full in the middle, less toward white and black, so very light
    and very dark role colours stay natural (a warm hue at tone 98 otherwise reads pink)."""
    t = np.asarray(t, dtype=np.float64)
    return np.where(t > 80, 1 - 0.55 * (t - 80) / 20, np.where(t < 25, 1 - 0.4 * (25 - t) / 25, 1.0))


def role_colour(t, chroma, hue):
    return colour_at(t, chroma * float(taper(t)), hue)


# fixed tones per theme: contrast between roles depends only on luminance, so these pairs are
# room-independent and are proven once (unit test), not per room.
TONES = {
    "light": dict(surface=98, surfaceVariant=94, onSurface=13, onSurfaceVariant=38,
                  outline=56, scrim=98, onScrimText=12),
    "dark": dict(surface=23, surfaceVariant=28, onSurface=94, onSurfaceVariant=74,
                 outline=56, scrim=7, onScrimText=96),
}


# ---------------------------------------------------------------- image ops
def crop_to(img, aspect, focus_x=0.5, focus_y=0.5):
    """Centre (or focus) crop an HxWx3 array to width/height = aspect."""
    h, w = img.shape[:2]
    if w / h > aspect:
        cw = int(round(h * aspect)); x0 = int(round((w - cw) * focus_x))
        return img[:, x0:x0 + cw]
    ch = int(round(w / aspect)); y0 = int(round((h - ch) * focus_y))
    return img[y0:y0 + ch]


def resize(img_u8, size):
    from PIL import Image
    return np.asarray(Image.fromarray(img_u8).resize(size, Image.BILINEAR if size[0] > img_u8.shape[1] else Image.BOX))


def box_blur_1d(a, r, axis):
    """Box blur with edge clamping (what the Kotlin version does with a running sum)."""
    pad = [(0, 0)] * a.ndim
    pad[axis] = (r + 1, r)
    p = np.pad(a, pad, mode="edge")
    c = np.cumsum(p, axis=axis)
    n = a.shape[axis]
    hi = np.take(c, np.arange(2 * r + 1, 2 * r + 1 + n), axis=axis)
    lo = np.take(c, np.arange(0, n), axis=axis)
    return (hi - lo) / (2 * r + 1)


def gaussian_like(lin, sigma_px):
    """Three box passes per axis approximate a Gaussian (Wells 1986; W3C filter-effects uses the same)."""
    w = np.sqrt(12 * sigma_px ** 2 / 3 + 1)
    r = max(1, int(round((w - 1) / 2)))
    out = lin
    for axis in (0, 1):
        for _ in range(3):
            out = box_blur_1d(out, r, axis)
    return out


# ---------------------------------------------------------------- quantisation and room colour
def kmeans_oklab(lab, weights, k=6, iters=12):
    """Deterministic weighted k-means: maximin initialisation from the weighted mean."""
    x = lab.reshape(-1, 3); w = weights.reshape(-1)
    centres = [np.average(x, axis=0, weights=w)]
    d = np.full(len(x), np.inf)
    for _ in range(k - 1):
        d = np.minimum(d, ((x - centres[-1]) ** 2).sum(1))
        centres.append(x[np.argmax(d * w)])
    c = np.array(centres)
    for _ in range(iters):
        lab_d = ((x[:, None, :] - c[None, :, :]) ** 2).sum(2)
        idx = lab_d.argmin(1)
        for j in range(k):
            m = idx == j
            if w[m].sum() > 0:
                c[j] = np.average(x[m], axis=0, weights=w[m])
    share = np.array([w[idx == j].sum() for j in range(k)]) / w.sum()
    return c, share


def room_colour(blurred_lin):
    """Pick the room's hue and chroma from the blurred image (theme-independent)."""
    lab = oklab(blurred_lin)
    h, w = lab.shape[:2]
    # weight: everything counts, the band under the header a little more (it is what the eye reads first)
    yy = np.linspace(0, 1, h)[:, None] * np.ones((1, w))
    weights = 1.0 + 0.5 * (yy < 0.35)
    c, share = kmeans_oklab(lab, weights)
    L, C, H = lch(c)
    cand = [(share[j] ** 0.6 * min(C[j], 0.10) ** 0.7, j) for j in range(len(c))
            if share[j] >= 0.05 and C[j] >= 0.012 and 0.20 <= L[j] <= 0.95]
    if not cand:   # muted image: the biggest faintly chromatic cluster still names the room's cast
        cand = [(share[j] * C[j], j) for j in range(len(c)) if share[j] >= 0.10 and C[j] >= 0.004]
    if cand:
        _, j = max(cand)
        hue, src_c = H[j], C[j]
    else:
        mean = np.average(lab.reshape(-1, 3), axis=0)
        src_c = float(np.hypot(mean[1], mean[2]))
        hue = float(np.degrees(np.arctan2(mean[2], mean[1])) % 360) if src_c > 0.002 else GREY_DEFAULT_HUE
    f, lo, hi = NEUTRAL_CHROMA
    neutral_c = float(np.clip(f * src_c, lo if src_c > 0.004 else 0.0, hi))
    cap = ROOM_CHROMA_CAP_BLUE if 250 <= hue <= 330 else ROOM_CHROMA_CAP
    room_c = float(min(src_c, cap))
    clusters = [dict(share=float(share[j]), L=float(L[j]), C=float(C[j]), h=float(H[j])) for j in range(len(c))]
    return dict(hue=float(hue), source_chroma=float(src_c), neutral_chroma=neutral_c,
                room_chroma=room_c, clusters=clusters)


# ---------------------------------------------------------------- soft backdrop: tone treatment
def knee(u, lo, hi, m):
    out = u.copy()
    a, b = lo + m, hi - m
    up = u > b; dn = u < a
    out[up] = b + m * np.tanh((u[up] - b) / m)
    out[dn] = a - m * np.tanh((a - u[dn]) / m)
    return out


def treat(blurred_lin, theme, room):
    """Map tones into the theme band; every colour step keeps Y exact, so the band bounds the
    luminance of every pixel by construction."""
    lo, hi, aim = BAND[theme]
    y = np.maximum(luminance(blurred_lin), 1e-6)
    t = tone_of_y(y)
    p2, p50, p98 = np.percentile(t, [2, 50, 98])
    k = min(CONTRAST_KEEP, (hi - lo - 2 * KNEE) / max(p98 - p2, 1e-3))
    t2 = knee(aim + k * (t - p50), lo, hi, KNEE)
    y2 = y_of_tone(t2)
    rgb = blurred_lin * (y2 / y)[..., None]                     # same chromaticity, new Y
    grey = np.repeat(y2[..., None], 3, axis=-1)
    over = rgb.max(-1)
    f = np.where(over > 1, (1 - y2) / np.maximum(over - y2, 1e-9), 1.0)   # gamut: mix to grey of same Y
    rgb = grey + (rgb - grey) * f[..., None]
    _, C, _ = lch(oklab(np.clip(rgb, 0, 1)))
    cap = CHROMA_CAP_SOFT[theme] * taper(t2)
    f = np.where(C > cap, cap / np.maximum(C, 1e-9), 1.0)       # chroma cap (approx., Y exact)
    rgb = grey + (rgb - grey) * f[..., None]
    tint = role_colour(aim, room["neutral_chroma"] * 1.6, room["hue"])  # room neutral, scaled to each Y
    tint_scaled = tint[None, None, :] * (y2 / luminance(tint))[..., None]
    rgb = (1 - TONING) * rgb + TONING * np.clip(tint_scaled, 0, 1)
    return np.clip(rgb, 0, 1), dict(k=float(k), p2=float(p2), p50=float(p50), p98=float(p98))


# ---------------------------------------------------------------- sharp layers: graduated gain + knee
SHARP_KNEE = 10.0           # tone units of roll-off below the bound
SHARP_PERCENTILE = 95       # the gain is set so this percentile of the zone lands at the knee start
SHARP_MARGIN = 0.15         # ratio margin over the requirement (8-bit rounding, filtering)


def text_tone(polarity):
    return TONES["dark"]["onScrimText"] if polarity == "light" else TONES["light"]["onScrimText"]


def bound_tone(polarity, ratio, room):
    """Brightest (light text) or darkest (dark text) background tone that meets `ratio`."""
    y_t = float(luminance(role_colour(text_tone(polarity), room["neutral_chroma"], room["hue"])))
    if polarity == "light":
        return float(tone_of_y((y_t + 0.05) / (ratio + SHARP_MARGIN) - 0.05))
    return float(tone_of_y((ratio + SHARP_MARGIN) * (y_t + 0.05) - 0.05))


def treat_sharp(img8, weight, polarity, ratio, room):
    """Bake a graduated, luminance-exact treatment into a sharp layer.
    weight: HxW, 1 in the text zone, feathered to 0 outside. Light text: a gain (like a graduated
    ND filter) brings the zone's 95th percentile to the knee start, and a tanh knee rolls the rest
    off below the bound, so every pixel in the zone is under it by construction. Dark text is the
    mirror image on (1 - Y). Returns the treated image and the cost (mean |tone change| in the zone)."""
    lin = decode(img8)
    y = np.maximum(luminance(lin), 1e-6)
    t = tone_of_y(y)
    zone = weight >= 0.999
    b = bound_tone(polarity, ratio, room)
    if polarity == "light":
        start = b - SHARP_KNEE
        y_start = float(y_of_tone(start))
        p = np.percentile(y[zone], SHARP_PERCENTILE) if zone.any() else y.max()
        g = min(1.0, y_start / max(p, 1e-6))
        tg = tone_of_y(g * y)
        t2 = np.where(tg > start, start + SHARP_KNEE * np.tanh((tg - start) / SHARP_KNEE), tg)
        t_new = t + (t2 - t) * weight
        y_new = y_of_tone(t_new)
        out = lin * (y_new / y)[..., None]
    else:
        start = b + SHARP_KNEE
        d = 1 - y                                         # darkness
        d_start = 1 - float(y_of_tone(start))
        p = np.percentile(d[zone], SHARP_PERCENTILE) if zone.any() else d.max()
        g = min(1.0, d_start / max(p, 1e-6))
        tg = tone_of_y(1 - g * d)
        t2 = np.where(tg < start, start - SHARP_KNEE * np.tanh((start - tg) / SHARP_KNEE), tg)
        t_new = t + (t2 - t) * weight
        y_new = np.maximum(y_of_tone(t_new), y)
        # lifting is a haze toward white, solved per pixel so that Y is exact and black lifts too
        s = (y_new - y) / np.maximum(1 - y, 1e-9)
        out = lin + (1 - lin) * s[..., None]
    cost = float(np.abs(t_new - t)[zone].mean()) if zone.any() else 0.0
    return np.clip(out, 0, 1), dict(gain=round(float(g), 3), bound_tone=round(b, 1), cost=round(cost, 2))


def choose_sharp(img8, weight, ratio, room, bias=4.0):
    """Least change wins; light text is preferred on photos unless dark text costs clearly less."""
    light, il = treat_sharp(img8, weight, "light", ratio, room)
    dark, id_ = treat_sharp(img8, weight, "dark", ratio, room)
    if id_["cost"] + bias < il["cost"]:
        return "dark", dark, id_, (il["cost"], id_["cost"])
    return "light", light, il, (il["cost"], id_["cost"])


# ---------------------------------------------------------------- luminance map and solvers
def luminance_map(img_u8, cell):
    """Per cell: channel-wise max and min of the encoded image. Any per-channel monotonic
    blend (scrim, crossfade, bilinear filtering) of pixels in a cell stays inside these bounds."""
    h, w = img_u8.shape[:2]
    gh, gw = (h + cell - 1) // cell, (w + cell - 1) // cell
    p = np.pad(img_u8, ((0, gh * cell - h), (0, gw * cell - w), (0, 0)), mode="edge")
    p = p.reshape(gh, cell, gw, cell, 3)
    return p.max(axis=(1, 3)), p.min(axis=(1, 3))


def worst(lmap, rect, cell, polarity):
    """Worst background colour (encoded 8-bit) under rect=(x0,y0,x1,y1) for light or dark text."""
    mx, mn = lmap
    x0, y0, x1, y1 = (int(v // cell) for v in rect)
    x1, y1 = max(x1, x0 + 1), max(y1, y0 + 1)
    if polarity == "light":           # light text: brightest channels are the worst
        return mx[y0:y1 + 1, x0:x1 + 1].reshape(-1, 3).max(0)
    return mn[y0:y1 + 1, x0:x1 + 1].reshape(-1, 3).min(0)


def over(c8, k8, a):
    """SrcOver of colour k with alpha a on c, in encoded space (what the canvas does)."""
    return c8 * (1 - a) + k8 * a


def solve_scrim(lmap, cell, texts, polarity, theme_key, room, margin=0.1):
    """Smallest scrim alpha so that every text rect meets its ratio at its worst spot.
    texts: list of (rect, ratio). Returns alpha, text colour (linear), details."""
    tones = TONES["light" if polarity == "dark" else "dark"]
    text_tone = tones["onScrimText"]
    scrim_tone = tones["scrim"]
    nc = room["neutral_chroma"]
    text_lin = role_colour(text_tone, nc, room["hue"])
    scrim8 = encode(role_colour(scrim_tone, nc, room["hue"])) * 255
    y_text = luminance(text_lin)

    def ok(a):
        for rect, ratio in texts:
            bg8 = over(worst(lmap, rect, cell, polarity), scrim8, a)
            y_bg = luminance(decode(bg8 / 255.0))
            if contrast(y_text, y_bg) < ratio + margin:
                return False
        return True

    if ok(0.0):
        return 0.0, text_lin, scrim8
    lo, hi = 0.0, 1.0
    for _ in range(20):
        mid = (lo + hi) / 2
        lo, hi = (lo, mid) if ok(mid) else (mid, hi)
    return hi, text_lin, scrim8


def choose_polarity(lmap, cell, texts, room, bias=0.12):
    """Least treatment wins; light text is preferred on photos unless dark text needs clearly less."""
    a_light, tl, sl = solve_scrim(lmap, cell, texts, "light", None, room)
    a_dark, td, sd = solve_scrim(lmap, cell, texts, "dark", None, room)
    if a_dark + bias < a_light:
        return "dark", a_dark, td, sd, (a_light, a_dark)
    return "light", a_light, tl, sl, (a_light, a_dark)


def on_backdrop_roles(treated_u8, theme, room):
    """Text roles on the soft backdrop, solved against the treated image's worst spot.
    The primary role keeps its designed tone; the variant takes the softest tone that still
    gives 4.5:1 everywhere on the backdrop (the whole screen is the scroll band)."""
    lin = decode(treated_u8)
    y = luminance(lin)
    if theme == "light":
        y_worst = float(y.min()); primary, step = 12.0, +1.0; start = 12.0
    else:
        y_worst = float(y.max()); primary, step = 95.0, -1.0; start = 95.0
    def ratio(t): return float(contrast(y_of_tone(t), y_worst))
    t = start
    while 0 < t + step < 100 and ratio(t + step) >= 4.5 + 0.1:
        t += step
    variant = (primary + t) / 2 if abs(t - primary) > 30 else t   # do not go further than needed
    icon = t
    t3 = start
    while 0 < t3 + step < 100 and ratio(t3 + step) >= 3.0 + 0.1:
        t3 += step
    return dict(onBackdrop=primary, onBackdropVariant=round(variant, 1), onBackdropIcon=round(t, 1),
                largeFloor=round(t3, 1), worst_tone=round(float(tone_of_y(y_worst)), 2),
                ratio_primary=round(ratio(primary), 2), ratio_variant=round(ratio(variant), 2))


# ---------------------------------------------------------------- generated backdrop
GENERATED_HUES = [40, 65, 90, 120, 150, 185, 220, 245]   # OKLCH; 270..340 left out on purpose
GENERATED_CHROMA = 0.034


def fnv1a(s):
    h = 0x811C9DC5
    for b in s.encode("utf-8"):
        h = ((h ^ b) * 0x01000193) & 0xFFFFFFFF
    return h


def assign_hues(room_ids_by_creation):
    """Each room takes its hashed hue unless an earlier-created room has it; then the next free
    one. Adding a room never changes an existing room's hue. With more rooms than hues, the
    least used hue that is not the previous room's is taken."""
    used, out = {}, {}
    n = len(GENERATED_HUES)
    for rid in room_ids_by_creation:
        start = fnv1a(rid) % n
        free = [(start + i) % n for i in range(n) if used.get((start + i) % n, 0) == 0]
        if free:
            k = free[0]
        else:
            prev = out[room_ids_by_creation[room_ids_by_creation.index(rid) - 1]] if out else None
            k = min((i for i in range(n) if GENERATED_HUES[i] != prev), key=lambda i: (used[i], (i - start) % n))
        used[k] = used.get(k, 0) + 1
        out[rid] = GENERATED_HUES[k]
    return out


GENERATED_BASE_TONE = {"light": 62.0, "dark": 30.0}


def generated(room_id, w, h, hue=None, theme="light"):
    """A calm field of one hue lit from one side: warm on the lit side, cooler in the shade.
    Built at analysis scale and then sent through the same treatment as a photo."""
    s = fnv1a(room_id)
    hue = GENERATED_HUES[s % len(GENERATED_HUES)] if hue is None else hue
    from_left = (s >> 8) & 1 == 0
    yy, xx = np.mgrid[0:h, 0:w]
    u = xx / (w - 1); v = yy / (h - 1)
    if not from_left:
        u = 1 - u
    # light falls from the upper lit corner; a broad pool near it
    ramp = 1 - (0.55 * u + 0.45 * v)
    pool = np.exp(-(((u - 0.15) / 0.55) ** 2 + ((v - 0.12) / 0.45) ** 2))
    tone = GENERATED_BASE_TONE[theme] - 4 + 9 * ramp + 7 * pool
    hue_px = hue - 6 * (ramp - 0.5)                   # lit side a few degrees warmer
    chroma = GENERATED_CHROMA * (1.0 + 0.25 * (0.5 - ramp))
    # build per pixel: exact tone, OKLCH hue/chroma (vectorised version of colour_at)
    lin = np.zeros((h, w, 3))
    # few unique values; quantise tone to 0.1 for caching
    cache = {}
    for i in range(h):
        for j in range(w):
            key = (round(float(tone[i, j]), 1), round(float(chroma[i, j]), 3), round(float(hue_px[i, j]), 0))
            if key not in cache:
                cache[key] = colour_at(*key)
            lin[i, j] = cache[key]
    return lin, dict(hue=hue, from_left=from_left)
