"""Triage recovered native methods: which ones collect data, which ones send, which ones do both.

Usage: python -I triage_native.py <index.txt>
"""
import collections
import sys

SOURCES = {
    "device-id": ("android_id", "getDeviceId", "getSubscriberId", "getImei", "getSerial"),
    "phone/account": ("getLine1Number", "registration_jid", "getCurrentNumberJid", "getAccounts"),
    "telephony": ("TelephonyManager",),
    "messages": ("msgstore", "message_ftsv2_content", "getMessage", "getFMessage"),
    "contacts": ("getContactName", "ContactsContract"),
    "files": ("getExternalStorage", "FileInputStream"),
    "sensors": ("MediaRecorder", "AudioRecord", "getLastKnownLocation", "ClipboardManager"),
}
SINKS = {
    "network": ("openConnection", "java/net/URL", "okhttp3/", "java/net/Socket", "getOutputStream",
                "HttpURLConnection", "openStream"),
    "browser/link": ("android.intent.action.VIEW", "openLink"),
    "webview": ("loadUrl", "android/webkit"),
    "sms": ("SmsManager",),
    "install/exec": ("DexClassLoader", "PathClassLoader", "getRuntime", "package-archive", "loadLibrary"),
    "kill": ("killProcess", "finishAffinity", "java/lang/System | exit"),
}


def match(table, text):
    return [k for k, words in table.items() if any(w in text for w in words)]


def url_like(part):
    if part.startswith("68747470"):
        return bytes.fromhex(part).decode("latin-1")
    return part if "://" in part else None


rows = [l.rstrip("\n").split("\t") for l in open(sys.argv[1], encoding="utf-8")]
summary = collections.Counter()
for row in rows:
    addr, name, text = row[0], row[1], row[2] if len(row) > 2 else ""
    sources, sinks = match(SOURCES, text), match(SINKS, text)
    urls = [u for u in map(url_like, text.split(" | ")) if u]
    if sources and any(s in ("network", "webview", "sms") for s in sinks):
        kind = "BOTH"
    elif sinks or urls:
        kind = "SINK"
    elif sources:
        kind = "SOURCE"
    else:
        kind = "neutral"
    summary[kind] += 1
    if kind != "neutral":
        print(kind, addr, name[:110], "| src", sources, "| sink", sinks, "|", urls)
print(dict(summary))
