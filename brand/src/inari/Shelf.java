package inari;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import java.util.List;

/** The circles at the end of the row of filters. A tap leaves only that circle in the list, and another tap brings the others back. */
final class Shelf extends HorizontalScrollView {
    private final View filters;
    private final Fold fold;
    private final LinearLayout bar;
    private final Paint line = new Paint();
    private int version = -1;

    Shelf(View filters, Fold fold) {
        super(filters.getContext());
        this.filters = filters;
        this.fold = fold;
        line.setColor(Look.EDGE);
        setHorizontalScrollBarEnabled(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        setBackgroundColor(Look.INK);
        bar = new LinearLayout(getContext());
        bar.setPadding(Look.dp(this, 6), 0, Look.dp(this, 4), 0);
        addView(bar, new LayoutParams(-2, -1));
        ((FrameLayout) filters.getParent()).addView(this, new FrameLayout.LayoutParams(-2, -1, android.view.Gravity.END));
        if (words() != null) {
            words().fold = fold;
        }
    }

    private Words words() {
        Object words = filters.getTag(Strips.MARK);
        return words instanceof Words ? (Words) words : null;
    }

    /** Never more than half of the row, which the app's own filters need too. */
    @Override
    protected void onMeasure(int width, int height) {
        int most = MeasureSpec.getSize(width) / 2;
        super.onMeasure(MeasureSpec.makeMeasureSpec(most, MeasureSpec.AT_MOST), height);
    }

    /** Before each frame. */
    void look() {
        if (version != Kin.version) {
            version = Kin.version;
            List<Kin.Circle> circles = Kin.used();
            bar.removeAllViews();
            for (Kin.Circle circle : circles) {
                bar.addView(new Knob(circle), new LinearLayout.LayoutParams(Look.dp(this, 42), -1));
            }
            Look.show(this, !circles.isEmpty());
        }
        for (int i = 0; i < bar.getChildCount(); i++) {
            ((Knob) bar.getChildAt(i)).look();
        }
        int room = getVisibility() == VISIBLE ? getWidth() : 0;
        leave(filters, room);
        leave(words(), room);
    }

    private static void leave(View view, int room) {
        ViewGroup.MarginLayoutParams params = view == null ? null : (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        if (params != null && params.getMarginEnd() != room) {
            params.setMarginEnd(room);
            view.setLayoutParams(params);
        }
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        float x = getScrollX() + Look.dp(this, 1), half = Look.dp(this, 9), middle = getHeight() / 2f;
        canvas.drawRect(x, middle - half, x + Look.dp(this, 1), middle + half, line);
    }

    /** A given circle shows its icon; one that the owner named shows its first letter. */
    private final class Knob extends View {
        private final Kin.Circle circle;
        private final Icon icon;
        private final Paint letter = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean on;

        Knob(Kin.Circle circle) {
            super(Shelf.this.getContext());
            this.circle = circle;
            icon = circle.icon == Icon.TAG ? null : new Icon(circle.icon, Look.dp(this, 20), Look.MUTED);
            letter.setTextAlign(Paint.Align.CENTER);
            letter.setTextSize(Look.dp(this, 17));
            setContentDescription(circle.name);
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                setTooltipText(circle.name);
            }
            setOnClickListener(view -> fold.choose(circle.id));
            Look.press(this);
        }

        void look() {
            boolean now = fold.circle().equals(circle.id);
            if (now != on) {
                on = now;
                setSelected(on);
                invalidate();
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (icon != null) {
                icon.state(on ? circle.color : Look.MUTED, on);
                icon.setBounds(0, 0, getWidth(), getHeight());
                icon.draw(canvas);
                return;
            }
            letter.setTypeface(on ? Look.strong(getContext()) : Look.regular(getContext()));
            letter.setColor(on ? circle.color : Look.MUTED);
            String first = new String(Character.toChars(circle.name.codePointAt(0))).toUpperCase(java.util.Locale.getDefault());
            canvas.drawText(first, getWidth() / 2f, (getHeight() - letter.ascent() - letter.descent()) / 2, letter);
        }
    }
}
