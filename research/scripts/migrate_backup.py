"""Turn a backup made by Inari v12 or older into one that v13 and later can restore.

Usage: python migrate_backup.py <old.zip> <new.zip> [media-folder]
media-folder is a copy of the old app's folder in Android/media; its folders are renamed in place.
The app's package, folders and preference files changed name in v13. Only names and paths change, never the messages.
The output holds the whole account without a password, like the input: delete both after restoring.
"""
import contextlib
import os
import re
import shutil
import sqlite3
import sys
import tempfile
import zipfile

NAMES = (("com.gbwhatsapp", "com.inari.chat"), ("GBWhatsApp", "Inari"))
# The start of a stored path: other texts, such as messages, may name the old app and stay as they are.
PATH = re.compile(r"(?:file://|content://)?(?:/|Media/|com\.gbwhatsapp)")


def rename(text):
    for old, new in NAMES:
        text = text.replace(old, new)
    return text


def rename_value(value):
    return rename(value) if isinstance(value, str) and PATH.match(value) and "\n" not in value else value


def quoted(name):
    return '"' + name.replace('"', '""') + '"'


def convert_database(path):
    """Rename the paths kept in ordinary tables. Returns how many values changed."""
    changed = 0
    with contextlib.closing(sqlite3.connect(path)) as db:
        db.setconfig(sqlite3.SQLITE_DBCONFIG_ENABLE_TRIGGER, False)  # they call functions that only the app has
        db.create_function("rename_value", 1, rename_value, deterministic=True)
        tables = db.execute("SELECT name FROM pragma_table_list WHERE schema = 'main' AND type = 'table' AND name NOT LIKE 'sqlite_%'")
        for (table,) in tables.fetchall():
            columns = db.execute("SELECT name FROM pragma_table_info(?)", (table,)).fetchall()
            for (column,) in columns:
                name = quoted(column)
                changed += db.execute(
                    f"UPDATE {quoted(table)} SET {name} = rename_value({name}) WHERE typeof({name}) = 'text' "
                    f"AND instr({name}, 'gbwhatsapp') + instr({name}, 'GBWhatsApp') AND {name} <> rename_value({name})").rowcount
        db.commit()
        db.execute("PRAGMA wal_checkpoint(TRUNCATE)")
    return changed


def convert_file(name, path):
    with open(path, "rb") as file:
        body = file.read()
    if body.startswith(b"SQLite format 3\0"):
        return convert_database(path)
    new = body.replace(*(name.encode() for name in NAMES[0]))  # same length: also right inside serialized objects
    if name.endswith(".xml"):
        new = new.replace(*(name.encode() for name in NAMES[1]))
    if new == body:
        return 0
    with open(path, "wb") as file:
        file.write(new)
    return 1


def rename_folders(top):
    for parent, folders, _ in os.walk(top, topdown=False):
        for folder in folders:
            if rename(folder) != folder:
                os.rename(os.path.join(parent, folder), os.path.join(parent, rename(folder)))


def main():
    source, target = sys.argv[1:3]
    if os.path.exists(target):
        sys.exit(f"{target} already exists")
    with tempfile.TemporaryDirectory() as folder, zipfile.ZipFile(source) as old, zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED) as new:
        # Files get numbers on this disk, because Android names may not be valid on Windows.
        kept = {info.filename: os.path.join(folder, str(i)) for i, info in enumerate(old.infolist()) if not info.is_dir()}
        for name in list(kept):  # a database needs its journal beside it, under its own name
            for suffix in ("-wal", "-shm", "-journal"):
                if name.endswith(suffix) and name.removesuffix(suffix) in kept:
                    kept[name] = kept[name.removesuffix(suffix)] + suffix
        for name, path in kept.items():
            with old.open(name) as data, open(path, "wb") as file:
                shutil.copyfileobj(data, file)
        changed = 0
        journals = tuple(p + s for p in kept.values() for s in ("-wal", "-shm", "-journal"))
        for name, path in kept.items():
            if path in journals:
                continue
            try:
                changed += convert_file(name, path)
            except sqlite3.DatabaseError as error:
                sys.exit(f"{name}: {error}. Nothing was converted; link Inari again with the QR code instead.")
        for info in old.infolist():
            if info.is_dir():
                new.writestr(rename(info.filename), b"")
            elif os.path.exists(kept[info.filename]):  # SQLite deletes a journal it has merged
                new.write(kept[info.filename], rename(info.filename))
    if len(sys.argv) > 3:
        rename_folders(sys.argv[3])
    print(f"{len(kept)} files, {changed} names changed")


if __name__ == "__main__":
    try:
        main()
    except SystemExit as stop:
        if stop.code and "already exists" not in str(stop.code) and len(sys.argv) > 2 and os.path.exists(sys.argv[2]):
            os.remove(sys.argv[2])
        raise
