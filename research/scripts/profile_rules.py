"""Translate the stale baseline profile of the mod into rules for its current DEX files.

Usage: python -I profile_rules.py <original.apk> <calls.tsv> <rules-out.txt>
calls.tsv: "dex <tab> caller <tab> callee" lines taken from dexdump -d.
The mod inserted method and type references, which shifted every index after them.
A profile marks a method the same way in every DEX that refers to it, so the inserted
references are found by making the marks agree across files; conflicts are reported.
"""
import struct
import sys
import zipfile

sys.path.insert(0, __file__.replace("\\", "/").rsplit("/", 1)[0])
from profile_check import read  # noqa: E402

MOD = ("Labu9aleh/", "Lcom/whatsapp/yo/", "Lcom/whatsapp/youbasha/", "Lcom/abu9alehB58/", "Lcom/mod/", "Lnp/dcc/", "Lrc/whatsapp/")


def uleb(b, o):
    r = s = 0
    while True:
        c = b[o]
        o += 1
        r |= (c & 127) << s
        if c < 128:
            return r, o
        s += 7


class Dex:
    def __init__(self, d):
        self.d = d
        u32 = lambda o: struct.unpack_from("<I", d, o)[0]
        self.strings, self.types = [], []
        for i in range(u32(56)):
            _, o = uleb(d, u32(u32(60) + 4 * i))
            self.strings.append(d[o:d.index(0, o)].decode("utf-8", "replace"))
        self.types = [self.strings[u32(u32(68) + 4 * i)] for i in range(u32(64))]
        self.protos = []
        for i in range(u32(72)):
            _, ret, params = struct.unpack_from("<III", d, u32(76) + 12 * i)
            names = [self.types[t] for t in struct.unpack_from(f"<{u32(params)}H", d, params + 4)] if params else []
            self.protos.append("(" + "".join(names) + ")" + self.types[ret])
        self.methods = []
        for i in range(u32(88)):
            c, p, n = struct.unpack_from("<HHI", d, u32(92) + 8 * i)
            self.methods.append((self.types[c], self.strings[n], self.protos[p]))
        self.defined, self.code = set(), {}
        for i in range(u32(96)):
            base = u32(100) + 32 * i
            self.defined.add(self.types[u32(base)])
            o = u32(base + 24)
            if not o:
                continue
            n = []
            for _ in range(4):
                v, o = uleb(d, o)
                n.append(v)
            for _ in range(2 * (n[0] + n[1])):
                _, o = uleb(d, o)
            for count in n[2:]:
                m = 0
                for _ in range(count):
                    diff, o = uleb(d, o)
                    _, o = uleb(d, o)
                    code, o = uleb(d, o)
                    m += diff
                    if code:
                        self.code[m] = code


def parse(body, dexes, o):
    for d in dexes:
        end, hot, m = o + d["hot"], [], 0
        while o < end:
            diff, caches = struct.unpack_from("<HH", body, o)
            o += 4
            m += diff
            hot.append(m)
            for _ in range(caches):
                kind = body[o + 2]
                o += 3
                if kind not in (6, 7):          # missing types, megamorphic
                    for _ in range(kind):
                        n = body[o + 1]
                        o += 2 + 2 * n
        assert o == end
        classes, c = [], 0
        for _ in range(d["classes"]):
            c += struct.unpack_from("<H", body, o)[0]
            o += 2
            classes.append(c)
        n = d["methods"]
        size = (2 * n + 7) // 8
        bits = int.from_bytes(body[o:o + size], "little")
        o += size
        startup = {i for i in range(n) if bits >> i & 1}
        post = {i for i in range(n) if bits >> (n + i) & 1}
        yield d, set(hot), startup, post, classes
    assert o == len(body)


INF = 10 ** 9


def align(size, old, mismatch, inserted):
    """Choose which size - old entries were inserted, minimising mismatches. Returns the kept indexes."""
    k = size - old
    best, back = [0] + [INF] * k, []
    for i in range(size):
        row, choice, cost = [INF] * (k + 1), bytearray(k + 1), inserted(i)
        for j in range(max(0, i - old), min(k, i) + 1):
            if best[j] < INF and i - j < old:
                row[j] = best[j] + mismatch(i, i - j)
            if j and best[j - 1] + cost < row[j]:
                row[j], choice[j] = best[j - 1] + cost, 1
        back.append(choice)
        best = row
    removed, j = set(), k
    for i in range(size - 1, -1, -1):
        if back[i][j]:
            removed.add(i)
            j -= 1
    return [i for i in range(size) if i not in removed]


