package inari;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import java.util.Random;

/**
 * Paints the banners. The drawing sits at the end of the row and fades out towards the name, and its colours stay dark enough for
 * the time and the message to be read over them.
 */
final class Sash {
    static final int ROUND = 20;

    private Sash() {}

    /** The whole banner: ground, drawing and a hairline of light along its edge. */
    static void card(Canvas canvas, Motif motif, float width, float height, float dp) {
        RectF place = new RectF(0, 0, width, height);
        Path shape = new Path();
        shape.addRoundRect(place, ROUND * dp, ROUND * dp, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(shape);
        Paint ground = new Paint();
        ground.setShader(new LinearGradient(0, 0, width, 0, motif.from, motif.to, Shader.TileMode.CLAMP));
        canvas.drawRect(place, ground);
        drawing(canvas, motif, width, height, dp);
        canvas.restore();
        Paint edge = Shapes.line(motif.accent, dp);
        edge.setShader(new LinearGradient(0, height, width, 0, Shapes.alpha(motif.accent, 0.06f), Shapes.alpha(motif.accent, 0.34f),
                Shader.TileMode.CLAMP));
        place.inset(dp / 2, dp / 2);
        canvas.drawRoundRect(place, (ROUND - 0.5f) * dp, (ROUND - 0.5f) * dp, edge);
    }

    /** The banner for a bar: from edge to edge, with its line of light only below. */
    static void strip(Canvas canvas, Motif motif, float width, float height, float dp) {
        Paint ground = new Paint();
        ground.setShader(new LinearGradient(0, 0, width, 0, motif.from, motif.to, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, width, height, ground);
        drawing(canvas, motif, width, height, dp);
        canvas.drawRect(0, height - dp, width, height, Shapes.fill(Shapes.alpha(motif.accent, 0.2f)));
    }

    /** The drawing alone, larger, for the page of the contact. */
    static void veil(Canvas canvas, Motif motif, float width, float height) {
        int layer = canvas.saveLayer(0, 0, width, height, null);
        drawing(canvas, motif, width, height, height / 56);
        Paint mask = new Paint();  // it lies over a photo, where its upper edge would show as a cut
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        mask.setShader(new LinearGradient(0, 0, 0, height * 0.3f, 0, 0xFF000000, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, width, height, mask);
        canvas.restoreToCount(layer);
    }

    private static void drawing(Canvas canvas, Motif motif, float width, float height, float dp) {
        int layer = canvas.saveLayer(0, 0, width, height, null);
        canvas.save();
        canvas.scale(dp, dp);
        paint(canvas, motif, width / dp, height / dp);
        canvas.restore();
        Paint mask = new Paint();
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        boolean pattern = motif == Motif.WAVES || motif == Motif.LEAVES || motif == Motif.LATTICE;  // these cover the whole banner
        float start = pattern ? 0.38f : motif == Motif.THREAD ? 0.02f : 0.2f, end = pattern ? 1 : motif == Motif.THREAD ? 0.6f : 0.62f;
        mask.setShader(new LinearGradient(width * start, 0, width * end, 0,
                new int[] {0, 0x2A000000, 0x90000000, 0xFF000000}, new float[] {0, 0.3f, 0.65f, 1}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, width, height, mask);
        canvas.restoreToCount(layer);
    }

    /** In dp, on a surface of w by h. */
    static void paint(Canvas canvas, Motif motif, float w, float h) {
        switch (motif) {
            case THREAD:
                thread(canvas, w, h);
                break;
            case HEARTS:
            case ROSES:
            case SWANS:
            case STARS:
            case RINGS:
                Love.banner(canvas, motif, w, h);
                break;
            case SAKURA:
                sakura(canvas, w, h);
                break;
            case CAMELLIA:
                camellia(canvas, w, h);
                break;
            case MOON:
                moon(canvas, w, h);
                break;
            case GOLD:
                gold(canvas, w, h);
                break;
            case TORII:
                gate(canvas, w, h);
                break;
            case FIREWORKS:
                Shapes.burst(canvas, w - 40, h * 0.46f, 36, 22, 0xFF88572F, 0xFF8A3F52, 1.2f);
                Shapes.burst(canvas, w - 100, h * 0.7f, 21, 16, 0xFF695898, 0xFF4B4A80, 1);
                Shapes.burst(canvas, w - 138, h * 0.26f, 12, 12, 0xFF8A3F52, 0xFF6B3346, 0.8f);
                break;
            case WAVES:
                Shapes.waves(canvas, -4, -4, w, h, 17, 0xFF0C2329, 0xFF2C626B, 1.1f);
                break;
            case LEAVES:
                Shapes.leaves(canvas, -6, 0, w, h, 32, Shapes.line(0xFF39614A, 0.9f));
                break;
            default:
                lattice(canvas, w, h);
        }
    }

    /** The red thread that ties two people who are meant to meet. It runs under the whole row and ends in a bow. */
    private static void thread(Canvas canvas, float w, float h) {
        float x = w - 46, y = h * 0.44f;
        Path run = new Path();
        run.moveTo(-6, h * 0.3f);
        run.cubicTo(w * 0.12f, h * 1.25f, w * 0.3f, h * 1.02f, w * 0.44f, h * 0.84f);
        run.cubicTo(w * 0.56f, h * 0.68f, w * 0.63f, h * 0.95f, w * 0.7f, h * 0.8f);
        run.cubicTo(w * 0.78f, h * 0.6f, x - 34, h * 0.1f, x, y);
        Path away = new Path();
        away.moveTo(x, y);
        away.cubicTo(x + 16, h * 0.95f, x + 34, h * 0.5f, w + 6, h * 0.72f);
        for (int layer = 0; layer < 2; layer++) {  // its shadow, then the thread
            Paint paint = Shapes.line(layer == 0 ? 0x66000000 : 0xFFB23046, layer == 0 ? 2 : 1.7f);
            canvas.save();
            canvas.translate(0, layer == 0 ? 2.2f : 0);
            canvas.drawPath(run, paint);
            canvas.drawPath(away, paint);
            Shapes.bow(canvas, x, y, 21, -8, paint);
            canvas.restore();
        }
    }

    private static void sakura(Canvas canvas, float w, float h) {
        Paint bark = Shapes.line(0xFF55343C, 3);
        Path branch = new Path();
        branch.moveTo(w + 4, h * 0.02f);
        branch.cubicTo(w - 34, h * 0.12f, w - 62, h * 0.46f, w - 112, h * 0.38f);
        canvas.drawPath(branch, bark);
        bark.setStrokeWidth(1.7f);
        Path twigs = new Path();
        twigs.moveTo(w - 50, h * 0.3f);
        twigs.quadTo(w - 60, h * 0.7f, w - 84, h * 0.84f);
        twigs.moveTo(w - 112, h * 0.38f);
        twigs.quadTo(w - 130, h * 0.34f, w - 142, h * 0.16f);
        canvas.drawPath(twigs, bark);
        int light = 0xFF8F4E62, dark = 0xFF7E4258, heart = 0xFF4F2233;
        Shapes.blossom(canvas, w - 98, h * 0.3f, 9, 10, dark, heart);
        Shapes.blossom(canvas, w - 22, h * 0.3f, 12, 40, dark, heart);
        Shapes.blossom(canvas, w - 40, h * 0.62f, 15, 12, light, heart);
        Shapes.blossom(canvas, w - 68, h * 0.32f, 13, -14, light, heart);
        Shapes.blossom(canvas, w - 84, h * 0.82f, 9.5f, 30, light, heart);
        Shapes.blossom(canvas, w - 6, h * 0.76f, 10, 0, light, heart);
        canvas.drawCircle(w - 142, h * 0.15f, 2.6f, Shapes.fill(light));
        canvas.drawCircle(w - 122, h * 0.33f, 2.2f, Shapes.fill(dark));
        Shapes.petal(canvas, w - 128, h * 0.78f, 6.5f, 70, light);
        Shapes.petal(canvas, w - 164, h * 0.5f, 5.5f, 130, dark);
        Shapes.petal(canvas, w - 196, h * 0.86f, 5, 20, dark);
    }

    private static void camellia(Canvas canvas, float w, float h) {
        int leaf = 0xFF23402F, shaded = 0xFF1C3427, vein = 0xFF3B6149;
        Shapes.leaf(canvas, w - 62, h * 0.72f, 44, -78, leaf, vein);
        Shapes.leaf(canvas, w - 56, h * 0.5f, 36, -40, shaded, vein);
        Shapes.leaf(canvas, w - 60, h * 0.86f, 36, -118, shaded, vein);
        Shapes.leaf(canvas, w - 16, h * 0.3f, 30, 28, leaf, vein);
        Shapes.camellia(canvas, w - 36, h * 0.6f, 36, new int[] {0xFF6E1A24, 0xFF8A232E, 0xFFA32F39, 0xFF4B0F18}, 0xFF795E2E);
        Shapes.camellia(canvas, w - 122, h * 0.24f, 12, new int[] {0xFF5E1720, 0xFF76202A, 0xFF8A2A34, 0xFF430E16}, 0xFF785E2E);
    }

    private static void moon(Canvas canvas, float w, float h) {
        float x = w - 62, y = h * 0.52f;
        for (int i = 3; i > 0; i--) {
            canvas.drawCircle(x, y, 21 + 9 * i, Shapes.fill(0x127E90C4));
        }
        canvas.drawCircle(x, y, 21, Shapes.fill(0xFF59617B));
        canvas.drawCircle(x - 6, y - 5, 5, Shapes.fill(0xFF59627B));
        canvas.drawCircle(x + 7, y + 6, 3.4f, Shapes.fill(0xFF59627B));
        canvas.drawCircle(x + 4, y - 10, 2.2f, Shapes.fill(0xFF59627B));
        float[][] mist = {{x - 74, y + 9, x + 6, 6}, {x - 40, y + 17, x + 34, 6}, {x - 6, y - 14, x + 66, 5}, {x + 12, y + 2, x + 70, 5}};
        for (float[] band : mist) {  // the flat clouds of a painted screen
            canvas.drawRoundRect(band[0], band[1], band[2], band[1] + band[3], band[3] / 2, band[3] / 2, Shapes.fill(0xF0242C49));
        }
        Random random = new Random(7);
        for (int i = 0; i < 16; i++) {
            float size = 0.5f + random.nextFloat() * 0.6f;
            canvas.drawCircle(w - 105 - random.nextFloat() * 130, random.nextFloat() * h, size, Shapes.fill(0xFF5A6278));
        }
    }

    /** Broken lacquer mended with gold: the repair is what makes the piece. */
    private static void gold(Canvas canvas, float w, float h) {
        Random random = new Random(21);
        Paint paint = Shapes.line(0xFFFFFFFF, 1);
        paint.setShader(new LinearGradient(w - 170, 0, w, h, new int[] {0xFF5E4722, 0xFF7B5D2C, 0xFF6E5328, 0xFF795D2E, 0xFF6B5026}, null,
                Shader.TileMode.CLAMP));
        float x = w - 56, y = h * 0.5f;
        float[][] ends = {{w - 88, -4, 2.4f}, {w - 176, h * 0.72f, 2}, {w - 30, h + 4, 2.6f}, {w + 4, h * 0.2f, 2.2f}, {w - 104, h + 4, 1.4f}};
        for (float[] end : ends) {
            crack(canvas, x, y, end[0], end[1], end[2], paint, random);
        }
        crack(canvas, w - 128, h * 0.62f, w - 150, -4, 1.1f, paint, random);
        crack(canvas, w - 22, h * 0.36f, w - 14, -4, 1.1f, paint, random);
    }

    /** A broken line that gets thinner on its way. */
    static void crack(Canvas canvas, float ax, float ay, float bx, float by, float width, Paint paint, Random random) {
        float far = (float) Math.hypot(bx - ax, by - ay), sway = far * 0.07f, x = ax, y = ay;
        int steps = Math.max(3, Math.round(far / 9));
        for (int i = 1; i <= steps; i++) {
            float part = i / (float) steps, off = i == steps ? 0 : (random.nextFloat() - 0.5f) * 2 * sway;
            float nextX = ax + (bx - ax) * part - (by - ay) / far * off, nextY = ay + (by - ay) * part + (bx - ax) / far * off;
            paint.setStrokeWidth(width * (1 - 0.55f * part));
            canvas.drawLine(x, y, nextX, nextY, paint);
            x = nextX;
            y = nextY;
        }
    }

    /** The gate that stands in the sea, before the sun. */
    private static void gate(Canvas canvas, float w, float h) {
        float x = w - 60, sea = h * 0.8f;
        canvas.drawCircle(x, h * 0.5f, 34, Shapes.fill(0x1AE0603A));
        canvas.drawCircle(x, h * 0.5f, 25, Shapes.fill(0xFF6E2A17));
        canvas.drawRect(x - 40, sea, x + 40, h, Shapes.fill(0xFF26120B));
        Shapes.torii(canvas, x, sea + 1, 38, 36, 0xFFA74126, 0xFF1A0F0D);
        float[][] ripples = {{-58, 2, 64}, {-40, 6, 34}, {4, 6, 50}, {-84, 6, -58}, {-26, 10, 24}, {-70, 10, -44}, {40, 10, 60}, {-104, 2, -76}};
        for (float[] ripple : ripples) {
            canvas.drawLine(x + ripple[0], sea + ripple[1], x + ripple[2], sea + ripple[1], Shapes.line(0xFF7A3420, 1.1f));
        }
        float[][] birds = {{-62, 0.3f, 5}, {-76, 0.42f, 3.6f}, {-50, 0.18f, 3.6f}};
        for (float[] bird : birds) {
            Path wings = new Path();
            wings.moveTo(x + bird[0] - bird[2], h * bird[1] - bird[2] * 0.4f);
            wings.quadTo(x + bird[0] - bird[2] * 0.3f, h * bird[1] - bird[2] * 0.6f, x + bird[0], h * bird[1]);
            wings.quadTo(x + bird[0] + bird[2] * 0.3f, h * bird[1] - bird[2] * 0.6f, x + bird[0] + bird[2], h * bird[1] - bird[2] * 0.4f);
            canvas.drawPath(wings, Shapes.line(0xFF9A4A30, 1.1f));
        }
    }

    /** Kumiko: strips of wood joined without nails, with a diamond in some of the squares. */
    private static void lattice(Canvas canvas, float w, float h) {
        Paint strip = Shapes.line(0xFF4A525D, 1.1f), fine = Shapes.line(0xFF39414B, 0.8f);
        float side = 20, top = (h - 3 * side) / 2;
        int columns = (int) (w / side) + 1;
        for (int i = 0; i <= columns; i++) {
            float x = w - i * side + 4;
            canvas.drawLine(x, 0, x, h, strip);
            for (int j = 0; j < 3; j++) {
                float y = top + j * side;
                canvas.drawLine(x - side, y, x, y, strip);
                if ((i + 2 * j) % 3 != 1) {
                    canvas.drawLines(new float[] {x - side, y, x, y + side, x, y, x - side, y + side}, fine);
                    canvas.drawRect(x - side * 0.72f, y + side * 0.28f, x - side * 0.28f, y + side * 0.72f, fine);
                }
            }
        }
        canvas.drawLine(0, top + 3 * side, w, top + 3 * side, strip);
    }
}
