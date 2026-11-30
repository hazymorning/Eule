"""Frame timeline of the room transition progress p under a Compose-style spring.

Compose's SpringSimulation (animation-core, SpringSimulation.kt) integrates
x'' = -k (x - target) - 2 zeta sqrt(k) x' with mass 1, and an Animatable stops once
|x - target| < visibilityThreshold. This script evaluates the closed form for the
critically damped case (zeta = 1) and an underdamped one for comparison.
"""
import math, sys

def spring(x0, v0, target, k, zeta, t):
    w = math.sqrt(k); d = x0 - target
    if abs(zeta - 1) < 1e-9:
        return target + (d + (v0 + w * d) * t) * math.exp(-w * t)
    wd = w * math.sqrt(1 - zeta * zeta)
    a = math.exp(-zeta * w * t)
    return target + a * (d * math.cos(wd * t) + (v0 + zeta * w * d) / wd * math.sin(wd * t))

def smoothstep(e0, e1, x):
    t = min(max((x - e0) / (e1 - e0), 0.0), 1.0)
    return t * t * (3 - 2 * t)

def timeline(k, zeta, hz, threshold, x0=0.0, v0=0.0, target=1.0, show=True):
    dt = 1.0 / hz; f = 0; rows = []
    while True:
        t = f * dt; p = spring(x0, v0, target, k, zeta, t)
        rows.append((f, t * 1000, p))
        if abs(p - target) < threshold and f > 0: break
        f += 1
        if f > 400: break
    return rows

def first(rows, cond):
    for f, ms, p in rows:
        if cond(p): return f, ms
    return None, None

screen_top_travel_px = 400 * 2.625   # large phone: card top at 400 dp, density 2.625
for k in (300.0, 380.0, 500.0):
    for zeta in (1.0, 0.9):
        for thr in (0.01, 0.001):
            rows = timeline(k, zeta, 60, thr)
            over = max(p for _, _, p in rows) - 1
            f50, ms50 = first(rows, lambda p: p >= 0.5)
            f99, ms99 = first(rows, lambda p: p >= 0.99)
            end_ms = rows[-1][1]; jump = abs(1 - rows[-1][2]) * screen_top_travel_px
            print(f"k={k:5.0f} zeta={zeta:.1f} thr={thr:<5} 60Hz: p>=0.5 at {ms50:5.1f} ms (frame {f50}), "
                  f"p>=0.99 at {ms99:5.1f} ms, ends {end_ms:5.1f} ms ({len(rows)-1} frames), "
                  f"overshoot {max(over,0):.4f}, final snap {jump:4.1f} px on the card's top edge")
print()
k, zeta = 380.0, 1.0
print(f"Chosen open spring k={k}, zeta={zeta}, threshold 0.001: per-frame values at 60 Hz")
print("frame   ms      p   window  cardFg  content  tone  scrim  input")
for f, ms, p in timeline(k, zeta, 60, 0.001)[:16]:
    cf = 1 - smoothstep(0.0, 0.2, p); ca = smoothstep(0.25, 0.75, p)
    tone = smoothstep(0.3, 1.0, p); scrim = 0.32 * p
    print(f"{f:5d} {ms:6.1f} {p:6.3f}  {p:6.3f}  {cf:6.3f}  {ca:6.3f}  {tone:5.2f}  {scrim:5.2f}  {'on' if ca >= 0.5 else 'off'}")
print()
print("Release of a back gesture at p=0.6 with velocity v (1/s), spring to 0 (k=380, zeta=1):")
for v in (0.0, -2.0, -6.0, -12.0):
    rows = timeline(k, zeta, 60, 0.001, x0=0.6, v0=v, target=0.0)
    mn = min(p for _, _, p in rows)
    print(f"  v={v:6.1f}: lands in {rows[-1][1]:5.1f} ms, lowest p {mn:+.4f} ({'undershoot, clamp' if mn < -1e-4 else 'no undershoot'})")
print()
print("Critically damped spring undershoots 0 only if v0 < -sqrt(k) * x0 =", -math.sqrt(k) * 0.6, "for x0 = 0.6")
