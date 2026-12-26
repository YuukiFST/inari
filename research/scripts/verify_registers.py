"""Check register flow in every method that differs between two APKs, the way ART's verifier would reject it.

Usage: python -I verify_registers.py <original.apk> <clean.apk>
Tracks each register as undefined, primitive, half of a wide pair, or reference with its class, through
every branch, switch and exception handler. Fails on an undefined or wrong-kind read, an orphan
move-result, a jump into the middle of an instruction, a call whose argument kinds or out-size do not
match, or execution past the end. Assignments between unrelated app classes are not checked.
"""
import re
import struct
import sys
import zipfile

sys.path.insert(0, __file__.replace("\\", "/").rsplit("/", 1)[0])
from brand_edits import RENAMED  # noqa: E402
from profile_rules import Dex, uleb  # noqa: E402

UNDEF, PRIM, LOW, HIGH = "undefined", "primitive", "wide-low", "wide-high"
WIDTH = [1] * 256
for lo, hi, w in [(2, 2, 2), (3, 3, 3), (5, 5, 2), (6, 6, 3), (8, 8, 2), (9, 9, 3), (0x13, 0x13, 2), (0x14, 0x14, 3),
                  (0x15, 0x16, 2), (0x17, 0x17, 3), (0x18, 0x18, 5), (0x19, 0x1A, 2), (0x1B, 0x1B, 3), (0x1C, 0x1C, 2),
                  (0x1F, 0x20, 2), (0x22, 0x23, 2), (0x24, 0x26, 3), (0x29, 0x29, 2), (0x2A, 0x2C, 3), (0x2D, 0x3D, 2),
                  (0x44, 0x6D, 2), (0x6E, 0x72, 3), (0x74, 0x78, 3), (0x90, 0xAF, 2), (0xD0, 0xE2, 2)]:
    for op in range(lo, hi + 1):
        WIDTH[op] = w
# Opcodes that can throw, the only ones ART follows into a handler.
THROWS = {*range(0x1A, 0x28), *range(0x44, 0x73), *range(0x74, 0x79), 0x93, 0x94, 0x9E, 0x9F, 0xB3, 0xB4, 0xBE, 0xBF, 0xD3, 0xD4,
          0xDB, 0xDC}
MEMBER = ["I", "W", "L", "I", "I", "I", "I"]  # iget, -wide, -object, -boolean, -byte, -char, -short


def kind(descriptor):
    return "V" if descriptor == "V" else "W" if descriptor in "JD" else "L" if descriptor[0] in "L[" else "I"


def arguments(proto):
    return re.findall(r"\[*(?:L[^;]+;|[A-Z])", proto[1:proto.index(")")])


def merge(a, b):
    if a == b:
        return a
    if isinstance(a, tuple) and isinstance(b, tuple):
        return ("ref", None)
    if {a, b} <= {PRIM, "zero"}:
        return PRIM
    if "zero" in (a, b):
        other = b if a == "zero" else a
        return other if isinstance(other, tuple) else UNDEF
    return UNDEF


