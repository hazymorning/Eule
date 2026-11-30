"""Computed legibility: worst-spot contrast of each text run and icon against the rendered backdrop.

Input: a screenshot rendered with every text and icon made invisible (so each pixel is what lies
behind the glyphs), and the boxes and colours of the text runs and icons collected from the page.
For each box, the contrast of the foreground colour against every backdrop pixel inside it is
computed (WCAG 2 relative luminance); the minimum is the worst spot. Text needs 4.5:1, large text
(>= 24 px, or >= 18.66 px at weight >= 700) and essential icons need 3:1.
Usage: python3 -I contrast.py background.png items.json  -> JSON on stdout
"""
import json
import re
import sys

import numpy as np
from PIL import Image


def lin(c):
    c = c / 255.0
    return np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)


def lum(rgb):
    l = lin(rgb.astype(np.float64))
    return 0.2126 * l[..., 0] + 0.7152 * l[..., 1] + 0.0722 * l[..., 2]


def parse(col):
    m = re.match(r'rgba?\(([^)]+)\)', col)
    if not m:
        return None
    parts = [float(x) for x in re.split(r'[ ,/]+', m.group(1).strip()) if x]
    a = parts[3] if len(parts) > 3 else 1.0
    return np.array(parts[:3]), a


def main():
    bg = np.asarray(Image.open(sys.argv[1]).convert('RGB'), dtype=np.float64)
    data = json.load(open(sys.argv[2]))
    s = data['scale']
    H, W, _ = bg.shape
    out = []
    for it in data['items']:
        p = parse(it['color'])
        if p is None or p[1] == 0:
            continue
        fg, a = p
        x0, y0 = int(round(it['x'] * s)) + 1, int(round(it['y'] * s)) + 1
        x1, y1 = int(round((it['x'] + it['w']) * s)) - 1, int(round((it['y'] + it['h']) * s)) - 1
        x0, y0, x1, y1 = max(0, x0), max(0, y0), min(W, x1), min(H, y1)
        if x1 <= x0 or y1 <= y0:
            continue
        region = bg[y0:y1, x0:x1].reshape(-1, 3)
        fgp = fg * a + region * (1 - a)  # translucent text blends with what is behind it
        lf, lb = lum(fgp), lum(region)
        ratio = (np.maximum(lf, lb) + 0.05) / (np.minimum(lf, lb) + 0.05)
        worst = float(ratio.min())
        if it['kind'] == 'icon':
            need = 3.0
        else:
            large = it['size'] >= 24 or (it['size'] >= 18.66 and it['weight'] >= 700)
            need = 3.0 if large else 4.5
        out.append({**it, 'ratio': worst, 'need': need, 'pass': worst >= need - 0.005})
    texts = [o['ratio'] for o in out if o['kind'] == 'text']
    icons = [o['ratio'] for o in out if o['kind'] == 'icon']
    print(json.dumps({'items': out, 'worstText': min(texts) if texts else None, 'worstIcon': min(icons) if icons else None}))


def scrim():
    """--scrim s0.png s1.png targets.json: lowest opacity per scrim id so that every target text
    meets its need (+0.15 margin) at the worst pixel. Opacity blends s0 (no scrim) and s1 (full
    scrim) exactly as the compositor does."""
    s0 = np.asarray(Image.open(sys.argv[2]).convert('RGB'), dtype=np.float64)
    s1 = np.asarray(Image.open(sys.argv[3]).convert('RGB'), dtype=np.float64)
    data = json.load(open(sys.argv[4]))
    s = data['scale']
    H, W, _ = s0.shape
    by_id = {}
    for it in data['items']:
        by_id.setdefault(it['id'], []).append(it)
    out = {}
    for sid, items in by_id.items():
        best = 1.0
        for a in np.arange(0.0, 1.0001, 0.02):
            ok = True
            for it in items:
                p = parse(it['color'])
                if p is None:
                    continue
                fg, fa = p
                x0, y0 = max(0, int(it['x'] * s) + 1), max(0, int(it['y'] * s) + 1)
                x1, y1 = min(W, int((it['x'] + it['w']) * s) - 1), min(H, int((it['y'] + it['h']) * s) - 1)
                if x1 <= x0 or y1 <= y0:
                    continue
                bg = (1 - a) * s0[y0:y1, x0:x1] + a * s1[y0:y1, x0:x1]
                bg = bg.reshape(-1, 3)
                fgp = fg * fa + bg * (1 - fa)
                lf, lb = lum(fgp), lum(bg)
                r = ((np.maximum(lf, lb) + 0.05) / (np.minimum(lf, lb) + 0.05)).min()
                large = it['size'] >= 24 or (it['size'] >= 18.66 and it['weight'] >= 700)
                if r < (3.0 if large else 4.5) + 0.15:
                    ok = False
                    break
            if ok:
                best = float(round(a, 2))
                break
        out[sid] = best
    print(json.dumps(out))


if __name__ == '__main__':
    if len(sys.argv) > 1 and sys.argv[1] == '--scrim':
        scrim()
    else:
        main()
