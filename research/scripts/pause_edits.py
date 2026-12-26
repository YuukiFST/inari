"""Three components in the manifest: the local VPN that keeps the official app offline, the receiver that follows its plan and
the button in the phone's quick settings.

The first two are closed to other apps and only the system may use the third. The VPN does nothing until the user turns it on and accepts Android's own question.
"""
import struct

from brand_edits import u16, u32

WHY = "keeps the official WhatsApp offline when the user asks for it"
LABEL, ICON, NAME, PERMISSION, EXPORTED, VALUE = 0x01010001, 0x01010002, 0x01010003, 0x01010006, 0x01010010, 0x01010024
MONOCHROME = 0x7F08114E  # drawable/vec_ic_wa_monochrome, until the button draws its own icon
COMPONENTS = (
    ("service", {NAME: "inari.Pause", PERMISSION: "android.permission.BIND_VPN_SERVICE", EXPORTED: False}, ("android.net.VpnService",)),
    ("receiver", {NAME: "inari.Clock", EXPORTED: False}, ("android.intent.action.BOOT_COMPLETED", "android.intent.action.MY_PACKAGE_REPLACED")),
    ("service", {LABEL: "Pause official", ICON: MONOCHROME, NAME: "inari.Quick", PERMISSION: "android.permission.BIND_QUICK_SETTINGS_TILE",
                 EXPORTED: True}, ("android.service.quicksettings.action.QS_TILE",)))
META = {"inari.Quick": "android.service.quicksettings.ACTIVE_TILE"}  # started for a tap, not each time the panel opens


def add_components(d, changes):
    pool, count, styles, flags, start = 8, *(u32(d, 8 + at) for at in (8, 12, 16, 20))
    assert not flags & 0x100 and not styles, "unexpected string pool"
    texts = []
    for i in range(count):
        o = pool + start + u32(d, pool + 28 + 4 * i)
        size = u16(d, o)
        assert not size & 0x8000, "text too long"
        texts.append(d[o + 2:o + 2 + 2 * size].decode("utf-16-le", "replace"))
    added = []

    def at(text):
        if text in texts:
            return texts.index(text)
        if text not in added:
            added.append(text)
        return count + added.index(text)

    chunks, o = [], pool
    while o < len(d):
        kind, header, size = struct.unpack_from("<HHI", d, o)
        chunks.append((kind, header, d[o:o + size]))
        o += size
    ids = next(b for k, _, b in chunks if k == 0x0180)
    ids = [u32(ids, p) for p in range(8, len(ids), 4)]
    space = texts.index("http://schemas.android.com/apk/res/android")

    def tag(name, rows=()):
        cells = b""
        for key, value in rows:
            text = isinstance(value, str)
            data, form = (at(value), 3) if text else (0xFFFFFFFF * value, 0x12) if isinstance(value, bool) else (value, 1)
            cells += struct.pack("<IIIHBBI", space, ids.index(key), data if text else 0xFFFFFFFF, 8, 0, form, data)
        open_ = struct.pack("<HHIII", 0x0102, 16, 36 + len(cells), 1, 0xFFFFFFFF) + struct.pack("<II", 0xFFFFFFFF, at(name)) \
            + struct.pack("<HHHHHH", 20, 20, len(rows), 0, 0, 0) + cells
        return open_, struct.pack("<HHIIIII", 0x0103, 16, 24, 1, 0xFFFFFFFF, 0xFFFFFFFF, at(name))

    new = b""
    for kind, rows, actions in COMPONENTS:
        first, last = tag(kind, tuple(rows.items()))
        filter_open, filter_close = tag("intent-filter")
        new += first + filter_open + b"".join(b"".join(tag("action", ((NAME, a),))) for a in actions) + filter_close \
            + (b"".join(tag("meta-data", ((NAME, META[rows[NAME]]), (VALUE, True)))) if rows[NAME] in META else b"") + last
        changes.append({"file": "AndroidManifest.xml", "target": rows[NAME], "old": "", "new": kind, "reason": WHY})
    body, places = d[pool + start:pool + u32(d, pool + 4)], []
    for text in added:
        places.append(len(body))
        body += struct.pack("<H", len(text)) + text.encode("utf-16-le") + b"\0\0"
    body += bytes(-len(body) % 4)
    offsets = d[pool + 28:pool + 28 + 4 * count] + struct.pack(f"<{len(places)}I", *places)
    out = struct.pack("<HHIIIIII", 1, 28, 28 + len(offsets) + len(body), count + len(added), 0, flags & ~1, 28 + len(offsets), 0) + offsets + body
    end, seen = texts.index("application"), 0
    for kind, header, b in chunks[1:]:
        if kind == 0x0103 and u32(b, 20) == end:
            out += new
            seen += 1
        out += b
    assert seen == 1, "end of <application> not found"
    return struct.pack("<HHI", 3, 8, 8 + len(out)) + out
