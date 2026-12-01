"""Settle two disputed points between the palette options on real photos.

1. Sharp image, light text: solved uniform scrim (options 1, 2) vs gain + highlight knee
   (option 3) vs the jury direction E's fixed card scrim (0 -> 62 % -> 78 % black).
   Same guarantee for A and B (white text T98 >= 4.6:1 at the worst pixel of the zone).
2. Soft layer behind controls: alpha overlay toward the wall tone (option 1 solved alpha,
   E fixed 76 %) vs a luminance-exact tone band (option 3). Same guarantee.

Usage: python -I proto.py <out_dir> <local_dir> <photo>...
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter

FONT = "/usr/share/fonts/opentype/inter/Inter-SemiBold.otf"


def lin(c8):
    c = c8 / 255.0
    return np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)


def enc(l):
    l = np.clip(l, 0, 1)
    c = np.where(l <= 0.0031308, l * 12.92, 1.055 * l ** (1 / 2.4) - 0.055)
    return np.clip(np.round(c * 255), 0, 255)


def lum(lrgb):
    return lrgb[..., 0] * 0.2126 + lrgb[..., 1] * 0.7152 + lrgb[..., 2] * 0.0722


def tone_of(y):
    y = np.asarray(y, dtype=float)
    return np.where(y > 216 / 24389, 116 * np.cbrt(y) - 16, y * 24389 / 27)


def y_of(t):
    t = np.asarray(t, dtype=float)
    return np.where(t > 8, ((t + 16) / 116) ** 3, t * 27 / 24389)


def ratio(ya, yb):
    hi, lo = np.maximum(ya, yb), np.minimum(ya, yb)
    return (hi + 0.05) / (lo + 0.05)


def oklch_c(lrgb):
    m1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929],
                   [0.2119034982, 0.6806995451, 0.1073969566],
                   [0.0883024619, 0.2817188376, 0.6299787005]])
    m2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468],
                   [1.9779984951, -2.4285922050, 0.4505937099],
                   [0.0259040371, 0.7827717662, -0.8086757660]])
    lms = np.cbrt(lrgb @ m1.T)
    lab = lms @ m2.T
    return np.hypot(lab[..., 1], lab[..., 2])


def crop_to(img, w, h, top_bias=0.5):
    iw, ih = img.size
    s = max(w / iw, h / ih)
    img = img.resize((max(w, round(iw * s)), max(h, round(ih * s))), Image.LANCZOS)
    iw, ih = img.size
    x = (iw - w) // 2
    y = int((ih - h) * top_bias)
    return img.crop((x, y, x + w, y + h))


TEXT_T = 98.0
TEXT_Y = float(y_of(TEXT_T))
TARGET = 4.6
SCRIM_RGB = enc(np.full(3, float(y_of(6))))  # near-black scrim, tone 6


def zone_weights(h, z0, z1, feather):
    """1 inside [z0, z1), smoothstep up over `feather` px above z0, 0 elsewhere."""
    y = np.arange(h, dtype=float)
    w = np.zeros(h)
    w[(y >= z0) & (y < z1)] = 1
    f = (y >= z0 - feather) & (y < z0)
    s = (y[f] - (z0 - feather)) / feather
    w[f] = s * s * (3 - 2 * s)
    return w


def composite(c8, alpha_rows, scrim=SCRIM_RGB):
    a = alpha_rows[:, None, None]
    return np.round(c8 * (1 - a) + scrim * a)


def worst_ratio(c8, z0, z1):
    y = lum(lin(c8[z0:z1]))
    return float(ratio(TEXT_Y, y.max()))


def solve_scrim(c8, z0, z1):
    lo, hi = 0.0, 1.0
    for _ in range(14):
        mid = (lo + hi) / 2
        out = composite(c8[z0:z1], np.full(z1 - z0, mid))
        if worst_ratio(out, 0, z1 - z0) >= TARGET:
            hi = mid
        else:
            lo = mid
    return hi


def gain_knee(c8, w_rows, zone):
    """Option 3 for light text: graduated gain from the zone's p95, then a tanh knee to the bound."""
    z0, z1 = zone
    l = lin(c8)
    y = lum(l)
    y_bound = (TEXT_Y + 0.05) / (TARGET + 0.05) - 0.05
    bound = float(tone_of(y_bound))
    k0 = bound - 10
    p95 = np.percentile(y[z0:z1], 95)
    g = min(1.0, float(y_of(k0)) / max(p95, 1e-6))
    t = tone_of(y * g)
    t2 = np.where(t > k0, k0 + 10 * np.tanh((t - k0) / 10), t)
    factor = np.where(y > 1e-7, y_of(t2) / np.maximum(y, 1e-7), 1.0)
    factor = 1 + w_rows[:, None] * (factor - 1)
    return enc(l * factor[..., None]), g


