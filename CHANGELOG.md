# Changelog

Inari starts from a WhatsApp mod with its ads, hidden pages, automatic backup and remote control removed. The [report](research/report/REPORT.md) lists each finding.

## v13 (2026-12-28)

Inari is now an app of its own. It **does not update** v12 or older: it installs beside them, and your chats come with the QR code or with a [converted backup](docs/coming-from-v12.md).

**Changed**

- **Package:** `com.inari.chat`, with its own permissions, content providers and icons. Android and apps that look at the package no longer take it for the mod it came from, and the two can be installed together.
- **Folders:** backups are in `Inari/Backups`, themes in `Download/Themes` and media in `Android/media/com.inari.chat/Inari`.
- **Texts:** the name of the old mod is gone from every language, the version line and the messages kept in v8. The credit to its author stays, without the name.
- **Links:** "Update" and the leftover links to the mod's site now point to the releases of Inari.

WhatsApp's servers can still tell that this is not the official app, and the risk of a ban is the same.

## v12 (2026-12-28)

Installs over v11 and keeps your chats.

**Added**

- **Faster way back when disconnected:** **Connect** opens the official app of the same phone right at the question about linking Inari. It still asks for your fingerprint and has to scan the QR code on another screen. `python research/scripts/connect.py` makes the PC that screen, with the phone on USB.
- **Sign-in screens in the theme:** disconnected, terms, connecting and "bringing your chats" now look like the rest of Inari. The app's own screens stay underneath and do the work.
- **Silence Inari in the home menu:** one switch for notifications, calls, the tone inside an open chat and the mod's own alerts (online, typing, profile and status views, hidden chats). Turning it off brings back what was on. The **Silent** block of the settings does the same, and holding it opens Android's own notification settings.

## v11

Installs over v10 and keeps your chats.

**Added**

- **Rename a contact without leaving Inari:** the pencil on the contact page asks for the new name and writes it in the phone's contacts. Without permission to write them, it opens the contacts app as before.

## v10 (2026-12-27)

Installs over v9 and keeps your chats, banners and frames.

**Added**

- **A theme for the whole chat:** the drawings now dress the open chat too: a scene behind the messages, bubbles, the bar at the top, the message field and the send button. The contact page follows with the drawing over the photo and its buttons in the same colour. **Customize** has four tabs: **Set** puts one drawing everywhere at once, and **List**, **Frame** and **Chat** change one place.
- **Rain when a chat opens:** petals, hearts, leaves or sparks of the chosen drawing fall for a few seconds when you choose it, and then at most once every six hours for each chat. It can be turned off for each chat, and it stays off when the phone's animations are off.
- **Special date:** the contact page tells how long you have been together, or known each other. When a month or a year is complete, it says so and the rain comes back more often.

**Fixed**

- **Grey ticks on a message that was already answered:** a person who turned read receipts off never sends the "read" notice, so the two ticks stayed grey even after the answer. Now a delivered message turns blue inside the chat once the person writes after it. Groups are left out, and the message's own info page still shows only what WhatsApp confirmed.
- **Sending several messages:** v9 said the chat goes to its end after a message of yours, but that part never ran, because the chat list of the mod has another name than the one it looked for. It works now.

## v9 (2026-12-27)

