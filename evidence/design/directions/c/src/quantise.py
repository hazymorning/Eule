"""Backdrop seed from an image: quantise in OKLab, pick the most populous cluster with some colour.

Usage: python3 -I quantise.py <image>  ->  {"h": hue, "c": chroma, "L": lightness, "clusters": [...]}
k-means (k = 6, 12 iterations, deterministic start) on a 64 x 64 downscale in OKLab. The seed is the
largest cluster with chroma >= 0.02; if there is none, the largest cluster (a neutral image).
"""
import json
import sys

import numpy as np
from PIL import Image


def srgb_to_oklab(rgb):
    c = np.where(rgb <= 0.04045, rgb / 12.92, ((rgb + 0.055) / 1.055) ** 2.4)
    M1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929],
                   [0.2119034982, 0.6806995451, 0.1073969566],
                   [0.0883024619, 0.2817188376, 0.6299787005]])
    M2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468],
                   [1.9779984951, -2.4285922050, 0.4505937099],
                   [0.0259040371, 0.7827717662, -0.8086757660]])
    lms = np.cbrt(c @ M1.T)
    return lms @ M2.T


def main():
    im = Image.open(sys.argv[1]).convert("RGB").resize((64, 64), Image.LANCZOS)
    px = srgb_to_oklab(np.asarray(im, dtype=np.float64).reshape(-1, 3) / 255.0)
    k = 6
    order = np.argsort(px[:, 0])
    centres = px[order[np.linspace(0, len(px) - 1, k).astype(int)]].copy()
    for _ in range(12):
        d = ((px[:, None, :] - centres[None, :, :]) ** 2).sum(-1)
        lab = d.argmin(1)
        for i in range(k):
            if (lab == i).any():
                centres[i] = px[lab == i].mean(0)
    counts = np.bincount(lab, minlength=k)
    clusters = []
    for i in range(k):
        L, a, b = centres[i]
        C = float(np.hypot(a, b))
        h = float((np.degrees(np.arctan2(b, a)) + 360) % 360)
        clusters.append({"L": float(L), "c": C, "h": h, "share": float(counts[i] / len(px))})
    clusters.sort(key=lambda x: -x["share"])
    coloured = [c for c in clusters if c["c"] >= 0.02]
    seed = coloured[0] if coloured else clusters[0]
    print(json.dumps({"h": seed["h"], "c": seed["c"], "L": seed["L"], "clusters": clusters}))


if __name__ == "__main__":
    main()
