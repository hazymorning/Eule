"""Contact sheets for the catalog renders, so a critic can read every page at a legible scale.

Usage: python3 contact.py <catalog dir> <out dir> [entry regex]

Render names: catalog.<entry>-<page>-<backdrop>-<theme>-<scale>-<phone>.png
For each entry and page it writes:
  <entry>-<page>-core-<n>.png  small phone, default backdrop: light and dark at font 1.0 (half size),
                               then light and dark at font 2.0 (quarter size, which keeps 2.0 text as legible)
  <entry>-<page>-more-<n>.png  every other variant (other backdrops, large phone) at quarter size, for an overview
Tall columns are cut into slices of at most SLICE pixels, so nothing is shrunk further when viewed.
index.md lists the sheets per entry.
"""
import collections
import pathlib
import re
import sys

from PIL import Image, ImageDraw

NAME = re.compile(
    r"^catalog\.(?P<entry>[^-]+)-(?P<page>.+)-(?P<backdrop>[A-Za-z0-9]+)-"
    r"(?P<theme>light|dark)-(?P<scale>\d\.\d)-(?P<phone>small|large)\.png$"
)
SLICE = 1500
LABEL = 22
GAP = 8
MAX_WIDTH = 1500
DEFAULT_BACKDROPS = ("generatedSage", "generatedHome", "generatedNeutral")


def label(variant):
    return f"{variant['backdrop']} {variant['theme']} {variant['scale']} {variant['phone']}"


def columns(variants, factor):
    out = []
    for v in variants:
        if callable(factor):
            f = factor(v)
        else:
            f = factor
        image = Image.open(v["path"]).convert("RGB")
        size = (max(1, round(image.width * f)), max(1, round(image.height * f)))
        out.append((label(v), image.resize(size, Image.LANCZOS)))
    return out


def rows_of(cols):
    """Split columns into rows no wider than MAX_WIDTH."""
    rows, row, width = [], [], 0
    for col in cols:
        w = col[1].width + GAP
        if row and width + w > MAX_WIDTH:
            rows.append(row)
            row, width = [], 0
        row.append(col)
        width += w
    if row:
        rows.append(row)
    return rows


def write_sheets(cols, stem, out):
    names = []
    n = 0
    for row in rows_of(cols):
        height = max(image.height for _, image in row)
        for top in range(0, height, SLICE):
            bottom = min(top + SLICE, height)
            width = sum(image.width + GAP for _, image in row)
            sheet = Image.new("RGB", (width, bottom - top + LABEL), (128, 128, 128))
            draw = ImageDraw.Draw(sheet)
            x = 0
            for text, image in row:
                piece = image.crop((0, top, image.width, min(bottom, image.height))) if top < image.height else None
                draw.text((x + 2, 4), f"{text} [{top}-{bottom}]", fill=(255, 255, 255))
                if piece is not None and piece.height > 0:
                    sheet.paste(piece, (x, LABEL))
                x += image.width + GAP
            n += 1
            name = f"{stem}-{n}.png"
            sheet.save(out / name, optimize=True)
            names.append(name)
    return names


def main():
    source, out = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2])
    only = re.compile(sys.argv[3]) if len(sys.argv) > 3 else None
    out.mkdir(parents=True, exist_ok=True)
    pages = collections.defaultdict(list)
    for path in sorted(source.rglob("catalog.*.png")):
        m = NAME.match(path.name)
        if m and (only is None or only.search(m["entry"])):
            pages[(m["entry"], m["page"])].append(dict(m.groupdict(), path=path))
    index = collections.defaultdict(list)
    for (entry, page), variants in sorted(pages.items()):
        backdrops = {v["backdrop"] for v in variants}
        default = next((b for b in DEFAULT_BACKDROPS if b in backdrops), sorted(backdrops)[0])
        order = {("light", "1.0"): 0, ("dark", "1.0"): 1, ("light", "2.0"): 2, ("dark", "2.0"): 3}
        core = sorted(
            (v for v in variants if v["backdrop"] == default and v["phone"] == "small"),
            key=lambda v: order.get((v["theme"], v["scale"]), 9),
        )
        more = [v for v in variants if v not in core]
        half_at_one = lambda v: 0.5 if v["scale"] == "1.0" else 0.25
        sheets = write_sheets(columns(core, half_at_one), f"{entry}-{page}-core", out)
        if more:
            sheets += write_sheets(columns(more, 0.25), f"{entry}-{page}-more", out)
        index[entry].append((page, len(variants), sheets))
    lines = ["# Contact sheets", ""]
    for entry, pages_of_entry in index.items():
        lines.append(f"## {entry}")
        for page, count, sheets in pages_of_entry:
            lines.append(f"- {page}: {count} renders; " + ", ".join(sheets))
        lines.append("")
    (out / "index.md").write_text("\n".join(lines))
    print(f"{sum(len(p) for p in index.values())} pages, {len(list(out.glob('*.png')))} sheets in {out}")


if __name__ == "__main__":
    main()
