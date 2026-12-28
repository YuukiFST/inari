package inari;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Flowers, bows, gates and patterns that banners and frames share. Each call makes its own paint: they are drawn away from the screen's thread. */
final class Shapes {
    private Shapes() {}

    static Paint fill(int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        return paint;
    }

    static Paint line(int color, float width) {
        Paint paint = fill(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(width);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        return paint;
    }

    static int alpha(int color, float part) {
        return color & 0xFFFFFF | Math.round((color >>> 24) * part) << 24;
    }

    static int mix(int from, int to, float part) {
        int color = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int a = from >> shift & 255, b = to >> shift & 255;
            color = color << 8 | Math.round(a + (b - a) * part);
        }
        return color;
    }

    /** One cherry petal of this length, with the notch at its tip, from 0,0 upwards. */
    private static Path petal(float r) {
        Path path = new Path();
        path.moveTo(0, 0);
        path.cubicTo(-0.3f * r, -0.2f * r, -0.74f * r, -0.72f * r, -0.13f * r, -r);
        path.quadTo(-0.07f * r, -0.9f * r, 0, -0.8f * r);
        path.quadTo(0.07f * r, -0.9f * r, 0.13f * r, -r);
        path.cubicTo(0.74f * r, -0.72f * r, 0.3f * r, -0.2f * r, 0, 0);
        path.close();
        return path;
    }

