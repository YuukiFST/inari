package inari;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

/**
 * Keeps the place of the filters over the chats. The app adds them a moment after the list, which then jumped down: the height
 * they had last time is kept free until they come. If they do not, they were turned off and the space goes.
 */
final class Room {
    private static final String HEIGHT = "filters_height";
    private static final long WAIT_MS = 2000;

    private static int height = -1;  // the same on every page of the home screen

    private final ViewGroup list;
    private View place;  // the row of the list that holds the filters, empty at first
    private ViewGroup filters;
    private long last = SystemClock.uptimeMillis();
    private boolean waiting;

    Room(ViewGroup list) {
        this.list = list;
    }

    /** Called before a frame. True when the filters have just arrived. */
    boolean keep() {
        boolean found = false;
        if (filters == null || place.getParent() != list) {
            View before = place;
            find();
            found = filters != null;
            if (before != null && before != place) {
                before.setMinimumHeight(0);
            }
            if (place == null) {
                return false;
            }
        }
        SharedPreferences store = Wall.store(list.getContext());
        if (height < 0) {
            height = store.getInt(HEIGHT, 0);
        }
        long now = SystemClock.uptimeMillis();
        boolean there = filters != null && filters.isShown() && filters.getHeight() > 0 && filters.getChildCount() > 0;
        if (there) {
            last = now;
            waiting = false;
        } else if (now - last < WAIT_MS && !waiting) {
            waiting = true;
            list.postInvalidateDelayed(WAIT_MS + 50);  // so that an empty place does not stay
        }
        int free = there || now - last >= WAIT_MS ? 0 : height;
        if (place.getMinimumHeight() != free) {
            place.setMinimumHeight(free);
        } else if (free == 0 && !place.isLayoutRequested() && place.getHeight() != height) {
            height = place.getHeight();
            store.edit().putInt(HEIGHT, height).apply();
        }
        return found;
    }

    /** The row with the filters or, until they come, the first empty row over the chats. */
    private void find() {
        place = null;
        filters = null;
        for (int i = 0; i < list.getChildCount() && Strips.row(list.getChildAt(i)) == null; i++) {
            View child = list.getChildAt(i);
            filters = child.findViewById(Strips.FILTERS);
            if (filters != null) {
                place = child;
                return;
            }
            if (place == null && (child.getHeight() == 0 || child.getMinimumHeight() > 0)) {
                place = child;
            }
        }
    }
}
