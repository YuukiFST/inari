package inari;

import android.content.Context;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Checkable;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One line of a contact's page: what it is on the left, how it is set on the right. The app's rows are laid out again, not replaced. */
final class Line {
    private static final int HEIGHT = 44;
    /** With its START: a LinearLayout adds it to a gravity without one, takes the next call for a change and asks for a layout again. */
    private static final int ROW = Gravity.START | Gravity.CENTER_VERTICAL;
    private static final int INNER = 0x7f0b25b3, TEXTS = 0x7f0b25af, TITLE = 0x7f0b25b0, ICON = 0x7f0b25ac;
    /** Rows whose second text only explains the first one. The screen that they open says it again. */
    private static final int LOCK = 0x7f0b0cbf, ENCRYPTION = 0x7f0b1636;

    private Line() {}

    /** Lays out every row under this view. It sets only what differs, so it can run after each layout. */
    static void tidy(View view) {
        if (!(view instanceof ViewGroup) || view.getVisibility() == View.GONE) {
            return;
        }
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getId() == INNER && child instanceof LinearLayout) {
                row(group, (LinearLayout) child);
                return;
            }
        }
        for (int i = 0; i < group.getChildCount(); i++) {
            tidy(group.getChildAt(i));
        }
    }

    private static void row(ViewGroup row, LinearLayout inner) {
        flat(row, 0);
        flat(inner, Look.SIDE);
        inner.setGravity(ROW);
        Look.show(inner.findViewById(ICON), false);
        TextView title = inner.findViewById(TITLE);
        if (!(inner.findViewById(TEXTS) instanceof LinearLayout) || title == null) {
            return;
        }
        LinearLayout box = inner.findViewById(TEXTS);
        margins(box, 0, 0);
        flat(box, 0);
        if (box.getOrientation() != LinearLayout.HORIZONTAL) {
            box.setOrientation(LinearLayout.HORIZONTAL);
        }
        box.setGravity(ROW);
        int color = title.getCurrentTextColor();
        Look.text(title, 15, red(color) ? color : Look.WHITE, Look.regular(row.getContext()));
        margins(title, 0, 0);
        for (int i = 0; i < box.getChildCount(); i++) {
            View child = box.getChildAt(i);
            if (child != title && child instanceof TextView) {
                if (row.getId() == LOCK || row.getId() == ENCRYPTION) {
                    Look.show(child, false);
                } else {
                    value((TextView) child);
                }
            }
        }
    }

    private static void value(TextView value) {
        Look.text(value, 14, Look.MUTED, Look.regular(value.getContext()));
        if (value.getMaxLines() != 1) {
            value.setSingleLine(true);
            value.setEllipsize(TextUtils.TruncateAt.END);
        }
        value.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams place = (LinearLayout.LayoutParams) value.getLayoutParams();
        int gap = Look.dp(value, Look.GAP);
        if (place.weight != 1 || place.getMarginStart() != gap) {
            place.width = 0;
            place.weight = 1;
            place.topMargin = place.bottomMargin = 0;
            place.setMarginStart(gap);
            value.setLayoutParams(place);
        }
    }

    /** Blocking and reporting stay red. */
    private static boolean red(int color) {
        return (color >> 16 & 255) > (color >> 8 & 255) + 60;
    }

    /** The same for the rows of the mod: an icon, one or two texts and a switch, most of them without an id. */
    static void mod(ViewGroup card, int hint) {
        for (int i = 0; i < card.getChildCount(); i++) {
            if (!(card.getChildAt(i) instanceof LinearLayout)) {
                continue;
            }
            LinearLayout row = (LinearLayout) card.getChildAt(i);
            if (!(row.getChildAt(0) instanceof ImageView)) {
                mod(row, hint);
                continue;
            }
            flat(row, Look.SIDE);
            row.setGravity(ROW);
            Look.show(row.getChildAt(0), false);
            if (row.getChildAt(1) instanceof LinearLayout) {
                LinearLayout texts = (LinearLayout) row.getChildAt(1);
                margins(texts, 0, 0);
                for (int j = 0; j < texts.getChildCount(); j++) {
                    View text = texts.getChildAt(j);
                    if (text.getId() == hint) {
                        Look.show(text, false);
                    } else if (text instanceof TextView) {
                        Look.text((TextView) text, j == 0 ? 15 : 12, j == 0 ? Look.WHITE : Look.MUTED, Look.regular(row.getContext()));
                    }
                }
            }
        }
    }

    /** A row whose icon goes away and whose text starts at the margin. */
    static void button(View row, int icon, int text) {
        TextView title = row == null ? null : row.findViewById(text);
        if (title == null) {
            return;
        }
        flat(row, Look.SIDE);
        Look.show(row.findViewById(icon), false);
        Look.text(title, 15, Look.WHITE, Look.regular(row.getContext()));
        for (View view = title; view != row; view = (View) view.getParent()) {
            margins(view, 0, 0);
        }
    }

    /** How many switches are on under this view. */
    static int on(View view) {
        if (view.getVisibility() != View.VISIBLE) {
            return 0;
        }
        int count = view instanceof Checkable && ((Checkable) view).isChecked() ? 1 : 0;
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) {
            count += on(((ViewGroup) view).getChildAt(i));
        }
        return count;
    }

    /** A line of our own. Its second child is the value. */
    static LinearLayout make(Context context, String title) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(ROW);
        flat(row, Look.SIDE);
        TextView name = new TextView(context), value = new TextView(context);
        name.setText(title);
        Look.text(name, 15, Look.WHITE, Look.regular(context));
        Look.text(value, 14, Look.MUTED, Look.regular(context));
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(value);
        TypedValue ripple = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        row.setBackgroundResource(ripple.resourceId);
        return row;
    }

    /** The height of a line, and nothing above or below its content. */
    private static void flat(View view, int side) {
        int pad = Look.dp(view, side), height = Look.dp(view, HEIGHT);
        if (view.getPaddingStart() != pad || view.getPaddingEnd() != pad || view.getPaddingTop() != 0 || view.getPaddingBottom() != 0) {
            view.setPaddingRelative(pad, 0, pad, 0);
        }
        if (view.getMinimumHeight() != height) {
            view.setMinimumHeight(height);
        }
    }

    static void margins(View view, int start, int top) {
        if (!(view.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)) {
            return;
        }
        ViewGroup.MarginLayoutParams place = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        if (place.getMarginStart() != start || place.topMargin != top || place.bottomMargin != 0) {
            place.setMarginStart(start);
            place.topMargin = top;
            place.bottomMargin = 0;
            view.setLayoutParams(place);
        }
    }
}
