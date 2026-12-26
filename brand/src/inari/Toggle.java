package inari;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Checkable;

/** The switch of every setting: white when on. The row under it takes the tap. */
public final class Toggle extends View implements Checkable {
    private static final ArgbEvaluator MIX = new ArgbEvaluator();

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ValueAnimator move;
    private boolean on;
    private float place;

    public Toggle(Context context) {
        super(context);
    }

    public Toggle(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(int width, int height) {
        setMeasuredDimension(Look.dp(this, 38), Look.dp(this, 23));
    }

    @Override
    public boolean isChecked() {
        return on;
    }

    @Override
    public void toggle() {
        setChecked(!on);
    }

    @Override
    public void setChecked(boolean checked) {
        if (checked == on) {
            return;
        }
        on = checked;
        if (move != null) {
            move.cancel();
        }
        float end = on ? 1 : 0;
        if (!isLaidOut() || !isShown()) {
            place = end;
            invalidate();
            return;
        }
        move = ValueAnimator.ofFloat(place, end).setDuration(130);
        move.setInterpolator(new DecelerateInterpolator(2));
        move.addUpdateListener(frame -> {
            place = (float) frame.getAnimatedValue();
            invalidate();
        });
        move.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float dp = getResources().getDisplayMetrics().density, height = getHeight(), width = getWidth();
        paint.setColor((int) MIX.evaluate(place, 0xFF2B2B2B, Look.WHITE));
        canvas.drawRoundRect(0, 0, width, height, height / 2, height / 2, paint);
        paint.setColor((int) MIX.evaluate(place, 0xFF8D8D8D, Look.INK));
        float radius = 8.5f * dp, edge = 3 * dp + radius;
        canvas.drawCircle(edge + (width - 2 * edge) * place, height / 2, radius, paint);
    }
}
