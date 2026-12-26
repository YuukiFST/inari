"""Privacy options on from the start, one switch for every notification, and no theme tools of the mod.

Same format as SITES in clean_apk.py. These edits run after the ones in ui_edits.py and brand_edits.py.
"""
import re
import struct

from brand_edits import attributes, u16, u32

DEFAULTS = "privacy options of the mod turned on once"
QUIET = "one switch turns off every message and call notification"
NO_META = "Meta AI stays out of the app until its option is turned on"
IDLE = "work repeated for nothing: a database never used, a rule list that is empty, a statistic ten times a second"
THEMES = "theme tools of the mod removed: Inari has its own theme"
YO, HOME, SHP = "Lcom/whatsapp/yo/yo;", "Lcom/whatsapp/yo/HomeUI;", "Lcom/whatsapp/yo/shp;"
SWITCH = "cancelNotification"  # key of the switch in the private settings file: a text classes17.dex already has
META = "MetaAI"  # key of the option the mod already had, in the general settings file
DONE = "INSTALLATION_ID"  # marks that the options were turned on, so a later choice of the user stays
PRIVACY = ("yoHideSeen", "yoHideReadC", "yoHideReadG", "yoHideReadB", "yoBlueOnReply",
           "yoHideReceiptC", "yoHideReceiptG", "yoHideReceiptB", "yoHideComposeC", "yoHideComposeG",
           "yoHidePlayV3C", "yoHidePlayV3G", "yoHidePlayB", "anti_vw_once", "yoAntiRevoke", "yoAntiRevokeStatus",
           "yoHideStatViewV2")
