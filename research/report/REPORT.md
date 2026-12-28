# GBWhatsApp Pro v27.21: static security analysis

Date: 2026-12-22. Audit of v3 and versions v4 to v7: 2026-12-23.
From v8 on, the clean version is called Inari: that version changes the name, the icon, the theme, the default privacy options and the notification switch, and removes the theme store and colour pickers mentioned below.

## Summary

This sample does not contain the known indicators of CanesSpy or Triada, and we found no background upload of messages or contacts, either in the modder's Java code or in the 741 recovered native functions.
That does not make it safe.
It opens hidden web pages from a button in the chat, has buttons that send ads for the mod in the user's name, copies the app's private area to a shared folder every day, keeps remote channels of the modder and uses a signature that anyone can reproduce.

The original APK was not run.
v3 was used on a phone for about 2 minutes; v4 to v7 were installed on top and opened the home screen without crashing.
What depends on runtime behavior is under "Limits".

## Sample

| Field | Value |
|---|---|
| File | `GBWhatsApp_Pro_v27.21.apk` (166,539,805 bytes) |
| Package | `com.gbwhatsapp` |
| Declared base | WhatsApp 2.26.49.81 |
| MD5 | `e8bc27b0b5371c2fe6d3c92ee4634921` |
| SHA-1 | `49f04dabf6849233f9140cbaaf91940b776570a7` |
| SHA-256 | `f63177f92164c94c8c08bfce8124c89ea4dab0b4c29a2b20d031cf076e0d65f8` |
| Certificate (SHA-256) | `a40da80a59d170caa950cf15c18c454d47a39b26989d8b640ecd745ba71bf5dc` |

Origin: a MediaFire link, according to the user; the URL was not recorded.
The results apply to this hash, not to every APK called "GBWhatsApp".

Comparison: official APK downloaded from whatsapp.com, version 2.27.1.71, signed by WhatsApp LLC, SHA-256 `66967b0d9bf6a065c1f095d29fac5da1010feda81740db9578f0ea7e3c260892`.
The versions differ, so some of the differences may come from Meta itself.

## Findings

### 1. Critical: signed with Android's public test key

The certificate is identical to the `testkey` published in the Android source code (same fingerprint and same serial number).
The matching private key is also public.
Anyone can produce an APK that Android accepts as an update of this app, inheriting its data, as long as the victim installs it.
The `versionCode` is 2147483647, the maximum value, so the version does not help tell a legitimate update apart.

### 2. High: invisible pages triggered by a button in the chat

The "big text" feature of the floating menu triggers hidden web traffic:

1. The layout `abu_saleh_fab_menu.xml` calls `Conversation.gotoToggleBigText`.
2. That calls `TTR.BigText`, which on first use calls `FreeMem`.
3. Despite the name, `FreeMem` creates two WebViews with JavaScript enabled that are never shown.
4. They open addresses on `http://portalmod.xyz/`, one of them encrypted in the code.
5. The server can tell the app to identify itself as Safari on Windows.

The pattern is consistent with traffic or ad fraud; the purpose is our inference.
The connection is unencrypted HTTP, so whoever controls the network or the domain decides which page runs.
On 2026-12-22 the domain answered with a redirect to `/lander`, typical of a parked domain: it may have changed owner or may do so.

### 3. High: automatic daily backup without encryption

On first run, the mod schedules `FMBackupReceiver` to run every day, without asking.
It packs the app's entire private folder, except `lib` and `emojipacks`, into a ZIP without a password inside `GBWhatsApp/GBBackups`, on shared storage.
That includes message databases, preferences and credentials kept in that area.
Other apps with broad file access can read the copy.
We found no upload of this file over the network.

### 4. High: remote content and update channel

Opening the home screen triggers the update check:

- It reads `ChangeLogGB.txt` on the GitHub repository `Abu3Saleh/plus`, whose address is in triple Base64. The download link comes from the server and opens in the browser.
- The server can send an expiry value that forces the app to restart.
- It queries a blog of the modder, sending the package name and the version. If the answer is JSON, the app downloads media and shows it as news among the statuses.

