package inari;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.Shader;

/** The motifs made for two: paper hearts, roses, a pair of swans, a heart of stars and two joined rings. Measures as in Sash and Rim. */
final class Love {
    /** The outline of the heart that the stars draw, one unit from the middle to a side. */
    private static final float[][] HEART = {{0, -0.42f}, {0.34f, -0.86f}, {0.84f, -0.8f}, {1.05f, -0.28f}, {0.82f, 0.24f}, {0.4f, 0.64f},
        {0, 1}, {-0.46f, 0.6f}, {-0.86f, 0.2f}, {-1.04f, -0.3f}, {-0.8f, -0.82f}, {-0.3f, -0.84f}};

    private Love() {}

    static void banner(Canvas canvas, Motif motif, float w, float h) {
        switch (motif) {
            case HEARTS:
                hearts(canvas, w);
                break;
            case ROSES:
                roses(canvas, w, h);
                break;
            case SWANS:
                lake(canvas, w - 74, h);
                break;
            case STARS:
                stars(canvas, w - 62, h * 0.48f, w, h);
                break;
            default:
                rings(canvas, w - 60, h * 0.55f);
        }
    }

    static void rim(Canvas canvas, Motif motif) {
        switch (motif) {
            case HEARTS:
                canvas.drawPath(Rim.edge(3), Shapes.line(0xFFE07A90, 1.4f));
                heart(canvas, 9, -25.4f, 3.2f, -12, 0xFFF3A3B3, 0xFFD96C84);
                heart(canvas, 26, -8.5f, 3.4f, 22, 0xFFF3A3B3, 0xFFD96C84);
                heart(canvas, 20, -20.5f, 7, 12, 0xFFF27C93, 0xFFCB4D69);
                heart(canvas, -23.4f, 22.4f, 4.6f, -14, 0xFFF27C93, 0xFFCB4D69);
                break;
            case ROSES:
                roseRim(canvas);
                break;
            case SWANS:
                canvas.drawPath(Rim.edge(3), Shapes.line(0xFFE6C9D6, 1.4f));
                canvas.save();
                canvas.clipPath(Rim.edge(3.7f));
                canvas.drawRect(-26, 23, 26, 27, Shapes.fill(0xFF4C3A52));
                canvas.restore();
                heart(canvas, 0, 16, 2.6f, 0, 0xFFF0859B, 0xFFD25A75);
                swans(canvas, 0, 23, 8.2f, 0xFFFBF3F6, 0xFFD9BFCB, 0xFFE8895C);
                break;
            case STARS:
                starRim(canvas);
                break;
            default:
                ringRim(canvas);
        }
    }

    static Path heart(float r) {
        Path path = new Path();
        half(path, r, -1);
        half(path, r, 1);
        return path;
    }

    private static void half(Path path, float r, int side) {
        path.moveTo(0, -0.4f * r);
        path.cubicTo(side * 0.24f * r, -1.02f * r, side * 1.16f * r, -0.98f * r, side * 1.1f * r, -0.18f * r);
        path.cubicTo(side * 1.04f * r, 0.36f * r, side * 0.36f * r, 0.66f * r, 0, r);
        path.close();
    }

