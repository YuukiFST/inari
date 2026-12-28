"""Give the app its own package and remove the name of the mod it came from: package, folders, preference files, texts.

Usage: python -I rename_app.py <v12.apk> <unsigned-out.apk> <version> <lib-dir> [profile-dir]
Runs once, from v12 to v13; later releases start from v13 with repack.py. lib-dir holds smali-dexlib2 and guava.
profile-dir holds baseline.prof, baseline.profm and baseline15.prof made from a first output without it.
"""
import base64
import glob
import os
import re
import struct
import subprocess
import sys
import tempfile
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from repack import PROFILE, SIGNATURE  # noqa: E402

PACKAGE, NAME, SITE = "com.inari.chat", "Inari", "https://github.com/YuukiFST/inari/releases"
OLD_PACKAGE = "com.gbwhatsapp"
assert len(PACKAGE) == len(OLD_PACKAGE), "native code and the resource table hold the package at its old length"
EXACT = {
    "GBWhatsApp Surveys": "WhatsApp Surveys",  # WhatsApp's own account, renamed by the mod
    "GBWhatsApp By Yousef Al-Basha": "Based on the work of Yousef Al-Basha",
    "gb": "classic",  # a home style that no setting offers
}
RULES = [(re.compile(old), new) for old, new in (
    (r"https://play\.google\.com/store/apps/details\?id=com\.gbwhatsapp|https://9aleh\.com/gbwhatsapp[\w-]*/", SITE),
    (r"com([./])gbwhatsapp", r"com\1inari\1chat"),
    (r"GBBackups?", "Backups"), (r"GBThemes", "Themes"), (r"GBVersion", "Version"),
    (r"GB ?WhatsApp|WhatsApp GB|ГБ WhatsApp|GBWA(?:Mods)?|GBWa|GBMods|جي بي واتساب", NAME),
    (r"downgbwa", "downinari"), (r"WAGB_DOWNLOAD", "WA_DOWNLOAD"), (r"oldgbcache", "oldcache"),
    (r"GB قفل واتس اپ", f"قفل {NAME}"),
    # The bare initials only beside these words: elsewhere GB is the unit.
    (r"(?<!\w)GB(?= (?:Extensions|Uzantıları|Eklentilerindeki|Genişləndirmələri|Add-ons|Settings))", NAME),
    (r"(Extensiones|Estensioni|aggiuntivi|Расширения|إضافات) (?:GB|ГБ)", rf"\1 {NAME}"))]
VERSION = re.compile(r"Inari v\d+ \(GB 27\.21\)")
LEFT = re.compile(r"gb.?whats|gbwa|(?<!x)gbmod|gbback|gbtheme|gbversion|changeloggb|جي ?بي ?وا|ГБ W", re.I)


def layers(text):
    """The texts under up to four layers of Base64, outermost first."""
    found = []
    while len(found) < 4 and re.fullmatch(r"[A-Za-z0-9+/]{8,}={0,2}", text):
        try:
            text = base64.b64decode(text + "=" * (-len(text) % 4)).decode("ascii")
        except ValueError:
            break
        found.append(text)
    return found


def renamed(text, version):
    if text in EXACT:
        return EXACT[text]
    hidden = layers(text)
    if hidden and LEFT.search(hidden[-1]):
        new = SITE
        for _ in hidden:
            new = base64.b64encode(new.encode()).decode()
        return new
    text = VERSION.sub(f"Inari v{version}", text)
    for old, new in RULES:
        text = old.sub(new, text)
    return text


def uleb(data, at):
    value = shift = 0
    while True:
        byte = data[at]
        at += 1
        value |= (byte & 127) << shift
        if byte < 128:
            return value, at
        shift += 7


def dex_strings(dex):
    count, table = struct.unpack_from("<II", dex, 56)
    for i in range(count):
        _, at = uleb(dex, struct.unpack_from("<I", dex, table + 4 * i)[0])
        yield dex[at:dex.index(0, at)]


def rename_dex(names, apk, version, lib):
    """Bodies of the DEX files whose strings change."""
    bodies, maps = {}, {}
    for name in names:
        dex, pairs = apk.read(name), []
        for raw in dex_strings(dex):
            try:
                text = raw.decode("utf-8")
            except UnicodeDecodeError:  # surrogates and zeros of MUTF-8: never one of our names
                assert not LEFT.search(raw.decode("latin1")), raw
                continue
            if (new := renamed(text, version)) != text:
                pairs.append((text, new))
        if pairs:
            maps[name] = pairs
    pack = lambda s: base64.b64encode(s.encode()).decode()
    tool = os.path.join(os.path.dirname(os.path.abspath(__file__)), "dex", "RenameStrings.java")
    with tempfile.TemporaryDirectory() as folder:
        for name, pairs in maps.items():
            source, out, table = (os.path.join(folder, part + name) for part in ("in-", "out-", "map-"))
            open(source, "wb").write(apk.read(name))
            with open(table, "w", encoding="utf-8", newline="\n") as f:
                f.writelines(f"{pack(old)} {pack(new)}\n" for old, new in pairs)
            subprocess.run(["java", "-cp", os.pathsep.join(glob.glob(os.path.join(lib, "*.jar"))), tool, source, out, table], check=True)
            bodies[name] = open(out, "rb").read()
    return bodies