Today the blog returns ordinary HTML, so the media channel is inactive, but it can be turned on without updating the app.
On each query, the servers receive at least the IP address and the time of use.

### 5. High: identity spoofing

The class `Masverification` replaces the signature, package name and install source in dozens of places, including the function that requests Google's integrity token.
This lets the app pass for the original and is a risk to the account: WhatsApp states that unofficial apps violate its terms of service.

### 6. Medium: extra permissions

Present here and absent from the official APK we compared:

| Permission | Effect |
|---|---|
| `MANAGE_EXTERNAL_STORAGE` | broad access to the files on the device |
| `SYSTEM_ALERT_WINDOW` | drawing over other apps |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | asking to stay active in the background |
| `KILL_BACKGROUND_PROCESSES` | closing processes of other apps |
| `USE_EXACT_ALARM` | exact alarms |

`RECEIVE_SMS` exists in the official app and does not appear in this sample.

### 7. Medium: components exposed to other apps

The mod's settings (`AllSettings`), the auto-message receiver and the backup receiver are exported without requiring a permission in the manifest.
We did not test whether this is exploitable.

### 8. Medium: translation sends the message to third parties

When translation is used, the selected text goes to Yandex or Google.
It is a user action, but it takes the content out of end-to-end protection.

### 9. High: ads sent in the user's name

The floating chat menu (`abu_saleh_fab_menu.xml`) has two buttons that send ads to the open contact, without asking for confirmation:

- `Conversation.Abo_Saleh_Impress_Icon` fills the text field with `Abo_Saleh_Sends` and presses the send button.
- The "bomb" (`com.mod.bomfab.bomb.AutoText`) does the same with `Abo_Saleh_Send`, 3 times by default, until the user changes the text.

Both messages carry a link to the modder's blog and another to the modder's Telegram channel, and `Abo_Saleh_Send` is written in the first person ("I use GBWhatsApp...").
There is a third text, `mesaj_sifreleme_bilgi`, which presents itself as an automatic message; we found no code that sends it.
A user reported a GB invitation that, once accepted, sent several links in the chat.
We did not find a "yes" dialog with that effect in this version; the buttons above are the closest behavior.

The mod also opens a news window with promotional links on its own, on first run and after each update.

### 10. High: "Update WhatsApp" link hijacked to the modder's blog

The mod changed two of Meta's own methods, `LX/Nw4;->A02` and `->A03` (`classes12.dex`), which provide WhatsApp's update address.
In the official app they point to the Play Store and `whatsapp.com`.
In the mod, they return a page on `almobrmg-almohtref2019.blogspot.com`, hidden by an XOR cipher.
The address is used in more than 30 places: expired version, calls, QR scanning, migration, groups and other "update WhatsApp" notices.
It depends on a tap and sends no data, but it leads the victim to install another APK of the mod, with a signature anyone can reproduce.

### 11. High in the original, inactive in v3: trap that erases the app's data

`TTR.ClearAppData` runs `pm clear` on its own package.
`TTR.DoFireBlank` schedules it for 5 minutes later when the check of an encrypted text of the hidden pages fails.
It is an anti-tampering protection: whoever edited those texts would lose the chats.
We did not test whether Android lets the app run that command.

### 12. Medium: components protected by permissions the app does not define

The mod renamed the `com.whatsapp.permission.*` permissions to `com.gbwhatsapp.permission.*`, but six components for registration, migration and security code still require the old name.
So another app decides who has access: the official WhatsApp, if installed, or any app that declares the permission.

## Performance

We found no spyware or miner that explains the slowness.
Part of it comes from harmful routines (hidden pages and daily backup), already removed in v1.
The rest are defects in how the mod was built:

| Cause | Original | v4 |
|---|---|---|
| Code files covered by a valid compile profile | 0 of 17 | 17 of 17 |
| Important methods Android can compile in advance from the APK's profile | 0 | 22,058 |
| The app installs that profile without depending on the Play Store | no | yes |
| Mod functions that repeat the lookup of icons and texts by name | 4 | 0 |
| Places in the code that write to disk and block the screen when a chat opens | 3 | 0 |
| Times per day the phone wakes up, after booting, because of scheduled messages, even with none | 1,440 | 0 |
| Endless animations on each visible received media not yet downloaded | 1 | 0 |
| Static fields that keep the last closed chat in memory | 2 | 0 |
| Preference reads at launch whose result was discarded | 1 | 0 |

The profile tells Android which parts of the app to compile before use.
The mod changed the code and kept the old profile, which Android discards because the checksum does not match.
In the official WhatsApp used for comparison, 16 of 16 files match.
We rebuilt the profile from the old one: 21,651 methods came from it and 422 belong to the mod.

The app only installed the profile at the request of the store or ADB.
Since v3 it does so the first time the home screen opens and after each update.
Compilation happens later, when Android optimizes in the background, usually with the phone idle and charging.
To force it: `adb shell cmd package compile -m speed-profile -f com.gbwhatsapp`.
After an install, open the app once before that command, because the profile is written on first launch.

The scheduled message alarm was turned on every time the phone booted.
In v3 it only starts to exist after the scheduled messages screen is opened, but from then on it came back on each boot, even with an empty list.
In v4 it only comes back if there is a scheduled message.
Opening the screen still turns the alarm on until the next boot.

The numbers are counts made in the APK.
Launch time was measured only from v5 on; smoothness and battery were not measured.
On the phone, with v3 in the background, the app used 159 MB of memory (PSS) plus 32 MB of swap; there is no measurement of v4 or the original to compare.
About 1h30 after being installed, v3 was still in `status=verify`, that is, with no compiled code.
That is expected before the background optimization.
The gain tends to be larger right after installing or updating, because with use Android creates its own profile.
The metrics and the regression gate are in `.perf/`.

### v5: scrolling, memory and cleanup

Built on 2026-12-23, SHA-256 `c598fb929f8dff1b40036d89fa3d02a36324a360312b4bc3dcd0bf241959e972`, 174 edits in 18 files (`build/changes-v5.json` in the git history).
It was installed over v4 on the moto g54 and opened the home screen without crashing; the gain below is expected from reading the code, not measured.

| Cause | v4 | v5 |
|---|---|---|
| Empty 300 ms animation on each message that enters the screen (`JazzyHelper`) | 1 | 0 |
| Static menu item that keeps the old home screen in memory (`yo.L`) | 1 | 0 |
| `largeHeap`, which doubles the limit of several WhatsApp image caches (1/8 of `maxMemory()` each) | yes | no, as in the official app |

In the empty animation, Android marks the bubble as busy (`setHasTransientState`) and `AbsListView` does not return it to the recycling list.
Users who choose a chat animation still get it.

The "Clear GBWhatsApp Logs" button became "Clear Cache": it erases `getCacheDir()` and the logs, and shows the combined size.
The earlier version ignored the cache and counted only log files of 1 MB or more.

Measured on the moto g54 with v4: 7.7% of frames were late, against 2.8% in the official app.
The comparison is only indicative: usage was different, and the GB process had started before the code was compiled.
With GB in the background and no screen registered in the system, 2 screens and 1,963 elements remained in memory.
It is not proven that `yo.L` is the only cause.

Not changed: the mod turns off WhatsApp's daily cleanup (`DAILY_CRON`), and the app's other scheduler does not replace it.
Turning it back on would bring back 68 of Meta's tasks, some of them for statistics.

### v6: launch

Built on 2026-12-23, SHA-256 `917bc07239a1712fff300fee89404b416426a727bf66496c44dabdaf7d56d6af`, 312 edits in 19 files (`build/changes-v6.json` in the git history).
It was installed over v5 on the moto g54, with the data kept, and opened the home screen without crashing.

