"""Renders the app icon (design A: the logo's six wedges with the flower's heart) into the launcher mipmaps
and the Play Store master.

Needs only Pillow and logo_wedge.json (written by trace_logo.py from the released v1.1.0 icon). Paths are
absolute to this machine. Run:  python3 docs/handoff/tools/render_icons.py

What it writes
  app/src/main/res/mipmap-*/ic_launcher_foreground.webp   adaptive foreground, transparent, 108 dp canvas
  app/src/main/res/mipmap-*/ic_launcher.webp              legacy square icon: white tile + art
  app/src/main/res/mipmap-*/ic_launcher_round.webp        legacy round icon: white circle + art
  app/src/main/ic_launcher-playstore.png                  512 px Play Store master: white + art

The adaptive background is plain white (values/ic_launcher_background.xml), so it is not rendered here.
The status-bar icon (drawable-*/ic_notification.png) is a one-colour silhouette of the same six wedges
and is not touched.

The art is the released logo shrunk to SHRINK (29/33) in every context, which is what was approved in the
mockups: the same logo, a little smaller in its circle.
"""
import json
import math
import os

from PIL import Image, ImageChops, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = "/home/anshu-ks/Documents/code/my-projects/morning-glory"
RES = f"{REPO}/app/src/main/res"
PLAYSTORE = f"{REPO}/app/src/main/ic_launcher-playstore.png"
WEDGE = json.load(open(f"{HERE}/logo_wedge.json"))["wedge"]  # x, y pairs, farthest point at distance 1, y down

VIOLET = (0x82, 0x2B, 0xE8)
SS = 4  # supersampling

# Same numbers as shared/flower/FlowerGeometry.kt and shared/logo/LogoGeometry.kt.
INNER_SCALE = 0.52
CENTRE_DISTANCE, RADIUS_ALONG, RADIUS_ACROSS = 0.521, 0.479, 0.281  # outer petal, shares of the flower's radius
HEART_RADIUS = 0.99  # the flower's radius as a share of the logo's
HEART_ALPHA = 0.30

# How tall the released art was in each place (violet bounding box over the canvas), measured on v1.1.0.
SHRINK = 29 / 33
PROD_HEIGHT = {"foreground": 0.5926, "square": 0.7031, "round": 0.8125, "store": 0.918}
# The released legacy tiles (opaque area over the canvas).
TILE = {"square": 0.79, "round": 0.917}


def turned(points, degrees, cx, cy, scale):
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    return [(cx + (x * c - y * s) * scale, cy + (x * s + y * c) * scale) for x, y in points]


def heart_petal(steps=160):
    """One petal of the flower's inner ring as an ellipse pointing up, shares of the logo's radius."""
    k = INNER_SCALE * HEART_RADIUS
    d, a, b = CENTRE_DISTANCE * k, RADIUS_ALONG * k, RADIUS_ACROSS * k
    return [(b * math.cos(2 * math.pi * i / steps), -d + a * math.sin(2 * math.pi * i / steps)) for i in range(steps)]


def art(size, height_share):
    """Transparent size x size image with the logo centred, its wedge tips height_share * size apart."""
    big = size * SS
    radius = height_share * big / 2
    c = big / 2
    wedges = Image.new("L", (big, big), 0)
    petals = Image.new("L", (big, big), 0)
    wd, pd = ImageDraw.Draw(wedges), ImageDraw.Draw(petals)
    petal = heart_petal()
    for k in range(6):
        wd.polygon(turned(WEDGE, 60 * k, c, c, radius), fill=255)
        pd.polygon(turned(petal, 60 * k, c, c, radius), fill=255)

    layer = Image.new("RGBA", (big, big), VIOLET + (0,))
    layer.putalpha(wedges)
    heart = Image.new("RGBA", (big, big), (255, 255, 255, 0))
    # The heart shows only on the wedges, never in the gaps between them.
    heart.putalpha(ImageChops.multiply(wedges, petals).point(lambda v: round(v * HEART_ALPHA)))
    layer.alpha_composite(heart)
    return layer.resize((size, size), Image.LANCZOS)


def tile(size, shape):
    big = size * SS
    img = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    m = (1 - TILE[shape]) / 2 * big
    box = (m, m, big - m, big - m)
    if shape == "round":
        d.ellipse(box, fill=(255, 255, 255, 255))
    else:
        d.rounded_rectangle(box, radius=0.075 * big, fill=(255, 255, 255, 255))
    return img.resize((size, size), Image.LANCZOS)


DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}


def save(path, img):
    img.save(path, "WEBP", lossless=True, quality=100, method=6)


def main():
    for name, k in DENSITIES.items():
        d = f"{RES}/mipmap-{name}"
        fg = round(108 * k)
        save(f"{d}/ic_launcher_foreground.webp", art(fg, PROD_HEIGHT["foreground"] * SHRINK))

        legacy = round(48 * k)
        for fname, shape in (("ic_launcher.webp", "square"), ("ic_launcher_round.webp", "round")):
            base = tile(legacy, shape)
            base.alpha_composite(art(legacy, PROD_HEIGHT[shape] * SHRINK))
            save(f"{d}/{fname}", base)
        print(name, "foreground", fg, "legacy", legacy)

    store = Image.new("RGBA", (512, 512), (255, 255, 255, 255))
    store.alpha_composite(art(512, PROD_HEIGHT["store"] * SHRINK))
    store.save(PLAYSTORE, "PNG", optimize=True)
    print("play store master", store.size)


if __name__ == "__main__":
    main()
