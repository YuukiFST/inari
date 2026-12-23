"""Build an unsigned, cleaned APK by neutralising specific methods, dead URLs and exported flags.

Usage: python -I clean_apk.py <original.apk> <unsigned-out.apk> <changes.json> [profile-dir]
profile-dir holds the regenerated baseline.prof and baseline.profm (see build_profile.py).
Every edit keeps its original byte length, and the script stops if any target is missing.
"""
import hashlib
import json
import re
import struct
import sys
import zipfile
import zlib

source, target, log_path = sys.argv[1:4]
profile_dir = sys.argv[4] if len(sys.argv) > 4 else None
VOID = bytes.fromhex("0e00")              # return-void
NULL = bytes.fromhex("12001100")          # const/4 v0, 0 ; return-object v0
L = "Lcom/mod/libs/"
# Width in code units of the opcodes that start the patched methods (Dalvik bytecode spec).
WIDTH = {0x12: 1, 0x0E: 1, 0x1A: 2, 0x1C: 2, 0x1F: 2, 0x22: 2, 0x13: 2, 0x6E: 3, 0x6F: 3, 0x70: 3, 0x71: 3, 0x72: 3,
         **{op: 2 for op in range(0x52, 0x6E)}}
METHODS = {  # (class, method, descriptor prefix) -> (replacement, reason)
    (L + "TTR;", "FreeMem", "(Landroid/content/Context;)V"): (VOID, "hidden ad/traffic WebViews"),
    (L + "TTR;", "ClearCache", "(Landroid/content/Context;)V"): (VOID, "hidden ad/traffic WebViews"),
    (L + "TTR$x;", "InitAdInter", "()V"): (VOID, "hidden ad/traffic WebViews"),
    (L + "TAd;", "InitAds", "()V"): (VOID, "hidden ad/traffic WebViews"),
    ("Lcom/whatsapp/yo/FMBackupReceiver;", "onReceive", ""): (VOID, "automatic unencrypted backup"),
    ("Lcom/whatsapp/yo/FMBackupReceiver;", "a", "(Landroid/content/Context;)V"): (VOID, "automatic unencrypted backup"),
    (L + "TTR;", "SendSMS", ""): (VOID, "unused SMS capability"),
    (L + "TTR;", "InstallApkRooted", ""): (VOID, "unused root install capability"),
    ("Lcom/whatsapp/yo/j1;", "doInBackground", "([Ljava/lang/Object;)"): (NULL, "remote update link and forced restart"),
    ("Lcom/whatsapp/yo/c0;", "doInBackground", "([Ljava/lang/Object;)"): (NULL, "remote announcements"),
    ("Lcom/whatsapp/youbasha/task/devMsg;", "doInBackground", "([Ljava/lang/Void;)"): (NULL, "remote developer messages"),
    ("Labu9aleh/mas/updater/UpdateHandler;", "A01", "()"): (NULL, "remote update banner"),
    ("Labu9aleh/mas/updater/dialogs/ChannelAlertDialog;", "A01", "()"): (NULL, "remote channel promotion"),
    ("Lcom/abu9alehB58/Update;", "doInBackground", "([Ljava/lang/String;)"): (NULL, "remote update page"),
    ("Lcom/abu9alehB58/Update;", "onPostExecute", "(Ljava/lang/String;)"): (VOID, "remote update page"),
    ("Labu9aleh/mas/acra/sender/HttpSender;", "send", ""): (VOID, "crash report upload"),
    ("Labu9aleh/mas/acra/sender/GoogleFormSender;", "send", ""): (VOID, "crash report upload"),
    ("Lcom/whatsapp/Conversation;", "Abo_Saleh_Impress_Icon", "(Landroid/view/View;)V"): (VOID, "one tap sends a promo message to the open chat"),
    ("Lcom/abu9alehB58/B58;", "masfollow", "(Landroid/view/Menu;)V"): (VOID, "download and Telegram promo menu"),
    ("Labu9aleh/mas/dialog/TelegramDialog;", "showAlertDialog", ""): (VOID, "follow us on Telegram pop-up"),
}
PERF_PROFILE = "compile profile was never installed outside the Play Store"
SITES = {  # (class, method, descriptor prefix) -> (offset in code units, old bytes, new bytes, reason)
    ("Lcom/whatsapp/yo/yo;", "cup", "("): [
        (0x51, "2209120d70206c588900", "00" * 10, "automatic changelog pop-up with promo links"),
        # Runs on home open; its once-per-version branch now broadcasts to the app's own ProfileInstallReceiver.
        # The space comes from the pop-up's unused last_upcheck date code.
        (0x20, "7100e46000000c0312646e20e26043000a0422054b0e1a062f587020155f650012166e20e26063000a036e20195f35006e10285f05000c037110405503000a0522037c0c7040325493686e20221638006e20da5e21000a093909210071205955200000000000000000000000",
         "121622037c0c7040325493686e20221638006e20da5e21000a09390940007120595520002209f2031a00634070206c1909006e10461908000c006e20a11909006e20591998000000000000000000000000000000000000000000000000000000000000000000000000000000", PERF_PROFILE)],
    # The receiver installs the profile for any action, so it no longer needs the adb-only one.
    ("Landroidx/profileinstaller/ProfileInstallReceiver;", "onReceive", "("): [(0x10, "38005005", "00000000", PERF_PROFILE)],
    ("Lcom/whatsapp/yo/yo;", "cupV2", "("): [(0x69, "2209120d70206c588900", "00" * 10, "automatic changelog pop-up with promo links")],
    ("LX/4Gd;", "onCreate", "("): [(0x10E, "7110cc800b00", "00" * 6, "Telegram button in the expired-version dialog")],
    # The app's own "uploads disabled" branch: report success without uploading.
    ("Lcom/whatsapp/infra/qpl/quicklog/QplUploadScheduler$QPLUploadWorker;", "A0E", "("): [
        (0x18, "38000700", "00000000", "Meta performance metrics upload")],
    ("Lcom/whatsapp/wamsys/JniBridge;", "jnidispatchIO", "("): [
        (0x0A, "6200d6b1", "10170000", "Meta private statistics credential request"),  # return 0
        (0xEF, "6200d6b1", "100c0000", "Meta usage statistics (w:stats) upload")],     # return 1: treated as sent
}
PERF_CACHE = "slow resource lookup by name repeated on every use"
PERF_WRITE = "disk write that blocks the screen when a chat opens"
SITES |= {
    # Same lookup and same key as before, answered from the HashMap yo.getID already keeps.
    ("Lcom/whatsapp/yo/yo;", "getResID_V2", "("): [
        (0x00, "620043233900" "0b0022009b0813010004" "7020b2391000" "69004323" "6e10e25e0500" "0a01" "6e10e25e0600" "0a02"
               "97030102" "62004323" "6e20b5393000" "0c04" "38040900" "1f042d0e" "6e105d5e0400" "0a00" "0f00",
         "7120a6396500" "0c01" "62022d23" "6e2023611200" "0c03" "38030900" "1f032d0e" "6e105d5e0300" "0a00" "0f00"
         + "0000" * 19, PERF_CACHE),
        (0x26, "62014523" "6e1047190100" "0c01" "62024523" "6e1046190200" "0c02" "6e40361a5126" "0a01" "3d010c00"
               "7110675e0100" "0c02" "62004323" "6e30b9393002" "0f01" "1200" "0f00",
         "62004523" "6e1047190000" "0c03" "6e1046190000" "0c04" "6e40361a5346" "0a00" "3d000900"
         "7110675e0000" "0c03" "6e3025611203" "0f00" + "0000" * 6, PERF_CACHE)],
    # shp.setStringPriv (commit) -> Prefs.putStringPriv (apply): same file, memory updated at once.
    ("Lcom/whatsapp/yo/yo;", "setCurr_sJid", "("): [
        (0x0F, "712059551000", "7120{Labu9aleh/mas/utils/Prefs;->putStringPriv}1000", PERF_WRITE),
        (0x14, "712059552000", "7120{Labu9aleh/mas/utils/Prefs;->putStringPriv}2000", PERF_WRITE)],
    ("Lcom/whatsapp/yo/yo;", "setCurrMas_sJid", "("): [
        (0x0F, "712059551000", "7120{Labu9aleh/mas/utils/Prefs;->putStringPriv}1000", PERF_WRITE),
        (0x14, "712059552000", "7120{Labu9aleh/mas/utils/Prefs;->putStringPriv}2000", PERF_WRITE)],
}
CACHED = {  # methods whose single getIdentifier(name, type, own package) call goes to getResID_V2
    ("Labu9aleh/mas/utils/Tools;", "getResource"): (0x13, "6e40361a5136", "7120{V2}6500"),
    ("Labu9aleh/araclar/Tools;", "getResource"): (0x10, "6e40361a2013", "7120{V2}3200"),
    ("Labu9aleh/clebersonjr/tools/tools;", "getResource"): (0x10, "6e40361a2013", "7120{V2}3200"),
    ("Lcom/whatsapp/yo/yo;", "getResID"): (0x0C, "6e40361a2013", "7120{V2}3200"),
}
for (c, n), (unit, old, new) in CACHED.items():
    SITES[(c, n, "(Ljava/lang/String;Ljava/lang/String;)")] = [
        (unit, old, new.replace("{V2}", "{Lcom/whatsapp/yo/yo;->getResID_V2}"), PERF_CACHE)]