| Launch with the process ended, up to the home screen | v5 | v6 |
|---|---|---|
| Median | 697 ms (8 launches) | 662 ms (12 launches) |
| Minimum and maximum | 670 and 722 ms | 641 and 692 ms |

The first launch of v5 (975 ms) was left out of the median; with it, the median is 705 ms.
The two versions were measured in sequence, on the same device, with `.perf/measure/launch_phone.sh` and the code compiled the same way (`speed-profile`).
The order was not reversed, so part of the difference may come from the state of the device.

| Where | What changed |
|---|---|
| Compile profile | 610 methods and 206 classes of the launch that were missing, because the methods inserted by the mod shifted the marks |
| Home screen layout | The bar of another style and 7 zero-size elements, which were built without appearing, are gone |
| Start | A preferences file written and never read is gone; fonts load only when used; 5 notification channel calls became 1 |
| Resources | 120 lookups by name, among 93,546 names, became fixed codes (`fixed_ids.json`, checked by `verify_ids.py`) |
| Home screen | The widget is only notified when one exists; the identifier of each chat is computed once |
| Chat | The translation network client is created only when translating; quick view is built only when turned on; the emoji button is painted once |

The gain when opening chats was not measured.

### v7: chats, lists and battery

Built on 2026-12-23, SHA-256 `ed5f27c6cfaf9cfcea9a89fa6cb3b8a01015915b01a27f117b621e88801be238`, 341 edits in 20 files (`build/changes-v7.json` in the git history).
It was installed over v6 on the moto g54, with the data kept, and opened the home screen dozens of times without crashing.

| Cause | v6 | v7 |
|---|---|---|
| Floating menu built on every chat | 1 | 0 |
| Invisible emoji effect layers, redrawn every 50 ms even when turned off | 2 | 0 |
| Network clients created at start for the theme store | 2 | 0 |
| Databases opened at start for an option that is off | 1 | 0 |
| Repaints of the bottom bar on each layout pass | 1 | 0 |
| Native resets for each row that leaves the chat list | 1 | 0 |
| Places that read a chat identifier through native code | 13 | 0 |
| Copies of the whole message on each key | 1 | 0 |

These are counts made in the APK; their effect on time and battery was not measured.

| Launch with the process ended, up to the home screen | v6 | v7 |
|---|---|---|
| Median | 675 ms (17 launches) | 646 ms (23 launches) |
| Minimum and maximum | 611 and 703 ms | 613 and 694 ms |

Both were compiled with `speed-profile`; the first launch of each round was left out.
The difference is below the 5% threshold of the regression gate, so it does not count as a gain.
Without compiled code, the two versions also tied: 833 ms on v6 and 836 ms on v7.

Removed because the owner does not use them: the floating menu, including the big text button, and the emoji effects, whose options remain in the settings with no effect.
The theme store now uses the translation network client, and its server may refuse it.

The first build of v7 crashed at launch, because an edit read a private field of another class.
It was never published.
ART reports that only when the instruction runs, so `verify_registers.py` could not see it; `verify_access.py` now checks every new reference to the app's own code.

### v8: Inari, compiled code and less background work

Built on 2026-12-26, SHA-256 `0146e3240d9dd0cea1b469b4802fd75ce5bad57ae62da886012ca3b6e8f1567e`, 1,408 edits in 347 files (`build/changes-v8.json`).

| Cause | v7 | v8 |
|---|---|---|
| Compile profile where Android 15 looks at install time | no | yes |
| Methods compiled ahead of time | 22,687 | 24,090 |
| Checks per second of what is on the home screen, for WhatsApp's statistics | 10 | 1 |
| Database opened for each text message to look for automatic replies, with none set | 1 | 0 |
| Decodes of the user's own photo per change of tab, for a hidden menu | 1 | 0 |
| Databases opened at start that no code reads | 1 | 0 |

These are counts made in the code. The alarm of the scheduled messages, which rings every minute once its screen was opened, now ends when the list is empty.

