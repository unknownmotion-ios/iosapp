#!/usr/bin/env python3
"""Draw the Unknown Motion mark and regenerate the launcher and store icons."""

from __future__ import annotations

import math
import os
import struct
from pathlib import Path

BG = "#0A1120"
BG_TOP = "#070B12"
BG_BOTTOM = "#0F1C30"
FG = "#F8FBFF"
ACCENT = "#4FF5DC"
GLOW = "#008F8A"
FONT_PATH = Path("shared/assets/fonts/Anton/Anton-Regular.ttf")

# Design coordinates on a 108 unit square. Everything visible on the adaptive
# icon stays inside Android's 66 unit safe zone.
U_X = 23.5
M_X = 48.8
GLYPH_TOP = 21.0
GLYPH_SCALE = 0.068
BAR_ONE = (23.0, 70.5, 85.0, 75.2, 2.35)
BAR_TWO = (31.0, 79.2, 77.0, 82.0, 1.4)


def f(value: float) -> str:
    return ("%.3f" % value).rstrip("0").rstrip(".")


def rounded_rect(x0: float, y0: float, x1: float, y1: float, r: float) -> str:
    k = 0.5522847498 * r
    return " ".join(
        [
            f"M{f(x0 + r)},{f(y0)} H{f(x1 - r)}",
            f"C{f(x1 - r + k)},{f(y0)} {f(x1)},{f(y0 + r - k)} {f(x1)},{f(y0 + r)}",
            f"V{f(y1 - r)} C{f(x1)},{f(y1 - r + k)} {f(x1 - r + k)},{f(y1)} {f(x1 - r)},{f(y1)}",
            f"H{f(x0 + r)} C{f(x0 + r - k)},{f(y1)} {f(x0)},{f(y1 - r + k)} {f(x0)},{f(y1 - r)}",
            f"V{f(y0 + r)} C{f(x0)},{f(y0 + r - k)} {f(x0 + r - k)},{f(y0)} {f(x0 + r)},{f(y0)} Z",
        ]
    )


def glyph_paths(root: Path) -> list[tuple[str, str]]:
    """Return the two glyph outlines as SVG path strings in the 108 unit box."""
    from fontTools.pens.boundsPen import BoundsPen
    from fontTools.pens.svgPathPen import SVGPathPen
    from fontTools.pens.transformPen import TransformPen
    from fontTools.ttLib import TTFont

    font = TTFont(root / FONT_PATH)
    glyphs = font.getGlyphSet()
    cmap = font.getBestCmap()
    result = []
    for char, left in (("U", U_X), ("M", M_X)):
        name = cmap[ord(char)]
        bounds_pen = BoundsPen(glyphs)
        glyphs[name].draw(bounds_pen)
        if bounds_pen.bounds is None:
            raise RuntimeError(f"missing outline for {char}")
        x_min, _, _, y_max = bounds_pen.bounds
        pen = SVGPathPen(glyphs)
        transform = TransformPen(
            pen,
            (
                GLYPH_SCALE,
                0,
                0,
                -GLYPH_SCALE,
                left - x_min * GLYPH_SCALE,
                GLYPH_TOP + y_max * GLYPH_SCALE,
            ),
        )
        glyphs[name].draw(transform)
        result.append((char, pen.getCommands()))
    font.close()
    return result


def write_svg(path: Path, root: Path) -> None:
    paths = glyph_paths(root)
    body = [
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="108" height="108">',
        "  <defs>",
        '    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">',
        f'      <stop offset="0" stop-color="{BG_TOP}"/>',
        f'      <stop offset="1" stop-color="{BG_BOTTOM}"/>',
        "    </linearGradient>",
        "  </defs>",
        '  <rect width="108" height="108" fill="url(#bg)"/>',
    ]
    for rect in (BAR_ONE, BAR_TWO):
        x0, y0, x1, y1, radius = rect
        body.append(
            f'  <rect x="{f(x0)}" y="{f(y0)}" width="{f(x1 - x0)}" height="{f(y1 - y0)}" '
            f'rx="{f(radius)}" fill="{ACCENT}" fill-opacity="{1.0 if rect is BAR_ONE else 0.72}"/>'
        )
    for _, path_data in paths:
        body.append(f'  <path d="{path_data}" fill="{FG}"/>')
    body.append("</svg>")
    path.write_text("\n".join(body) + "\n", encoding="utf-8")


def write_android(root: Path) -> None:
    paths = glyph_paths(root)
    d = root / "android/src/main/res/drawable"
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    android:width="108dp" android:height="108dp"',
        '    android:viewportWidth="108" android:viewportHeight="108">',
    ]
    for rect in (BAR_ONE, BAR_TWO):
        x0, y0, x1, y1, radius = rect
        color = "#FF" + ACCENT[1:] if rect is BAR_ONE else "#B8" + ACCENT[1:]
        lines.append(
            f'    <path android:fillColor="{color}" android:pathData="{rounded_rect(x0, y0, x1, y1, radius)}" />'
        )
    for _, path_data in paths:
        lines.append(
            f'    <path android:fillColor="#FF{FG[1:]}" android:pathData="{path_data}" />'
        )
    lines.append("</vector>")
    (d / "ic_launcher_foreground.xml").write_text("\n".join(lines) + "\n", encoding="utf-8")
    (d / "ic_launcher_background.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="108dp" android:height="108dp"\n'
        '    android:viewportWidth="108" android:viewportHeight="108">\n'
        f'    <path android:fillColor="#FF{BG[1:]}" android:pathData="M0,0h108v108h-108z" />\n'
        "</vector>\n",
        encoding="utf-8",
    )


