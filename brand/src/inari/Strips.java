package inari;

import android.content.Context;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewStub;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.lang.reflect.Field;
import java.util.ArrayList;

/**
 * Gives the chat list next to it the theme's compact rows. It is an empty view in the list's layout: it changes the rows after the
 * app builds them, so taps, selection, drafts, ticks and counters stay the app's own.
 * Any surprise in a row leaves that row as the app made it.
 */
public final class Strips extends View implements ViewTreeObserver.OnPreDrawListener, ViewGroup.OnHierarchyChangeListener {
    private static final int LIST = android.R.id.list;
    static final int MARK = 0x7f0b106c;
    // Ids written as numbers in the app's own row code (X.1rT, WDSListItem).
    private static final int START = 2131442588, CONTENT = 2131442593, SELECTOR = 2131431351, NAME = 2131431753,
            DATE = 2131431755, PHOTO = 0x7f0b0f81, LINE = 0x7f0b0818, TICK = 0x7f0b4283, TICK_STUB = 0x7f0b4284, MESSAGE = 2131443922, COUNTER = 2131431768, CHECK = 2131443182;
    static final int SEARCH = 0x7f0b2cf0;
    static final int FILTERS = 0x7f0b115e;
    /** Margin of a banner in its row, in dp, and the colour of the small texts over it. */
    static final int CARD = 8, OVER = 0xFFE4E4E4;
    private static final int ARCHIVE = 0x7f0b10f7, ARCHIVE_ICON = 0x7f0b0495, ARCHIVE_TEXT = 0x7f0b0494;
    private static final Object PLAIN = new Object();  // mark of a row that keeps the app's look

    private static Field holderInfo, infoKey;

    static final class Row {
        View view, content, counter, check;
        View counterStub, checkStub, tickStub;  // a stub leaves its parent when the app needs the real view
        TextView name, message, date;
        ImageView tick;
        Object ticked;
        Band band;
        Object key;
        Motif banner;
        int styled = -1;
        boolean chosen, asked;
    }

    private static final long LOOK_MS = 2000, STILL_MS = 300, ASK_MS = 60_000;

    private ViewGroup list;
    private View search, filters, archive;
    private Room room;
    private boolean stale = true;
    private long asked;
    /** Online has no event of its own in the list, so the visible rows are looked at while the list is on the screen. */
    private final Runnable look = new Runnable() {
        @Override
        public void run() {
            if (list == null || getWindowVisibility() != VISIBLE) {
                return;
            }
            boolean seen = seen(), ask = seen && SystemClock.uptimeMillis() - asked > ASK_MS;  // a new connection forgets who was asked
            if (ask) {
                asked = SystemClock.uptimeMillis();
            }
            for (int i = 0; seen && i < list.getChildCount(); i++) {
                Object mark = list.getChildAt(i).getTag(MARK);
                if (mark instanceof Row && ((Row) mark).key != null) {
                    if (ask || !((Row) mark).asked) {
                        ((Row) mark).asked = true;
                        Presence.watch(((Row) mark).key);
                    }
                    online((Row) mark);
                }
            }
            postDelayed(this, LOOK_MS);
        }
    };

    private static final ArrayList<Strips> LISTS = new ArrayList<>();
    private final Rect part = new Rect();
    private final Steady steady = new Steady();
    private Sweep sweep;
    private Slide slide;
    private Pick pick;
    private Fold fold;
    private boolean asking;

    static Row row(View child) {
        Object mark = child.getTag(MARK);
        return mark instanceof Row ? (Row) mark : null;
    }

    /** Something about the chats changed outside the lists. */
    static void again() {
        for (Strips strips : LISTS) {
            strips.list.invalidate();
        }
    }

    /** The name of a chat as its row shows it. */
    static CharSequence name(Object chat) {
        for (Strips strips : LISTS) {
            for (int i = 0; i < strips.list.getChildCount(); i++) {
                Row row = row(strips.list.getChildAt(i));
                if (row != null && chat.equals(row.key)) {
                    return row.name.getText().toString();
                }
            }
        }
        return "";
    }

    /** The selection that is on in this window, if any. */
    static Pick selecting(View root) throws Exception {
        for (Strips strips : LISTS) {
            if (strips.pick != null && strips.getRootView() == root && strips.pick.on()) {
                return strips.pick;
            }
        }
        return null;
    }

