package inari;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;
import java.util.Locale;

/** The first screen of the settings: the live blocks, then every screen of the mod with what it holds now. */
final class Deck extends LinearLayout {
    private static final int ART = 250;
    private static final String WALLPAPER = "Wallpaper";
    /** Icon, the row of the mod that opens the screen (0 is ours), its name here. A null starts the next block. */
    private static final Object[][] ROWS = {{Icon.LOCK, 0x7f0b5b0a, "Privacy"}, {Icon.MESSAGE, 0x7f0b620b, "Messages"},
        {Icon.BELL, 0x7f0b616a, "Alerts"}, null, {Icon.CHATS, 0x7f0b5b06, "Home"}, {Icon.CHAT, 0x7f0b5b02, "Chat"}, {Icon.PICTURE, 0, WALLPAPER},
        {Icon.LETTERS, 0x7f0b5b0e, "Font and language"}, {Icon.MOVE, 0x7f0b620d, "Motion"}, null,
        {Icon.PICTURE, 0x7f0b61c1, "Media"}, {Icon.SAVE, 0x7f0b6169, "Backup"}, {Icon.BIN, 0x7f0b620c, "Clean up"}};
    private static final int ABOUT = 0x7f0b5aff;

    private final Paint picture = new Paint(Paint.FILTER_BITMAP_FLAG), shade = new Paint(), edge = new Paint();
    private final RectF place = new RectF();
    private final Activity activity;
    private final Tile silent, seen, ticks, lock, other;
    private final Official official;
    private final TextView[] values = new TextView[ROWS.length];
    private Bitmap art;

    /** "old" is the mod's own list: its rows do the opening. */
    Deck(Activity activity, View old) {
        super(activity);
        this.activity = activity;
        setOrientation(VERTICAL);
        setWillNotDraw(false);
        int side = Look.dp(this, Look.SIDE), gap = Look.dp(this, 8);
        LinearLayout top = new LinearLayout(activity);
        top.addView(button(activity, Icon.BACK, "Back", this::back), new LayoutParams(Look.dp(this, 48), -1));
        top.addView(new View(activity), new LayoutParams(0, 0, 1));
        top.addView(button(activity, Icon.SEARCH, "Search settings", () -> Find.open(activity)), new LayoutParams(Look.dp(this, 52), -1));
        addView(top, new LayoutParams(-1, Look.dp(this, 48)));
        TextView title = new TextView(activity);
        Look.text(title, 27, Look.WHITE, Look.strong(activity));
        title.setLetterSpacing(-0.02f);
        title.setText("Settings");
        title.setPadding(side, Look.dp(this, 26), side, Look.dp(this, 14));
        addView(title);
        silent = new Tile(activity, Icon.SILENT, "Silent", () -> {
            Silence.set(activity, !Silence.on());
            refresh();
        });
        silent.setOnLongClickListener(view -> {
            Silence.system(activity);
            return true;
        });
        Silence.complete(activity);
        seen = new Tile(activity, Icon.EYE, "Last seen", () -> {
            Options.restart();  // the app reads this one only when it starts
            flip(Options.SEEN);
        });
        ticks = new Tile(activity, Icon.TICKS, "Ticks", () -> {
            Every.set(Every.READ, !Every.on(Every.READ));
            refresh();
        });
        lock = new Tile(activity, Icon.LOCK, "App lock", () -> Options.open(activity, "SecPrivacy", "Privacy", Options.LOCK));
        pair(silent, seen, side, gap);
        pair(ticks, lock, side, gap);
        official = new Official(activity);
        other = new Tile(activity, Icon.MESSAGE, "Official app", () -> {
            official.flip();
            refresh();
        });
        other.setOnLongClickListener(view -> official.choose(this::refresh));
        LayoutParams wide = new LayoutParams(-1, Look.dp(this, 70));
        wide.setMargins(side, gap, side, 0);
        addView(other, wide);
        Look.show(other, Official.installed(activity));
        official.arrived();
        for (int i = 0; i < ROWS.length; i++) {
            Object[] row = ROWS[i];
            if (row == null) {
                continue;
            }
            View source = old.findViewById((int) row[1]);
            boolean wallpaper = WALLPAPER.equals(row[2]);
            if (source == null && !wallpaper) {
                continue;
            }
            LinearLayout line = row(activity, new Icon((int) row[0], Look.dp(this, 20), 0xFFA8A8A8));
            boolean first = i == 0 || ROWS[i - 1] == null, last = i == ROWS.length - 1 || ROWS[i + 1] == null;
            Slab.under(line, (first ? Slab.TOP : 0) | (last ? Slab.BOTTOM : 0));
            ((TextView) line.getChildAt(1)).setText((String) row[2]);
            values[i] = (TextView) line.getChildAt(2);
            line.setOnClickListener(view -> {
                if (wallpaper) {
                    Gallery.open(activity, () -> {
                        hang();
                        refresh();
                    });
                    return;
                }
                source.setTag(row[2]);  // the mod takes the title of the next screen from here
                source.performClick();
            });
            LayoutParams at = new LayoutParams(-1, -2);
            at.setMargins(side, first ? Look.dp(this, 12) : 0, side, 0);
            addView(line, at);
        }
        TextView end = new TextView(activity);
        Look.text(end, 12, 0xFF7A7A7A, Look.regular(activity));
        end.setText("About Inari");
        end.setGravity(Gravity.CENTER);
        end.setOnClickListener(view -> old.findViewById(ABOUT).performClick());
        Look.press(end);
        addView(end, new LayoutParams(-1, Look.dp(this, 48)));
        refresh();
    }

