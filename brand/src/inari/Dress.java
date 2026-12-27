package inari;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** The page where a chat gets its circle, its banner and its frame. The row at the top shows it as the list will, and every tap counts at once. */
final class Dress {
    private static final int GAP = 10, FRAMES = 4, BANNERS = 2;

    private final Activity activity;
    private final Collection<Object> chats;
    private final Dialog dialog;
    private final LinearLayout page, grid;
    private final Flow circles;
    private final FrameLayout sample;
    private final Art.Banner cloth;
    private final Band face;
    private final TextView banner, frame, off, note;
    private final List<Card> cards = new ArrayList<>();
    private boolean framing;

    @SuppressWarnings("deprecation")  // the replacement for the resize flag needs Android 11
    private Dress(Activity activity, Collection<Object> chats, CharSequence name, Runnable done) {
        this.activity = activity;
        this.chats = chats;
        dialog = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar);
        page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setFocusableInTouchMode(true);  // or the page would open with the keyboard
        LinearLayout top = new LinearLayout(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Deck.button(activity, Icon.BACK, Look.say("Voltar", "Back"), dialog::dismiss), new LinearLayout.LayoutParams(dp(48), -1));
        top.addView(text(Look.say("Personalizar", "Customize"), 17, Look.WHITE, true));
        page.addView(top, new LinearLayout.LayoutParams(-1, dp(48)));