The first item explains an old difference: Android 15 reads `assets/art-profile/baseline.prof` in format 015, and the APK only had `assets/dexopt/baseline.prof` in format 010.
An installation by adb therefore left the app without compiled code until it had been used.

### v9: circles, banners and a new signature

Built on 2026-12-27, SHA-256 `0476cf40786ecb05aa9abe5729ed3168cc76e46a30f284616ba3e7ac49025f6a`, from the v8 file with `scripts/repack.py`.
Against v8 only these files differ, besides the signature: `classes18.dex` (the code of `brand/src`), `resources.arsc` (the version text and the colour of the read tick) and the three compile profiles.
The signing key of v3 to v8 was lost, so v9 has a new certificate (SHA-256 `7f51c4403d752db85b211221e453867594f36ea2af7c1e52cb15a187d3222342`).

Measured on the moto g54 with `dumpsys gfxinfo`:

| Screen | Frames | Late |
|---|---|---|
| Contact page, scrolling | 446 | 2 (0.45%) |
| Contact page, at rest for 5 s | 0 | 0 |
| Chat list, scrolling | 1,442 | 9 (0.62%) |

v8 was not measured this way on the phone.
A backup made in v8 was restored in v9 with the login and the chats kept.

### v10: themes for the whole chat

Built on 2026-12-27, SHA-256 `a21c21109210e3541191b41ebce5e726f07ab80e6ebaa2218471c05b028653bf`, from the v9 file with `scripts/repack.py` and the same certificate.
It changes the code of `brand/src`, the version text and the compile profiles.

Checked on the moto g54, installed over v9 with the login, chats and banners kept:

- Answered messages show blue ticks and the last unanswered one stays grey, in a chat whose contact never sends the "read" notice.
- After a message sent from further up, and after several in a row, the chat is at its end. The fix of v9 for this never ran: it looked for the list by the name of its class, and the mod uses a subclass.
- A theme chosen, changed and removed from inside the chat, with the background, bubbles, bar, field and button following each time.
- The rain, in a screen recording: 338 frames in 6.8 s, and no gap over 40 ms while it falls.

The static gate has 27 of 28 metrics equal or better, with 24,489 precompiled methods against 24,101.
The APK grew from 162,277 to 162,546 KB (0.17%), over the limit of 0.1%; the owner accepted the new size as the baseline.
Scrolling a long chat with a theme on was not measured.

### v13: a package of its own

Built on 2026-12-28, SHA-256 `8526daa890803372a0ae3317576581d5b653da4648bc33bf757677d056680946`, from the v12 file with `scripts/rename_app.py` and the same certificate.
The package is `com.inari.chat`. The manifest, 17 DEX files, `libstub.so`, the resources and the two changelogs of the mod changed; no other code did.
`scripts/verify_rename.py` finds the same 530 thousand methods with the same size in both versions, and no trace of the old name: only `GB` as a unit, as a language code and inside unrelated names is left.
In 11 methods the count of outgoing registers is lower, because the writer works it out again.

On the moto g54 it installed beside v12 and opened its first screen without crashing.
Linking the account, receiving messages and restoring a converted backup were not tested on the phone.

## Checked and not found

- Domains, paths and commands of CanesSpy and Triada published by Kaspersky.
- Common ad or analytics SDKs (AppLovin, Unity Ads, AppsFlyer and others), by class name.
- POST uploads in the modder's Java code, except translation.
- Loading of external DEX files in the modder's Java code.

A crash collector (ACRA) able to read the IMEI is included, but we did not find where it is started.
There are methods to send SMS and install APKs with root in the `TTR` library; we did not find who calls them.
On Meta's original telemetry: the mod already diverts the upload of crash logs to `https://localhost`, but keeps the usage statistics (`w:stats`) and performance metrics (`wa_qpl_data`).
Those two also exist in the official app.

## False positives discarded

The criterion was to require collection and upload in the same flow.

