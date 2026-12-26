package inari;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The top of a contact's page: the photo from edge to edge, the name over it and one row of actions. */
final class Cover extends LinearLayout {
    private static final int BUTTON = 44, SMALL = 56, VOICE = 0x7f0b0135, ICON = 0x7f0b0177, LABEL = 0x7f0b017a;

    private final Paint photo = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint shade = new Paint(), letter = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final View space;
    private final LinearLayout actions;
    final TextView name, line;
    private Bitmap shown;
    private int height, shaded, drift;
    private boolean here;
    private CharSequence phone = "";
    private String offered = "";

    Cover(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setWillNotDraw(false);
        int side = Look.dp(this, Look.SIDE);
        space = new View(context);
        addView(space, new LayoutParams(-1, 0));
        name = new TextView(context);
        Look.text(name, 27, Look.WHITE, Look.strong(context));
        name.setLetterSpacing(-0.02f);
        name.setIncludeFontPadding(false);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setPadding(side, 0, side, 0);
        addView(name, new LayoutParams(-2, -2));
        line = new TextView(context);
        Look.text(line, 14, Look.READ, Look.regular(context));
        line.setPadding(side, Look.dp(this, 4), side, 0);
        addView(line, new LayoutParams(-2, -2));
        actions = new LinearLayout(context);
        actions.setPadding(side, Look.dp(this, 14), side, Look.dp(this, 4));
        addView(actions, new LayoutParams(-1, -2));
    }

    int photoHeight() {
        return height;
    }

    void size(int now) {
        if (height != now) {
            height = now;
            shown = null;
            requestLayout();
        }
    }

    /** With a cover of its own, the page shows the contact's photo as a tile over the name. */
    void tile(View face, int side) {
        LayoutParams place = new LayoutParams(side, side);
        place.setMargins(Look.dp(this, Look.SIDE), 0, 0, Look.dp(this, 10));
        addView(face, indexOfChild(name), place);
    }

