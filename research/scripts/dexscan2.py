"""Static DEX inventory: classes, strings, URLs, and which class/method uses each string.

Usage: python -I dexscan2.py <apk> <outdir>
Never executes the APK; only parses bytes.
"""
import collections
import json
import os
import re
import struct
import sys
import zipfile

apk, out = sys.argv[1:3]
os.makedirs(out, exist_ok=True)
URL = re.compile(r"(?:https?|wss?)://[^\s\"'<>]+")


def uleb(b, o):
    r = s = 0
    while True:
        c = b[o]
        o += 1
        r |= (c & 127) << s
        if c < 128:
            return r, o
        s += 7


def write(name, lines):
    with open(os.path.join(out, name), "w", encoding="utf-8", errors="replace") as f:
        f.write("\n".join(lines))


classes, strings = {}, collections.defaultdict(set)
with zipfile.ZipFile(apk) as z:
    for n in z.namelist():
        if not re.fullmatch(r"classes\d*\.dex", n):
            continue
        d = z.read(n)
        sn, so = struct.unpack_from("<II", d, 56)
        _, to = struct.unpack_from("<II", d, 64)
        cn, co = struct.unpack_from("<II", d, 96)
        table = []
        for i in range(sn):
            o = struct.unpack_from("<I", d, so + 4 * i)[0]
            _, o = uleb(d, o)
            table.append(d[o:d.index(b"\0", o)].decode("utf-8", "replace"))
        for s in table:
            strings[s].add(n)
        for i in range(cn):
            t = struct.unpack_from("<I", d, co + 32 * i)[0]
            name = table[struct.unpack_from("<I", d, to + 4 * t)[0]]
            classes[name[1:-1].replace("/", ".")] = n

urls = {m for s in strings for m in URL.findall(s)}
hosts = {re.sub(r"^\w+://", "", u).split("/")[0].lower() for u in urls}
packages = collections.Counter(
    ".".join(c.split(".")[:3]) for c in classes if c.count(".") >= 2)
write("classes.txt", [f"{c}\t{n}" for c, n in sorted(classes.items())])
write("strings.txt", [f"{json.dumps(s, ensure_ascii=False)}\t{','.join(sorted(v))}"
                      for s, v in sorted(strings.items())])
write("urls.txt", sorted(urls))
write("hosts.txt", sorted(hosts))
write("packages.txt", [f"{k}\t{v}" for k, v in packages.most_common()])
print(len(classes), "classes;", len(strings), "strings;", len(urls), "urls;", len(hosts), "hosts")
