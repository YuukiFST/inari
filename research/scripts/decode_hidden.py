"""Decode the URL obfuscation schemes seen in the modder's decompiled code.

Usage: python -I decode_hidden.py <decompiled-sources-dir>
Schemes: nested Base64 (dbsf), hex strings, and the TTR "Enzy" hex + base-N pairs.
"""
import base64
import pathlib
import re
import sys

root = pathlib.Path(sys.argv[1])
NESTED = re.compile(r'dbsf\("([^"]+)", *(\d+)\)')
HEX = re.compile(r'"((?:[0-9A-Fa-f]{2}){12,})"')


def nested(text, depth):
    for _ in range(depth):
        text = base64.b64decode(text).decode("utf-8", "replace")
    return text


def enzy(text):
    raw = bytes.fromhex(text[:-4]).decode("latin-1")
    base = ord(raw[0]) - 65
    pairs = raw[1:]
    return "".join(chr((ord(pairs[i]) - 65) * base + ord(pairs[i + 1]) - 65)
                   for i in range(0, len(pairs) - 1, 2))


def printable(text):
    return len(text) > 5 and all(32 <= ord(c) < 127 for c in text)


found = set()
for path in root.rglob("*.java"):
    source = path.read_text(encoding="utf-8", errors="replace")
    where = path.relative_to(root).as_posix()
    for text, depth in NESTED.findall(source):
        found.add((where, "base64x" + depth, nested(text, int(depth))))
    if where == "com/whatsapp/yo/j1.java":
        for text in re.findall(r' l = "([^"]+)"', source):
            found.add((where, "base64x3", nested(text, 3)))
    for text in HEX.findall(source):
        plain = bytes.fromhex(text).decode("latin-1")
        if printable(plain) and "/" in plain:
            found.add((where, "hex", plain))
        try:
            decoded = enzy(text)
        except (ValueError, IndexError):
            continue
        if printable(decoded) and "://" in decoded:
            found.add((where, "enzy", decoded))
for row in sorted(found):
    print("\t".join(row))
