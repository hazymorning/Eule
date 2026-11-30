"""Pictures drawn with Pillow: soft room photos for area pictures, camera stills, cover art.

Run directly to write a room picture as JPEG to standard output: pictures.py <kind>
"""

from __future__ import annotations

import hashlib
import io
import random
import statistics
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

ROOM_SIZE = (1600, 1066)
CAMERA_SIZE = (1280, 720)

# The grain of Image.effect_noise, which draws from C's rand() where no seed reaches.
GRAIN = statistics.NormalDist(128, 24)

ROOMS = {
    "living": {
        "wall": ((231, 221, 206), (199, 180, 158)),
        "floor": ((132, 94, 64), (88, 60, 42)),
        "pieces": [(158, 92, 64), (104, 116, 88), (58, 62, 70), (214, 196, 170)],
    },
    "kitchen": {
        "wall": ((238, 238, 232), (214, 214, 204)),
        "floor": ((176, 150, 120), (128, 104, 80)),
        "pieces": [(126, 146, 128), (222, 216, 206), (96, 74, 58), (232, 196, 140)],
    },
    "bedroom": {
        "wall": ((196, 204, 212), (160, 172, 186)),
        "floor": ((168, 138, 110), (118, 94, 74)),
        "pieces": [(236, 230, 220), (120, 132, 152), (186, 150, 118), (244, 210, 160)],
    },
}


def _gradient(size: tuple[int, int], top: tuple[int, int, int], bottom: tuple[int, int, int]) -> Image.Image:
    column = Image.new("RGB", (1, 256))
    for y in range(256):
        t = y / 255
        column.putpixel((0, y), tuple(round(a + (b - a) * t) for a, b in zip(top, bottom, strict=True)))
    return column.resize(size, Image.Resampling.BICUBIC)


def _finish(image: Image.Image, blur: float, seed: str) -> Image.Image:
    width, height = image.size
    if blur:
        image = image.filter(ImageFilter.GaussianBlur(blur))
    noise = Image.frombytes("L", image.size, random.Random(seed).randbytes(width * height))
    noise = noise.point(lambda value: round(GRAIN.inv_cdf((value + 0.5) / 256))).convert("RGB")
    image = Image.blend(image, ImageChops.multiply(image, noise), 0.08)
    vignette = Image.new("L", (width, height), 0)
    ImageDraw.Draw(vignette).ellipse(
        (-width * 0.25, -height * 0.3, width * 1.25, height * 1.3), fill=255,
    )
    vignette = vignette.filter(ImageFilter.GaussianBlur(min(width, height) / 5))
    return Image.composite(image, ImageChops.multiply(image, Image.new("RGB", image.size, (150, 140, 135))), vignette)


def _jpeg(image: Image.Image, quality: int = 86) -> bytes:
    buffer = io.BytesIO()
    image.save(buffer, "JPEG", quality=quality, optimize=True)
    return buffer.getvalue()


def room(kind: str) -> bytes:
    width, height = ROOM_SIZE
    if kind == "garden":
        return _jpeg(_garden(width, height))
    palette = ROOMS[kind]
    floor_y = int(height * 0.68)
    image = _gradient((width, floor_y), *palette["wall"])
    image = image.crop((0, 0, width, height))
    image.paste(_gradient((width, height - floor_y), *palette["floor"]), (0, floor_y))
    draw = ImageDraw.Draw(image)
    window = (int(width * 0.6), int(height * 0.1), int(width * 0.86), int(height * 0.56))
    glow = Image.new("RGB", image.size, (0, 0, 0))
    glow_draw = ImageDraw.Draw(glow)
    glow_draw.rectangle(window, fill=(255, 248, 232))
    glow_draw.polygon(
        [(window[0], floor_y), (window[2], floor_y), (window[2] + 160, height), (window[0] - 60, height)],
        fill=(120, 110, 96),
    )
    glow = glow.filter(ImageFilter.GaussianBlur(60))
    image = ImageChops.screen(image, glow)
    draw = ImageDraw.Draw(image)
    draw.rectangle(window, fill=(250, 246, 236))
    mid = (window[0] + window[2]) // 2
    draw.line((mid, window[1], mid, window[3]), fill=palette["wall"][1], width=10)
    a, b, c, d = palette["pieces"]
    if kind == "living":
        draw.rounded_rectangle((80, int(height * 0.46), 860, int(height * 0.76)), 40, fill=a)
        draw.rounded_rectangle((60, int(height * 0.40), 880, int(height * 0.56)), 40, fill=a)
        draw.rounded_rectangle((140, int(height * 0.44), 360, int(height * 0.6)), 30, fill=d)
        draw.ellipse((380, int(height * 0.8), 980, int(height * 0.92)), fill=c)
        draw.ellipse((1380, int(height * 0.36), 1560, int(height * 0.7)), fill=b)
        draw.rectangle((1440, int(height * 0.66), 1500, int(height * 0.8)), fill=c)
    elif kind == "kitchen":
        for x in range(40, 1000, 240):
            draw.rectangle((x, int(height * 0.5), x + 220, int(height * 0.86)), fill=a)
            draw.rectangle((x, int(height * 0.08), x + 220, int(height * 0.3)), fill=a)
        draw.rectangle((20, int(height * 0.46), 1020, int(height * 0.51)), fill=b)
        for x in (1150, 1350):
            draw.line((x, 0, x, int(height * 0.22)), fill=c, width=6)
            draw.ellipse((x - 50, int(height * 0.2), x + 50, int(height * 0.3)), fill=d)
        draw.rectangle((1080, int(height * 0.62), 1560, int(height * 0.7)), fill=c)
    else:
        draw.rectangle((260, int(height * 0.3), 1140, int(height * 0.6)), fill=b)
        draw.rounded_rectangle((200, int(height * 0.52), 1200, int(height * 0.86)), 30, fill=a)
        draw.rounded_rectangle((200, int(height * 0.64), 1200, int(height * 0.9)), 30, fill=c)
        draw.ellipse((1260, int(height * 0.36), 1420, int(height * 0.5)), fill=d)
        draw.rectangle((1250, int(height * 0.56), 1430, int(height * 0.8)), fill=c)
    return _jpeg(_finish(image, 14, kind))


