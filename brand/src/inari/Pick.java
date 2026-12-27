package inari;

import android.view.Menu;
import android.view.View;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;

/** The app's own selection of chats in one list: what is selected, and the app's routine that adds or removes a chat. */
final class Pick {
    private static final int FRAGMENT = 0x7f0b1a1e;  // where a fragment's view keeps the fragment

    private static Class<?> type;
    private static Field mode, chats;
    private static Method toggle, close, menu;

    private final Object fragment;

    private Pick(Object fragment) {
        this.fragment = fragment;
    }

    /** The selection of the list that holds this view, or null when the list is on another kind of page. */
    static Pick of(View view) throws Exception {
        if (type == null) {
            Class<?> found = Class.forName("com.whatsapp.conversationslist.ConversationsFragment"), row = Class.forName("X.1qs");
            mode = found.getField("A03");
            chats = found.getField("A0G");
            toggle = found.getDeclaredMethod("A0e", found, row, row, Class.forName("X.0CL"));
            close = Class.forName("X.1RH").getMethod("AWz", int.class);
            menu = Class.forName("X.KdL").getDeclaredMethod("A02");
            type = found;
        }
        for (Object at = view; at instanceof View; at = ((View) at).getParent()) {
            Object fragment = ((View) at).getTag(FRAGMENT);
            if (type.isInstance(fragment)) {
                return new Pick(fragment);
            }
        }
        return null;
    }

    /** The same list, parted by circle; null on a page that is not parted. */
    Fold fold() throws Exception {
        return Fold.of(fragment);
    }

    boolean on() throws Exception {
        return mode.get(fragment) != null;
    }

    Set<?> chats() throws Exception {
        return (Set<?>) chats.get(fragment);
    }

    Menu menu() throws Exception {
        return (Menu) menu.invoke(mode.get(fragment));
    }

    /** Only while a selection is on: the same call would start one otherwise. */
    void toggle(Object row, Object chat) throws Exception {
        toggle.invoke(null, fragment, row, row, chat);
    }

    void close() throws Exception {
        close.invoke(fragment, 2);
    }
}
