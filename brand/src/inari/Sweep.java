package inari;

import android.os.SystemClock;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

/**
 * Selecting many chats with one finger: hold a chat, then slide over the others. Sliding back gives them back, and near an edge the
 * list moves by itself. It never opens a chat, since it only calls the app's own select routine.
 */
final class Sweep implements View.OnTouchListener, Runnable {
    private static final int EDGE = 72, SPEED = 14;

    private final ViewGroup list;
    private final HashMap<Object, Boolean> before = new HashMap<>();  // chats reached by the finger, and what they were
    private final HashSet<Object> refused = new HashSet<>();
    private Set<Object> last = new HashSet<>();
    private Strips.Row anchor;
    private long changed;  // when the app last added or removed one chat
    private float start, finger;
    private boolean on, paint;
    Pick pick;

    Sweep(ViewGroup list) {
        this.list = list;
    }

    /** Before each frame: notices the chat that a long press has just selected, the possible start of a slide. */
    void look() throws Exception {
        if (on || pick == null) {
            return;
        }
        Set<?> now = pick.chats();
        if (now.size() == last.size()) {
            return;
        }
        anchor = null;
        for (int i = 0; Math.abs(now.size() - last.size()) == 1 && i < list.getChildCount(); i++) {
            Strips.Row row = Strips.row(list.getChildAt(i));
            if (row != null && row.key != null && now.contains(row.key) != last.contains(row.key)) {
                anchor = row;
                paint = now.contains(row.key);
                changed = SystemClock.uptimeMillis();
            }
        }
        last = new HashSet<>(now);
    }

    /** The list gets the finger only when it leaves the chat it was holding, so a tap never comes here. */
    @Override
    public boolean onTouch(View view, MotionEvent event) {
        try {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_MOVE) {
                if (!on && anchor != null && changed >= event.getDownTime() && pick.on() && anchor.view.getParent() == list) {
                    begin(event);
                }
                if (on) {
                    finger = event.getY();
                    cover();
                    list.removeCallbacks(this);
                    list.postOnAnimation(this);
                }
            } else if (on && (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)) {
                end();
                return true;
            }
        } catch (Throwable error) {
            Log.w("Inari", "sweep", error);
            end();
        }
        return on;
    }

    private void begin(MotionEvent event) {
        on = true;
        before.clear();
        refused.clear();
        start = (anchor.view.getTop() + anchor.view.getBottom()) / 2f;
        before.put(anchor.key, !paint);
        MotionEvent cancel = MotionEvent.obtain(event);  // the list had taken the finger for a scroll
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        list.onTouchEvent(cancel);
        cancel.recycle();
        list.getParent().requestDisallowInterceptTouchEvent(true);
    }

    void end() {
        on = false;
        anchor = null;
        list.removeCallbacks(this);
    }

    private void cover() throws Exception {
        float low = Math.min(start, finger), high = Math.max(start, finger);
        for (int i = 0; i < list.getChildCount(); i++) {
            Strips.Row row = Strips.row(list.getChildAt(i));
            if (row == null || row.key == null || refused.contains(row.key)) {
                continue;
            }
            Set<?> chats = pick.chats();
            boolean inside = row.view.getTop() <= high && row.view.getBottom() >= low, now = chats.contains(row.key);
            if (inside && !before.containsKey(row.key)) {
                before.put(row.key, now);
            }
            Boolean was = before.get(row.key);
            if (was == null || (inside ? paint : was) == now || now && chats.size() == 1 || !pick.on()) {
                continue;  // the last one stays, or the selection would close under the finger
            }
            pick.toggle(row.view.getTag(), row.key);
            if (pick.chats().contains(row.key) == now) {
                refused.add(row.key);  // the app does not mix some kinds of chat
            } else {
                list.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            }
        }
        last = new HashSet<>(pick.chats());
    }

    /** Moves the list while the finger rests near an edge, faster the closer it is. */
    @Override
    public void run() {
        float edge = Look.dp(list, EDGE), over = finger < edge ? finger - edge : Math.max(0, finger - list.getHeight() + edge);
        if (!on || over == 0 || list.getChildCount() == 0) {
            return;
        }
        View mark = list.getChildAt(list.getChildCount() / 2);
        int top = mark.getTop();
        list.scrollBy(0, Math.round(Math.max(-1, Math.min(1, over / edge)) * Look.dp(list, SPEED)));
        int moved = mark.getTop() - top;
        if (moved == 0) {
            return;
        }
        start += moved;
        try {
            cover();
        } catch (Throwable error) {
            Log.w("Inari", "sweep", error);
            end();
            return;
        }
        list.postOnAnimation(this);
    }
}
