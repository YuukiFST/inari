package inari;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.WeakHashMap;

/** Draws the app's filter chips as plain words, over the chips themselves, which stay under it unseen and take the taps. */
final class Words extends View implements ViewTreeObserver.OnPreDrawListener {
    private static final int ADD = 0x7f0b1105;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ViewGroup chips;
    private final Icon add;
    private final HashMap<String, String> names = new HashMap<>();  // finding one walks every field of the chip
    private final WeakHashMap<View, String> said = new WeakHashMap<>();
    private int state;
    Fold fold;  // when a circle is alone in the list, the first word is not what the list shows

    Words(Context context, ViewGroup chips) {
        super(context);
        this.chips = chips;
        add = new Icon(Icon.ADD, Look.dp(this, 18), Look.MUTED);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(this);
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onPreDraw() {
        int now = chips.getChildCount();
        for (int i = 0; i < chips.getChildCount(); i++) {
            View chip = chips.getChildAt(i);
            if (chip.isDirty() || !said.containsKey(chip)) {  // only then can its words have changed
                said.put(chip, String.valueOf(chip.createAccessibilityNodeInfo().getContentDescription()));
            }
            now = 31 * now + chip.getLeft() + 7 * chip.getWidth() + (chip.isSelected() ? 1 : 0) + said.get(chip).hashCode();
        }
        now = 31 * now + (alone() ? 1 : 0);
        if (now != state) {
            state = now;
            invalidate();
        }
        return true;
    }

    private boolean alone() {
        return fold != null && !fold.circle().isEmpty();
    }

    /** "All", which is on the screen only while the words are at their start. */
    private boolean first(View chip) {
        return chip == chips.getChildAt(0) && !chips.canScrollHorizontally(-1);
    }

    /** A tap on "All" also brings back the chats that a circle left out. Every other tap goes through to the chips. */
    @Override
    @SuppressLint("ClickableViewAccessibility")
    public boolean onTouchEvent(MotionEvent event) {
        View all = chips.getChildAt(0);
        if (!alone() || all == null || !first(all) || event.getX() > all.getRight()) {
            return false;
        }
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            fold.choose(fold.circle());
            if (!all.isSelected()) {
                all.performClick();
            }
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float dp = getResources().getDisplayMetrics().density;
        for (int i = 0; i < chips.getChildCount(); i++) {
            View chip = chips.getChildAt(i);
            float x = chip.getLeft() - 12 * dp;  // the first word starts on the margin of the list
            if (chip.getId() == ADD) {
                add.setBounds(chip.getLeft(), 0, chip.getRight(), getHeight());
                add.draw(canvas);
                continue;
            }
            String[] parts = String.valueOf(said.get(chip)).split(",");
            String text = names.get(parts[0]);
            if (text == null) {
                text = label(chip, parts[0]);
                names.put(parts[0], text);
            }
            String count = parts.length > 1 ? parts[1].trim() : "";
            boolean on = chip.isSelected() && !(alone() && first(chip));
            if (text != null) {
                paint.setTypeface(on ? Look.strong(getContext()) : Look.regular(getContext()));
                paint.setColor(on ? Look.WHITE : Look.MUTED);
                paint.setTextSize(15 * dp);
                float line = (getHeight() - paint.ascent() - paint.descent()) / 2;
                x += 12 * dp;
                canvas.drawText(text, x, line, paint);
                if (!count.isEmpty() && Character.isDigit(count.charAt(0))) {
                    x += paint.measureText(text) + 5 * dp;
                    paint.setTextSize(13 * dp);
                    paint.setColor(Look.WHITE);
                    canvas.drawText(count, x, line, paint);
                }
            }
        }
    }

    /** The word on a chip. Its description says "Unread filter": the word is the text of the chip found inside it. */
    private static String label(View chip, String said) {
        String best = null;
        try {
            for (Field field : chip.getClass().getFields()) {
                if (field.getType() == String.class) {
                    String text = (String) field.get(chip);
                    if (text != null && !text.isEmpty() && said.contains(text) && (best == null || text.length() < best.length())) {
                        best = text;
                    }
                }
            }
        } catch (Exception ignored) {  // the description is close enough
        }
        return best == null ? said : best;
    }
}
