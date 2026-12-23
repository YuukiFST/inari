"""Find which classes invoke methods of, instantiate, or declare in layouts a class prefix.

Usage: python -I xref.py <apk> <prefix> [<prefix> ...]   prefix like Lcom/mod/libs/
Prints cross-prefix callers only, plus res/ entries that name the class. Static parsing only.
"""
import collections
import re
import struct
import sys
import zipfile

apk, prefixes = sys.argv[1], sys.argv[2:]
# Instruction widths in 16-bit code units, indexed by opcode (Dalvik bytecode spec).
WIDTH = [1] * 256
for lo, hi, w in [(0x02, 0x02, 2), (0x03, 0x03, 3), (0x05, 0x05, 2), (0x06, 0x06, 3),
                  (0x08, 0x08, 2), (0x09, 0x09, 3), (0x13, 0x13, 2), (0x14, 0x14, 3),
                  (0x15, 0x16, 2), (0x17, 0x17, 3), (0x18, 0x18, 5), (0x19, 0x1A, 2),
                  (0x1B, 0x1B, 3), (0x1C, 0x1C, 2), (0x1F, 0x20, 2), (0x22, 0x23, 2),
                  (0x24, 0x26, 3), (0x29, 0x29, 2), (0x2A, 0x2C, 3), (0x2D, 0x3D, 2),
                  (0x44, 0x6D, 2), (0x6E, 0x72, 3), (0x74, 0x78, 3), (0x90, 0xAF, 2),
                  (0xD0, 0xE2, 2), (0xFA, 0xFB, 4), (0xFC, 0xFD, 3), (0xFE, 0xFF, 2)]:
    for op in range(lo, hi + 1):
        WIDTH[op] = w


def uleb(b, o):
    r = s = 0
    while True:
        c = b[o]
        o += 1
        r |= (c & 127) << s
        if c < 128:
            return r, o
        s += 7


def scan(d, hits):
    u32 = lambda o: struct.unpack_from("<I", d, o)[0]
    u16 = lambda o: struct.unpack_from("<H", d, o)[0]
    so, to, mo = u32(60), u32(68), u32(92)

    def string(i):
        _, o = uleb(d, u32(so + 4 * i))
        return d[o:d.index(b"\0", o)].decode("utf-8", "replace")

    types = [string(u32(to + 4 * i)) for i in range(u32(64))]
    wanted_t = {i: t for i, t in enumerate(types) if t.startswith(tuple(prefixes))}
    if not wanted_t:
        return
    wanted_m = {}
    for i in range(u32(88)):
        c = u16(mo + 8 * i)
        if c in wanted_t:
            wanted_m[i] = f"{types[c]}->{string(u32(mo + 8 * i + 4))}"
    for i in range(u32(96)):
        base = u32(100) + 32 * i
        owner, data = types[u32(base)], u32(base + 24)
        if not data or owner.startswith(tuple(prefixes)):
            continue
        sf, o = uleb(d, data)
        inf, o = uleb(d, o)
        dm, o = uleb(d, o)
        vm, o = uleb(d, o)
        for _ in range(2 * (sf + inf)):
            _, o = uleb(d, o)
        for count in (dm, vm):
            m = 0
            for _ in range(count):
                diff, o = uleb(d, o)
                _, o = uleb(d, o)
                code, o = uleb(d, o)
                m += diff
                if not code:
                    continue
                pc, end = code + 16, code + 16 + 2 * u32(code + 12)
                while pc < end:
                    op = d[pc]
                    if op == 0 and d[pc + 1] in (1, 2, 3):
                        kind, size = d[pc + 1], u16(pc + 2)
                        units = {1: size * 2 + 4, 2: size * 4 + 2}.get(kind)
                        pc += 2 * (units or (u32(pc + 4) * size + 1) // 2 + 4)
                        continue
                    target = None
                    if 0x6E <= op <= 0x78 and op != 0x73:
                        target = wanted_m.get(u16(pc + 2))
                    elif op == 0x22 and u16(pc + 2) in wanted_t:
                        target = "new " + wanted_t[u16(pc + 2)]
                    if target:
                        hits[(target, f"{owner}->{string(u32(mo + 8 * m + 4))}")] += 1
                    pc += 2 * WIDTH[op]


hits = collections.Counter()
with zipfile.ZipFile(apk) as z:
    for name in z.namelist():
        if re.fullmatch(r"classes\d*\.dex", name):
            scan(z.read(name), hits)
        elif name.startswith("res/") and name.endswith(".xml"):
            blob = z.read(name)
            for p in prefixes:
                dotted = p[1:].replace("/", ".")
                if dotted.encode() in blob or dotted.encode("utf-16-le") in blob:
                    hits[(p, "LAYOUT " + name)] += 1
for (target, caller), n in sorted(hits.items()):
    print(f"{target}\t<- {caller}\t{n}")
print("total", len(hits))
