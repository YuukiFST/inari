"""Build an unsigned, cleaned APK by neutralising specific methods, dead URLs and exported flags.

Usage: python -I clean_apk.py <original.apk> <unsigned-out.apk> <changes.json> [profile-dir]
profile-dir holds the regenerated baseline.prof and baseline.profm (see build_profile.py).
Every bytecode edit keeps its original byte length, and the script stops if any target is missing.
"""
import hashlib
import json
import os
import re
import struct
import sys
import zipfile
import zlib

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from brand_edits import (ASSETS, BRAND_SITES, DEX, FILES, LAYOUTS, RENAMED, RES, VIEWS, WHY_BUBBLE, WHY_ICON, WHY_STRIPS,  # noqa: E402
                         add_view, brand_drawable, brand_layout, brand_manifest, brand_resources)
from feature_edits import FEATURE_SITES, THEME_ROWS, THEMES, feature_screen, feature_text  # noqa: E402
from pause_edits import add_components  # noqa: E402
from settings_edits import PRIVACY, SWITCH, arrange, switch  # noqa: E402
from ui_edits import MENU, UI_SITES  # noqa: E402

source, target, log_path = sys.argv[1:4]
profile_dir = sys.argv[4] if len(sys.argv) > 4 else None
VOID = bytes.fromhex("0e00")              # return-void
NULL = bytes.fromhex("12001100")          # const/4 v0, 0 ; return-object v0
L = "Lcom/mod/libs/"
# Width in code units of the opcodes that start the patched methods (Dalvik bytecode spec).
WIDTH = {0x12: 1, 0x0E: 1, 0x39: 2, 0x1A: 2, 0x1C: 2, 0x1F: 2, 0x22: 2, 0x13: 2, 0x6E: 3, 0x6F: 3, 0x70: 3, 0x71: 3, 0x72: 3,
         **{op: 2 for op in range(0x52, 0x6E)}}
