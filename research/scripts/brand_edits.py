"""Name, icon and look of the Inari builds: resources, layouts, four colour constants, the default font and our views.

Folder names, preference files and the package name keep the old name here; rename_app.py changes them from v13 on.
"""
import glob
import os
import re
import struct

NAME, VERSION = "Inari", "Inari v12 (GB 27.21)"
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "brand")
FILES = {os.path.relpath(p, RES).replace(os.sep, "/"): p for top in ("res", "assets")
         for p in glob.glob(os.path.join(RES, top, "**", "*.*"), recursive=True) if os.sep + "inari" + os.sep not in p}
WHY_NAME, WHY_ICON, WHY_DARK, WHY_FONT, WHY_STRIPS, WHY_BUBBLE, WHY_BACK = (
    "app renamed to Inari", "Inari drawing or font", "Inari theme", "Inari fonts", "theme views", "Inari bubbles",
    "home screen rebuilt when the settings close")
OLD_NAME = re.compile(r"GB ?WhatsApp|GBWA(?:Mods)?")
KEEP = {  # texts where the old name is still the right one
    0x7F1269F1: "yoNoBackup: folder name", 0x7F127285: "abu_saleh_keep_media_sum: folder name",
    0x7F126A8A: "jo_modifi: credit to the mod's author", 0x7F1269BE: "yoFiveMinStatusS: concerns other GB users",
    0x7F1270BD: "mesaj_sifreleme_bilgi_etkin_a: concerns other GB users"}
YOWAV, LAUNCHER, SHARE = 0x7F12730E, 0x7F1268B9, 0x7F1272B2
# Colours of the theme: black, white and neutral greys. The photos bring the only other colours.
INK, WHITE, MUTED, RAISED, BUTTON, BUTTON_PRESSED = 0x080808, 0xF2F2F2, 0xA3A3A3, 0x2F2F2F, 0x2C2C2C, 0x3A3A3A
LIVE, SEEN = 0x5AD19A, 0x6CC4F5  # online, typing and recording; read ticks
# WhatsApp's blue-grey night surfaces -> black, then greys that keep the order of elevation.
SURFACES = {0x0A1014: INK, 0x0B141A: INK, 0x0F1E25: INK, 0x101D24: INK, 0x101D25: INK, 0x060C0F: INK, 0x0C0E0F: INK,
            0x111B21: 0x0F0F0F, 0x12181C: 0x111111, 0x161717: 0x121212, 0x151C20: 0x121212, 0x182229: 0x151515,
            0x172125: 0x151515, 0x1B2227: 0x161616, 0x1C262D: 0x181818, 0x252525: 0x181818, 0x202C33: 0x1A1A1A,
            0x23282C: 0x1A1A1A, 0x20272B: 0x1A1A1A, 0x28292B: 0x1A1A1A, 0x222E36: 0x1C1C1C, 0x233138: 0x1D1D1D,
            0x242626: 0x1D1D1D, 0x26353D: 0x202020, 0x2A3942: 0x252525, 0x2B3B45: 0x282828}
# Cool greys and WhatsApp greens -> neutral grey at the same luminance, so every contrast stays as designed.
TINTED = {0x8696A0, 0x8D9599, 0x7D858A, 0x6C757A, 0x5B6368, 0x3E474D, 0x3B4A54, 0x54656F, 0x667781, 0xAEBAC1, 0x7E8B93,
          0x89969F, 0xE9ECEE, 0xEAEDEE, 0xE9EDEF, 0xB3B9BD, 0x192024, 0x364147, 0x465A69,
          0x00A884, 0x008069, 0x25D366, 0x06CF9C, 0x23C25D, 0x71EB85, 0x125C4E, 0x103529, 0x144D37, 0x15603E, 0x18744A,
          0x02A698, 0x00897B, 0x009A88, 0x0A332C, 0x0D7361, 0x0E493D, 0x07221D, 0x17392F, 0x1A3730, 0x215744, 0x1D3D34,
          0x081A14, 0x112E25, 0x16302A, 0x054C44, 0x054D44, 0x075E54, 0x128C7E, 0x00AF9C, 0x06CE9B, 0x448065, 0x043F37,
          0x112D2E, 0x21C063, 0x1FA855, 0x1B8748, 0x1B8755, 0x7AE3C3, 0xB2F5DA, 0x1DAA61}
