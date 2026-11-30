"""Palette option 2 prototype: the whole mechanism, one function per proposed Kotlin function.

oklab           srgb <-> OKLab (Ottosson's matrices, as cited by CSS Color 4 section 9.2)
quantise        k-means in OKLab on the soft-size pixels -> clusters
seed_of_image   clusters -> Seed(hue, chroma)
seed_of_room    room id -> Seed from GENERATED_HUES
palette_of      Seed + theme -> colour roles (tones by OKLab L, chroma capped, gamut mapped)
soften          soft-size pixels -> blurred, toned soft image (band of L, chroma cap)
generated_field Seed + theme -> soft-size generated backdrop
worst_spot      pixels (+ region, + scrim) -> worst relative luminance
scrim_for       sharp image region -> smallest scrim token that meets the ratio
"""
import math, sys, time, json, zlib
import numpy as np

# ---------------------------------------------------------------- parameters (would be tokens)
SOFT_DP_PER_PX = 8            # one soft-image pixel per 8 dp of screen
BOX_RADIUS = 4                # soft px; three box passes -> sigma ~4.5 soft px ~36 dp
BOX_PASSES = 3
K = 5
K_ITERATIONS = 10
SEED_MIN_CHROMA = 0.03        # a cluster below this is "grey" for seed choice
NEUTRAL_CHROMA = 0.012        # cap for text, outline, scrim
SURFACE_CHROMA = 0.03         # cap for surfaces
SOFT_CHROMA_SCALE = 0.6       # soft image keeps 60 % of the photo's chroma...
SOFT_CHROMA_CAP = 0.05        # ...and never more than this
BAND = {"light": (0.74, 0.94), "dark": (0.13, 0.26)}   # soft image lightness band
SPREAD = (0.02, 0.98)        # the photo's own L percentiles that map onto the band
GENERATED_SEEDS = [(30, 0.028), (55, 0.028), (75, 0.028), (95, 0.028), (125, 0.028), (150, 0.028), (185, 0.022), (75, 0.010)]
# rose clay, clay, sand, ochre, olive, sage, teal grey, stone; no hue from 200 to 330 (no blue or purple fields)
GENERATED_HUES = [h for h, _ in GENERATED_SEEDS]
GENERATED_L = {"light": (0.925, 0.845), "dark": (0.24, 0.16)}  # top, bottom
GENERATED_POOL = {"light": 0.03, "dark": 0.03}                 # light pool lift in L
SCRIM_STEPS = [0.0, 0.16, 0.32, 0.48, 0.64, 0.80]             # scrim alpha tokens
TEXT_RATIO, LARGE_RATIO, ICON_RATIO = 4.5, 3.0, 3.0

TONES = {  # OKLab L per role and theme; chroma cap per role
    "light": dict(surface=0.975, surfaceRaised=0.99, text=0.24, textMuted=0.44, outline=0.60,
                  onBackdrop=0.24, onBackdropMuted=0.36, scrim=0.18, onImage=0.985),
    "dark": dict(surface=0.31, surfaceRaised=0.35, text=0.96, textMuted=0.80, outline=0.64,
                 onBackdrop=0.97, onBackdropMuted=0.86, scrim=0.18, onImage=0.985),
}
ROLE_CHROMA = dict(surface=SURFACE_CHROMA, surfaceRaised=SURFACE_CHROMA, text=NEUTRAL_CHROMA,
                   textMuted=NEUTRAL_CHROMA, outline=NEUTRAL_CHROMA, onBackdrop=NEUTRAL_CHROMA,
                   onBackdropMuted=NEUTRAL_CHROMA, scrim=NEUTRAL_CHROMA, onImage=0.0)
ACCENTS = {"ochre": 80, "moss": 140, "teal": 195, "slate": 250, "graphite": None}
ACCENT_CHROMA = 0.12
WARNING_HUE, WARNING_CHROMA = 29, 0.15

# ---------------------------------------------------------------- OKLab
def srgb_to_linear(v):
    v = np.asarray(v, dtype=np.float64)
    return np.where(v <= 0.04045, v / 12.92, ((v + 0.055) / 1.055) ** 2.4)

def linear_to_srgb(v):
    v = np.asarray(v, dtype=np.float64)
    return np.where(v <= 0.0031308, v * 12.92, 1.055 * np.power(np.maximum(v, 0), 1 / 2.4) - 0.055)

M1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929],
               [0.2119034982, 0.6806995451, 0.1073969566],
               [0.0883024619, 0.2817188376, 0.6299787005]])
M2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468],
               [1.9779984951, -2.4285922050, 0.4505937099],
               [0.0259040371, 0.7827717662, -0.8086757660]])
M1i, M2i = np.linalg.inv(M1), np.linalg.inv(M2)

def rgb8_to_lab(rgb8):                      # (...,3) uint8 -> (...,3) OKLab
    lin = srgb_to_linear(rgb8 / 255.0)
    return np.cbrt(lin @ M1.T) @ M2.T

