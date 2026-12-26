package inari;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Collections;
import java.util.HashSet;

/**
 * The home screen's own bar: tabs, search and menu in one thin line at the bottom. It is an empty view in the home layout.
 * The app's bottom bar and toolbar stay in place, unseen, and do the work: a tap here is a tap there.
 */
public final class Home extends View implements ViewTreeObserver.OnPreDrawListener {
    private static final int BAR = 0x7f0b0811, TOP = 0x7f0b46fe, TOOLBAR = 0x7f0b46f8;
    private static final int FAB = 0x7f0b184c, FABS = 0x7f0b0808, LINE = 0x7f0b0813, STORIES = 0x7f0b5c5c;
    private static final int SEARCH_ITEM = 2131438132, CHATS = 200, GROUPS = 500, STATUS = 300, CALLS = 400, MODE = 0x7f0b0151;
    static final int HEIGHT = 48;

    private static final class Tab {
        View source, cell;
        TextView label;
        Icon icon;
        boolean on, ready;
    }

    private static final long COUNT_MS = 1000, HOLD_MS = 400;

    private final Rest rest = new Rest(this);
    private final Steady steady = new Steady();

    private boolean off;
    private int turn;
    private long counted, held;
    private ViewGroup bar;
    private LinearLayout dock;
    private Tab[] tabs = {};
    private View top, fabs, stories, mode, clock;
    private Tools tools;

    public Home(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(true);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(this);
        postDelayed(() -> Wall.fetch(this, () -> { }), 1200);  // so a chat opens with its wallpaper
        postDelayed(() -> {
            Pause.apply(getContext());  // after the first frames; the pause ends if the app is killed
            Replies.rest(getContext());
        }, 1500);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(this);
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onPreDraw() {
        if (!off) {
            try {
                update();
            } catch (Throwable error) {
                off = true;
                Log.w("Inari", "home", error);
                rest.end();
                if (dock != null) {  // back to the app's own bar
                    dock.setVisibility(GONE);
                    bar.setAlpha(1);
                }
            }
        }
        return off || steady.draw(getRootView());
    }

    private void update() throws Exception {
        View root = getRootView();
        if (bar == null || !bar.isAttachedToWindow()) {
            View found = root.findViewById(BAR);
            if (!(found instanceof ViewGroup) || !(found.getParent() instanceof LinearLayout)) {
                return;
            }
            bar = (ViewGroup) found;
            dock = null;
        }
        ViewGroup items = items(bar);
        if (items == null) {
            return;
        }
        if (dock == null || items.getChildCount() != tabs.length || tabs[0].source != items.getChildAt(0)) {
            build(items);
        }
        int height = Look.dp(this, HEIGHT);
        Look.height(bar, height + bar.getPaddingBottom());
        if (bar.getAlpha() != 0) {
            bar.setAlpha(0);
        }
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) dock.getLayoutParams();
        int full = height + bar.getPaddingBottom();
        if (params.height != full) {
            for (View over : new View[] {dock, tools.bar}) {
                params = (LinearLayout.LayoutParams) over.getLayoutParams();
                params.height = full;
                params.topMargin = -full;
                over.setPadding(over.getPaddingLeft(), 0, over.getPaddingRight(), bar.getPaddingBottom());
                over.setLayoutParams(params);
            }
        }
        Look.show(dock, bar.getVisibility() == VISIBLE);
        for (Tab tab : tabs) {
            paint(tab);
        }
        if (SystemClock.uptimeMillis() - counted > COUNT_MS / tabs.length) {  // one tab at a time, each once a second
            counted = SystemClock.uptimeMillis();
            Tab tab = tabs[turn++ % tabs.length];
            tab.icon.news(!tab.on && Bar.fresh(tab.source));
        }
        if (top == null || !top.isAttachedToWindow()) {
            top = root.findViewById(TOP);
            fabs = root.findViewById(FABS);
            stories = root.findViewById(STORIES);
            View line = root.findViewById(LINE);
            if (line != null) {
                line.setBackgroundColor(Look.LINE);
            }
        }
        Look.show(top, false);
        Look.show(stories, false);  // an empty strip of the mod, only on some pages: they would start at different heights
        select(root);
        rest.update(chosen(STATUS));
        if (fabs != null && fabs.getVisibility() == VISIBLE) {
            fabs.setVisibility(INVISIBLE);  // its button lives in the menu
        }
    }

    /** While chats are selected the bar shows what can be done with them, and the app's own bar at the top stays out of sight. */
    private void select(View root) throws Exception {
        Pick pick = Strips.selecting(root);
        tools.update(pick);
        if (clock == null || !clock.isAttachedToWindow()) {
            clock = root.findViewById(android.R.id.statusBarBackground);
        }
        if (pick != null && (mode == null || !mode.isAttachedToWindow())) {
            mode = root.findViewById(MODE);  // made for the first selection
        }
        if (clock != null && clock.getAlpha() != (pick == null ? 1 : 0)) {
            clock.setAlpha(pick == null ? 1 : 0);
        }
        if (mode == null || mode.getVisibility() != VISIBLE) {
            return;
        }
        float away = pick == null ? 0 : -4 * mode.getHeight() - 1;  // other pages have selections too, and those keep it
        if (mode.getTranslationY() != away) {
            mode.setTranslationY(away);
        }
        ViewGroup frame = (ViewGroup) mode.getParent();
        View guard = frame.getChildAt(frame.getChildCount() - 1);  // what the app paints behind the clock meanwhile
        if (guard.getClass() == View.class && guard.getAlpha() != (pick == null ? 1 : 0)) {
            guard.setAlpha(pick == null ? 1 : 0);
        }
    }

