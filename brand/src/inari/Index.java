package inari;

import android.content.Context;
import android.content.res.XmlResourceParser;
import android.util.Log;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import org.xmlpull.v1.XmlPullParser;

/** Every setting of the mod, read from the lists its screens are made of, so that search and counts never miss one. */
final class Index {
    private static final String ANDROID = "http://schemas.android.com/apk/res/android", PRIVACY = "SecPrivacy";
    private static final Object[][] LISTS = {  // list, the screen that shows it, its name
        {0x7f18002c, PRIVACY, "Privacy"}, {0x7f180016, "Abo_Saleh_Effect", "Messages"}, {0x7f180019, "Abo_Saleh_Not", "Alerts"},
        {0x7f180028, "Home", "Home"}, {0x7f180027, "HomeHeader", "Home, top bar"}, {0x7f180029, "HomeRows", "Home, chat list"},
        {0x7f18002a, "HomeStatus", "Home, status"}, {0x7f180026, "HomeFAB", "Home, button"},
        {0x7f180022, "Convo", "Chat"}, {0x7f18001f, "ConvoActionBar", "Chat, top bar"},
        {0x7f180020, "ConvoBubbleTicks", "Chat, bubbles and ticks"}, {0x7f180024, "ConvoPicsInChat", "Chat, photos"},
        {0x7f180021, "ConvoEntry", "Chat, message box"},
        {0x7f18002e, "UniversalSettings", "Font and language"}, {0x7f18002f, "UniversalStyle", "Font and language"},
        {0x7f180017, "Abo_Saleh_Effects", "Motion"}, {0x7f18001a, "Abo_Saleh_media", "Media"}, {0x7f18002b, "HideMedia", "Media, gallery"},
        {0x7f180015, "Abo_Saleh_Clear", "Clean up"}};

    /** One setting: its name, a note, where it is and whether it is on (null when it is no switch). */
    static final class Entry {
        final String title, screen, place, key, words;
        final Boolean on;

        Entry(String title, String note, String screen, String place, String key, Boolean on) {
            this.title = title;
            this.screen = screen;
            this.place = place;
            this.key = key;
            this.on = on;
            words = plain(title + " " + note + " " + place);
        }
    }

    private Index() {}

    static String plain(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    static List<Entry> read(Context context) {
        List<Entry> all = new ArrayList<>();
        HashSet<String> seen = new HashSet<>();
        for (Object[] list : LISTS) {
            try (XmlResourceParser xml = context.getResources().getXml((int) list[0])) {
                for (int event = xml.next(); event != XmlPullParser.END_DOCUMENT; event = xml.next()) {
                    if (event == XmlPullParser.START_TAG) {
                        Entry entry = entry(context, xml, (String) list[1], (String) list[2]);
                        if (entry != null && seen.add(entry.key + entry.title)) {
                            all.add(entry);
                        }
                    }
                }
            } catch (Exception error) {  // the others can still be found
                Log.w("Inari", "settings of " + list[1], error);
            }
        }
        all.add(new Entry("App lock", "PIN pattern fingerprint password", PRIVACY, "Privacy", Options.LOCK, Options.locked()));
        all.add(new Entry("Backup and restore", "copy chats media data", "BackupRestore", "Backup", null, null));
        all.add(new Entry("Emoji style", "font", "UniversalStyle", "Font and language", null, null));
        return all;
    }

    private static Entry entry(Context context, XmlResourceParser xml, String screen, String place) {
        String tag = xml.getName(), title = text(context, xml, "title"), key = xml.getAttributeValue(ANDROID, "key");
        if (title.isEmpty() || tag.equals("PreferenceScreen") || tag.equals("PreferenceCategory")) {
            return null;
        }
        Boolean on = null;
        if (tag.equals("inari.Every")) {
            on = Every.on(key);
        } else if (tag.equals("CheckBoxPreference")) {
            on = Options.on(key, screen.equals(PRIVACY), xml.getAttributeBooleanValue(ANDROID, "defaultValue", false));
        }
        return new Entry(title, text(context, xml, "summary"), screen, place, key == null ? title : key, on);
    }

    private static String text(Context context, XmlResourceParser xml, String name) {
        int id = xml.getAttributeResourceValue(ANDROID, name, 0);
        String text = id == 0 ? xml.getAttributeValue(ANDROID, name) : context.getString(id);
        return text == null || text.equals("%s") ? "" : text;
    }

    /** How many switches of the screens under this name are on. */
    static int count(List<Entry> all, String place) {
        int count = 0;
        for (Entry entry : all) {
            count += entry.on != null && entry.on && (entry.place + ",").startsWith(place + ",") ? 1 : 0;
        }
        return count;
    }
}
