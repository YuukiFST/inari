package inari;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** One of the live blocks of the settings: white when on, with the state in words. */
final class Tile extends View {
    private static final ArgbEvaluator MIX = new ArgbEvaluator();

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Icon icon;
    private final String name;
    private String state = "";
    private boolean on;
    private float light;

    Tile(Context context, int kind, String name, Runnable tap) {
        super(context);
        this.name = name;
        icon = new Icon(kind, Look.dp(this, 21), Look.WHITE);
        setOnClickListener(view -> tap.run());
        Look.press(this);
    }

    void show(boolean now, String words) {
        if (now == on && words.equals(state)) {
            return;
        }
        state = words;
        setContentDescription(name + ", " + state);
        invalidate();
        if (now != on) {
            on = now;
            if (!isLaidOut()) {
                light = on ? 1 : 0;
                return;
            }
            ValueAnimator change = ValueAnimator.ofFloat(light, on ? 1 : 0).setDuration(140);
            change.setInterpolator(new DecelerateInterpolator(2));
            change.addUpdateListener(frame -> {
                light = (float) frame.getAnimatedValue();
                invalidate();
            });
            change.start();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float dp = getResources().getDisplayMetrics().density, round = 18 * dp, side = 14 * dp;
        paint.setColor((int) MIX.evaluate(light, 0xF0161616, Look.WHITE));
        canvas.drawRoundRect(0, 0, getWidth(), getHeight(), round, round, paint);
        int ink = (int) MIX.evaluate(light, Look.WHITE, Look.INK);
        paint.setColor(ink);
        paint.setTypeface(Look.strong(getContext()));
        paint.setTextSize(15 * dp);
        canvas.drawText(name, side, 27 * dp, paint);
        paint.setColor((int) MIX.evaluate(light, 0xFF9A9A9A, 0xFF565656));
        paint.setTypeface(Look.regular(getContext()));
        paint.setTextSize(12.5f * dp);
        canvas.drawText(state, side, getHeight() - 14 * dp, paint);
        icon.state(ink, false);
        int size = Look.dp(this, 21), right = getWidth() - Look.dp(this, 12), top = Look.dp(this, 11);
        icon.setBounds(right - size, top, right, top + size);
        icon.draw(canvas);
    }
}
