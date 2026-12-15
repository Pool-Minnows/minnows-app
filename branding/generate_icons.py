#!/usr/bin/env python3
"""
Generates every Minnows logo and app icon from one set of shapes, so they
never drift apart. Run from the repo root after changing the shapes:

    python3 branding/generate_icons.py

The logo is a green pool ball whose white number circle holds a minnow.

Writes:
  branding/logo.svg                         rounded tile, for docs and stores
  branding/logo-mark.svg                    the ball alone, transparent
  androidApp/src/main/res/...               adaptive launcher icon (+ themed/monochrome)
  iosApp/iosApp/Assets.xcassets/...         1024px AppIcon (needs librsvg + ImageMagick)
  shared/.../ui/MinnowsLogo.kt              Compose ImageVectors for the app and window icon
"""
import json
import os
import re
import shutil
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

# Brand colours (kept in step with ui/Theme.kt).
NAVY = "#0B1824"
CLOTH = "#F7F3E8"  # the ball's white number circle
BALL_STOPS = [(0.0, "#4FE6B6"), (0.55, "#1F9C76"), (1.0, "#0D5A45")]

# Shapes on Android's 108-unit adaptive-icon canvas. The ball (r=31) sits inside
# the 66-unit safe zone, so no launcher mask can clip it.
C = 54.0
BALL_R = 31.0
DISC_R = 16.5
# The minnow as one outline (nose at +30, forked tail at -32), drawn at FISH_SCALE
# around the disc's centre, nudged right because the tail is longer than the nose.
FISH = "M30,0 C20,-15 -6,-16 -17,-2 L-32,-13 Q-27,0 -32,13 L-17,2 C-6,16 20,15 30,0 Z"
FISH_SCALE = 0.42
FISH_DX = 0.5
EYE = (17.0, -3.5, 3.2)


def fmt(v):
    return f"{v:.2f}".rstrip("0").rstrip(".")


def transform_path(d, s, tx, ty):
    """Scales and moves an absolute path made of M/L/C/Q/Z commands."""
    out = []
    for cmd, args in re.findall(r"([MLCQZ])([^MLCQZ]*)", d):
        nums = [float(n) for n in re.findall(r"-?\d+(?:\.\d+)?", args)]
        pts = [f"{fmt(nums[i] * s + tx)},{fmt(nums[i + 1] * s + ty)}" for i in range(0, len(nums), 2)]
        out.append(cmd + " ".join(pts))
    return " ".join(out)


def circle(cx, cy, r):
    return f"M{fmt(cx - r)},{fmt(cy)} a{fmt(r)},{fmt(r)} 0 1,0 {fmt(2 * r)},0 a{fmt(r)},{fmt(r)} 0 1,0 {fmt(-2 * r)},0 Z"


def rounded_square(size, radius):
    r, s = radius, size
    return (f"M{fmt(r)},0 H{fmt(s - r)} A{fmt(r)},{fmt(r)} 0 0,1 {fmt(s)},{fmt(r)} V{fmt(s - r)} "
            f"A{fmt(r)},{fmt(r)} 0 0,1 {fmt(s - r)},{fmt(s)} H{fmt(r)} A{fmt(r)},{fmt(r)} 0 0,1 0,{fmt(s - r)} "
            f"V{fmt(r)} A{fmt(r)},{fmt(r)} 0 0,1 {fmt(r)},0 Z")


def mark(s=1.0, tx=0.0, ty=0.0):
    """The ball's layers, scaled by s and moved by (tx, ty) from the 108 canvas."""
    p = lambda x, y: (x * s + tx, y * s + ty)
    bx, by = p(C, C)
    gx, gy = p(C - 9, C - 11)  # light falls from the upper left
    fs = FISH_SCALE * s
    fx, fy = p(C + FISH_DX, C)
    ex, ey, er = EYE
    # Soft highlight: an ellipse tilted 35 degrees, upper left of the ball.
    hx, hy = p(41, 37)
    hrx, hry = 7 * s, 4 * s
    dx, dy = 5.734 * s, -4.015 * s
    highlight = (f"M{fmt(hx - dx)},{fmt(hy - dy)} A{fmt(hrx)},{fmt(hry)} -35 1,0 {fmt(hx + dx)},{fmt(hy + dy)} "
                 f"A{fmt(hrx)},{fmt(hry)} -35 1,0 {fmt(hx - dx)},{fmt(hy - dy)} Z")
    return [
        {"d": circle(bx, by, BALL_R * s), "gradient": {"cx": gx, "cy": gy, "r": 40 * s, "stops": BALL_STOPS}},
        {"d": circle(bx, by, DISC_R * s), "color": CLOTH},
        {"d": transform_path(FISH, fs, fx, fy), "color": NAVY},
        {"d": circle(fx + ex * fs, fy + ey * fs, er * fs), "color": CLOTH},
        {"d": highlight, "color": "#FFFFFF", "alpha": 0.3},
    ]