    static void petal(Canvas canvas, float x, float y, float r, float turn, int color) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(turn);
        canvas.drawPath(petal(r), fill(color));
        canvas.restore();
    }

    static void blossom(Canvas canvas, float x, float y, float r, float turn, int color, int heart) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(turn);
        Path petal = petal(r);
        Paint paint = fill(color), vein = line(heart, r * 0.055f);
        for (int i = 0; i < 5; i++) {
            canvas.drawPath(petal, paint);
            canvas.rotate(72);
        }
        for (int i = 0; i < 5; i++) {
            canvas.drawLine(0, 0, 0, -0.42f * r, vein);
            canvas.drawCircle(0, -0.46f * r, r * 0.07f, fill(heart));
            canvas.rotate(72);
        }
        canvas.drawCircle(0, 0, r * 0.13f, fill(heart));
        canvas.restore();
    }

    static void leaf(Canvas canvas, float x, float y, float r, float turn, int color, int vein) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(turn);
        Path path = new Path();
        path.moveTo(0, 0);
        path.cubicTo(-0.46f * r, -0.3f * r, -0.36f * r, -0.8f * r, 0, -r);
        path.cubicTo(0.36f * r, -0.8f * r, 0.46f * r, -0.3f * r, 0, 0);
        canvas.drawPath(path, fill(color));
        canvas.drawLine(0, -0.06f * r, 0, -0.86f * r, line(vein, r * 0.035f));
        canvas.restore();
    }

    /** A camellia from the front: round petals in three turns, each a tone lighter, and the crown of stamens. The fourth tone is the outline. */
    static void camellia(Canvas canvas, float x, float y, float r, int[] tones, int crown) {
        canvas.save();
        canvas.translate(x, y);
        float[] far = {0.55f, 0.36f, 0.17f}, size = {0.46f, 0.36f, 0.25f};
        for (int ring = 0; ring < 3; ring++) {
            int count = ring == 2 ? 4 : 5;
            canvas.rotate(ring * 34 + 8);
            for (int i = 0; i < count; i++) {
                canvas.save();
                canvas.rotate(i * 360f / count);
                canvas.drawCircle(0, -far[ring] * r, size[ring] * r, fill(tones[ring]));
                canvas.drawCircle(0, -far[ring] * r, size[ring] * r, line(tones[3], r * 0.025f));
                canvas.restore();
            }
        }
        for (int i = 0; i < 9; i++) {
            canvas.save();
            canvas.rotate(i * 40);
            canvas.drawCircle(0, -0.13f * r, 0.045f * r, fill(crown));
            canvas.restore();
        }
        canvas.drawCircle(0, 0, 0.07f * r, fill(crown));
        canvas.restore();
    }

    /** A tied bow of one thread, its knot at x,y. */
    static void bow(Canvas canvas, float x, float y, float r, float turn, Paint paint) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(turn);
        for (int side = -1; side <= 1; side += 2) {
            Path path = new Path();
            path.moveTo(0, 0);
            path.cubicTo(side * 0.35f * r, -0.95f * r, side * 1.35f * r, -0.8f * r, side * 1.05f * r, -0.1f * r);
            path.cubicTo(side * 0.9f * r, 0.22f * r, side * 0.4f * r, 0.12f * r, 0, 0);
            path.moveTo(0, 0);
            path.cubicTo(side * 0.12f * r, 0.45f * r, side * 0.6f * r, 0.45f * r, side * 0.62f * r, 1.05f * r);
            canvas.drawPath(path, paint);
        }
        canvas.drawCircle(0, 0, paint.getStrokeWidth() * 0.95f, fill(paint.getColor()));
        canvas.restore();
    }

    /** A shrine gate standing on y, its pillars this far apart: a curved lintel, a straight tie and two leaning pillars. */
    static void torii(Canvas canvas, float x, float y, float wide, float high, int color, int cap) {
        float half = wide / 2, post = wide * 0.085f, out = wide * 0.2f;
        Paint paint = fill(color);
        for (int side = -1; side <= 1; side += 2) {
            Path pillar = new Path();
            pillar.moveTo(x + side * (half - post), y - high * 0.9f);
            pillar.lineTo(x + side * half, y - high * 0.9f);
            pillar.lineTo(x + side * (half + post * 0.6f), y);
            pillar.lineTo(x + side * (half - post * 0.6f), y);
            pillar.close();
            canvas.drawPath(pillar, paint);
        }
        canvas.drawRect(x - half - out * 0.45f, y - high * 0.7f, x + half + out * 0.45f, y - high * 0.62f, paint);
        canvas.drawPath(lintel(x, y - high * 0.9f, half + out * 0.85f, high * 0.075f, high * 0.05f), paint);
        canvas.drawPath(lintel(x, y - high * 0.965f, half + out, high * 0.06f, high * 0.06f), fill(cap));
    }

    static Path lintel(float x, float y, float half, float thick, float lift) {
        Path path = new Path();
        path.moveTo(x - half, y - thick - lift);
        path.quadTo(x, y - thick + lift, x + half, y - thick - lift);
        path.lineTo(x + half * 0.975f, y - lift * 0.4f);
        path.quadTo(x, y + lift, x - half * 0.975f, y - lift * 0.4f);
        path.close();
        return path;
    }

    /** Seigaiha: rows of scales made of arcs, each row half a scale beside the one behind it. */
    static void waves(Canvas canvas, float left, float top, float right, float bottom, float r, int ground, int color, float width) {
        Paint back = fill(ground), arc = line(color, width);
        int row = 0;
        for (float y = top + r; y < bottom + r; y += r * 0.5f, row++) {
            for (float x = left - (row % 2 == 0 ? 0 : r); x < right + r; x += 2 * r) {
                canvas.drawCircle(x, y, r, back);
                for (float part = 1; part > 0.3f; part -= 0.29f) {
                    canvas.drawCircle(x, y, r * part - width / 2, arc);
                }
            }
        }
    }

    /** Asanoha, the hemp leaf: six-pointed stars that share their edges. */
    static void leaves(Canvas canvas, float left, float top, float right, float bottom, float side, Paint paint) {
        float high = side * 0.866f;
        int row = 0;
        for (float y = top; y < bottom + high; y += high, row++) {
            for (float x = left - (row % 2 == 0 ? 0 : side / 2); x < right + side; x += side) {
                star(canvas, x, y, x + side, y, x + side / 2, y - high, paint);
                star(canvas, x, y, x + side, y, x + side / 2, y + high, paint);
            }
        }
    }

    /** One triangle of the pattern: its sides, and lines from its corners to its middle. */
    private static void star(Canvas canvas, float ax, float ay, float bx, float by, float cx, float cy, Paint paint) {
        float x = (ax + bx + cx) / 3, y = (ay + by + cy) / 3;
        canvas.drawLines(new float[] {ax, ay, bx, by, bx, by, cx, cy, ax, ay, x, y, bx, by, x, y, cx, cy, x, y}, paint);
    }

    /** One firework: rays that grow thinner outwards, and a spark at the end of each. */
    static void burst(Canvas canvas, float x, float y, float r, int rays, int inner, int outer, float width) {
        canvas.save();
        canvas.translate(x, y);
        for (int i = 0; i < rays; i++) {
            boolean tall = i % 2 == 0;
            float end = tall ? r : r * 0.72f;
            canvas.drawLine(0, -r * 0.2f, 0, -end * 0.55f, line(inner, width));
            canvas.drawLine(0, -end * 0.64f, 0, -end * 0.86f, line(outer, width * 0.8f));
            canvas.drawCircle(0, -end, width * (tall ? 0.95f : 0.7f), fill(tall ? inner : outer));
            canvas.rotate(360f / rays);
        }
        canvas.restore();
    }
}
