package inari;

import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.View;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** A tab of the app's own bottom bar (X.1Ql, whose parent X.1Qj draws the badge). It works out of sight, under the theme's bar. */
final class Bar {
    private static Field badge;
    private static Method words;
    private static boolean lost;

    private Bar() {}

    /** Nobody sees this bar, so its icon need not bounce: that kept the whole screen drawing for 0.4 s after each tap. */
    static void still(View tab) {
        try {
            Class.forName("X.1Ql").getField("A02").setBoolean(tab, false);
            Class.forName("X.1Qj").getMethod("setActiveIndicatorEnabled", boolean.class).invoke(tab, false);
        } catch (Exception | LinkageError error) {
            Log.w("Inari", "bar", error);
        }
    }

    /** Whether its badge counts something. The tab says so in its description too, but building that walks the whole screen. */
    static boolean fresh(View tab) {
        if (lost) {
            return false;
        }
        try {
            if (badge == null) {
                badge = Class.forName("X.1Qj").getField("A06");
                words = badge.getType().getMethod("A07");
            }
            Drawable drawn = (Drawable) badge.get(tab);
            if (drawn == null || !drawn.isVisible()) {
                return false;
            }
            CharSequence said = (CharSequence) words.invoke(drawn);
            for (int i = 0; said != null && i < said.length(); i++) {
                if (Character.isDigit(said.charAt(i))) {
                    return true;
                }
            }
        } catch (Exception | LinkageError error) {
            lost = true;
            Log.w("Inari", "badge", error);
        }
        return false;
    }
}
