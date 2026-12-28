"""Count performance facts of an APK without running it. Prints one JSON line.

Usage: python -I .perf/measure/apk.py   (INARI_APK selects the file; default is the newest clean build;
AAPT2 is the path of aapt2 when it is not on the PATH)
"""
import glob
import json
import os
import re
import struct
import subprocess
import sys
import zipfile

root = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
sys.path.insert(0, os.path.join(root, "research", "scripts"))
from profile_check import read, valid15  # noqa: E402
from profile_rules import Dex, parse  # noqa: E402

path = os.environ.get("INARI_APK") or max(glob.glob(os.path.join(root, "build", "*-v*.apk")), key=lambda name: int(re.search(r"-v(\d+)", name)[1]))
out = {}
with zipfile.ZipFile(path) as apk:
    _, body, dexes, o = read(apk)
    valid = compiled = 0
    for d, hot, *_ in parse(body, dexes, o):
        name = d["name"].split("!")[-1]
        if apk.getinfo(name).CRC == d["crc"]:
            valid += 1
            compiled += len(hot & set(Dex(apk.read(name)).code))
    out["android15_profile_dex"] = valid15(apk) if "assets/art-profile/baseline.prof" in apk.namelist() else 0
    dex, main = Dex(apk.read("classes17.dex")), Dex(apk.read("classes.dex"))
    chat_layout = apk.read("res/layout/layout057a.xml")


def bodies(dex):
    found = {}
    for i, at in dex.code.items():
        size = struct.unpack_from("<I", dex.d, at + 12)[0]
        found.setdefault(dex.methods[i][:2], []).append(dex.d[at + 16:at + 16 + 2 * size])
        found[dex.methods[i]] = found[dex.methods[i][:2]][-1:]
    return found


code, main_code = bodies(dex), bodies(main)
index = lambda cls, name, dex=dex: [i for i, m in enumerate(dex.methods) if m[:2] == (cls, name)]


def calls(owner, cls, name, dex=dex, code=code):
    """Count invoke instructions in owner that target cls->name (35c format)."""
    ids, total = index(cls, name, dex), 0
    for insns in code[owner]:
        for o in range(0, len(insns) - 5, 2):
            total += insns[o] in range(0x6E, 0x73) and struct.unpack_from("<H", insns, o + 2)[0] in ids
    return total


YO, SHP = "Lcom/whatsapp/yo/yo;", "Lcom/whatsapp/yo/shp;"
helpers = [("Labu9aleh/mas/utils/Tools;", "getResource"), ("Labu9aleh/araclar/Tools;", "getResource"),
           ("Labu9aleh/clebersonjr/tools/tools;", "getResource"), (YO, "getResID")]
out["valid_profile_dex"] = valid
out["precompiled_methods"] = compiled
# 1 when opening the home screen asks the app to install the profile, 0 when only adb or a store can.
out["profile_self_install"] = calls((YO, "cup"), "Landroid/content/Context;", "sendBroadcast")
out["uncached_lookup_helpers"] = sum(calls(h, "Landroid/content/res/Resources;", "getIdentifier") > 0 for h in helpers)
out["blocking_writes_per_chat"] = calls((YO, "setCurr_sJid"), SHP, "setStringPriv")
live = lambda *key: sum(b[:2] != b"\x0e\0" for b in code[key])
out["hidden_web_loaders"] = sum(
    live("Lcom/mod/libs/TTR;", name, "(Landroid/content/Context;)V") for name in ("FreeMem", "ClearCache"))
out["daily_auto_backups"] = live("Lcom/whatsapp/yo/FMBackupReceiver;", "onReceive")
# Synchronous preference writes on the chat-open path, beyond the setCurr_sJid pair counted above.
out["chat_state_commits"] = sum(calls((YO, m), SHP, w) for m in ("setCurr_sJid", "setGroupBoolean")
                                for w in ("setStringPriv", "setBooleanPriv"))
# Each received, not yet downloaded media row restarts an endless vector animation.
out["endless_media_animations"] = calls(("Lcom/whatsapp/yo/mediapreviewbtn;", "updateAnim"),
                                        "Landroid/graphics/drawable/Animatable;", "start")
# Editors created only to be thrown away: edit() blocks until its preference file is loaded.
BOOT = code[(SHP, "init")][0]
EDIT = index("Landroid/content/SharedPreferences;", "edit")
out["discarded_pref_edits"] = sum(
    BOOT[o] == 0x72 and struct.unpack_from("<H", BOOT, o + 2)[0] in EDIT and BOOT[o + 6] != 0x0C
    for o in range(0, len(BOOT) - 7, 2))