def lab_to_linear(lab):
    return ((lab @ M2i.T) ** 3) @ M1i.T

def lab_to_rgb8(lab):                       # clip, encode, round
    lin = np.clip(lab_to_linear(lab), 0, 1)
    return np.clip(np.round(linear_to_srgb(lin) * 255), 0, 255).astype(np.uint8)

def lch_to_lab(L, C, h):
    r = math.radians(h)
    return np.array([L, C * math.cos(r), C * math.sin(r)])

def in_gamut(lab, eps=1e-6):
    lin = lab_to_linear(lab)
    return bool(np.all(lin >= -eps) and np.all(lin <= 1 + eps))

def gamut_mapped(L, C, h):
    """Chroma bisection at constant L and h until in sRGB (CSS Color 4 14.2.1, without MINDE)."""
    if in_gamut(lch_to_lab(L, C, h)):
        return lch_to_lab(L, C, h)
    lo, hi = 0.0, C
    for _ in range(16):
        mid = (lo + hi) / 2
        if in_gamut(lch_to_lab(L, mid, h)): lo = mid
        else: hi = mid
    return lch_to_lab(L, lo, h)

def luminance(rgb8):                        # WCAG 2.2 relative luminance
    lin = srgb_to_linear(np.asarray(rgb8) / 255.0)
    return lin[..., 0] * 0.2126 + lin[..., 1] * 0.7152 + lin[..., 2] * 0.0722

def ratio(y1, y2):
    a, b = max(y1, y2), min(y1, y2)
    return (a + 0.05) / (b + 0.05)

def hex8(rgb8): return "#%02x%02x%02x" % tuple(int(x) for x in rgb8)

# ---------------------------------------------------------------- quantise and seed
def quantise(lab, k=K, iterations=K_ITERATIONS):
    """k-means in OKLab. Deterministic start: medians of k equal slices of the pixels sorted by L."""
    px = lab.reshape(-1, 3)
    order = np.argsort(px[:, 0], kind="stable")
    centres = np.array([np.median(px[s], axis=0) for s in np.array_split(order, k)])
    for _ in range(iterations):
        d = ((px[:, None, :] - centres[None, :, :]) ** 2).sum(-1)
        assign = d.argmin(1)
        new = np.array([px[assign == j].mean(0) if np.any(assign == j) else centres[j] for j in range(k)])
        if np.allclose(new, centres, atol=1e-5): break
        centres = new
    weights = np.bincount(assign, minlength=k) / len(px)
    return centres, weights

def seed_of_image(centres, weights):
    """Heaviest cluster that is not grey; if every cluster is grey, the heaviest (a grey seed)."""
    chroma = np.hypot(centres[:, 1], centres[:, 2])
    hue = np.degrees(np.arctan2(centres[:, 2], centres[:, 1])) % 360
    coloured = [j for j in range(len(weights)) if chroma[j] >= SEED_MIN_CHROMA]
    j = max(coloured, key=lambda j: weights[j]) if coloured else int(np.argmax(weights))
    return float(hue[j]), float(chroma[j])

def seed_of_room(room_id):
    """Stable per room: CRC32 of the room id picks a generated hue (Kotlin: String.hashCode)."""
    h, c = GENERATED_SEEDS[zlib.crc32(room_id.encode()) % len(GENERATED_SEEDS)]
    return float(h), c

# ---------------------------------------------------------------- palette
def tone(L, C, h):
    return lab_to_rgb8(gamut_mapped(L, C, h))

def solve_text(L, C, h, bg_y, need, darker):
    """Move a text tone away from the backdrop in 0.01 steps of L until the ratio holds."""
    while True:
        rgb = tone(L, C, h)
        if ratio(luminance(rgb), bg_y) >= need or L <= 0 or L >= 1:
            return rgb, L
        L = round(L - 0.01, 4) if darker else round(L + 0.01, 4)

def accent_of(theme, hue):
    """One hue, a tone per theme. Light: the highest L at which white text holds 4.5:1.
    Dark: the lowest L at which near-black text does."""
    C = 0.02 if hue is None else ACCENT_CHROMA
    h = 250 if hue is None else hue
    on = tone(0.99, 0, 0) if theme == "light" else tone(0.18, NEUTRAL_CHROMA, h)
    L = 0.80 if theme == "light" else 0.55
    while True:
        rgb = tone(L, C, h)
        if ratio(luminance(rgb), luminance(on)) >= TEXT_RATIO + 0.05:
            return rgb, on, L
        L = round(L - 0.005, 4) if theme == "light" else round(L + 0.005, 4)

