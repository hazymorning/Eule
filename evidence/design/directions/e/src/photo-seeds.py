"""Quantise backdrop photos in OKLab (k-means) and write the palette seed per photo.

Usage: python3 -I photo-seeds.py <photo dir> <out json>
Seed = hue and chroma of the most populous cluster whose chroma is above 0.02 and whose
lightness lies between 0.25 and 0.92; chroma is capped later (CHROMA_CAP in color.js).
"""
import json, sys, math, os
from PIL import Image

def lin(c):
    c /= 255.0
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4

def oklab(r, g, b):
    r, g, b = lin(r), lin(g), lin(b)
    l = 0.4122214708*r + 0.5363325363*g + 0.0514459929*b
    m = 0.2119034982*r + 0.6806995451*g + 0.1073969566*b
    s = 0.0883024619*r + 0.2817188376*g + 0.6299787005*b
    l, m, s = l ** (1/3), m ** (1/3), s ** (1/3)
    return (0.2104542553*l + 0.7936177850*m - 0.0040720468*s,
            1.9779984951*l - 2.4285922050*m + 0.4505937099*s,
            0.0259040371*l + 0.7827717662*m - 0.8086757660*s)

def kmeans(px, k=6, it=20):
    srt = sorted(px)
    cent = [srt[int((i + 0.5) * len(srt) / k)] for i in range(k)]
    for _ in range(it):
        groups = [[] for _ in range(k)]
        for p in px:
            j = min(range(k), key=lambda i: sum((p[d] - cent[i][d]) ** 2 for d in range(3)))
            groups[j].append(p)
        cent = [tuple(sum(p[d] for p in g) / len(g) for d in range(3)) if g else cent[i] for i, g in enumerate(groups)]
    return cent, [len(g) for g in groups]

def seed(path):
    im = Image.open(path).convert('RGB').resize((64, 48))
    px = [oklab(*im.getpixel((x, y))) for y in range(im.height) for x in range(im.width)]
    cent, n = kmeans(px)
    clusters = []
    for (L, a, b), cnt in zip(cent, n):
        C = math.hypot(a, b); h = (math.degrees(math.atan2(b, a)) + 360) % 360
        clusters.append({'L': round(L, 3), 'C': round(C, 4), 'h': round(h, 1), 'share': round(cnt / len(px), 3)})
    clusters.sort(key=lambda c: -c['share'])
    chroma = [c for c in clusters if c['C'] > 0.02 and 0.25 < c['L'] < 0.92]
    pick = chroma[0] if chroma else clusters[0]
    meanL = sum(p[0] for p in px) / len(px)
    return {'h': pick['h'], 'cs': pick['C'] if chroma else 0.01, 'meanL': round(meanL, 3), 'clusters': clusters}

src, out = sys.argv[1], sys.argv[2]
res = {}
for f in sorted(os.listdir(src)):
    if f.endswith('.jpg'):
        res[f] = seed(os.path.join(src, f))
json.dump(res, open(out, 'w'), indent=1)
for f, r in res.items():
    print(f, r['h'], r['cs'], r['meanL'])