KEEP_HUE = re.compile(r"npci_text_secondary_light|group_|call|voip|payment|wallpaper|attachment")  # day accent, meanings
DRAWN = {0x25D366, 0x1DAA61, 0x06CF9C, 0x00A884, 0x21C063}  # greens written inside drawables
LOGOS = re.compile(r"whatsapp|logo|companion|share_to|_wa_|brand", re.I)
ROLES = {  # night value of one colour resource, where the hue alone does not decide
    **dict.fromkeys((0x7F0608EC, 0x7F0608F3, 0x7F06090C, 0x7F0608EE, 0x7F060921, 0x7F06092B), WHITE),  # accent and text
    **dict.fromkeys((0x7F0608ED, 0x7F060916, 0x7F060922, 0x7F060924), RAISED),  # chips
    0x7F060900: 0x141414, 0x7F060902: 0x2B2B2B,  # the frame that rounds a photo inside a bubble: the colours of inari.Bubble
    0x7F060907: INK, 0x7F06090D: MUTED, 0x7F060910: SEEN, 0x7F060913: SEEN}  # wallpaper, second line, read ticks
NAMED = {  # value in every configuration
    "abo_saleh_primary_v2": BUTTON, "primaryFloatingButton_v2": BUTTON_PRESSED, "primaryButtonColor_v2": WHITE,
    "homeActivityTabInactive_v2": 0x8A8A8A, "quotedMessageColorDefault": 0xF4F4F4, "conversations_row_unread_date": WHITE, "color0932": INK}
NAMED_NIGHT = {"bubble_color_outgoing": 0x2B2B2B, "bubble_color_incoming": 0x141414, "composing_v2": LIVE,
               "conversation_row_date": 0xA8A8A8,  # the time has to be read on the sent bubble too: 5.6 to 1
               "list_item_sub_title_v2": MUTED}
READ_STYLE, READ_TICK = 0x7F15059F, 0x7F060913  # the app's plain accent repaints the read tick of the chat list; the colour it has inside a chat
DOODLE = 0x7F060908  # tint of the drawing over the chat background
WALLPAPERS = ("sakura",)  # drawn by brand/wallpapers/*.html
ASSETS = tuple(f"assets/inari/{name}.webp" for name in WALLPAPERS)
DEX = "classes18.dex"  # brand/src, compiled by brand/build_dex.sh
JOIN = {  # the screens that link this app to the official one, each covered by a page of the theme
    "res/layout/layout04a4.xml": ("inari.Join", 0x7F0B3530),  # disconnected
    **dict.fromkeys((f"res/{folder}/{name}.xml" for folder in ("layout", "layout-land") for name in ("layout08ba", "layout08b6")),
                    ("inari.Join", 0x7F0B16F8)),  # terms
    "res/layout/layout147d.xml": ("inari.Join", 0x7F0B392B),  # number of a new account
    **dict.fromkeys(("res/layout/layout146e.xml", "res/layout/layout1478.xml"), ("inari.Join", 0x7F0B3742)),  # QR code
    "res/layout/layout04a0.xml": ("inari.Join", 2)}  # linked, chats on their way: no id there, so the second element
VIEWS = {  # layout -> (class of ours, id or place of the element that receives it as its last child)
    **JOIN,
    "res/layout-v1/home_stock.xml": ("inari.Home", 0x7F0B30CF),  # above the pages of the home screen
    "res/layout/layout0759.xml": ("inari.Strips", 0x7F0B106C),  # beside the chat list
    "res/layout/layout057a.xml": ("inari.Head", 0x7F0B3C9E),  # beside the toolbar of a chat
    "res/layout/layout0509.xml": ("inari.Person", 0x7F0B20D2)}  # over the header of a contact's page
