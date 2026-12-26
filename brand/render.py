"""Draw the Inari icon set, message bubbles and buttons: brand/icon.svg and brand/res/ with the APK's own paths.

Usage: python -I brand/render.py <chrome-headless-shell.exe> <aapt2.exe> <android-framework.jar> <original.apk>
Needs Pillow. Run it only when the drawing changes; the build reads brand/res/.
"""
import io
import os
import re
import struct
import subprocess
import sys
import tempfile
import zipfile
import zlib

from PIL import Image, ImageDraw

chrome, aapt2, framework, apk = (os.path.abspath(p) for p in sys.argv[1:5])
root = os.path.dirname(os.path.abspath(__file__))
INK, RED = "#0b0b0d", "#e0382b"
BUBBLE = re.compile(r"res/drawable(-night)?-(x{0,3}h)dpi-v\d/(?:date_|security_|system_)?balloon_"
                    r"(?!media|\w*frame)\w+\.9\.png")
# Left half of the fox mask on a 108 x 108 canvas, absolute coordinates only: (path, fill, flat fill, stroke).
HALF = [
    ("M54 44L45 40L33.5 25.5C30.5 35 29.5 46 31.5 54L43 66L54 84Z", "url(#mask)", "#ecedf1", None),
    ("M35.3 32.5L42.6 41.8L36 48.5C34.4 43.5 34.4 37.5 35.3 32.5Z", "url(#ear)", "#b72a22", None),
    ("M31.5 54L43 66L54 84L49 81C41 76 33.5 66 31.5 54Z", "#b9bcc6", "#b9bcc6", None),
    ("M54 44L47.5 50L50 66L54 72Z", "#ffffff", "#ffffff", None),
    ("M36.5 53.5C41 52.5 46 55.5 48.3 60.5C43.5 61 38.8 58.8 36.5 53.5Z", INK, INK, None),
    ("M35 51C40.5 49.6 46.5 52.5 49.3 58", None, None, RED),
    ("M37 63.5L43.5 66.5", None, None, RED),
    ("M39.8 68.5L45 70", None, None, RED),
]
CENTER = [("M54 45.5C56.6 49 56.6 52 54 55.5C51.4 52 51.4 49 54 45.5Z", RED, RED, None),
          ("M50.3 76.5L57.7 76.5L54 81.3Z", INK, INK, None)]
OUTLINE = ("M54 44L45 40L33.5 25.5C30.5 35 29.5 46 31.5 54C33.5 66 41 76 49 81L54 84L59 81C67 76 74.5 66 76.5 54"
           "C78.5 46 77.5 35 74.5 25.5L63 40Z")
PLATE = "M54 14C31.9 14 14 31.9 14 54C14 76.1 31.9 94 54 94C76.1 94 94 76.1 94 54C94 31.9 76.1 14 54 14Z"
DEFS = """<defs><radialGradient id="plate" cx=".5" cy=".38" r=".8"><stop offset="0" stop-color="#1d1e22"/><stop offset="1" stop-color="#070708"/></radialGradient>
<linearGradient id="mask" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#d5d7de"/></linearGradient>
<linearGradient id="ear" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#e0382b"/><stop offset="1" stop-color="#7d1519"/></linearGradient></defs>"""


def mirror(path):
    return re.sub(r"(-?[\d.]+) (-?[\d.]+)", lambda m: f"{108 - float(m[1]):g} {m[2]}", path)


SHAPES = [s for p, *rest in HALF for s in ((p, *rest), (mirror(p), *rest))] + CENTER
HOLES = "".join(p + mirror(p) for p in (HALF[4][0],)) + CENTER[0][0] + CENTER[1][0]


def fox():
    return "".join(f'<path d="{p}" fill="{fill or "none"}"' + (
        f' stroke="{line}" stroke-width="1.5" stroke-linecap="round"/>' if line else "/>") for p, fill, _, line in SHAPES)


def mono():
    return f'<path d="{OUTLINE}{HOLES}" fill="#fff" fill-rule="evenodd"/>'


