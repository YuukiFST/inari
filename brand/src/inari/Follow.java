package inari;

import android.util.Log;
import android.view.View;
import android.widget.Adapter;
import android.widget.ListView;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Takes the chat to its end after a message of the user. WhatsApp does it only while the end is at most one message away; from
 * further up it moves by the height of one row, so several messages sent in a row leave the list behind for good.
 */
final class Follow {
    private static final long MOTION_MS = 450;  // the app's own scroll to a new message is over by then
    private static final long NEW_MS = 60_000;  // older ones come from a page of the history, not from the user
    private static final int NEAR = 24, IDLE = 0, FINGER = 1, TRIES = 4;

    private static Method messages, state, ended, jump;
    private static Field key, mine, sent, chat;

    private ListView list;
    private Adapter rows;
    private Object last;
    private int count = -1;
    private boolean waiting, off;

    /** Called before a frame. */
    void look(View header, boolean search) {
        if (off) {
            return;
        }
        try {
            watch(header, search);
        } catch (Exception error) {
            off = true;  // the bar above goes on without this
            Log.w("Inari", "follow", error);
        }
    }

    private void watch(View header, boolean search) throws Exception {
        if (search && (list == null || !list.isAttachedToWindow())) {
            View found = header.getRootView().findViewById(android.R.id.list);
            Class<?> type = Class.forName("com.whatsapp.conversation.listview.ConversationListViewImpl");
            list = type.isInstance(found) ? (ListView) found : null;  // the mod's own list comes from it, under another name
            count = -1;
            rows = null;
        }
        if (list == null || list.getAdapter() == null) {
            return;
        }
        if (messages == null) {
            learn(list.getClass());
        }
        if (waiting && (int) state.invoke(list) == FINGER) {
            waiting = false;  // the user went up to read
        }
        rows = (Adapter) messages.invoke(list);
        int now = rows.getCount();
        if (now == count) {
            return;
        }
        boolean first = count <= 0;
        count = now;
        Object message = now == 0 ? null : rows.getItem(now - 1), was = last;
        last = message == null ? null : key(message);
        if (!first && last != null && !last.equals(was) && mine.getBoolean(last)
                && Math.abs(System.currentTimeMillis() - sent.getLong(message)) < NEW_MS) {
            waiting = true;
            list.postDelayed(() -> settle(TRIES), MOTION_MS);
        }
    }

    ListView list() {
        return list;
    }

    /** The messages of the chat, or null before the list is there. */
    Adapter rows() {
        return rows;
    }

    /** Whose chat this is, by its last message, or null while there is none. */
    Object chat() throws Exception {
        return last == null ? null : chat.get(last);
    }

    /** Once the app's motion is over: still away from the end, and no finger moved it since. */
    private void settle(int tries) {
        try {
            if (!waiting || list == null || !list.isAttachedToWindow()) {
                return;
            }
            if ((int) state.invoke(list) != IDLE && tries > 0) {
                list.postDelayed(() -> settle(tries - 1), MOTION_MS);
                return;
            }
            waiting = false;
            if (!(boolean) ended.invoke(list, Look.dp(list, NEAR), 0)) {
                jump.invoke(list, null, true);
            }
        } catch (Exception error) {
            Log.w("Inari", "follow", error);
        }
    }

    private static Object key(Object message) throws Exception {
        if (key == null) {
            Class<?> type = Class.forName("X.17O");
            sent = type.getField("A0F");
            key = type.getField("A0j");
            mine = key.getType().getField("A02");
            chat = key.getType().getField("A00");
        }
        return key.get(message);
    }

    private static void learn(Class<?> type) throws Exception {
        state = type.getMethod("getCurrentScrollState");
        ended = type.getMethod("BQQ", int.class, int.class);  // whether the last message is in sight, with so many pixels to spare
        jump = type.getMethod("A0X", Class.forName("X.6Z0"), boolean.class);  // to the end, without a motion
        for (Method method : type.getMethods()) {  // two of this name: one is only the bridge of the interface
            if (method.getName().equals("getConversationMessageAdapter") && Adapter.class.isAssignableFrom(method.getReturnType())) {
                messages = method;
            }
        }
    }
}
