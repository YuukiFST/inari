package inari;

import android.graphics.ColorFilter;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;

/** The place to write a message: one capsule over the wallpaper, with the white button inside it. */
final class Field {
    private static final int FOOTER = 0x7f0b19d2, CAPSULE = 0x7f0b1524, ROW = 0x7f0b4632, INPUT = 0x7f0b22b6, LINE = 0x7f0b22b8;
    private static final int ENTRY = 0x7f0b1688, EMOJI = 0x7f0b159c, ATTACH = 0x7f0b5cb0, QUOTE = 0x7f0b37c8;
    private static final int BUTTONS = 0x7f0b09c0, ACTION = 0x7f0b106f;
    private static final int FILL = 0xFF161616, EDGE = 0x14FFFFFF, SOFT = 0xFFA8A8A8, CURSOR = 0xFFE4502E;
    /** Room around the white circle, in dp. The finger still has the whole 48. */
    private static final float INSET = 6;

    private View capsule, row, input, buttons, action, emoji, attach;
    private ViewGroup line;
    private GradientDrawable shape, cursor;
    private Drawable dyed;
    private ColorFilter own;
    private Motif worn, dye;

    void sync(View header, ViewGroup send, boolean look, Motif motif) {
        if (look && (capsule == null || !capsule.isAttachedToWindow())) {
            find(header.getRootView().findViewById(CAPSULE));
        }
        if (capsule == null) {
            return;
        }
        for (View view = capsule; view.getId() != FOOTER;) {
            view = (View) view.getParent();
            clear(view);
        }
        if (capsule.getBackground() != shape) {
            capsule.setBackground(shape);
        }
        if (motif != worn) {
            worn = motif;
            shape.setColor(motif == null ? FILL : Shapes.mix(FILL, motif.to, 0.6f));
            shape.setStroke(Math.max(1, Look.dp(capsule, 0.6f)), motif == null ? EDGE : Shapes.alpha(motif.accent, 0.4f));
            if (cursor != null) {
                cursor.setColor(motif == null ? CURSOR : motif.accent);
            }
        }
        margins(capsule, 10, 4, 10, 8);
        clear(input);
        pad(row, 4, 0);
        View quote = input.findViewById(QUOTE);
        pad(input, 0, quote != null && quote.getVisibility() == View.VISIBLE ? 4 : 0);
        margins(buttons, 0, 0, 0, 0);
        margins(action, 0, 0, 0, 0);
        if (send != null) {
            Drawable circle = send.getBackground();
            if (circle != null && !(circle instanceof InsetDrawable)) {
                send.setBackground(new InsetDrawable(circle, Look.dp(send, INSET)));
            }
            dye(send, motif);
            if (send.getElevation() != 0) {
                send.setElevation(0);
            }
        }
        if (attach instanceof ImageView && !(((ImageView) attach).getDrawable() instanceof Icon)) {
            ((ImageView) attach).setImageDrawable(new Icon(Icon.ADD, Look.dp(attach, 24), SOFT));
        }
    }

    /** Colours the button, which gets a new background from the app now and then. */
    private void dye(View send, Motif motif) {
        Drawable button = send.getBackground();
        if (button == null || button == dyed && motif == dye) {
            return;
        }
        if (button != dyed) {
            Drawable circle = button instanceof InsetDrawable ? ((InsetDrawable) button).getDrawable() : button;
            own = circle == null ? null : circle.getColorFilter();  // the app makes it white this way
        }
        if (motif != null) {
            button.setColorFilter(new PorterDuffColorFilter(motif.accent, PorterDuff.Mode.SRC_IN));
        } else if (button == dyed) {
            button.setColorFilter(own);
        }
        send.invalidate();  // the circle inside the inset lost its way to the view when it was wrapped
        dyed = button;
        dye = motif;
    }

    /** The mod has other layouts for this field; only the default one, with all of these parts, is redrawn. */
    private void find(View found) {
        capsule = null;
        if (found == null) {
            return;
        }
        row = found.findViewById(ROW);
        input = found.findViewById(INPUT);
        buttons = found.findViewById(BUTTONS);
        action = found.findViewById(ACTION);
        attach = found.findViewById(ATTACH);
        emoji = found.findViewById(EMOJI);
        View inside = found.findViewById(LINE), entry = found.findViewById(ENTRY);
        if (row == null || input == null || buttons == null || action == null || attach == null || emoji == null
                || !(entry instanceof EditText) || entry.getParent() != inside || attach.getParent() != inside
                || emoji.getParent() != inside || row.getParent() != found) {
            return;
        }
        View above = found;
        while (above != null && above.getId() != FOOTER) {
            above = above.getParent() instanceof View ? (View) above.getParent() : null;
        }
        if (above == null) {
            return;
        }
        line = (ViewGroup) inside;
        capsule = found;
        GradientDrawable round = new GradientDrawable();
        round.setCornerRadius(Look.dp(found, 24));
        round.setColor(FILL);
        round.setStroke(Math.max(1, Look.dp(found, 0.6f)), EDGE);
        shape = round;
        worn = null;
        if (line.indexOfChild(attach) > line.indexOfChild(entry)) {  // add first, then the text, then the emojis
            line.removeView(attach);
            line.addView(attach, 0);
        }
        if (line.indexOfChild(emoji) < line.indexOfChild(entry)) {
            line.removeView(emoji);
            line.addView(emoji, line.indexOfChild(entry) + 1);
        }
        if (Build.VERSION.SDK_INT >= 29) {
            cursor = new GradientDrawable();
            cursor.setSize(Look.dp(found, 2), 0);
            cursor.setCornerRadius(Look.dp(found, 1));
            cursor.setColor(CURSOR);
            ((EditText) entry).setTextCursorDrawable(cursor);
        }
    }

    private static void clear(View view) {
        if (view.getBackground() != null) {
            view.setBackground(null);
        }
    }

    private static void pad(View view, float left, float top) {
        int x = Look.dp(view, left), y = Look.dp(view, top);
        if (view.getPaddingLeft() != x || view.getPaddingTop() != y || view.getPaddingRight() != 0 || view.getPaddingBottom() != 0) {
            view.setPadding(x, y, 0, 0);
        }
    }

    private static void margins(View view, float left, float top, float right, float bottom) {
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (!(params instanceof ViewGroup.MarginLayoutParams)) {
            return;
        }
        ViewGroup.MarginLayoutParams room = (ViewGroup.MarginLayoutParams) params;
        int l = Look.dp(view, left), t = Look.dp(view, top), r = Look.dp(view, right), b = Look.dp(view, bottom);
        if (room.leftMargin != l || room.topMargin != t || room.rightMargin != r || room.bottomMargin != b) {
            room.setMargins(l, t, r, b);
            view.setLayoutParams(room);
        }
    }
}