METHODS = {  # (class, method, descriptor prefix) -> (replacement, reason)
    (L + "TTR;", "FreeMem", "(Landroid/content/Context;)V"): (VOID, "hidden ad/traffic WebViews"),
    (L + "TTR;", "ClearCache", "(Landroid/content/Context;)V"): (VOID, "hidden ad/traffic WebViews"),
    (L + "TTR$x;", "InitAdInter", "()V"): (VOID, "hidden ad/traffic WebViews"),
    (L + "TAd;", "InitAds", "()V"): (VOID, "hidden ad/traffic WebViews"),
    ("Lcom/whatsapp/yo/FMBackupReceiver;", "onReceive", ""): (VOID, "automatic unencrypted backup"),
    ("Lcom/whatsapp/yo/more/GetProfile;", "loadProfile", "("): (VOID, "own photo read at every change of tab, for a menu that is never shown"),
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
    ("Lcom/whatsapp/youbasha/task/utils;", "openLink", "("): (VOID, "opens only the modder's own sites and channels"),
    ("Lcom/whatsapp/youbasha/ui/YoSettings/b;", "onClick", "("): (VOID, "share-the-mod row and modder's blog"),
    ("Labu9aleh/clebersonjr/settings/ClebersonjrFancyActivity$3;", "onClick", "("): (VOID, "opens the modder's Telegram"),
    (L + "TTR;", "ClearAppData", "(Landroid/content/Context;)V"): (VOID, "anti-tamper trap that wipes the app's own data"),
    (L + "TTR;", "InitGPS", ""): (VOID, "unused location capability"),
    ("La/b;", "loadFromAssets", ""): (VOID, "unused loader of native code from a writable folder"),
    ("Labu9aleh/mas/acra/util/ReportUtils;", "getDeviceId", ""): (NULL, "unused IMEI reader"),
    ("Labu9aleh/mas/acra/collector/LogCatCollector;", "collectLogCat", "(Ljava/lang/String;)"): (NULL, "unused system log reader"),
    ("Labu9aleh/mas/block/Base;", "A0U", "("): (VOID, "writes chat ids to the system log"),
    ("Labu9aleh/mas/block/BlockTools;", "u", "(Ljava/lang/String;Ljava/lang/String;)V"): (VOID, "writes chat ids to the system log"),
}
PROFILE15 = "assets/art-profile/baseline.prof"  # where Android 15 looks at install time, in a format of its own
PERF_PROFILE = "compile profile was never installed outside the Play Store"
SITES = {  # (class, method, descriptor prefix) -> (offset in code units, old bytes, new bytes, reason)
    ("Lcom/whatsapp/yo/yo;", "cup", "("): [
        # Runs on home open; its once-per-version branch now broadcasts to the app's own ProfileInstallReceiver.
        # The space comes from the changelog pop-up with promo links and its unused last_upcheck date code.
        (0x20, "7100e46000000c0312646e20e26043000a0422054b0e1a062f587020155f650012166e20e26063000a036e20195f35006e10285f05000c037110405503000a0522037c0c7040325493686e20221638006e20da5e21000a09390921007120595520002209120d70206c588900",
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
UPDATE_LINK = "WhatsApp update link redirected to the modder's blog"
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
    # shp.set*Priv (commit) -> araclar Prefs.put*Priv (apply): both open "WhatsAppriv", memory updated at once.
    # The namesake in abu9aleh/mas/utils opens "GBWhatsAppriv", which the readers of these keys never look at.
    ("Lcom/whatsapp/yo/yo;", "setCurr_sJid", "("): [
        (0x0F, "712059551000", "7120{Labu9aleh/araclar/Prefs;->putStringPriv}1000", PERF_WRITE),
        (0x14, "712059552000", "7120{Labu9aleh/araclar/Prefs;->putStringPriv}2000", PERF_WRITE)],
    ("Lcom/whatsapp/yo/yo;", "setCurrMas_sJid", "("): [
        (0x0F, "712059551000", "7120{Labu9aleh/araclar/Prefs;->putStringPriv}1000", PERF_WRITE),
        (0x14, "712059552000", "7120{Labu9aleh/araclar/Prefs;->putStringPriv}2000", PERF_WRITE)],
}
SITES |= {
    ("Lcom/whatsapp/yo/yo;", "setGroupBoolean", "("): [
        (0x02, "712054551000", "7120{Labu9aleh/araclar/Prefs;->putBooleanPriv(Ljava/lang/String;Z)}1000", PERF_WRITE)],
    ("Lcom/whatsapp/yo/shp;", "init", "("): [
        (0x2E, "7210b5190000", "00" * 6, "unused preference editor that waits for the whole file at start-up")],
    ("Lcom/whatsapp/yo/mediapreviewbtn;", "updateAnim", "("): [
        (0x12, "7210032e0000", "00" * 6, "endless animation on every received media not downloaded yet")],
    # Same buttons and listeners, kept in registers instead of the static fields menu1 and menu2.
    ("Lcom/mod/bomfab/bomb/AutoText;", "fabBomb", "("): [
        (0x00, "1a00d8727110cc4900000a006e20f11502000c001f00c90a6900891c1a00d9727110cc4900000a006e20f11502000c001f00c90a69008a1c"
               "6200891c380012002201ad0a7020bc4721006e209c4810002201ae0a7020be4721006e209d48100062008a1c38000a002201af0a7020c0472100"
               "6e209c4810000e00",
         "1a00d8727110cc4900000a006e20f11502000c001f00c90a380012002201ad0a7020bc4721006e209c4810002201ae0a7020be4721006e209d481000"
         "1a00d9727110cc4900000a006e20f11502000c001f00c90a38000a002201af0a7020c04721006e209c4810000e00" + "0000" * 8,
         "last closed chat kept in memory")],
}
BOOT_ALARM = "alarm every 60 s set at boot even with nothing scheduled"
SITES |= {
    # c() returns before it sets the field a when the list is empty; onReceive then calls c() first
    # and sets the boot alarm only when a is present. The tick itself and ListMessages.q() are unchanged.
    ("Lcom/whatsapp/yo/autoschedreply/Receiver;", "c", "("): [
        (0x00, "22004a0c7020e852b0005ba0a1216e10f25200002200c80e70109d60000054a0a1216e10f15200000c0054a1a1216e10eb520100",
         "22004a0c7020e852b0006e10f25200006e10f15200000c016e10eb5200006e10b06001000a023802c1005ba0a121071000000000", BOOT_ALARM)],
    ("Lcom/whatsapp/yo/autoschedreply/Receiver;", "onReceive", "("): [
        (0x00, "1a00f93a6e1072190a000c0a6e20da5ea0000a0a380a29001a0aab3a6e204c19a9000c0a07a01f008f03120171002a5f00000b02170460ea0000"
               "220af2031c06480c70306a199a061506000a1307393071407217796a0c0674074e1600007020e35298000e007020e35298000e00",
         "7020e35298005480a121380030001a00f93a6e1072190a000c0a6e20da5ea0000a0a380a24001a0aab3a6e204c19a9000c001f008f03120171002a5f0000"
         "0b02170460ea0000220af2031c06480c70306a199a061506000a1307393071407217796a0c0674074e1600000e000000", BOOT_ALARM)],
    # Meta's "update WhatsApp" link: the mod had replaced it with its blog, XOR-encoded.
    ("LX/Nw4;", "A02", "("): [(0x13, "1b00def800007110c56300000c00", '1b00{"https://www.whatsapp.com/android/"}' + "0000" * 4, UPDATE_LINK)],
    ("LX/Nw4;", "A03", "("): [
        (at, "1b00def800007110c56300000c00", '1b00{"https://www.whatsapp.com/android/"}' + "0000" * 4, UPDATE_LINK) for at in (0x0D, 0x1D)],
    # Both take the branch Meta ships for accounts whose server flag is off.
    ("Lcom/whatsapp/infra/analytics/WAFalcoLoggerImpl;", "initFFlogger", "("): [
        (0x16, "3801dc05", "2900dc05", "Meta event analytics (Falco) upload")],
    ("Lcom/whatsapp/infra/analytics/WAFalcoLoggerImpl;", "logFalcoEvent", "(Ljava/lang/String;Ljava/util/Map;LX/OZJ;LX/0xe;)"): [
        (0x1F, "38015801", "29005801", "Meta event analytics (Falco) upload")],
    # Upload kill switch on, collection off: stops the files and jobs left behind by the cut upload.
    ("LX/0Ax;", "A03", "("): [(0x10, "0a00", "1210", "Meta performance metrics: old files kept and job rescheduled")],
    ("LX/0Ax;", "A04", "("): [(0x15, "1210", "1200", "Meta performance metrics: collection to disk")],
}
SITES[("Lcom/whatsapp/yo/yo;", "getResID_V2", "(")].append(
    # The handler called yo.getResID_Mas, which no DEX defines; 0 is what callers get for a missing name.
    (0x5F, "7120555665000a000f00", "12000f00" + "0000" * 3, "error handler calls a method that does not exist"))
PERF_SCROLL = "empty 300 ms animation on every message row scrolled into view"
CLEAN = "cleaning button skipped the cache and counted only logs over 1 MB each"
SITES |= {
    # No effect is installed by default and a row animates only when the user picked one. Without this Android
    # marks each row as busy for 300 ms and cannot recycle it. onScrolled already checks mIsScrolling.
    ("Lcom/twotoasters/jazzylistview/JazzyHelper;", "<init>", "(Landroid/content/Context;"): [
        (0x23, "6e20a74f0300", "00" * 6, PERF_SCROLL)],
    ("Lcom/twotoasters/jazzylistview/JazzyHelper;", "doJazziness", "("): [
        (0x03, "55603620", "54603f20", PERF_SCROLL)],
    # The item is only read to show it again, right before the menu closes, and nothing ever hides it.
    ("Lcom/whatsapp/yo/yo;", "addHiOpt", "("): [
        (0x73, "69063323", "00" * 4, "old home screen kept in memory by a menu item")],
    # Deletes getCacheDir() with commons-io deleteQuietly, which never throws nor follows links, then the logs.
    ("Lcom/whatsapp/youbasha/ui/YoSettings/A_Clear;", "onPreferenceClick", "("): [
        (0x00, "526052241a017944120354605324" "1f001f0d600254247110896100007100",
         "1a0179441203546053241f001f0d" "6e10{Landroid/content/Context;->getCacheDir()}00000c02"
         "7110{Lorg/apache/commons/io/FileUtils;->deleteQuietly(Ljava/io/File;)}02007100", CLEAN)],
    # MB shown on the button: (cache + logs) / 1 MB. Handler at 0x4e and the old switch table stay in place.
    ("Lcom/whatsapp/youbasha/ui/YoSettings/Abo_Saleh_Clear;", "c", "("): [
        (0x02, "2200ee0d22014b0e7010135f0100620437236e201e5f41001a0497466e201e5f41006e10285f01000c017020275d1000"
               "2201e10c13040a007020ec5641006e20435d10000c04214512001406b9d78ef21a017b796e10e25e01000a07b7672c071f00000028f8"
               "1a017a7928f51a01697928f23550fdff1a01707928ed460104006e103f5d01000b06170800001000be86bb62d800000128da",
         "6e10{Landroid/content/Context;->getCacheDir()}0a000c00"
         "7110{Labu9aleh/mas/utils/FileUtils;->getDirLength(Ljava/io/File;)}00000b02"
         "22014b0e7010135f0100620437236e201e5f41001a0497466e201e5f41006e10285f01000c01"
         "7110{Labu9aleh/mas/utils/FileUtils;->getDirLength(Ljava/lang/String;)}01000b04bb42170400001000be421002"
         + "0000" * 39, CLEAN)],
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
OPEN_HOME = "work repeated or thrown away each time the home screen opens"
OPEN_CHAT = "work thrown away each time a chat opens"
BOOT = "start-up work whose result nothing uses"
SITES |= {
    # The only opener of "server_prop_preferences" is this pair: written at every start (once with a blocking commit), never read.
    ("Lcom/whatsapp/yo/yo;", "yo", "("): [
        (0x66, "1a0090737110385500000a006204e3221a0566517230b01954000c001a04e172130500047230b01940050c001a04a33d7230b01940050c007210ab19"
               "00001a00254512127120375520000a001a04117238000e006200e3221305100e7230b01940050c007210ad190000280a6200e3227220b31940000c00"
               "7210ab190000", "0000" * 63, BOOT)],
    # Both fonts are loaded and cached by the same method when a text first needs them.
    ("Lcom/whatsapp/yo/shp;", "c", "()V"): [(0x10, "6200fa22711032550000" "6200fb22711032550000", "0000" * 10, BOOT)],
    # Five calls to the notification service become one; createNotificationChannel itself wraps its argument in a list.
    ("Lcom/whatsapp/yo/yo;", "createYoNotificationChannel", "("): [
        (-8, "0700", "0b00", BOOT),  # registers: one per channel
        (0x23, "6e20611751001a0352781a04452912352206ad0370403a1736546e203f1726006e20611761001a036e781a04cc3212352206ad0370403a1736546e203f"
               "1726006e20611761001a0351781a04022c12352206ad0370403a1736546e203f1726006e20611761001a034f781a04d62a12352206ad0370403a173654"
               "6e203f1726006e2061176100",
         "1230"
         "1a0352781a0445292206ad0370403a1736046e203f172600" "1a036e781a04cc322207ad0370403a1737046e203f172700"
         "1a0351781a04022c2208ad0370403a1738046e203f172800" "1a034f781a04d62a2209ad0370403a1739046e203f172900"
         "24599f1265870c00" "7110{Ljava/util/Arrays;->asList([Ljava/lang/Object;)}00000c00"
         "6e20{Landroid/app/NotificationManager;->createNotificationChannels(Ljava/util/List;)}0100" + "0000" * 7, BOOT)],
    # The app told its own widget to redraw even with no widget on the phone; same Intent, sent only when there is one.
    ("Lcom/whatsapp/yo/WidgetProvider;", "updateYoWAWidget", "("): [
        (-6, "0300", "0500", OPEN_HOME),  # argument area for the five-register constructor call
        (0x00, "2200f2031c01340c70306a1940011a02e83a6e20981920007110c11704000c022203e1037030041943016e20bf1732000c011a02e63b6e3090192001"
               "6e20591904000e00",
         "2200f2031c01340c1a02e83a12037051"
         "{Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;Landroid/content/Context;Ljava/lang/Class;)}2043"
         "7110c11704000c026e10{Landroid/content/Intent;->getComponent()}00000c036e20bf1732000c01211238020a001a02e63b6e3090192001"
         "6e20591904000e00", OPEN_HOME)],
    # H3T(chat) is H3T(getJID_t(chat)), so the id is computed once and used by both tests.
    ("Lcom/whatsapp/yo/yo;", "H3G", "(LX/0CL;)Z"): [
        (0x00, "7110fb5501000a0039000e0071109c5301000c01", "71109c5301000c017110005601000a0039000a00", OPEN_HOME)],
    ("Lcom/whatsapp/yo/yo;", "H3P", "(LX/0CL;)Z"): [
        (0x00, "7110fb5503000a007100685600000a0112123801110039000d0071109c5303000c03",
         "71109c5303000c037110005603000a007100685600000a01121238010d0039000900", OPEN_HOME)],
    # YTranslate.g creates the client when it is missing, so the first translation still finds one.
    ("Lcom/whatsapp/youbasha/task/YTranslate;", "init", "()V"): [
        (0x1E, "7100595800000c0069002a24", "0e00" + "0000" * 5, OPEN_CHAT)],
    # Same preference test, now before the inflate. Conversation.AQC reads the same key before it touches these views.
    ("Labu9aleh/mas/SideBar/quick/QuickView;", "init", "("): [
        (0x00, "7110313a05000c0022014b0e7010135f01001a0272436e201e5f21001a026e571a03b6747120475532000c026e201e5f21006e10285f01000c01"
               "1a02395871204b5621000a016e30343a100412001a0170577110365501000a01380106006e20070304002806130008006e20070304000e00",
         "1a0170577110365501000a0138012d00"
         "7110313a05000c0022014b0e7010135f01001a0272436e201e5f21001a026e571a03b6747120475532000c026e201e5f21006e10285f01000c01"
         "1a02395871204b5621000a016e30343a100412006e20070304000e00130008006e20070304000e00", OPEN_CHAT)],
    # The next call paints the same emoji button again and replaces this colour.
    ("Lcom/whatsapp/yo/Conversation;", "after_onStart", "("): [(0xB8, "71200a514000", "00" * 6, OPEN_CHAT)],
}
SITES[("Lcom/whatsapp/yo/shp;", "init", "(")].append(
    (0x46, "1a00fd6a6e30481903010c007210b51900000c006900e322", "0000" * 12, BOOT))
for key, edits in [*UI_SITES.items(), *BRAND_SITES.items(), *FEATURE_SITES.items()]:
    SITES.setdefault(key, []).extend(edits)
# yo.getID("name", "type") calls with constant arguments -> the id this APK gives them (fixed_ids.json, checked by
# verify_ids.py). Android compares the name with every one of the 93,546 names in resources.arsc.
FIXED_IDS = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "fixed_ids.json"), encoding="utf-8"))
HOME = "res/layout-v1/home_stock.xml"  # inflated only for the "stock" home style
HOME_DROP = {  # views no reader needs: a bar of another home style, and placeholders of 0 x 0 whose readers accept null
    0x7F0B5C5B: "bgLisBg", 0x7F0B5C57: "aux_statubar", 0x7F0B5C58: "bgCurveContent", 0x7F0B5A9F: "holder, titulo_anim, mIconT",
    0x7F0B5AE6: "second mSubtitle", 0x7F0E1B49: "rc_tab_oneui"}
