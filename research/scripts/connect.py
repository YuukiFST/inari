"""Links Inari to the official WhatsApp of the same phone: shows Inari's QR code on this PC while the phone's camera is open.

    python research/scripts/connect.py        phone unlocked, on USB with debugging allowed, Inari disconnected

The official app wants its camera to see the code and the phone cannot film its own screen, so the PC is the second screen.
The person puts the finger on the reader and points the camera; the script does the rest. Codes last about 20 seconds.
"""
import os
import re
import subprocess
import sys
import tempfile
import time
import webbrowser
from pathlib import Path

ADB = os.environ.get("ADB", "adb")
INARI, OFFICIAL = "com.inari.chat", "com.whatsapp"
QR_SCREEN, CAMERA = "RegisterAsCompanionActivity", "QrScanner"
PAGE = """<!doctype html><meta charset=utf-8><title>Inari</title>
<style>body{margin:0;height:100vh;background:#080808;display:grid;place-content:center}
div{width:80vh;height:80vh;border-radius:24px;background:#fff 50% 44.1%/143.6% auto no-repeat}</style>
<div id=q></div><script>setInterval(()=>{const i=new Image;i.onload=()=>q.style.backgroundImage=`url(${i.src})`;
i.src='screen.png?'+Date.now()},700)</script>"""  # the part of the screen that holds the code


def adb(*args):
    return subprocess.run([ADB, *args], capture_output=True, timeout=30).stdout


def shell(command):
    return adb("shell", command).decode("utf8", "replace")


def front():
    found = re.search(r"topResumedActivity=.*? u0 (\S+)", shell("dumpsys activity activities"))
    return found[1] if found else ""


def wait(what, seconds):
    end = time.time() + seconds
    while time.time() < end:
        if what in front():
            return True
        time.sleep(0.5)
    return False


def show(app):
    """Like a tap on its icon: the app comes back on the screen where it was."""
    shell(f"monkey -p {app} -c android.intent.category.LAUNCHER 1")
    if not wait(app + "/", 8):
        sys.exit(f"{app} did not open")
    time.sleep(0.5)


def tap(app, *labels):
    for _ in range(10):
        nodes = re.findall("<node[^>]*>", shell("uiautomator dump /data/local/tmp/u.xml >/dev/null; cat /data/local/tmp/u.xml; rm /data/local/tmp/u.xml"))
        for node in nodes:
            if any(f'text="{label}"' in node for label in labels) and front().startswith(app + "/"):
                left, top, right, bottom = map(int, re.search(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node).groups())
                shell(f"input tap {(left + right) // 2} {(top + bottom) // 2}")
                return
        time.sleep(0.5)
    sys.exit(f"no button {labels[0]!r} on {front()}")


def main():
    shell(f"am force-stop {INARI}")
    show(INARI)
    tap(INARI, "Connect", "Conectar", "Reconnect", "Reconectar")
    if not wait("LinkedDevicesActivity", 30):
        sys.exit("the official app did not open")
    show(INARI)
    tap(INARI, "Show the QR code", "Mostrar QR code")
    show(OFFICIAL)
    tap(OFFICIAL, "Continue", "Continuar")
    print("Finger on the reader, then point the camera at this screen.")
    if not wait(CAMERA, 90):
        sys.exit("the camera did not open")
    with tempfile.TemporaryDirectory() as folder:
        page = Path(folder, "qr.html")
        page.write_text(PAGE, encoding="utf8")
        for turn in range(8):
            show(INARI)
            if QR_SCREEN not in front():
                break
            shot = Path(folder, "new.png")
            shot.write_bytes(adb("exec-out", "screencap", "-p"))
            shot.replace(Path(folder, "screen.png"))
            show(OFFICIAL)
            if turn == 0:
                webbrowser.open(page.as_uri())
            for _ in range(18):
                time.sleep(1)
                if CAMERA not in front():
                    print("Scanned. Opening Inari.")
                    show(INARI)
                    return
    sys.exit("nobody scanned the code")


if __name__ == "__main__":
    main()