# The scheduler screen turns this receiver on when it is opened, so it can ship turned off.
DISABLE = {"com.whatsapp.yo.autoschedreply.Receiver"}
ACTIONS = {  # ProfileInstallReceiver: benchmark-only action -> action the app or Android really sends
    "androidx.profileinstaller.action.SKIP_FILE": "com.whatsapp.Conversation",
    "androidx.profileinstaller.action.SAVE_PROFILE": "android.intent.action.MY_PACKAGE_REPLACED",
}
PROMO = re.compile(r"ALMBB?RMG_|almobrmg-|theocraft\.com")  # links in ready-made promo messages
HIDDEN_ROWS = {0x7F0B5B03: "modDon", 0x7F0B5B0C: "modShare", 0x7F0B5B0F: "modUpdate"}  # yo_settings.xml
NATIVE = [
    (b"https://masmods.com/up\0", b"https://mas.invalid/up\0"),
    (b"\0mods.com/stop\0", b"\0.invalid/stop\0"),
    (b"https://upfileapp.9aleh.com/", b"https://upfileapp-9.invalid/"),
    (b"masmods.com/masgw".hex().upper().encode(), b"mas.invalid/masgw".hex().upper().encode()),
]
UNEXPORT = {
    "com.whatsapp.youbasha.ui.YoSettings.AllSettings", "com.acra.CrashReportActivity",
    "com.whatsapp.yo.autoschedreply.Receiver", "com.whatsapp.yo.FMBackupReceiver",
    "com.whatsapp.settings.ui.chats.SettingsChat",
}
changes = []


