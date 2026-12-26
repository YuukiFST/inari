<p align="center"><img src="brand/icon.svg" width="120" alt="Inari icon: a white fox mask on black"></p>

<h1 align="center">Inari</h1>

<p align="center">A modified WhatsApp for Android without the ads, hidden pages and remote control that come with GBWhatsApp.</p>

<p align="center">
  <img src="docs/chats.webp" width="30%" alt="Chat list with compact rows, ticks beside the time and green dots for who is online">
  <img src="docs/groups.webp" width="30%" alt="Groups page">
  <img src="docs/settings.webp" width="30%" alt="Settings: last seen, ticks, app lock and the pause of the official app at the top">
</p>
<p align="center"><sub>The people and messages in these pictures are made up.</sub></p>

## Why Inari

We took GBWhatsApp Pro v27.21 apart. Inari is that app with the problems below fixed.

| | GBWhatsApp Pro | Inari |
|---|---|---|
| Messages that advertise the mod, sent in your name | Yes | Removed |
| Hidden web pages | Yes | Removed |
| Daily copy of your account in a shared folder, without a password | Yes | Removed |
| Remote control by the mod's author | Yes | Removed |
| Crash report uploads | Yes | Removed |
| Signing key | Public: anyone can make a fake update | Private |
| Code ready for Android to compile | No | Yes |

The [technical report](research/report/REPORT.md) has the evidence. It covers this GB version only; other mods were not analyzed.

## Features

- **Privacy:** hide last seen, typing and read receipts; keep deleted messages; reopen view-once media.
- **Pause official:** one tap puts the official WhatsApp offline, so only Inari notifies you.
- **Light on battery:** the mod's daily backup, its alarm every minute with nothing scheduled and its invisible screen effects no longer run.
- **Black, compact design:** see who is online in the chat list, select chats by sliding, undo a deletion.
- **Nothing pushed at you:** no suggested channels, and Meta AI is off by default.

## Install

Inari runs next to the official WhatsApp, as a linked device.

1. Install the APK. The first release is not out yet; it will be in [Releases](https://github.com/YuukiFST/inari/releases). If you have GBWhatsApp, save your chats and uninstall it first.
2. Open Inari and accept the terms. **Do not type your number.**
3. Tap the three dots > **Link as companion device**. A QR code appears.
4. In the official app, open **Linked devices** > **Link a device** and scan the code. On a single phone, scan it from a picture taken with another device.

Open the official app at least once every 14 days, or WhatsApp logs Inari out. While the official app is paused, Inari reminds you.

## Before you use it

- **Your account can be banned**, as with any unofficial app. The [official WhatsApp](https://www.whatsapp.com/android) is the safest option.
- Inari still asks for broad permissions, such as access to all files, and still identifies itself as the official app.
- Translating a message sends its text to Yandex or Google.

[Changelog](CHANGELOG.md) · [Technical report](research/report/REPORT.md) · Not affiliated with WhatsApp, Meta or the authors of GBWhatsApp.