ROUND_BUTTON, BUTTON_STYLE, ROW = 0x7F081B13, 0x7F1501F7, 0x7F081B12  # two unused drawables of the mod, redrawn in brand/
INPUT_CIRCLE = 0x7F080AFC
SIZES = {0x7F071396: 6, 0x7F07019F: 18, 0x7F070167: 18}  # dp: corners of the round button and of both kinds of bubble
ON_ACCENT, NIGHT_TEXT = 0x7F0409E4, 0x7F060931
PLAY, QUOTE_BAR, ACCENT = 0x7F0B1050, 0x7F0B37C4, 0x7F0608EC
TINT, BACKGROUND, TEXT_SIZE, TEXT_STYLE, TEXT = 0x7F0408BA, 0x010100D4, 0x01010095, 0x01010097, 0x0101014F
QUOTE_CORNERS = {(None, key): (1, None, 5, 14 << 8 | 1) for key in range(0x010101A8, 0x010101AD)}  # 14dp: the bubble's 18 less the 4 around it
LAYOUTS = {  # file -> {(element id or None for any, attribute): (old type, old data or None, new type, new data)}
    "res/layout-v1/home_stock.xml": {(0x7F0B5C5A, TEXT_SIZE): (5, None, 5, 24 << 8 | 2), (0x7F0B5C5A, TEXT_STYLE): (0x11, 1, 0x11, 0),
                                     (0x7F0B5C5A, TEXT): (3, None, 1, SHARE)},
    "res/layout/layout05a2.xml": {(None, TINT): (2, ON_ACCENT, 1, NIGHT_TEXT)},
    "res/layout/layout05a3.xml": {(None, TINT): (2, ON_ACCENT, 1, NIGHT_TEXT)},
    "res/layout/layout05a5.xml": {(None, TINT): (2, ON_ACCENT, 1, NIGHT_TEXT), (None, BACKGROUND): (1, 0x7F080B01, 1, ROUND_BUTTON)},
    **dict.fromkeys(("res/layout/layout0774.xml", "res/layout/layout10f8.xml"),
                    {(0x7F0B0FB5, BACKGROUND): (2, None, 1, ROW)}),
    "res/layout/layout0f3b.xml": {(PLAY, TINT): (2, None, 1, ACCENT)},  # voice message: the disc of brand/render.py in white
    # A quoted message is a soft block with the name in white: no bar at its side.
    **dict.fromkeys(("res/layout/layout1433.xml", "res/layout/layout1436.xml"), {(QUOTE_BAR, 0x010100F4): (1, 0x7F070FFB, 5, 1)}),
    "res/drawable/link_preview_background_rounded.xml": {(None, 0x010101A8): QUOTE_CORNERS[None, 0x010101A8]},
    "res/drawable/link_preview_background_wds.xml": {k: v for k, v in QUOTE_CORNERS.items() if k[1] != 0x010101A8}}
