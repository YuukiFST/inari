import sys, zipfile
apk, words = sys.argv[1], sys.argv[2:]
with zipfile.ZipFile(apk) as z:
    for n in z.namelist():
        b = z.read(n)
        for w in words:
            if w.encode() in b or w.encode("utf-16-le") in b:
                print(w, "->", n)
