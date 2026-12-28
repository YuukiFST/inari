package inari;

import android.content.Context;
import android.graphics.ColorFilter;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.HashSet;

/** The bar at the top of a chat in the theme's size: photo, name and live status. An empty view beside the toolbar. */
public final class Head extends View implements ViewTreeObserver.OnPreDrawListener {
    private static final int BAR = 0x7f0b46f8, NAME = 0x7f0b1065, STATUS = 0x7f0b1069, PHOTO = 0x7f0b1068, SEND = 0x7f0b3e20;
    private static final int TYPING = 0x7f121564, RECORDING = 0x7f121565;
    private static final int HEIGHT = 48, TILE = 32;
    private static final ColorFilter DARK = new PorterDuffColorFilter(Look.INK, PorterDuff.Mode.SRC_IN);

    private final Steady steady = new Steady();
    private boolean off;
    private View bar, menu;
    private ViewGroup send;
    private TextView name, status;
    private CharSequence shownStatus;
    private String online;
    private int statusColor;
    private long looked;
    private Band tile;
    private final Wall.Hook wall = new Wall.Hook();
    private final Field field = new Field();
    private final Follow follow = new Follow();
    private final Seen seen = new Seen();
    private final Aura aura = new Aura();
    private boolean plain;

    public Head(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(true);
        Kin.open(context);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(this);
        Bubble.motif = null;
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onPreDraw() {
        if (!off) {
            try {
                update();
            } catch (Throwable error) {
                off = true;
                Log.w("Inari", "header", error);
            }
        }
        return off || bar == null || steady.draw(bar);
    }

    private void update() throws Exception {
        wall.sync(this, aura.motif());
        if (bar == null || !bar.isAttachedToWindow()) {
            bar = ((View) getParent()).findViewById(BAR);
            name = null;
        }
        if (bar == null) {
            return;
        }
        Look.height(bar, Look.dp(this, HEIGHT));
        if (bar.getMinimumHeight() != Look.dp(this, HEIGHT)) {
            bar.setMinimumHeight(Look.dp(this, HEIGHT));
        }
        if (name == null) {
            name = bar.findViewById(NAME);
            status = bar.findViewById(STATUS);
            if (name == null) {
                return;
            }
            View round = bar.findViewById(PHOTO);
            if (round instanceof ImageView && round.getParent() instanceof FrameLayout) {
                FrameLayout frame = (FrameLayout) round.getParent();
                for (int i = 0; i < frame.getChildCount(); i++) {
                    frame.getChildAt(i).setAlpha(0);
                }
                tile = new Band(getContext(), name, TILE);
                tile.source = (ImageView) round;
                frame.addView(tile, new FrameLayout.LayoutParams(-1, -1));
            }
            bar.getClass().getMethod("setOverflowIcon", Drawable.class)
                    .invoke(bar, new Icon(Icon.MENU, Look.dp(this, 22), Look.WHITE));
        }
        Look.text(name, 15, Look.WHITE, Look.strong(getContext()));
        if (tile != null) {
            tile.sync(chat());
        }
        if (status != null && status.getText() != shownStatus) {
            if (online == null) {
                online = String.valueOf(call("com.whatsapp.yo.yo", "getOnlineString"));
                statusColor = status.getCurrentTextColor();
            }
            shownStatus = status.getText();
            String now = shownStatus.toString();
            boolean here = now.contentEquals(online) || now.contentEquals(getContext().getText(TYPING))
                    || now.contentEquals(getContext().getText(RECORDING));
            status.setTextColor(here ? Look.LIVE : statusColor);
            if (tile != null && tile.online != here) {
                tile.online = here;
                tile.invalidate();
            }
        }
        boolean look = SystemClock.uptimeMillis() - looked > 300;  // both may come late, but not every frame
        if (look) {
            looked = SystemClock.uptimeMillis();
        }
        if (look && (menu == null || !menu.isAttachedToWindow())) {
            menu = Popup.overflow(bar);
            if (menu != null) {
                menu.setOnTouchListener(null);  // the app's own menu also opens by dragging
                menu.setOnClickListener(view -> Popup.open(view, bar, new HashSet<>(), null));
            }
        }
        light(look);
        field.sync(this, send, look, aura.motif());
        follow.look(this, look);
        seen.look(follow.list(), follow.rows());
        if (!plain) {
            try {
                aura.look(this, bar, tile, follow);
            } catch (Exception error) {  // the chat stays as the theme draws it
                plain = true;
                Log.w("Inari", "aura", error);
            }
        }
    }

    /** Whose photo this is, once the name is there: the photo may leave its view for a moment, and the same chat keeps it. */
    private Object chat() {
        return name.length() == 0 ? null : "head " + name.getText();
    }

    /** The send button is the one white shape of the screen, so its icons turn dark. */
    private void light(boolean look) {
        if (look && (send == null || !send.isAttachedToWindow())) {
            View found = getRootView().findViewById(SEND);
            send = found instanceof ViewGroup ? (ViewGroup) found : null;
        }
        for (int i = 0; send != null && i < send.getChildCount(); i++) {
            View child = send.getChildAt(i);
            if (child instanceof ImageView && ((ImageView) child).getColorFilter() != DARK) {
                ((ImageView) child).setColorFilter(DARK);
            }
        }
    }

    private static Object call(String type, String method) throws Exception {
        return Class.forName(type).getMethod(method).invoke(null);
    }
}