# Targets of the 18 cases of A0X_CustomBubble, in units: first/next of a group, incoming/outgoing, plain/pressed.
BUBBLE_CASES = (0x07, 0x0E, 0x0D, 0x15, 0x14, 0x1B, 0x08, 0x07, 0x0E, 0x06, 0x0D, 0x15, 0x14, 0x1B, 0x1A, 0x1A, 0x08, 0x08)
BUBBLE_OLD = "0500000005000000050000001100000011000000110000000b0000000b0000000b000000030000000b00000017000000170000001700000017000000110000000500000005000000"
OTHERS, TF, TOOLS = "Lcom/whatsapp/youbasha/others;", "Lcom/whatsapp/yo/tf;", "Labu9aleh/mas/utils/Tools;"
YO, SETTINGS = "Lcom/whatsapp/yo/yo;", "Lcom/whatsapp/youbasha/ui/YoSettings/"
# The mod's own bubble class gets this name in classes17.dex, so WhatsApp's calls reach ours in brand/src/abu9aleh.
RENAMED = {"Labu9aleh/mas/Bubble/BubbleStyle;": "Labu9aleh/mas/Bubble/BubbleStylf;"}
BRAND_SITES = {  # the same night colours written in code: const vX, #colour
    (OTHERS, "pagerTabBk", "("): [(0x26, "140014100aff", "1400080808ff", WHY_DARK)],
    # Back from the settings went through a new copy of the home screen, which flashed. Now it only closes, unless a change
    # asks for a restart, a lock has to come first or there is no home screen underneath.
    (SETTINGS + "AllSettings;", "onBackPressed", "("): [
        (0x03, "62002f23380007006e10f21500002802" "0000" "63007024" "38000600",
         "63007024" "39000b00" "55206624" "0000" "280a" "62002f23" "38001000" "0e00", WHY_BACK),  # 0x0A ends a try block, 0x0B starts its handler
        (0x14, "5520662438000700", "3800f7ff" "00000000", WHY_BACK)],
    # Which bubble WhatsApp wants: "from me" picks the method, "same writer as above" the flag, and a missing context means
    # pressed. The mod mixed these up, which nobody saw because its default style never came here.
    ("LX/VKe;", "A0X_CustomBubble", "("): [
        (0x00, "71005aa900000a003800040012001100" "542104122b031e0000001200110012007120" "58a901000c00110012107120" "58a901000c001100"
               "1200712059a901000c0011001210712059a901000c0011000000",
         "1200" "54210412" "2b0325000000" "1100"
         "1201" "712058a901000c001100" "1201" "1210" "712058a901000c001100"
         "1201" "712059a901000c001100" "1201" "1210" "712059a901000c001100" + "0000" * 7, WHY_BUBBLE),
        (0x2C, BUBBLE_OLD, "".join(f"{at - 3:02x}000000" for at in BUBBLE_CASES), WHY_BUBBLE)],
    # The outline that cuts a borderless photo or video: a round corner where the tail was.
    ("LX/VKe;", "A0E", "(Ljava/lang/Float;Ljava/lang/Float;Z)"): [
        (0x42, "6e3013ac3a0c", "0000" * 3, WHY_BUBBLE), (0x46, "a6160c03", "a615010e", WHY_BUBBLE),
        (0x48, "1518f0c2", "1518b4c2", WHY_BUBBLE), (0x50, "02130c00", "02130100", WHY_BUBBLE),
        (0x52, "02150300", "02160e00", WHY_BUBBLE), (0x5B, "6e3013ac1a05", "0000" * 3, WHY_BUBBLE)],
    # A quote cuts its own corners. WhatsApp also laid a square frame with a hole over it, whose four ends stuck out.
    ("LX/60o;", "A00", "("): [(0xDD, "6209a11d", "6209a21d", WHY_BUBBLE)],  # rounded type FULL -> NONE: no frame
    # Every time a chat row is filled its least height went back to 76dp, so each row was measured twice.
    ("LX/1s8;", "A0c", "("): [(0x6FB, "14010e05077f", "14014001077f", WHY_STRIPS)],  # dimen050e, 76dp -> dimen0140, 60dp
    (TOOLS, "getIncomingColor", "("): [(0x8, "1401332c20ff", "1401141414ff", WHY_DARK)],
    (TOOLS, "getOutgoingColor", "("): [(0x8, "14014b5c00ff", "14012b2b2bff", WHY_DARK)],
    ("Labu9aleh/clebersonjr/settings/ClebersonjrFancyActivity$ListviewAdapter;", "getView", "("): [
        (0x91, "1404251e0fff", "1404080808ff", WHY_DARK)],
    ("Labu9aleh/clebersonjr/settings/ClebersonjrFancyActivity;", "_setTheme", "("): [
        (0x7, "1403251e0fff", "1403080808ff", WHY_DARK),
        (0x21, "1a010e02", '1a01{idx:"#080808"}', WHY_DARK), (0x45, "1a01bd01", '1a01{idx:"#202020"}', WHY_DARK)],
    # The mod repaints the send button on every chat: its colour is set here, its shape is the redrawn circle_entry.xml.
    ("Lcom/whatsapp/yo/ColorStore;", "UiNew", "("): [
        (0x00, "1a00b90171103b2d00000a000f00", "1400f4f4f4ff0f00000000000000", WHY_DARK)],
    (OTHERS, "MainBKConvoV2", "("): [
        (0x08, "1a010d02", '1a01{idx:"#080808"}', WHY_DARK)],
    (OTHERS, "pagerWANavBk", "("): [
        (0x16, "1a00ba01", '1a00{idx:"#080808"}', WHY_DARK)],
    (OTHERS, "getBadgeText", "("): [
        (0x0A, "1a00ba01", '1a00{idx:"#080808"}', WHY_DARK)],
    (OTHERS, "getHomeCounterTextColor", "("): [
        (0x0A, "1a00ba01", '1a00{idx:"#080808"}', WHY_DARK)],
    (OTHERS, "setContainerBackgroundLogic", "("): [
        (0x3C, "1a003254", '1a00{idx:"circle_entry"}', WHY_DARK)],
    (TOOLS, "fixEdgeToEdge", "("): [
        (0x16, "1a01b101", '1a01{idx:"#080808"}', WHY_DARK)],
    (SETTINGS + "BaseSettingsActivity;", "configToolbar", "("): [
        (0x06, "1a01b101", '1a01{idx:"#080808"}', WHY_DARK)],
    (SETTINGS + "BaseSettingsActivity;", "onCreate", "("): [
        (0x0B, "1a01b101", '1a01{idx:"#080808"}', WHY_DARK)],
    (SETTINGS + "BasePreferenceActivity;", "onCreate", "("): [
        (0x0F, "1a01b101", '1a01{idx:"#080808"}', WHY_DARK)],
    (SETTINGS + "BasePreferenceActivity;", "onCreatePrivate", "("): [
        (0x0F, "1a01b101", '1a01{idx:"#080808"}', WHY_DARK)],
    (SETTINGS + "IconChoose;", "highlightSelectedIcon", "("): [
        (0x34, "1a02b501", '1a02{idx:"#1Affffff"}', WHY_DARK),
        (0x44, "1a03ea01", '1a03{idx:"#ffffffff"}', WHY_DARK)],
    (SETTINGS + "NIconListener;", "onCheckedChanged", "("): [
        (0x28, "1a04b501", '1a04{idx:"#1Affffff"}', WHY_DARK),
        (0x37, "1a05ea01", '1a05{idx:"#ffffffff"}', WHY_DARK)],
    (SETTINGS + "UniversalStyle;", "highlightSelectedIcon", "("): [
        (0x31, "1a02b501", '1a02{idx:"#1Affffff"}', WHY_DARK),
        (0x41, "1a03ea01", '1a03{idx:"#ffffffff"}', WHY_DARK)],
    (SETTINGS + "UniversalStyle;", "highlightSelectedNIcon", "("): [
        (0x51, "1a03b501", '1a03{idx:"#1Affffff"}', WHY_DARK),
        (0x60, "1a04ea01", '1a04{idx:"#ffffffff"}', WHY_DARK)],
    # "Default" now means the two fonts of the theme (assets/fonts/Default*.ttf). Contact names and the home title take the
    # semibold, all other text the regular. The font classes are private to this package, so the code sits in yo.addFMAnnHeader,
    # the banner for the modder's news, which nothing calls. "0" still means the system font.
    (TF, "myFace", "("): [
        (0x02, "1a01130d6e20da5e10000a00390017006200e5221a01c4056e20da5e10000a0038000300280b6200fa227110325500000c006e20154002000000",
         "1a01c4056e20da5e10000a0039001700" "7110{" + YO + "->addFMAnnHeader(Landroid/view/View;)V}0200" + "0000" * 18, WHY_FONT)],
    (TF, "myEditTextFace", "("): [(0x00, "6200e5221a01130d6e20da5e10000a0039001f00", "0000" * 10, WHY_FONT)],
    (YO, "addFMAnnHeader", "("): [
        (0x00, "380ca3007100f05500000a0038009d006e10d23a0c000c007110313a00000c001a016c471a02395871204b5621000a0112026e30"
         "343a10020c001a0107411a023d5371204b562100",
         "380c2400"  # no view: go on to the code of feature_edits.py
         "6e10{Landroid/view/View;->getId()I}0c000a00"
         "140149110b7f32100f00" "140165100b7f32100a00" "14015a5c0b7f32100500"  # row name, chat header, home title
         "6200fa222803" "6200fb22" "711032550000" "0c00" "1f0c4609" "6e2015400c00" "0e00", WHY_FONT)],
}