def length8(n):
    return bytes([n]) if n < 0x80 else bytes([0x80 | n >> 8, n & 0xFF])


def rename_pool(pool, version):
    """A string pool chunk with its texts renamed; offsets are written again, styles are kept."""
    header, size, count, styles, flags, strings, style_at = struct.unpack_from("<HIIIIII", pool, 2)
    index = header + 4 * (count + styles)
    data, offsets, place, changed = bytearray(), [], {}, 0
    for i in range(count):
        first = struct.unpack_from("<I", pool, header + 4 * i)[0]
        if first not in place:
            at = strings + first
            if flags & 0x100:
                at += 2 if pool[at] & 0x80 else 1
                n = pool[at]
                at += 1
                if n & 0x80:
                    n, at = (n & 0x7F) << 8 | pool[at], at + 1
                raw, end = pool[at:at + n], at + n + 1
                text = raw.decode("utf-8", "surrogatepass")
            else:
                n = struct.unpack_from("<H", pool, at)[0]
                assert n < 0x8000, "long UTF-16 text"
                raw, end = pool[at + 2:at + 2 + 2 * n], at + 4 + 2 * n
                text = raw.decode("utf-16-le", "surrogatepass")
            new = renamed(text, version)
            place[first] = len(data)
            if new == text:
                data += pool[strings + first:end]
            else:
                assert i >= styles, f"styled text: {text}"
                changed += 1
                body, units = new.encode("utf-8", "surrogatepass"), len(new.encode("utf-16-le", "surrogatepass")) // 2
                data += (length8(units) + length8(len(body)) + body + b"\0" if flags & 0x100
                         else struct.pack("<H", units) + new.encode("utf-16-le", "surrogatepass") + b"\0\0")
        offsets.append(place[first])
    if not changed:
        return pool
    data += bytes(-len(data) % 4)
    style = pool[style_at:size] if styles else b""
    out = bytearray(pool[:index]) + pool[index:strings] + data + style
    struct.pack_into(f"<{count}I", out, header, *offsets)
    struct.pack_into("<I", out, 4, len(out))
    struct.pack_into("<I", out, 8 + 16, strings + len(data) if styles else 0)
    return bytes(out)


def rename_chunks(data, version):
    """A binary XML or a resource table: string pools, and the package of the table."""
    kind, header, total = struct.unpack_from("<HHI", data)
    assert total == len(data)
    out, at = bytearray(data[:header]), header
    while at < total:
        child, size = struct.unpack_from("<H", data, at)[0], struct.unpack_from("<I", data, at + 4)[0]
        chunk = data[at:at + size]
        if child == 0x0001:
            chunk = rename_pool(chunk, version)
        elif child == 0x0200:
            chunk = rename_package(chunk, version)
        out += chunk
        at += size
    struct.pack_into("<I", out, 4, len(out))
    return bytes(out)


def rename_package(chunk, version):
    old, new = OLD_PACKAGE.encode("utf-16-le"), PACKAGE.encode("utf-16-le")
    header = struct.unpack_from("<H", chunk, 2)[0]
    head = bytearray(chunk[:header].replace(old, new))
    types, keys = (struct.unpack_from("<I", chunk, at)[0] for at in (268, 276))
    size_of = lambda at: struct.unpack_from("<I", chunk, at + 4)[0]
    assert header == types and types + size_of(types) == keys, "unexpected layout of the package"
    end = keys + size_of(keys)
    pool = rename_pool(chunk[keys:end], version)
    out = head + chunk[types:keys] + pool + chunk[end:]
    struct.pack_into("<I", out, 4, len(out))
    return bytes(out)


def rename_body(name, body, version):
    if name.endswith((".xml", ".arsc")) and body[:2] in (b"\x02\0", b"\x03\0"):
        return rename_chunks(body, version)
    if name == "lib/arm64-v8a/libstub.so" or name == "lib/armeabi-v7a/libstub.so":
        assert OLD_PACKAGE.encode() in body
        return body.replace(OLD_PACKAGE.encode(), PACKAGE.encode())
    if name.startswith("assets/changelog"):
        return renamed(body.decode("utf-8"), version).encode("utf-8")
    return body


def main():
    source, target, version, lib = sys.argv[1:5]
    profile_dir = sys.argv[5] if len(sys.argv) > 5 else None
    with zipfile.ZipFile(source) as zin, zipfile.ZipFile(target, "w") as zout:
        dexes = rename_dex([n for n in zin.namelist() if re.fullmatch(r"classes\d*\.dex", n)], zin, version, lib)
        changed = []
        for info in zin.infolist():
            name = info.filename
            if SIGNATURE.fullmatch(name):
                continue
            old = zin.read(info)
            body = dexes.get(name) or rename_body(name, old, version)
            if profile_dir and name in PROFILE:
                body = open(os.path.join(profile_dir, PROFILE[name]), "rb").read()
            entry = zipfile.ZipInfo(renamed(name, version), (1980, 1, 1, 0, 0, 0))
            entry.compress_type, entry.external_attr = info.compress_type, info.external_attr
            zout.writestr(entry, body, compresslevel=9)
            if body != old or entry.filename != name:
                changed.append(entry.filename)
    print(len(changed), "files changed:", *changed)


if __name__ == "__main__":
    main()
