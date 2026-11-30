"""Colour math for the option-3 prototype.

Sources (read 2026-11-30):
- OKLab matrices: https://bottosson.github.io/posts/oklab/ (linear sRGB <-> OKLab, 2021-01-25 matrices)
- Relative luminance and contrast ratio: https://www.w3.org/TR/WCAG22/ (glossary, 0.04045 threshold)
- CIE L* from Y (kappa, epsilon as rational fractions): https://www.w3.org/TR/css-color-4/ sample code XYZ_to_Lab
"""
import numpy as np

KAPPA = 24389 / 27
EPS = 216 / 24389
LUM = np.array([0.2126, 0.7152, 0.0722])

M1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929],
               [0.2119034982, 0.6806995451, 0.1073969566],
               [0.0883024619, 0.2817188376, 0.6299787005]])
M2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468],
               [1.9779984951, -2.4285922050, 0.4505937099],
               [0.0259040371, 0.7827717662, -0.8086757660]])
M2I = np.array([[1.0, 0.3963377774, 0.2158037573],
                [1.0, -0.1055613458, -0.0638541728],
                [1.0, -0.0894841775, -1.2914855480]])
M1I = np.array([[4.0767416621, -3.3077115913, 0.2309699292],
                [-1.2684380046, 2.6097574011, -0.3413193965],
                [-0.0041960863, -0.7034186147, 1.7076147010]])


def decode(c8):
    """8-bit (or 0..1 float when float dtype) sRGB to linear."""
    c = np.asarray(c8, dtype=np.float64)
    if np.asarray(c8).dtype == np.uint8 or c.max() > 1.0 + 1e-9:
        c = c / 255.0
    return np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)


def encode(lin):
    lin = np.clip(lin, 0.0, 1.0)
    return np.where(lin <= 0.0031308, lin * 12.92, 1.055 * lin ** (1 / 2.4) - 0.055)


def to8(lin):
    return np.clip(np.round(encode(lin) * 255.0), 0, 255).astype(np.uint8)


def luminance(lin):
    return lin @ LUM


def tone_of_y(y):
    """Tone = CIE L* of relative luminance Y (white = 1)."""
    y = np.asarray(y, dtype=np.float64)
    return np.where(y > EPS, 116 * np.cbrt(y) - 16, KAPPA * y)


def y_of_tone(t):
    t = np.asarray(t, dtype=np.float64)
    return np.where(t > KAPPA * EPS, ((t + 16) / 116) ** 3, t / KAPPA)


def contrast(y1, y2):
    hi, lo = np.maximum(y1, y2), np.minimum(y1, y2)
    return (hi + 0.05) / (lo + 0.05)


def oklab(lin):
    lms = lin @ M1.T
    return np.cbrt(lms) @ M2.T


def linear_of_oklab(lab):
    lms = (lab @ M2I.T) ** 3
    return lms @ M1I.T


def lch(lab):
    L, a, b = lab[..., 0], lab[..., 1], lab[..., 2]
    return L, np.hypot(a, b), (np.degrees(np.arctan2(b, a)) % 360)


def colour_at(tone, chroma, hue):
    """The sRGB-gamut colour with exactly this tone (luminance) and OKLCH hue,
    with the largest chroma <= `chroma` that fits sRGB. Returns linear RGB.

    Bisection 1: for fixed (a, b), Y rises with OKLab L, so solve L for the target Y.
    Bisection 2: if out of gamut, reduce chroma until it fits, keeping Y exact.
    """
    target = float(y_of_tone(tone))
    h = np.radians(hue)

    def solve(c):
        a, b = c * np.cos(h), c * np.sin(h)
        lo, hi = 0.0, 1.0
        for _ in range(40):
            mid = (lo + hi) / 2
            y = luminance(linear_of_oklab(np.array([mid, a, b])))
            lo, hi = (mid, hi) if y < target else (lo, mid)
        return linear_of_oklab(np.array([(lo + hi) / 2, a, b]))

    rgb = solve(chroma)
    if rgb.min() >= -1e-6 and rgb.max() <= 1 + 1e-6:
        return np.clip(rgb, 0, 1)
    lo, hi = 0.0, chroma
    for _ in range(30):
        mid = (lo + hi) / 2
        rgb = solve(mid)
        ok = rgb.min() >= -1e-6 and rgb.max() <= 1 + 1e-6
        lo, hi = (mid, hi) if ok else (lo, mid)
    return np.clip(solve(lo), 0, 1)


def hex8(lin):
    c = to8(np.asarray(lin)[None, :])[0]
    return "#%02x%02x%02x" % tuple(int(v) for v in c)
