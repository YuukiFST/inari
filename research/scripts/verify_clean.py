"""Prove the cleaned APK differs from the original only where intended.

Usage: python -I verify_clean.py <original.apk> <clean.apk> <changes.json>
"""
import json
import os
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from brand_edits import ASSETS  # noqa: E402

original, clean, log_path = sys.argv[1:4]
expected = {c["file"] for c in json.load(open(log_path, encoding="utf-8"))}
SIGNATURE = {"META-INF/MANIFEST.MF", "META-INF/ANDROID.SF", "META-INF/ANDROID.RSA"}
with zipfile.ZipFile(original) as a, zipfile.ZipFile(clean) as b:
    before, after = set(a.namelist()), set(b.namelist())
    print("entries", len(before), "->", len(after))
    print("added", sorted(after - before), "removed", sorted(before - after))
    changed = {}
    for name in before & after - SIGNATURE:
        x, y = a.read(name), b.read(name)
        if x != y:
            changed[name] = (len(x), len(y), sum(p != q for p, q in zip(x, y)))
    for name, (x, y, n) in sorted(changed.items()):
        print(f"changed {name}: {x} -> {y} bytes, {n} bytes differ")
    dates = {i.date_time[:3] for i in b.infolist() if i.filename in SIGNATURE or i.filename.endswith(".dex")}
    print("dates of DEX and signature entries", dates, "| signature files", sorted(SIGNATURE & after))
    kept = all(a.getinfo(n).compress_type == b.getinfo(n).compress_type for n in before & after - SIGNATURE)
    print("compression modes kept", kept)
added = {n for n in after - before if not n.startswith("META-INF/")}
assert added <= {"classes18.dex", "assets/art-profile/baseline.prof", *ASSETS}, f"unexpected files: {added}"
assert set(changed) | added == expected, f"unexpected difference: {(set(changed) | added) ^ expected}"
print("OK: only the intended files changed")
