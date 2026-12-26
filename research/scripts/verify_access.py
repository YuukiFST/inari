"""Check that every field, method and class an edited method newly refers to exists and may be used from there.

Usage: python -I verify_access.py <original.apk> <clean.apk>
ART reports these only when the instruction runs (IllegalAccessError, NoSuchMethodError,
IncompatibleClassChangeError), so the register check cannot see them. Framework classes are not
in the APK: references to them are listed, not checked.
"""
import re
import struct
import sys
import zipfile

sys.path.insert(0, __file__.replace("\\", "/").rsplit("/", 1)[0])
from profile_rules import Dex, uleb  # noqa: E402
from verify_registers import Method  # noqa: E402

PUBLIC, PRIVATE, PROTECTED, STATIC, FINAL, INTERFACE = 1, 2, 4, 8, 16, 0x200
CTOR = 0x10000


def load(raw):
    dex = Dex(raw)
    u16, u32 = (lambda o: struct.unpack_from("<H", raw, o)[0]), (lambda o: struct.unpack_from("<I", raw, o)[0])
    dex.fields = [(dex.types[u16(o)], dex.types[u16(o + 2)]) for o in range(u32(84), u32(84) + 8 * u32(80), 8)]
    dex.names = [dex.strings[u32(o + 4)] for o in range(u32(84), u32(84) + 8 * u32(80), 8)]
    dex.classes = {}
    for i in range(u32(96)):
        cls, flags, parent, interfaces, _, _, o, _ = struct.unpack_from("<8I", raw, u32(100) + 32 * i)
        parents = [dex.types[parent]] if parent != 0xFFFFFFFF else []
        if interfaces:
            parents += [dex.types[u16(interfaces + 4 + 2 * n)] for n in range(u32(interfaces))]
        members, sizes = {}, []
        if o:
            for _ in range(4):
                v, o = uleb(raw, o)
                sizes.append(v)
        for group, count in enumerate(sizes):
            index = 0
            for _ in range(count):
                diff, o = uleb(raw, o)
                access, o = uleb(raw, o)
                index += diff
                if group < 2:
                    members[dex.names[index] + ":" + dex.fields[index][1]] = access
                else:
                    _, o = uleb(raw, o)
                    members["".join(dex.methods[index][1:])] = access
        dex.classes[dex.types[cls]] = (flags, parents, members)
    return dex


def references(dex, index, at):
    """Set of (opcode group, class, member) used by the method."""
    method, out = Method(dex, index, at), set()
    for pc in method.layout()[0]:
        o = method.base + 2 * pc
        op, ref = dex.d[o], method.u16(o + 2) if pc + 1 < method.size else 0
        if op in (0x1C, 0x1F, 0x22, 0x23):
            out.add(("type", dex.types[ref].lstrip("["), ""))
        elif op == 0x20:
            out.add(("type", dex.types[method.u16(o + 2)].lstrip("["), ""))
        elif 0x52 <= op < 0x6E:
            group = ("iget" if op < 0x59 else "iput") if op < 0x60 else "sget" if op < 0x67 else "sput"
            out.add((group, dex.fields[ref][0], dex.names[ref] + ":" + dex.fields[ref][1]))
        elif 0x6E <= op < 0x73 or 0x74 <= op < 0x79:
            kind = ("virtual", "super", "direct", "static", "interface")[(op - 0x6E) % 6]
            cls, name, proto = dex.methods[ref]
            out.add((kind, cls, name + proto))
    return out


def resolve(classes, cls, member):
    """(declaring class, flags), None when absent, "framework" when the search leaves the APK."""
    outside = cls not in classes
    if outside:
        return "framework"
    if member in classes[cls][2]:
        return cls, classes[cls][2][member]
    answers = [resolve(classes, parent, member) for parent in classes[cls][1]]
    return next((a for a in answers if isinstance(a, tuple)), "framework" if "framework" in answers else None)


def ancestors(classes, cls):
    while cls in classes:
        yield cls
        cls = next(iter(classes[cls][1]), None)


def problem(classes, caller, group, cls, member):
    package = lambda name: name.rsplit("/", 1)[0]
    if cls not in classes:
        return "framework"
    if not classes[cls][0] & PUBLIC and package(cls) != package(caller):
        return "class is not public"
    if group == "type":
        return None
    found = resolve(classes, cls, member)
    if found == "framework":
        return "framework"
    if found is None:
        return "does not exist"
    owner, flags = found
    if flags & PRIVATE and owner != caller:
        return f"private in {owner}"
    if not flags & (PUBLIC | PRIVATE) and package(owner) != package(caller) \
            and not (flags & PROTECTED and owner in ancestors(classes, caller)):
        return f"not visible outside {package(owner)}"
    if bool(flags & STATIC) != (group in ("sget", "sput", "static")):
        return "static and instance mixed up"
    if group in ("iput", "sput") and flags & FINAL and owner != caller:
        return "final field written from another class"
    if group in ("virtual", "direct") and (group == "direct") != bool(flags & (PRIVATE | CTOR)):
        return "wrong invoke kind"
    if group in ("virtual", "interface") and (group == "interface") != bool(classes[cls][0] & INTERFACE):
        return "wrong invoke kind"
    return None


if __name__ == "__main__":
    with zipfile.ZipFile(sys.argv[1]) as before, zipfile.ZipFile(sys.argv[2]) as after:
        names = sorted((n for n in after.namelist() if re.fullmatch(r"classes\d*\.dex", n)), key=lambda n: int(re.sub(r"\D", "", n) or 1))
        dexes, classes = {n: load(after.read(n)) for n in names}, {}
        for dex in dexes.values():
            classes = {**dex.classes, **classes}  # the first DEX that defines a class wins
        checked, framework, bad = 0, set(), []
        for name, dex in dexes.items():
            if name not in before.namelist() or before.getinfo(name).CRC == after.getinfo(name).CRC:  # ours: javac checked it
                continue
            old = Dex(before.read(name))
            old.fields, old.names = dex.fields, dex.names
            for index, at in dex.code.items():
                end = at + 16 + 2 * struct.unpack_from("<I", dex.d, at + 12)[0]
                if old.d[at:end] == dex.d[at:end]:
                    continue
                caller = dex.methods[index]
                for group, cls, member in references(dex, index, at) - references(old, index, at):
                    checked += 1
                    why = problem(classes, caller[0], group, cls, member)
                    if why == "framework":
                        framework.add(f"{group} {cls}->{member}")
                    elif why:
                        bad.append(f"{name} {'%s->%s%s' % caller}: {group} {cls}->{member}: {why}")
    print("\n".join(["Not checked, outside the APK:", *sorted(framework)]))
    sys.exit("\n".join(["FAILED", *bad])) if bad else print(f"OK: {checked} new references can be used")