    private boolean chosen(int id) {
        for (Tab tab : tabs) {
            if (tab.source.getId() == id) {
                return tab.source.isSelected();
            }
        }
        return false;
    }

    private void search() {
        try {
            View page = getRootView().findViewById(Strips.SEARCH), toolbar = getRootView().findViewById(TOOLBAR);
            Menu menu = Popup.menu(toolbar);
            MenuItem item = menu.findItem(SEARCH_ITEM);
            if (item != null) {
                Popup.run(menu, item);
            } else if (page != null) {
                page.performClick();
            }
        } catch (Exception error) {
            Log.w("Inari", "search", error);
        }
    }

    private static ViewGroup items(ViewGroup bar) {
        for (int i = 0; i < bar.getChildCount(); i++) {
            View child = bar.getChildAt(i);
            if (child instanceof ViewGroup && ((ViewGroup) child).getChildCount() > 1
                    && ((ViewGroup) child).getChildAt(0) instanceof ViewGroup) {
                return (ViewGroup) child;
            }
        }
        return null;
    }

    private void build(ViewGroup items) {
        LinearLayout parent = (LinearLayout) bar.getParent();
        if (dock != null) {
            parent.removeView(dock);
            parent.removeView(tools.bar);
        }
        dock = new LinearLayout(getContext());
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setPadding(Look.dp(this, 10), 0, Look.dp(this, 10), 0);
        dock.setBackgroundColor(Look.INK);
        dock.setOutlineProvider(null);
        dock.setTranslationZ(Look.dp(this, 16));  // over the app's bar, which keeps its elevation
        tabs = new Tab[items.getChildCount()];
        for (int i = 0; i < tabs.length; i++) {
            Tab tab = tabs[i] = new Tab();
            tab.source = items.getChildAt(i);
            Bar.still(tab.source);
            int id = tab.source.getId();
            tab.icon = new Icon(id == CHATS ? Icon.CHATS : id == STATUS ? Icon.UPDATES : id == CALLS ? Icon.CALLS : id == GROUPS ? Icon.GROUPS : Icon.COMMUNITY,
                    Look.dp(this, 22), Look.MUTED);
            tab.cell = cell(dock, tab.icon, 1, view -> choose(tab));
            tab.label = (TextView) ((ViewGroup) tab.cell).getChildAt(0);
        }
        View search = cell(dock, new Icon(Icon.SEARCH, Look.dp(this, 22), Look.MUTED), 1, view -> search());
        search.setContentDescription(getContext().getString(android.R.string.search_go));
        View menu = cell(dock, new Icon(Icon.MENU, Look.dp(this, 22), Look.MUTED), 1, view ->
                Popup.open(view, getRootView().findViewById(TOOLBAR), new HashSet<>(Collections.singleton(SEARCH_ITEM)), getRootView().findViewById(FAB)));
        menu.setContentDescription("Menu");
        tools = new Tools(this);
        parent.addView(dock, parent.indexOfChild(bar) + 1, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0));
        parent.addView(tools.bar, parent.indexOfChild(dock) + 1, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0));
    }

    /** The bar changes at once; the page, which may take longer to build, follows in the next frame. */
    private void choose(Tab chosen) {
        for (Tab tab : tabs) {
            show(tab, tab == chosen);
        }
        held = SystemClock.uptimeMillis();
        post(chosen.source::performClick);
    }

    /** One button of a bar: the whole cell takes the tap. */
    static View cell(LinearLayout bar, Drawable icon, float weight, OnClickListener action) {
        FrameLayout cell = new FrameLayout(bar.getContext());
        TextView text = new TextView(bar.getContext());
        if (icon instanceof Icon) {
            icon.setBounds(0, 0, icon.getIntrinsicWidth(), icon.getIntrinsicHeight());
        }
        text.setCompoundDrawablesRelative(icon, null, null, null);
        text.setTextSize(13);
        text.setTextColor(Look.WHITE);
        text.setTypeface(Look.strong(bar.getContext()));
        text.setSingleLine(true);
        cell.addView(text, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        cell.setOnClickListener(action);
        Look.press(cell);
        bar.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight));
        return cell;
    }

    private void paint(Tab tab) {
        if (SystemClock.uptimeMillis() - held > HOLD_MS) {
            show(tab, tab.source.isSelected());
        }
    }

    private void show(Tab tab, boolean on) {
        if (tab.ready && on == tab.on) {
            return;
        }
        tab.ready = true;
        tab.on = on;
        CharSequence title = title(tab.source);
        tab.cell.setContentDescription(title);
        tab.cell.setSelected(on);
        tab.icon.state(on ? Look.WHITE : Look.MUTED, on);
        tab.label.setText(on ? title : "");
        tab.label.setCompoundDrawablePadding(on ? Look.dp(this, 7) : 0);
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) tab.cell.getLayoutParams();
        params.weight = on ? 1.8f : 1;
        tab.cell.setLayoutParams(params);
    }

    private static CharSequence title(View view) {
        if (view instanceof TextView && ((TextView) view).length() > 0) {
            return ((TextView) view).getText().toString();
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) {
            CharSequence found = title(((ViewGroup) view).getChildAt(i));
            if (found.length() > 0) {
                return found;
            }
        }
        return "";
    }
}
