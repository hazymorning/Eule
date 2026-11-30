"""Quantise backdrop images to a palette seed (hue, chroma) in OKLab.

Step 1: downsample to 48 x 48. Step 2: k-means (k = 6, 12 rounds) in OKLab.
Step 3: score each cluster by population x (0.02 + chroma), ignoring clusters
with L < 0.15 or L > 0.95. Step 4: seed = the best cluster's hue and chroma;
palette() in palette.js then caps chroma (backdrop 0.040, field 0.065).
Run: python3 -I seeds.py <image>... > seeds.json
"""
import json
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


def seed(path, k=6):
    im = Image.open(path).convert('RGB').resize((48, 48))
    lab = srgb_to_oklab(np.asarray(im, dtype=np.float64).reshape(-1, 3))
    rng = np.random.default_rng(7)
    cent = lab[rng.choice(len(lab), k, replace=False)]
    for _ in range(12):
        d = ((lab[:, None, :] - cent[None, :, :]) ** 2).sum(-1)
        lab_idx = d.argmin(1)
        for j in range(k):
            if (lab_idx == j).any():
                cent[j] = lab[lab_idx == j].mean(0)
    best, best_score = None, -1
    for j in range(k):
        n = (lab_idx == j).sum()
        L, a, b = cent[j]
        C = float(np.hypot(a, b))
        if L < 0.15 or L > 0.95:
            continue
        s = n * (0.02 + C)
        if s > best_score:
            best, best_score = (float(L), C, float((np.degrees(np.arctan2(b, a)) + 360) % 360)), s
    L, C, h = best
    mean = lab.mean(0)
    return {'h': round(h, 1), 'C': round(C, 4), 'L': round(L, 3), 'meanL': round(float(mean[0]), 3)}


if __name__ == '__main__':
    out = {}
    for p in sys.argv[1:]:
        out[p.split('/')[-1].rsplit('.', 1)[0]] = seed(p)
    print(json.dumps(out, indent=1))