def _garden(width: int, height: int) -> Image.Image:
    horizon = int(height * 0.48)
    image = _gradient((width, horizon), (150, 182, 212), (222, 230, 232))
    image = image.crop((0, 0, width, height))
    image.paste(_gradient((width, height - horizon), (110, 146, 82), (62, 96, 50)), (0, horizon))
    draw = ImageDraw.Draw(image)
    rng = random.Random(7)
    for _ in range(26):
        x = rng.randint(-100, width)
        size = rng.randint(140, 320)
        shade = rng.choice([(58, 92, 54), (74, 110, 64), (46, 78, 46)])
        draw.ellipse((x, horizon - size, x + size * 1.3, horizon + size * 0.3), fill=shade)
    draw.polygon(
        [(width * 0.42, height), (width * 0.62, height), (width * 0.53, horizon + 30), (width * 0.5, horizon + 30)],
        fill=(186, 174, 152),
    )
    for x in range(0, width, 90):
        draw.rectangle((x, horizon - 40, x + 12, horizon + 60), fill=(150, 120, 92))
    draw.rectangle((0, horizon - 20, width, horizon - 10), fill=(150, 120, 92))
    return _finish(image, 10, "garden")


def camera_still(scene: str, stamp: str, label: str) -> bytes:
    width, height = CAMERA_SIZE
    rng = random.Random(scene)
    image = _gradient((width, height), (168, 176, 184), (96, 100, 98))
    draw = ImageDraw.Draw(image)
    if scene == "garden":
        horizon = int(height * 0.42)
        draw.rectangle((0, horizon, width, height), fill=(84, 116, 66))
        for _ in range(12):
            x = rng.randint(0, width)
            size = rng.randint(80, 200)
            draw.ellipse((x, horizon - size, x + size, horizon + size // 4), fill=(52, 82, 48))
        draw.rectangle((0, horizon + 10, width, horizon + 24), fill=(140, 112, 86))
        draw.ellipse((820, int(height * 0.62), 1100, int(height * 0.8)), fill=(70, 70, 74))
    elif scene == "driveway":
        draw.rectangle((0, int(height * 0.5), width, height), fill=(92, 94, 98))
        draw.rectangle((640, int(height * 0.12), 1240, int(height * 0.6)), fill=(206, 204, 198))
        for y in range(int(height * 0.18), int(height * 0.58), 36):
            draw.line((660, y, 1220, y), fill=(176, 174, 168), width=4)
        draw.rounded_rectangle((120, int(height * 0.52), 560, int(height * 0.86)), 50, fill=(48, 62, 84))
        draw.rounded_rectangle((200, int(height * 0.42), 480, int(height * 0.6)), 40, fill=(58, 74, 98))
    else:
        draw.rectangle((0, 0, width, int(height * 0.7)), fill=(214, 208, 196))
        draw.rectangle((470, int(height * 0.08), 790, int(height * 0.72)), fill=(86, 62, 44))
        draw.ellipse((740, int(height * 0.4), 756, int(height * 0.42)), fill=(210, 190, 120))
        draw.polygon([(380, height), (900, height), (790, int(height * 0.72)), (470, int(height * 0.72))],
                     fill=(150, 146, 138))
        draw.rectangle((0, int(height * 0.7), 380, height), fill=(90, 120, 70))
        draw.rectangle((900, int(height * 0.7), width, height), fill=(90, 120, 70))
        draw.ellipse((960, int(height * 0.4), 1160, int(height * 0.72)), fill=(70, 104, 60))
        draw.rectangle((1020, int(height * 0.66), 1100, int(height * 0.8)), fill=(150, 90, 60))
    image = _finish(image, 1.2, scene)
    draw = ImageDraw.Draw(image)
    font = ImageFont.load_default(size=26)
    for text, position in ((stamp, (24, 20)), (label, (24, height - 52))):
        if text:
            box = draw.textbbox(position, text, font=font)
            draw.rectangle((box[0] - 8, box[1] - 6, box[2] + 8, box[3] + 6), fill=(0, 0, 0))
            draw.text(position, text, fill=(255, 255, 255), font=font)
    return _jpeg(image, 80)


def cover_art(title: str, artist: str) -> bytes:
    digest = hashlib.sha256(f"{title}|{artist}".encode()).digest()
    size = 512
    base = tuple(40 + value % 160 for value in digest[:3])
    image = Image.new("RGB", (size, size), base)
    draw = ImageDraw.Draw(image)
    for index in range(4):
        chunk = digest[3 + index * 5 : 8 + index * 5]
        color = tuple(60 + value % 196 for value in chunk[:3])
        x, y = chunk[3] * 2, chunk[4] * 2
        radius = 60 + chunk[0] % 140
        draw.ellipse((x - radius, y - radius, x + radius, y + radius), fill=color)
    return _jpeg(image.filter(ImageFilter.GaussianBlur(6)), 88)


if __name__ == "__main__":
    sys.stdout.buffer.write(room(sys.argv[1]))