def monochrome():
    """One even-odd path for Android 13+ themed icons: ball, disc cut out, fish, eye cut out."""
    ex, ey, er = EYE
    fs = FISH_SCALE
    parts = [circle(C, C, BALL_R), circle(C, C, DISC_R), transform_path(FISH, fs, C + FISH_DX, C),
             circle(C + FISH_DX + ex * fs, C + ey * fs, er * fs)]
    return " ".join(parts)


# ---- writers ----------------------------------------------------------------

def svg(layers, size, background=None, radius=0):
    defs, body = [], []
    if background:
        body.append(f'<path d="{rounded_square(size, radius)}" fill="{background}"/>')
    for i, layer in enumerate(layers):
        if "gradient" in layer:
            g = layer["gradient"]
            stops = "".join(f'<stop offset="{o}" stop-color="{c}"/>' for o, c in g["stops"])
            defs.append(f'<radialGradient id="g{i}" gradientUnits="userSpaceOnUse" cx="{fmt(g["cx"])}" '
                        f'cy="{fmt(g["cy"])}" r="{fmt(g["r"])}">{stops}</radialGradient>')
            fill = f"url(#g{i})"
        else:
            fill = layer["color"]
        alpha = f' fill-opacity="{layer["alpha"]}"' if "alpha" in layer else ""
        body.append(f'<path d="{layer["d"]}" fill="{fill}"{alpha}/>')
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {fmt(size)} {fmt(size)}" width="512" height="512">'
            f'<defs>{"".join(defs)}</defs>{"".join(body)}</svg>\n')


def android_vector(layers):
    paths = []
    for layer in layers:
        if "gradient" in layer:
            g = layer["gradient"]
            items = "".join(f'\n                <item android:offset="{o}" android:color="#FF{c[1:]}" />' for o, c in g["stops"])
            paths.append(f'''    <path android:pathData="{layer["d"]}">
        <aapt:attr name="android:fillColor">
            <gradient android:type="radial" android:centerX="{fmt(g["cx"])}" android:centerY="{fmt(g["cy"])}"
                android:gradientRadius="{fmt(g["r"])}">{items}
            </gradient>
        </aapt:attr>
    </path>''')
        else:
            alpha = f'\n        android:fillAlpha="{layer["alpha"]}"' if "alpha" in layer else ""
            paths.append(f'''    <path
        android:fillColor="{layer["color"]}"{alpha}
        android:pathData="{layer["d"]}" />''')
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generated by branding/generate_icons.py; edit the script, not this file. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
{chr(10).join(paths)}
</vector>
'''


def kotlin_color(c, alpha=1.0):
    return f"Color(0x{round(alpha * 255):02X}{c[1:].upper()})"


def kotlin_vector(name, doc, layers, size, background=None, radius=0):
    lines = []
    if background:
        lines.append(f'        addPath(addPathNodes("{rounded_square(size, radius)}"), fill = SolidColor({kotlin_color(background)}))')
    for layer in layers:
        if "gradient" in layer:
            g = layer["gradient"]
            stops = ", ".join(f"{o}f to {kotlin_color(c)}" for o, c in g["stops"])
            fill = (f"Brush.radialGradient({stops}, center = Offset({fmt(g['cx'])}f, {fmt(g['cy'])}f), "
                    f"radius = {fmt(g['r'])}f)")
        else:
            fill = f"SolidColor({kotlin_color(layer['color'])})"
        alpha = f", fillAlpha = {layer['alpha']}f" if "alpha" in layer else ""
        lines.append(f'        addPath(addPathNodes("{layer["d"]}"), fill = {fill}{alpha})')
    return f'''/** {doc} */
