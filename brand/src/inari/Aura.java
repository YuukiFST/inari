package inari;

import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;

/** Dresses an open chat in the motif chosen for it: the bar, the bubbles, the photo and what falls when it opens. Wall and Field do their parts. */
final class Aura {
    private String address = "";
    private int version = -1;
    private Kin.Style style = Kin.PLAIN;
    private Motif worn;
    private Drawable before;
    private Art.Banner strip;
    private boolean opened;

    /** What the chat wears, or null. */
    Motif motif() {
        return style.chat;
    }

    /** Called before a frame. */
    void look(View header, View bar, Band tile, Follow follow) throws Exception {
        String now = chat(header, follow);
        if (!now.equals(address) || version != Kin.version) {
            opened &= now.equals(address);
            address = now;
            version = Kin.version;
            style = Kin.at(now);
        }
        Bubble.motif = style.chat;
        if (style.chat != worn) {
            worn = style.chat;
            opened = false;  // a new motif falls too, when it was chosen from inside the chat
            if (follow.list() != null) {
                repaint(follow.list());
            }
        }
        if (tile != null && tile.frame != style.frame) {
            tile.frame = style.frame;
            for (View view = tile; view != bar && view.getParent() instanceof ViewGroup; view = (View) view.getParent()) {
                ((ViewGroup) view.getParent()).setClipChildren(false);  // the frame is a little larger than the photo
                ((ViewGroup) view.getParent()).setClipToPadding(false);
            }
            tile.invalidate();
        }
        dress(bar);
        if (!opened && style.chat != null && header.hasWindowFocus()) {
            opened = true;
            if (!style.calm) {
                Rain.fall(header, style.chat, address, Since.today(style.since));
            }
        }
    }

    /** The bar takes the motif as a strip, and gets its own background back when the motif goes. */
    private void dress(View bar) {
        if (style.chat == null) {
            if (strip != null && bar.getBackground() == strip) {
                put(bar, before);
            }
            strip = null;
            before = null;
            return;
        }
        if (strip == null || bar.getBackground() != strip) {
            before = bar.getBackground();
            strip = new Art.Banner(bar, 0, 0, Art.Kind.STRIP);
            put(bar, strip);
        }
        strip.show(style.chat);
    }

    /** A background may bring a padding of its own; the bar keeps the one it has. */
    private static void put(View bar, Drawable background) {
        int left = bar.getPaddingLeft(), top = bar.getPaddingTop(), right = bar.getPaddingRight(), bottom = bar.getPaddingBottom();
        bar.setBackground(background);
        bar.setPadding(left, top, right, bottom);
    }

    /** The address of this chat: its messages say it, and the request that opened it does while there are none. */
    private String chat(View header, Follow follow) throws Exception {
        Object chat = follow.chat();
        if (chat != null) {
            return Kin.address(chat);
        }
        if (!address.isEmpty()) {
            return address;
        }
        Activity activity = Popup.activity(header.getContext());
        String asked = activity == null || activity.getIntent() == null ? null : activity.getIntent().getStringExtra("jid");
        return asked == null ? "" : asked;
    }

    private static void repaint(View view) {
        view.invalidate();
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) {
            repaint(((ViewGroup) view).getChildAt(i));
        }
    }
}
