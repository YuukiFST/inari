package inari;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.graphics.Shader;
import java.util.Random;

/** Paints the frames, around a photo of 44 units with its middle at 0,0. They fit the 8 units that a row leaves over and under it. */
final class Rim {
    /** Side of the photo and of the whole drawing, in units. */
    static final float PHOTO = Look.TILE, SIDE = PHOTO + 16;
    private static final float HALF = PHOTO / 2, ROUND = PHOTO * 0.3f;

    private Rim() {}

    /** The edge of the photo, this far out of it. */
    static Path edge(float out) {
        Path path = new Path();
        path.addRoundRect(new RectF(-HALF - out, -HALF - out, HALF + out, HALF + out), ROUND + out, ROUND + out, Path.Direction.CW);
        return path;
    }

    static void paint(Canvas canvas, Motif motif) {
        switch (motif) {
            case THREAD:
                twist(canvas, 26, Shapes.line(0xFF8E2437, 1.3f), 0);
                twist(canvas, 26, Shapes.line(0xFFDC4F64, 1.3f), Math.PI);
                Shapes.bow(canvas, -17.5f, -21, 8.4f, -24, Shapes.line(0xFF4A0F1B, 3.2f));
                Shapes.bow(canvas, -17.5f, -21, 8.4f, -24, Shapes.line(0xFFE75A70, 1.6f));
                break;
            case HEARTS:
            case ROSES:
            case SWANS:
            case STARS:
            case RINGS:
                Love.rim(canvas, motif);
                break;
            case SAKURA:
                canvas.drawPath(edge(3), Shapes.line(0xFFE79DB1, 1.4f));
                Shapes.blossom(canvas, 8.5f, -24.6f, 4.6f, 0, 0xFFE58FA8, 0xFF8E3A55);
                Shapes.blossom(canvas, 25, -9, 4.2f, 30, 0xFFE58FA8, 0xFF8E3A55);
                Shapes.blossom(canvas, 20, -20.5f, 7.8f, 8, 0xFFF6C3D0, 0xFFB04D6C);
                Shapes.petal(canvas, -24, 15, 4.6f, 24, 0xFFF0AEC0);
                Shapes.petal(canvas, -18.5f, 24.6f, 4, 100, 0xFFE58FA8);
                break;
            case CAMELLIA:
                canvas.drawPath(edge(3), Shapes.line(0xFF7E2A33, 1.6f));
                Shapes.leaf(canvas, -18, 19, 15, 22, 0xFF3F7355, 0xFF6EA084);
                Shapes.leaf(canvas, -18, 19, 15, 72, 0xFF2F5A42, 0xFF6EA084);
                Shapes.camellia(canvas, -19.5f, 19.5f, 9.6f, new int[] {0xFFA3242F, 0xFFC4353F, 0xFFDD4E55, 0xFF6A121C}, 0xFFF1CB74);
                break;
            case MOON:
                moon(canvas);
                break;
            case GOLD:
                gold(canvas);
                break;
            case TORII:
                gate(canvas);
                break;
            case FIREWORKS:
                fireworks(canvas);
                break;
            case WAVES:
                canvas.drawPath(edge(3), Shapes.line(0xFF63B3BE, 1.5f));
                canvas.save();
                canvas.clipPath(edge(3.7f));
                Shapes.waves(canvas, -26, 13, 26, 27, 7.4f, 0xFF0F3A42, 0xFF7CCAD3, 0.9f);
                canvas.restore();
                break;
            case LEAVES:
                leaves(canvas);
                break;
            default:
                lattice(canvas);
        }
    }

    /** One strand of a cord that runs around the photo and sways across its edge. */
    private static void twist(Canvas canvas, int turns, Paint paint, double from) {
        PathMeasure edge = new PathMeasure(edge(3.4f), true);
        Path strand = new Path();
        float[] at = new float[2], way = new float[2];
        int steps = turns * 12;
        for (int i = 0; i < steps; i++) {
            edge.getPosTan(edge.getLength() * i / steps, at, way);
            float off = (float) Math.sin(from + 2 * Math.PI * turns * i / steps) * 0.85f;
            float x = at[0] - way[1] * off, y = at[1] + way[0] * off;
            if (i == 0) {
                strand.moveTo(x, y);
            } else {
                strand.lineTo(x, y);
            }
        }
        strand.close();
        canvas.drawPath(strand, paint);
    }

    /** A ring that swells into a crescent on one side. */
    private static void moon(Canvas canvas) {
        Path crescent = edge(5.6f), hollow = edge(3.2f);
        hollow.offset(2, -1.8f);
        crescent.op(hollow, Path.Op.DIFFERENCE);
        Paint silver = Shapes.fill(0xFFFFFFFF);
        silver.setShader(new LinearGradient(-26, 26, 26, -26, new int[] {0xFFF1F4FC, 0xFFAEBBDD, 0xFF5F6C92}, null, Shader.TileMode.CLAMP));
        canvas.drawPath(crescent, silver);
        spark(canvas, 21, -21.5f, 6, 0xFFF1F4FC);
        spark(canvas, 26.4f, -12.5f, 2.8f, 0xFFC3CDE6);
    }