    public Strips(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(true);
        Look.share(context);
        Kin.open(context);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        View found = ((View) getParent()).findViewById(LIST);
        if (found instanceof ViewGroup) {
            list = (ViewGroup) found;
            list.setOnHierarchyChangeListener(this);
            list.getViewTreeObserver().addOnPreDrawListener(this);
            LISTS.add(this);
            sweep = new Sweep(list);
            list.setOnTouchListener(sweep);
            slide = new Slide(list);
            room = new Room(list);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (list != null) {
            list.setOnHierarchyChangeListener(null);
            list.getViewTreeObserver().removeOnPreDrawListener(this);
            list.setOnTouchListener(null);
            sweep.end();
            slide.end();
            LISTS.remove(this);
            list = null;
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        removeCallbacks(look);
        if (visibility == VISIBLE && list != null) {  // a photo may have changed meanwhile
            for (int i = 0; i < list.getChildCount(); i++) {
                Object mark = list.getChildAt(i).getTag(MARK);
                if (mark instanceof Row) {
                    ((Row) mark).key = null;
                }
            }
            asked = SystemClock.uptimeMillis();
            postDelayed(look, LOOK_MS);
        }
    }

    @Override
    public void onChildViewAdded(View parent, View child) {
        stale = true;
        prepare(child);
        refresh(child);  // the row is filled but not measured yet, so nothing here costs a second layout
    }

    @Override
    public void onChildViewRemoved(View parent, View child) {
        Slide.settle(child);
    }

    /** Whether any of the list is on the screen: the pages beside this one count as shown. */
    private boolean seen() {
        return list != null && list.isShown() && list.getGlobalVisibleRect(part);
    }

    @Override
    public boolean onPreDraw() {
        if (list != null && !seen()) {
            slide.forget();
        } else if (list != null) {
            try {
                around();
                if (!asking) {
                    asking = true;  // asked once: other pages have the same list and no selection
                    pick = sweep.pick = Pick.of(this);
                    fold = pick == null ? null : pick.fold();
                }
                if (fold != null && fold.look(filters)) {
                    slide.forget();  // another list, not chats that left this one
                }
                sweep.look();
            } catch (Throwable error) {
                Log.w("Inari", "list", error);
            }
            for (int i = 0; i < list.getChildCount(); i++) {
                View child = list.getChildAt(i);
                if (child.getTag(MARK) == null) {
                    prepare(child);
                }
                refresh(child);
            }
            if (!steady.draw(list)) {
                return false;
            }
            slide.look();
        }
        return true;
    }

    private void refresh(View child) {
        Object mark = child.getTag(MARK);
        if (mark instanceof Title) {
            ((Title) mark).look();
        } else if (mark instanceof Row) {
            try {
                update((Row) mark);
            } catch (Throwable error) {
                child.setTag(MARK, PLAIN);
                Log.w("Inari", "row", error);
            }
        }
    }

    /** What sits over the rows: the search bar goes, since search is in the bottom bar, and the filters become plain words. */
    private void around() {
        if (room.keep() | stale) {  // looking them up costs a walk over the whole list, too much for every frame
            stale = false;
            ViewGroup page = (ViewGroup) getParent();
            search = page.findViewById(SEARCH);
            filters = page.findViewById(FILTERS);
            archive = page.findViewById(ARCHIVE);
        }
        Look.show(search, false);
        if (filters != null && filters.getParent() instanceof FrameLayout) {
            Look.height(filters, Look.dp(this, 44));
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) filters.getLayoutParams();
            if (params.topMargin + params.bottomMargin != 0) {
                params.topMargin = params.bottomMargin = 0;
                filters.setLayoutParams(params);
            }
            FrameLayout frame = (FrameLayout) filters.getParent();
            if (filters.getAlpha() != 0) {
                filters.setAlpha(0);
            }
            if (filters.getTag(MARK) == null) {
                Words words = new Words(getContext(), (ViewGroup) filters);
                filters.setTag(MARK, words);
                frame.addView(words, new FrameLayout.LayoutParams(-1, -1));
            }
        }
        if (archive != null) {
            Look.height(archive, Look.dp(this, 40));
            Look.show(archive.findViewById(ARCHIVE_ICON), false);
            View text = archive.findViewById(ARCHIVE_TEXT);
            if (text instanceof TextView) {
                Look.text((TextView) text, 14, Look.MUTED, Look.regular(getContext()));
                if (text.getPaddingStart() != Look.dp(this, Look.SIDE)) {
                    text.setPaddingRelative(Look.dp(this, Look.SIDE), 0, 0, 0);
                }
            }
        }
    }

    private void prepare(View child) {
        if (child.getTag(MARK) != null) {
            return;
        }
        Title title = Title.of(child);
        child.setTag(MARK, title == null ? PLAIN : title);
        if (title != null) {
            return;
        }
        try {
            View start = child.findViewById(START), content = child.findViewById(CONTENT);
            View selector = child.findViewById(SELECTOR), message = child.findViewById(MESSAGE), name = child.findViewById(NAME);
            View date = child.findViewById(DATE);
            if (!(start instanceof FrameLayout) || !(content instanceof LinearLayout) || !(message instanceof TextView)
                    || !(name instanceof TextView) || !(date instanceof TextView) || selector == null
                    || !(content.getParent() instanceof LinearLayout) || start.getParent() != content.getParent()) {
                return;
            }
            LinearLayout bar = (LinearLayout) content.getParent();
            if (bar.getOrientation() != LinearLayout.HORIZONTAL) {
                return;
            }
            Row row = new Row();
            row.view = child;
            row.content = content;
            row.name = (TextView) name;
            row.message = (TextView) message;
            row.date = (TextView) date;
            row.band = new Band(getContext(), row.name, Look.TILE);
            View photo = child.findViewById(PHOTO);
            row.tickStub = child.findViewById(TICK_STUB);
            row.tick = image(child.findViewById(TICK));
            row.band.source = photo instanceof ImageView ? (ImageView) photo : null;

            // The round photo becomes an invisible button under ours: a tap there still opens the contact.
            bar.removeView(start);
            bar.addView(start, 0, photo());
            start.setAlpha(0);
            ViewGroup.LayoutParams fill = selector.getLayoutParams();
            fill.width = fill.height = ViewGroup.LayoutParams.MATCH_PARENT;
            selector.setLayoutParams(fill);
            bar.addView(row.band, 1, photo());

            ViewGroup line = (ViewGroup) message.getParent().getParent();
            for (int i = 0; i < line.getChildCount(); i++) {  // ticks and icons stay beside the first line
                ViewGroup.LayoutParams params = line.getChildAt(i).getLayoutParams();
                if (params instanceof LinearLayout.LayoutParams) {
                    ((LinearLayout.LayoutParams) params).gravity = Gravity.TOP | Gravity.START;
                }
            }
            row.message.setSingleLine(false);
            row.message.setEllipsize(TextUtils.TruncateAt.END);
            row.counterStub = child.findViewById(COUNTER);
            row.checkStub = child.findViewById(CHECK);
            if (row.counterStub == null) {
                row.counterStub = new View(getContext());
            }
            row.counter = inflated(row.counterStub);
            row.check = inflated(row.checkStub);
            child.setTag(MARK, row);
        } catch (Throwable error) {
            Log.w("Inari", "row", error);
        }
    }

    /** A place at the start of the row, over the padding of the texts. */
    private LinearLayout.LayoutParams photo() {
        int width = Look.dp(this, Look.TILE + 2 * Look.SIDE);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.MATCH_PARENT);
        params.setMarginEnd(-width);
        return params;
    }