def scaled(art, k):  # the drawing's own centre is (54, 54.75)
    return f'<g transform="translate({54 - 54 * k:g} {54 - 54.75 * k:g}) scale({k})">{art}</g>'


def raster(body):
    """Return the 108-unit canvas as a 1728 px RGBA image."""
    with tempfile.TemporaryDirectory() as tmp:
        page, shot = os.path.join(tmp, "a.html"), os.path.join(tmp, "a.png")
        with open(page, "w", encoding="utf-8") as f:
            f.write('<!doctype html><style>*{margin:0}svg{display:block}</style><svg xmlns="http://www.w3.org/2000/svg" '
                    f'width="1728" height="1728" viewBox="0 0 108 108">{DEFS}{body}</svg>')
        subprocess.run([chrome, f"--screenshot={shot}", "--window-size=1728,1728", "--default-background-color=00000000",
                        "--hide-scrollbars", "file:///" + page.replace("\\", "/")], check=True, capture_output=True)
        with Image.open(shot) as im:
            assert im.size == (1728, 1728), im.size
            return im.convert("RGBA")


def save(image, path, size):
    out = os.path.join(root, *path.split("/"))
    os.makedirs(os.path.dirname(out), exist_ok=True)
    small = image.resize(size, Image.LANCZOS)
    if path.endswith("webp"):  # flat images are smaller lossless, gradients are smaller at quality 92
        packs = []
        for options in ({"lossless": True, "quality": 100}, {"quality": 92, "alpha_quality": 100}):
            buffer = io.BytesIO()
            small.save(buffer, "WEBP", method=6, **options)
            packs.append(buffer.getvalue())
        with open(out, "wb") as f:
            f.write(min(packs, key=len))
    else:
        small.save(out, optimize=True)


def vector(size, shapes, k, plate=False):
    """VectorDrawable source. It has no gradients, so it uses the flat fills."""
    line = lambda p, fill, stroke: f'<path android:pathData="{p}" ' + (
        f'android:strokeColor="{stroke}" android:strokeWidth="1.5" android:strokeLineCap="round"/>' if stroke
        else f'android:fillColor="{fill}" android:fillType="evenOdd"/>')
    body = "".join(line(p, flat, stroke) for p, _, flat, stroke in shapes)
    return (f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{size}dp" '
            f'android:height="{size}dp" android:viewportWidth="108" android:viewportHeight="108">'
            + (line(PLATE, "#101013", None) if plate else "")
            + f'<group android:scaleX="{k}" android:scaleY="{k}" android:translateX="{54 - 54 * k:g}" '
              f'android:translateY="{54 - 54.75 * k:g}">{body}</group></vector>')


def compile_vectors(sources):
    with tempfile.TemporaryDirectory() as tmp:
        os.makedirs(f"{tmp}/res/drawable")
        with open(f"{tmp}/AndroidManifest.xml", "w") as f:
            f.write('<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="brand.inari"/>')
        for i, xml in enumerate(sources.values()):
            with open(f"{tmp}/res/drawable/v{i}.xml", "w", encoding="utf-8") as f:
                f.write(xml)
        subprocess.run([aapt2, "compile", "--dir", f"{tmp}/res", "-o", f"{tmp}/c.zip"], check=True)
        subprocess.run([aapt2, "link", "-I", framework, "--manifest", f"{tmp}/AndroidManifest.xml", "--min-sdk-version", "26",
                        "-o", f"{tmp}/o.apk", f"{tmp}/c.zip"], check=True)
        with zipfile.ZipFile(f"{tmp}/o.apk") as z:
            for i, path in enumerate(sources):
                out = os.path.join(root, *path.split("/"))
                os.makedirs(os.path.dirname(out), exist_ok=True)
                with open(out, "wb") as f:
                    f.write(z.read(f"res/drawable/v{i}.xml"))