READ = "7110{" + SHP + "->getBooleanPriv(Ljava/lang/String;)}"
WRITE = "7120{" + SHP + "->setBooleanPriv(Ljava/lang/String;Z)}1000"
PROBE = "7110{" + YO + "->getNIcon(I)I}"  # the only method of the mod that every notification DEX already refers to
EDITOR = "Landroid/content/SharedPreferences$Editor;"
REMOVE = "7220{" + EDITOR + "->remove(Ljava/lang/String;)}1300"
FEATURE_SITES = {
    # X.Ldd looks ten times a second, while the home screen is open, at which banners and channel rows are on it, for WhatsApp's
    # own statistics. Once a second is enough.
    ("LX/Ldd;", "run", "("): [(0xC7D, "16016400", "1601e803", IDLE)],
    # Every text message opened AutoMessage.db to look for an automatic reply. The same tests as before, and now one more:
    # whether there is any (Neomorp.isNeomorph, in brand/src).
    ("Lcom/whatsapp/yo/f2;", "autoReplyHandler", "("): [
        (0x04, "54a01800550025006e1044000a000c0b39003801390b04002900340154a01800540023007110f90e00000c0c711066560c000a001a01e606"
               "6e20d75e1c000a011a02e4066e20d75e2c000a02b6213900040038011701",
         "54a01800550125006e1044000a000c0b39013801380b3601540023007110f90e00000c0c711066560c000a001a01e6066e20d75e1c000a01"
         "1a02e4066e20d75e2c000a02b621b60171000d0b00000a02b52138011701", IDLE)],
    # What the Updates page shows (X.GDp). Its suggested channels stay empty, which the page knows as "nothing to suggest": no
    # section, and no refilling of the list for it at every change of tab.
    ("LX/GDp;", "<init>", "("): [(0x0D, "5b176072", "00" * 4, "suggested channels on the Updates page")],
    # Before the "blue ticks after reply" test that follows in the same method.
    (YO, "yo", "("): [
        # A database that no code reads: only two methods without callers use it.
        (0xBC, "71003f5600000c007110825200000c0069004723", "00" * 20, IDLE),
        (0x66, "0000" * 7, "1200" "7110{" + YO + "->addFMAnnHeader(Landroid/view/View;)V}0000" + "0000" * 3, DEFAULTS)],
    # addFMAnnHeader(null) lands here (see brand_edits.py) and does its work once: the mark is written first.
    (YO, "addFMAnnHeader", "("): [
        (0x24, "0a016e20c53a10000c011f012f0c1a03cd4271204b5623000a026e20c53a20000c021f0246091a03355812047120415543000a037110595303"
               "000b0512131607000031090507380904001215280212051a0635587120415546000a0622094b0e7010135f09001a0ad43b6e201e5fa9006e"
               "20195f69006e10285f09000c067110c50006000c061a09a4376e201e5f96006e10285f06000c067130435576080b06b7356e302452510371"
               "20413976000c037110065f03000c036e200c4032002203600c704043536327170860ea0000",
         '1a00{idx:"' + DONE + '"}' + READ + "0000" "0a02" "38020300" "0e00" "1211" + WRITE
         + "".join('1a00{idx:"%s"}' % key + WRITE for key in PRIVACY) + "7100{" + YO + "->E()Z}0000" "0e00" "0000", DEFAULTS)],
    # Colours saved by an old theme would cover the new one, and their pickers are gone. A saved colour is the only integer
    # above 0xFFFF in this file; "_Gactive" marks a gradient. Only the unused news banner called this method.
    (YO, "E", "()"): [
        (0x00, "6000ef211a00355812017120415510000a007110595300000b0216040000310002043800040012102802120038001f0071002a5f00000b02"
               "1a0035587120415510000a007110595300000b06bc626200e8266e30f96120030b0216061700310002063d0004001210280212001a023558"
               "7120415512000a0222034b0e7010135f03001a06d43b6e201e5f63006e20195f23006e10285f03000c027110c50002000c021a03a4376e20"
               "1e5f32006e10285f02000c027130435542050b023106020438060400121228021202380205003900030012110f01",
         "6203e822" '1a01{idx:"home_imgBK"}' + REMOVE + '1a01{idx:"convo_imgBK"}' + REMOVE
         + '1a01{idx:"' + META + '"}' + REMOVE +
         "6200e722" "7210{Landroid/content/SharedPreferences;->getAll()}0000" "0c00"
         "7210{Ljava/util/Map;->entrySet()}0000" "0c00" "7210{Ljava/util/Set;->iterator()}0000" "0c00"
         "7210{Ljava/util/Iterator;->hasNext()}0000" "0a01" "38012e00"
         "7210{Ljava/util/Iterator;->next()}0000" "0c01" "1f01df0e"
         "7210{Ljava/util/Map$Entry;->getValue()}0100" "0c02" "7210{Ljava/util/Map$Entry;->getKey()}0100" "0c01" "1f01490e"
         '1a03{idx:"_Gactive"}' "6e20{Ljava/lang/String;->endsWith(Ljava/lang/String;)}3100" "0a03" "39031000"
         "20232d0e" "3803e0ff" "1f022d0e" "6e10{Ljava/lang/Integer;->intValue()}0200" "0a02" "e1020210" "3802d6ff"
         "6203e822" + REMOVE + "28cf" "6200e822" "7210{" + EDITOR + "->commit()}0000" "1200" "0f00" + "0000" * 18 + "0f00",
         THEMES)],
    # getNIcon(0) answers whether the switch is on and getNIcon(1) whether Meta AI is; every other caller passes the id
    # of an icon. The chosen icon is read from one of the two files the picker writes.
    (YO, "getNIcon", "(I)"): [
        (0x06, "1a034d787120475512000c0471204a5542000c0422054b0e7020155f35006e201e5f45006e10285f05000c0371204b5603000a033c030c00"
               "7120595512001a014e7871204b5601000a0628020136",
         "e1030610" "39031200" "39060900" '1a04{idx:"' + SWITCH + '"}' + READ + "0400" "0a06" "0f06"
         '1a04{idx:"' + META + '"}' "7110{" + SHP + "->getBoolean(Ljava/lang/String;)}0400" "0a06" "0f06"
         "712047551200" "0c04" "1a034d78" "6e20{Ljava/lang/String;->concat(Ljava/lang/String;)}4300" "0c03"
         "71204b560300" "0a03" "3d030500" "0136" "00000000", QUIET)],
    # The test every Meta AI entry point shares: button, search, menus, contacts, links. The code it replaces does nothing.
    ("LX/11a;", "A03", "()"): [
        (0x00, "544035437210ba0000000c007110650000001f00ad106e10305f0000",
         "1210" + PROBE + "0000" "0a00" "39000400" "1200" "0f00" + "0000" * 5, NO_META)],
    # Every notification goes through this method; "false" is its own answer for one that was not posted. Was a debug log.
    ("LX/15I;", "A03", "(Landroid/app/Notification;"): [
        (0x1F, "54c41e461301f1066e20ef0614000a0138012600710009060000" "0a0138013c006e10a4a90a000c071b0175120100220456447020b3d81400"
               "6e20b9d8e4001a0144046e20bed814006e20bed874006e1050d804000c017110bdcf0100",
         "1201" + PROBE + "0100" "0a01" "3d010300" "0f03" + "0000" * 38, QUIET)],
    # An incoming call is dropped as "Who can call me?" does it: nothing rings here, and nothing is refused, so the
    # official app keeps ringing. Was a timing marker.
    ("LX/E1K;", "A04", "("): [
        (0x26B, "7701771527000c076203ee046e308d0b3701", "1203" + PROBE + "0300" "0a03" "3d030300" "0e00" "0000", QUIET)],
    (HOME, "showNightMode", "()"): [(0x00, "1a0075781211712037551000", "12000f00" + "0000" * 4, THEMES)],
    (HOME, "setHoMenu", "("): [(0x201, "71108d510b00", "00" * 6, THEMES)],
}
# Settings screens: colour pickers go everywhere, and a heading goes with the last row under it.
PICKERS = re.compile(r"ColorPref|ColorCheckPreference|ColorPickerPreference|BackgroundPickerPreference")
THEME_KEYS = {"mas_addColorAction", "yo_want_nightmode"}  # icons of the home bar
THEME_ROWS = {  # layout -> rows that open a screen with nothing left but colours
    "res/layout-v1/yo_settings.xml": {0x7F0B5B0D: "modThemes", 0x7F0B5B5F: "wdg_mod"},
    "res/layout-v1/yo_settings_universal.xml": {0x7F0B5B62: "yoColors"},
    "res/layout-v1/yo_settings_convo.xml": {0x7F0B2BBA: "more"}}