def u16(d, o):
    return struct.unpack_from("<H", d, o)[0]


def u32(d, o):
    return struct.unpack_from("<I", d, o)[0]


def length(n):
    return bytes([n >> 8 | 0x80, n & 0xFF]) if n > 0x7F else bytes([n])


def plain(text):
    """The pool stores emojis as surrogate pairs, which JSON files in UTF-8 cannot hold."""
    return text.encode("utf-16-le", "surrogatepass").decode("utf-16-le")


def values(d):
    """Yield (resource id, offset of its Res_value, night) for every plain value and every item of a style or array."""
    o = u16(d, 2)
    while o < len(d):
        kind, header, size = struct.unpack_from("<HHI", d, o)
        if kind == 0x0200:
            package, p = u32(d, o + 8), o + header
            while p < o + size:
                chunk, head, total = struct.unpack_from("<HHI", d, p)
                if chunk == 0x0201:
                    type_id, flags, count, start = d[p + 8], d[p + 9], u32(d, p + 12), u32(d, p + 16)
                    assert flags & ~1 == 0, f"unsupported type flags {flags}"
                    night = d[p + 20 + 29] & 0x30 == 0x20
                    for i in range(count):
                        if flags & 1:
                            index, at = u16(d, p + head + 4 * i), 4 * u16(d, p + head + 4 * i + 2)
                        else:
                            index, at = i, u32(d, p + head + 4 * i)
                        if at == 0xFFFFFFFF:
                            continue
                        entry, res = p + start + at, package << 24 | type_id << 16 | index
                        bits = u16(d, entry + 2)
                        assert not bits & 8, "compact entries are not supported"
                        if bits & 1:
                            first = entry + u16(d, entry)
                            for k in range(u32(d, entry + 12)):
                                yield res, first + 12 * k + 4, night
                        else:
                            yield res, entry + u16(d, entry), night
                p += total
        o += size


