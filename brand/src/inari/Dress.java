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

/** The page where a chat gets its circle, its motifs and its day. The row at the top shows it as the list will, and every tap counts at once. */
final class Dress {
    private static final int GAP = 10, CHATS = 3, FRAMES = 4, BANNERS = 2;

    private interface Change {
        void to(boolean on);
    }

    private final Activity activity;
    private final Collection<Object> chats;
    private final Dialog dialog;
    private final LinearLayout page, grid, extras;
    private final Flow circles;
    private final FrameLayout sample;
    private final Art.Banner cloth;
    private final Band face;
    private final TextView off, note;
    private final TextView[] tabs = new TextView[1 + Part.values().length];
    private final List<Card> cards = new ArrayList<>();
    private Part part;  // the one chosen now, or null for all of them at once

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

        LinearLayout places = new LinearLayout(activity);
        places.setPadding(dp(7), 0, dp(4), 0);
        String[] names = {Look.say("Conjunto", "Set"), Look.say("Lista", "List"), Look.say("Moldura", "Frame"), Look.say("Conversa", "Chat")};
        for (int i = 0; i < tabs.length; i++) {
            tabs[i] = tab(names[i], i == 0 ? null : Part.values()[i - 1]);
            places.addView(tabs[i], new LinearLayout.LayoutParams(-2, -1));
        }
        off = text(Look.say("Tirar", "Remove"), 14, Look.MUTED, false);
        off.setGravity(Gravity.CENTER);
        off.setPadding(dp(12), 0, dp(12), 0);
        off.setOnClickListener(view -> wear(null));
        places.addView(new View(activity), new LinearLayout.LayoutParams(0, 0, 1));
        places.addView(off, new LinearLayout.LayoutParams(-2, -1));
        body.addView(places, new LinearLayout.LayoutParams(-1, dp(48)));
        extras = new LinearLayout(activity);
        extras.setOrientation(LinearLayout.VERTICAL);
        body.addView(extras);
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
        turn(null);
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
        return option(Look.say("Separar a lista por círculo", "Part the list by circle"), Kin.split(), Kin::split);
    }

    private View option(String name, boolean on, Change change) {
        LinearLayout row = Deck.row(activity, null);
        ((TextView) row.getChildAt(0)).setText(name);
        Toggle toggle = new Toggle(activity);
        toggle.setChecked(on);
        toggle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(toggle);
        row.setOnClickListener(view -> {
            toggle.setChecked(!toggle.isChecked());
            change.to(toggle.isChecked());
        });
        return row;
    }

    /** The day of the two. */
    private View day() {
        Object chat = chats.iterator().next();
        int since = Kin.of(chat).since;
        LinearLayout row = Deck.row(activity, null);
        ((TextView) row.getChildAt(0)).setText(Look.say("Data especial", "Special date"));
        ((TextView) row.getChildAt(1)).setText(since == 0 ? Look.say("Escolher", "Choose") : Since.date(since));
        row.setOnClickListener(view -> Wheels.day(activity, Look.say("Data especial", "Special date"), since, day -> {
            Kin.since(chat, day);
            turn(part);
        }));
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

    private Motif motif(Part part) {
        Motif same = null;
        boolean first = true;
        for (Object chat : chats) {
            Kin.Style style = Kin.of(chat);
            Motif one = style.at(part);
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

    private TextView tab(String name, Part to) {
        TextView tab = text(name, 15, Look.MUTED, false);
        tab.setGravity(Gravity.CENTER);
        tab.setPadding(dp(9), 0, dp(9), 0);
        tab.setOnClickListener(view -> turn(to));
        return tab;
    }

    private void turn(Part to) {
        part = to;
        for (int i = 0; i < tabs.length; i++) {
            boolean on = i == (to == null ? 0 : to.ordinal() + 1);
            Look.text(tabs[i], 15, on ? Look.WHITE : Look.MUTED, on ? Look.strong(activity) : Look.regular(activity));
            tabs[i].setSelected(on);
        }
        grid.removeAllViews();
        extras.removeAllViews();
        cards.clear();
        if (to == null || to == Part.CHAT) {
            boolean calm = true;
            for (Object chat : chats) {
                calm &= Kin.of(chat).calm;
            }
            extras.addView(option(Look.say("Chuva ao abrir a conversa", "Rain when the chat opens"), !calm, on -> Kin.calm(chats, !on)));
            if (chats.size() == 1) {
                extras.addView(day());
            }
        }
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
        int columns = part == Part.FRAME ? FRAMES : part == Part.BANNER ? BANNERS : CHATS;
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
        Kin.motif(chats, motif, part == null ? Part.values() : new Part[] {part});
        show();
    }

    private void show() {
        Motif list = motif(Part.BANNER), around = motif(Part.FRAME), chat = motif(Part.CHAT);
        Motif now = part != null ? motif(part) : list == around && list == chat ? list : null;
        boolean any = part != null ? now != null : list != null || around != null || chat != null;
        cloth.show(list);
        note.setTextColor(list == null ? Look.MUTED : Strips.OVER);
        face.frame = around;
        face.invalidate();
        off.setVisibility(any ? View.VISIBLE : View.INVISIBLE);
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
            label = text(motif.title(), part == Part.BANNER ? 13 : 12, Look.READ, false);
            if (part == Part.FRAME) {
                Band band = new Band(activity, new TextView(activity), Look.TILE);
                band.frame = motif;
                if (chats.size() == 1) {
                    band.sync(chats.iterator().next());
                }
                art = band;
                art.setBackground(slab(18, false));
            } else if (part != Part.BANNER) {
                art = new Peek(activity, motif);
            } else {
                art = new View(activity);
                Art.Banner cloth = new Art.Banner(art, 0, 0);
                cloth.show(motif);
                art.setBackground(cloth);
            }
            addView(art, new LayoutParams(-1, dp(part == Part.FRAME ? 76 : part == Part.BANNER ? 60 : 148)));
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
            Look.text(label, part == Part.BANNER ? 13 : 12, on ? Look.WHITE : Look.READ, on ? Look.strong(activity) : Look.regular(activity));
            GradientDrawable ring = new GradientDrawable();
            ring.setCornerRadius(dp(part == Part.FRAME ? 18 : Sash.ROUND));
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
        for (Part part : Part.values()) {
            Motif motif = style.at(part);
            if (motif != null && !parts.contains(motif.title())) {
                parts.add(motif.title());
            }
        }
        return TextUtils.join(", ", parts);
    }
}