**Installing over v8 does not work:** v9 is signed with a new key, because the old one was lost, and Android refuses an update signed with another key. Follow [Coming from v8](README.md#coming-from-v8) to keep your chats.

**Added**

- **Banners and frames for a chat:** 15 drawings, eight of them romantic (red thread, hearts, roses, swans, constellation, rings, cherry blossom, camellia). A banner goes behind the row in the chat list and a frame goes around the photo; use one, both or neither. Hold a chat and tap the brush, or open the contact page and tap **Customize**.
- **Circles:** put chats in Love, Family, Friends, Work or a circle you name. The chat list gets one section per circle, which opens and closes with a tap, and an icon per circle beside the filters shows only that one. A switch on the same page turns the sections off.
- **Edit the contact's name:** a pencil beside the name on the contact page. It opens that person in the phone's contacts, because a linked device takes its names from the official WhatsApp, which reads them there.

**Fixed**

- **Contact page scrolling:** the page laid itself out again without end and dropped frames while it scrolled. It now settles once and scrolls smoothly.
- **Sending several messages:** the chat goes to its end after a message of yours, also when it had fallen behind. A message from someone else does not move what you are reading. (This one had no effect in v9 and works from v10.)
- **Ticks in the chat list:** the ticks of a read message are blue, as they are inside the chat. They were grey, and could also stay behind until the list was touched.

## v8 (2026-12-26)

The app is now called **Inari**, with its own icon, its own black theme and its own home, settings and contact screens. First version under this name. 1,408 edits in 347 files ([full list](build/changes-v8.json)).

**Changed**

- **Name and icon:** "Inari" and a white fox mask replace the name and icon of the mod, in every language. The "from Meta" line on the start screen is gone, because this app is not from Meta.
- **Theme:** black, dark only, with the Geist font ([licence](brand/OFL-Geist.txt)). Scripts Geist lacks, such as Arabic, use the phone's font.
- **Chat list:** compact rows with a square photo, the last message, the ticks beside the time, a green dot for who is online, and typing or recording as it happens. Every row has the same height, so a new message only takes its chat to the top and moves nothing else. Opening the app no longer pushes the list down when the filters arrive.
- **Home bar:** tabs, search and menu in one thin line at the bottom. All pages start at the same height. The menu has its own icons, and a mode that is on shows a filled one.
- **Chats:** new bubbles and quotes, a Sakura or plain black wallpaper, and a compact top bar and message field. A wallpaper you chose yourself stays.
- **Settings:** one first screen with live blocks, search over every setting, and one switch where the mod had three (contacts, groups and broadcasts).
- **Contact page:** a new layout with the same functions.

**Added**

- **Pause official:** puts the official WhatsApp offline on this phone, so only Inari receives and notifies. A local VPN takes the traffic of that one app and leads nowhere: nothing is read or sent, and no other app passes through it. Turn it on or off in the phone's quick settings, in the Inari menu or in Settings. Android allows one VPN at a time, so it cannot run next to another one.
- **Reminder:** linked devices are logged out after 14 days without using the official app. While it is paused, a notification asks you to open it every 10 days, or on a day of the week you choose.
- **Hide Notifications:** one switch for people who prefer to be notified by the official app. An incoming call does not ring in Inari and is not refused either.
- **Undo** after deleting or clearing chats: nothing is deleted until the time is over.
- **Select by sliding:** hold a chat, then slide over the others.

**On by default**

The first start turns these on once. Any of them can be turned off afterwards, and the choice stays.

- **Frozen last seen:** others do not see you online.
- **Second tick and blue ticks only after you reply**, in chats, groups and broadcasts. The mod itself warns that hiding the second tick may delay messages.
- **Typing, recording and "audio played" hidden.**
- **View once** media that can be opened again, **deleted messages and statuses** that stay visible, and statuses seen without telling the owner.

**Removed**

- **Suggested channels** on the Updates page.
- **Themes of the mod:** the theme screen and store, the colour pickers and the widget colours. The first start also clears the colours and pictures an old theme had saved.
- **Meta AI:** its button, its place in search and its menu entries are off. To use it, turn on "Show Meta AI" in the settings.

**Kept with the old name on purpose**

- The package, the folders and the settings files, so that v8 installs over v7 without losing data.
- The credit to the mod's author and the texts about features that only work with other users of the mod.

**Performance**

- **Compiled code:** the compile profile is now also where Android 15 looks for it, so the app should no longer run uncompiled after an installation.
- **Battery:** no database opened for each message when there are no automatic replies, no alarm every minute when no message is scheduled, and one check per second instead of ten while the home screen is open.
- **Changing tabs:** the hidden original bar is no longer animated and your own photo is no longer read each time.

The effect of these changes on time and battery was not measured.

