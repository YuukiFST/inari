package inari;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** A chat in a motif, as small as a card: its bar, its background and three bubbles. */
final class Peek extends View {
    /** The size of the chat it shows, in dp; the card shows its width and as much of its lower end as fits. */
    private static final int WIDTH = 300, HEIGHT = 420, BAR = 42;
    private static final float[][] BUBBLES = {{14, 176, 0}, {118, 286, 1}, {14, 132, 0}};

    private final Motif motif;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();
    private final RectF place = new RectF();

    Peek(Context context, Motif motif) {
        super(context);
        this.motif = motif;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        shape.reset();
        shape.addRoundRect(0, 0, width, height, Look.dp(this, Sash.ROUND), Look.dp(this, Sash.ROUND), Path.Direction.CW);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float part = getWidth() / (float) WIDTH, tall = getHeight() / part;
        canvas.save();
        canvas.clipPath(shape);
        canvas.drawColor(motif.from);
        Bitmap picture = Art.small(this, motif, WIDTH, HEIGHT);
        if (picture != null) {
            paint.setAlpha(255);
            place.set(0, getHeight() - HEIGHT * part, getWidth(), getHeight());
            canvas.drawBitmap(picture, null, place, paint);
        }
        canvas.scale(part, part);
        paint.setColor(Shapes.mix(motif.from, motif.to, 0.6f));
        canvas.drawRect(0, 0, WIDTH, BAR, paint);
        paint.setColor(Shapes.alpha(motif.accent, 0.25f));
        canvas.drawRect(0, BAR - 1.5f, WIDTH, BAR, paint);
        paint.setColor(motif.accent);
        canvas.drawRoundRect(22, 12, 42, 32, 7, 7, paint);
        paint.setColor(0xB3F4F4F4);
        canvas.drawRoundRect(52, 19, 124, 25, 3, 3, paint);
        float step = Math.min(38, (tall - BAR - 16) / BUBBLES.length), y = BAR + 12;
        for (float[] bubble : BUBBLES) {
            paint.setColor(Bubble.color(motif, bubble[2] == 1, false));
            canvas.drawRoundRect(bubble[0], y, bubble[1], y + step - 8, 13, 13, paint);
            paint.setColor(0x80F4F4F4);
            canvas.drawRoundRect(bubble[0] + 14, y + step / 2 - 7, bubble[1] - 34, y + step / 2 - 1, 3, 3, paint);
            y += step;
        }
        canvas.restore();
    }
}
