package inari;

import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;

/**
 * One of the app's drawings in its own proportions. Many carry empty space at the sides, so they are wider than tall, and
 * stretched over a square they come out flattened: the height decides and that space may stick out.
 */
final class Whole extends DrawableWrapper {
    Whole(Drawable drawing) {
        super(drawing);
    }

    @Override
    protected void onBoundsChange(Rect place) {
        Drawable drawing = getDrawable();
        int width = drawing.getIntrinsicWidth(), height = drawing.getIntrinsicHeight();
        int wide = width > 0 && height > 0 ? Math.round(place.height() * width / (float) height) : place.width();
        int left = place.centerX() - wide / 2;
        drawing.setBounds(left, place.top, left + wide, place.bottom);
    }
}
