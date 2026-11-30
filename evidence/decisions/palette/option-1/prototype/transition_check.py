"""Does the contrast guarantee hold in the middle of the room transition?

During the transition two soft bitmaps cross-fade (Home's and the room's, blended by the GPU in
gamma-encoded sRGB) and the text colour moves between the two palettes' on-backdrop colours (Compose
lerp, which interpolates in Oklab). Checks every ordered pair of backdrops at 1/4, 1/2 and 3/4.
    venv/bin/python -I proto/transition_check.py <dir with *-soft-light.png and *-soft-dark.png> <report.json> ...
"""
import itertools
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from palette_proto import luminance, worst_ratio  # noqa: E402


def to_lin(c):
    return np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)


def from_lin(c):
    return np.where(c <= 0.0031308, c * 12.92, 1.055 * np.power(np.clip(c, 0, None), 1 / 2.4) - 0.055)


M1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929], [0.2119034982, 0.6806995451, 0.1073969566], [0.0883024619, 0.2817188376, 0.6299787005]])
M2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468], [1.9779984951, -2.4285922050, 0.4505937099], [0.0259040371, 0.7827717662, -0.8086757660]])


def oklab(rgb):
    return M2 @ np.cbrt(M1 @ to_lin(rgb))


def from_oklab(lab):
    lms = np.linalg.solve(M2, lab) ** 3
    return np.clip(from_lin(np.linalg.solve(M1, lms)), 0, 1)


def hex_rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)]) / 255.0


def main(soft_dir, *reports):
    entries = {}
    for rep in reports:
        for e in json.loads(Path(rep).read_text())["images"]:
            entries[Path(e["image"]).stem] = e
    out = {}
    for theme in ("light", "dark"):
        softs = {}
        for stem in entries:
            f = Path(soft_dir) / f"{stem}-soft-{theme}.png"
            if f.exists():
                softs[stem] = np.asarray(Image.open(f).convert("RGB"), dtype=np.float64) / 255.0
        worst = (99.0, None)
        for a, b in itertools.permutations(softs, 2):
            ta, tb = hex_rgb(entries[a][theme]["on_backdrop"]), hex_rgb(entries[b][theme]["on_backdrop"])
            for f in (0.25, 0.5, 0.75):
                bg = np.round(((1 - f) * softs[a] + f * softs[b]) * 255) / 255
                text = from_oklab((1 - f) * oklab(ta) + f * oklab(tb))
                r = worst_ratio(bg, text)
                if r < worst[0]:
                    worst = (r, f"{a} -> {b} at {f}")
        out[theme] = dict(pairs=len(softs) * (len(softs) - 1), worst_ratio=round(worst[0], 3), where=worst[1])
    print(json.dumps(out, indent=1))


if __name__ == "__main__":
    main(*sys.argv[1:])