def colour_names(d):
    """Return {resource id: name} of the colour resources."""
    o, out = u16(d, 2), {}
    while o < len(d):
        kind, header, size = struct.unpack_from("<HHI", d, o)
        if kind == 0x0200:
            package, types, keys, p = u32(d, o + 8), o + u32(d, o + 268), o + u32(d, o + 276), o + header

            def text(pool, i):
                q = pool + u32(d, pool + 20) + u32(d, pool + u16(d, pool + 2) + 4 * i)
                if u32(d, pool + 16) & 0x100:
                    q += 2 if d[q] & 0x80 else 1
                    q, n = (q + 2, (d[q] & 0x7F) << 8 | d[q + 1]) if d[q] & 0x80 else (q + 1, d[q])
                    return d[q:q + n].decode("utf-8", "replace")
                return d[q + 2:q + 2 + 2 * u16(d, q)].decode("utf-16-le")

            colour = next(i for i in range(u32(d, types + 8)) if text(types, i) == "color") + 1
            while p < o + size:
                chunk, head, total = struct.unpack_from("<HHI", d, p)
                if chunk == 0x0201 and d[p + 8] == colour:
                    for i in range(u32(d, p + 12)):
                        if d[p + 9] & 1:
                            index, at = u16(d, p + head + 4 * i), 4 * u16(d, p + head + 4 * i + 2)
                        else:
                            index, at = i, u32(d, p + head + 4 * i)
                        if at != 0xFFFFFFFF:
                            res = package << 24 | colour << 16 | index
                            out[res] = out.get(res) or text(keys, u32(d, p + u32(d, p + 16) + at + 4))
                p += total
        o += size
    return out


def linear(c):
    return [v / 12.92 if v <= 0.04045 else ((v + 0.055) / 1.055) ** 2.4 for v in ((c >> k & 0xFF) / 255 for k in (16, 8, 0))]


def luminance(c):
    return sum(k * v for k, v in zip((0.2126, 0.7152, 0.0722), linear(c)))


def neutral(c):
    """Grey at the luminance of c."""
    scale, out = min(1, luminance(c) / luminance(WHITE)), 0
    for v in linear(WHITE):
        v *= scale
        out = out << 8 | round(255 * (v * 12.92 if v <= 0.0031308 else 1.055 * v ** (1 / 2.4) - 0.055))
    return out


def attributes(d):
    """Yield (element id, attribute id, offset of its Res_value) for every attribute of a binary XML file."""
    o, resources = 8, []
    while o < len(d):
        kind, header, size = struct.unpack_from("<HHI", d, o)
        if kind == 0x0180:
            resources = [u32(d, p) for p in range(o + header, o + size, 4)]
        elif kind == 0x0102:
            ext = o + header
            first, step, count = ext + u16(d, ext + 8), u16(d, ext + 10), u16(d, ext + 12)
            rows = [(resources[u32(d, a + 4)] if u32(d, a + 4) < len(resources) else 0, a + 12)
                    for a in range(first, first + step * count, step)]
            owner = next((u32(d, at + 4) for key, at in rows if key == 0x010100D0), 0)
            for key, at in rows:
                yield owner, key, at
        o += size


def brand_layout(name, original, changes):
    d, left = bytearray(original), dict(LAYOUTS[name])
    for owner, key, at in attributes(original):
        for rule in ((owner, key), (None, key)):
            if rule not in LAYOUTS[name]:
                continue
            kind, data, new_kind, new = LAYOUTS[name][rule]
            if d[at + 3] != kind or data is not None and u32(d, at + 4) != data:
                continue
            changes.append({"file": name, "target": f"{owner:#x} attribute {key:#x}", "old": f"{u32(d, at + 4):#x}",
                            "new": f"{new:#x}", "reason": WHY_DARK})
            struct.pack_into("<I", d, at, u32(d, at) & 0xFFFFFF | new_kind << 24)
            struct.pack_into("<I", d, at + 4, new)
            left.pop(rule, None)
    assert not left, f"{name}: not found: {left}"
    return bytes(d)


