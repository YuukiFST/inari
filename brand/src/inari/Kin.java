package inari;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What the owner of this phone chose for each chat: its circle, its banner and its frame. It stays on this phone and nobody else sees it. */
final class Kin {
    /** A group of chats that belong together. */
    static final class Circle {
        final String id, name;
        final int icon, color;

        Circle(String id, String name, int icon, int color) {
            this.id = id;
            this.name = name;
            this.icon = icon;
            this.color = color;
        }
    }

    static final class Style {
        final String circle;
        final Motif banner, frame;

        Style(String circle, Motif banner, Motif frame) {
            this.circle = circle;
            this.banner = banner;
            this.frame = frame;
        }

        Style with(String circle) {
            return new Style(circle, banner, frame);
        }

        Style with(Motif motif, boolean around) {
            return around ? new Style(circle, banner, motif) : new Style(circle, motif, frame);
        }
    }

    static final Style PLAIN = new Style("", null, null);
    private static final String CHAT = "chat:", SPLIT = "split", CLOSED = "closed";
    private static final char OWN = '+';  // starts the id of a circle that the owner named
    private static final int[] COLORS = {0xFFC79BD0, 0xFF8FBF8A, 0xFFD98E6A, 0xFF7FA6E0};

    private static final HashMap<String, Style> STYLES = new HashMap<>();
    private static final Set<String> SHUT = new HashSet<>();
    private static SharedPreferences store;
    private static Method raw;
    private static boolean split;
    /** Goes up at every change, so that a list knows when to look again. */
    static int version;

    private Kin() {}

    static void open(Context context) {
        if (store != null) {
            return;
        }
        store = context.getApplicationContext().getSharedPreferences("inari_kin", Context.MODE_PRIVATE);
        split = store.getBoolean(SPLIT, true);
        SHUT.addAll(store.getStringSet(CLOSED, new HashSet<>()));
        for (Map.Entry<String, ?> saved : store.getAll().entrySet()) {
            String[] parts = String.valueOf(saved.getValue()).split("\\|", -1);
            if (saved.getKey().startsWith(CHAT) && parts.length == 3) {
                STYLES.put(saved.getKey().substring(CHAT.length()), new Style(parts[0], Motif.named(parts[1]), Motif.named(parts[2])));
            }
        }
    }

    /** The address of a chat as text, the same in every version of the app. */
    private static String address(Object chat) {
        try {
            if (raw == null) {
                raw = Class.forName("com.whatsapp.infra.core.jid.Jid").getMethod("getRawString");
            }
            return (String) raw.invoke(chat);
        } catch (Exception error) {
            Log.w("Inari", "address", error);
            return "";
        }
    }

    static Style of(Object chat) {
        Style style = chat == null || STYLES.isEmpty() ? null : STYLES.get(address(chat));
        return style == null ? PLAIN : style;
    }

    static void circle(Collection<?> chats, String circle) {
        for (Object chat : chats) {
            keep(chat, of(chat).with(circle));
        }
        changed();
    }

    static void motif(Collection<?> chats, Motif motif, boolean around) {
        for (Object chat : chats) {
            keep(chat, of(chat).with(motif, around));
        }
        changed();
    }

    private static void keep(Object chat, Style style) {
        String address = address(chat);
        if (address.isEmpty()) {
            return;
        }
        if (style.circle.isEmpty() && style.banner == null && style.frame == null) {
            STYLES.remove(address);
            store.edit().remove(CHAT + address).apply();
            return;
        }
        STYLES.put(address, style);
        store.edit().putString(CHAT + address, style.circle + "|" + name(style.banner) + "|" + name(style.frame)).apply();
    }

    private static String name(Motif motif) {
        return motif == null ? "" : motif.name();
    }

    private static void changed() {
        version++;
        Strips.again();
    }

    /** Whether the chat list is parted by circle. */
    static boolean split() {
        return split;
    }

    static void split(boolean now) {
        split = now;
        store.edit().putBoolean(SPLIT, now).apply();
        changed();
    }

    static boolean closed(String circle) {
        return SHUT.contains(circle);
    }

    static void turn(String circle) {
        if (!SHUT.remove(circle)) {
            SHUT.add(circle);
        }
        store.edit().putStringSet(CLOSED, new HashSet<>(SHUT)).apply();
        changed();
    }

    /** The circles that every phone has. */
    private static List<Circle> given() {
        List<Circle> circles = new ArrayList<>();
        circles.add(new Circle("love", Look.say("Amor", "Love"), Icon.HEART, 0xFFE8788A));
        circles.add(new Circle("family", Look.say("Família", "Family"), Icon.HOUSE, 0xFFD9A35B));
        circles.add(new Circle("friends", Look.say("Amigos", "Friends"), Icon.FRIENDS, 0xFF6FB7C9));
        circles.add(new Circle("work", Look.say("Trabalho", "Work"), Icon.CASE, 0xFF9AA7B5));
        return circles;
    }

    /** The given circles, and those the owner named, which last while a chat is in them. */
    static List<Circle> circles() {
        List<Circle> circles = given();
        Set<String> own = new java.util.TreeSet<>();
        for (Style style : STYLES.values()) {
            if (!style.circle.isEmpty() && style.circle.charAt(0) == OWN) {
                own.add(style.circle);
            }
        }
        for (String id : own) {
            circles.add(new Circle(id, id.substring(1), Icon.TAG, COLORS[(id.hashCode() & 0x7FFFFFFF) % COLORS.length]));
        }
        return circles;
    }

    /** The circles that have a chat, in their order. */
    static List<Circle> used() {
        Set<String> ids = new HashSet<>();
        for (Style style : STYLES.values()) {
            ids.add(style.circle);
        }
        List<Circle> circles = new ArrayList<>();
        for (Circle circle : circles()) {
            if (ids.contains(circle.id)) {
                circles.add(circle);
            }
        }
        return circles;
    }

    static Circle circle(String id) {
        for (Circle circle : circles()) {
            if (circle.id.equals(id)) {
                return circle;
            }
        }
        return null;
    }

    /** Whether a chat is in this circle. */
    static boolean holds(String id) {
        for (Style style : STYLES.values()) {
            if (style.circle.equals(id)) {
                return true;
            }
        }
        return false;
    }

    /** The id of the circle with this name: one that exists, or a new one. Empty when the name says nothing. */
    static String named(String name) {
        String clean = name.replace('|', ' ').replace(Fold.MARK, ' ').trim();
        for (Circle circle : circles()) {
            if (circle.name.equalsIgnoreCase(clean)) {
                return circle.id;
            }
        }
        return clean.isEmpty() ? "" : OWN + clean;
    }
}
