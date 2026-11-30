"""Check the Python MCU port against expected values from the official MCU Dart tests."""
from materialyoucolor.hct import Hct
from materialyoucolor.palettes.tonal_palette import TonalPalette
from materialyoucolor.score.score import Score
from materialyoucolor.quantize import QuantizeCelebi
from materialyoucolor.contrast.contrast import Contrast

ok = True
def check(name, got, want):
    global ok
    good = got == want
    ok &= good
    print(("PASS" if good else "FAIL"), name, hex(got) if isinstance(got, int) else got, "want", hex(want) if isinstance(want, int) else want)

# palettes_test.dart: tones of blue
hct = Hct.from_int(0xff0000ff)
tp = TonalPalette.from_hue_and_chroma(hct.hue, hct.chroma)
for t, w in [(0,0xff000000),(10,0xff00006e),(20,0xff0001ac),(40,0xff343dff),(50,0xff5a64ff),(90,0xffe0e0ff),(95,0xfff1efff),(99,0xfffffbff),(3,0xff00003c)]:
    check(f"tone {t}", tp.tone(t), w)
# score_test.dart
check("score chroma", Score.score({0xff000000:1,0xffffffff:1,0xff0000ff:1}, desired=4), [0xff0000ff])
check("score equal", Score.score({0xffff0000:1,0xff00ff00:1,0xff0000ff:1}, desired=4), [0xffff0000,0xff00ff00,0xff0000ff])
check("score fallback", Score.score({0xff000000:1}, desired=4), [0xff4285f4])
check("score hue distance", Score.score({0xff008772:1,0xff008587:1,0xff007ebc:1}, desired=2), [0xff007ebc,0xff008772])
check("score scenario one", Score.score({0xff7ea16d:67,0xffd8ccae:67,0xff835c0d:49}, desired=3, fallback_color_argb=0xff8d3819, filter=False), [0xff7ea16d,0xffd8ccae,0xff835c0d])
# quantizer_celebi_test.dart: 1R 1G 1B order blue, red, green
r = QuantizeCelebi([0xffff0000,0xff00ff00,0xff0000ff], 128)
check("celebi 1R1G1B set", sorted(r.keys()), sorted([0xff0000ff,0xffff0000,0xff00ff00]))
# contrast_test.dart
check("ratio 100/0", round(Contrast.ratio_of_tones(100,0),6), 21.0)
print("ALL PASS" if ok else "SOME FAIL")
