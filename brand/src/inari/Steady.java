package inari;

import android.view.View;

/**
 * Keeps a half-made frame off the screen. The app fills its views in its own sizes and the theme puts them right just before
 * the frame is drawn; drawn at once, that frame would show everything out of place for an instant.
 */
final class Steady {
    private static final int MOST = 2;  // in a row, so nothing that keeps asking for a layout can freeze the screen

    private int held;

    /** Whether to draw now: no, if the theme has just changed a size or a place inside this view. */
    boolean draw(View view) {
        if (view.isLayoutRequested() && held < MOST) {
            held++;
            return false;
        }
        held = 0;
        return true;
    }
}