# Static fields that keep the views (and so the Activity) of the last closed chat alive.
BOMB = code[("Lcom/mod/bomfab/bomb/AutoText;", "fabBomb")][0]
out["retained_chat_views"] = sum(BOMB[o] == 0x69 for o in (0x0C * 2, 0x1A * 2))
# 1 when the boot receiver sets the 60 s alarm before it knows whether any message is scheduled.
RECEIVER = code[("Lcom/whatsapp/yo/autoschedreply/Receiver;", "onReceive")][0]
LOAD = index("Lcom/whatsapp/yo/autoschedreply/Receiver;", "c")
out["unconditional_boot_alarms"] = int(not (RECEIVER[0] == 0x70 and struct.unpack_from("<H", RECEIVER, 2)[0] in LOAD))
# 1 when each message row scrolled into view starts a 300 ms animation although no effect was chosen.
JAZZY = "Lcom/twotoasters/jazzylistview/JazzyHelper;"
default_effect = index(JAZZY, "setTransitionEffect")
out["empty_row_animations"] = int(any(
    b[o] == 0x6E and struct.unpack_from("<H", b, o + 2)[0] in default_effect
    for b in code[(JAZZY, "<init>")] for o in range(0, len(b) - 5, 2)))
# The selection menu's "hide chat" item, kept in a static field, keeps its closed home screen alive.
MENU = code[(YO, "addHiOpt")][0]
out["retained_home_menus"] = int(MENU[0x73 * 2] == 0x69)
# Message bomb menu inflated on top of every chat (layout/abu_saleh_fab_menu).
out["chat_menu_includes"] = chat_layout.count(struct.pack("<I", 0x7F0E1ADE))
# HeartTapEffect.init adds a view that redraws every 50 ms even with the effect off, and keeps the screen in a static field.
CHAT, EFFECT = "Lcom/whatsapp/yo/Conversation;", "Labu9aleh/saleh/effects/HeartTapEffect;"
out["effect_overlays"] = calls((CHAT, "initConversationMods"), EFFECT, "init") + calls((YO, "applyFinalMods"), EFFECT, "init")
# HTTP client and image loader built at every start.
out["boot_network_clients"] = sum(calls(("Lcom/whatsapp/youbasha/app;", "initApp"), c, "build") for c in (
    "Lokhttp3/OkHttpClient$Builder;", "Lcom/squareup/picasso/Picasso$Builder;"))
OTHERS = "Lcom/whatsapp/youbasha/others;"
out["nav_repaints_per_layout"] = calls(("Lcom/whatsapp/yo/pagerWANavBk$1;", "onGlobalLayout"), OTHERS, "pagerTabBk")
out["native_resets_per_row"] = calls(("Lcom/whatsapp/ui/wds/components/list/WDSList;", "onViewRemoved"),
                                     "Labu9aleh/saleh/views/RowChatsListAnimator;", "clearAnimation", main, main_code)
out["failed_calls_per_screen"] = calls(("LX/0Id;", "onStart"), "Labu9aleh/saleh/SalehMods;", "FileMas", main, main_code)
# JNI calls for what ContactHelper.getJID does in Java, on the chat list, notification and receipt paths.
out["native_id_lookups"] = sum(calls(owner, "Lcom/whatsapp/yo/dep;", "getJID_t") for owner in (
    (YO, "H3P"), (YO, "H3G"), (YO, "H3T"), (YO, "yoHideReceipt"), (CHAT, "pNotifi1"), (CHAT, "pNotifi2"), (CHAT, "m"),
    ("Lcom/whatsapp/yo/f2;", "autoReplyHandler"), ("Lcom/whatsapp/yo/f2;", "unreadCh"), ("Lcom/whatsapp/yo/f2;", "CGUnread")))
out["screen_open_commits"] = calls((SHP, "setFingerprintEnabled"), "Landroid/content/SharedPreferences$Editor;", "commit")
out["text_copies_per_key"] = calls(("Lrc/whatsapp/conversation/translateWatcher;", "afterTextChanged"), "Ljava/lang/Object;", "toString")
# 1 when start-up opens the "blue ticks after reply" database without asking whether the option is on.
START = code[(YO, "yo", "(Landroid/content/Context;)V")][0]
out["unused_database_opens"] = int(START[0xB6 * 2] == 0x71 and struct.unpack_from("<H", START, 0xB7 * 2)[0] in index("Lcom/whatsapp/yo/a;", "d"))
tree = subprocess.run([os.environ.get("AAPT2", "aapt2"), "dump", "xmltree", "--file",
                       "AndroidManifest.xml", path], capture_output=True, text=True, encoding="utf-8", check=True).stdout
# largeHeap doubles Runtime.maxMemory() on common phones, and WhatsApp sizes each image cache as 1/8 of it.
out["large_heap_requests"] = int("largeHeap" in tree and next(
    l for l in tree.splitlines() if ":largeHeap" in l).strip().endswith("true"))
receiver = next(e for e in tree.split("E: ") if '"com.whatsapp.yo.autoschedreply.Receiver"' in e)
enabled = next(l for l in receiver.splitlines() if ":enabled" in l)
out["boot_wakeups_per_day"] = 24 * 60 if enabled.strip().endswith("true") else 0
out["apk_kb"] = round(os.path.getsize(path) / 1024)
print(json.dumps(out))