CHAT = "res/layout/layout057a.xml"
CHAT_DROP = {0x7F0E1ADE: "abu_saleh_fab_menu"}  # the official layout has no such include, and no code reads its views
# The scheduler screen turns this receiver on when it is opened, so it can ship turned off.
DISABLE = {"com.whatsapp.yo.autoschedreply.Receiver"}
ACTIONS = {  # ProfileInstallReceiver: benchmark-only action -> action the app or Android really sends
    "androidx.profileinstaller.action.SKIP_FILE": "com.whatsapp.Conversation",
    "androidx.profileinstaller.action.SAVE_PROFILE": "android.intent.action.MY_PACKAGE_REPLACED",
}
PROMO = re.compile(r"ALMBB?RMG_|almobrmg-|they?ocraft\.com|YM_whatsapp|yousefalbasha\.com")  # links in ready-made promo messages
# Abo_Saleh_Frinds ("I use GBWhatsApp, get it here") has no link of its own: one pool index per language.
INVITE = {29826, 66723, 83327, 92745, 94937, 102616, 107229, 110409, 115564, 124677, 132431, 138739}
INVITE_TEXT = re.compile("WhatsApp|واتس|واٹس")
# Title of the cleaning button: "Clear GBWhatsApp Logs" -> "Clear Cache", already translated by the mod.
CLEAN_TITLE = (0x7F126852, 0x7F127164)
PROMO_ROWS = {0x7F0B5B03: "modDon", 0x7F0B5B0C: "modShare", 0x7F0B5B0F: "modUpdate"}
HIDDEN_ROWS = {name: dict.fromkeys(rows.items(), THEMES) for name, rows in THEME_ROWS.items()}
HIDDEN_ROWS["res/layout-v1/yo_settings.xml"] |= dict.fromkeys(PROMO_ROWS.items(), "share, download and update promo row")
NATIVE = [
    (b"https://masmods.com/up\0", b"https://mas.invalid/up\0"),
    (b"\0mods.com/stop\0", b"\0.invalid/stop\0"),
    (b"https://upfileapp.9aleh.com/", b"https://upfileapp-9.invalid/"),
    (b"masmods.com/masgw".hex().upper().encode(), b"mas.invalid/masgw".hex().upper().encode()),
]
UNEXPORT = {
    "com.whatsapp.youbasha.ui.YoSettings.AllSettings", "com.acra.CrashReportActivity",
    "com.whatsapp.yo.autoschedreply.Receiver", "com.whatsapp.yo.FMBackupReceiver",
    "com.whatsapp.settings.ui.chats.SettingsChat", "com.whatsapp.yo.WidgetProvider",
}
# The mod renamed these signature permissions but left the old names on the components they protect,
# so another app decides who holds them.
PERMISSIONS = {f"com.whatsapp.permission.{p}": f"com.gbwhatsapp.permission.{p}"
               for p in ("IDENTITY_VERIFICATION", "REGISTRATION", "MIGRATION_CONTENT_PROVIDER")}
