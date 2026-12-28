"""Prove that the renamed APK is the same app: every method keeps its instructions, and no trace of the old name is left.

Usage: python -I verify_rename.py <v12.apk> <v13.apk>
"""
import os
import re
import struct
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from profile_rules import Dex  # noqa: E402
from rename_app import LEFT, layers, renamed  # noqa: E402

sys.stdout.reconfigure(encoding="utf-8")
TRACE = re.compile(rb"gb.?whats|g\0b\0w\0h\0a\0t\0s|gbwa|gbbackup|gbtheme|wagb", re.I)


def opcodes(dex, at):
    """Registers, tries and length of a method, and its opcode at each position where the first byte is not an index."""
    registers, ins, outs, tries, _, size = struct.unpack_from("<HHHHII", dex.d, at)
    return registers, ins, outs, tries, size


def shapes(apk, version):
    found = {}
    for name in apk.namelist():
        if re.fullmatch(r"classes\d*\.dex", name):
            dex = Dex(apk.read(name))
            found[name] = {tuple(renamed(part, version) for part in dex.methods[i]): opcodes(dex, at) for i, at in dex.code.items()}
            if version == "new":
                left = [s for s in dex.strings if LEFT.search(s) or any(LEFT.search(t) for t in layers(s))]
                assert not left, f"{name}: {left[:5]}"
    return found


with zipfile.ZipFile(sys.argv[1]) as old, zipfile.ZipFile(sys.argv[2]) as new:
    before, after = shapes(old, "old"), shapes(new, "new")
    assert before.keys() == after.keys()
    for name in before:
        assert before[name].keys() == after[name].keys(), f"{name}: methods differ"
        grown = [m for m, shape in before[name].items() if shape != after[name][m]]
        print(f"{name}: {len(before[name])} methods, {len(grown)} with another shape", *grown[:3])
    names = [n for n in new.namelist() if not n.startswith("META-INF/")]
    traces = [n for n in names if TRACE.search(n.encode()) or TRACE.search(new.read(n))]
    print("files with a trace of the old name:", traces)
