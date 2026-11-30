"""Palette seeds from backdrop images: quantise in OKLab (k-means, k=5), pick the
most present cluster with some colour, cap chroma. Output: JSON {file: {H, C, L}}.
Run: python3 -I photo_seeds.py <out.json> <image>..."""
import json, sys
import numpy as np
from PIL import Image

def srgb_to_oklab(rgb):
    c = rgb / 255.0
    lin = np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)
    M1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929],
                   [0.2119034982, 0.6806995451, 0.1073969566],
                   [0.0883024619, 0.2817188376, 0.6299787005]])
    lms = np.cbrt(lin @ M1.T)
    M2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468],
                   [1.9779984951, -2.4285922050, 0.4505937099],
                   [0.0259040371, 0.7827717662, -0.8086757660]])
    return lms @ M2.T

def seed(path, k=5, cap=0.06):
    im = Image.open(path).convert('RGB').resize((64, 64), Image.BILINEAR)
    lab = srgb_to_oklab(np.asarray(im, dtype=np.float64).reshape(-1, 3))
    order = np.argsort(lab[:, 0])
    centres = lab[order[np.linspace(0, len(lab) - 1, k).astype(int)]].copy()  # deterministic init by lightness quantiles
    for _ in range(20):
        d = ((lab[:, None, :] - centres[None]) ** 2).sum(-1)
        lbl = d.argmin(1)
        for j in range(k):
            if (lbl == j).any():
                centres[j] = lab[lbl == j].mean(0)
    pop = np.bincount(lbl, minlength=k) / len(lab)
    chroma = np.hypot(centres[:, 1], centres[:, 2])
    score = pop * (0.25 + np.minimum(chroma, 0.10) / 0.10)
    j = int(score.argmax())
    H = float((np.degrees(np.arctan2(centres[j, 2], centres[j, 1])) + 360) % 360)
    C = float(min(chroma[j], cap))
    return {'H': round(H, 1), 'C': round(C, 4), 'L': round(float(centres[j, 0]), 3),
            'clusters': [{'pop': round(float(p), 3), 'L': round(float(c[0]), 3), 'C': round(float(ch), 4)} for p, c, ch in zip(pop, centres, chroma)]}

if __name__ == '__main__':
    out = {p.split('/')[-1]: seed(p) for p in sys.argv[2:]}
    json.dump(out, open(sys.argv[1], 'w'), indent=1)
    for k, v in out.items():
        print(k, v['H'], v['C'], v['L'])