UNUSED_PERMISSION = "android.permission.KILL_BACKGROUND_PROCESSES"  # no caller in any DEX or library
PROMO_HTML = {  # promo blocks of the mod's own pages; the credits themselves stay
    "assets/changelog.html": (r'<div class="link-container">.*?</div>\s*</div>', 1),
    "assets/changelog-ar.html": (r'<div class="link-container">.*?</div>\s*</div>', 1),
    "assets/credits.html": (r'<h2>(?:<font size="3">)?\s*<a href="https?://.*?</h2>', 2),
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

    owners, found, sites, fixed = {}, [], [], []

    def reference(match):
        if match[1].startswith("idx:"):  # const-string with a 16-bit index
            return reference(re.match("(.+)", match[1][4:]))[:4]
        if match[1].startswith('"'):
            ids = [i for i in range(u32(56)) if string(i) == match[1][1:-1]]
            assert len(ids) == 1, f"string not in pool: {match[1]}"
            return struct.pack("<I", ids[0]).hex()
        cls, method = match[1].split("->")
        method, _, params = method.partition("(")
        params = "(" + (params or "Ljava/lang/String;Ljava/lang/String;)")
        ids = [i for i in range(u32(88)) if string(u32(u32(92) + 8 * i + 4)) == method
               and type_name(u16(u32(92) + 8 * i)) == cls and descriptor(u16(u32(92) + 8 * i + 2)).startswith(params)]
        assert len(ids) == 1, f"ambiguous reference {match[1]}: {ids}"
        return struct.pack("<H", ids[0]).hex()

    renamed = RENAMED if name == "classes17.dex" else {}
    fixed_owners = {k.split("->")[0] for k in FIXED_IDS} if name == "classes17.dex" else ()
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
                rows = FIXED_IDS.get(f"{key[0]}->{key[1]}{descriptor(u16(entry + 2))}") if key[0] in fixed_owners else None
                if rows:
                    fixed.append((code, f"{key[0]}->{key[1]}{descriptor(u16(entry + 2))}", rows))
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
    if fixed:
        get_id = bytes.fromhex("7120" + reference(re.match("(.+)", "Lcom/whatsapp/yo/yo;->getID")))
        assert {f[1] for f in fixed} == set(FIXED_IDS), set(FIXED_IDS) - {f[1] for f in fixed}
    for code, method, rows in fixed:
        assert len(owners[code]) == 1, f"shared code item: {owners[code]}"
        for unit, label, kind, value in rows:
            at = code + 16 + 2 * unit
            old = bytes(d[at:at + 8])
            assert old[:4] == get_id and old[6] == 0x0A, f"no getID call in {method} at {unit:#x}"
            d[at:at + 8] = new = bytes([0x14, old[7]]) + struct.pack("<I", value) + bytes(2)  # const vX, #id ; nop
            changes.append({"file": name, "target": method, "offset": at, "old": old.hex(), "new": new.hex(),
                            "reason": f"{kind}/{label}: {PERF_CACHE}"})
    for old, new in renamed.items():  # the pool is sorted: the new name has to fit between the same neighbours
        i = next(i for i in range(u32(56)) if string(i) == old)
        assert len(old) == len(new) and string(i - 1) < new < string(i + 1), f"{new} breaks the order of the pool"
        at = uleb(d, u32(u32(60) + 4 * i))[1]
        d[at:at + len(new)] = new.encode()
        changes.append({"file": name, "target": old, "offset": at, "old": old, "new": new, "reason": WHY_BUBBLE})
    if found or sites or renamed:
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
        assert i not in INVITE or INVITE_TEXT.search(text), f"string {i} is not the invite text"
        if PROMO.search(text) or i in INVITE:
            d[first:o + size] = bytes(o + size - first)
            hits += 1
            changes.append({"file": "resources.arsc", "target": f"string {i}", "old": text, "new": "",
                            "reason": "ready-made promo text"})
    assert hits, "no promo text found"
    return bytes(d)


def patch_layout(name, original):
    """Give the promo and theme rows of the mod's settings screens a height of 0dp."""
    rows = {key: (row, why) for (key, row), why in HIDDEN_ROWS[name].items()}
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
            row, why = rows.get(u32(attrs[0x010100D0] + 16), ("", "")) if 0x010100D0 in attrs else ("", "")
            if row:
                at = attrs[0x010100F5]
                assert d[at + 15] == 0x10 and u32(at + 16) == 0xFFFFFFFE, "height is not wrap_content"
                d[at + 15] = 0x05
                struct.pack_into("<I", d, at + 16, 0)
                done.add(row)
                changes.append({"file": name, "target": row, "old": "layout_height=wrap_content",
                                "new": "layout_height=0", "reason": why})
        o += size
    assert done == {row for row, _ in rows.values()}, f"rows not found: {done}"
    return bytes(d)


def drop_elements(name, original, drop, old, reason, expected):
    """Remove whole elements, children included. String and resource pools keep their size."""
    d, o, keep, skip, depth, seen = original, 8, [original[:8]], None, 0, {}
    while o < len(d):
        kind, header, size = struct.unpack_from("<HHI", d, o)
        if kind == 0x0102:
            depth += 1
            ext = o + header
            attr, count = ext + struct.unpack_from("<H", d, ext + 8)[0], struct.unpack_from("<H", d, ext + 12)[0]
            values = {struct.unpack_from("<I", d, a + 4)[0]: struct.unpack_from("<I", d, a + 16)[0]
                      for a in range(attr, attr + 20 * count, 20)}
            found = next((k for k in drop if k in values.values()), None)
            seen[found] = seen.get(found, 0) + 1
            if skip is None and found and (found != 0x7F0B5AE6 or seen[found] == 2):
                skip = depth
                changes.append({"file": name, "target": drop[found], "old": old, "new": "", "reason": reason})
        if skip is None:
            keep.append(d[o:o + size])
        if kind == 0x0103:
            if skip == depth:
                skip = None
            depth -= 1
        o += size
    assert depth == 0 and {k: v for k, v in seen.items() if k} == expected, seen
    out = bytearray(b"".join(keep))
    struct.pack_into("<I", out, 4, len(out))
    return bytes(out)


def patch_title(name, original):
    old, new = (struct.pack("<I", i) for i in CLEAN_TITLE)
    assert original.count(old) == 1, "button title not found"
    changes.append({"file": name, "target": "clear_logs title", "old": f"@{CLEAN_TITLE[0]:#x}", "new": f"@{CLEAN_TITLE[1]:#x}",
                    "reason": "the button now clears the cache too"})
    return original.replace(old, new)


def patch_html(name, original):
    pattern, count = PROMO_HTML[name]
    text, hits = re.subn(pattern, "", original.decode("utf-8"), flags=re.S)
    assert hits == count and "href=" not in text, f"{name}: {hits} promo blocks removed"
    changes.append({"file": name, "target": "promo links", "count": hits, "reason": "links to the modder's sites and channels"})
    return text.encode("utf-8")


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
    disabled, renamed, receiver, guarded = set(), set(), "", []
    o = pool + start + u32(pool + u16(pool + 2) + 4 * index[UNUSED_PERMISSION]) + 2
    assert not flags & 0x100 and d[o:o + 16] == "android.".encode("utf-16-le"), "unexpected string pool encoding"
    d[o:o + 16] = "removed.".encode("utf-16-le")
    changes.append({"file": "AndroidManifest.xml", "target": "uses-permission", "old": UNUSED_PERMISSION,
                    "new": string(index[UNUSED_PERMISSION]), "reason": "permission no code uses"})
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
            for key in ("permission", "readPermission"):
                if key in attrs and string(u32(attrs[key] + 16)) in PERMISSIONS:
                    old = string(u32(attrs[key] + 16))
                    for at in (attrs[key] + 8, attrs[key] + 16):
                        struct.pack_into("<I", d, at, index[PERMISSIONS[old]])
                    guarded.append(name)
                    changes.append({"file": "AndroidManifest.xml", "target": name, "old": f"{key}={old}",
                                    "new": f"{key}={PERMISSIONS[old]}", "reason": "protected by a permission this app does not define"})
            if "name" in attrs and "enabled" in attrs and string(u32(attrs["name"] + 16)) in DISABLE:
                at, name = attrs["enabled"] + 16, string(u32(attrs["name"] + 16))
                assert u32(at) != 0
                struct.pack_into("<I", d, at, 0)
                disabled.add(name)
                changes.append({"file": "AndroidManifest.xml", "target": name, "old": "enabled=true", "new": "enabled=false",
                                "reason": "wakes the phone every 60 s after boot even with nothing scheduled"})
            if tag == "application":
                at = attrs["largeHeap"] + 16
                assert u32(at) == 0xFFFFFFFF, "largeHeap is not true"
                struct.pack_into("<I", d, at, 0)
                changes.append({"file": "AndroidManifest.xml", "target": tag, "old": "largeHeap=true", "new": "largeHeap=false",
                                "reason": "doubles the size limit of WhatsApp's image caches; the official app ships false"})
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
    assert len(guarded) == 6, f"components with a foreign permission: {guarded}"
    assert disabled == DISABLE, f"not found in manifest: {DISABLE - disabled}"
    assert done == UNEXPORT, f"not found in manifest: {UNEXPORT - done}"
    return bytes(d)


matched = set()
assert len(FILES) == 111, f"brand/res has {len(FILES)} files"
with zipfile.ZipFile(source) as zin, zipfile.ZipFile(target, "w") as zout:
    names = zin.namelist()
    assert len(names) == len(set(names)), "duplicate ZIP entries"
    assert set(FILES) <= set(names), set(FILES) - set(names)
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
            body = add_components(brand_manifest(patch_manifest(body), changes), changes)
        elif name == "resources.arsc":
            body = brand_resources(patch_resources(body), changes, feature_text)
        elif name in HIDDEN_ROWS:
            body = patch_layout(name, body)
        elif name == HOME:
            body = drop_elements(name, body, HOME_DROP, "inflated and never shown", OPEN_HOME,
                                 {**dict.fromkeys(HOME_DROP, 1), 0x7F0B5AE6: 2})
        elif name == CHAT:
            body = drop_elements(name, body, CHAT_DROP, "inflated on every chat", MENU, dict.fromkeys(CHAT_DROP, 1))
        elif name == "res/xml/Abo_Saleh_Clear.xml":
            body = patch_title(name, body)
        elif name.startswith("res/xml/"):
            body = feature_screen(name, body, changes)
            if name == PRIVACY:
                body = arrange(name, body, changes)
        elif name in PROMO_HTML:
            body = patch_html(name, body)
        elif name in FILES:
            body = open(FILES[name], "rb").read()
            changes.append({"file": name, "target": "whole file", "reason": WHY_ICON})
        elif name.startswith("res/drawable") and name.endswith(".xml"):
            body = brand_drawable(name, body, changes)
        elif profile_dir and name in ("assets/dexopt/baseline.prof", "assets/dexopt/baseline.profm"):
            body = open(f"{profile_dir}/{name.rsplit('/', 1)[1]}", "rb").read()
            changes.append({"file": name, "target": "whole file", "reason": "compile profile rebuilt for the current DEX files"})
        if name in LAYOUTS:
            body = brand_layout(name, body, changes)
        if name == SWITCH:
            body = switch(name, body, changes)
        if name in VIEWS:
            body = add_view(name, body, changes)
        entry = zipfile.ZipInfo(name, (1980, 1, 1, 0, 0, 0))
        entry.compress_type, entry.external_attr = info.compress_type, info.external_attr
        zout.writestr(entry, body, compresslevel=9)
    assert DEX not in names and "classes17.dex" in names, "the DEX number is not the next one"
    entry = zipfile.ZipInfo(DEX, (1980, 1, 1, 0, 0, 0))
    entry.compress_type, entry.external_attr = (getattr(zin.getinfo("classes17.dex"), k) for k in ("compress_type", "external_attr"))
    zout.writestr(entry, open(os.path.join(RES, DEX), "rb").read(), compresslevel=9)
    for name in ASSETS:
        assert name not in names, name
        entry = zipfile.ZipInfo(name, (1980, 1, 1, 0, 0, 0))
        entry.external_attr = zin.getinfo("classes17.dex").external_attr
        zout.writestr(entry, open(os.path.join(RES, name), "rb").read())
        changes.append({"file": name, "target": "whole file", "old": "", "new": "wallpaper", "reason": WHY_STRIPS})
    if profile_dir:
        entry = zipfile.ZipInfo(PROFILE15, (1980, 1, 1, 0, 0, 0))
        entry.external_attr = zin.getinfo("classes17.dex").external_attr
        zout.writestr(entry, open(f"{profile_dir}/baseline15.prof", "rb").read())
        changes.append({"file": PROFILE15, "target": "whole file", "old": "", "new": "compile profile for Android 15", "reason": PERF_PROFILE})
    changes.append({"file": DEX, "target": "whole file", "old": "", "new": "inari.*", "reason": WHY_STRIPS})
targets = set(METHODS) | set(SITES)
assert matched == targets, f"methods not found: {targets - matched}"
json.dump(changes, open(log_path, "w", encoding="utf-8"), indent=1, ensure_ascii=False)
print(len(changes), "changes applied")
