package inari;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import java.util.Random;

/** Paints a motif as tall as the screen, for the back of a chat: the drawing rests over the field at the bottom, and small pieces of it float above. */
final class Scene {
    private static final float ROW = 56;

    private Scene() {}

    static boolean pattern(Motif motif) {
        return motif == Motif.WAVES || motif == Motif.LEAVES || motif == Motif.LATTICE;
    }

    /** In dp, on a surface of w by h. */
    static void paint(Canvas canvas, Motif motif, float w, float h) {
        ground(canvas, motif, w, h);
        if (pattern(motif)) {
            int layer = canvas.saveLayer(0, 0, w, h, null);
            canvas.save();
            canvas.scale(1.7f, 1.7f);
            if (motif == Motif.LATTICE) {
                for (float y = 0; y < h / 1.7f; y += 60) {  // as tall as its three squares, so the strips meet
                    canvas.save();
                    canvas.translate(0, y);
                    Sash.paint(canvas, motif, w / 1.7f, 60);
                    canvas.restore();
                }
            } else {
                Sash.paint(canvas, motif, w / 1.7f, h / 1.7f);
            }
            canvas.restore();
            fade(canvas, w, h, 0x38, 0xC8);
            canvas.restoreToCount(layer);
            return;
        }
        float big = 2.5f, top = h - ROW * big - 84;
        int layer = canvas.saveLayer(0, 0, w, h, null);
        canvas.save();
        canvas.translate(0, top);
        canvas.scale(big, big);
        Sash.paint(canvas, motif, w / big, ROW);
        canvas.restore();
        fadeLeft(canvas, w, h);
        canvas.restoreToCount(layer);
        pieces(canvas, motif, w, top);
    }

    /** The colour of a chat with this motif at a height, from 0 to 1. */
    static LinearGradient ground(Motif motif, float h) {
        return new LinearGradient(0, 0, 0, h, new int[] {motif.from, Shapes.mix(motif.from, motif.to, 0.35f), motif.to}, null, Shader.TileMode.CLAMP);
    }

    private static void ground(Canvas canvas, Motif motif, float w, float h) {
        Paint paint = new Paint(Paint.DITHER_FLAG);
        paint.setShader(ground(motif, h));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(new RadialGradient(w * 0.8f, h * 0.8f, w * 0.9f, Shapes.alpha(motif.accent, 0.13f), Shapes.alpha(motif.accent, 0),
                Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(new RadialGradient(0, 0, w, Shapes.alpha(motif.accent, 0.07f), Shapes.alpha(motif.accent, 0), Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
    }

    private static void fade(Canvas canvas, float w, float h, int from, int to) {
        Paint mask = new Paint();
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        mask.setShader(new LinearGradient(0, 0, 0, h, from << 24, to << 24, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, mask);
    }

    private static void fadeLeft(Canvas canvas, float w, float h) {
        Paint mask = new Paint();
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        mask.setShader(new LinearGradient(0, 0, w * 0.6f, 0, 0x30000000, 0xE6000000, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, mask);
    }

    /** Small pieces of the motif, sparser and fainter on their way up. */
    private static void pieces(Canvas canvas, Motif motif, float w, float h) {
        Random random = new Random(motif.ordinal() * 31 + 5);
        int rows = Math.max(3, Math.round(h / 62));
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < 3; j++) {
                if (random.nextInt(5) == 0) {
                    continue;
                }
                float x = (j + 0.15f + random.nextFloat() * 0.7f) * w / 3, y = (i + 0.1f + random.nextFloat() * 0.8f) * h / rows;
                float low = y / h, size = 5 + random.nextFloat() * 6 + low * 3;
                piece(canvas, motif, x, y, size, random.nextInt(360), Shapes.alpha(Shapes.mix(motif.to, motif.accent, 0.5f), 0.3f + 0.4f * low), i * 3 + j);
            }
        }
    }

    /** Whether a piece of this motif is drawn upwards from its place, like a petal from its stem. */
    static boolean grows(Motif motif) {
        return motif == Motif.ROSES || motif == Motif.CAMELLIA || motif == Motif.LEAVES || motif == Motif.LATTICE || motif == Motif.TORII;
    }

    /** One piece, about 2r wide: what this motif lets fall. */
    static void piece(Canvas canvas, Motif motif, float x, float y, float r, float turn, int color, int which) {
        switch (motif) {
            case THREAD:
            case HEARTS:
            case SWANS:
                canvas.save();
                canvas.translate(x, y);
                canvas.rotate(turn % 50 - 25);
                canvas.drawPath(Love.heart(r * (which % 3 == 0 ? 0.95f : 0.65f)), Shapes.fill(color));
                canvas.restore();
                break;
            case STARS:
            case RINGS:
            case GOLD:
            case MOON:
            case FIREWORKS:
                if (which % 3 == 0) {
                    Rim.spark(canvas, x, y, r * 0.95f, color);
                } else {
                    canvas.drawCircle(x, y, r * 0.17f, Shapes.fill(color));
                }
                break;
            case LEAVES:
            case LATTICE:
            case TORII:
                Shapes.leaf(canvas, x, y, r * 1.5f, turn, color, Shapes.alpha(0xFF000000, 0.25f));
                break;
            case WAVES:
                canvas.drawCircle(x, y, r * (which % 3 == 0 ? 0.6f : 0.35f), Shapes.line(color, r * 0.13f));
                break;
            default:
                if (motif == Motif.SAKURA && which % 4 == 0) {
                    Shapes.blossom(canvas, x, y, r, turn, color, Shapes.alpha(motif.from, 0.6f));
                } else {
                    Shapes.petal(canvas, x, y, r * 1.2f, turn, color);
                }
        }
    }
}
