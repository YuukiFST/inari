package inari;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;

/** The motif of a chat behind its messages. Its colours are there from the first frame, and the drawing comes in softly once it is painted. */
final class Backdrop extends Drawable {
    private static final int FADE_MS = 220;
    private static final long NEW = -1, WAITING = 0, READY = 1;

    final Motif motif;
    private final View host;
    private final Paint ground = new Paint(Paint.DITHER_FLAG), paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect place = new Rect();
    private int width, height;
    private long came = NEW;  // one of the three above, or when the picture came

    Backdrop(View host, Motif motif) {
        this.host = host;
        this.motif = motif;
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        if (bounds.width() != width || bounds.height() > height) {  // shorter is the keyboard: the same picture rises with the bottom
            width = bounds.width();
            height = bounds.height();
            ground.setShader(Scene.ground(motif, height));
        }
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (width <= 0 || height <= 0) {
            canvas.drawColor(motif.from);
            return;
        }
        place.set(bounds.left, bounds.bottom - height, bounds.left + width, bounds.bottom);
        Bitmap picture = Art.scene(host, motif, width, height);
        long now = SystemClock.uptimeMillis();
        if (came == NEW) {
            came = picture == null ? WAITING : READY;
        } else if (came == WAITING && picture != null) {
            came = now;
        }
        float seen = picture == null ? 0 : came == READY ? 1 : Math.min(1, (now - came + 16f) / FADE_MS);
        if (seen < 1) {
            canvas.save();
            canvas.translate(place.left, place.top);
            canvas.drawRect(0, 0, width, height, ground);
            canvas.restore();
        }
        if (picture != null) {
            paint.setAlpha(Math.round(255 * seen));
            canvas.drawBitmap(picture, null, place, paint);
            if (seen < 1) {
                host.postInvalidateOnAnimation();
            }
        }
    }

    @Override
    public void setAlpha(int alpha) {}

    @Override
    public void setColorFilter(ColorFilter filter) {}

    @Override
    @SuppressWarnings("deprecation")  // abstract in Drawable: it must be here
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
