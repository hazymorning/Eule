"""Key colour of a backdrop image: k-means in OKLab on a 64 x 64 sample.

The cluster with the largest population x (0.5 + chroma / 0.1) wins, so a large calm
wall beats a small saturated cushion. Hue and chroma of that cluster seed the palette;
chroma is capped later (CHROMA_CAP_KEY in lib/color.mjs). Usage:
    python3 -I photo_palette.py out.json img1.jpg img2.jpg ...
"""
import json
import math
import sys

import numpy as np
from PIL import Image


def srgb_to_oklab(rgb):
    c = rgb / 255.0
    lin = np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)
    m1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929],
                   [0.2119034982, 0.6806995451, 0.1073969566],
                   [0.0883024619, 0.2817188376, 0.6299787005]])
    lms = np.cbrt(lin @ m1.T)
    m2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468],
                   [1.9779984951, -2.4285922050, 0.4505937099],
                   [0.0259040371, 0.7827717662, -0.8086757660]])
    return lms @ m2.T


def key_colour(path, k=6, iters=20):
    im = Image.open(path).convert('RGB').resize((64, 64), Image.LANCZOS)
    lab = srgb_to_oklab(np.asarray(im, dtype=np.float64).reshape(-1, 3))
    rng = np.random.default_rng(7)
    centres = lab[rng.choice(len(lab), k, replace=False)]
    for _ in range(iters):
        d = ((lab[:, None, :] - centres[None]) ** 2).sum(-1)
        lbl = d.argmin(1)
        for j in range(k):
            if (lbl == j).any():
                centres[j] = lab[lbl == j].mean(0)
    counts = np.bincount(lbl, minlength=k)
    best = None
    for j in range(k):
        L, a, b = centres[j]
        C = math.hypot(a, b)
        score = counts[j] * (0.5 + C / 0.1)
        if best is None or score > best[0]:
            h = (math.degrees(math.atan2(b, a)) + 360) % 360
            best = (score, {'L': round(float(L), 3), 'c': round(float(C), 4), 'h': round(h, 1), 'share': round(counts[j] / len(lab), 3)})
    mean_l = float(lab[:, 0].mean())
    return {**best[1], 'meanL': round(mean_l, 3)}


if __name__ == '__main__':
    out = {p: key_colour(p) for p in sys.argv[2:]}
    with open(sys.argv[1], 'w') as f:
        json.dump(out, f, indent=1)
    print(json.dumps(out, indent=1))