FAB_SCREEN = "res/xml/yo_home_fab.xml"  # holds the Meta AI option
PRIVACY_SCREEN, OLD_KEY = "res/xml/yo_privacy.xml", "Saleh_HideCUpdates"  # row for an update menu that no longer exists
ROW_TITLE = (0x7F1271BC, 0x7F1268AC)  # "Hide the update option" -> "Hide Notifications", already translated by the mod
SWITCH_TEXT, UNIVERSAL_TEXT = 0x7F1271BD, 0x7F127048
META_TITLE, META_TEXT = 0x7F12726F, 0x7F127270
META_TITLES = {"Show icon Meta AI": "Show Meta AI", "Mostrar ícone Meta AI": "Mostrar a Meta AI"}
META_TEXTS = ("Off by default. Shows Meta AI on the home screen, in search and in the menus.",
              "Desligada por padrão. Mostra a Meta AI na tela inicial, na busca e nos menus.")
SWITCH_TEXTS = ("No message or call notifies you here. Useful next to the official WhatsApp.",
                "Nenhuma mensagem ou chamada avisa neste app. Útil junto com o WhatsApp oficial.")


def feature_text(owners, text):
    """New text of a string that only these rows use, or None."""
    if owners == {SWITCH_TEXT}:
        return SWITCH_TEXTS["tela inicial" in text]
    if owners == {META_TEXT}:
        return META_TEXTS["tela inicial" in text]
    if owners == {META_TITLE}:
        return META_TITLES.get(text)
    if owners == {UNIVERSAL_TEXT}:  # "Colors • Icons and Fonts • ..."
        assert "•" in text, text
        return text.split("•", 1)[1].strip()
    return None


