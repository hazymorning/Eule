"""Contrast audit on rendered screens.

For every text run and every icon, render.js records the tight boxes and the
colour, then screenshots the screen with all text and icons made transparent.
Here every pixel of that background inside each box is compared with the
element's colour; the worst pixel decides. Text needs 4.5:1 (large text, at
least 24 dp, or 18.66 dp bold: 3:1); icons need 3:1.
Run: python3 -I audit.py <audit dir> <out markdown>
"""
import json
import os
import sys

import numpy as np
from PIL import Image


def lum(rgb):
    c = np.asarray(rgb, dtype=np.float64) / 255.0
    c = np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)
    return c[..., 0] * 0.2126 + c[..., 1] * 0.7152 + c[..., 2] * 0.0722


def main(adir, out_md):
    rows, fails, worst_by_screen = [], [], {}
    for f in sorted(os.listdir(adir)):
        if not f.endswith('.json'):
            continue
        sid = f[:-5]
        meta = json.load(open(os.path.join(adir, f)))
        bg = np.asarray(Image.open(os.path.join(adir, sid + '-bg.png')).convert('RGB'))
        H, W = bg.shape[:2]
        lbg = lum(bg)
        worst = None
        for el in meta['elements']:
            x0, y0, x1, y1 = [int(round(v * 2)) for v in (el['x'], el['y'], el['x'] + el['w'], el['y'] + el['h'])]
            x0, y0, x1, y1 = max(0, x0), max(0, y0), min(W, x1), min(H, y1)
            if x1 - x0 < 2 or y1 - y0 < 2:
                continue
            patch = lbg[y0:y1, x0:x1]
            lt = float(lum(el['rgb']))
            lo, hi = float(patch.min()), float(patch.max())
            # worst pixel is the one closest in luminance to the element colour
            cands = [lo, hi]
            if lo <= lt <= hi:
                cands.append(lt)
            ratio = min((max(lt, b) + 0.05) / (min(lt, b) + 0.05) for b in cands)
            need = 3.0 if el['kind'] == 'icon' or el['large'] else 4.5
            rec = (ratio, need, el['kind'], el['text'][:40])
            if worst is None or ratio / need < worst[0] / worst[1]:
                worst = rec
            if ratio < need:
                fails.append((sid,) + rec)
        worst_by_screen[sid] = worst
    with open(out_md, 'w') as fh:
        fh.write('# Contrast audit, direction D\n\n')
        fh.write('Computed by `src/audit.py` on the rendered PNGs: every text run and icon is compared with every pixel of the backdrop behind it (text and icons removed), and the worst pixel decides. Text 4.5:1, large text (24 dp, or 18.66 dp bold) and icons 3:1.\n\n')
        fh.write('| screen | worst element | kind | worst ratio | needed |\n|---|---|---|---|---|\n')
        for sid, w in worst_by_screen.items():
            if w:
                fh.write(f'| {sid} | {w[3]} | {w[2]} | {w[0]:.2f} | {w[1]:.1f} |\n')
        fh.write(f'\nElements below their threshold: {len(fails)}\n\n')
        for fl in fails:
            fh.write(f'- {fl[0]}: "{fl[4]}" ({fl[3]}) {fl[1]:.2f} < {fl[2]:.1f}\n')
    print(open(out_md).read())


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
