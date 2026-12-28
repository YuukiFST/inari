package inari;

import android.content.Context;
import android.graphics.Typeface;
import android.util.Log;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.Locale;
import java.util.Map;

/** Sizes, colours and fonts shared by every screen of the theme. */
final class Look {
    static final int INK = 0xFF080808, SHEET = 0xFF1A1A1A, EDGE = 0xFF2A2A2A, LINE = 0xFF191919, BLANK = 0xFF1F1F1F;
    static final int WHITE = 0xFFF4F4F4, SOFT = 0xFFD4D4D4, READ = 0xFFC9C9C9, MUTED = 0xFF858585, LIVE = 0xFF5AD19A, SEEN = 0xFF6CC4F5;
    /** Side margin of the lists and size of a photo, in dp. */
    static final int SIDE = 16, TILE = 44, GAP = 12;

    private static Typeface regular, strong;
    private static boolean shared;

    private Look() {}

    static String say(String pt, String en) {
        return Locale.getDefault().getLanguage().equals("pt") ? pt : en;
    }

    static int dp(View view, float value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    static Typeface regular(Context context) {
        if (regular == null) {
            regular = Typeface.createFromAsset(context.getAssets(), "fonts/Default.ttf");
        }
        return regular;
    }

    static Typeface strong(Context context) {
        if (strong == null) {
            strong = Typeface.createFromAsset(context.getAssets(), "fonts/Default-Bold.ttf");
        }
        return strong;
    }

    /**
     * Puts these fonts in the app's own cache (X.1wu). It loaded the same files on its own, and a view that gets another copy of
     * its font is measured again.
     */
    @SuppressWarnings("unchecked")
    static void share(Context context) {
        if (shared) {
            return;
        }
        shared = true;
        try {
            Map<Object, Object> fonts = (Map<Object, Object>) Class.forName("X.1wu").getField("A00").get(null);
            fonts.put("sans_serif", regular(context));
            fonts.put("sans_serif_bold", strong(context));
        } catch (Exception error) {
            Log.w("Inari", "fonts", error);
        }
    }

    /** Sets only what differs, so it can run before every frame. */
    static void text(TextView view, float size, int color, Typeface face) {
        if (view.getTextSize() != TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, size, view.getResources().getDisplayMetrics())) {
            view.setTextSize(size);
        }
        if (view.getCurrentTextColor() != color) {
            view.setTextColor(color);
        }
        if (view.getTypeface() != face) {
            view.setTypeface(face);
        }
    }

    static void height(View view, int height) {
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params != null && params.height != height) {
            params.height = height;
            view.setLayoutParams(params);
        }
    }

    static void show(View view, boolean visible) {
        int now = visible ? View.VISIBLE : View.GONE;
        if (view != null && view.getVisibility() != now) {
            view.setVisibility(now);
        }
    }

    /** Every control answers the finger at once: it shrinks a little on the way down and springs back on release. */
    static void press(View view) {
        view.setHapticFeedbackEnabled(true);
        view.setOnTouchListener((touched, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                touched.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                touched.animate().scaleX(0.92f).scaleY(0.92f).setDuration(60).start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                touched.animate().scaleX(1).scaleY(1).setDuration(120).start();
            }
            return false;
        });
    }

    /** First view of the given class name inside a view, or null. */
    static View find(View view, String type) {
        if (view.getClass().getName().endsWith(type)) {
            return view;
        }
        if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                View found = find(((ViewGroup) view).getChildAt(i), type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
