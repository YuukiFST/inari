package inari;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.animation.ObjectAnimator;
import android.preference.Preference;
import android.preference.PreferenceCategory;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.Checkable;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/**
 * An empty view inside the toolbar that every settings screen of the mod shares. Before the first frame it gives the screen
 * the theme's look: rows, blocks and switches. The mod's own views keep doing the work.
 */
@SuppressWarnings("deprecation")  // the settings screens of the mod are android.preference lists
public final class Page extends View implements ViewTreeObserver.OnPreDrawListener {
    private static final int MAIN = 0x7f0b5b0a, HEIGHT = 48;
    /** Previews of the chat list or of a chat inside a screen: they show the app as it is. */
    private static final int[] PREVIEWS = {0x7f0b359a, 0x7f0b24f2, 0x7f0b5b64};

    private final List<Checkable[]> pairs = new ArrayList<>();  // a switch of the mod and the one that shows it
    private boolean done, off, moved;
    private Activity activity;
    private Deck deck;
    private ListView list;
    private int first, count;
    private String goal;

    public Page(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(true);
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
        boolean ready = done;
        if (!off) {
            try {
                if (!done) {
                    done = true;
                    open();
                }
                follow();
            } catch (Throwable error) {
                off = true;
                Log.w("Inari", "settings", error);
            }
        }
        return ready || off;  // the first frame waits for the new look
    }