def bubble(original, scale, night):
    """Redraw a nine-patch as a flat block without the tail, as round as its fixed corners allow. Its stretch, padding and outline chunks stay."""
    chunks, o = {}, 8
    while o < len(original):
        size, = struct.unpack_from(">I", original, o)
        chunks[original[o + 4:o + 8]] = bytearray(original[o + 8:o + 8 + size])
        o += 12 + size
    with Image.open(io.BytesIO(original)) as im:
        image = im.convert("RGBA")
    (w, h), outline, patch = image.size, chunks[b"npOl"], chunks[b"npTc"]
    left, top, right, bottom = struct.unpack_from("<4I", outline)
    colour = image.getpixel((w // 2, h // 2))
    divs = struct.unpack_from(f">{patch[1] + patch[2]}i", patch, 32)
    across, down = divs[:patch[1]], divs[patch[1]:]
    radius = max(3 * scale, min(14 * scale, across[0] - left, w - right - across[-1], down[0] - top, h - bottom - down[-1]))
    flat = Image.new("RGBA", (w, h), colour[:3] + (0,))
    if colour[3] > 0x40:  # the soft shadows are as faint as 0x1b: they stay empty
        if night:
            colour = (0x1C, 0x1C, 0x1C, colour[3])
        big = Image.new("L", (8 * w, 8 * h))
        ImageDraw.Draw(big).rounded_rectangle((8 * left, 8 * top, 8 * (w - right) - 1, 8 * (h - bottom) - 1), 8 * radius, colour[3])
        flat = Image.merge("RGBA", (*Image.new("RGB", (w, h), colour[:3]).split(), big.resize((w, h), Image.BOX)))
        struct.pack_into("<f", outline, 16, radius)
    regions = 32 + 4 * (patch[1] + patch[2])
    struct.pack_into(f">{patch[3]}I", patch, regions, *[1] * patch[3])  # 1 = no colour hint for this region
    buffer = io.BytesIO()
    flat.save(buffer, "PNG", optimize=True)
    out = buffer.getvalue()
    extra = b"".join(struct.pack(">I", len(v)) + k + v + struct.pack(">I", zlib.crc32(k + v)) for k, v in
                     ((b"npOl", bytes(outline)), (b"npTc", bytes(patch))))
    return out[:33] + extra + out[33:]


full = '<rect width="108" height="108" fill="url(#plate)"/>'
disc = lambda r: f'<circle cx="54" cy="54" r="{r}" fill="url(#plate)"/>'
with open(os.path.join(root, "icon.svg"), "w", encoding="utf-8") as f:
    f.write(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="18 18 72 72">{DEFS}'
            f'<rect x="18" y="18" width="72" height="72" rx="17" fill="url(#plate)"/>{scaled(fox(), 0.92)}</svg>\n')
back, front = raster(full), raster(scaled(fox(), 0.92))
badge, bare, plated, flat = raster(disc(52) + scaled(fox(), 1.35)), raster(scaled(fox(), 1.5)), \
    raster(disc(53) + scaled(fox(), 1.3)), raster(scaled(mono(), 1.62))
for dpi, k in {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}.items():
    save(back, f"res/mipmap-{dpi}-v26/ic_wa_background.webp", (int(108 * k),) * 2)
    save(front, f"res/mipmap-{dpi}-v26/ic_wa_foreground.webp", (int(108 * k),) * 2)
for dpi, k in {"hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}.items():
    save(badge, f"res/mipmap-{dpi}-v4/icon.webp", (int(48 * k),) * 2)
for dpi, size in {"ldpi": 75, "mdpi": 100, "hdpi": 150, "xhdpi": 200, "xxhdpi": 300, "xxxhdpi": 400}.items():
    save(plated, f"res/drawable-{dpi}-v4/splash_logo.webp", (size, size))
    save(bare, f"res/drawable-night-{dpi}-v8/splash_logo.webp", (size, size))
# "from Meta" under the start screen: this app is not from Meta, so the image is empty.
for dpi, day, night in (("ldpi", (56, 28), (57, 28)), ("mdpi", (75, 38), (76, 38)), ("hdpi", (113, 57), (114, 57)),
                        ("xhdpi", (152, 76), (152, 76)), ("xxhdpi", (225, 114), (228, 114)), ("xxxhdpi", (304, 152), (304, 152))):
    save(Image.new("RGBA", (8, 8)), f"res/drawable-{dpi}-v4/splash_from_meta.webp", day)
    save(Image.new("RGBA", (8, 8)), f"res/drawable-night-{dpi}-v8/splash_from_meta.webp", night)
for dpi, size in {"ldpi": 19, "mdpi": 25, "hdpi": 38, "xhdpi": 48, "xxhdpi": 72}.items():
    save(flat, f"res/drawable-{dpi}-v4/notifybar.webp", (size, size))
for dpi, size in {"hdpi": 36, "xhdpi": 48, "xxhdpi": 72}.items():  # the icon the mod uses unless another one is chosen
    save(flat, f"res/drawable-{dpi}-v4/yo_notifybar_0.png", (size, size))
for dpi, size in {"ldpi": 24, "mdpi": 32, "hdpi": 48, "xhdpi": 64}.items():
    save(badge, f"res/drawable-{dpi}-v4/actionbar_logo.webp", (size, size))
for dpi, size in {"hdpi": 48, "xhdpi": 64}.items():
    save(flat, f"res/drawable-{dpi}-v4/actionbar_logo_2.png", (size, size))
for dpi, size in {"hdpi": 150, "xxhdpi": 300}.items():
    save(badge, f"res/drawable-{dpi}-v4/about_logo.png", (size, size))
for dpi, size in {"ldpi": 21, "mdpi": 28, "hdpi": 42, "xhdpi": 56, "xxhdpi": 84}.items():  # icon of the new chat button
    save(flat, f"res/drawable-{dpi}-v4/ic_new_chat_filled.webp", (size, size))
# Play and pause of voice messages: a disc with the sign cut out, so the colour of the button paints the disc.
for sign, cut in {"play_arrow": "M46 38.5Q46 35 49 36.8L71 51Q75.500 54 71 57L49 71.2Q46 73 46 69.500Z",
                  "pause": "M41 38h8.500v32h-8.500ZM58.500 38h8.500v32h-8.500Z"}.items():
    disc_sign = raster(f'<path fill="#fff" fill-rule="evenodd" d="M54 0A54 54 0 1 1 54 108A54 54 0 1 1 54 0Z{cut}"/>')
    for dpi, size in {"hdpi": 48, "xxhdpi": 96}.items():
        for pressed in ("", "_2"):
            save(disc_sign, f"res/drawable-{dpi}-v4/ic_{sign}_gray{pressed}.webp", (size, size))
with zipfile.ZipFile(apk) as z:
    for name in z.namelist():
        match = BUBBLE.fullmatch(name)
        if match:
            os.makedirs(os.path.join(root, os.path.dirname(name)), exist_ok=True)
            with open(os.path.join(root, name), "wb") as f:
                f.write(bubble(z.read(name), {"h": 1.5, "xh": 2, "xxh": 3, "xxxh": 4}[match[2]], match[1]))
RIPPLE = ('<ripple xmlns:android="http://schemas.android.com/apk/res/android" android:color="#33f2f2f2">%s</ripple>')
compile_vectors({
    "res/drawable/circle_entry.xml": ('<shape xmlns:android="http://schemas.android.com/apk/res/android">'
                                      '<solid android:color="#ff2c2c2c"/><corners android:radius="24dp"/></shape>'),
    # A hairline under each chat, and the round button behind the microphone and send icons.
    "res/drawable/AboSalehBorder.xml": RIPPLE % (
        '<item android:id="@android:id/mask"><color android:color="#ffffffff"/></item>'
        '<item android:gravity="bottom" android:height="0.75dp" android:left="16dp" android:right="16dp">'
        '<shape><solid android:color="#1cf2f2f2"/></shape></item>'),
    "res/drawable/AboSalehBorder1.xml": RIPPLE % (
        '<item><shape><solid android:color="#ff2c2c2c"/><corners android:radius="24dp"/></shape></item>'),
    "res/drawable/vec_ic_wa_monochrome.xml": vector(108, [(OUTLINE + HOLES, None, "#ffffff", None)], 0.92),
    "res/drawable-v31/vec_splash_logo.xml": vector(192, SHAPES, 0.72, plate=True),
    "res/drawable-night-v31/vec_splash_logo.xml": vector(192, SHAPES, 0.9),
})
