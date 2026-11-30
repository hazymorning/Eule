"""Worst-spot contrast of each text or icon box against the rendered backdrop.
Input: a render with all text and icons hidden (@2x), and the boxes with their colours.
Text needs 4.5:1; large text (>= 24 dp, or >= 18.66 dp bold) and icons need 3:1.
The box is inset by 1 dp so neighbouring edges do not count; the minimum over all
pixels in the box is reported. Output: JSON on stdout."""
import json, re, sys
import numpy as np
from PIL import Image

SCALE = 2

def parse(c):
    m = re.match(r'rgba?\(([^)]+)\)', c)
    if m:
        p = [float(x) for x in m.group(1).replace('/', ',').split(',')]
        return np.array(p[:3]), (p[3] if len(p) > 3 else 1.0)
    m = re.match(r'color\(srgb ([^)]+)\)', c)
    if m:
        p = m.group(1).replace('/', ' ').split()
        return np.array([float(x) * 255 for x in p[:3]]), (float(p[3]) if len(p) > 3 else 1.0)
    raise ValueError(c)

def lum(rgb):
    c = rgb / 255.0
    lin = np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)
    return lin @ np.array([0.2126, 0.7152, 0.0722])

def main():
    img = np.asarray(Image.open(sys.argv[1]).convert('RGB'), dtype=np.float64)
    items = json.load(open(sys.argv[2]))
    H, W = img.shape[:2]
    out = []
    for it in items:
        x0 = int((it['x'] + 1) * SCALE); y0 = int((it['y'] + 1) * SCALE)
        x1 = int((it['x'] + it['w'] - 1) * SCALE); y1 = int((it['y'] + it['h'] - 1) * SCALE)
        x0, y0 = max(x0, 0), max(y0, 0); x1, y1 = min(x1, W), min(y1, H)
        if x1 <= x0 or y1 <= y0:
            continue
        bg = img[y0:y1, x0:x1].reshape(-1, 3)
        fg, a = parse(it['color'])
        a *= it.get('op', 1)
        fgpx = fg[None, :] * a + bg * (1 - a)  # text colour as rendered over each backdrop pixel
        lf, lb = lum(fgpx), lum(bg)
        cr = (np.maximum(lf, lb) + 0.05) / (np.minimum(lf, lb) + 0.05)
        large = it['kind'] == 'text' and (it['size'] >= 24 or (it['size'] >= 18.66 and it['weight'] >= 700))
        need = 3.0 if (it['kind'] == 'icon' or large) else 4.5
        mn = float(cr.min())
        out.append({'kind': it['kind'], 'text': it['text'], 'min': mn, 'need': need, 'pass': mn >= need - 1e-6})
    wt = min([o['min'] for o in out if o['kind'] == 'text'], default=None)
    wi = min([o['min'] for o in out if o['kind'] == 'icon'], default=None)
    print(json.dumps({'items': out, 'worstText': round(wt, 2) if wt else None, 'worstIcon': round(wi, 2) if wi else None}))

main()
