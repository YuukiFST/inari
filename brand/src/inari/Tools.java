package inari;

import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** What can be done with the selected chats, in the place of the tabs, where the thumb already is. The items are the app's own. */
final class Tools {
    /** Archive, delete, mute, pin and read, each with its opposite: the app shows one of the two. */
    private static final int[][] MAIN = {{0x7f0b298c, 0x7f0b29a5}, {Later.DELETE}, {0x7f0b29f8, 0x7f0b2a53, 0x7f0b560e, 0x7f0b5610},
            {0x7f0b29a3, 0x7f0b29ab}, {0x7f0b299e, 0x7f0b299f}};

    private final View home;
    final LinearLayout bar;
    private final TextView count;
    private List<MenuItem> shown = new ArrayList<>();
    private Pick pick;

    Tools(View home) {
        this.home = home;
        bar = new LinearLayout(home.getContext());
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Look.dp(home, 10), 0, Look.dp(home, 10), 0);
        bar.setBackgroundColor(Look.INK);
        bar.setOutlineProvider(null);
        bar.setTranslationZ(Look.dp(home, 17));  // over the tabs
        bar.setClickable(true);  // and they get no taps
        bar.setVisibility(View.GONE);
        View close = Home.cell(bar, new Icon(Icon.CLOSE, Look.dp(home, 22), Look.WHITE), 1.3f, view -> close());
        close.setContentDescription(home.getContext().getString(android.R.string.cancel));
        count = (TextView) ((FrameLayout) close).getChildAt(0);
        count.setTextSize(16);
        count.setCompoundDrawablePadding(Look.dp(home, 8));
    }

    private void close() {
        try {
            if (pick != null) {
                pick.close();
            }
        } catch (Exception error) {
            Log.w("Inari", "tools", error);
        }
    }

    /** Before each frame. With no selection the tabs are back. */
    void update(Pick selection) throws Exception {
        pick = selection;
        if (selection == null) {
            Look.show(bar, false);
            return;
        }
        String size = String.valueOf(pick.chats().size());
        if (!size.contentEquals(count.getText())) {
            count.setText(size);
        }
        Menu menu = pick.menu();
        List<MenuItem> items = new ArrayList<>();
        for (int[] same : MAIN) {
            for (int id : same) {
                MenuItem item = menu.findItem(id);
                if (item != null && item.isVisible()) {
                    items.add(item);
                    break;
                }
            }
        }
        if (!items.equals(shown)) {
            build(menu, items);
        }
        if (bar.getVisibility() != View.VISIBLE) {
            bar.setVisibility(View.VISIBLE);
            bar.setAlpha(0);
            bar.setTranslationY(Look.dp(home, 10));
            bar.animate().alpha(1).translationY(0).setDuration(120).setInterpolator(new DecelerateInterpolator(2)).start();
        }
    }

    private void build(Menu menu, List<MenuItem> items) {
        shown = items;
        bar.removeViews(1, bar.getChildCount() - 1);
        HashSet<Integer> ids = new HashSet<>();
        for (MenuItem item : items) {
            Drawable icon = Popup.icon(item, Look.WHITE);
            if (icon == null) {
                continue;  // it stays under More, where it has a name
            }
            ids.add(item.getItemId());
            icon.setBounds(0, 0, Look.dp(home, 22), Look.dp(home, 22));
            View cell = Home.cell(bar, icon, 1, view -> run(menu, item));
            cell.setContentDescription(item.getTitle());
            if (Build.VERSION.SDK_INT >= 26) {
                cell.setTooltipText(item.getTitle());  // a long press says the name
            }
        }
        View dress = Home.cell(bar, new Icon(Icon.BRUSH, Look.dp(home, 22), Look.WHITE), 1, view -> dress());
        dress.setContentDescription(Look.say("Personalizar", "Customize"));
        if (Build.VERSION.SDK_INT >= 26) {
            dress.setTooltipText(dress.getContentDescription());
        }
        View more = Home.cell(bar, new Icon(Icon.MORE, Look.dp(home, 22), Look.WHITE), 1,
                view -> Popup.rest(view, menu, ids, item -> run(menu, item)));
        more.setContentDescription("More");
    }

    /** The page takes the chats that are selected, and the selection ends. */
    private void dress() {
        try {
            List<Object> chats = new ArrayList<>(pick.chats());
            CharSequence name = chats.size() == 1 ? Strips.name(chats.get(0)) : chats.size() + Look.say(" conversas", " chats");
            Dress.open(Popup.activity(home.getContext()), chats, name, () -> {});
            pick.close();
        } catch (Exception error) {
            Log.w("Inari", "customize", error);
        }
    }

    private void run(Menu menu, MenuItem item) {
        if (pick != null) {
            Later.before(home, pick, item.getItemId());
            Popup.run(menu, item);
        }
    }
}