        sample = new FrameLayout(activity);
        cloth = new Art.Banner(sample, dp(Strips.CARD), dp(2));
        sample.setBackground(cloth);
        TextView who = text(name, 15, Look.WHITE, true);
        note = text(Look.say("É assim que fica na lista", "This is how the list shows it"), 14, Look.MUTED, false);
        face = new Band(activity, who, Look.TILE);
        sample(who);
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-1, dp(Look.TILE + 16));
        at.topMargin = dp(4);
        at.bottomMargin = dp(8);
        page.addView(sample, at);

        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        circles = new Flow(activity, dp(8));
        circles.setPadding(dp(Look.SIDE), dp(10), dp(Look.SIDE), dp(4));
        body.addView(circles);
        body.addView(split());

        LinearLayout tabs = new LinearLayout(activity);
        tabs.setPadding(dp(4), 0, dp(4), 0);
        banner = tab("Banner", false);
        frame = tab(Look.say("Moldura", "Frame"), true);
        off = text(Look.say("Tirar", "Remove"), 14, Look.MUTED, false);
        off.setGravity(Gravity.CENTER);
        off.setPadding(dp(12), 0, dp(12), 0);
        off.setOnClickListener(view -> wear(null));
        tabs.addView(banner, new LinearLayout.LayoutParams(-2, -1));
        tabs.addView(frame, new LinearLayout.LayoutParams(-2, -1));
        tabs.addView(new View(activity), new LinearLayout.LayoutParams(0, 0, 1));
        tabs.addView(off, new LinearLayout.LayoutParams(-2, -1));
        body.addView(tabs, new LinearLayout.LayoutParams(-1, dp(48)));
        grid = new LinearLayout(activity);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(dp(Look.SIDE), 0, dp(Look.SIDE), dp(32));
        body.addView(grid);

        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        dialog.setContentView(page);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Look.INK));
        window.setWindowAnimations(android.R.style.Animation_Toast);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.setOnDismissListener(gone -> done.run());
        circles();
        turn(false);
        dialog.show();
    }

    static void open(Activity activity, Collection<Object> chats, CharSequence name, Runnable done) {
        Kin.open(activity);
        new Dress(activity, chats, name, done);
    }

    private int dp(float value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private TextView text(CharSequence said, float size, int color, boolean strong) {
        TextView view = new TextView(activity);
        Look.text(view, size, color, strong ? Look.strong(activity) : Look.regular(activity));
        view.setMaxLines(1);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setText(said);
        return view;
    }

    /** The row of the chat list, with a photo when there is one chat. */
    private void sample(TextView who) {
        sample.addView(face, new FrameLayout.LayoutParams(dp(Look.TILE + 2 * Look.SIDE), -1));
        LinearLayout lines = new LinearLayout(activity);
        lines.setOrientation(LinearLayout.VERTICAL);
        lines.setGravity(Gravity.CENTER_VERTICAL);
        lines.addView(who);
        lines.addView(note);
        FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(-1, -1);
        at.setMarginStart(dp(Look.SIDE + Look.TILE + Look.GAP));
        at.setMarginEnd(dp(Look.SIDE));
        sample.addView(lines, at);
        if (chats.size() == 1) {
            face.sync(chats.iterator().next());
        }
    }

    private View split() {
        LinearLayout row = Deck.row(activity, null);
        ((TextView) row.getChildAt(0)).setText(Look.say("Separar a lista por círculo", "Part the list by circle"));
        Toggle toggle = new Toggle(activity);
        toggle.setChecked(Kin.split());
        toggle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(toggle);
        row.setOnClickListener(view -> {
            Kin.split(!Kin.split());
            toggle.setChecked(Kin.split());
        });
        return row;
    }

    /** What all these chats have in common; nothing when they differ. */
    private String circle() {
        String same = null;
        for (Object chat : chats) {
            String one = Kin.of(chat).circle;
            if (same != null && !same.equals(one)) {
                return "";
            }
            same = one;
        }
        return same == null ? "" : same;
    }

    private Motif motif(boolean around) {
        Motif same = null;
        boolean first = true;
        for (Object chat : chats) {
            Kin.Style style = Kin.of(chat);
            Motif one = around ? style.frame : style.banner;
            if (!first && one != same) {
                return null;
            }
            same = one;
            first = false;
        }
        return same;
    }

    private void circles() {
        circles.removeAllViews();
        String now = circle();
        for (Kin.Circle circle : Kin.circles()) {
            boolean on = circle.id.equals(now);
            Icon icon = new Icon(circle.icon, dp(18), circle.color);
            icon.state(circle.color, on);
            TextView chip = chip(circle.name, icon, on);
            chip.setOnClickListener(view -> {
                Kin.circle(chats, on ? "" : circle.id);
                circles();
            });
            circles.addView(chip);
        }
        TextView add = chip(Look.say("Novo", "New"), new Icon(Icon.ADD, dp(18), Look.MUTED), false);
        add.setOnClickListener(view -> ask(add));
        circles.addView(add);
    }

    private TextView chip(String name, Icon icon, boolean on) {
        TextView chip = text(name, 14, on ? Look.WHITE : Look.READ, on);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(dp(12), 0, dp(14), 0);
        chip.setMinHeight(dp(44));
        chip.setCompoundDrawablePadding(dp(8));
        chip.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, null, null, null);
        chip.setBackground(slab(14, on));
        chip.setSelected(on);
        Look.press(chip);
        return chip;
    }

    private GradientDrawable slab(float round, boolean on) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0xFF151515);
        shape.setCornerRadius(dp(round));
        if (on) {
            shape.setStroke(dp(2), Look.WHITE);
        }
        return shape;
    }

    /** The name of a new circle, typed where the button was. */
    private void ask(View add) {
        EditText field = new EditText(activity);
        Look.text(field, 14, Look.WHITE, Look.regular(activity));
        field.setHint(Look.say("Nome do círculo", "Name of the circle"));
        field.setHintTextColor(Look.MUTED);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(20)});
        field.setImeOptions(EditorInfo.IME_ACTION_DONE);
        field.setPadding(dp(14), 0, dp(14), 0);
        field.setMinHeight(dp(44));
        field.setMinWidth(dp(170));
        field.setBackground(slab(14, true));
        field.setOnEditorActionListener((view, action, event) -> {
            String id = Kin.named(field.getText().toString());
            if (!id.isEmpty()) {
                Kin.circle(chats, id);
            }
            keyboard(field, false);
            circles();
            return true;
        });
        circles.removeView(add);
        circles.addView(field);
        field.requestFocus();
        field.post(() -> keyboard(field, true));
    }

    private void keyboard(View field, boolean up) {
        android.view.inputmethod.InputMethodManager keys = activity.getSystemService(android.view.inputmethod.InputMethodManager.class);
        if (up) {
            keys.showSoftInput(field, 0);
        } else {
            page.requestFocus();
            keys.hideSoftInputFromWindow(field.getWindowToken(), 0);
        }
    }

    private TextView tab(String name, boolean frames) {
        TextView tab = text(name, 17, Look.MUTED, false);
        tab.setGravity(Gravity.CENTER);
        tab.setPadding(dp(12), 0, dp(12), 0);
        tab.setOnClickListener(view -> turn(frames));
        return tab;
    }

    private void turn(boolean frames) {
        framing = frames;
        Look.text(banner, 17, frames ? Look.MUTED : Look.WHITE, frames ? Look.regular(activity) : Look.strong(activity));
        Look.text(frame, 17, frames ? Look.WHITE : Look.MUTED, frames ? Look.strong(activity) : Look.regular(activity));
        banner.setSelected(!frames);
        frame.setSelected(frames);
        grid.removeAllViews();
        cards.clear();
        List<Motif> love = new ArrayList<>(), more = new ArrayList<>();
        for (Motif motif : Motif.values()) {
            (motif.romantic() ? love : more).add(motif);
        }
        shelf(Look.say("Românticos", "Romantic"), love);
        shelf(Look.say("Mais", "More"), more);
        show();
    }

    private void shelf(String title, List<Motif> motifs) {
        TextView head = text(title, 13, Look.MUTED, false);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams under = new LinearLayout.LayoutParams(-1, dp(32));
        under.topMargin = grid.getChildCount() == 0 ? 0 : dp(12);
        grid.addView(head, under);
        int columns = framing ? FRAMES : BANNERS;
        LinearLayout row = null;
        for (int i = 0; i < motifs.size() || i % columns != 0; i++) {
            if (i % columns == 0) {
                row = new LinearLayout(activity);
                LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-1, -2);
                at.topMargin = i == 0 ? 0 : dp(GAP);
                grid.addView(row, at);
            }
            View cell = i < motifs.size() ? new Card(motifs.get(i)) : new View(activity);
            LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(0, -2, 1);
            at.setMarginStart(i % columns == 0 ? 0 : dp(GAP));
            row.addView(cell, at);
        }
    }

    private void wear(Motif motif) {
        Kin.motif(chats, motif, framing);
        show();
    }

    private void show() {
        Motif now = motif(framing);
        cloth.show(motif(false));
        note.setTextColor(motif(false) == null ? Look.MUTED : Strips.OVER);
        face.frame = motif(true);
        face.invalidate();
        off.setVisibility(now == null ? View.INVISIBLE : View.VISIBLE);
        for (Card card : cards) {
            card.mark(card.motif == now);
        }
    }

    /** One motif: how it looks and its name. A tap puts it on, and a tap on the one that is on takes it off. */
    private final class Card extends LinearLayout {
        final Motif motif;
        private final View art;
        private final TextView label;

        Card(Motif motif) {
            super(activity);
            this.motif = motif;
            setOrientation(VERTICAL);
            label = text(motif.title(), framing ? 12 : 13, Look.READ, false);
            if (framing) {
                Band band = new Band(activity, new TextView(activity), Look.TILE);
                band.frame = motif;
                if (chats.size() == 1) {
                    band.sync(chats.iterator().next());
                }
                art = band;
                art.setBackground(slab(18, false));
            } else {
                art = new View(activity);
                Art.Banner cloth = new Art.Banner(art, 0, 0);
                cloth.show(motif);
                art.setBackground(cloth);
            }
            addView(art, new LayoutParams(-1, dp(framing ? 76 : 60)));
            label.setGravity(Gravity.CENTER);
            addView(label, new LayoutParams(-1, dp(26)));
            setContentDescription(motif.title());
            setOnClickListener(view -> {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                wear(isSelected() ? null : motif);
            });
            Look.press(this);
            cards.add(this);
        }

        void mark(boolean on) {
            setSelected(on);
            Look.text(label, framing ? 12 : 13, on ? Look.WHITE : Look.READ, on ? Look.strong(activity) : Look.regular(activity));
            GradientDrawable ring = new GradientDrawable();
            ring.setCornerRadius(dp(framing ? 18 : Sash.ROUND));
            ring.setStroke(dp(2), Look.WHITE);
            art.setForeground(on ? ring : null);
        }
    }

    /** What the chat wears, in a few words, for the row of its page. */
    static String summary(Object chat) {
        Kin.Style style = Kin.of(chat);
        Kin.Circle circle = Kin.circle(style.circle);
        List<String> parts = new ArrayList<>();
        if (circle != null) {
            parts.add(circle.name);
        }
        if (style.banner != null) {
            parts.add(style.banner.title());
        }
        if (style.frame != null && style.frame != style.banner) {
            parts.add(style.frame.title());
        }
        return TextUtils.join(", ", parts);
    }
}
