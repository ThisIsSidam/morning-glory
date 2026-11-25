"""Traces the prod logo (six violet wedges) into vector geometry.

The only vector-free copy of the logo is its bitmap, so this reads the Play Store master of release v1.1.0
(512 px, violet on white), isolates the top wedge, extracts its outline with sub-pixel marching squares,
simplifies it, and writes:

  * app/src/main/java/app/morning/glory/shared/logo/LogoOutline.kt  (the outline as Kotlin data)
  * docs/handoff/tools/logo_wedge.json                              (the same, for render_icons.py)

Coordinates are relative to the logo's six-fold centre, divided by the distance of the farthest point (so
that point is at distance 1), with y pointing down: the wedge points up, to negative y.
Run:  python3 docs/handoff/tools/trace_logo.py
"""
import io
import json
import math
import subprocess

from PIL import Image

REPO = "/home/anshu-ks/Documents/code/my-projects/morning-glory"
SOURCE = ("v1.1.0", "app/src/main/ic_launcher-playstore.png")
KOTLIN_OUT = f"{REPO}/app/src/main/java/app/morning/glory/shared/logo/LogoOutline.kt"
JSON_OUT = f"{REPO}/docs/handoff/tools/logo_wedge.json"
TOLERANCE = 0.10  # pixels of the 512 px master that the simplified outline may deviate by


def load_coverage():
    raw = subprocess.run(["git", "-C", REPO, "show", f"{SOURCE[0]}:{SOURCE[1]}"], capture_output=True, check=True).stdout
    g = Image.open(io.BytesIO(raw)).convert("RGB").getchannel("G")  # white 255, violet (G = 43)
    w, h = g.size
    data = g.tobytes()
    cov = [[min(1.0, max(0.0, (255 - data[y * w + x]) / (255 - 43))) for x in range(w)] for y in range(h)]
    return cov, w, h


def centroid(cov):
    tot = sx = sy = 0.0
    for y, row in enumerate(cov):
        for x, a in enumerate(row):
            tot += a; sx += a * x; sy += a * y
    return sx / tot, sy / tot, tot


def isolate_top_wedge(cov, cx, cy):
    """Keep only what lies within 30 degrees of straight up from the centre (the gap runs along that line)."""
    out = [[0.0] * len(cov[0]) for _ in cov]
    for y, row in enumerate(cov):
        for x, a in enumerate(row):
            if a <= 0.0 or y >= cy:
                continue
            angle = abs(math.degrees(math.atan2(x - cx, cy - y)))
            if angle <= 30.0:
                out[y][x] = a
    return out


def marching_squares(cov, level=0.5):
    """Closed outlines of the region where coverage >= level, as lists of (x, y) with sub-pixel accuracy."""
    h, w = len(cov), len(cov[0])

    def value(k):
        x, y, d = k
        return cov[y][x], (cov[y][x + 1] if d == "h" else cov[y + 1][x])

    def point(k):
        x, y, d = k
        a, b = value(k)
        t = (level - a) / (b - a)
        return (x + t, y) if d == "h" else (x, y + t)

    adjacency = {}

    def link(k1, k2):
        adjacency.setdefault(k1, []).append(k2)
        adjacency.setdefault(k2, []).append(k1)

    for y in range(h - 1):
        for x in range(w - 1):
            tl, tr, br, bl = cov[y][x] >= level, cov[y][x + 1] >= level, cov[y + 1][x + 1] >= level, cov[y + 1][x] >= level
            if tl == tr == br == bl:
                continue
            top, right, bottom, left = (x, y, "h"), (x + 1, y, "v"), (x, y + 1, "h"), (x, y, "v")
            crossing = [e for e, (p, q) in ((top, (tl, tr)), (right, (tr, br)), (bottom, (bl, br)), (left, (tl, bl))) if p != q]
            if len(crossing) == 2:
                link(crossing[0], crossing[1])
            else:  # saddle: pair the edges so the two corners stay separate
                link(top, left); link(bottom, right)

    seen, loops = set(), []
    for start in adjacency:
        if start in seen:
            continue
        loop, prev, cur = [], None, start
        while cur not in seen:
            seen.add(cur)
            loop.append(point(cur))
            nxt = [n for n in adjacency[cur] if n != prev]
            if not nxt:
                break
            prev, cur = cur, nxt[0]
        loops.append(loop)
    return max(loops, key=len)


