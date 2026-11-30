"""Worst-spot contrast of text and essential icons against the rendered backdrop.

Usage: python3 -I contrast.py <backdrop.png> <items.json>
The backdrop PNG is the same render with every text and icon made transparent. For each item the
text colour (alpha composited over each backdrop pixel) is compared with every backdrop pixel under
its box; the minimum WCAG 2.2 contrast ratio is the worst spot.
"""
import json
import re
import sys

import numpy as np
from PIL import Image

SCALE = 2


def parse_colour(s):
    s = s.strip()
    m = re.match(r"rgba?\(([^)]+)\)", s)
    if m:
        parts = [p.strip() for p in re.split(r"[,\s/]+", m.group(1)) if p.strip()]
        r, g, b = (float(p) / 255 for p in parts[:3])
        a = float(parts[3]) if len(parts) > 3 else 1.0
        return r, g, b, a
    m = re.match(r"color\(srgb\s+([^)]+)\)", s)
    if m:
        parts = [p for p in re.split(r"[\s/]+", m.group(1)) if p]
        r, g, b = (float(p) for p in parts[:3])
        a = float(parts[3]) if len(parts) > 3 else 1.0
        return r, g, b, a
    raise ValueError(f"unknown colour {s}")


def lin(c):
    c = np.asarray(c, dtype=np.float64)
    return np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)


def lum(rgb):
    l = lin(rgb)
    return 0.2126 * l[..., 0] + 0.7152 * l[..., 1] + 0.0722 * l[..., 2]


def main():
    img = np.asarray(Image.open(sys.argv[1]).convert("RGB"), dtype=np.float64) / 255.0
    items = json.load(open(sys.argv[2]))
    H, W, _ = img.shape
    fails, worst_t, worst_i = [], None, None
    checked = 0
    for it in items:
        x0, y0 = int(max(0, it["x"] * SCALE)), int(max(0, it["y"] * SCALE))
        x1, y1 = int(min(W, (it["x"] + it["w"]) * SCALE)), int(min(H, (it["y"] + it["h"]) * SCALE))
        if x1 - x0 < 2 or y1 - y0 < 2:
            continue
        bg = img[y0:y1, x0:x1].reshape(-1, 3)
        r, g, b, a = parse_colour(it["color"])
        if a < 0.05:
            continue
        fg = np.array([r, g, b]) * a + bg * (1 - a)
        lf, lb = lum(fg), lum(bg)
        hi, lo = np.maximum(lf, lb), np.minimum(lf, lb)
        ratio = float(((hi + 0.05) / (lo + 0.05)).min())
        checked += 1
        if it["kind"] == "text":
            worst_t = ratio if worst_t is None else min(worst_t, ratio)
        else:
            worst_i = ratio if worst_i is None else min(worst_i, ratio)
        if ratio < it["min"]:
            fails.append({"kind": it["kind"], "text": it["text"], "ratio": ratio, "min": it["min"],
                          "x": round(it["x"]), "y": round(it["y"])})
    print(json.dumps({"count": checked, "worstText": worst_t, "worstIcon": worst_i, "fails": fails}))


if __name__ == "__main__":
    main()