def palette_of(seed, theme, backdrop_worst=None):
    """backdrop_worst: (min Y, max Y) of the rendered soft backdrop; text on it is solved against it."""
    hue, chroma = seed
    t = TONES[theme]
    roles = {}
    for role, L in t.items():
        roles[role] = tone(L, min(chroma, ROLE_CHROMA[role]), hue)
    if backdrop_worst is not None:
        y_min, y_max = backdrop_worst
        bg = y_min if theme == "light" else y_max      # dark text fears the darkest spot, light text the brightest
        for role in ("onBackdrop", "onBackdropMuted"):
            roles[role], _ = solve_text(t[role], min(chroma, NEUTRAL_CHROMA), hue, bg, TEXT_RATIO + 0.1, theme == "light")
    roles["backdrop"] = tone(sum(BAND[theme]) / 2, min(chroma, SOFT_CHROMA_CAP), hue)
    return roles

def check_palette(roles, theme):
    y = {k: luminance(v) for k, v in roles.items()}
    return {
        "text/surface": ratio(y["text"], y["surface"]),
        "textMuted/surface": ratio(y["textMuted"], y["surface"]),
        "text/surfaceRaised": ratio(y["text"], y["surfaceRaised"]),
        "textMuted/surfaceRaised": ratio(y["textMuted"], y["surfaceRaised"]),
        "outline/surface": ratio(y["outline"], y["surface"]),
    }

# ---------------------------------------------------------------- soft image and generated backdrop
def box_blur(a, r, passes):
    """Separable box blur with clamped edges, on a 2-D float array."""
    for _ in range(passes):
        for axis in (0, 1):
            pad = [(0, 0), (0, 0)]; pad[axis] = (r + 1, r)
            p = np.pad(a, pad, mode="edge")
            c = np.cumsum(p, axis=axis)
            n = a.shape[axis]
            hi = np.take(c, range(2 * r + 1, 2 * r + 1 + n), axis=axis)
            lo = np.take(c, range(0, n), axis=axis)
            a = (hi - lo) / (2 * r + 1)
    return a

def soften(lab, theme):
    """Blur L, a, b; then map L affinely into the theme's band and cap chroma. Every output pixel is in the band."""
    L, A, B = (box_blur(lab[..., i], BOX_RADIUS, BOX_PASSES) for i in range(3))
    lo, hi = BAND[theme]
    p_lo, p_hi = np.quantile(L, SPREAD)
    L2 = lo + (hi - lo) * np.clip((L - p_lo) / max(p_hi - p_lo, 0.05), 0, 1)
    C = np.hypot(A, B)
    scale = np.where(C > 0, np.minimum(C * SOFT_CHROMA_SCALE, SOFT_CHROMA_CAP) / np.maximum(C, 1e-9), 0)
    return np.stack([L2, A * scale, B * scale], -1)

def generated_field(seed, theme, w, h):
    """Calm generated backdrop at soft size: a vertical fall of L, one soft light pool, hue drifting 12 degrees."""
    hue, C = seed
    top, bottom = GENERATED_L[theme]
    ys, xs = np.mgrid[0:h, 0:w]
    fy, fx = ys / (h - 1), xs / (w - 1)
    L = top + (bottom - top) * fy ** 1.2
    d2 = ((fx - 0.78) * w / h) ** 2 + (fy - 0.08) ** 2
    L = L + GENERATED_POOL[theme] * np.exp(-d2 / (2 * 0.22 ** 2))
    hh = np.radians(hue - 6 + 12 * fy)
    return np.stack([L, C * np.cos(hh), C * np.sin(hh)], -1)

# ---------------------------------------------------------------- legibility
def worst_spot(rgb8, region=None):
    """(min Y, max Y) over the pixels of the region (fractions x0, y0, x1, y1)."""
    if region is not None:
        h, w = rgb8.shape[:2]
        x0, y0, x1, y1 = region
        rgb8 = rgb8[int(y0 * h):max(int(y1 * h), int(y0 * h) + 1), int(x0 * w):max(int(x1 * w), int(x0 * w) + 1)]
    y = luminance(rgb8)
    return float(y.min()), float(y.max())

def composite(rgb8, scrim_rgb8, alpha):
    """Source-over in encoded sRGB, as Compose's compositeOver and the GPU blend do."""
    return np.round(rgb8 * (1 - alpha) + np.asarray(scrim_rgb8) * alpha).astype(np.uint8)

def scrim_for(rgb8, region, scrim_rgb8, on_rgb8, need):
    """Smallest scrim token for which light text holds `need` against the brightest pixel of the region."""
    h, w = rgb8.shape[:2]
    x0, y0, x1, y1 = region
    sub = rgb8[int(y0 * h):int(y1 * h), int(x0 * w):int(x1 * w)]
    y_on = luminance(on_rgb8)
    for a in SCRIM_STEPS:
        ymax = float(luminance(composite(sub, scrim_rgb8, a)).max())
        if ratio(y_on, ymax) >= need:
            return a, ratio(y_on, ymax)
    return None, ratio(y_on, ymax)
