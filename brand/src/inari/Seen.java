package inari;

import android.content.res.ColorStateList;
import android.util.Log;
import android.view.View;
import android.widget.Adapter;
import android.widget.ImageView;
import android.widget.ListView;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Whoever answers a message has read it. A person who turned read receipts off never says so, and the ticks of a message that was
 * already answered stayed grey for good. Only the picture changes, only in a chat of two; the page with the message's data stays exact.
 */
final class Seen {
    private static final int DELIVERED = 5, BACK = 40;
    private static final ColorStateList BLUE = ColorStateList.valueOf(Look.SEEN);

    private static Class<?> row, dated;
    private static Method message, usual, views, status;
    private static Field key, chat, mine, sent, tick;

    private ListView list;
    private int count;
    private long answered;  // when the other person last wrote
    private boolean off;

    /** Called before a frame, with the messages of the chat. */
    void look(ListView now, Adapter rows) {
        if (off || now == null || rows == null) {
            return;
        }
        try {
            if (now != list) {
                list = now;
                count = -1;
                answered = 0;
            }
            mark(rows);
        } catch (Exception | LinkageError error) {
            off = true;  // the ticks stay as the app draws them
            Log.w("Inari", "seen", error);
        }
    }

    private void mark(Adapter rows) throws Exception {
        if (row == null) {
            learn();
        }
        int now = rows.getCount();
        if (now != count) {
            count = now;
            for (int i = now - 1; i >= 0 && i >= now - BACK; i--) {
                Object one = rows.getItem(i);
                if (one != null && theirs(one)) {
                    break;
                }
            }
        }
        for (int i = 0; i < list.getChildCount(); i++) {
            Object one = message(list.getChildAt(i));
            if (one != null) {
                theirs(one);
            }
        }
        for (int i = 0; answered > 0 && i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            Object one = dated.isInstance(child) ? message(child) : null;
            if (one == null || sent.getLong(one) > answered || !mine.getBoolean(key.get(one)) || (int) status.invoke(one) != DELIVERED) {
                continue;
            }
            Object parts = views.invoke(child);
            paint((ImageView) usual.invoke(child));
            paint(parts == null ? null : (ImageView) tick.get(parts));
        }
    }

    private static void paint(ImageView ticks) {
        if (ticks != null && ticks.getImageTintList() != BLUE) {
            ticks.setImageTintList(BLUE);
            ticks.setContentDescription(Look.say("Lida", "Read"));
        }
    }

    private static Object message(View child) throws Exception {
        return row.isInstance(child) ? message.invoke(child) : null;
    }

    /** Notes the time of a message that the other person wrote. In a group one answer says nothing about the others. */
    private boolean theirs(Object one) throws Exception {
        Object id = key.get(one);
        if (mine.getBoolean(id) || !Kin.person(chat.get(id))) {
            return false;
        }
        answered = Math.max(answered, sent.getLong(one));
        return true;
    }

    private static void learn() throws Exception {
        Class<?> type = Class.forName("X.17O");
        sent = type.getField("A0F");
        key = type.getField("A0j");
        status = type.getMethod("A04");
        chat = key.getType().getField("A00");
        mine = key.getType().getField("A02");
        dated = Class.forName("X.JsZ");
        usual = dated.getMethod("getStatusView");  // a few kinds of message have their ticks in the other place
        views = dated.getMethod("getDateWrapperViews");
        tick = views.getReturnType().getField("A06");
        Class<?> shown = Class.forName("X.JsJ");
        message = shown.getMethod("getFMessage");
        row = shown;
    }
}