def uleb(b, o):
    r = s = 0
    while True:
        c = b[o]
        o += 1
        r |= (c & 127) << s
        if c < 128:
            return r, o
        s += 7


def patch_dex(name, original):
    d = bytearray(original)
    u32 = lambda o: struct.unpack_from("<I", d, o)[0]
    u16 = lambda o: struct.unpack_from("<H", d, o)[0]

    def string(i):
        _, o = uleb(d, u32(u32(60) + 4 * i))
        return d[o:d.index(0, o)].decode("utf-8", "replace")

    type_name = lambda i: string(u32(u32(68) + 4 * i))

    def descriptor(proto):
        base = u32(76) + 12 * proto
        params = u32(base + 8)
        names = [type_name(u16(params + 4 + 2 * i)) for i in range(u32(params))] if params else []
        return "(" + "".join(names) + ")" + type_name(u32(base + 4))

    owners, found, sites = {}, [], []

    def reference(match):
        cls, method = match[1].split("->")
        ids = [i for i in range(u32(88)) if string(u32(u32(92) + 8 * i + 4)) == method
               and type_name(u16(u32(92) + 8 * i)) == cls and descriptor(u16(u32(92) + 8 * i + 2)).startswith("(Ljava/lang/String;Ljava/lang/String;)")]
        assert len(ids) == 1, f"ambiguous reference {match[1]}: {ids}"
        return struct.pack("<H", ids[0]).hex()

    for i in range(u32(96)):
        base = u32(100) + 32 * i
        cls, data = type_name(u32(base)), u32(base + 24)
        if not data:
            continue
        sizes, o = [], data
        for _ in range(4):
            v, o = uleb(d, o)
            sizes.append(v)
        for _ in range(2 * (sizes[0] + sizes[1])):
            _, o = uleb(d, o)
        for count in sizes[2:]:
            m = 0
            for _ in range(count):
                diff, o = uleb(d, o)
                _, o = uleb(d, o)
                code, o = uleb(d, o)
                m += diff
                if not code:
                    continue
                entry = u32(92) + 8 * m
                key = (cls, string(u32(entry + 4)))
                owners.setdefault(code, []).append(key)
                for (c, n, prefix), edits in SITES.items():
                    if (c, n) == key and descriptor(u16(entry + 2)).startswith(prefix):
                        sites.append((code, c, n, prefix, edits))
                for (c, n, prefix), (new, why) in METHODS.items():
                    desc = descriptor(u16(entry + 2)) if (c, n) == key else ""
                    if (c, n) == key and desc.startswith(prefix):
                        found.append((code, c, n, desc, new, why))
    for code, c, n, desc, new, why in found:
        assert len(owners[code]) == 1, f"shared code item: {owners[code]}"
        assert desc.endswith(")V") == (new == VOID), f"return type mismatch {c}{n}{desc}"
        assert u32(code + 12) * 2 >= len(new) and u16(code) >= 1, f"too small: {c}{n}"
        end = 0
        while end < len(new):
            end += 2 * WIDTH[d[code + 16 + end]]
        new += bytes(end - len(new))  # nop padding: ART checks unreachable instructions too
        old = bytes(d[code + 16:code + 16 + len(new)])
        d[code + 16:code + 16 + len(new)] = new
        changes.append({"file": name, "target": f"{c}->{n}{desc}", "offset": code + 16,
                        "old": old.hex(), "new": new.hex(), "reason": why})
    for code, c, n, prefix, edits in sites:
        assert len(owners[code]) == 1, f"shared code item: {owners[code]}"
        for unit, old, new, why in edits:
            at, old, new = code + 16 + 2 * unit, bytes.fromhex(old), bytes.fromhex(re.sub(r"\{(.+?)\}", reference, new))
            assert len(old) == len(new) and d[at:at + len(old)] == old, f"unexpected bytes in {c}{n} at {unit:#x}"
            d[at:at + len(new)] = new
            changes.append({"file": name, "target": f"{c}->{n}", "offset": at,
                            "old": old.hex(), "new": new.hex(), "reason": why})
    if found or sites:
        d[12:32] = hashlib.sha1(d[32:]).digest()
        struct.pack_into("<I", d, 8, zlib.adler32(d[12:]))
    return bytes(d), {(c, n, p) for (c, n, p) in METHODS for f in found
                      if (f[1], f[2]) == (c, n) and f[3].startswith(p)} | {s[1:4] for s in sites}


