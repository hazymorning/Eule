from PIL import Image, ImageDraw, ImageFont
S = 2  # px per dp
W, H = 411, 640
CW = 990
img = Image.new("RGB", (CW*S, H*S), (244, 242, 238))
d = ImageDraw.Draw(img)
F = "/usr/share/fonts/opentype/inter/Inter-Regular.otf"
FB = "/usr/share/fonts/opentype/inter/Inter-SemiBold.otf"
f = lambda s, b=False: ImageFont.truetype(FB if b else F, s*S)
def r(x, y, w, h, fill, outline=None, rad=16, width=1, dash=False):
    d.rounded_rectangle([x*S, y*S, (x+w)*S, (y+h)*S], radius=rad*S, fill=fill, outline=outline, width=width*S)
def t(x, y, s, size=12, bold=False, fill=(40, 38, 34)):
    d.text((x*S, y*S), s, font=f(size, bold), fill=fill)
def hatch(x, y, w, h, color, step=8):
    for i in range(-int(h), int(w), step):
        x0, y0 = x + max(i, 0), y + max(-i, 0)
        x1, y1 = x + min(i + h, w), y + min(h, w - i)
        if x1 > x0: d.line([x0*S, y0*S, x1*S, y1*S], fill=color, width=S)
t(16, 14, "Touch map: what each part of a card does (option 3)", 15, True)
t(16, 34, "Phone 411 dp wide, margins 16 dp, gap 12 dp. Measurements in dp. Not the visual design.", 11)
cw = (W - 32 - 12) / 2
# Small light card, on
x, y = 16, 64
r(x, y, cw, 112, (255, 236, 196))
t(x+12, y+12, "Reading lamp", 13, True); t(x+12, y+30, "On · 60 %", 12)
d.ellipse([(x+cw-56)*S, (y+8)*S, (x+cw-8)*S, (y+56)*S], outline=(120, 110, 90), width=S)
t(x+cw-44, y+24, "...", 13, True)
# bar
r(x+8, y+64, cw-16, 40, (250, 224, 170), rad=12)
r(x+16, y+80, (cw-32), 8, (226, 214, 190), rad=4)
r(x+16, y+80, (cw-32)*0.6, 8, (196, 132, 40), rad=4)
hatch(x, y+64, cw, 48, (196, 132, 40), 10)
t(x, y+118, "small light card, 112 high", 10)
# Wide light card, off
x2, y2 = 16 + cw + 12, 64
r(x2, y2, cw, 112, (255, 255, 255))
t(x2+12, y2+12, "Ceiling", 13, True); t(x2+12, y2+30, "Off", 12)
r(x2+16, y2+80, cw-32, 8, (226, 222, 214), rad=4)
hatch(x2, y2+64, cw, 48, (150, 150, 150), 10)
t(x2, y2+118, "the bar is there when off too", 10)
# legend for light
ly = 64
LX = 432
t(LX, ly, "Light card", 13, True)
rows = [
 ("Tap anywhere (bar included)", "toggle. Up to 2 slops of drift is still a tap"),
 ("Slide sideways on the bar", "brightness: captured after 2 slops within 30°"),
 ("", "of horizontal; brightness goes to the finger;"),
 ("", "the left end is off"),
 ("Slide sideways on the upper part", "nothing changes; the bar pulses once (hint)"),
 ("Up or down from anywhere", "the page scrolls (it wins at 1 slop vertical)"),
 ("Still for the long-press time", "edit mode opens, the card is lifted"),
 ("The 48 dp details disc", "opens the light sheet (colour, white)"),
]
yy = ly + 20
for a, b in rows:
    t(LX, yy, a, 11, True); t(LX + 196, yy, b, 11); yy += 17
# lock card wide
y3 = 244
r(16, y3, W-32, 112, (255, 255, 255))
t(28, y3+14, "Front door", 13, True); t(28, y3+32, "Locked", 12)
t(28, y3+76, "Tap: \"Hold the lock to unlock\"", 11)
cx, cy = W-16-12-36, y3+56
d.ellipse([(cx-36)*S, (cy-36)*S, (cx+36)*S, (cy+36)*S], fill=(236, 232, 224), outline=(196, 132, 40), width=3*S)
d.arc([(cx-36)*S, (cy-36)*S, (cx+36)*S, (cy+36)*S], start=-90, end=40, fill=(196, 132, 40), width=6*S)
t(cx-24, cy-8, "hold", 12, True)
t(cx-120, y3+118, "hold control 72, ring fills from touch-down", 10)
ly2 = y3
t(LX, ly2, "Lock card", 13, True)
rows2 = [
 ("Press and hold the control", "ring fills from touch-down; unlock 1.2 s,"),
 ("", "lock 0.8 s, scaled by the user's touch & hold"),
 ("", "delay; released early: nothing is sent"),
 ("Long press elsewhere on the card", "edit mode; the control never opens it"),
 ("Move 1 slop on the control", "hold cancelled; a scroll still scrolls"),
]
yy = ly2 + 20
for a, b in rows2:
    t(LX, yy, a, 11, True); t(LX + 196, yy, b, 11); yy += 17
yy = y3 + 150
t(16, yy + 10, "Room card in the room row: tap opens the room, its 64 dp switch toggles the room light,", 11)
t(16, yy + 27, "sideways slides the row, long press anywhere on it (switch included) opens edit mode.", 11)
t(16, yy + 44, "No brightness on room cards; room brightness is the 64 dp bar at the top of the room.", 11)
img = img.crop((0, 0, CW*S, int((yy + 70)*S)))
img.save("/home/user/Eule-workspace/evidence/brightness-and-edit-mode/option-3/touch-map.png")
print(img.size)
