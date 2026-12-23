"""Add mod methods missing from the profile rules: given entry points and everything hot code reaches in classes17.dex.

Usage: python -I profile_add.py <apk> <calls.tsv> <rules.txt> [Lcls;->method ...]
calls.tsv has the format of profile_rules.py, taken from the DEX files of <apk>. Rewrites rules.txt.
profile_rules.py follows calls only, so callbacks and views that nothing calls by name have to be given here.
"""
import re
import sys
import zipfile

sys.path.insert(0, __file__.replace("\\", "/").rsplit("/", 1)[0])
from profile_rules import Dex  # noqa: E402

apk_path, calls_path, rules_path, *entries = sys.argv[1:]
with zipfile.ZipFile(apk_path) as apk:
    dexes = {n: Dex(apk.read(n)) for n in apk.namelist() if re.fullmatch(r"classes\d*\.dex", n)}
code = {n: {"{}->{}{}".format(*dex.methods[i]) for i in dex.code} for n, dex in dexes.items()}
with_code = code["classes17.dex"]
lines = open(rules_path, encoding="utf-8").read().split()
flags = {m[2]: m[1] for m in (re.match(r"([HSP]+)(L.*->.*)", line) for line in lines) if m}
classes = {line for line in lines if "->" not in line}


def rule_name(reference):
    owner, method = reference.split(":", 1)
    owner, _, name = owner.rpartition(".")
    owner = owner if owner.endswith(";") else "L" + owner.replace(".", "/") + ";"
    return f"{owner}->{name}{method}"


graph = {}
for line in open(calls_path, encoding="utf-8", errors="replace"):
    _, caller, callee = line.rstrip("\n").split("\t")
    if callee.startswith("L") and (target := rule_name(callee)) in with_code:
        graph.setdefault(rule_name(caller), set()).add(target)
seeds = [m for m in set().union(*code.values()) if m.split("(")[0] in entries]
assert {m.split("(")[0] for m in seeds} == set(entries), f"no code for {set(entries) - {m.split('(')[0] for m in seeds}}"
before, todo = len(flags), [m for m, f in flags.items() if "H" in f]
for seed in seeds:
    flags[seed] = "HP"
    todo.append(seed)
while todo:
    for callee in graph.get(todo.pop(), ()):
        if "H" not in flags.get(callee, ""):
            flags[callee] = "HP"
            todo.append(callee)
classes |= {m.split("->")[0] for m in flags if m in with_code or m in seeds}
with open(rules_path, "w", encoding="utf-8", newline="\n") as f:
    f.writelines(f"{v}{m}\n" for m, v in sorted(flags.items()))
    f.writelines(c + "\n" for c in sorted(classes))
print(f"{len(flags) - before} methods added, {len(flags)} in total")