def e_card_scrim(h):
    """Direction E: bottom scrim 0 -> 62 % -> 78 % black (assumed 0.45 H, 0.70 H, H)."""
    y = np.arange(h) / (h - 1)
    return np.interp(y, [0, 0.45, 0.70, 1.0], [0, 0, 0.62, 0.78])


def change_metrics(before, after, z0, z1):
    b, a = before[z0:z1], after[z0:z1]
    tb, ta = tone_of(lum(lin(b))), tone_of(lum(lin(a)))
    d = np.abs(ta - tb)
    cb, ca = oklch_c(lin(b)), oklch_c(lin(a))
    return {
        "mean_tone_change": round(float(d.mean()), 1),
        "share_changed_gt3": round(float((d > 3).mean()), 2),
        "median_tone_after": round(float(np.median(ta)), 1),
        "tone_spread_after_p5_p95": round(float(np.percentile(ta, 95) - np.percentile(ta, 5)), 1),
        "chroma_kept": round(float(ca.mean() / max(cb.mean(), 1e-6)), 2),
    }


def label(img, text, xy, size, fill=(250, 250, 250)):
    d = ImageDraw.Draw(img)
    d.text(xy, text, font=ImageFont.truetype(FONT, size), fill=fill)


def sharp_case(src, w, h, zone, feather, name):
    img = crop_to(src, w, h, top_bias=0.35)
    c8 = np.asarray(img.convert("RGB"), dtype=float)
    z0, z1 = zone
    wrows = zone_weights(h, z0, z1, feather)
    a = solve_scrim(c8, z0, z1)
    out_a = composite(c8, wrows * a)
    out_b, g = gain_knee(c8, wrows, zone)
    out_c = composite(c8, e_card_scrim(h)) if name == "card" else None
    res = {
        "scrim": {"alpha": round(a, 3), "worst": round(worst_ratio(out_a, z0, z1), 2),
                  **change_metrics(c8, out_a, z0, z1)},
        "gain_knee": {"gain": round(g, 2), "worst": round(worst_ratio(out_b, z0, z1), 2),
                      **change_metrics(c8, out_b, z0, z1)},
    }
    if out_c is not None:
        res["e_fixed"] = {"worst": round(worst_ratio(out_c, z0, z1), 2),
                          **change_metrics(c8, out_c, z0, z1)}
    panels = [("original", c8), ("A scrim %.2f" % a, out_a), ("B gain+knee", out_b)]
    if out_c is not None:
        panels.append(("C E fixed", out_c))
    return res, panels


def soft_case(src, w, h):
    """Screen/8 soft layer; blur ~30 dp; light theme dark text T12, dark theme light text T95."""
    img = crop_to(src, w, h).filter(ImageFilter.GaussianBlur(4))
    c8 = np.asarray(img.convert("RGB"), dtype=float)
    l = lin(c8)
    y = lum(l)
    out = {}
    for theme, text_t, wall_t in (("light", 12.0, 90.0), ("dark", 95.0, 15.0)):
        ty = float(y_of(text_t))
        # saturation 0.85 (E) before the overlay
        grey = enc(np.repeat(y[..., None], 3, -1))
        sat = np.round(grey + 0.85 * (c8 - grey))
        wall = enc(np.full(3, float(y_of(wall_t))))

        def worst(o):
            yy = lum(lin(o))
            return float(ratio(ty, yy.min() if theme == "light" else yy.max()))

        lo, hi = 0.0, 1.0
        for _ in range(14):
            mid = (lo + hi) / 2
            if worst(np.round(sat * (1 - mid) + wall * mid)) >= TARGET:
                hi = mid
            else:
                lo = mid
        a_min = 0.40 if theme == "light" else 0.50
        a1 = max(hi, a_min)
        ov1 = np.round(sat * (1 - a1) + wall * a1)
        ae = 0.76
        ove = np.round(sat * (1 - ae) + wall * ae)
        # option 3 band, luminance exact, tanh knee
        lo_t, hi_t, aim = (78, 93, 87) if theme == "light" else (6, 20, 13)
        t = tone_of(y)
        p2, p98, med = np.percentile(t, [2, 50, 98])[[0, 2, 1]]
        k = min(0.55, (hi_t - lo_t - 6) / max(p98 - p2, 1e-3))
        u = aim + k * (t - med)
        top, bot = hi_t - 3, lo_t + 3
        u = np.where(u > top, top + 3 * np.tanh((u - top) / 3), u)
        u = np.where(u < bot, bot - 3 * np.tanh((bot - u) / 3), u)
        f = y_of(u) / np.maximum(y, 1e-7)
        lb = l * f[..., None]
        # chroma cap approximation: mix toward grey of same Y by 0.5
        yb = lum(lb)[..., None]
        band = enc(yb + 0.5 * (lb - yb))

        def stats(o):
            tt = tone_of(lum(lin(o)))
            return {"worst": round(worst(o), 2),
                    "tone_spread_p5_p95": round(float(np.percentile(tt, 95) - np.percentile(tt, 5)), 1),
                    "chroma_mean": round(float(oklch_c(lin(o)).mean()), 4)}

        out[theme] = {"overlay_solved": {"alpha": round(a1, 3), **stats(ov1)},
                      "overlay_E_076": stats(ove),
                      "band_opt3": stats(band),
                      "_imgs": [("overlay solved %.2f" % a1, ov1), ("overlay E 0.76", ove), ("band", band)]}
    return out


