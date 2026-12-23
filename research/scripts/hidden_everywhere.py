"""Search every DEX string, asset and native library for encoded URLs (hex, nested Base64, reversed).

Usage: python -I hidden_everywhere.py <apk> <strings.txt>
"""
import base64
import binascii
import json
import re
import sys
import zipfile

apk, strings_file = sys.argv[1:3]
URL = re.compile(r"(?:https?|wss?|ftp)://[\w.-]+[^\s\"'<>]*")


def layers(text, depth=0):
    if depth > 5:
        return
    if text[::-1].startswith(("http://", "https://")):
        yield "reversed", text[::-1]
    if len(text) >= 16 and len(text) % 2 == 0 and re.fullmatch(r"[0-9A-Fa-f]+", text):
        plain = bytes.fromhex(text).decode("latin-1")
        if URL.search(plain):
            yield "hex", plain
    if len(text) >= 12 and re.fullmatch(r"[A-Za-z0-9+/_-]+={0,2}", text):
        try:
            raw = base64.urlsafe_b64decode(text.replace("+", "-").replace("/", "_") + "=" * (-len(text) % 4))
            plain = raw.decode("ascii")
        except (binascii.Error, UnicodeDecodeError, ValueError):
            return
        if URL.search(plain):
            yield f"base64x{depth + 1}", plain
        elif plain.isprintable():
            yield from layers(plain, depth + 1)


print("== encoded URLs in DEX strings")
for line in open(strings_file, encoding="utf-8"):
    text, _, where = line.rstrip("\n").rpartition("\t")
    try:
        value = json.loads(text)
    except ValueError:
        continue
    for scheme, plain in layers(value):
        print(scheme, where, plain[:150])

print("== plain/encoded URLs in assets and mod native libraries")
seen = set()
with zipfile.ZipFile(apk) as z:
    for name in z.namelist():
        if not (name.startswith("assets/") or name.startswith("lib/arm64")):
            continue
        for token in re.findall(rb"[\x21-\x7e]{12,4000}", z.read(name)):
            token = token.decode("ascii")
            found = [("plain", m) for m in URL.findall(token)] + list(layers(token))
            for scheme, plain in found:
                host = URL.search(plain).group(0).split("/")[2].lower()
                if (name, host) not in seen:
                    seen.add((name, host))
                    print(scheme, name, plain[:130])
