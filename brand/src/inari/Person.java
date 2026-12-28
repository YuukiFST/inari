package inari;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;

/** The page of a contact in the theme's layout. The app's views stay in place and do the work; this one arranges them. */
public final class Person extends View implements ViewTreeObserver.OnPreDrawListener, ViewTreeObserver.OnGlobalLayoutListener {
    private static final int PAGE = 0x7f0b1010, BAR = 0x7f0b46f8, BACK = 0x7f0b4f13, PLACE = 0x7f0b20f4;
    private static final int WHO = 0x7f0b0fc3, WHO_ROW = 0x7f0b0fc5, BADGE = 0x7f0b0fa6, PHONE = 0x7f0b0fbb, ACTIONS = 0x7f0b0933;
    private static final int WALL = 0x7f0b33c2, ROUND = 0x7f0b4f0c, ABOUT = 0x7f0b437c;
    private static final int MOD = 0x7f0b6447, MOD_ROWS = 0x7f0b5b33, MOD_HINT = 0x7f0b5b34, MOD_SPACE = 0x7f0b642e;
    private static final int MEDIA = 0x7f0b0cab, MEDIA_TITLE = 0x7f0b2814, MEDIA_COUNT = 0x7f0b280f, MEDIA_STRIP = 0x7f0b2813;
    private static final int SETTINGS = 0x7f0b018c, SECURITY = 0x7f0b0f5e, GROUPS = 0x7f0b1c8e, COMMON = 0x7f0b1c90;
    /** Parts of the app's header that the cover replaces. They stay there, unseen, because the app still uses them. */
    private static final int[] REPLACED = {WALL, 0x7f0b0819, 0x7f0b4721, 0x7f0b337a, 0x7f0b3fff, 0x7f0b44ef};
    private static final int THUMB = 76, POLL = 2000;
    private static final ViewOutlineProvider ROUNDED = new ViewOutlineProvider() {
        @Override
        public void getOutline(View view, Outline outline) {
            outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), Look.dp(view, 14));
        }
    };

    private final TextPaint title = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final ColorDrawable fill = new ColorDrawable(Look.INK);
    private final Runnable poll = this::poll;
    private final boolean pt = Locale.getDefault().getLanguage().equals("pt");
    private boolean off, dirty = true, open, reading, here;
    private int skipped, inset, rows, drawn, switches = -1;
    private float middle;
    private View page, edge, menu;
    private ViewGroup header, body;
    private ListView list;
    private Cover cover;
    private Band face;
    private LinearLayout privacy, dress;
    private Object contact, jid;
    private Bitmap full;
    private long stamp;
    private String online = "";

    public Person(Context context, AttributeSet attrs) {
        super(context, attrs);
        title.setTextSize(Look.dp(this, 16));
        title.setTypeface(Look.strong(context));
        title.setColor(Look.WHITE);
        fill.setAlpha(0);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(this);
        getViewTreeObserver().addOnGlobalLayoutListener(this);
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        removeCallbacks(poll);
        if (visibility == VISIBLE) {
            post(poll);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(poll);
        getViewTreeObserver().removeOnPreDrawListener(this);
        getViewTreeObserver().removeOnGlobalLayoutListener(this);
        super.onDetachedFromWindow();
    }

    @Override
    public void onGlobalLayout() {
        dirty = true;
    }

    @Override
    public boolean onPreDraw() {
        if (off) {
            return true;
        }
        try {
            boolean moved = dirty && arrange();
            dirty = false;
            int now = body == null ? 0 : place();
            if (moved && now == drawn && skipped++ < 3) {  // the page is only seen once it is in its final place, but a scroll loses no frame
                return false;
            }
            drawn = now;
            skipped = 0;
            follow();
        } catch (Throwable error) {
            off = true;
            Log.w("Inari", "contact", error);
        }
        return true;
    }

    /** How far the page is from its start, in pixels. */
    private int place() {
        return list.getFirstVisiblePosition() > 0 ? cover.photoHeight() : -body.getTop();
    }

    /** Puts everything in place. True when that asked for another layout. */
    private boolean arrange() throws Exception {
        if (body == null && !find()) {
            return false;
        }
        boolean wide = page.getWidth() > page.getHeight();  // on its side the app shows the photo beside the page
        for (int id : REPLACED) {
            View part = header.findViewById(id);
            if (part != null) {
                part.setAlpha(wide ? 1 : 0);
            }
        }
        Look.show(cover, !wide);
        fold(body.findViewById(WHO_ROW), !wide);
        fold(body.findViewById(PHONE), !wide);
        fold(body.findViewById(ACTIONS), !wide);
        if (wide) {
            fill.setAlpha(255);
        } else {
            if (header.getBackground() != fill) {
                header.setBackground(fill);
            }
            edge();
            Still.keep(page, list);
            Bitmap picture = picture();
            cover.size(picture == null ? inset + Look.dp(this, 200)
                    : Math.min(Math.round(page.getWidth() * 0.86f), page.getHeight() / 2));
            Line.margins(cover, 0, -body.findViewById(PLACE).getLayoutParams().height);
            cover.photo(picture);
            cover.actions((ViewGroup) body.findViewById(ACTIONS));
            names();
            cover.wear(Kin.of(jid), face);
            cover.pen(header.findViewById(BAR), body.findViewById(PHONE));
        }
        about();
        media();
        mod();
        for (int id : new int[] {SETTINGS, SECURITY}) {
            View card = body.findViewById(id);
            if (card != null && (card.getPaddingTop() | card.getPaddingBottom()) != 0) {
                card.setPadding(card.getPaddingLeft(), 0, card.getPaddingRight(), 0);
            }
        }
        groups();
        for (int i = 0; i < list.getChildCount(); i++) {
            Line.tidy(list.getChildAt(i));
        }
        bar();
        return body.isLayoutRequested() || page.isLayoutRequested();
    }

    private boolean find() throws Exception {
        header = (ViewGroup) getParent();
        page = (View) header.getParent();
        View place = page.getId() == PAGE ? page.findViewById(PLACE) : null;
        View views = page.findViewById(android.R.id.list);
        if (place == null || !(views instanceof ListView) || !(place.getParent() instanceof LinearLayout)
                || page.findViewById(WHO) == null || !(page.findViewById(ACTIONS) instanceof ViewGroup)) {
            return false;  // not a person, or not built yet
        }
        list = (ListView) views;
        Activity activity = Popup.activity(getContext());
        contact = activity.getClass().getField("A2C").get(activity);
        jid = contact.getClass().getMethod("A0C", Class.class).invoke(contact, Class.forName("X.0CL"));
        online = String.valueOf(Class.forName("com.whatsapp.yo.yo").getMethod("getOnlineString").invoke(null));
        body = (ViewGroup) place.getParent();
        body.setBackgroundColor(Look.INK);
        getLayoutParams().width = getLayoutParams().height = ViewGroup.LayoutParams.MATCH_PARENT;
        requestLayout();
        cover = new Cover(getContext());
        cover.setOnClickListener(view -> press(face == null ? ROUND : WALL));
        cover.line.setOnClickListener(view -> press(PHONE));
        cover.line.setOnLongClickListener(view -> body.findViewById(PHONE).performLongClick());
        body.addView(cover, body.indexOfChild(place) + 1, new LinearLayout.LayoutParams(-1, -2));
        read();
        return true;
    }

    private void press(int id) {
        View target = page.findViewById(id);
        if (target != null) {
            target.performClick();
        }
    }

    /** Closed by height, so that the app may keep changing its visibility. */
    private static void fold(View view, boolean closed) {
        if (view != null) {
            Look.height(view, closed ? 0 : ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    /** The photo starts at the top of the screen, behind the clock. The app's layout knows how to keep its bar below it. */
    private void edge() throws Exception {
        for (View view = page; edge == null && view.getId() != android.R.id.content; view = (View) view.getParent()) {
            ViewGroup.LayoutParams params = view.getLayoutParams();
            int top = params instanceof ViewGroup.MarginLayoutParams ? ((ViewGroup.MarginLayoutParams) params).topMargin : 0;
            if (top > 0) {
                page.getClass().getMethod("setStatusBarInsetPx", int.class).invoke(page, top);
                inset = top;
                edge = view;
            }
            if (!(view.getParent() instanceof View)) {
                return;
            }
        }
        ViewGroup.MarginLayoutParams params = edge == null ? null : (ViewGroup.MarginLayoutParams) edge.getLayoutParams();
        if (params != null && params.topMargin != 0) {
            params.topMargin = 0;
            edge.setLayoutParams(params);
        }
    }

    private static Bitmap bitmap(View view) {
        Drawable drawable = view instanceof ImageView ? ((ImageView) view).getDrawable() : null;
        Bitmap bitmap = drawable instanceof BitmapDrawable ? ((BitmapDrawable) drawable).getBitmap() : null;
        return bitmap == null || bitmap.isRecycled() || bitmap.getWidth() < 8 ? null : bitmap;
    }

    /** The cover this person chose, else the photo: the file in full size when it is there, else what the app loaded. */
    private Bitmap picture() {
        Bitmap own = bitmap(header.findViewById(WALL)), round = bitmap(header.findViewById(ROUND));
        if (own != null && face == null) {
            face = new Band(getContext(), cover.name, 64);
            face.source = header.findViewById(ROUND);
            face.setOnClickListener(view -> press(ROUND));
            cover.tile(face, Look.dp(this, 64));
        }
        if (face != null) {
            face.sync(null);
        }
        return own != null ? own : full != null ? full : round;
    }

    /** Reads the photo file that the app keeps, away from the screen's thread, when there is one and it is new. */
    private void read() {
        if (reading) {
            return;
        }
        reading = true;
        long known = stamp;
        new Thread(() -> {
            Bitmap found = null;
            long time = 0;
            try {
                Object store = Class.forName("X.048").getMethod("A02", int.class).invoke(null, 1698);
                File file = (File) store.getClass().getMethod("A08", Class.forName("X.11R")).invoke(store, contact);
                time = file == null ? 0 : file.lastModified();
                found = time == 0 || time == known ? null : BitmapFactory.decodeFile(file.getPath());
            } catch (Throwable error) {
                Log.w("Inari", "photo file", error);
            }
            Bitmap photo = found;
            long now = time;
            post(() -> {
                reading = false;
                stamp = now;
                if (photo != null || now == 0 && full != null) {  // a new photo, or it was taken away
                    full = photo;
                    dirty = true;
                    invalidate();
                }
            });
        }, "inari-photo").start();
    }

    private void names() {
        TextView who = body.findViewById(WHO), phone = body.findViewById(PHONE);
        View badge = body.findViewById(BADGE);
        Drawable mark = badge instanceof ImageView && badge.getVisibility() == VISIBLE ? ((ImageView) badge).getDrawable() : null;
        cover.texts(who.getText(), mark, here, online, phone != null && phone.getVisibility() == VISIBLE ? phone.getText() : "");
    }

    private void about() {
        View about = body.findViewById(ABOUT);
        if (!(about instanceof ViewGroup)) {
            return;
        }
        Line.margins(about, Look.dp(this, Look.SIDE), 0);
        for (int i = 0; i < ((ViewGroup) about).getChildCount(); i++) {
            View child = ((ViewGroup) about).getChildAt(i);
            if (child instanceof TextView) {
                Look.text((TextView) child, 14, Look.READ, Look.regular(getContext()));
                ((TextView) child).setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                if (child.getPaddingStart() != 0) {
                    child.setPaddingRelative(0, Look.dp(this, 6), 0, Look.dp(this, 6));
                }
            }
        }
    }

    private void media() {
        View card = body.findViewById(MEDIA);
        if (card == null) {
            return;
        }
        TextView name = card.findViewById(MEDIA_TITLE), count = card.findViewById(MEDIA_COUNT);
        if (name != null && count != null) {
            Look.text(name, 15, Look.WHITE, Look.regular(getContext()));
            Look.text(count, 14, Look.MUTED, Look.regular(getContext()));
        }
        ViewGroup strip = card.findViewById(MEDIA_STRIP);
        int side = Look.dp(this, THUMB);
        for (int i = 0; strip != null && i < strip.getChildCount(); i++) {
            View thumb = strip.getChildAt(i);
            ViewGroup.LayoutParams params = thumb.getLayoutParams();
            if (params.width != side || params.height != side) {
                params.width = params.height = side;
                thumb.setLayoutParams(params);
                thumb.setOutlineProvider(ROUNDED);
                thumb.setClipToOutline(true);
            }
        }
    }

    /** The mod's options for this contact: one line with how many are on, and the options under it once it is pressed. */
    private void mod() {
        View card = body.findViewById(MOD), options = body.findViewById(MOD_ROWS), space = body.findViewById(MOD_SPACE);
        if (space != null && space.getParent() != body) {
            plain((ViewGroup) space.getParent());
        }
        if (!(card instanceof ViewGroup) || card.getParent() != body || !(options instanceof ViewGroup)) {
            return;
        }
        if (privacy == null) {
            plain((ViewGroup) card);
            privacy = Line.make(getContext(), pt ? "Privacidade deste contato" : "Privacy for this contact");
            privacy.setOnClickListener(view -> {
                open = !open;
                fold(card, !open);
                options.setAlpha(0);
                options.animate().alpha(1).setDuration(140).start();
            });
            View after = body.findViewById(SECURITY);
            if (after != null && after.getParent() == body) {
                body.removeView(card);
                body.addView(card, body.indexOfChild(after) + 1);
            }
            body.addView(privacy, body.indexOfChild(card), new LinearLayout.LayoutParams(-1, -2));
            Kin.open(getContext());
            dress = Line.make(getContext(), Look.say("Personalizar", "Customize"));
            dress.setOnClickListener(view -> {
                Band.keep(jid, bitmap(header.findViewById(ROUND)));
                Dress.open(Popup.activity(getContext()), Collections.singletonList(jid), cover.name.getText(), this::dressed);
            });
            body.addView(dress, body.indexOfChild(privacy), new LinearLayout.LayoutParams(-1, -2));
            dressed();
        }
        Look.show(privacy, card.getVisibility() == VISIBLE && options.getVisibility() == VISIBLE);
        fold(card, !open);
        Line.mod((ViewGroup) options, MOD_HINT);
        count(options);
    }

    private void dressed() {
        ((TextView) dress.getChildAt(1)).setText(Dress.summary(jid));
        cover.wear(Kin.of(jid), face);
    }

    private void count(View options) {
        int on = Line.on(options);
        if (on != switches) {
            switches = on;
            ((TextView) privacy.getChildAt(1)).setText(
                    on == 0 ? pt ? "Padrão" : "Default" : on + (pt ? on == 1 ? " ativa" : " ativas" : " on"));
        }
    }

    /** Takes away the bands that part the cards. */
    private static void plain(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            if (group.getChildAt(i).getClass() == View.class) {
                Look.show(group.getChildAt(i), false);
            }
        }
    }

    private void groups() {
        View card = body.findViewById(GROUPS);
        if (!(card instanceof ViewGroup)) {
            return;
        }
        plain((ViewGroup) card);
        TextView common = card.findViewById(COMMON);
        if (common != null) {
            Look.text(common, 14, Look.MUTED, Look.regular(getContext()));
        }
        Line.button(card.findViewById(0x7f0b11aa), 0x7f0b11ac, 0x7f0b11ae);
        Line.button(card.findViewById(0x7f0b026d), 0x7f0b0270, 0x7f0b0273);
        Look.show(card.findViewById(0x7f0b026e), false);  // it only repeats the name of the contact
    }

    private void bar() throws Exception {
        View bar = header.findViewById(BAR);
        if (bar == null || menu != null && menu.isAttachedToWindow()) {
            return;
        }
        menu = Popup.overflow(bar);
        if (menu != null) {
            bar.getClass().getMethod("setOverflowIcon", Drawable.class).invoke(bar, new Icon(Icon.MENU, Look.dp(this, 22), Look.WHITE));
            menu.setOnTouchListener(null);  // the app's own menu also opens by dragging
            menu.setOnClickListener(view -> Popup.open(view, bar, new HashSet<>(), null));
        }
    }

    /** What moves with the finger: the photo, and the bar that fills in as the name goes under it. */
    @SuppressWarnings("deprecation")  // the colour of the bar behind the clock still counts for the SDK the app targets
    private void follow() {
        if (body == null || cover.getVisibility() != VISIBLE) {
            return;
        }
        int now = list.getFirstVisiblePosition() * 1000 + list.getChildCount();
        if (now != rows) {  // rows that came in by scrolling
            rows = now;
            for (int i = 0; i < list.getChildCount(); i++) {
                if (list.getChildAt(i) != body) {
                    Line.tidy(list.getChildAt(i));
                }
            }
        }
        int gone = place();
        int start = cover.photoHeight() - inset - Look.dp(this, 48 + 60);
        int alpha = Math.max(0, Math.min(255, (gone - start) * 255 / Look.dp(this, 40)));
        cover.scrolled(gone);
        if (fill.getAlpha() != alpha) {
            fill.setAlpha(alpha);
            invalidate();
        }
        Activity activity = Popup.activity(getContext());
        if (inset > 0 && activity != null && activity.getWindow().getStatusBarColor() != 0) {
            activity.getWindow().setStatusBarColor(0);
        }
        View bar = header.findViewById(BAR), back = header.findViewById(BACK);
        if (bar != null && back != null) {
            middle = bar.getTop() + back.getTop() + back.getHeight() / 2f;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int alpha = fill.getAlpha();
        if (cover == null || cover.getVisibility() != VISIBLE || alpha == 0) {
            return;
        }
        title.setAlpha(alpha);
        int left = Look.dp(this, 56);
        CharSequence text = TextUtils.ellipsize(cover.name.getText().toString(), title, getWidth() - 2 * left, TextUtils.TruncateAt.END);
        canvas.drawText(text.toString(), left, middle - (title.ascent() + title.descent()) / 2, title);
    }

    private void poll() {
        if (!off && body != null) {
            Presence.watch(jid);
            boolean now = Presence.online(jid);
            if (now != here) {
                here = now;
                names();
            }
            if (privacy != null) {
                count(body.findViewById(MOD_ROWS));
            }
            read();
        }
        postDelayed(poll, POLL);
    }
}
