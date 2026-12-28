package inari;

import android.content.ContentProviderOperation;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.provider.ContactsContract;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.provider.ContactsContract.CommonDataKinds.StructuredName;
import android.provider.ContactsContract.Data;
import android.provider.ContactsContract.RawContacts;
import java.util.ArrayList;

/** Writes a name in the phone's contacts. The official WhatsApp reads them there and sends them to its linked devices. */
final class Book {
    /** Digits that are the same with or without the ninth one of Brazilian numbers. */
    private static final int TAIL = 8;

    private Book() {}

    /** Gives the person of this number a new name, or saves the number when nobody has it. Not on the screen's thread. */
    static void write(Context context, String tel, String before, String name) throws Exception {
        ContentResolver book = context.getContentResolver();
        long[] owner = owner(book, tel, before);
        if (owner == null) {
            ArrayList<ContentProviderOperation> steps = new ArrayList<>();
            steps.add(ContentProviderOperation.newInsert(RawContacts.CONTENT_URI).withValue(RawContacts.ACCOUNT_TYPE, null)
                    .withValue(RawContacts.ACCOUNT_NAME, null).build());
            steps.add(ContentProviderOperation.newInsert(Data.CONTENT_URI).withValueBackReference(Data.RAW_CONTACT_ID, 0)
                    .withValues(parts(name)).withValue(Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE).build());
            steps.add(ContentProviderOperation.newInsert(Data.CONTENT_URI).withValueBackReference(Data.RAW_CONTACT_ID, 0)
                    .withValue(Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE).withValue(Phone.NUMBER, tel).withValue(Phone.TYPE, Phone.TYPE_MOBILE).build());
            book.applyBatch(ContactsContract.AUTHORITY, steps);
            return;
        }
        String mine = Data.RAW_CONTACT_ID + "=? AND " + Data.MIMETYPE + "=?";
        String[] row = {String.valueOf(owner[0]), StructuredName.CONTENT_ITEM_TYPE};
        if (book.update(Data.CONTENT_URI, parts(name), mine, row) == 0) {  // a contact that had only a number
            ContentValues added = parts(name);
            added.put(Data.RAW_CONTACT_ID, owner[0]);
            added.put(Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE);
            if (book.insert(Data.CONTENT_URI, added) == null) {
                throw new IllegalStateException("no name was saved");
            }
        }
    }

    /** The entry that holds this number, or null. One with the name the app shows wins over another with the same number. */
    private static long[] owner(ContentResolver book, String tel, String before) {
        long[] found = null;
        String[] what = {Phone.RAW_CONTACT_ID, Phone.NUMBER, Phone.DISPLAY_NAME_PRIMARY, Phone.ACCOUNT_TYPE_AND_DATA_SET};
        try (Cursor all = book.query(Phone.CONTENT_URI, what, null, null, null)) {
            while (all != null && all.moveToNext()) {
                String account = all.getString(3);
                if (account != null && account.contains("whatsapp")) {
                    continue;  // the copy that the official app keeps: it follows the real one
                }
                boolean named = before.equals(all.getString(2));
                if (same(tel, all.getString(1), named) && (named || found == null)) {
                    found = new long[] {all.getLong(0)};
                    if (named) {
                        break;
                    }
                }
            }
        }
        return found;
    }

    /** Whether a number as people write it is this one, which has its country. With the name alike too, the last digits are enough. */
    static boolean same(String tel, String written, boolean named) {
        String full = digits(tel), other = digits(written).replaceFirst("^0+", "");
        if (full.length() < TAIL || other.length() < TAIL) {
            return !other.isEmpty() && full.equals(other);
        }
        if (named) {
            return full.regionMatches(full.length() - TAIL, other, other.length() - TAIL, TAIL);
        }
        return full.endsWith(other) || full.startsWith("55") && plain(full).endsWith(plain(other));
    }

    /** A Brazilian number without the ninth digit: with the country, with the area or alone. */
    private static String plain(String number) {
        int ninth = number.length() - TAIL - 1;
        boolean mobile = (ninth == 0 || ninth == 2 || ninth == 4 && number.startsWith("55")) && number.charAt(ninth) == '9';
        return mobile ? number.substring(0, ninth) + number.substring(ninth + 1) : number;
    }

    private static String digits(String number) {
        return number == null ? "" : number.replaceAll("[^0-9]", "");
    }

    /** All the parts, so that nothing of the old name stays. */
    private static ContentValues parts(String name) {
        ContentValues parts = new ContentValues();
        int space = name.indexOf(' ');
        parts.put(StructuredName.DISPLAY_NAME, name);
        parts.put(StructuredName.GIVEN_NAME, space < 0 ? name : name.substring(0, space));
        parts.put(StructuredName.FAMILY_NAME, space < 0 ? null : name.substring(space + 1).trim());
        for (String none : new String[] {StructuredName.PREFIX, StructuredName.MIDDLE_NAME, StructuredName.SUFFIX}) {
            parts.putNull(none);
        }
        return parts;
    }
}