def add_view(name, original, changes):
    """Add one empty view of our own to a layout. The inflater creates it from its class name."""
    view, parent = VIEWS[name]
    d, pool, chunks, o, depth, inside, line, place = original, 8, [], 8, 0, None, 0, 0
    size, count, styles, flags, start = (u32(d, pool + at) for at in (4, 8, 12, 16, 20))
    assert flags & 0x100 and not styles, f"{name}: unexpected string pool"
    text = view.encode()
    body = d[pool + start:pool + size] + bytes((len(text), len(text))) + text + b"\0"
    body += bytes(-len(body) % 4)
    offsets = d[pool + 28:pool + 28 + 4 * count] + struct.pack("<I", size - start)
    chunks.append(struct.pack("<HHIIIIII", 1, 28, 28 + len(offsets) + len(body), count + 1, 0, flags & ~1, 28 + len(offsets), 0)
                  + offsets + body)
    o += size
    while o < len(d):
        kind, header, size = struct.unpack_from("<HHI", d, o)
        depth += kind == 0x0102
        place += kind == 0x0102
        if kind == 0x0180:
            resources = [u32(d, p) for p in range(o + header, o + size, 4)]
        elif kind == 0x0102 and inside is None:
            ext, line = o + header, u32(d, o + 8)
            rows = {resources[u32(d, a + 4)]: a for a in range(ext + 20, ext + 20 + 20 * u16(d, ext + 12), 20)
                    if u32(d, a + 4) < len(resources)}
            if place == parent or 0x010100D0 in rows and u32(d, rows[0x010100D0] + 16) == parent:
                inside, space = depth, u32(d, rows[0x010100F4])
        elif kind == 0x0103 and depth == inside:  # before the end tag of the parent
            tag = struct.pack("<II", 0xFFFFFFFF, count)
            sides = b"".join(struct.pack("<IIIHBBI", space, resources.index(key), 0xFFFFFFFF, 8, 0, 5, 1)  # 0dp
                             for key in (0x010100F4, 0x010100F5))
            chunks.append(struct.pack("<HHIII", 0x0102, 16, 36 + len(sides), line, 0xFFFFFFFF) + tag
                          + struct.pack("<HHHHHH", 20, 20, 2, 0, 0, 0) + sides)
            chunks.append(struct.pack("<HHIII", 0x0103, 16, 24, line, 0xFFFFFFFF) + tag)
            inside = -1
        depth -= kind == 0x0103
        chunks.append(d[o:o + size])
        o += size
    assert inside == -1, f"{name}: parent not found"
    changes.append({"file": name, "target": f"{parent:#x}", "old": "", "new": view, "reason": WHY_STRIPS})
    out = b"".join(chunks)
    return struct.pack("<HHI", 3, 8, 8 + len(out)) + out


def brand_drawable(name, original, changes):
    """Greens written inside a drawable. Real logos keep theirs."""
    if LOGOS.search(name):
        return original
    d, count = bytearray(original), 0
    for _, _, at in attributes(original):
        data = u32(d, at + 4)
        if 0x1C <= d[at + 3] <= 0x1F and data & 0xFFFFFF in DRAWN:
            struct.pack_into("<I", d, at + 4, data & 0xFF000000 | neutral(data & 0xFFFFFF))
            count += 1
    if count:
        changes.append({"file": name, "target": "green fills", "count": count, "reason": WHY_DARK})
    return bytes(d)


