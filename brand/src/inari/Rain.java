package inari;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.widget.FrameLayout;
import java.util.HashMap;
import java.util.Random;

/** Pieces of a motif that fall over a chat for a few seconds when it opens: petals, hearts, sparks. Touches go through, and it leaves by itself. */
final class Rain extends View {
    private static final int PIECES = 26, KINDS = 4;
    private static final long FALL_MS = 3400, SPREAD_MS = 1500, REST_MS = 6 * 3600_000L, SOON_MS = 600_000;
    /** When each chat had its last one. */
    private static final HashMap<String, Long> LAST = new HashMap<>();

    private final Bitmap[] sprites = new Bitmap[KINDS];
    private final float[] x = new float[PIECES], sway = new float[PIECES], spin = new float[PIECES], size = new float[PIECES], pace = new float[PIECES];
    private final long[] late = new long[PIECES];
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Matrix place = new Matrix();
    private long start;

    Rain(Context context, Motif motif) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        int side = Look.dp(this, 30);
        for (int i = 0; i < KINDS; i++) {
            sprites[i] = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
            int color = Shapes.mix(motif.accent, i % 2 == 0 ? 0xFFFFFFFF : motif.to, i == 0 ? 0.3f : 0.12f * i);
            float r = side * 0.36f;
            // A petal or a leaf grows upwards from its place, so it starts lower to stay in the middle.
            Scene.piece(new Canvas(sprites[i]), motif, side / 2f, side / 2f + (Scene.grows(motif) ? r * 0.6f : 0), r, 0, color, i);
        }
        Random random = new Random();
        for (int i = 0; i < PIECES; i++) {
            x[i] = (i + random.nextFloat()) / PIECES;
            sway[i] = random.nextFloat() * 6.28f;
            spin[i] = random.nextFloat() * 360 - 180;
            size[i] = 0.42f + random.nextFloat() * 0.58f;
            pace[i] = 0.85f + random.nextFloat() * 0.35f;
            late[i] = (long) (random.nextFloat() * SPREAD_MS);
        }
    }

    /** @param often whether today is the day of the two, when it falls again sooner */
    static void fall(View from, Motif motif, String chat, boolean often) {
        Long last = LAST.get(chat);
        long now = SystemClock.elapsedRealtime();
        if (last != null && now - last < (often ? SOON_MS : REST_MS) || Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) {
            return;
        }
        View content = from.getRootView().findViewById(android.R.id.content);
        if (content instanceof FrameLayout) {
            LAST.put(chat, now);
            ((FrameLayout) content).addView(new Rain(from.getContext(), motif), new FrameLayout.LayoutParams(-1, -1));
        }
    }

    /** The next opening of this chat has it again: its motif was changed. */
    static void again(String chat) {
        LAST.remove(chat);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = SystemClock.uptimeMillis();
        if (start == 0) {
            start = now;
        }
        if (fallen(canvas, now - start)) {
            post(() -> {
                if (getParent() instanceof FrameLayout) {
                    ((FrameLayout) getParent()).removeView(this);
                }
            });
        } else {
            postInvalidateOnAnimation();
        }
    }

    /** Draws the pieces where they are after this time. True when all of them are down. */
    boolean fallen(Canvas canvas, long after) {
        boolean down = true;
        float dp = getResources().getDisplayMetrics().density;
        for (int i = 0; i < PIECES; i++) {
            float part = (after - late[i]) * pace[i] / FALL_MS;
            down &= part >= 1;
            if (part <= 0 || part >= 1) {
                continue;
            }
            Bitmap sprite = sprites[i % KINDS];
            float half = sprite.getWidth() / 2f;
            place.setTranslate(-half, -half);
            place.postScale(size[i], size[i]);
            place.postRotate(spin[i] + part * spin[i] * 1.4f);
            place.postTranslate(x[i] * getWidth() + (float) Math.sin(sway[i] + part * 5) * 22 * dp, -half + part * (getHeight() * 0.9f + half));
            paint.setAlpha(Math.round(235 * Math.min(1, Math.min(part * 8, (1 - part) * 3))));
            canvas.drawBitmap(sprite, place, paint);
        }
        return down;
    }
}