| Suspicion | Conclusion |
|---|---|
| `libstub.so` hides servers | All 741 functions were recovered. Four use the network, only with GET to check the version, and none has a caller we could find. Dormant code. |
| `Smup1.start` at startup | It only stores context references. The earlier version of this report treated it as a risk. |
| Functions that read messages and contacts | Deleted message or status notice and bubble formatting. No upload. |
| Clipboard access | Copying captions and status text. |
| Pages, profiles and contacts loaded by the mod | Local images or media opened by a tap. No automatic network output of the mod remains in v3 or v4. |
| `libopustool.so` imports network functions | They come from the open source `opusrtp` tool; the app only converts local voice notes. |
| "Invite a friend" | Texts and addresses equal to those of the official WhatsApp. |
| `getYoAndroidID` | Replaces the real identifier with a random one. |
| `libSecureComponent.so` with `ptrace` | Exists in the official APK with the same size. |
| Tampering detection | Checks ZIP dates, signature names and package; no caller found. |

## Clean version

Current file: v13 (Inari), SHA-256 `8526daa890803372a0ae3317576581d5b653da4648bc33bf757677d056680946`.
It has the 1,408 edits in 347 files of v8 and the changes of v9 to v13, besides the new signature.
The exact list of v8, with the content before and after, is in `build/changes-v8.json`; what changed for the user is in `CHANGELOG.md`.
v1 to v7 are no longer published; their lists of changes are in the git history.

Neutralized in v1: hidden pages, automatic backup, remote updates and notices, the mod's crash reports, unused functions for SMS and root install, and five components open to other apps.
Neutralized in v2: button that sends ads in the chat, default text of the "bomb", automatic news window, Telegram invitations, download menu and the share, download and update rows in the mod's settings.
Also in v2: upload of Meta's usage statistics and performance metrics.
Fixed in v3: compile profile, repeated lookups and boot alarm.
Neutralized in v4: hijacked update link, the author's links in "About" and other screens, "share" invitation, news and credits pages (only the links), trap that erases the data, unused readers of location, IMEI and system log, and chat identifiers written to the log.
Also in v4: upload of Meta's analytics events (Falco), collection of performance metrics, permissions of the six components, widget closed to other apps and the unused permission `KILL_BACKGROUND_PROCESSES`.
Kept: GB features except the floating menu and the emoji effects, manual backup (still without a password), themes and translation.
Not changed: the other permissions, the identity spoofing and WhatsApp's own "Invite a friend".
Meta's server still sees what is inherent to the service, such as IP address and connection time, and may notice that the statistics are missing.

## Audit of v3

Nine lines of analysis and seven independent reviewers examined v3; each change in v4 was reviewed and checked again in the bytecode.

### v3 regressions, fixed in v4

- **Open chat written to the wrong file.** To avoid blocking the screen, v3 started writing the chat identifier with `abu9aleh/mas/utils/Prefs`, which uses `GBWhatsAppriv`; the readers use `WhatsAppriv`.
  Per-contact features, such as wallpaper and privacy, received an empty or old value.
  v4 uses the equivalent class that writes to the right file, also without blocking.
- **Unhandled error.** v3 started using a function whose error handler calls a method that does not exist; in v4 it returns "not found".
- **Leftover of the metrics cut.** The upload was cut in v3, but the collection kept writing files and rescheduling a useless task.

### Refuted or discarded

| Proposal or suspicion | Why it was left out |
|---|---|
| Empty tasks when the home screen opens | Removing them would take away the response of the "Check for updates" button. |
| Database opened on each received message, because of the automatic replies | It is true, but it happens outside the screen thread. The possible fixes would turn the feature off or make it stop when a theme is applied. |
| Skipping the second reading of texts in each `TextView` | Parts of the app would lose their translation. |
| Replacing the scheduled message alarm with one that does not wake the phone | Messages would be late with the screen off. |
| No database is queried on the screen thread | False: there is one short query, once per run, when the first text bubble is built. Kept because it is small. |