def brand_resources(original, changes, retext):
    """Rename the app and paint the night palette. Only texts that get longer make the file grow."""
    d, pool = bytearray(original), 12
    count, styles, flags, start = (u32(d, pool + 8 + 4 * i) for i in range(4))
    assert flags & 0x100, "string pool is not UTF-8"
    strings, header = pool + start, u16(d, pool + 2)

    def locate(i):
        first = o = strings + u32(d, pool + header + 4 * i)
        o += 2 if d[o] & 0x80 else 1
        size = d[o]
        o += 1
        if size & 0x80:
            size, o = (size & 0x7F) << 8 | d[o], o + 1
        return first, o, size

    users, launcher, painted = {}, [], set()
    has_night = {res for res, _, night in values(d) if night}
    names = colour_names(d)
    assert set(NAMED) | set(NAMED_NIGHT) <= set(names.values()), "colour name not found"

    def paint(res, at, night):
        """New (type, data) of one value, or None."""
        kind, data, name = d[at + 3], u32(d, at + 4), names.get(res)
        colour = 0x1C <= kind <= 0x1F
        if name in NAMED:
            return 0x1C, 0xFF000000 | NAMED[name]
        if night and name in NAMED_NIGHT:
            return 0x1C, 0xFF000000 | NAMED_NIGHT[name]
        if night and res in ROLES:
            return 0x1C, 0xFF000000 | ROLES[res]
        if res == READ_STYLE:
            return 1, READ_TICK
        if night and res == DOODLE:
            return 0x1C, 0
        if kind == 1 and res == BUTTON_STYLE and data == INPUT_CIRCLE:
            return 1, ROUND_BUTTON
        if colour and data & 0xFFFFFF in SURFACES:
            return kind, data & 0xFF000000 | SURFACES[data & 0xFFFFFF]
        if colour and data & 0xFFFFFF in TINTED and (night or res not in has_night) \
                and not KEEP_HUE.search(name or ""):
            return kind, data & 0xFF000000 | neutral(data & 0xFFFFFF)
        return (5, SIZES[res] << 8 | 1) if res in SIZES else None

    for res, at, night in values(d):
        kind, data = d[at + 3], u32(d, at + 4)
        if kind == 3:
            users.setdefault(data, set()).add(res)
            if res == LAUNCHER:
                launcher.append(at)
            elif res == SHARE:
                share = data
        new = paint(res, at, night)
        if new and new != (kind, data):
            d[at + 3] = new[0]
            struct.pack_into("<I", d, at + 4, new[1])
            painted.add(names.get(res, res) if names.get(res) in {**NAMED, **NAMED_NIGHT} else res)
            changes.append({"file": "resources.arsc", "target": f"{res:#x}", "offset": at + 4, "old": f"{kind:#x}:{data:08x}",
                            "new": f"{new[0]:#x}:{new[1]:08x}", "reason": WHY_DARK})
    missing = {*NAMED, *NAMED_NIGHT, *ROLES, READ_STYLE, DOODLE, BUTTON_STYLE, *SIZES} - painted
    assert launcher and not missing, f"not painted: {missing}"
    size_at, style_at = pool + 4, pool + 24
    end = pool + (u32(d, style_at) if styles else u32(d, size_at))  # end of the text area
    renamed, moved = 0, bytearray()
    for i, owners in sorted(users.items()):
        first, o, size = locate(i)
        text = d[o:o + size].decode("utf-8", "surrogatepass")
        new = retext(owners, text)
        if new is None:
            if not OLD_NAME.search(text) or owners & set(KEEP):
                continue
            new = VERSION if owners == {YOWAV} else OLD_NAME.sub(NAME, text)
        assert i >= styles, f"styled text: {text}"
        body = new.encode("utf-8", "surrogatepass")
        packed = length(len(new.encode("utf-16-le", "surrogatepass")) // 2) + length(len(body)) + body
        room = o + size - first
        if len(packed) <= room:
            d[first:first + room] = packed + bytes(room - len(packed))
        else:  # "GBWA" is shorter than the new name: the text moves to the end of the pool
            struct.pack_into("<I", d, pool + header + 4 * i, end - strings + len(moved))
            moved += packed + b"\0"
        renamed += 1
        changes.append({"file": "resources.arsc", "target": f"string {i}", "old": plain(text), "new": plain(new),
                        "reason": WHY_NAME})
    # "WhatsApp" is shared by 13 entries, so the title of the home screen points to another text instead.
    for at in launcher:
        struct.pack_into("<I", d, at + 4, share)
        changes.append({"file": "resources.arsc", "target": f"{LAUNCHER:#x}", "old": "WhatsApp", "new": NAME, "reason": WHY_NAME})
    assert renamed, "old name not found"
    moved += bytes(-len(moved) % 4)
    for at in (4, size_at) + ((style_at,) if styles else ()):
        struct.pack_into("<I", d, at, u32(d, at) + len(moved))
    return bytes(d[:end] + moved + d[end:])


def brand_manifest(original, changes):
    """The screens' labels share one UTF-16 string."""
    old, new = (struct.pack("<H", len(s)) + s.encode("utf-16-le") + b"\0\0" for s in ("GBWhatsApp", NAME))
    assert original.count(old) == 1, "label not found in the manifest"
    changes.append({"file": "AndroidManifest.xml", "target": "label of the screens", "old": "GBWhatsApp", "new": NAME,
                    "reason": WHY_NAME})
    return original.replace(old, new + bytes(len(old) - len(new)))