def sheet(rows, path, cell_w):
    pad, head = 8, 30
    hts = [r[1][0][1].shape[0] for r in rows]
    ncol = max(len(r[1]) for r in rows)
    W = pad + ncol * (cell_w + pad)
    H = sum(h + head + pad for h in hts) + pad
    canvas = Image.new("RGB", (W, H), (236, 236, 232))
    y = pad
    for (title, panels), h in zip(rows, hts):
        for i, (cap, arr) in enumerate(panels):
            x = pad + i * (cell_w + pad)
            canvas.paste(Image.fromarray(arr.astype(np.uint8)), (x, y + head))
            label(canvas, f"{title} | {cap}", (x, y + 4), 18, fill=(30, 30, 30))
        y += h + head + pad
    canvas.save(path, quality=88)


def main():
    out_dir, local_dir = Path(sys.argv[1]), Path(sys.argv[2])
    out_dir.mkdir(parents=True, exist_ok=True)
    local_dir.mkdir(parents=True, exist_ok=True)
    report = {}
    card_rows, top_rows, soft_rows = [], [], []
    for p in sys.argv[3:]:
        name = Path(p).stem
        src = Image.open(p).convert("RGB")
        # Room card 300 x 236 dp at 2 px/dp; text zone = bottom 30 %, feather 16 %.
        cw, ch = 600, 472
        card, cp = sharp_case(src, cw, ch, (int(ch * 0.70), ch), int(ch * 0.16), "card")
        # Room top 412 x 360 dp at 2 px/dp; E puts the title block at 0.64..0.86 of it.
        tw, th = 824, 720
        top, tp = sharp_case(src, tw, th, (int(th * 0.64), int(th * 0.86)), int(th * 0.10), "top")
        soft = soft_case(src, 52, 115)
        for panels, zh in ((cp, (int(ch * 0.70), ch)), (tp, (int(th * 0.64), int(th * 0.86)))):
            for _, arr in panels[1:]:
                im = Image.fromarray(arr.astype(np.uint8))
                label(im, "Living Room", (24, zh[0] + 6), 40)
                label(im, "21.3° · 1 light on", (24, zh[0] + 56), 26)
                arr[...] = np.asarray(im, dtype=float)
        card_rows.append((name, cp))
        top_rows.append((name, tp))
        srow = []
        for theme in ("light", "dark"):
            for cap, arr in soft[theme].pop("_imgs"):
                big = Image.fromarray(arr.astype(np.uint8)).resize((208, 460), Image.BILINEAR)
                im = big.copy()
                fill = (20, 20, 20) if theme == "light" else (240, 240, 240)
                label(im, "4 lights on", (12, 40), 26, fill=fill)
                label(im, "Favourites", (12, 90), 18, fill=fill)
                srow.append((f"{theme} {cap}", np.asarray(im, dtype=float)))
        soft_rows.append((name, srow))
        report[name] = {"card": card, "top": top, "soft": soft}
        print(name, json.dumps({k: {m: {x: v[m][x] for x in ("worst", "mean_tone_change", "share_changed_gt3", "chroma_kept") if x in v[m]} for m in v} for k, v in (("card", card), ("top", top))}))
    sheet(card_rows, local_dir / "sharp-card.jpg", 600)
    sheet(top_rows, local_dir / "sharp-room-top.jpg", 824)
    sheet(soft_rows, local_dir / "soft-layer.jpg", 208)
    (out_dir / "compare-report.json").write_text(json.dumps(report, indent=1))


if __name__ == "__main__":
    main()