### Inconclusive

| Question | What is missing |
|---|---|
| 18 MB copy of the libraries on the device (`extractNativeLibs`) | Reading the code suggests it is safe to change, but a mistake would keep the app from opening. It requires a test on a device. |
| Reaction of the native library to the statistics cuts | The code is compressed in `libs.so`. It still has to be disassembled, or the size of the files in use observed. |
| "Bomb" with an empty text | Probably sends nothing. A settings backup from the original GB may bring the old text back. v7 removed the button. |
| WhatsApp's daily maintenance tasks | The mod turns off one of their alarms; there is another path, but we did not confirm that it covers all of them. |

Changes that depend on the user: removing broad file access (breaks backup restore, themes and the status splitter) and the floating window (the notice becomes an ordinary one).

## Limits

- No real traffic was observed.
- v3 was tested on a moto g54 with Android 15, as a linked device: it opened and was used for about 2 minutes without crashing.
- v4, v5, v6 and v7 were each installed over the previous one on the same device: the data was kept and the app opened the home screen without crashing. The other screens and features changed in them, the chats and prolonged use have not been tested yet.
- The profile, register and access checks do not replace Android's verifier, which only runs on the device.
- The absence of callers was checked statically; reflection could escape it.
- The code mixed into Meta's classes was checked only at the points where it calls the mod.
- Another copy with the same name may be different.

## Indicators

```
portalmod.xyz
upfileapp.9aleh.com
app.9aleh.com
9aleh.com
masmods.com
watsbplus.com
almobrmg-almohtref2019.blogspot.com
tranggaken.wordpress.com
raw.githubusercontent.com/Abu3Saleh/plus/
```

These are domains linked to the mod, not necessarily malicious.

## Recommendations

1. Do not install it. If you already use it, export what you need, uninstall it and register the number in the official WhatsApp.
2. After switching, review "Linked devices" and turn on two-step verification.
3. Never install an "update" of this app: the signature does not prove who made it.

## How to reproduce

Tools: REA 7.0.0, jadx 1.5.7 and Apktool 3.0.3.

```
rea inspect-apk-signature <apk>
python -I scripts/dexscan2.py <apk> evidence/dex
python -I scripts/decode_hidden.py evidence/mod-src/sources
python -I scripts/xref.py <apk> Lcom/mod/
python -I scripts/manifest_diff.py evidence/official/AndroidManifest.xml evidence/decoded/AndroidManifest.xml
python -I scripts/profile_check.py <apk>
python -I scripts/verify_registers.py <original.apk> <clean.apk>
python -I scripts/verify_access.py <original.apk> <clean.apk>
```

The name and the theme of Inari are in `scripts/brand_edits.py`, its own screens in `../brand/src` (compiled by `../brand/build_dex.sh`), and `../brand/render.py` draws the icon.
The default privacy options, the notification switch, the removals and the v8 battery edits are in `scripts/feature_edits.py`; the settings are in `scripts/settings_edits.py` and the pause of the official app in `scripts/pause_edits.py`.

Any change in a DEX file invalidates the profile. To build a version: run `clean_apk.py` without a profile, create the profile of that APK with `profgen bin evidence/perf/rules.txt`, once as `baseline.prof` and once with `--profile-format v0_1_5_s` as `baseline15.prof`, and run `clean_apk.py` again with the profile folder.
A version that changes only `brand/src` can start from the previous release instead: `repack.py` takes the place of `clean_apk.py` in the same steps.
v13 came from v12 with `rename_app.py`, which needs smali-dexlib2 3.0.9 and guava; later versions start from v13 with `repack.py`.

## References

- Kaspersky, CanesSpy: https://securelist.com/spyware-whatsapp-mod/110984/
- Kaspersky, Triada: https://securelist.com/triada-trojan-in-whatsapp-mod/103679/
- WhatsApp, unofficial apps: https://faq.whatsapp.com/1217634902127718
