"""Does a +-1/2 LSB dither applied at screen/8 survive an 8x bilinear upscale?
Dark-theme generated wash of Direction E (wallTop L .275 C .016 -> wallBottom L .215 C .0176, h 105)
on a 1080 x 2400 screen. A: favourite (bake at /8, dither, 8-bit store, bilinear x8, 8-bit output).
B: live gradient, no dither. C: live gradient with full-resolution +-1/2 LSB noise (what a dithered
gradient shader or a tiled noise bitmap gives). Usage: python -I banding.py <out_dir>"""
import sys, json
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont
M1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929], [0.2119034982, 0.6806995451, 0.1073969566], [0.0883024619, 0.2817188376, 0.6299787005]])
M2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468], [1.9779984951, -2.4285922050, 0.4505937099], [0.0259040371, 0.7827717662, -0.8086757660]])
def oklch(L, C, h):
    a, b = C * np.cos(np.radians(h)), C * np.sin(np.radians(h))
    rgb = ((np.array([L, a, b]) @ np.linalg.inv(M2).T) ** 3) @ np.linalg.inv(M1).T
    rgb = np.clip(rgb, 0, 1)
    return np.where(rgb <= 0.0031308, rgb * 12.92, 1.055 * rgb ** (1 / 2.4) - 0.055) * 255
W, H = 1080, 2400
rng = np.random.default_rng(1)
res = {}
out = Path(sys.argv[1]); out.mkdir(parents=True, exist_ok=True)
for theme, (top, bot) in {"dark": ((.275, .016), (.215, .0176)), "light": ((.935, .0176), (.90, .024))}.items():
    t, b = oklch(*top, 105), oklch(*bot, 105)
    def grad(h):
        y = (np.arange(h) + .5) / h
        return t[None] * (1 - y[:, None]) + b[None] * y[:, None]  # sRGB-space lerp, as a GPU gradient
    ideal = np.repeat(grad(H)[:, None], W, 1)
    small = np.repeat(grad(H // 8)[:, None], W // 8, 1)
    small_q = np.round(small + rng.uniform(-.5, .5, small.shape))
    # bilinear x8 (pixel-centre aligned)
    ys = (np.arange(H) + .5) / 8 - .5; xs = (np.arange(W) + .5) / 8 - .5
    y0 = np.clip(np.floor(ys).astype(int), 0, H // 8 - 1); y1 = np.clip(y0 + 1, 0, H // 8 - 1); fy = np.clip(ys - y0, 0, 1)[:, None, None]
    x0 = np.clip(np.floor(xs).astype(int), 0, W // 8 - 1); x1 = np.clip(x0 + 1, 0, W // 8 - 1); fx = np.clip(xs - x0, 0, 1)[None, :, None]
    up = (small_q[y0][:, x0] * (1 - fx) + small_q[y0][:, x1] * fx) * (1 - fy) + (small_q[y1][:, x0] * (1 - fx) + small_q[y1][:, x1] * fx) * fy
    A = np.round(up); B = np.round(ideal); C = np.round(ideal + rng.uniform(-.5, .5, ideal.shape))
    r = {}
    for name, img in (("A_bake_div8_dither", A), ("B_live_no_dither", B), ("C_full_res_dither", C)):
        g = img[..., 1]
        # eye model: 1 dp ~ 3 px box blur, then error against the ideal in LSB
        k = 9; pad = np.pad(g, k // 2, mode="edge")
        cs = pad.cumsum(0).cumsum(1); cs = np.pad(cs, ((1, 0), (1, 0)))
        box = (cs[k:, k:] - cs[:-k, k:] - cs[k:, :-k] + cs[:-k, :-k]) / k / k
        err = box - ideal[..., 1]
        runs = np.diff(np.flatnonzero(np.diff(np.r_[-1, g[:, W // 2], -1]) != 0))
        r[name] = {"green_levels": int(len(np.unique(g))), "max_run_px_centre_column": int(runs.max()),
                   "eye_err_p99_LSB": round(float(np.percentile(np.abs(err), 99)), 2), "eye_err_rms_LSB": round(float(err.std()), 3)}
        res[f"{theme}"] = r
        crop = g[900:1500, 300:780]
        st = (crop - crop.mean()) * 40 + 128
        Image.fromarray(np.clip(st, 0, 255).astype(np.uint8)).save(out / f"band-{theme}-{name}.png")
    print(theme, json.dumps(r))
# side by side strip
font = ImageFont.truetype("/usr/share/fonts/opentype/inter/Inter-SemiBold.otf", 18)
for theme in ("dark", "light"):
    ims = [Image.open(out / f"band-{theme}-{n}.png") for n in ("A_bake_div8_dither", "B_live_no_dither", "C_full_res_dither")]
    sh = Image.new("L", (480 * 3 + 40, 640), 255); d = ImageDraw.Draw(sh)
    for i, (im, cap) in enumerate(zip(ims, ("A: bake /8, dither, x8 bilinear", "B: live gradient, no dither", "C: full-res dither"))):
        sh.paste(im, (i * 500, 40)); d.text((i * 500, 10), cap, font=font, fill=0)
    sh.save(out / f"banding-{theme}-x40.png")
    for n in ("A_bake_div8_dither", "B_live_no_dither", "C_full_res_dither"): (out / f"band-{theme}-{n}.png").unlink()
(out / "banding-report.json").write_text(json.dumps(res, indent=1))
