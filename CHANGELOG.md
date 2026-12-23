# Changelog

Changes in each clean version of GBWhatsApp Pro v27.21, newest first.
All of them start from the same original APK, and each one includes everything the earlier ones did.
"Not measured" means the change was confirmed in the code, but nobody timed its effect on a phone.

## v7 (2026-12-23)

Lighter chats and lists, with two extras removed. 341 edits in 20 files ([full list](build/changes-v7.json)).

**Removed**

- **Floating chat menu:** the message bomb and its settings, the heart, the "thank you" button and the big text button, which existed only there.
- **Emoji effects:** falling emojis and the effect when you tap, on the home screen and in chats. Their options still appear in the settings but do nothing.

**Improved** (not measured, except the launch)

- **Battery:** even when turned off, the emoji effects redrew an invisible layer every 50 ms.
- **Typing:** the whole message is no longer copied on each key.
- **Chat list:** each row that leaves the screen no longer resets eight properties, and chat identifiers are read without going through native code.
- **Home screen:** the bottom bar is painted once instead of on every layout pass.
- **Launch:** the theme store's network client, the image loader and a database for an option that is off are no longer created at start. The time did not change beyond the margin of error: median of 675 ms on v6 (17 launches) and 646 ms on v7 (23 launches).

**Side effect**

- **Theme store:** it now identifies itself differently and its server may refuse it.

## v6 (2026-12-23)

Faster launch, with no feature removed. 312 edits in 19 files ([full list](build/changes-v6.json)).

- **Launch:** with the app closed, the home screen went from 697 to 662 ms (median, moto g54), about 5% faster. The two versions were timed in sequence, so part of the difference may come from the state of the phone.
- **Home screen:** elements that never appeared are no longer built.
- **Icons and texts:** 120 lookups by name became fixed codes.
- **Chats:** the translation and quick view components are created only when used (not measured).

## v5 (2026-12-23)

Smoother scrolling, less memory and a cache button. 174 edits in 18 files ([full list](build/changes-v5.json)). Gains not measured.

- **Scrolling:** each message that entered the screen started an empty animation, which got in the way of reusing the bubbles. If you chose a chat animation, it still works.
- **Memory:** an old home screen could stay in memory, and the limit of the image caches was twice the one in the official app.
- **"Clear Cache" button** in the GB settings: erases the cache and the logs, without touching chats, media, backups or the connection. It was called "Clear GBWhatsApp Logs" and erased only the logs.

## v4 (2026-12-23)

Fixes for v3 and the rest of the mod author's links. 167 edits in 17 files ([full list](build/changes-v4.json)).

**Fixed**

- **Per-contact options:** GB options such as wallpaper and privacy per chat recognize the open chat again. v3 had broken this.
- **Unhandled error:** an icon and text lookup introduced in v3 now returns "not found" instead of failing.

**Removed**

- **Hijacked update link:** "Update WhatsApp" points to the official site again.
- **Remaining promotion:** the author's links in "About" and other screens, and the "share" invitation.
- **Data-erasing trap:** the routine that could erase the app's data was disabled.
- **Tracking:** Meta analytics events, local collection of performance metrics, unused readers of location, IMEI and system log, and chat identifiers written to the log.

**Improved**

- **Background work:** no alarm when there is no scheduled message, and no endless animation on media not yet downloaded.
- **Protection from other apps:** six components now require permissions that this app defines, and the widget is closed to other apps.

## v3 (2026-12-22)

First version tested on a phone, focused on slowness. 116 edits in 13 files ([full list](build/changes-v3.json)).

- **Compile profile:** rebuilt, so Android can prepare the app's code in advance.
- **Repeated work:** icons and texts are no longer looked up by name on every use.
- **Opening chats:** disk writes that blocked the screen were removed.
- **Boot alarm:** it no longer starts by itself every time the phone is turned on.
- **Known defect, fixed in v4:** per-contact options might not recognize the open chat.

## v2 (2026-12-22, not published)

Removal of advertising and statistics. 99 edits in 10 files ([full list](build/changes-v2.json)).

- **Ads in your name:** the button that sent an ad to the open chat and the default text of the "bomb".
- **Promotion inside the app:** the automatic news window, the Telegram invitations, the download menu and the rows to share, download and update.
- **Statistics:** uploads of usage statistics and performance metrics to Meta.

## v1 (2026-12-22, not published)

Removal of the harmful parts. 30 edits in 4 files ([full list](build/changes.json)).

- **Hidden web pages** opened by the big text button.
- **Automatic daily backup** without a password in a shared folder.
- **Remote channel of the author:** update, notices and forced restart.
- **Crash reports** sent by the mod.
- **Unused capabilities** to send SMS and to install apps with root.
- **Open components:** five that other apps could trigger.
- **Signature:** the public test key was replaced with a private one.