def gradient_background(size: int):
    from PIL import Image, ImageDraw, ImageFilter

    im = Image.new("RGB", (size, size), BG_TOP)
    px = im.load()
    top = tuple(int(BG_TOP[i : i + 2], 16) for i in (1, 3, 5))
    bottom = tuple(int(BG_BOTTOM[i : i + 2], 16) for i in (1, 3, 5))
    for y in range(size):
        for x in range(size):
            t = (x / size) * 0.35 + (y / size) * 0.65
            px[x, y] = tuple(round(top[i] * (1 - t) + bottom[i] * t) for i in range(3))
    glow = Image.new("RGB", (size, size), (0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((size * 0.42, size * 0.32, size * 0.99, size * 0.89), fill=(0, 118, 122))
    glow = glow.filter(ImageFilter.GaussianBlur(size * 0.166))
    return Image.blend(im, Image.eval(glow, lambda v: min(255, v)), 0.28)


def foreground_layer(size: int, silhouette: bool = False):
    from PIL import Image, ImageDraw, ImageFont

    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    accent = (255, 255, 255, 255) if silhouette else (79, 245, 220, 255)
    accent_two = (255, 255, 255, 204) if silhouette else (79, 245, 220, 184)
    for (x0, y0, x1, y1, r), color in (
        (BAR_ONE, accent),
        (BAR_TWO, accent_two),
    ):
        d.rounded_rectangle(
            (x0 / 108 * size, y0 / 108 * size, x1 / 108 * size, y1 / 108 * size),
            radius=r / 108 * size,
            fill=color,
        )
    font_path = Path(__file__).resolve().parents[2] / FONT_PATH
    font = ImageFont.truetype(str(font_path), round(size * 0.508))
    color = (255, 255, 255, 255) if silhouette else (248, 251, 255, 255)
    for char, x in (("U", 0.171), ("M", 0.459)):
        d.text((size * x, size * 0.137), char, font=font, fill=color)
    return layer


def raster(size: int, mode: str = "default", rounded: bool = False):
    from PIL import Image, ImageDraw

    if mode == "tinted":
        mask = foreground_layer(size, silhouette=True).getchannel("A")
        im = Image.new("RGBA", (size, size), (255, 255, 255, 0))
        im.putalpha(mask)
    else:
        background = gradient_background(size) if mode == "default" else Image.new("RGB", (size, size), "#060913")
        im = Image.alpha_composite(background.convert("RGBA"), foreground_layer(size))
        im = im.convert("RGB")
    if rounded:
        mask = Image.new("L", (size, size), 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, size - 1, size - 1), radius=round(size * 0.22), fill=255)
        im.putalpha(mask)
        return im
    return im


def png_bytes(im) -> bytes:
    import io

    out = io.BytesIO()
    im.save(out, "PNG", optimize=True)
    return out.getvalue()


def write_ico(path: Path, sizes: list[int]) -> None:
    blobs = [png_bytes(raster(s).convert("RGBA")) for s in sizes]
    head = struct.pack("<HHH", 0, 1, len(sizes))
    offset = 6 + 16 * len(sizes)
    entries = b""
    for s, blob in zip(sizes, blobs):
        entries += struct.pack("<BBBBHHII", s % 256, s % 256, 0, 0, 1, 32, len(blob), offset)
        offset += len(blob)
    path.write_bytes(head + entries + b"".join(blobs))


def write_png(path: Path, size: int, mode: str = "default", rounded: bool = False) -> None:
    path.write_bytes(png_bytes(raster(size, mode, rounded)))


def write_rasters(root: Path) -> None:
    write_ico(root / "windows/UnknownMotion.ico", [16, 20, 24, 32, 40, 48, 64, 128, 256])
    write_ico(root / "site/assets/favicon.ico", [16, 32, 48])
    write_png(root / "docs/logo.png", 512)
    write_png(root / "fastlane/metadata/android/en-US/images/icon.png", 512)
    write_png(root / "site/assets/logo.png", 192)
    write_png(root / "site/assets/icon-192.png", 192)
    write_png(root / "site/assets/apple-touch-icon.png", 180, rounded=False)
    # Keep one convenient source image for documentation and future icon work.
    write_png(root / "docs/icon-1024.png", 1024)


if __name__ == "__main__":
    root = Path(os.getcwd()).resolve()
    icon_dir = root / "tools/icon"
    write_svg(icon_dir / "mark.svg", root)
    write_android(root)
    write_rasters(root)
    print("ok")
