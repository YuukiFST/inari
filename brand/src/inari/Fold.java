package inari;

import android.view.View;
import android.view.ViewGroup;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parts one chat list by circle, or leaves only one circle in it. The app makes its list as always, with its pins, filters and
 * hidden chats; this puts the same chats in another order, under headings of the app's own kind.
 */
final class Fold {
    /** Parts the text of our headings: name, circle and state. It cannot be typed, so no other heading has it. */
    static final char MARK = '⁣';
    static final String OPEN = "", FIXED = "-", EMPTY = "!";  // any other state is how many chats a closed heading hides
    private static final String HOME = "com.whatsapp.conversationslist.ConversationsFragment",
            GROUPS = "com.whatsapp.conversationslist.GpConversationsFragment";

    private static Field chats, adapter;
    private static Method address, changed;
    private static Constructor<?> heading;

    private final Object fragment;
    private final boolean home;
    private List<?> source, shown;
    private int version = -1;
    private String circle = "", folded = "";
    private Shelf shelf;

    private Fold(Object fragment, boolean home) {
        this.fragment = fragment;
        this.home = home;
    }

    /** For the home and the groups page. The archive and the locked chats stay as the app shows them. */
    static Fold of(Object fragment) throws Exception {
        String type = fragment.getClass().getName();
        if (!type.equals(HOME) && !type.equals(GROUPS)) {
            return null;
        }
        if (heading == null) {
            chats = Class.forName(HOME).getField("A0H");
            adapter = Class.forName(HOME).getField("A05");
            address = Class.forName("X.1mv").getMethod("getJid");
            changed = Class.forName("X.1cw").getMethod("notifyDataSetChanged");
            heading = Class.forName("X.1qu").getConstructor(String.class);
        }
        return new Fold(fragment, type.equals(HOME));
    }

    /** The circle that is alone in the list, or an empty text. */
    String circle() {
        return circle;
    }

    void choose(String id) {
        circle = id.equals(circle) ? "" : id;
        Strips.again();
    }

    /** Before each frame. True when the list has just become another one. */
    boolean look(View filters) throws Exception {
        if (home && filters != null && filters.getParent() instanceof ViewGroup) {
            if (shelf == null || shelf.getParent() != filters.getParent()) {
                shelf = new Shelf(filters, this);
            }
            shelf.look();
        }
        List<?> now = (List<?>) chats.get(fragment);
        if (now != shown) {
            source = now;
        } else if (version == Kin.version && circle.equals(folded)) {
            return false;
        }
        version = Kin.version;
        if (!circle.isEmpty() && !Kin.holds(circle)) {
            circle = "";
        }
        boolean other = !circle.equals(folded);
        folded = circle;
        List<?> made = source == null ? null : make();
        Object rows = adapter.get(fragment);
        if (made == now || rows == null) {
            shown = now;
            return other;
        }
        shown = made;
        chats.set(fragment, made);
        changed.invoke(rows);
        return other;
    }

    private List<?> make() throws Exception {
        if (circle.isEmpty() && !Kin.split()) {
            return source;
        }
        Map<String, List<Object>> parts = new LinkedHashMap<>();
        Map<String, Kin.Circle> circles = new HashMap<>();
        for (Kin.Circle used : Kin.used()) {
            parts.put(used.id, new ArrayList<>());
            circles.put(used.id, used);
        }
        List<Object> rest = new ArrayList<>();
        for (Object item : source) {
            if (heading.getDeclaringClass().isInstance(item)) {
                return source;  // the app has parted this list itself
            }
            List<Object> part = parts.get(Kin.of(address.invoke(item)).circle);
            (part == null ? rest : part).add(item);
        }
        List<Object> all = new ArrayList<>(source.size() + parts.size() + 1);
        if (!circle.isEmpty()) {
            List<Object> only = parts.get(circle);
            all.add(title(circles.get(circle).name, circle, FIXED));
            if (only.isEmpty()) {
                all.add(title(Look.say("Nenhuma conversa aqui", "No chats here"), "", EMPTY));
            }
            all.addAll(only);
            return all;
        }
        if (rest.size() == source.size()) {
            return source;
        }
        for (Map.Entry<String, List<Object>> part : parts.entrySet()) {
            part(all, circles.get(part.getKey()).name, part.getKey(), part.getValue());
        }
        part(all, Look.say("Outras conversas", "Other chats"), "", rest);
        return all;
    }

    private static void part(List<Object> all, String name, String id, List<Object> part) throws Exception {
        if (part.isEmpty()) {
            return;
        }
        boolean closed = Kin.closed(id);
        all.add(title(name, id, closed ? String.valueOf(part.size()) : OPEN));
        if (!closed) {
            all.addAll(part);
        }
    }

    private static Object title(String name, String id, String state) throws Exception {
        return heading.newInstance(name + MARK + id + MARK + state);
    }
}
