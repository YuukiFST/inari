"""Check fixed_ids.json against the APK: same names, same ids, and each call really takes those two literals.

Usage: python -I verify_ids.py <original.apk> <aapt2 "dump resources" output> <dexdump -d output of classes17.dex>
yo.getID first asks freqids, a map read with the lower-cased name, so a name that is a key there is refused.
"""
import json
import os
import re
import sys

_, resources_path, dump_path = sys.argv[1:4]
table = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "fixed_ids.json"), encoding="utf-8"))
ids = {(m[2], m[3]): int(m[1], 16) for m in re.finditer(r"resource (0x7f\w+) (\w+)/(\S+)", open(resources_path, encoding="utf-8", errors="replace").read())}
dump = open(dump_path, encoding="utf-8", errors="replace").read()
methods, keys = {}, set()
for m in re.finditer(r"\|\[[0-9a-f]+\] (\S+)\n(.*?)\n      catches", dump, re.S):
    owner, desc = m[1].split(":", 1)
    cls, name = owner.rsplit(".", 1)
    methods[f"L{cls.replace('.', '/')};->{name}{desc}"] = {
        int(u, 16): text for u, text in re.findall(r"\|([0-9a-f]{4}): (.*)$", m[2], re.M)}
    if cls == "com.whatsapp.yo.y":
        keys |= set(re.findall(r'const-string(?:/jumbo)? v\d+, "([^"]*)"', m[2]))
checked = 0
for method, rows in table.items():
    code = methods[method]
    order = sorted(code)
    jumps = {int(x, 16) for t in code.values() for x in re.findall(r"^(?:if-\S+ .*?, |goto\S* )([0-9a-f]{4,8})\b", t)}
    for unit, name, kind, value in rows:
        call = re.match(r"invoke-static \{(v\d+), (v\d+)\}, Lcom/whatsapp/yo/yo;\.getID:", code[unit])
        assert call, f"{method} {unit:#x}: not a getID call"
        for register, literal in ((call[1], name), (call[2], kind)):
            for at in reversed(order[:order.index(unit)]):      # nearest write to the register
                w = re.match(rf"(?!invoke|[isa]put|if-|nop|return|goto)(\S+) {register}\b(.*)", code[at])
                if w:
                    break
            assert w[1].startswith("const-string") and w[2].split('"')[1] == literal, f"{method} {unit:#x}: {code[at]}"
            assert not any(at < j <= unit for j in jumps), f"{method} {unit:#x}: a jump lands after the literal"
        assert ids[kind, name] == value, f"{kind}/{name} is {ids[kind, name]:#x}"
        assert name.lower() not in keys and kind != "string", f"{name} is answered by another map"
        checked += 1
print(f"OK: {checked} constant ids in {len(table)} methods")
