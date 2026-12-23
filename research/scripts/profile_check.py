"""Report whether the ART baseline profile inside an APK still matches its DEX files.

Usage: python -I profile_check.py <apk>
Format: androidx.profileinstaller ProfileTranscoder, version 010_P. ART drops the
profile of a DEX whose CRC-32 differs from the one stored in the profile.
"""
import json
import struct
import sys
import zipfile
import zlib


def read(apk):
    prof = apk.read("assets/dexopt/baseline.prof")
    assert prof[:4] == b"pro\0", prof[:8]
    version = prof[4:8]
    assert version == b"010\0", version
    count, raw, packed = struct.unpack_from("<BII", prof, 8)
    body = zlib.decompress(prof[17:17 + packed])
    assert len(body) == raw
    dexes, o = [], 0
    for _ in range(count):
        size, classes, hot, crc, methods = struct.unpack_from("<HHIII", body, o)
        name = body[o + 16:o + 16 + size].decode()
        dexes.append(dict(name=name, classes=classes, hot=hot, crc=crc, methods=methods, crc_at=o + 8))
        o += 16 + size
    return prof, body, dexes, o


if __name__ == "__main__":
    with zipfile.ZipFile(sys.argv[1]) as apk:
        _, _, dexes, _ = read(apk)
        total = [n for n in apk.namelist() if n.startswith("classes") and n.endswith(".dex")]
        valid = 0
        for d in dexes:
            name = d["name"].split("!")[-1].split(":")[-1]
            if not name.endswith(".dex"):
                name = "classes.dex"
            real, blob = apk.getinfo(name).CRC, apk.read(name)[:100]
            methods = struct.unpack_from("<I", blob, 88)[0]
            ok = real == d["crc"] and methods == d["methods"]
            valid += ok
            print(f"{name:14} classes={d['classes']:5} hot_bytes={d['hot']:6} methods {d['methods']}/{methods} crc {d['crc']:08x}/{real:08x} {'OK' if ok else 'INVALID'}")
        print(json.dumps({"profile_dex_valid": valid, "profile_dex": len(dexes), "apk_dex": len(total)}))
