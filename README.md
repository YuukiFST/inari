<p align="center"><img src="brand/icon.svg" width="96" alt="Inari icon: a white fox mask on black"></p>
<h1 align="center">Inari</h1>
<p align="center">GBWhatsApp without ads, hidden pages or remote control.</p>

<p align="center">
  <img src="docs/chats.webp" width="24%" alt="Chat list">
  <img src="docs/groups.webp" width="24%" alt="Groups">
  <img src="docs/menu.webp" width="24%" alt="Menu">
  <img src="docs/settings.webp" width="24%" alt="Settings">
</p>
<p align="center"><sub>Made-up people and messages.</sub></p>

## Inari vs. GBWhatsApp

| | GBWhatsApp Pro 27.21 | Inari |
|---|:---:|:---:|
| Sends ads for the mod in your name | Yes | No |
| Opens hidden web pages | Yes | No |
| Copies your account to a shared folder every day, without a password | Yes | No |
| Can be controlled remotely by its author | Yes | No |
| Anyone can sign a fake update | Yes | No |

Evidence: [technical report](research/report/REPORT.md). Other mods were not analyzed.

## What it does

- Keeps deleted messages and view-once media
- Hides last seen, typing and read receipts
- Separates chats into love, family, friends and work, with a theme for each person: chat background, bubbles, banner and frame
- Pauses the official WhatsApp, so you are not notified twice
- Removes suggested channels and Meta AI

## Install

1. Install the APK from [Releases](https://github.com/YuukiFST/inari/releases). If you have GBWhatsApp, back up your chats and uninstall it first.
2. Unlock the phone, plug it into the PC with USB debugging on and run `python research/scripts/connect.py`. It opens both apps and shows the QR code on the PC.
3. Put your finger on the reader and point the camera at the PC.
4. No USB? Tap **Connect**, then **Show the QR code**, and get that screen onto another device: the official app has to scan it within about 20 seconds.

Keep the official app installed and open it at least every 14 days, or Inari is logged out.

### Coming from v8

v9 and later have a new signature, so v8 has to be uninstalled first. To keep your chats:

1. In Inari: three dots > **Inari Settings** > **Backup** > **Backup Inari data**. Wait until it ends.
2. Copy `GBWhatsApp/GBBackups` and `Android/media/com.gbwhatsapp` from the phone's storage to a computer.
3. Uninstall v8, install the new version and give it access to all files. Copy `com.gbwhatsapp` back to `Android/media`.
4. Open it and tap **Other options**, then **Restore backup**. The app closes; open it again.

The backup has no password and holds your whole account: delete it from the phone and the computer afterwards.

## Risks

- WhatsApp can ban accounts that use unofficial apps, this one included.
- Inari asks for access to all files, as GBWhatsApp does.
- Translating a message sends its text to Yandex or Google.

[Changelog](CHANGELOG.md) · Not affiliated with WhatsApp, Meta or GBWhatsApp.