    /** A star of four thin points. */
    static void spark(Canvas canvas, float x, float y, float r, int color) {
        Path path = new Path();
        path.moveTo(x, y - r);
        path.quadTo(x, y, x + r, y);
        path.quadTo(x, y, x, y + r);
        path.quadTo(x, y, x - r, y);
        path.quadTo(x, y, x, y - r);
        canvas.drawPath(path, Shapes.fill(color));
    }

    private static void gold(Canvas canvas) {
        Paint paint = Shapes.line(0xFFFFFFFF, 2);
        paint.setShader(new LinearGradient(-26, -26, 26, 26, new int[] {0xFF8F6A2C, 0xFFF3D592, 0xFFB98A3E, 0xFFF7E0A8, 0xFF94702F}, null,
                Shader.TileMode.CLAMP));
        canvas.drawPath(edge(3), paint);
        Random random = new Random(5);
        float[][] cracks = {{24.6f, -6, 13, -14, 1.7f}, {17, -11.4f, 15, -24.6f, 1.2f}, {13, -14, 5, -13, 1},
            {-24.6f, 8, -15, 13.5f, 1.7f}, {-17, 12, -13, 24.6f, 1.2f}, {-15, 13.5f, -9, 12, 1}};
        for (float[] at : cracks) {
            Sash.crack(canvas, at[0], at[1], at[2], at[3], at[4], paint, random);
        }
    }

    /** The photo stands inside a shrine gate. */
    private static void gate(Canvas canvas) {
        int red = 0xFFD9532F, shaded = 0xFF9C3417;
        for (int side = -1; side <= 1; side += 2) {
            Path pillar = new Path();
            pillar.moveTo(side * 23.4f, -23);
            pillar.lineTo(side * 26.2f, -23);
            pillar.lineTo(side * 28, 27);
            pillar.lineTo(side * 24.4f, 27);
            pillar.close();
            canvas.drawPath(pillar, Shapes.fill(red));
            canvas.drawRect(Math.min(side * 24, side * 28.6f), 24.4f, Math.max(side * 24, side * 28.6f), 28, Shapes.fill(0xFF2A2422));
        }
        canvas.drawRect(-29, -18.4f, 29, -15.4f, Shapes.fill(shaded));
        canvas.drawRect(-2, -23, 2, -15.4f, Shapes.fill(shaded));
        canvas.drawPath(Shapes.lintel(0, -22, 30, 3.2f, 1.3f), Shapes.fill(red));
        canvas.drawPath(Shapes.lintel(0, -25, 30, 1.8f, 1.6f), Shapes.fill(0xFF3A2F2C));
    }

    private static void fireworks(Canvas canvas) {
        PathMeasure edge = new PathMeasure(edge(2.4f), true);
        float[] at = new float[2], way = new float[2], reach = {4.4f, 1.4f, 2.6f};
        int rays = 60;
        for (int i = 0; i < rays; i++) {
            edge.getPosTan(edge.getLength() * i / rays, at, way);
            float end = reach[i % 3];
            int color = i % 2 == 0 ? 0xFFF2B36A : 0xFFE4708A;
            canvas.drawLine(at[0], at[1], at[0] + way[1] * end * 0.7f, at[1] - way[0] * end * 0.7f, Shapes.line(color, 1));
            if (i % 3 == 0) {
                canvas.drawCircle(at[0] + way[1] * end, at[1] - way[0] * end, 0.75f, Shapes.fill(color));
            }
        }
    }

    private static void leaves(Canvas canvas) {
        int light = 0xFF8CCBA4;
        Path band = edge(5.4f);
        band.op(edge(1.6f), Path.Op.DIFFERENCE);
        canvas.drawPath(band, Shapes.fill(0xFF1B3A29));
        canvas.save();
        canvas.clipPath(band);
        Shapes.leaves(canvas, -30, -32, 30, 32, 10, Shapes.line(light, 0.7f));
        canvas.restore();
        canvas.drawPath(edge(5.4f), Shapes.line(light, 1));
        canvas.drawPath(edge(1.6f), Shapes.line(light, 0.8f));
    }

    /** A thin line all around and a strong one at the corners, like a joined wooden frame. */
    private static void lattice(Canvas canvas) {
        Path corners = new Path();
        for (int i = 0; i < 4; i++) {
            float x = i % 2 == 0 ? -SIDE : 10, y = i < 2 ? -SIDE : 10;
            corners.addRect(x, y, x + SIDE - 10, y + SIDE - 10, Path.Direction.CW);
        }
        canvas.drawPath(edge(2.6f), Shapes.line(0xFF56606C, 0.9f));
        canvas.save();
        canvas.clipPath(corners);
        canvas.drawPath(edge(5), Shapes.line(0xFFC5CFDB, 1.7f));
        canvas.restore();
    }
}
