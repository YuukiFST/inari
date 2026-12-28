package inari;

import android.app.SearchManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.provider.ContactsContract;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** The top of a contact's page: the photo from edge to edge, the name over it and one row of actions. */
final class Cover extends LinearLayout {
    private static final int BUTTON = 44, SMALL = 56, PEN = 48, VOICE = 0x7f0b0135, ICON = 0x7f0b0177, LABEL = 0x7f0b017a;

    /** Items of the app's menu: edit a contact, edit the name of a company's or a bot's chat, save a new contact. */
    private static final int SAVE = 3;
    private static final int[] EDIT = {6, 33, 32, 30, SAVE};

    private final Paint photo = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint shade = new Paint(), letter = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final View space;
    private final LinearLayout actions, who;
    private final ImageView pen;
    final TextView name, line;
    private Bitmap shown;
    private int height, shaded, drift;
    private boolean here;
    private Motif motif;
    private Art.Banner veil;
    private TextView day;
    private CharSequence phone = "";
    private String offered = "", book = "";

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
        who = new LinearLayout(context);
        who.setGravity(Gravity.CENTER_VERTICAL);
        who.setBaselineAligned(false);
        who.addView(name, new LayoutParams(-2, -2));
        pen = new ImageView(context);
        pen.setScaleType(ImageView.ScaleType.CENTER);
        pen.setVisibility(GONE);
        Look.press(pen);
        LayoutParams beside = new LayoutParams(Look.dp(this, PEN), Look.dp(this, PEN));
        beside.setMargins(-side, -Look.dp(this, 8), 0, -Look.dp(this, 8));  // the finger gets more room than the row is tall
        who.addView(pen, beside);
        addView(who, new LayoutParams(-1, -2));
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

    /** Puts on what the owner chose for this contact: the motif of its chat, the frame of its photo and the time since their day. */
    void wear(Kin.Style style, Band face) {
        if (face != null && face.frame != style.frame) {
            face.frame = style.frame;
            face.invalidate();
        }
        if (style.chat != motif) {
            motif = style.chat;
            veil = motif == null ? null : new Art.Banner(this, 0, 0, Art.Kind.VEIL);
            if (veil != null) {
                veil.show(motif);
            }
            offered = "";  // the main button takes the colour
            invalidate();
        }
        String since = Since.text(style.since, Kin.love(style));
        if (since.isEmpty()) {
            removeView(day);
            day = null;
            return;
        }
        if (day == null) {
            day = new TextView(getContext());
            day.setGravity(Gravity.CENTER_VERTICAL);
            day.setPadding(Look.dp(this, Look.SIDE), Look.dp(this, 6), Look.dp(this, Look.SIDE), 0);
            day.setCompoundDrawablePadding(Look.dp(this, 6));
            addView(day, indexOfChild(actions), new LayoutParams(-2, -2));
        }
        int color = motif == null ? Look.SOFT : Shapes.mix(motif.accent, 0xFFFFFFFF, 0.35f);
        if (!TextUtils.equals(since, day.getText()) || day.getCurrentTextColor() != color) {
            Look.text(day, 14, color, Look.strong(getContext()));
            day.setText(since);
            day.setCompoundDrawablesRelativeWithIntrinsicBounds(new Icon(Icon.HEART, Look.dp(this, 16), color), null, null, null);
        }
    }

    /** With a cover of its own, the page shows the contact's photo as a tile over the name. */
    void tile(View face, int side) {
        LayoutParams place = new LayoutParams(side, side);
        place.setMargins(Look.dp(this, Look.SIDE), 0, 0, Look.dp(this, 10));
        addView(face, indexOfChild(who), place);
    }

    /** The texts end where the photo ends, and the actions follow under it. */
    @Override
    protected void onMeasure(int width, int unused) {
        name.setMaxWidth(MeasureSpec.getSize(width) - Look.dp(this, PEN));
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

    /**
     * The pen beside the name does what the app hides under its three dots: edits the contact, or saves a number that is not one yet.
     * On a linked device the app offers neither, because the names come from the official one, which reads the phone's contacts.
     * So the pen writes there.
     */
    void pen(View bar, TextView number) throws Exception {
        Menu menu = bar == null ? null : Popup.menu(bar);
        MenuItem found = null;
        for (int i = 0; menu != null && found == null && i < EDIT.length; i++) {
            found = menu.findItem(EDIT[i]);
        }
        String tel = found != null || number == null ? "" : number.getText().toString().replaceAll("[^+0-9]", "");
        Look.show(pen, found != null || tel.startsWith("+"));
        if (found == null && !tel.equals(book)) {
            book = tel;
            pen.setContentDescription(Look.say("Editar o nome", "Edit the name"));
            pen.setImageDrawable(new Icon(Icon.PEN, Look.dp(this, 20), Look.READ));
            pen.setOnClickListener(view -> Rename.ask(Popup.activity(getContext()), tel, name.getText().toString(), () -> contacts(tel)));
        }
        if (found == null || TextUtils.equals(found.getTitle(), pen.getContentDescription())) {
            return;
        }
        int id = found.getItemId();
        pen.setContentDescription(found.getTitle());
        pen.setImageDrawable(new Icon(id == SAVE ? Icon.ADD : Icon.PEN, Look.dp(this, 20), Look.READ));
        pen.setOnClickListener(view -> Popup.run(menu, menu.findItem(id)));
    }

    /**
     * For when this app may not write the phone's contacts: finds this person in them by the name, or offers to save a number without one. Not by the number: Brazilian ones
     * are saved with or without the ninth digit, and Android does not match one with the other.
     */
    private void contacts(String tel) {
        String who = name.getText().toString();
        boolean saved = !who.startsWith("+") && !who.startsWith("~");
        Intent ask = saved ? new Intent(Intent.ACTION_SEARCH).putExtra(SearchManager.QUERY, who)
                : new Intent(ContactsContract.Intents.SHOW_OR_CREATE_CONTACT, Uri.fromParts("tel", tel, null));
        if (saved) {  // to the contacts app of the phone, whichever it is
            ask.setSelector(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CONTACTS));
        }
        try {
            getContext().startActivity(ask);
            Toast.makeText(getContext(), Look.say("O nome novo chega aqui pelo WhatsApp oficial", "The new name arrives through the official WhatsApp"),
                    Toast.LENGTH_LONG).show();
        } catch (RuntimeException error) {  // no contacts app
            Log.w("Inari", "contacts", error);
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
        if (motif == null) {
            shape.setColor(main ? Look.WHITE : 0xFF1C1C1C);
        } else {
            shape.setColor(main ? Shapes.mix(motif.accent, 0xFFFFFFFF, 0.3f) : Shapes.mix(0xFF1C1C1C, motif.to, 0.7f));
        }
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

    /** The drawing of the motif at the end of the photo, on the side the name rarely reaches. */
    private void veil(Canvas canvas, int width) {
        if (veil != null) {
            veil.setBounds(0, height - Look.dp(this, 118), width, height);
            veil.draw(canvas);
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
            veil(canvas, width);
        } else if (motif != null) {
            veil(canvas, width);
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