    /** A heart cut from paper and folded in the middle, so that one half is in the shade. */
    static void heart(Canvas canvas, float x, float y, float r, float turn, int light, int shade) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(turn);
        canvas.drawPath(heart(r), Shapes.fill(light));
        Path fold = new Path();
        half(fold, r, 1);
        canvas.drawPath(fold, Shapes.fill(shade));
        canvas.restore();
    }

    /** Paper hearts that hang from threads. */
    private static void hearts(Canvas canvas, float w) {
        float[][] all = {{22, 33, 9.5f, 8}, {50, 17, 6.5f, -10}, {74, 36, 11, -6}, {104, 14, 5.5f, 12}, {126, 30, 7.5f, 6}, {154, 19, 5, -12},
            {178, 37, 5.5f, 8}, {204, 12, 3.6f, -8}};
        for (float[] one : all) {
            boolean near = one[2] > 6;
            canvas.drawLine(w - one[0], -2, w - one[0], one[1] - one[2] * 0.4f, Shapes.line(0xFF6B3645, 0.8f));
            heart(canvas, w - one[0], one[1], one[2], one[3], near ? 0xFFAA3B53 : 0xFF87374A, near ? 0xFF8F2C44 : 0xFF6C2A3B);
        }
    }

    /** A rose from above: each petal wraps the next one, smaller and turned, down to the bud. */
    static void rose(Canvas canvas, float x, float y, float r, int dark, int light, int line) {
        int turns = 11;
        for (int i = 0; i < 5; i++) {  // the open petals around
            double way = Math.toRadians(i * 72 + 20);
            float px = x + (float) Math.cos(way) * r * 0.46f, py = y + (float) Math.sin(way) * r * 0.46f;
            canvas.drawCircle(px, py, r * 0.56f, Shapes.fill(dark));
            canvas.drawCircle(px, py, r * 0.56f, Shapes.line(line, r * 0.035f));
        }
        for (int i = 0; i < turns; i++) {
            float part = i / (float) turns, size = r * (0.8f - 0.68f * part), away = r * 0.17f * (1 - part);
            double way = Math.toRadians(i * 137.5);
            float px = x + (float) Math.cos(way) * away, py = y + (float) Math.sin(way) * away;
            canvas.drawCircle(px, py, size, Shapes.fill(mix(dark, light, part)));
            canvas.drawCircle(px, py, size, Shapes.line(line, r * 0.04f));
        }
    }

    private static int mix(int from, int to, float part) {
        int color = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int a = from >> shift & 255, b = to >> shift & 255;
            color = color << 8 | Math.round(a + (b - a) * part);
        }
        return color;
    }

    private static void roses(Canvas canvas, float w, float h) {
        int leaf = 0xFF29452F, shaded = 0xFF1F3625, vein = 0xFF426B4C;
        Shapes.leaf(canvas, w - 92, h * 0.74f, 34, -72, leaf, vein);
        Shapes.leaf(canvas, w - 84, h * 0.5f, 30, -34, shaded, vein);
        Shapes.leaf(canvas, w - 40, h * 0.3f, 28, 8, leaf, vein);
        Shapes.leaf(canvas, w - 86, h * 0.86f, 30, -112, shaded, vein);
        Shapes.leaf(canvas, w - 10, h * 0.4f, 24, 30, shaded, vein);
        rose(canvas, w - 14, h * 0.9f, 18, 0xFF6A1428, 0xFF9C2E45, 0xFF420A18);
        rose(canvas, w - 72, h * 0.72f, 20, 0xFF6A1428, 0xFFA83450, 0xFF420A18);
        rose(canvas, w - 36, h * 0.44f, 23, 0xFF7C1A30, 0xFFAB3854, 0xFF480C1C);
        Shapes.leaf(canvas, w - 128, h * 0.42f, 15, -60, shaded, vein);
        rose(canvas, w - 124, h * 0.38f, 8, 0xFF5E1425, 0xFF8E2C42, 0xFF3A0915);
        for (float[] petal : new float[][] {{150, 0.76f, 6, 60}, {174, 0.34f, 5, 120}, {206, 0.7f, 4.4f, 30}}) {
            Shapes.petal(canvas, w - petal[0], h * petal[1], petal[2], petal[3], 0xFF7C2238);
        }
    }

    private static void roseRim(Canvas canvas) {
        int leaf = 0xFF4A8058, shaded = 0xFF35613F, vein = 0xFF7DB08A;
        canvas.drawPath(Rim.edge(3), Shapes.line(0xFFDDB878, 1.3f));
        Shapes.leaf(canvas, -8, -25, 10, 84, leaf, vein);
        Shapes.leaf(canvas, -25, -8, 10, 186, leaf, vein);
        Shapes.leaf(canvas, -16, -18, 13, 122, shaded, vein);
        Shapes.leaf(canvas, -18, -16, 13, 150, shaded, vein);
        rose(canvas, -9.5f, -24.4f, 4.6f, 0xFFB92F4C, 0xFFF08CA0, 0xFF74142A);
        rose(canvas, -24.4f, -9.5f, 4.6f, 0xFFB92F4C, 0xFFF08CA0, 0xFF74142A);
        rose(canvas, -20, -20, 8.6f, 0xFFA81F3C, 0xFFEE6A84, 0xFF640F22);
    }

    /** Two swans face to face: their necks draw a heart. They float on y. */
    private static void swans(Canvas canvas, float x, float y, float r, int color, int shade, int beak) {
        for (int side = -1; side <= 1; side += 2) {
            canvas.save();
            canvas.translate(x, y);
            canvas.scale(-side * r, r);
            Path body = new Path();
            body.moveTo(-0.34f, 0.12f);
            body.cubicTo(-0.24f, -0.3f, -0.7f, -0.44f, -1.05f, -0.4f);
            body.cubicTo(-1.4f, -0.62f, -1.85f, -0.5f, -2.25f, -0.78f);
            body.cubicTo(-2.2f, -0.2f, -1.9f, 0.34f, -1.25f, 0.36f);
            body.cubicTo(-0.8f, 0.38f, -0.44f, 0.36f, -0.34f, 0.12f);
            canvas.drawPath(body, Shapes.fill(color));
            Path neck = new Path();
            neck.moveTo(-0.62f, 0.02f);
            neck.cubicTo(-0.16f, -0.42f, -1.02f, -0.72f, -0.94f, -1.2f);
            neck.cubicTo(-0.86f, -1.66f, -0.36f, -1.62f, -0.22f, -1.24f);
            canvas.drawPath(neck, Shapes.line(color, 0.2f));
            canvas.drawCircle(-0.25f, -1.28f, 0.145f, Shapes.fill(color));
            Path bill = new Path();
            bill.moveTo(-0.3f, -1.14f);
            bill.lineTo(-0.12f, -1.24f);
            bill.lineTo(-0.02f, -0.94f);
            bill.close();
            canvas.drawPath(bill, Shapes.fill(beak));
            Path wing = new Path();
            wing.moveTo(-0.78f, -0.12f);
            wing.cubicTo(-1.1f, 0.2f, -1.6f, 0.06f, -1.98f, -0.4f);
            wing.moveTo(-1.02f, -0.18f);
            wing.cubicTo(-1.3f, 0, -1.6f, -0.12f, -1.84f, -0.42f);
            canvas.drawPath(wing, Shapes.line(shade, 0.055f));
            canvas.restore();
        }
    }

    private static void lake(Canvas canvas, float x, float h) {
        float water = h * 0.74f;
        canvas.drawCircle(x, h * 0.42f, 38, Shapes.fill(0x14E9B4C6));
        canvas.drawCircle(x, h * 0.42f, 29, Shapes.fill(0x1CE9B4C6));
        canvas.drawRect(x - 52, water, x + 80, h, Shapes.fill(0xFF241726));
        for (float[] line : new float[][] {{-62, 3, 58}, {-40, 7.5f, -8}, {6, 7.5f, 66}, {-96, 7.5f, -58}, {-20, 11.5f, 34}, {-120, 3, -80}}) {
            canvas.drawLine(x + line[0], water + line[1], x + line[2], water + line[1], Shapes.line(0xFF5E4359, 1));
        }
        heart(canvas, x, water - 16, 4.4f, 0, 0xFF9E4059, 0xFF802F48);
        swans(canvas, x, water, 19, 0xFF725C68, 0xFF5B4653, 0xFF8C4A33);
        for (float[] star : new float[][] {{-70, 9, 3}, {-96, 22, 2}, {-128, 12, 2.4f}, {54, 10, 2.4f}}) {
            Rim.spark(canvas, x + star[0], star[1], star[2], 0xFF765A69);
        }
    }

    /** A constellation that is not on any map. */
    private static void stars(Canvas canvas, float x, float y, float w, float h) {
        java.util.Random random = new java.util.Random(14);
        for (int i = 0; i < 26; i++) {
            canvas.drawCircle(w - random.nextFloat() * 220, random.nextFloat() * h, 0.4f + random.nextFloat() * 0.6f, Shapes.fill(0xFF665C84));
        }
        canvas.drawPath(place(heart(24), x, y), Shapes.fill(0x24D98CB3));
        Paint line = Shapes.line(0xFF7B5676, 0.9f);
        for (int i = 0; i < HEART.length; i++) {
            float[] from = HEART[i], to = HEART[(i + 1) % HEART.length];
            canvas.drawLine(x + from[0] * 22, y + from[1] * 22, x + to[0] * 22, y + to[1] * 22, line);
        }
        for (int i = 0; i < HEART.length; i++) {
            Rim.spark(canvas, x + HEART[i][0] * 22, y + HEART[i][1] * 22, i % 3 == 0 ? 5 : 3, 0xFF7A5775);
            canvas.drawCircle(x + HEART[i][0] * 22, y + HEART[i][1] * 22, i % 3 == 0 ? 1.5f : 1, Shapes.fill(0xFF7A5775));
        }
        Paint tail = Shapes.line(0xFFFFFFFF, 1.3f);  // a shooting star
        tail.setShader(new LinearGradient(w - 158, 14, w - 118, 26, 0x007A5775, 0xFF7A5775, Shader.TileMode.CLAMP));
        canvas.drawLine(w - 158, 14, w - 118, 26, tail);
        Rim.spark(canvas, w - 118, 26, 4, 0xFF7A5775);
    }

    private static Path place(Path path, float x, float y) {
        path.offset(x, y);
        return path;
    }

    private static void starRim(Canvas canvas) {
        PathMeasure edge = new PathMeasure(Rim.edge(3.4f), true);
        float[] at = new float[2], way = new float[2], off = {0.6f, -0.7f, 0.9f, -0.3f, 0.2f};
        int stars = 20;
        float[] x = new float[stars], y = new float[stars];
        for (int i = 0; i < stars; i++) {
            edge.getPosTan(edge.getLength() * i / stars, at, way);
            x[i] = at[0] + way[1] * off[i % 5];
            y[i] = at[1] - way[0] * off[i % 5];
        }
        for (int i = 0; i < stars; i++) {
            canvas.drawLine(x[i], y[i], x[(i + 1) % stars], y[(i + 1) % stars], Shapes.line(0xFFA98BC4, 0.8f));
        }
        for (int i = 0; i < stars; i++) {
            if (i % 4 == 0) {
                Rim.spark(canvas, x[i], y[i], 4, 0xFFFBEAF4);
            } else {
                canvas.drawCircle(x[i], y[i], 1.05f, Shapes.fill(0xFFF0CFE2));
            }
        }
        heart(canvas, 21, -21, 5.4f, 14, 0xFFF7A9C4, 0xFFE07FA3);
    }

    private static void rings(Canvas canvas, float x, float y) {
        int[] gold = {0xFF7B5D2C, 0xFF5D4520, 0xFF7B5D2C, 0xFF6B5026}, rose = {0xFF855747, 0xFF5E3A30, 0xFF855747, 0xFF6D4438};
        float r = 17, near = 12.5f;
        ring(canvas, x + near, y, r, rose, 0, 360);
        ring(canvas, x - near, y, r, gold, 0, 360);
        ring(canvas, x + near, y, r, rose, 200, 60);  // over the other one here and under it below, so they are joined
        gem(canvas, x - near, y - r - 1.5f, 5.4f, 0xFF5A6273, 0xFF586279, 0xFF5C626F);
        for (float[] star : new float[][] {{-46, -10, 4.6f}, {-62, 8, 2.8f}, {38, -16, 3.4f}, {-88, -4, 2.2f}, {-112, 10, 3}, {-132, -12, 2}}) {
            Rim.spark(canvas, x + star[0], y + star[1], star[2], 0xFF765E3B);
        }
    }

    private static void ring(Canvas canvas, float x, float y, float r, int[] tones, float from, float sweep) {
        Paint band = Shapes.line(0xFFFFFFFF, 4.2f), shine = Shapes.line(0x14FFFFFF, 0.8f);
        band.setStrokeCap(Paint.Cap.BUTT);
        shine.setStrokeCap(Paint.Cap.BUTT);
        band.setShader(new LinearGradient(x - r, y - r, x + r, y + r, tones, null, Shader.TileMode.CLAMP));
        canvas.drawArc(x - r, y - r, x + r, y + r, from, sweep, false, band);
        canvas.drawArc(x - r - 1, y - r - 1, x + r + 1, y + r + 1, Math.max(from, 190), Math.min(sweep, 70), false, shine);
    }

    /** A cut stone that stands on y. */
    private static void gem(Canvas canvas, float x, float y, float r, int color, int shade, int light) {
        Path stone = new Path(), left = new Path(), top = new Path();
        stone.moveTo(x, y);
        stone.lineTo(x - r, y - r * 0.95f);
        stone.lineTo(x - r * 0.55f, y - r * 1.5f);
        stone.lineTo(x + r * 0.55f, y - r * 1.5f);
        stone.lineTo(x + r, y - r * 0.95f);
        stone.close();
        canvas.drawPath(stone, Shapes.fill(color));
        left.moveTo(x, y);
        left.lineTo(x + r, y - r * 0.95f);
        left.lineTo(x + r * 0.36f, y - r * 0.95f);
        left.close();
        canvas.drawPath(left, Shapes.fill(shade));
        top.moveTo(x - r * 0.36f, y - r * 0.95f);
        top.lineTo(x, y - r * 1.5f);
        top.lineTo(x + r * 0.36f, y - r * 0.95f);
        top.close();
        canvas.drawPath(top, Shapes.fill(light));
    }

    /** Two rings, one gold and one rose gold, turned against each other and joined over the photo by a stone. */
    private static void ringRim(Canvas canvas) {
        int[][] tones = {{0xFFB08038, 0xFFF9E2A6, 0xFFC2913F, 0xFFF3D38C}, {0xFFB9705E, 0xFFFAD3C6, 0xFFC98471, 0xFFF3BFB0}};
        for (int i = 0; i < 2; i++) {
            canvas.save();
            canvas.rotate(i == 0 ? 4.5f : -4.5f);
            Paint band = Shapes.line(0xFFFFFFFF, 1.7f);
            band.setShader(new LinearGradient(-26, -26, 26, 26, tones[i], null, Shader.TileMode.CLAMP));
            canvas.drawPath(Rim.edge(3.6f), band);
            canvas.restore();
        }
        gem(canvas, 0, -21.4f, 4.6f, 0xFFC9DDF5, 0xFF8FAFD6, 0xFFFFFFFF);
        Rim.spark(canvas, 9.5f, -26, 3, 0xFFFFF3D6);
        Rim.spark(canvas, -23, 24, 3.6f, 0xFFFFF3D6);
    }
}