    /** The texts end where the photo ends, and the actions follow under it. */
    @Override
    protected void onMeasure(int width, int unused) {
        int used = 0, last = indexOfChild(actions);
        for (int i = 1; i < last; i++) {
            View child = getChildAt(i);
            measureChildWithMargins(child, width, 0, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), 0);
            LayoutParams place = (LayoutParams) child.getLayoutParams();
            used += child.getMeasuredHeight() + place.topMargin + place.bottomMargin;
        }
        space.getLayoutParams().height = Math.max(0, height - used);
        super.onMeasure(width, unused);
    }

    /** Shows this photo, or none. */
    void photo(Bitmap now) {
        if (now == shown || getWidth() == 0) {
            return;
        }
        shown = now;
        photo.setShader(now == null ? null : Photos.fill(now, getWidth(), height));
        if (now != null) {
            now.prepareToDraw();
        }
        invalidate();
    }

    /** The photo follows the finger at a slower pace than the page. */
    void scrolled(int by) {
        if (photo.getShader() != null && drift != by && by <= height) {
            drift = by;
            invalidate();
        }
    }

    void texts(CharSequence who, Drawable badge, boolean online, CharSequence word, CharSequence number) {
        if (!TextUtils.equals(who, name.getText())) {
            name.setText(who);
            name.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, badge, null);
            name.setCompoundDrawablePadding(Look.dp(this, 6));
            invalidate();
        }
        if (online != here || !TextUtils.equals(number, phone)) {
            here = online;
            phone = number.toString();
            SpannableStringBuilder text = new SpannableStringBuilder();
            if (online) {
                text.append(word);
                text.setSpan(new ForegroundColorSpan(Look.LIVE), 0, text.length(), 0);
                text.append("   ");
            }
            line.setText(text.append(phone));
        }
    }

    private static boolean offered(View tile) {
        return tile.getVisibility() == VISIBLE && tile.findViewById(ICON) instanceof ImageView;
    }

    /** One button for each action the app offers for this contact: the call first and wide, the others in the app's order. */
    void actions(ViewGroup tiles) {
        StringBuilder now = new StringBuilder();
        View main = null;
        for (int i = 0; i < tiles.getChildCount(); i++) {
            View tile = tiles.getChildAt(i);
            if (offered(tile)) {
                now.append(tile.getId()).append(tile.isEnabled() ? '+' : '-');
                main = main == null || tile.getId() == VOICE ? tile : main;
            }
        }
        if (offered.contentEquals(now)) {
            return;
        }
        offered = now.toString();
        actions.removeAllViews();
        if (main != null) {
            actions.addView(button(main, true), new LayoutParams(0, Look.dp(this, BUTTON), 1));
        }
        for (int i = 0; i < tiles.getChildCount(); i++) {
            View tile = tiles.getChildAt(i);
            if (tile != main && offered(tile)) {
                LayoutParams place = new LayoutParams(Look.dp(this, SMALL), Look.dp(this, BUTTON));
                place.setMarginStart(Look.dp(this, 8));
                actions.addView(button(tile, false), place);
            }
        }
    }

    private View button(View tile, boolean main) {
        int color = main ? Look.INK : Look.WHITE, size = Look.dp(this, 20);
        TextView label = tile.findViewById(LABEL);
        LinearLayout button = new LinearLayout(getContext());
        button.setGravity(Gravity.CENTER);
        ImageView icon = new ImageView(getContext());
        icon.setImageDrawable(icon(tile, size, color));
        button.addView(icon, new LayoutParams(size, size));
        if (label != null) {
            button.setContentDescription(label.getText());
            if (main) {
                TextView text = new TextView(getContext());
                text.setText(label.getText().toString());
                Look.text(text, 15, color, Look.strong(getContext()));
                text.setSingleLine(true);
                text.setPadding(Look.dp(this, 8), 0, 0, 0);
                button.addView(text);
            }
        }
        GradientDrawable shape = new GradientDrawable(), mask = new GradientDrawable();
        shape.setColor(main ? Look.WHITE : 0xFF1C1C1C);
        shape.setCornerRadius(Look.dp(this, 14));
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(Look.dp(this, 14));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(main ? 0x29000000 : 0x1FFFFFFF), shape, mask));
        button.setAlpha(tile.isEnabled() ? 1 : 0.4f);
        button.setEnabled(tile.isEnabled());
        button.setOnClickListener(view -> tile.performClick());
        Look.press(button);
        return button;
    }

    /** The theme's icon for the usual actions; the app's own for the rare ones. */
    private static Drawable icon(View tile, int size, int color) {
        switch (tile.getId()) {
            case VOICE:
                return new Icon(Icon.PHONE, size, color);
            case 0x7f0b0182:
                return new Icon(Icon.VIDEO, size, color);
            case 0x7f0b015d:
                return new Icon(Icon.PIX, size, color);
            case 0x7f0b0150:
                return new Icon(Icon.CHATS, size, color);
            case 0x7f0b0169:
            case 0x7f0b016a:
                return new Icon(Icon.SEARCH, size, color);
            default:
                return Popup.tinted(((ImageView) tile.findViewById(ICON)).getDrawable(), color);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int width = getWidth();
        canvas.save();
        canvas.clipRect(0, 0, width, height);
        if (photo.getShader() != null) {
            if (shaded != height) {
                shaded = height;
                shade.setShader(new LinearGradient(0, 0, 0, height,
                        new int[] {0x99080808, 0x00080808, 0x00080808, 0xD9080808, Look.INK},
                        new float[] {0, 0.26f, 0.45f, 0.84f, 1}, Shader.TileMode.CLAMP));
            }
            canvas.save();
            canvas.translate(0, drift * 0.4f);
            canvas.drawRect(0, 0, width, height, photo);
            canvas.restore();
            canvas.drawRect(0, 0, width, height, shade);
        } else if (name.length() > 0) {  // no photo: the initial, large and barely lighter than the page
            int first = Character.codePointAt(name.getText(), 0);
            if (Character.isLetter(first)) {
                letter.setTypeface(Look.strong(getContext()));
                letter.setTextAlign(Paint.Align.RIGHT);
                letter.setTextSize(height * 0.9f);
                letter.setColor(0xFF161616);
                canvas.drawText(new String(Character.toChars(Character.toUpperCase(first))), width - Look.dp(this, Look.SIDE),
                        height * 0.88f, letter);
            }
        }
        canvas.restore();
    }
}
