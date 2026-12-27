package inari;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

/** The heading of a circle in the chat list, over a heading of the app. A tap closes the circle or opens it. */
final class Title extends View {
    private static final int TEXT = 0x7f0b46bc, HEIGHT = 40, ICON = 16;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final FrameLayout row;
    private final TextView source;
    private final Icon fold = new Icon(Icon.DOWN, Look.dp(this, ICON), Look.MUTED);
    private CharSequence said;
    private String name = "", state = Fold.OPEN;
    private Kin.Circle circle;
    private Icon icon;

    private Title(FrameLayout row, TextView source) {
        super(row.getContext());
        this.row = row;
        this.source = source;
        row.addView(this, new FrameLayout.LayoutParams(-1, Look.dp(this, HEIGHT)));
    }

    /** One for this row, or null when the row is not a heading. */
    static Title of(View row) {
        View text = row instanceof FrameLayout ? row.findViewById(TEXT) : null;
        return text instanceof TextView ? new Title((FrameLayout) row, (TextView) text) : null;
    }

    /** Before each frame: the app may have given this row to a heading of its own. */
    void look() {
        CharSequence now = source.getText();
        if (now == said) {
            return;
        }
        said = now;
        String[] parts = now.toString().split(String.valueOf(Fold.MARK), -1);
        boolean ours = parts.length == 3;
        Look.show(this, ours);
        Look.show(row.getChildAt(0), !ours);
        Look.height(row, ours ? Look.dp(this, HEIGHT) : ViewGroup.LayoutParams.WRAP_CONTENT);
        if (!ours) {
            return;
        }
        name = parts[0];
        state = parts[2];
        circle = Kin.circle(parts[1]);
        icon = circle == null ? null : new Icon(circle.icon, Look.dp(this, ICON), circle.color);
        if (icon != null) {
            icon.state(circle.color, circle.icon == Icon.HEART);
        }
        boolean folds = !state.equals(Fold.FIXED) && !state.equals(Fold.EMPTY);
        setOnClickListener(folds ? view -> Kin.turn(parts[1]) : null);
        setClickable(folds);
        setContentDescription(state.isEmpty() || !folds ? name : name + ", " + state);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float dp = getResources().getDisplayMetrics().density, x = Look.SIDE * dp;
        int middle = getHeight() / 2 + Look.dp(this, 3), half = Look.dp(this, ICON / 2f);  // nearer to its own chats
        if (icon != null) {
            icon.setBounds((int) x, middle - half, (int) x + 2 * half, middle + half);
            icon.draw(canvas);
            x += 24 * dp;
        }
        boolean empty = state.equals(Fold.EMPTY);
        paint.setTypeface(empty ? Look.regular(getContext()) : Look.strong(getContext()));
        paint.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, 13, getResources().getDisplayMetrics()));
        paint.setColor(empty ? Look.MUTED : Look.SOFT);
        float line = middle - (paint.ascent() + paint.descent()) / 2;
        canvas.drawText(name, x, line, paint);
        if (empty || state.equals(Fold.FIXED)) {
            return;
        }
        if (!state.isEmpty()) {
            x += paint.measureText(name) + 7 * dp;
            paint.setTypeface(Look.regular(getContext()));
            paint.setColor(Look.MUTED);
            canvas.drawText(state, x, line, paint);
        }
        int end = getWidth() - Look.dp(this, Look.SIDE);
        fold.setBounds(end - 2 * half, middle - half, end, middle + half);
        canvas.save();
        if (!state.isEmpty()) {
            canvas.rotate(-90, end - half, middle);
        }
        fold.draw(canvas);
        canvas.restore();
    }
}