val {name}: ImageVector by lazy {{
    ImageVector.Builder("{name}", {fmt(size)}.dp, {fmt(size)}.dp, {fmt(size)}f, {fmt(size)}f).apply {{
{chr(10).join(lines)}
    }}.build()
}}
'''


def write(rel, text):
    path = os.path.join(ROOT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        f.write(text)
    print("wrote", rel)


def render_png(svg_rel, png_rel, size):
    """Renders with librsvg (via PyGObject), then strips alpha: the App Store rejects icons with it."""
    import gi
    gi.require_version("Rsvg", "2.0")
    from gi.repository import Rsvg
    import cairo
    handle = Rsvg.Handle.new_from_file(os.path.join(ROOT, svg_rel))
    surface = cairo.ImageSurface(cairo.FORMAT_ARGB32, size, size)
    viewport = Rsvg.Rectangle()
    viewport.x, viewport.y, viewport.width, viewport.height = 0, 0, size, size
    handle.render_document(cairo.Context(surface), viewport)
    out = os.path.join(ROOT, png_rel)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    surface.write_to_png(out)
    if shutil.which("magick"):
        subprocess.run(["magick", out, "-background", NAVY, "-alpha", "remove", "-alpha", "off", out], check=True)
    print("wrote", png_rel)


def main():
    # Docs and source art.
    write("branding/logo.svg", svg(mark(), 108, background=NAVY, radius=24))
    # The mark cropped to the ball: 62 units square.
    crop = C - BALL_R
    write("branding/logo-mark.svg", svg(mark(tx=-crop, ty=-crop), 2 * BALL_R))

    # Android adaptive icon: navy background layer, ball foreground, themed monochrome.
    res = "androidApp/src/main/res"
    write(f"{res}/drawable/ic_launcher_foreground.xml", android_vector(mark()))
    write(f"{res}/drawable/ic_launcher_monochrome.xml", android_vector([{"d": monochrome(), "color": "#FF000000"}])
          .replace('android:pathData', 'android:fillType="evenOdd"\n        android:pathData'))
    write(f"{res}/values/ic_launcher_background.xml", f'''<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">{NAVY}</color>
</resources>
''')
    adaptive = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
'''
    write(f"{res}/mipmap-anydpi-v26/ic_launcher.xml", adaptive)
    write(f"{res}/mipmap-anydpi-v26/ic_launcher_round.xml", adaptive)

    # iOS: full-bleed square (iOS rounds the corners itself), ball a little larger.
    s = 1.22
    write("branding/ios-icon.svg", svg(mark(s=s, tx=C - C * s, ty=C - C * s), 108, background=NAVY))
    appicon = "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset"
    render_png("branding/ios-icon.svg", f"{appicon}/AppIcon-1024.png", 1024)
    write(f"{appicon}/Contents.json", json.dumps({
        "images": [{"filename": "AppIcon-1024.png", "idiom": "universal", "platform": "ios", "size": "1024x1024"}],
        "info": {"author": "xcode", "version": 1},
    }, indent=2) + "\n")
    write("iosApp/iosApp/Assets.xcassets/Contents.json", json.dumps({"info": {"author": "xcode", "version": 1}}, indent=2) + "\n")

    # Compose: the bare mark for in-app use, and the tile for the desktop window icon.
    write("shared/src/commonMain/kotlin/com/poolminnows/app/ui/MinnowsLogo.kt", f'''// Generated by branding/generate_icons.py; edit the script, not this file.
package com.poolminnows.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

{kotlin_vector("MinnowsLogo", "The Minnows mark: a pool ball with a minnow in its number circle.", mark(tx=-crop, ty=-crop), 2 * BALL_R)}
{kotlin_vector("MinnowsAppIcon", "The mark on its navy tile, as used for app and window icons.", mark(), 108, background=NAVY, radius=24)}''')


if __name__ == "__main__":
    sys.exit(main())
