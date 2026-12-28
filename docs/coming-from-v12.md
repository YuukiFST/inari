# Bring your chats from v12 or older

v13 has its own package (`com.inari.chat`) and folders. An older backup has to be converted before v13 can restore it.
The converter was tested with made-up data, not yet with a real account: keep the old app installed until you have checked the new one.
If anything fails, connect v13 with the QR code instead.

You need a PC with Python 3.12 or newer and this repository.

1. In the old Inari: three dots > **Inari Settings** > **Backup** > **Backup Inari data**. Wait until it ends, then force-stop the app and do not open it again: two copies of the same account must not run together.
2. Copy `GBWhatsApp/GBBackups/com.gbwhatsapp.zip` and the folder `Android/media/com.gbwhatsapp` from the phone's storage to the PC.
3. Run `python research/scripts/migrate_backup.py com.gbwhatsapp.zip com.inari.chat.zip com.gbwhatsapp`. The last name is the media folder.
4. Install v13 and give it access to all files.
5. On the phone, create `Inari/Backups` and put `com.inari.chat.zip` in it. Copy what is inside the PC's `com.gbwhatsapp` folder to `Android/media/com.inari.chat`.
6. Open v13 and tap **Other options**, then **Restore backup**. The app closes; open it again.
7. When your chats and media are there, uninstall the old one.

v8 and older work the same way.

The backups have no password and hold your whole account: delete all copies from the phone and the PC afterwards.