def simplify(points, tolerance):
    """Douglas-Peucker on a closed outline: split at the farthest pair of points, simplify both halves."""
    def dp(pts):
        if len(pts) < 3:
            return pts
        (x1, y1), (x2, y2) = pts[0], pts[-1]
        dx, dy = x2 - x1, y2 - y1
        norm = math.hypot(dx, dy) or 1e-9
        idx, far = 0, 0.0
        for i in range(1, len(pts) - 1):
            d = abs(dy * (pts[i][0] - x1) - dx * (pts[i][1] - y1)) / norm
            if d > far:
                idx, far = i, d
        if far <= tolerance:
            return [pts[0], pts[-1]]
        return dp(pts[: idx + 1])[:-1] + dp(pts[idx:])

    n = len(points)
    a = 0
    b = max(range(n), key=lambda i: math.hypot(points[i][0] - points[0][0], points[i][1] - points[0][1]))
    first = dp(points[a: b + 1])
    second = dp(points[b:] + [points[0]])
    return first[:-1] + second[:-1]


def polygon_area(pts):
    return abs(sum(x1 * y2 - x2 * y1 for (x1, y1), (x2, y2) in zip(pts, pts[1:] + pts[:1]))) / 2


def main():
    cov, w, h = load_coverage()
    cx, cy, _ = centroid(cov)
    loop = marching_squares(isolate_top_wedge(cov, cx, cy))
    pts = simplify(loop, TOLERANCE)
    radius = max(math.hypot(x - cx, y - cy) for x, y in pts)
    norm = [((x - cx) / radius, (y - cy) / radius) for x, y in pts]
    # start at the point farthest from the centre (the tip) and run clockwise on screen
    start = max(range(len(norm)), key=lambda i: math.hypot(*norm[i]))
    norm = norm[start:] + norm[:start]
    signed = sum(x1 * y2 - x2 * y1 for (x1, y1), (x2, y2) in zip(norm, norm[1:] + norm[:1]))
    if signed < 0:
        norm = [norm[0]] + norm[1:][::-1]

    dists = [math.hypot(x, y) for x, y in norm]
    angles = [math.degrees(math.atan2(x, -y)) for x, y in norm]
    fill = 6 * polygon_area(norm) / math.pi
    print(f"master {w}px, centre ({cx:.2f}, {cy:.2f}), radius {radius:.2f}px")
    print(f"outline: {len(loop)} raw points -> {len(norm)} points at tolerance {TOLERANCE}px")
    print(f"nearest point to the centre {min(dists):.3f}, farthest {max(dists):.3f}, angle range {min(angles):.1f}..{max(angles):.1f} deg")
    print(f"six wedges fill {fill:.1%} of the circle (measured on the bitmap earlier: about 79%)")

    with open(JSON_OUT, "w") as f:
        json.dump({"source": f"{SOURCE[0]}:{SOURCE[1]}", "radius_px": radius, "master_px": w, "wedge": norm}, f)

    rows = []
    for i in range(0, len(norm), 4):
        rows.append("    " + ", ".join(f"{x:.5f}f, {y:.5f}f" for x, y in norm[i:i + 4]))
    kotlin = (
        "package app.morning.glory.shared.logo\n\n"
        "// GENERATED by docs/handoff/tools/trace_logo.py from the app icon of release v1.1.0. Do not edit by hand.\n\n"
        "/**\n"
        " * Outline of the logo's top wedge as x, y pairs. The origin is the logo's centre, the farthest point is at\n"
        " * distance 1 and y points down, so the wedge points up (negative y). The other five wedges are this one\n"
        " * turned by multiples of 60 degrees.\n"
        " */\n"
        "internal val WEDGE_OUTLINE: FloatArray = floatArrayOf(\n" + ",\n".join(rows) + "\n)\n"
    )
    with open(KOTLIN_OUT, "w") as f:
        f.write(kotlin)
    print("wrote", KOTLIN_OUT)


if __name__ == "__main__":
    main()
