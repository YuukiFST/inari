package inari;

import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import java.lang.reflect.Method;

/**
 * Closes the gap in one short motion when a chat leaves the list. The list's own animation did it in turns: the row faded, then
 * the others waited and moved. A new message takes its chat to the top at once: rows that slide at every message are a nuisance.
 */
final class Slide implements View.OnLayoutChangeListener {
    private static final long MS = 200;
    private static final DecelerateInterpolator EASE = new DecelerateInterpolator(2);

    private final ViewGroup list;
    // Where each chat was drawn in the last frame.
    private Object[] keys = new Object[32], oldKeys = new Object[32];
    private float[] tops = new float[32], oldTops = new float[32];
    private int count, height;
    private boolean laid, still;

    Slide(ViewGroup list) {
        this.list = list;
        list.addOnLayoutChangeListener(this);
        try {
            for (Method method : list.getClass().getMethods()) {
                if (method.getName().equals("setItemAnimator")) {
                    method.invoke(list, (Object) null);
                }
            }
        } catch (Exception error) {
            Log.w("Inari", "slide", error);
        }
    }

    void end() {
        list.removeOnLayoutChangeListener(this);
    }

    @Override
    public void onLayoutChange(View view, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
        laid = true;
    }

    /** The page was away: what it showed then says nothing about now. */
    void forget() {
        count = 0;
        still = false;
    }

    /** Before each frame, once the rows know their chats. */
    void look() {
        Object[] keep = oldKeys;
        oldKeys = keys;
        keys = keep;
        float[] places = oldTops;
        oldTops = tops;
        tops = places;
        int before = count, rows = list.getChildCount();
        count = 0;
        if (rows > keys.length) {
            keys = new Object[2 * rows];
            tops = new float[2 * rows];
        }
        boolean moved = false, animate = laid && still && height == list.getHeight() && closing(before);
        float last = 0;
        for (int i = 0; i < rows; i++) {
            View view = list.getChildAt(i);
            Strips.Row row = Strips.row(view);
            if (row == null || row.key == null) {
                continue;
            }
            float now = view.getTop() + view.getTranslationY();
            int was = find(row.key, before);
            float away = was < 0 ? last : oldTops[was] - now;
            if (away != 0 || was < 0) {
                moved |= was >= 0;
                if (animate && before > 0) {
                    last = away;
                    if (was < 0 && away == 0) {
                        view.setAlpha(0);
                    }
                    view.setTranslationY(view.getTranslationY() + away);
                    view.animate().translationY(0).alpha(1).setDuration(MS).setInterpolator(EASE).start();
                    now += away;
                }
            }
            keys[count] = row.key;
            tops[count++] = now;
        }
        // A finger or a fling moves rows without a layout; a running motion is not one of those.
        still = !moved || animate || running();
        laid = false;
        height = list.getHeight();
    }

    /** Whether the rows only go up, as they do when one above them left. */
    private boolean closing(int before) {
        boolean up = false;
        for (int i = 0; i < list.getChildCount(); i++) {
            View view = list.getChildAt(i);
            Strips.Row row = Strips.row(view);
            int was = row == null || row.key == null ? -1 : find(row.key, before);
            float away = was < 0 ? 0 : oldTops[was] - view.getTop() - view.getTranslationY();
            if (away < 0) {
                return false;
            }
            up |= away > 0;
        }
        return up;
    }

    private boolean running() {
        for (int i = 0; i < list.getChildCount(); i++) {
            if (list.getChildAt(i).getTranslationY() != 0) {
                return true;
            }
        }
        return false;
    }

    private int find(Object key, int before) {
        for (int i = 0; i < before; i++) {
            if (key.equals(oldKeys[i])) {
                return i;
            }
        }
        return -1;
    }

    /** A row that leaves the list is used again for another chat. */
    static void settle(View view) {
        if (view.getTranslationY() != 0 || view.getAlpha() != 1) {
            view.animate().cancel();
            view.setTranslationY(0);
            view.setAlpha(1);
        }
    }
}
