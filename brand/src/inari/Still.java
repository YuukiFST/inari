package inari;

import android.util.Log;
import android.view.View;
import android.widget.ListView;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Keeps the app's own header of a contact's page folded. The cover replaces that header, but the app still resized it at every
 * step of a scroll and laid the whole page out again for it, which took most frames of the scroll away.
 */
final class Still {
    private static Field height, folded;
    private static Method scroll;
    private static boolean off;

    private Still() {}

    /** Before a frame that comes after a layout: the app opens its header again when the page starts and when its photo arrives. */
    static void keep(View page, ListView list) {
        if (off) {
            return;
        }
        try {
            if (scroll == null) {
                Class<?> type = Class.forName("X.DEq");
                height = type.getField("A06");
                folded = type.getField("A07");
                scroll = type.getMethod("setScrollPos", int.class);
            }
            if (height.getInt(page) != folded.getInt(page)) {
                list.setOnScrollListener(null);  // it is the app's, and only resizes the header
                scroll.invoke(page, -page.getHeight());  // what the app itself says once the header is out of sight
            }
        } catch (Exception error) {
            off = true;
            Log.w("Inari", "header", error);
        }
    }
}