    private void update(Row row) throws Exception {
        if (row.counter == null && row.counterStub.getParent() == null) {
            row.counter = row.view.findViewById(COUNTER);
        }
        if (row.check == null && row.checkStub != null && row.checkStub.getParent() == null) {
            row.check = row.view.findViewById(CHECK);
        }
        if (row.tickStub != null && row.tickStub.getParent() == null) {
            row.tickStub = null;
            row.tick = image(row.view.findViewById(TICK));
        }
        boolean unread = row.counter != null && row.counter.getVisibility() == VISIBLE;
        Object info = info(row.view.getTag());
        Object key = info == null ? null : infoKey.get(info);
        boolean chosen = pick == null ? row.check != null && row.check.getVisibility() == VISIBLE
                : key != null && pick.on() && pick.chats().contains(key);
        boolean leaves = key != null && Later.leaves(key);  // out at once, though the app deletes it later
        int height = Look.dp(this, Look.TILE + 16);
        // The same for every row: an emoji or the bold name of an unread chat is a little taller and would push the rows below.
        Look.height(row.view, leaves ? 0 : height);
        float alpha = key != null && Later.holds(key) ? 0.3f : 1;
        if (row.band.getAlpha() != alpha) {
            row.band.setAlpha(alpha);
            row.content.setAlpha(alpha);
        }

        int end = Look.dp(this, Look.SIDE), edge = Look.dp(this, 6);
        int side = Look.dp(this, Look.SIDE + Look.TILE + Look.GAP);
        if (row.view.getMinimumHeight() != height) {
            row.view.setMinimumHeight(height);
            ((View) row.content.getParent()).setMinimumHeight(height);
        }
        if (row.view.getPaddingTop() + row.view.getPaddingBottom() + row.view.getPaddingEnd() + row.view.getPaddingStart() != 0) {
            row.view.setPadding(0, 0, 0, 0);
        }
        ViewGroup lines = (ViewGroup) row.content;
        for (int i = 0; i < lines.getChildCount(); i++) {
            View line = lines.getChildAt(i);
            if (line.getId() == LINE) {
                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) line.getLayoutParams();
                if (params.topMargin != 0) {
                    params.topMargin = 0;
                    line.setLayoutParams(params);
                }
            } else if (line.getId() == NO_ID) {  // the mod's own spacer and divider
                Look.show(line, false);
            }
        }
        if (row.content.getPaddingStart() != side || row.content.getPaddingEnd() != end || row.content.getPaddingTop() != edge
                || row.content.getPaddingBottom() != edge) {
            row.content.setPaddingRelative(side, edge, end, edge);
        }
        Look.text(row.name, 15, unread || row.banner != null ? Look.WHITE : Look.READ, unread ? Look.strong(getContext()) : Look.regular(getContext()));
        Art.dress(row, key);
        int quiet = row.banner != null ? OVER : unread ? Look.SOFT : Look.MUTED;
        Look.text(row.date, 12, quiet, Look.regular(getContext()));
        boolean live = row.message.getCurrentTextColor() == Look.LIVE;  // typing or recording, painted by the app
        Look.text(row.message, 14, live ? Look.LIVE : quiet, Look.regular(getContext()));
        if (row.message.getMaxLines() != 1) {  // every row is as tall as the others, so a new message moves nothing
            row.message.setMaxLines(1);
        }
        if (chosen != row.chosen) {
            row.chosen = chosen;
            row.band.chosen = chosen;
            row.band.invalidate();
        }
        tick(row);
        row.band.sync(key);
        if (key != null && !key.equals(row.key)) {
            row.key = key;
            row.band.invalidate();  // the letter follows the name
            row.asked = false;  // asked once the list stands still, so contacts that only pass by cost no traffic
            removeCallbacks(look);
            postDelayed(look, STILL_MS);
            online(row);
        }
    }

    /** Sent, delivered and read go beside the time: both say how the message went, and every preview starts on one line. */
    private void tick(Row row) {
        if (row.tick == null) {
            return;
        }
        Drawable drawable = row.tick.getVisibility() == VISIBLE ? row.tick.getDrawable() : null;
        if (drawable != row.ticked) {
            row.ticked = drawable;
            Drawable copy = drawable == null || drawable.getConstantState() == null ? null
                    : drawable.getConstantState().newDrawable(getResources()).mutate();
            if (copy != null) {
                copy.setBounds(0, 0, Look.dp(this, 16), Look.dp(this, 16));
                if (row.tick.getImageTintList() != null) {
                    copy.setTintList(row.tick.getImageTintList());
                }
            }
            row.date.setCompoundDrawablesRelative(copy, null, null, null);
            row.date.setCompoundDrawablePadding(copy == null ? 0 : Look.dp(this, 3));
        }
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) row.tick.getLayoutParams();
        if (params.width != 1 || params.getMarginEnd() != -1) {  // one pixel: a view without a size asks for no frame when its picture changes
            params.width = 1;
            params.setMarginEnd(-1);
            row.tick.setLayoutParams(params);
            row.tick.setAlpha(0f);
        }
    }

    private static void online(Row row) {
        boolean online = Presence.online(row.key);
        if (online != row.band.online) {
            row.band.online = online;
            row.band.invalidate();
        }
    }

    private static ImageView image(View view) {
        return view instanceof ImageView ? (ImageView) view : null;
    }

    private static View inflated(View view) {
        return view instanceof ViewStub || view == null || view.getParent() == null ? null : view;
    }

    /** The chat shown by a row: X.1qs.A06, an X.1mw with its address in A01. */
    private static Object info(Object holder) throws Exception {
        if (holder == null) {
            return null;
        }
        if (holderInfo == null) {
            Class<?> chat = Class.forName("X.1mw");
            infoKey = chat.getField("A01");
            holderInfo = Class.forName("X.1qs").getField("A06");
        }
        if (!holderInfo.getDeclaringClass().isInstance(holder)) {
            return null;
        }
        Object info = holderInfo.get(holder);
        return infoKey.getDeclaringClass().isInstance(info) ? info : null;
    }
}