    @SuppressWarnings("deprecation")  // what the back gesture itself calls in this app
    private void back() {
        activity.onBackPressed();
    }

    static View button(Context context, int kind, String name, Runnable tap) {
        ImageView button = new ImageView(context);
        button.setScaleType(ImageView.ScaleType.CENTER);
        button.setImageDrawable(new Icon(kind, Look.dp(button, 22), Look.WHITE));
        button.setContentDescription(name);
        button.setOnClickListener(view -> tap.run());
        Look.press(button);
        return button;
    }

    /** One line: an icon if there is one, the name and what it holds, at the right. */
    static LinearLayout row(Context context, Icon icon) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Look.dp(row, 46));
        row.setPadding(Look.dp(row, icon == null ? Look.SIDE : 14), 0, Look.dp(row, icon == null ? Look.SIDE : 14), 0);
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(0x26FFFFFF), null, Slab.shape(row, 0, Look.WHITE)));
        if (icon != null) {
            ImageView image = new ImageView(context);
            image.setImageDrawable(icon);
            row.addView(image, new LayoutParams(Look.dp(row, 20), Look.dp(row, 20)));
        }
        TextView name = new TextView(context), value = new TextView(context);
        Look.text(name, 15, Look.WHITE, Look.regular(context));
        name.setPadding(icon == null ? 0 : Look.dp(row, 13), 0, Look.dp(row, 12), 0);
        row.addView(name, new LayoutParams(0, -2, 1));
        Look.text(value, 13, Look.MUTED, Look.regular(context));
        row.addView(value);
        return row;
    }

    private void pair(Tile left, Tile right, int side, int gap) {
        LinearLayout pair = new LinearLayout(activity);
        pair.setPadding(side, 0, side, 0);
        pair.setClipChildren(false);
        LayoutParams first = new LayoutParams(0, Look.dp(this, 78), 1), second = new LayoutParams(0, Look.dp(this, 78), 1);
        second.leftMargin = gap;
        pair.addView(left, first);
        pair.addView(right, second);
        LayoutParams at = new LayoutParams(-1, -2);
        at.topMargin = left == silent ? 0 : gap;
        addView(pair, at);
    }

    private void flip(String key) {
        Options.set(key, !Options.on(key, true, false));
        refresh();
    }

    /** On the way back from another screen, or from Android's question about the VPN. */
    void returned() {
        official.answered();
        refresh();
    }

    /** Reads the settings again: at the start, after a tap and on the way back from another screen. */
    void refresh() {
        boolean quiet = Silence.on(), frozen = Options.on(Options.SEEN, true, false);
        boolean hidden = Every.on(Every.READ), locked = Options.locked();
        silent.show(quiet, quiet ? "No calls, alerts or sounds" : "Calls and alerts ring");
        seen.show(frozen, frozen ? "Frozen" : "Everyone sees it live");
        ticks.show(hidden, !hidden ? "Blue when I read" : Options.on(Options.REPLY, true, false) ? "Blue after I reply" : "Never blue");
        lock.show(locked, locked ? "On" : "Off");
        boolean paused = Plan.paused(activity);
        other.show(paused, official.state());
        if (paused && !Pause.up() && !Plan.visiting(activity) && isAttachedToWindow()) {
            postDelayed(() -> other.show(Plan.paused(activity), official.state()), 500);  // Android takes a moment to put it up
        }
        Context context = getContext();
        new Thread(() -> {
            List<Index.Entry> all = Index.read(context);
            post(() -> count(all, quiet));
        }, "inari-index").start();
    }

    private void count(List<Index.Entry> all, boolean quiet) {
        for (int i = 0; i < ROWS.length; i++) {
            if (values[i] == null) {
                continue;
            }
            String name = (String) ROWS[i][2];
            int on = Index.count(all, name);
            String value = name.equals("Font and language") ? Locale.getDefault().getDisplayLanguage()
                    : name.equals(WALLPAPER) ? Wall.chosen(activity).name : name.equals("Alerts") ? quiet ? "Silent" : "" : on == 0 ? "" : on + " on";
            if (!value.contentEquals(values[i].getText())) {
                values[i].setText(value);
            }
        }
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        int end = Look.dp(this, ART);
        shade.setShader(new LinearGradient(0, end * 0.3f, 0, end, Look.INK & 0xFFFFFF, Look.INK, Shader.TileMode.CLAMP));
        edge.setShader(new LinearGradient(0.21f * width, 0, 0.42f * width, 0, Look.INK, Look.INK & 0xFFFFFF, Shader.TileMode.CLAMP));
        hang();
    }

    /** The chosen wallpaper behind the title. */
    private void hang() {
        art = Wall.ready(activity);
        if (art == null) {
            Wall.fetch(this, () -> {
                art = Wall.ready(activity);
                invalidate();
            });
        }
        invalidate();
    }

    /** The wallpaper behind the title, fading into the black before the rows start. */
    @Override
    protected void onDraw(Canvas canvas) {
        if (art == null || !canvas.isHardwareAccelerated()) {
            return;
        }
        Wall.Art from = Wall.chosen(activity);
        float width = from.size * getWidth(), height = width * art.getHeight() / art.getWidth(), end = Look.dp(this, ART);
        float left = from.left * getWidth(), top = from.top * getWidth();  // its subject, at the right of the title
        place.set(left, top, left + width, top + height);
        picture.setAlpha(170);
        canvas.save();
        canvas.clipRect(0, 0, getWidth(), end);
        canvas.drawBitmap(art, null, place, picture);
        canvas.drawRect(0, 0, getWidth(), end, shade);
        canvas.drawRect(0, 0, getWidth(), end, edge);
        canvas.restore();
    }

    /** Puts this screen in the place of the mod's list, whose rows stay in the tree unseen. */
    static Deck over(Activity activity, ViewGroup page) {
        for (int i = 0; i < page.getChildCount(); i++) {
            page.getChildAt(i).setVisibility(GONE);
        }
        Deck deck = new Deck(activity, page);
        page.addView(deck, new LayoutParams(-1, -2));
        return deck;
    }
}