class Method:
    def __init__(self, dex, index, at):
        self.dex, self.d, self.index = dex, dex.d, index
        self.u16 = lambda o: struct.unpack_from("<H", dex.d, o)[0]
        self.u32 = lambda o: struct.unpack_from("<I", dex.d, o)[0]
        self.regs, self.ins, self.outs, self.tries = (self.u16(at + 2 * i) for i in range(4))
        self.base, self.size = at + 16, self.u32(at + 12)
        self.cls, self.name, self.proto = dex.methods[index]

    def fail(self, pc, why):
        raise AssertionError(f"{self.cls}->{self.name}{self.proto} @{pc:#x}: {why}")

    def layout(self):
        starts, payloads, pc = set(), set(), 0
        while pc < self.size:
            o = self.base + 2 * pc
            if self.d[o] == 0 and self.d[o + 1] in (1, 2, 3):
                n, tag = self.u16(o + 2), self.d[o + 1]
                payloads.add(pc)
                pc += {1: n * 2 + 4, 2: n * 4 + 2}.get(tag) or (self.u32(o + 4) * n + 1) // 2 + 4
            else:
                starts.add(pc)
                pc += WIDTH[self.d[o]]
        assert pc == self.size, "code does not end on an instruction"
        return starts, payloads

    def handlers(self):
        out, table = [], self.base + 2 * self.size + (2 if self.size % 2 and self.tries else 0)
        for i in range(self.tries):
            start, count, off = self.u32(table + 8 * i), self.u16(table + 8 * i + 4), self.u16(table + 8 * i + 6)
            n, o = uleb(self.d, table + 8 * self.tries + off)
            signed = n - 128 if n & 64 and n < 128 else n
            targets = []
            for _ in range(abs(signed)):
                _, o = uleb(self.d, o)
                target, o = uleb(self.d, o)
                targets.append(target)
            if signed <= 0:
                targets.append(uleb(self.d, o)[0])
            out.append((start, start + count, targets))
        return out

    def run(self, static):
        starts, payloads = self.layout()
        tries = self.handlers()
        for lo, hi, targets in tries:  # ART rejects the whole class if one of these falls inside an instruction
            for at in (lo, hi, *targets):
                if at not in starts and at not in payloads and at != self.size:
                    self.fail(at, "try block or handler does not start or end on an instruction")
        state, r = [UNDEF] * self.regs, self.regs - self.ins
        for descriptor in ([] if static else [self.cls]) + arguments(self.proto):
            k = kind(descriptor)
            state[r] = ("ref", descriptor) if k == "L" else LOW if k == "W" else PRIM
            if k == "W":
                state[r + 1] = HIGH
            r += 2 if k == "W" else 1
        assert r == self.regs, "argument registers do not match ins_size"
        seen, todo = {}, [(0, state, None)]
        while todo:
            pc, state, result = todo.pop()
            if pc not in starts:
                self.fail(pc, "jump outside an instruction")
            old = seen.get(pc)
            merged = state if old is None else [merge(a, b) for a, b in zip(old[0], state)]
            if old is not None and merged == old[0] and result == old[1]:
                continue
            seen[pc] = (merged, result)
            for lo, hi, targets in tries:
                if lo <= pc < hi and self.d[self.base + 2 * pc] in THROWS:
                    todo += [(t, list(merged), "exception") for t in targets]
            todo += self.step(pc, list(merged), result, starts, payloads)
        return len(seen), sorted(starts - set(seen))

    def step(self, pc, s, result, starts, payloads):
        d, o = self.d, self.base + 2 * pc
        op, aa, a, b = d[o], d[o + 1], d[o + 1] & 15, d[o + 1] >> 4
        after = pc + WIDTH[op]
        signed = lambda v, n: v - (1 << n) if v >> (n - 1) else v

        def read(r, want):
            v = s[r]
            good = {"I": v in (PRIM, "zero"), "L": isinstance(v, tuple) or v == "zero", "W": v == LOW and s[r + 1] == HIGH,
                    "A": v in (PRIM, "zero") or isinstance(v, tuple)}[want]
            if not good:
                self.fail(pc, f"v{r} is {v}, needs {want} (opcode {op:#x})")
            return v

        def write(r, value):
            if r >= self.regs:
                self.fail(pc, f"v{r} out of range")
            if s[r] == HIGH and r:
                s[r - 1] = UNDEF
            if s[r] == LOW:
                s[r + 1] = UNDEF
            s[r] = value
            if value == LOW:
                if s[r + 1] == LOW:
                    s[r + 2] = UNDEF
                s[r + 1] = HIGH

        def put(r, k, cls=None):
            write(r, {"I": PRIM, "W": LOW, "L": ("ref", cls)}[k])

        nxt = [(after, s, None)]
        if op in (0x0A, 0x0B, 0x0C):
            want = {0x0A: "I", 0x0B: "W", 0x0C: "L"}[op]
            if not result or result == "exception" or kind(result) != want:
                self.fail(pc, f"move-result after {result}")
            put(aa, want, result)
        elif op == 0x0D:
            if result != "exception":
                self.fail(pc, "move-exception outside a handler")
            put(aa, "L")
        elif op == 0:
            pass
        elif op in range(1, 10):
            want = "IWL"[(op - 1) // 3]
            form = (op - 1) % 3
            dst, src = ((a, b), (aa, self.u16(o + 2)), (self.u16(o + 2), self.u16(o + 4)))[form]
            value = read(src, want)
            write(dst, value)
        elif op == 0x0E:
            if not self.proto.endswith(")V"):
                self.fail(pc, "return-void in a method with a result")
            return []
        elif op in (0x0F, 0x10, 0x11):
            want = {0x0F: "I", 0x10: "W", 0x11: "L"}[op]
            if kind(self.proto.split(")")[1]) != want:
                self.fail(pc, "return kind")
            read(aa, want)
            return []
        elif op in (0x12, 0x13, 0x14, 0x15):
            r = a if op == 0x12 else aa
            zero = (b if op == 0x12 else self.u32(o + 2) if op == 0x14 else self.u16(o + 2)) == 0
            write(r, "zero" if zero else PRIM)
        elif op in range(0x16, 0x1A):
            put(aa, "W")
        elif op in (0x1A, 0x1B, 0x1C):
            put(aa, "L", "Ljava/lang/Class;" if op == 0x1C else "Ljava/lang/String;")
        elif op in (0x1D, 0x1E, 0x27):
            read(aa, "L")
            if op == 0x27:
                return []
        elif op == 0x1F:
            read(aa, "L")
            put(aa, "L", self.dex.types[self.u16(o + 2)])
        elif op in (0x20, 0x21):
            read(b, "L")
            put(a, "I")
        elif op == 0x22:
            put(aa, "L", self.dex.types[self.u16(o + 2)])
        elif op == 0x23:
            read(b, "I")
            put(a, "L", self.dex.types[self.u16(o + 2)])
        elif op == 0x24:
            array, g = self.dex.types[self.u16(o + 2)], self.u16(o + 4)
            for r in [g & 15, g >> 4 & 15, g >> 8 & 15, g >> 12, a][:b]:
                read(r, kind(array[1:]))
            nxt = [(after, s, array)]
        elif op in (0x28, 0x29, 0x2A):
            delta = signed(aa, 8) if op == 0x28 else signed(self.u16(o + 2), 16) if op == 0x29 else signed(self.u32(o + 2), 32)
            return [(pc + delta, s, None)]
        elif op in (0x26, 0x2B, 0x2C):
            read(aa, "L" if op == 0x26 else "I")
            table = pc + signed(self.u32(o + 2), 32)
            if table not in payloads:
                self.fail(pc, "missing payload")
            if op != 0x26:
                p = self.base + 2 * table
                n = self.u16(p + 2)
                first = p + (8 if op == 0x2B else 4 + 4 * n)
                nxt += [(pc + signed(self.u32(first + 4 * i), 32), list(s), None) for i in range(n)]
        elif op in range(0x2D, 0x32):
            want = "I" if op < 0x2F else "W"
            read(d[o + 2], want)
            read(d[o + 3], want)
            put(aa, "I")
        elif op in range(0x32, 0x3E):
            regs = (a, b) if op < 0x38 else (aa,)
            for r in regs:
                read(r, "A" if op in (0x32, 0x33, 0x38, 0x39) else "I")
            nxt.append((pc + signed(self.u16(o + 2), 16), list(s), None))
        elif op in range(0x44, 0x52):
            get = op < 0x4B
            k = MEMBER[(op - 0x44) % 7]
            read(d[o + 2], "L")
            read(d[o + 3], "I")
            put(aa, k) if get else read(aa, k)
        elif op in range(0x52, 0x6E):
            own, typ = self.dex.fields[self.u16(o + 2)]
            instance, get = op < 0x60, (op - 0x52) % 14 < 7
            k, r = MEMBER[(op - 0x52) % 7], a if instance else aa
            if kind(typ) != k:
                self.fail(pc, "field kind")
            if instance:
                read(b, "L")
            put(r, k, typ) if get else read(r, k)
        elif op in range(0x6E, 0x73) or op in range(0x74, 0x79):
            cls, name, proto = self.dex.methods[self.u16(o + 2)]
            if op < 0x73:
                g = self.u16(o + 4)
                regs = [g & 15, g >> 4 & 15, g >> 8 & 15, g >> 12, a][:b]
            else:
                regs = list(range(self.u16(o + 4), self.u16(o + 4) + aa))
            want = [] if op in (0x71, 0x77) else [cls]
            want += arguments(proto)
            if len(regs) > self.outs:
                self.fail(pc, f"{len(regs)} outs, method declares {self.outs}")
            i = 0
            for n, descriptor in enumerate(want):
                k = kind(descriptor)
                if i >= len(regs):
                    self.fail(pc, f"too few arguments for {name}")
                value = read(regs[i], k)
                if k == "W" and regs[i + 1] != regs[i] + 1:
                    self.fail(pc, "wide pair")
                if k == "L" and isinstance(value, tuple) and value[1] == "Ljava/lang/String;" and descriptor.startswith("L") \
                        and not re.match(r"Ljava/lang/(String|Object|CharSequence|Comparable);|Ljava/io/Serializable;", descriptor):
                    self.fail(pc, f"String passed as {descriptor}")
                i += 2 if k == "W" else 1
            if i != len(regs):
                self.fail(pc, f"too many arguments for {name}")
            nxt = [(after, s, proto.split(")")[1])]
        elif op in range(0x7B, 0x90):
            src = "W" if op in (0x7D, 0x7E, 0x80, 0x84, 0x85, 0x86, 0x8A, 0x8B, 0x8C) else "I"
            dst = "W" if op in (0x7D, 0x7E, 0x80, 0x81, 0x83, 0x86, 0x88, 0x89, 0x8B) else "I"
            read(b, src)
            put(a, dst)
        elif op in range(0x90, 0xD0):
            two = op >= 0xB0
            n = (op - 0x90) % 32
            k = "W" if 11 <= n <= 21 or n >= 27 else "I"
            x, y = (a, b) if two else (d[o + 2], d[o + 3])
            read(x, k)
            read(y, "I" if 19 <= n <= 21 else k)
            put(a if two else aa, k)
        elif op in range(0xD0, 0xE3):
            read(b if op < 0xD8 else d[o + 2], "I")
            put(a if op < 0xD8 else aa, "I")
        else:
            self.fail(pc, f"unsupported opcode {op:#x}")
        if after >= self.size:
            self.fail(pc, "runs past the end")
        return nxt


def statics(d):
    """Method index -> is static, from every class_data_item."""
    u32, out = (lambda o: struct.unpack_from("<I", d, o)[0]), {}
    for i in range(u32(96)):
        o = u32(u32(100) + 32 * i + 24)
        if not o:
            continue
        sizes = []
        for _ in range(4):
            v, o = uleb(d, o)
            sizes.append(v)
        for _ in range(2 * (sizes[0] + sizes[1])):
            _, o = uleb(d, o)
        for n in sizes[2:]:
            m = 0
            for _ in range(n):
                diff, o = uleb(d, o)
                flags, o = uleb(d, o)
                _, o = uleb(d, o)
                m += diff
                out[m] = bool(flags & 8)
    return out


if __name__ == "__main__":
    checked = 0
    with zipfile.ZipFile(sys.argv[1]) as before, zipfile.ZipFile(sys.argv[2]) as after:
        for name in before.namelist():
            if not re.fullmatch(r"classes\d*\.dex", name) or before.getinfo(name).CRC == after.getinfo(name).CRC:
                continue
            old, dex = before.read(name), Dex(after.read(name))
            assert len(old) == len(dex.d), name
            for was, now in RENAMED.items() if name == "classes17.dex" else ():
                assert old.count(was.encode()) == 1, was
                old = old.replace(was.encode(), now.encode())
            static = statics(dex.d)
            u16, u32 = (lambda o: struct.unpack_from("<H", dex.d, o)[0]), (lambda o: struct.unpack_from("<I", dex.d, o)[0])
            dex.fields = [(dex.types[u16(o)], dex.types[u16(o + 2)]) for o in range(u32(84), u32(84) + 8 * u32(80), 8)]
            covered = 32
            ranges = []
            for i, at in dex.code.items():
                end = at + 16 + 2 * u32(at + 12)
                if old[at:end] != dex.d[at:end]:
                    reached, dead = Method(dex, i, at).run(static[i])
                    ranges.append((at, end))
                    checked += 1
                    print(f"{name} {'%s->%s%s' % dex.methods[i]}: {reached} instructions reached, {len(dead)} unreachable")
            pos = 32
            for lo, hi in sorted(ranges) + [(len(old), len(old))]:
                assert old[pos:lo] == dex.d[pos:lo], f"{name}: bytes changed outside a method"
                pos = max(pos, hi)
    print(f"OK: {checked} changed methods pass")
