package inari;

import android.graphics.Rect;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

/**
 * Lets the list of the Updates page rest while another page is open. The app fills that list again at every change of tab, even
 * out of sight, and up to four times when it opens. Android's own pause for a list keeps what is drawn and joins what changed
 * meanwhile into one layout.
 */
final class Rest {
    private static final int LIST = 0x7f0b48e9;
    private static final long LOOK_MS = 2500, SETTLE_MS = 160;

    private final View home;
    private final Rect part = new Rect();
    private final Runnable wake = this::end;
    private ViewGroup list;
    private boolean resting, waking;
    private long looked;

    Rest(View home) {
        this.home = home;
    }

    /** Before each frame; "open" is whether the Updates page is the chosen one. */
    void update(boolean open) {
        if (Build.VERSION.SDK_INT < 29) {
            return;
        }
        if (list == null || !list.isAttachedToWindow()) {
            long now = SystemClock.uptimeMillis();
            if (now - looked < LOOK_MS) {  // the page is made only when it is near
                return;
            }
            looked = now;
            View found = home.getRootView().findViewById(LIST);
            list = found instanceof ViewGroup ? (ViewGroup) found : null;
            resting = waking = false;
            if (list == null) {
                return;
            }
        }
        if (open) {
            if (resting && !waking) {  // what was there shows at once; the news come together when the page stands still
                waking = true;
                home.postDelayed(wake, SETTLE_MS);
            }
            return;
        }
        if (waking) {
            waking = false;
            home.removeCallbacks(wake);
        } else if (!resting && list.getChildCount() > 0 && !list.isLayoutRequested() && !list.getGlobalVisibleRect(part)) {
            list.suppressLayout(true);
            resting = true;
        }
    }

    void end() {
        waking = false;
        if (resting && list != null) {
            resting = false;
            list.suppressLayout(false);
        }
    }
}
