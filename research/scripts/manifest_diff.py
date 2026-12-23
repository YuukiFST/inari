"""Compare permissions and components of two apktool-decoded manifests.

Usage: python -I manifest_diff.py <official-manifest.xml> <mod-manifest.xml>
Package names are normalised so com.gbwhatsapp and com.whatsapp compare equal.
"""
import sys
import xml.etree.ElementTree as ET

ANDROID = "{http://schemas.android.com/apk/res/android}"
COMPONENTS = ("activity", "activity-alias", "service", "receiver", "provider")


def load(path):
    root = ET.parse(path).getroot()
    norm = lambda s: (s or "").replace("com.gbwhatsapp", "com.whatsapp")
    perms = {norm(e.get(ANDROID + "name")) for e in root if e.tag.startswith("uses-permission")}
    app = root.find("application")
    comps = {(e.tag, norm(e.get(ANDROID + "name"))): e.get(ANDROID + "exported")
             for e in app if e.tag in COMPONENTS}
    attrs = {k.replace(ANDROID, ""): norm(v) for k, v in app.attrib.items()}
    return perms, comps, attrs


(op, oc, oa), (mp, mc, ma) = load(sys.argv[1]), load(sys.argv[2])
print("permissions added:", *sorted(mp - op), sep="\n  + ")
print("permissions removed:", *sorted(op - mp), sep="\n  - ")
added = [k for k in mc if k not in oc and ".Icon" not in k[1]]
print("components added (icon aliases omitted):", *sorted(map(str, added)), sep="\n  + ")
print("components removed:", *sorted(str(k) for k in oc if k not in mc), sep="\n  - ")
print("exported changed:", *[f"{k}: {oc[k]} -> {mc[k]}" for k in mc if k in oc and oc[k] != mc[k]], sep="\n  ~ ")
print("application attributes:", *[f"{k}: {oa.get(k)} -> {ma.get(k)}"
      for k in sorted(set(oa) | set(ma)) if oa.get(k) != ma.get(k)], sep="\n  ~ ")
