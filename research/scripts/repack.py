"""Build an unsigned APK from the previous release: new brand/classes18.dex, version text, read tick, sign-in pages
and compile profile.

Usage: python -I repack.py <release.apk> <unsigned-out.apk> <old> <new> [profile-dir]    (versions as v13 v14)
Only for a release that changes nothing else. It starts from v13 or later: v13 itself was made by rename_app.py from v12.
profile-dir holds baseline.prof, baseline.profm and baseline15.prof made from a first output without it.
"""
import os
import re
import struct
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from brand_edits import DEX, JOIN, READ_STYLE, READ_TICK, RES, add_view, values  # noqa: E402

PROFILE = {"assets/dexopt/baseline.prof": "baseline.prof", "assets/dexopt/baseline.profm": "baseline.profm",
           "assets/art-profile/baseline.prof": "baseline15.prof"}
SIGNATURE = re.compile(r"META-INF/(MANIFEST\.MF|[^/]+\.(SF|RSA|DSA|EC))")


def main():
    source, target, old, new = sys.argv[1:5]
    profile_dir = sys.argv[5] if len(sys.argv) > 5 else None
    old_text, new_text = (f"Inari {v}\0".encode() for v in (old, new))
    assert len(old_text) == len(new_text), "the version text must keep its length"

    replaced = set()
    with zipfile.ZipFile(source) as zin, zipfile.ZipFile(target, "w") as zout:
        for info in zin.infolist():
            name = info.filename
            if SIGNATURE.fullmatch(name):
                continue
            body = zin.read(info)
            if name == "resources.arsc":
                assert body.count(old_text) == 1, "version text not found once"
                body = bytearray(body.replace(old_text, new_text))
                ticks = [at for res, at, _ in values(body) if res == READ_STYLE]
                assert len(ticks) == 1, "read tick not found once"
                body[ticks[0] + 3] = 1  # a reference
                struct.pack_into("<I", body, ticks[0] + 4, READ_TICK)
                body = bytes(body)
                replaced.add(name)
            elif name in JOIN:
                if JOIN[name][0].encode() not in body:
                    body = add_view(name, body, [])
                replaced.add(name)
            elif name == DEX:
                body = open(os.path.join(RES, DEX), "rb").read()
                replaced.add(name)
            elif profile_dir and name in PROFILE:
                body = open(os.path.join(profile_dir, PROFILE[name]), "rb").read()
                replaced.add(name)
            entry = zipfile.ZipInfo(name, (1980, 1, 1, 0, 0, 0))
            entry.compress_type, entry.external_attr = info.compress_type, info.external_attr
            zout.writestr(entry, body, compresslevel=9)
    expected = {"resources.arsc", DEX, *JOIN} | (set(PROFILE) if profile_dir else set())
    assert replaced == expected, f"files not found: {expected - replaced}"
    print("replaced", *sorted(replaced))


if __name__ == "__main__":
    main()