def strings(d):
    """Texts of the pool of a binary XML file."""
    assert u32(d, 24) & 0x100, "string pool is not UTF-8"
    out, base = [], 8 + u32(d, 28)
    for i in range(u32(d, 16)):
        o = base + u32(d, 8 + u16(d, 10) + 4 * i)
        o += 2 if d[o] & 0x80 else 1
        size, o = (((d[o] & 0x7F) << 8 | d[o + 1]), o + 2) if d[o] & 0x80 else (d[o], o + 1)
        out.append(d[o:o + size].decode("utf-8", "replace"))
    return out


def feature_screen(name, original, changes):
    """Take the theme rows out of a settings screen and turn the dead update row into the switch."""
    d = original
    if name == PRIVACY_SCREEN:
        for old, new in ((OLD_KEY.encode(), SWITCH.encode()), tuple(struct.pack("<I", i) for i in ROW_TITLE)):
            assert len(old) == len(new) and d.count(old) == 1, f"{name}: {old!r}"
            d = d.replace(old, new)
        changes.append({"file": name, "target": OLD_KEY, "old": "hide the update option", "new": SWITCH, "reason": QUIET})
    if name == FAB_SCREEN:
        owner = next(i for i, text in enumerate(strings(d)) if text == META)
        body, seen = bytearray(d), False
        for _, key, at in attributes(d):
            seen = u32(d, at + 4) == owner if key == 0x010101E8 else seen
            if key == 0x010101ED and seen:  # defaultValue follows key in the same element
                assert d[at + 3] == 0x12 and u32(d, at + 4) == 0xFFFFFFFF, "default is not true"
                struct.pack_into("<I", body, at + 4, 0)
                seen = False
        assert bytes(body) != d, f"{name}: default not found"
        d = bytes(body)
        changes.append({"file": name, "target": META, "old": "defaultValue=true", "new": "defaultValue=false", "reason": NO_META})
    texts, parts, o = strings(d) if b"PreferenceScreen" in d else [], [], 8
    while texts and o < len(d):  # [kind, chunk, tag, removed]
        kind, header, size = struct.unpack_from("<HHI", d, o)
        tag, drop = texts[u32(d, o + header + 4)] if kind in (0x0102, 0x0103) else "", False
        if kind == 0x0102:
            ext = o + header
            first, step = ext + u16(d, ext + 8), u16(d, ext + 10)
            held = {u32(d, a + 8) for a in range(first, first + step * u16(d, ext + 12), step)} - {0xFFFFFFFF}
            drop = bool(PICKERS.fullmatch(tag.split(".")[-1]) or THEME_KEYS & {texts[i] for i in held})
        parts.append([kind, d[o:o + size], tag, drop])
        o += size
    if not any(p[3] for p in parts):
        return d
    rows = [i for i, p in enumerate(parts) if p[0] in (0x0102, 0x0103)]
    for n, i in enumerate(rows):  # a removed row has no children: its end tag follows
        if parts[i][3] and parts[i][0] == 0x0102:
            assert parts[rows[n + 1]][0] == 0x0103 and parts[rows[n + 1]][2] == parts[i][2], f"{name}: {parts[i][2]} has children"
            parts[rows[n + 1]][3] = True
    count = sum(p[3] for p in parts) // 2
    left = [i for i in rows if not parts[i][3]]
    for n, i in enumerate(left):
        if parts[i][2] == "PreferenceCategory" and parts[i][0] == 0x0102:
            after = left[n + 1:n + 3]
            nested = parts[after[0]][0] == 0x0103 and rows[rows.index(i) + 1] != after[0]
            flat = parts[after[0]][0] == 0x0103 and rows[rows.index(after[0]) + 1] != after[1] \
                and (parts[after[1]][0] == 0x0103 or parts[after[1]][2] == "PreferenceCategory")
            if nested or flat:
                parts[i][3] = parts[after[0]][3] = True
    out = bytearray(d[:8] + b"".join(p[1] for p in parts if not p[3]))
    struct.pack_into("<I", out, 4, len(out))
    changes.append({"file": name, "target": "colour pickers and theme options", "count": count, "reason": THEMES})
    return bytes(out)
