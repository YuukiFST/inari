"""Settings screens of the Inari builds: rows, switches and the order of the privacy screen.

The look itself is drawn by brand/src/inari (Page, Deck, Find). Here are the sizes the lists need before they are drawn, and
the privacy screen in groups that say what an option does. No option leaves: arrange() stops if one is missing.
"""
import struct

from brand_edits import LAYOUTS, VIEWS, u16, u32
from feature_edits import strings

WHY = "settings screens in the Inari design"
TOOLBAR = 0x7F0B5BA0  # the bar every settings screen includes
VIEWS.update(dict.fromkeys(("res/layout-v1/yo_toolbar.xml", "res/layout-v1/abu_saleh_toolbar.xml"), ("inari.Page", TOOLBAR)))
ICON, NAME, NOTE = 0x01020006, 0x01020016, 0x01020010
WIDTH, HEIGHT, LEFT, TOP, RIGHT, MIN_HEIGHT, TEXT_SIZE, GRAVITY = 0x010100F4, 0x010100F5, 0x010100F7, 0x010100F8, 0x010100F9, 0x01010140, 0x01010095, 0x010100B3


def dp(value):
    return value << 8 | 1


ROW = {(ICON, WIDTH): (5, dp(40), 5, dp(0)), (ICON, LEFT): (5, dp(8), 5, dp(0)), (ICON, RIGHT): (5, dp(8), 5, dp(0)),
       (0, MIN_HEIGHT): (5, dp(60), 5, dp(46)), (NAME, TEXT_SIZE): (5, 16 << 8 | 2, 5, 15 << 8 | 2),
       (NOTE, TOP): (5, dp(4), 5, dp(1))}
SWITCH = "res/layout-v1/abu_saleh_preference_widget_switch.xml"
LAYOUTS.update({
    "res/layout-v1/abu_saleh_preference_layout.xml": ROW, "res/layout-v1/abu_saleh_preference_cevron.xml": ROW,
    "res/layout-v1/abu_saleh_preference_category.xml": {(NAME, TEXT_SIZE): (5, 16 << 8 | 2, 5, 13 << 8 | 2),
                                                        (0, HEIGHT): (5, dp(20), 5, dp(0)),
                                                        (NAME, GRAVITY): (0x11, 0x11, 0x11, 0x00800003)},
    SWITCH: {(0, MIN_HEIGHT): (5, dp(60), 5, dp(0))}})
OLD_SWITCH, NEW_SWITCH = "com.whatsapp.ui.wds.components.toggle.WDSSwitch", "inari.Toggle"
PRIVACY = "res/xml/yo_privacy.xml"
EVERY = "inari.Every"  # one switch for contacts, groups and broadcasts, made from a copy of MODEL
MODEL = "yoHideSeen"
GROUPS = (  # heading, then (key, name or None for the mod's own, note or None for none)
    ("What others see", (
        ("yoHideSeen", "Freeze last seen", "Restart Inari to apply"),
        ("inari_read", "Hide blue ticks", None),
        ("yoBlueOnReply", "Blue ticks after I reply", None),
        ("inari_receipt", "Hide second tick", "Messages may reach you late"),
        ("inari_typing", "Hide typing", None),
        ("inari_played", "Hide played voice messages", None),
        ("yoHideStatViewV2", "Hide status views", None),
        ("yoDisableFwd", "Hide the forwarded label", None),
        ("cat_pc", "Only for contacts", None),
        ("cat_pg", "Only for groups", None),
        ("cat_pb", "Only for broadcasts", None),
        ("yoCustomPrivList", "Person by person", None))),
    ("What you keep", (
        ("yoAntiRevoke", "Deleted messages", None),
        ("AntiRevokeMsgNotif", "Alert when a message is deleted", None),
        ("yoAntiRevokeStatus", "Deleted status", None),
        ("AntiRevokeStatusNotif", "Alert when a status is deleted", None),
        ("key_show_deltime", "Time it was deleted", None),
        ("key_chat_editview", "Edited messages", "The first text stays for you"),
        ("disappearing_message_key", "Disappearing messages", None),
        ("anti_vw_once", "View once, unlimited", None))),
    ("This phone", (
        ("cancelNotification", "Silent", "No message or call notification here"),
        ("yoCallsPrivacy", "Who can call me", ""),  # the mod writes the choice as the note
        ("masdeletionofeveryone", "Delete for everyone at any time", None),
        ("abu_saleh_unreaded_chat", "Keep the unread count after opening", None),
        ("Abu_Saleh_Hide_message", "Hide the preview of hidden chats", None),
        ("abu_saleh_channels", "Hide channels", None),
        ("Saleh_HidePrivacy", "Hide Privacy from the menu", None))))
TITLE, SUMMARY, KEY, PICTURE = 0x010101E1, 0x010101E9, 0x010101E8, 0x01010002