    /** Back from another screen or a dialog, which may have changed something shown here. */
    @Override
    public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (!focus || off) {
            return;
        }
        if (deck != null) {
            deck.returned();
        }
        for (int i = 0; list != null && list.getAdapter() != null && i < list.getAdapter().getCount(); i++) {
            Object item = list.getAdapter().getItem(i);
            if (item instanceof Every) {
                ((Every) item).refresh();
            }
        }
    }

    private void open() throws Exception {
        Context context = getContext();
        while (!(context instanceof Activity)) {
            context = ((ContextWrapper) context).getBaseContext();
        }
        activity = (Activity) context;
        boolean settings = activity.getClass().getName().startsWith(Options.SCREENS);
        ViewGroup bar = (ViewGroup) getParent(), content = activity.findViewById(android.R.id.content);
        if (content.findViewById(MAIN) != null) {
            deck = Deck.over(activity, (ViewGroup) bar.getParent());
            return;
        }
        bar(bar, settings);
        if (settings) {
            goal = activity.getIntent().getStringExtra(Options.KEY);
            dress(content, bar);
        }
    }

    private void bar(ViewGroup bar, boolean search) throws Exception {
        Look.height(bar, Look.dp(this, HEIGHT));
        bar.setMinimumHeight(Look.dp(this, HEIGHT));
        Class<?> type = bar.getClass();
        if (type.getMethod("getNavigationIcon").invoke(bar) != null) {
            type.getMethod("setNavigationIcon", Drawable.class).invoke(bar, new Icon(Icon.BACK, Look.dp(this, 22), Look.WHITE));
            type.getMethod("setContentInsetStartWithNavigation", int.class).invoke(bar, 0);
        }
        for (int i = 0; i < bar.getChildCount(); i++) {
            if (bar.getChildAt(i) instanceof TextView) {
                Look.text((TextView) bar.getChildAt(i), 18, Look.WHITE, Look.strong(getContext()));
            }
        }
        if (search) {
            MenuItem item = ((Menu) type.getMethod("getMenu").invoke(bar)).add("Search settings");
            item.setIcon(new Icon(Icon.SEARCH, Look.dp(this, 21), Look.WHITE));
            item.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            item.setOnMenuItemClickListener(tapped -> {
                Find.open(activity);
                return true;
            });
        }
    }

    private static boolean preview(View view) {
        for (int id : PREVIEWS) {
            if (view.getId() == id) {
                return true;
            }
        }
        return false;
    }

    private void dress(ViewGroup group, View bar) {
        List<View> children = new ArrayList<>();
        for (int i = 0; i < group.getChildCount(); i++) {
            children.add(group.getChildAt(i));
        }
        for (View child : children) {
            if (child == bar) {
                continue;
            }
            if (preview(child)) {
                child.setBackgroundColor(Look.INK);
                continue;
            }
            if (child instanceof ListView) {
                list((ListView) child, group);
            } else if (child instanceof CompoundButton && child.getClass().getName().endsWith("WDSSwitch")) {
                swap((CompoundButton) child, group);
            } else if (child.getClass().getName().endsWith("AlertAccentTextView")) {  // advice in a loud box: now a note
                Look.text((TextView) child, 12, Look.MUTED, Look.regular(getContext()));
                child.setBackground(null);
                child.setPadding(0, 0, 0, 0);
            } else if (child.getClass() == View.class) {
                child.setVisibility(GONE);  // lines between rows
            } else if (child instanceof LinearLayout && !heading((LinearLayout) child)) {
                block((LinearLayout) child);
                line((LinearLayout) child);
                dress((ViewGroup) child, bar);
            } else if (child instanceof ViewGroup && !(child instanceof LinearLayout)) {
                dress((ViewGroup) child, bar);
            }
        }
    }

    private void list(ListView found, ViewGroup group) {
        list = found;
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setSelector(new ColorDrawable(0));  // the rows answer the finger themselves
        list.setBackground(null);
        list.setPadding(0, 0, 0, 0);
        list.addOnLayoutChangeListener((view, l, t, r, b, ol, ot, or, ob) -> moved = true);
        moved = true;
        if (group.getBackground() instanceof GradientDrawable) {
            group.setBackground(null);
            group.setPadding(0, 0, 0, 0);
        }
    }

    /** A card of the mod: same place, the theme's colour and corners. */
    private void block(LinearLayout card) {
        if (!card.isClickable() && card.getBackground() instanceof GradientDrawable && ((ViewGroup.MarginLayoutParams) card.getLayoutParams()).leftMargin > 0) {
            card.setBackground(Slab.shape(card, Slab.ALONE, Slab.COLOR));
            card.setClipToOutline(true);
            card.setPadding(0, 0, 0, 0);  // the rows bring their own
        } else if (card.isClickable() && card.getBackground() != null && !(card.getBackground() instanceof RippleDrawable)) {
            card.setBackground(Slab.shape(card, Slab.ALONE, 0xFF1C1C1C));  // the coloured links of the About screen
        }
    }

    /** The title of a card is a line of text with a drawing under it. */
    private boolean heading(LinearLayout head) {
        if (head.getChildCount() == 3 && !head.isClickable() && head.getChildAt(0) instanceof ImageView
                && head.getChildAt(1) instanceof TextView && head.getChildAt(2) instanceof ImageView) {  // or between two
            head.getChildAt(0).setVisibility(GONE);
            head.getChildAt(2).setVisibility(GONE);
            head.setGravity(Gravity.START);
            Look.text((TextView) head.getChildAt(1), 13, Look.MUTED, Look.strong(getContext()));
            margins(head.getChildAt(1), 0, 0);
            margins(head, Look.dp(this, 4), Look.dp(this, 6));
            ((ViewGroup.MarginLayoutParams) head.getLayoutParams()).bottomMargin = Look.dp(this, 6);
            return true;
        }
        if (head.getChildCount() != 2 || head.getOrientation() != LinearLayout.VERTICAL
                || !(head.getChildAt(0) instanceof TextView) || !(head.getChildAt(1) instanceof ImageView)) {
            return false;
        }
        head.getChildAt(1).setVisibility(GONE);
        Look.text((TextView) head.getChildAt(0), 13, Look.MUTED, Look.strong(getContext()));
        margins(head.getChildAt(0), 0, 0);
        ((LinearLayout.LayoutParams) head.getChildAt(0).getLayoutParams()).gravity = Gravity.START;
        margins(head, Look.dp(this, 16), Look.dp(this, 12));
        ((ViewGroup.MarginLayoutParams) head.getLayoutParams()).bottomMargin = Look.dp(this, 2);
        return true;
    }

    private static void margins(View view, int start, int top) {
        ViewGroup.MarginLayoutParams place = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        place.leftMargin = start;
        place.setMarginStart(start);
        place.topMargin = top;
        view.setLayoutParams(place);
    }

    /** A row of a card: an icon, a name with or without a note, and an arrow. */
    private void line(LinearLayout row) {
        if (row.getOrientation() != LinearLayout.HORIZONTAL || row.getChildCount() < 2 || !(row.getChildAt(0) instanceof ImageView)) {
            return;
        }
        row.getChildAt(0).setVisibility(GONE);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Look.dp(this, 46));
        row.setPadding(Look.dp(this, 16), Look.dp(this, 6), Look.dp(this, 10), Look.dp(this, 6));
        margins(row.getChildAt(1), 0, 0);
        ((ViewGroup.MarginLayoutParams) row.getChildAt(1).getLayoutParams()).bottomMargin = 0;
        if (row.getChildAt(1) instanceof ViewGroup) {
            texts((ViewGroup) row.getChildAt(1));
        }
    }

    private void texts(ViewGroup group) {
        boolean name = true;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof TextView && !(child instanceof CompoundButton)) {
                Look.text((TextView) child, name ? 15 : 12.5f, name ? Look.WHITE : Look.MUTED, Look.regular(getContext()));
                child.setPadding(0, 0, 0, 0);
                name = false;
            }
        }
    }

    /** WhatsApp's switch stays in the tree and keeps its state; a line in the theme's look stands for it. */
    private void swap(CompoundButton button, ViewGroup group) {
        if (!(group instanceof LinearLayout)) {
            return;
        }
        LinearLayout line = new LinearLayout(getContext());
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setMinimumHeight(Look.dp(this, 34));
        TextView name = new TextView(getContext());
        Look.text(name, 15, Look.WHITE, Look.regular(getContext()));
        name.setText(button.getText());
        name.setPadding(0, 0, Look.dp(this, 12), 0);
        line.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        Toggle toggle = new Toggle(getContext());
        toggle.setChecked(button.isChecked());
        LinearLayout.LayoutParams end = new LinearLayout.LayoutParams(-2, -2);
        end.setMarginEnd(Look.dp(this, 4));
        line.addView(toggle, end);
        line.setTag(Options.KEY + button.getTag());
        line.setOnClickListener(view -> button.performClick());
        button.setVisibility(GONE);
        boolean across = ((LinearLayout) group).getOrientation() == LinearLayout.HORIZONTAL;
        group.addView(line, group.indexOfChild(button), new LinearLayout.LayoutParams(across ? 0 : -1, -2, across ? 1 : 0));
        pairs.add(new Checkable[] {button, toggle});
    }

    /** Before each frame. The list is looked at only after it changed. */
    private void follow() {
        for (Checkable[] pair : pairs) {
            pair[1].setChecked(pair[0].isChecked());
        }
        if (list == null || list.getAdapter() == null) {
            reach(null);
            return;
        }
        if (moved || first != list.getFirstVisiblePosition() || count != list.getChildCount()) {
            moved = false;
            first = list.getFirstVisiblePosition();
            count = list.getChildCount();
            for (int i = 0; i < count; i++) {
                row(list.getChildAt(i), first + i);
            }
        }
        reach(list);
    }

    private boolean category(int position) {
        return position < 0 || position >= list.getAdapter().getCount() || list.getAdapter().getItem(position) instanceof PreferenceCategory;
    }

    private void row(View row, int position) {
        TextView title = row.findViewById(android.R.id.title), note = row.findViewById(android.R.id.summary);
        if (category(position)) {
            if (row.getBackground() != null) {
                row.setBackground(null);
            }
            if (title != null) {
                Look.text(title, 13, Look.MUTED, Look.strong(getContext()));
                if (title.getPaddingLeft() == 0) {
                    title.setPadding(Look.dp(this, 4), 0, 0, 0);
                }
            }
            return;
        }
        Slab.under(row, (category(position - 1) ? Slab.TOP : 0) | (category(position + 1) ? Slab.BOTTOM : 0));
        if (title != null) {
            Look.text(title, 15, Look.WHITE, Look.regular(getContext()));
        }
        if (note != null) {
            Look.text(note, 12, Look.MUTED, Look.regular(getContext()));
        }
        Object item = list.getAdapter().getItem(position);
        float strength = item instanceof Preference && !((Preference) item).isEnabled() ? 0.4f : 1;
        if (row.getAlpha() != strength) {
            row.setAlpha(strength);
        }
    }

    /** Brings the setting a search asked for into view, and lights it once. */
    private void reach(ListView from) {
        if (goal == null || isLayoutRequested() || from != null && from.isLayoutRequested()) {
            return;
        }
        View target = activity.findViewById(android.R.id.content).findViewWithTag(Options.KEY + goal);
        for (int i = 0; target == null && from != null && i < from.getAdapter().getCount(); i++) {
            Object item = from.getAdapter().getItem(i);
            if (item instanceof Preference && (goal.equals(((Preference) item).getKey())
                    || goal.contentEquals(String.valueOf(((Preference) item).getTitle())))) {
                target = from.getChildAt(i - from.getFirstVisiblePosition());
                if (target == null) {  // further down: it is there in a frame or two
                    from.setSelection(i);
                    return;
                }
            }
        }
        if (target != null && target.getHeight() == 0) {
            return;
        }
        goal = null;
        if (target == null) {
            return;
        }
        int top = 0;
        for (View view = target; view.getParent() instanceof View; view = (View) view.getParent()) {
            if (view.getParent() instanceof ScrollView) {
                ((ScrollView) view.getParent()).scrollTo(0, Math.max(0, top - Look.dp(this, 160)));
                break;
            }
            top += view.getTop();
        }
        Drawable light = Slab.shape(target, Slab.ALONE, Look.WHITE);
        light.setAlpha(0);
        target.setForeground(light);
        View lit = target;
        ObjectAnimator flash = ObjectAnimator.ofInt(light, "alpha", 0, 60, 0).setDuration(900);
        flash.addUpdateListener(frame -> lit.invalidate());
        flash.setStartDelay(150);
        flash.start();
    }
}
