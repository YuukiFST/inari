package inari;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Views one after the other, in as many lines as they need. */
final class Flow extends ViewGroup {
    private final int gap;

    Flow(Context context, int gap) {
        super(context);
        this.gap = gap;
    }

    @Override
    protected void onMeasure(int width, int height) {
        measureChildren(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(width) - getPaddingStart() - getPaddingEnd(), MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        setMeasuredDimension(MeasureSpec.getSize(width), place(MeasureSpec.getSize(width), false));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        place(right - left, true);
    }

    /** Returns the height that the views take. */
    private int place(int width, boolean move) {
        int x = getPaddingStart(), y = getPaddingTop(), tall = 0;
        boolean mirrored = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            int wide = child.getMeasuredWidth(), high = child.getMeasuredHeight();
            if (x > getPaddingStart() && x + wide > width - getPaddingEnd()) {
                x = getPaddingStart();
                y += tall + gap;
                tall = 0;
            }
            if (move) {
                int start = mirrored ? width - x - wide : x;
                child.layout(start, y, start + wide, y + high);
            }
            x += wide + gap;
            tall = Math.max(tall, high);
        }
        return y + tall + getPaddingBottom();
    }
}