def switch(name, d, changes):
    """The list's switch becomes ours: the class name is a text of the file, and ours is shorter."""
    old, new = OLD_SWITCH.encode(), NEW_SWITCH.encode()
    packed = bytes((len(old), len(old))) + old
    assert d.count(packed) == 1, f"{name}: switch not found"
    changes.append({"file": name, "target": OLD_SWITCH, "old": OLD_SWITCH, "new": NEW_SWITCH, "reason": WHY})
    return d.replace(packed, bytes((len(new), len(new))) + new + bytes(len(old) - len(new)))


def arrange(name, d, changes):
    """The privacy options in three groups, with short names."""
    texts, chunks, o = strings(d), [], 8
    while o < len(d):
        kind, _, size = struct.unpack_from("<HHI", d, o)
        chunks.append((kind, d[o:o + size]))
        o += size
    pool, resources = chunks[0][1], next(b for k, b in chunks if k == 0x0180)
    ids = [u32(resources, p) for p in range(8, len(resources), 4)]
    wanted = {EVERY} | {t for title, rows in GROUPS for t in (title, *(x for row in rows for x in row if x))}
    added = [t for t in sorted(wanted) if t not in texts]
    known = {t: i for i, t in reversed(list(enumerate(texts + added)))}

    def attributes(b):
        first, count = 16 + u16(b, 16 + 8), u16(b, 16 + 12)
        return {ids[u32(b, a + 4)] if u32(b, a + 4) < len(ids) else None: b[a:a + 20] for a in range(first, first + 20 * count, 20)}

    def element(b, tag=None, **new):
        """Copy of a start tag. A text of None takes the attribute out; the order of the others stays."""
        rows = []
        for key, row in attributes(b).items():
            word = {TITLE: "title", SUMMARY: "note", KEY: "key", PICTURE: "icon"}.get(key)
            if word in new:
                if new[word] is None:
                    continue
                if new[word]:
                    at = known[new[word]]
                    row = row[:8] + struct.pack("<IHBBI", at, 8, 0, 3, at)
            rows.append(row)
        out = bytearray(b[:16 + u16(b, 16 + 8)] + b"".join(rows))
        struct.pack_into("<I", out, 4, len(out))
        struct.pack_into("<H", out, 16 + 12, len(rows))
        if tag:
            struct.pack_into("<I", out, 16 + 4, known[tag])
        return bytes(out)

    def end(b, tag=None):
        out = bytearray(b)
        if tag:
            struct.pack_into("<I", out, 16 + 4, known[tag])
        return bytes(out)

    rows, heading = {}, None
    for i, (kind, b) in enumerate(chunks):
        if kind != 0x0102:
            continue
        tag = texts[u32(b, 20)]
        if tag == "PreferenceCategory":
            heading = heading or (b, next(c for k, c in chunks[i:] if k == 0x0103 and u32(c, 20) == u32(b, 20)))
        elif tag != "PreferenceScreen":
            assert chunks[i + 1][0] == 0x0103, f"{name}: {tag} has children"
            rows[texts[u32(attributes(b)[KEY], 16)]] = (b, chunks[i + 1][1])
    placed = [key for _, group in GROUPS for key, _, _ in group]
    ours = {key for key in placed if key.startswith("inari_")}
    assert len(placed) == len(set(placed)) and set(placed) - ours == set(rows), f"{name}: {set(placed) - ours ^ set(rows)}"
    starts = [i for i, (k, _) in enumerate(chunks) if k == 0x0102]
    ends = [i for i, (k, _) in enumerate(chunks) if k == 0x0103]
    out = [b for _, b in chunks[1:starts[0] + 1]]
    for title, group in GROUPS:
        out.append(element(heading[0], title=title))
        for key, text, note in group:
            b, close = rows[MODEL if key in ours else key]
            tag = EVERY if key in ours else None
            assert not text or TITLE in attributes(b) and (not note or SUMMARY in attributes(b)), key
            out += [element(b, tag, title=text or "", note=note, icon=None, key=key if key in ours else ""), end(close, tag)]
        out.append(heading[1])
    out += [b for _, b in chunks[ends[-1]:]]
    count, styles, flags, start = (u32(pool, at) for at in (8, 12, 16, 20))
    assert not styles and flags & 0x100, f"{name}: unexpected string pool"
    body, places = pool[start:], []
    for text in added:
        raw = text.encode()
        assert len(raw) < 128 and text.isascii(), text
        places.append(len(body))
        body += bytes((len(raw), len(raw))) + raw + b"\0"
    body += bytes(-len(body) % 4)
    offsets = pool[28:28 + 4 * count] + struct.pack(f"<{len(places)}I", *places)
    pool = struct.pack("<HHIIIIII", 1, 28, 28 + len(offsets) + len(body), count + len(added), 0, flags & ~1, 28 + len(offsets), 0) \
        + offsets + body
    data = pool + b"".join(out)
    changes.append({"file": name, "target": "order and names of the options", "count": len(placed), "reason": WHY})
    return struct.pack("<HHI", 3, 8, 8 + len(data)) + data
