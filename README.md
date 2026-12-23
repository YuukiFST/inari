# What is inside GBWhatsApp Pro v27.21

## Using the official WhatsApp and the clean GB together

Both apps live on the same phone with the same number: the **official app is the main one**, and **GB joins as a linked device**, like WhatsApp Web.

1. Keep the official WhatsApp installed and working with your number.
2. Download the v7 APK from [**Releases**](https://github.com/YuukiFST/gbwhatsapp-exposed/releases/latest) and install it. If you already use v3, v4, v5 or v6, install it on top, without uninstalling.
3. Open GB and accept the terms. **Do not type your number**: that would register GB as the main device and sign the account out of the official app.
4. In GB, tap the three dots and then **Link as companion device** (the name may vary). A QR code appears.
5. In the official app, tap the three dots > **Linked devices** > **Link a device** and scan the code. Since both apps are on the same phone, take a picture of the GB screen with another device and scan the picture right away, because the code expires.
6. Keep both apps open until the chats finish loading.

**To avoid linking again:**

- Open the **official** WhatsApp at least once every 14 days; otherwise WhatsApp disconnects GB.
- Do not uninstall GB or clear its data. To update, install the new version on top.
- In the official app, do not remove GB from **Linked devices**. The limit is four devices.

WhatsApp can still disconnect GB or ban the account, because GB is an unofficial app.
Steps and deadline follow the [official WhatsApp help](https://faq.whatsapp.com/1046791737425017/?cms_platform=android&locale=en_US).

## About this analysis

Static analysis of a GBWhatsApp APK, with everything bad we found in it, and a modified version without those parts.

**Summary:** we did not find the CanesSpy spyware, the Triada trojan, or any background upload of messages or contacts.
That does not make the app safe: it opens hidden web pages, sends ads in your name, copies the app's private area to a shared folder every day and uses a signature that anyone can reproduce.

> The results come from reading the code, without running the original APK, and apply only to the file with SHA-256 `f63177f92164c94c8c08bfce8124c89ea4dab0b4c29a2b20d031cf076e0d65f8`, not to every "GBWhatsApp".

## Everything bad we found

| # | Problem | Severity | In the clean version |
|---|---|---|---|
| 1 | Signed with Android's public test key | Critical | Fixed |
| 2 | Invisible web pages | High | Removed |
| 3 | Automatic daily backup without a password | High | Removed |
| 4 | Remote channel of the mod author and hijacked update link | High | Removed |
| 5 | Ads sent in your name | High | Removed |
| 6 | Identity spoofing | High | **Still there** |
| 7 | Extra permissions | Medium | **Still there** |
| 8 | Screens and receivers open to other apps | Medium | Fixed in the 12 identified |
| 9 | Translation sends the text to third parties | Medium | **Still there**, only when you use it |
| 10 | Telemetry | Medium | Uploads we located were removed |
| 11 | Defects that slow the app down | Performance | Main ones fixed |
| 12 | Routine that erases the app's data | High | Removed |

### 1. Anyone can sign a fake "update"

The app uses Android's `testkey`, whose private key is public.
If you install a malicious APK signed with it, Android accepts it as an update and it inherits your data.

### 2. Invisible web pages

The first time you use the "big text" button, the `FreeMem` function creates two pages with JavaScript that never appear on screen.
They open addresses on `portalmod.xyz`, without encryption, and one of them is encrypted in the code.
The server can tell the app to identify itself as Safari on Windows.
The pattern is consistent with traffic or ad fraud; that purpose is our inference.

### 3. Daily copy of your account in a shared folder

Without asking, the mod packs almost the whole private area of the app into a ZIP without a password in `GBWhatsApp/GBBackups`.
It includes message databases, settings and credentials.
Other apps with broad file access can read that copy.
We found no upload of this file to the internet.

### 4. Remote channel of the author

When the home screen opens, the app contacts the author's servers, which see at least your IP address and the time.
One of them sets the download link of the "update" and can force the app to restart.
Another can show images or videos among the statuses, although it had no content on the date of the analysis.
The address of the version check is hidden in triple Base64.

The mod also replaced WhatsApp's own "Update WhatsApp" link with the author's blog, with the address encrypted.
Whoever taps update is led to download another APK of the mod.

### 5. Ads sent in your name

Two buttons in the floating chat menu fill in a ready-made message ("I use GBWhatsApp...") and send it to the contact, without confirmation.
It carries links to the author's blog and Telegram.
The "Bomb" button does this 3 times by default.
The mod also opens a news window with promotional links on its own.

### 6. Identity spoofing

The app pretends to have the signature, package and install source of the official WhatsApp, including in Google's integrity check request.
WhatsApp states that unofficial apps violate its terms, so **your account can be banned**.

### 7. Extra permissions

Absent from the official WhatsApp we compared:

| Permission | What it allows |
|---|---|
| `MANAGE_EXTERNAL_STORAGE` | Broad access to the files on the device |
| `SYSTEM_ALERT_WINDOW` | Drawing over other apps |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Asking to stay active in the background |
| `KILL_BACKGROUND_PROCESSES` | Closing processes of other apps |
| `USE_EXACT_ALARM` | Creating exact alarms |

### 8. Components open to other apps

The mod's settings and the auto-message and backup receivers can be triggered by other apps, with no permission required.
Six WhatsApp components were left protected by permissions with the old name, which this app does not define.
We did not test whether this is exploitable.

### 9. Translation

The text you ask to translate goes to Yandex or Google.

### 10. Telemetry

The mod uploads crash reports.
The app also sends usage statistics, analytics events and performance metrics to Meta, in code that comes from WhatsApp itself.

### 11. Slowness

| Cause | Original GB | Clean version |
|---|---|---|
| Code files covered by a valid compile profile | 0 of 17 | 17 of 17 |
| Functions that repeat the lookup of the same icon or text | 4 | 0 |
| Places in the code that write to disk and block the screen when a chat opens | 3 | 0 |
| Alarms per day, after the phone boots, with no scheduled message | 1,440 | 0 |
| Endless animations on each received media not yet downloaded | 1 | 0 |

These are counts made in the APK, not time. Only the app launch was timed: see the [changelog](CHANGELOG.md).

### 12. Routine that erases the app's data

If the mod's code is tampered with in certain ways, a trap erases all of the app's data 5 minutes later, chats included.
It was not triggered in v3, and v4 disabled it.

## What looks like spying but is not

- Reading deleted messages and contact names: it is the deleted message notice, with no upload found.
- Intercepting view-once media: it is the feature to view again and download.
- Accessing the clipboard: it copies captions and status texts.
- Replacing the Android identifier: it generates a random value in place of the real one.

## Clean version

What changed in each version is in the [**changelog**](CHANGELOG.md).

| Version | SHA-256 | Edits | Tested on a device (moto g54, Android 15) |
|---|---|---|---|
| **v7** (current) | `ed5f27c6cfaf9cfcea9a89fa6cb3b8a01015915b01a27f117b621e88801be238` | 341 in 20 of the 20,004 files ([list](build/changes-v7.json)) | Installed over v6, data kept, opened the home screen dozens of times without crashing. Chats, settings and prolonged use not tested |
| v6 | `917bc07239a1712fff300fee89404b416426a727bf66496c44dabdaf7d56d6af` | 312 in 19 files ([list](build/changes-v6.json)) | Installed over v5, opened without crashing or asking to link again; launch timed. Chats and prolonged use not tested |
| v5 | `c598fb929f8dff1b40036d89fa3d02a36324a360312b4bc3dcd0bf241959e972` | 174 in 18 files ([list](build/changes-v5.json)) | Installed over v4, opened without crashing or asking to link again. Performance gain, cleanup button and prolonged use not tested |
| v4 | `4624b8875812eba389c049d9535e0ff38e7da2922ae290b3dd004ba571f95dc7` | 167 in 17 files ([list](build/changes-v4.json)) | Installed over v3, opened without crashing or asking to link again. Prolonged use not tested |
| v3 | `6e7b2eb8a49dcd3112113795aa9310c64799ea51c02d0152fbc92e7c74b7646e` | 116 in 13 files ([list](build/changes-v3.json)) | About 2 minutes of use without crashing |

All five are in [**Releases**](https://github.com/YuukiFST/gbwhatsapp-exposed/releases).

- v3 to v7 share the same signature: each installs over the other without losing data, which also lets you go back.
- They do not install over the original GB, because the signature changed. Save your chats before uninstalling it.
- The ban risk remains.
- The manual backup still has no password.

## If you use GBWhatsApp

1. Save what you need and register your number in the official WhatsApp. It is the safest option.
2. Delete the `GBBackups` folder from the phone.
3. Review "Linked devices" and turn on two-step verification.
4. Do not install "updates" received by link.

## Contents

| Path | What it is |
|---|---|
| [`CHANGELOG.md`](CHANGELOG.md) | What changed in each clean version |
| [`research/report/REPORT.md`](research/report/REPORT.md) | Technical report, with limits and indicators |
| [`GBWhatsApp-presentation.html`](GBWhatsApp-presentation.html) | 14-slide presentation; download it and open it in a browser |
| [`research/scripts/`](research/scripts) | Scripts for the analysis and for building the clean version |
| [`research/evidence/`](research/evidence) | Hidden addresses, manifest differences and compile profile |
| [`build/`](build) | Exact list of every change |
| [`.perf/`](.perf) | Performance metrics and regression gate |

The original APK and the code extracted from it are not here.
Independent project, not affiliated with WhatsApp, Meta or the authors of the mod.