if __name__ == "__main__":
    stale_apk, calls_path, out = sys.argv[1:4]
    with zipfile.ZipFile(stale_apk) as apk:
        _, body, dexes, o = read(apk)
        data = {d["name"].split("!")[-1]: (d, h, s, p, c) for d, h, s, p, c in parse(body, dexes, o)}
        dex = {n: Dex(apk.read(n)) for n in [*data, "classes17.dex"]}
    anywhere = set().union(*(x.defined for x in dex.values()))
    mod = lambda name: name.startswith(MOD)
    surplus = lambda n: len(dex[n].methods) - data[n][0]["methods"] - sum(mod(m[0]) for m in dex[n].methods)
    votes, conflicts, compared = {}, 0, 0
    for name in sorted(data, key=surplus):       # exact files first: they teach the flags of shared methods
        d, hot, startup, post, _ = data[name]
        methods = dex[name].methods
        flag = [(i in hot) | (i in startup) << 1 | (i in post) << 2 for i in range(d["methods"])]
        known = {m: max(v, key=v.get) for m, v in votes.items()}

        def mismatch(new, old):
            m = methods[new]
            if m in known:
                return 5 * (known[m] != flag[old]) + 5 * mod(m[0])
            return 5 * (mod(m[0]) or bool(flag[old] and m[0] not in anywhere))

        kept = align(len(methods), d["methods"], mismatch, lambda i: 0 if mod(methods[i][0]) else 3)
        for old, new in enumerate(kept):
            m = methods[new]
            if m in known and (flag[old] or known[m]):
                compared += 1
                conflicts += known[m] != flag[old]
            weight = 3 if new in dex[name].code else 1   # the defining file decides a tie
            v = votes.setdefault(m, {})
            v[flag[old]] = v.get(flag[old], 0) + weight
    flags = {m: max(v, key=v.get) for m, v in votes.items()}
    flags = {m: f for m, f in flags.items() if f and m[0] in anywhere}
    classes, lost = set(), 0
    for name, (d, *_, used) in data.items():
        types, used = dex[name].types, set(used)
        inserted = sum(mod(t) for t in types)
        best = None
        for k in range(max(0, inserted - 6), inserted + 1):
            kept = align(len(types), len(types) - k, lambda n, o: 5 * (o in used and types[n] not in dex[name].defined) + mod(types[n]) * 0.1,
                         lambda i: 0 if mod(types[i]) else 12)
            wrong = sum(types[kept[c]] not in dex[name].defined for c in used if c < len(kept)) + sum(c >= len(kept) for c in used)
            if best is None or wrong <= best[0]:
                best = wrong, kept
        lost += best[0]
        classes |= {types[best[1][c]] for c in used if c < len(best[1])}
    classes &= anywhere
    meta_methods, meta_classes = len(flags), len(classes)

    # Mod code reached from hot code runs just as often, and never had a profile.
    mod_dex, graph = dex["classes17.dex"], {}
    with_code = {mod_dex.methods[i] for i in mod_dex.code}
    split = lambda text: (text.split(";.", 1)[0] + ";", *text.split(";.", 1)[1].split(":", 1))
    for line in open(calls_path, encoding="utf-8", errors="replace"):
        part = line.rstrip("\n").split("\t")
        if len(part) == 3 and part[2].startswith("L"):
            head, desc = part[1].split(":", 1)
            cls, method = head.rsplit(".", 1)
            graph.setdefault(("L" + cls.replace(".", "/") + ";", method, desc), []).append(split(part[2]))
    todo = [(m, f) for m, f in flags.items() if m not in with_code]
    while todo:
        m, f = todo.pop()
        for callee in graph.get(m, ()):
            if callee in with_code and flags.get(callee, 0) | f != flags.get(callee, 0):
                flags[callee] = flags.get(callee, 0) | f
                classes.add(callee[0])
                todo.append((callee, flags[callee]))
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        for (c, n, p), v in sorted(flags.items()):
            f.write(("H" if v & 1 else "") + ("S" if v & 2 else "") + ("P" if v & 4 else "") + f"{c}->{n}{p}\n")
        f.writelines(c + "\n" for c in sorted(classes))
    print(f"marked references compared across files: {compared}, conflicts: {conflicts}")
    print(f"methods: {meta_methods} from the original profile, {len(flags) - meta_methods} added from the mod")
    print(f"classes: {meta_classes} from the original profile, {len(classes) - meta_classes} added, {lost} not mapped")