def patch_resources(original):
    """Blank the promo messages; WhatsApp itself refuses to send an empty text."""
    d, pool = bytearray(original), 12
    u32 = lambda o: struct.unpack_from("<I", d, o)[0]
    count, styles, flags, start = (u32(pool + 8 + 4 * i) for i in range(4))
    assert flags & 0x100, "string pool is not UTF-8"
    header, hits = struct.unpack_from("<H", d, pool + 2)[0], 0
    for i in range(styles, count):
        first = o = pool + start + u32(pool + header + 4 * i)
        o += 2 if d[o] & 0x80 else 1
        size = d[o]
        o += 1
        if size & 0x80:
            size = (size & 0x7F) << 8 | d[o]
            o += 1
        text = d[o:o + size].decode("utf-8", "replace")
        if PROMO.search(text):
            d[first:o + size] = bytes(o + size - first)
            hits += 1
            changes.append({"file": "resources.arsc", "target": f"string {i}", "old": text, "new": "",
                            "reason": "ready-made promo text"})
    assert hits, "no promo text found"
    return bytes(d)


def patch_layout(name, original):
    """Give the promo rows of the mod's settings screen a height of 0dp."""
    d = bytearray(original)
    u32 = lambda o: struct.unpack_from("<I", d, o)[0]
    u16 = lambda o: struct.unpack_from("<H", d, o)[0]
    o, resources, done = 8, [], set()
    while o < len(d):
        kind, size = u16(o), u32(o + 4)
        if kind == 0x0180:
            resources = [u32(o + 8 + 4 * i) for i in range((size - 8) // 4)]
        elif kind == 0x0102:
            ext = o + u16(o + 2)
            first = ext + u16(ext + 8)
            attrs = {resources[u32(a + 4)]: a for a in range(first, first + 20 * u16(ext + 12), 20)
                     if u32(a + 4) < len(resources)}
            row = HIDDEN_ROWS.get(u32(attrs[0x010100D0] + 16)) if 0x010100D0 in attrs else None
            if row:
                at = attrs[0x010100F5]
                assert d[at + 15] == 0x10 and u32(at + 16) == 0xFFFFFFFE, "height is not wrap_content"
                d[at + 15] = 0x05
                struct.pack_into("<I", d, at + 16, 0)
                done.add(row)
                changes.append({"file": name, "target": row, "old": "layout_height=wrap_content",
                                "new": "layout_height=0", "reason": "share, download and update promo row"})
        o += size
    assert done == set(HIDDEN_ROWS.values()), f"rows not found: {done}"
    return bytes(d)


def patch_native(name, original):
    d = original
    for old, new in NATIVE:
        assert len(old) == len(new) and old in d, f"{name}: missing {old!r}"
        changes.append({"file": name, "target": old.strip(b"\0").decode(), "new": new.strip(b"\0").decode(),
                        "count": d.count(old), "reason": "dormant remote channel"})
        d = d.replace(old, new)
    return d


def patch_manifest(original):
    d = bytearray(original)
    u32 = lambda o: struct.unpack_from("<I", d, o)[0]
    u16 = lambda o: struct.unpack_from("<H", d, o)[0]
    pool = 8
    count, flags, start = u32(pool + 8), u32(pool + 16), u32(pool + 20)

    def string(i):
        if i == 0xFFFFFFFF or i >= count:
            return ""
        o = pool + start + u32(pool + u16(pool + 2) + 4 * i)
        if flags & 0x100:
            o += 2 if d[o] & 0x80 else 1
            size = d[o]
            o += 1
            if size & 0x80:
                size = (size & 0x7F) << 8 | d[o]
                o += 1
            return d[o:o + size].decode("utf-8", "replace")
        size = u16(o)
        return d[o + 2:o + 2 + 2 * size].decode("utf-16-le", "replace")

    index = {string(i): i for i in range(count)}
    disabled, renamed, receiver = set(), set(), ""
    done, o = set(), pool + u32(pool + 4)
    while o < len(d):
        kind, size = u16(o), u32(o + 4)
        if kind == 0x0102:
            ext = o + u16(o + 2)
            first, width, total = ext + u16(ext + 8), u16(ext + 10), u16(ext + 12)
            attrs = {string(u32(a + 4)): a for a in range(first, first + width * total, width)}
            tag, name = string(u32(ext + 4)), string(u32(attrs["name"] + 16)) if "name" in attrs else ""
            receiver = name if tag == "receiver" else receiver if tag in ("intent-filter", "action") else ""
            if tag == "action" and receiver.endswith(".ProfileInstallReceiver") and name in ACTIONS:
                for at in (attrs["name"] + 8, attrs["name"] + 16):
                    struct.pack_into("<I", d, at, index[ACTIONS[name]])
                renamed.add(name)
                changes.append({"file": "AndroidManifest.xml", "target": receiver, "old": name, "new": ACTIONS[name],
                                "reason": PERF_PROFILE})
            if "name" in attrs and "enabled" in attrs and string(u32(attrs["name"] + 16)) in DISABLE:
                at, name = attrs["enabled"] + 16, string(u32(attrs["name"] + 16))
                assert u32(at) != 0
                struct.pack_into("<I", d, at, 0)
                disabled.add(name)
                changes.append({"file": "AndroidManifest.xml", "target": name, "old": "enabled=true", "new": "enabled=false",
                                "reason": "wakes the phone every 60 s after boot even with nothing scheduled"})
            if "name" in attrs and "exported" in attrs:
                name = string(u32(attrs["name"] + 16))
                at = attrs["exported"] + 16
                if name in UNEXPORT and u32(at) != 0:
                    struct.pack_into("<I", d, at, 0)
                    done.add(name)
                    changes.append({"file": "AndroidManifest.xml", "target": name, "old": "exported=true",
                                    "new": "exported=false", "reason": "reachable by other apps"})
        o += size
    assert renamed == set(ACTIONS), f"not found in manifest: {set(ACTIONS) - renamed}"
    assert disabled == DISABLE, f"not found in manifest: {DISABLE - disabled}"
    assert done == UNEXPORT, f"not found in manifest: {UNEXPORT - done}"
    return bytes(d)


matched = set()
with zipfile.ZipFile(source) as zin, zipfile.ZipFile(target, "w") as zout:
    names = zin.namelist()
    assert len(names) == len(set(names)), "duplicate ZIP entries"
    for info in zin.infolist():
        name = info.filename
        if name in ("META-INF/MANIFEST.MF", "META-INF/ANDROID.SF", "META-INF/ANDROID.RSA"):
            continue
        body = zin.read(info)
        if name.startswith("classes") and name.endswith(".dex"):
            body, hit = patch_dex(name, body)
            matched |= hit
        elif name.endswith("/libstub.so"):
            body = patch_native(name, body)
        elif name == "AndroidManifest.xml":
            body = patch_manifest(body)
        elif name == "resources.arsc":
            body = patch_resources(body)
        elif name == "res/layout-v1/yo_settings.xml":
            body = patch_layout(name, body)
        elif profile_dir and name in ("assets/dexopt/baseline.prof", "assets/dexopt/baseline.profm"):
            body = open(f"{profile_dir}/{name.rsplit('/', 1)[1]}", "rb").read()
            changes.append({"file": name, "target": "whole file", "reason": "compile profile rebuilt for the current DEX files"})
        entry = zipfile.ZipInfo(name, (1980, 1, 1, 0, 0, 0))
        entry.compress_type, entry.external_attr = info.compress_type, info.external_attr
        zout.writestr(entry, body, compresslevel=9)
targets = set(METHODS) | set(SITES)
assert matched == targets, f"methods not found: {targets - matched}"
json.dump(changes, open(log_path, "w", encoding="utf-8"), indent=1, ensure_ascii=False)
print(len(changes), "changes applied")
