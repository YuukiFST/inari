package inari;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** The icon set of the theme: one stroke width on a 24 x 24 grid. */
final class Icon extends Drawable {
    static final int CHATS = 0, GROUPS = 1, UPDATES = 2, CALLS = 3, SEARCH = 4, MENU = 5, COMMUNITY = 6, ADD = 7, MORE = 8, CLOSE = 9, PHONE = 10, VIDEO = 11, PIX = 12;
    /** Drawn by Trace, in its order. */
    static final int BACK = 20, SILENT = 21, BELL = 22, EYE = 23, TICKS = 24, LOCK = 25, CHAT = 26, LETTERS = 27, MESSAGE = 28, PICTURE = 29,
            SAVE = 30, BIN = 31, MOVE = 32, NEW_GROUP = 33, STAR = 34, PLANE = 35, GHOST = 36, GEAR = 37, FOX = 38, PERSON = 39,
            HEART = 40, HOUSE = 41, FRIENDS = 42, CASE = 43, TAG = 44, BRUSH = 45, DOWN = 46, PEN = 47;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF box = new RectF();
    private final int kind, size;
    private boolean solid, dot;

    Icon(int kind, int size, int color) {
        this.kind = kind;
        this.size = size;
        paint.setStrokeWidth(1.7f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(color);
    }

    void state(int color, boolean filled) {
        if (color != paint.getColor() || filled != solid) {
            paint.setColor(color);
            solid = filled;
            invalidateSelf();
        }
    }

    /** A dot at the corner: something new behind this icon. */
    void news(boolean news) {
        if (news != dot) {
            dot = news;
            invalidateSelf();
        }
    }

    @Override
    public void draw(Canvas canvas) {
        int saved = canvas.save();
        canvas.translate(getBounds().exactCenterX() - size / 2f, getBounds().exactCenterY() - size / 2f);
        canvas.scale(size / 24f, size / 24f);
        paint.setStyle(solid ? Paint.Style.FILL_AND_STROKE : Paint.Style.STROKE);
        path.rewind();
        switch (kind) {
            case CHATS:
                path.moveTo(4, 20);
                path.lineTo(4, 9);
                path.cubicTo(4, 6.2f, 6.2f, 4, 9, 4);
                path.lineTo(15, 4);
                path.cubicTo(17.8f, 4, 20, 6.2f, 20, 9);
                path.lineTo(20, 11);
                path.cubicTo(20, 13.8f, 17.8f, 16, 15, 16);
                path.lineTo(9, 16);
                path.close();
                canvas.drawPath(path, paint);
                break;
            case GROUPS:
                canvas.drawCircle(12, 7, 3.3f, paint);
                canvas.drawCircle(6.3f, 16.5f, 3.3f, paint);
                canvas.drawCircle(17.7f, 16.5f, 3.3f, paint);
                break;
            case UPDATES:
                round(canvas, 4, 4, 14, 20, 3.2f);
                canvas.drawLine(17.5f, 6.5f, 17.5f, 17.5f, paint);
                canvas.drawLine(21, 9, 21, 15, paint);
                break;
            case CALLS:
                path.moveTo(3.5f, 14.5f);
                path.cubicTo(3.5f, 10.5f, 7.5f, 8, 12, 8);
                path.cubicTo(16.5f, 8, 20.5f, 10.5f, 20.5f, 14.5f);
                path.lineTo(20.5f, 16);
                path.cubicTo(20.5f, 16.8f, 19.8f, 17.5f, 19, 17.5f);
                path.lineTo(16.5f, 17.5f);
                path.cubicTo(15.7f, 17.5f, 15, 16.8f, 15, 16);
                path.lineTo(15, 14);
                path.cubicTo(13, 13.4f, 11, 13.4f, 9, 14);
                path.lineTo(9, 16);
                path.cubicTo(9, 16.8f, 8.3f, 17.5f, 7.5f, 17.5f);
                path.lineTo(5, 17.5f);
                path.cubicTo(4.2f, 17.5f, 3.5f, 16.8f, 3.5f, 16);
                path.close();
                canvas.drawPath(path, paint);
                break;
            case SEARCH:
                canvas.drawCircle(11, 11, 6.5f, paint);
                canvas.drawLine(16, 16, 20.5f, 20.5f, paint);
                break;
            case MENU:
                canvas.drawLine(5, 9, 19, 9, paint);
                canvas.drawLine(11, 15, 19, 15, paint);
                break;
            case COMMUNITY:
                round(canvas, 3.5f, 3.5f, 13.5f, 13.5f, 3.5f);
                round(canvas, 10.5f, 10.5f, 20.5f, 20.5f, 3.5f);
                break;
            case MORE:
                canvas.drawCircle(6, 12, 0.6f, paint);
                canvas.drawCircle(12, 12, 0.6f, paint);
                canvas.drawCircle(18, 12, 0.6f, paint);
                break;
            case CLOSE:
                canvas.drawLine(6, 6, 18, 18, paint);
                canvas.drawLine(18, 6, 6, 18, paint);
                break;
            case PHONE:
                path.moveTo(5, 4);
                path.lineTo(8.6f, 4);
                path.lineTo(10.3f, 8.5f);
                path.lineTo(8.1f, 10.1f);
                path.cubicTo(9.2f, 12.6f, 11.4f, 14.8f, 13.9f, 15.9f);
                path.lineTo(15.5f, 13.7f);
                path.lineTo(20, 15.4f);
                path.lineTo(20, 19);
                path.cubicTo(20, 19.6f, 19.6f, 20, 19, 20);
                path.cubicTo(11, 19.6f, 4.4f, 13, 4, 5);
                path.cubicTo(4, 4.4f, 4.4f, 4, 5, 4);
                path.close();
                canvas.drawPath(path, paint);
                break;
            case VIDEO:
                round(canvas, 3, 6, 15, 18, 3.2f);
                path.moveTo(15, 11);
                path.lineTo(21, 7.5f);
                path.lineTo(21, 16.5f);
                path.lineTo(15, 13);
                canvas.drawPath(path, paint);
                break;
            case PIX:
                canvas.save();
                canvas.rotate(45, 12, 12);
                round(canvas, 6, 6, 18, 18, 2.6f);
                canvas.restore();
                path.moveTo(7.5f, 7.6f);
                path.lineTo(12, 12);
                path.lineTo(16.5f, 7.6f);
                path.moveTo(7.5f, 16.4f);
                path.lineTo(12, 12);
                path.lineTo(16.5f, 16.4f);
                canvas.drawPath(path, paint);
                break;
            default:
                if (kind >= BACK) {
                    Trace.draw(kind - BACK, path, canvas, paint);
                    break;
                }
                canvas.drawLine(12, 5, 12, 19, paint);
                canvas.drawLine(5, 12, 19, 12, paint);
        }
        if (dot) {
            int color = paint.getColor();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Look.INK);
            canvas.drawCircle(21, 4, 5, paint);
            paint.setColor(Look.WHITE);
            canvas.drawCircle(21, 4, 3, paint);
            paint.setColor(color);
        }
        canvas.restoreToCount(saved);
    }

    private void round(Canvas canvas, float left, float top, float right, float bottom, float radius) {
        box.set(left, top, right, bottom);
        canvas.drawRoundRect(box, radius, radius, paint);
    }

    @Override
    public int getIntrinsicWidth() {
        return size;
    }

    @Override
    public int getIntrinsicHeight() {
        return size;
    }

    @Override
    public void setAlpha(int alpha) {}

    @Override
    public void setColorFilter(ColorFilter filter) {}  // the app tints what it is given; these keep the theme's colour

    @Override
    @SuppressWarnings("deprecation")  // abstract in Drawable: it must be here
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
