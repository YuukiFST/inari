package inari;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

/** The theme's menu. Its rows are the items of the app's own menu, which also runs what was chosen. */
final class Popup {
    private static final int ROW = 44, WIDTH = 240, GHOST = 0x7f0b5be4, SETTINGS = 0x7f0b2a37, NEW_GROUP = 0x7f0b2a03, STARRED = 0x7f0b2a47, READ_ALL = 0x7f0b299d;
    /** New group, starred, mark all as read, the two switches and settings: what the home menu is opened for. */
    private static final List<Integer> DAILY = Arrays.asList(NEW_GROUP, STARRED, READ_ALL, -1, SETTINGS);

    private Popup() {}

    static Menu menu(View toolbar) throws Exception {
        return (Menu) toolbar.getClass().getMethod("getMenu").invoke(toolbar);
    }

    static Activity activity(Context context) {
        while (context instanceof ContextWrapper && !(context instanceof Activity)) {
            context = ((ContextWrapper) context).getBaseContext();
        }
        return context instanceof Activity ? (Activity) context : null;
    }

    /** The app's three-dot button: the only image in the bar that is not the view of a menu item. */
    static ImageView overflow(View toolbar) throws Exception {
        View group = Look.find(toolbar, "ActionMenuView");
        if (!(group instanceof ViewGroup)) {
            return null;
        }
        Menu menu = menu(toolbar);
        HashSet<View> own = new HashSet<>();
        for (int i = 0; i < menu.size(); i++) {
            own.add(menu.getItem(i).getActionView());
        }
        for (int i = ((ViewGroup) group).getChildCount() - 1; i >= 0; i--) {
            View child = ((ViewGroup) group).getChildAt(i);
            if (child instanceof ImageView && !own.contains(child)) {
                return (ImageView) child;
            }
        }
        return null;
    }

    /** Runs one item. Many of the mod's items share an id, so the menu is asked for the item itself. */
    static void run(Menu menu, MenuItem item) {
        View own = item.getActionView();
        if (own != null && own.hasOnClickListeners()) {
            own.performClick();
            return;
        }
        try {
            for (Method method : menu.getClass().getMethods()) {
                Class<?>[] types = method.getParameterTypes();
                if (method.getReturnType() == boolean.class && types.length == 3 && types[0] == MenuItem.class && types[2] == int.class) {
                    method.invoke(menu, item, null, 0);
                    return;
                }
            }
        } catch (Exception error) {
            Log.w("Inari", "menu", error);
        }
        menu.performIdentifierAction(item.getItemId(), 0);
    }

    private static int place(MenuItem item) {
        int at = DAILY.indexOf(item.getItemId());
        return at >= 0 ? at : TextUtils.isEmpty(item.getTitle()) ? 3 : 10;  // the switches come after the actions
    }

    private static String settings() {
        try {
            return String.valueOf(Class.forName("com.whatsapp.yo.yo").getMethod("getString", String.class).invoke(null, "yoMods"));
        } catch (Exception error) {
            return "";
        }
    }

    /** What a chosen item does. */
    interface Action {
        void run(MenuItem item);
    }

    /** The app's own drawing for the item, in a colour of the theme. */
    static Drawable icon(MenuItem item, int color) {
        Drawable own = item.getIcon();
        if (own == null && TextUtils.isEmpty(item.getTitle()) && item.getActionView() instanceof ImageView) {
            own = ((ImageView) item.getActionView()).getDrawable();
        }
        return tinted(own, color);
    }

    /** A copy of one of the app's drawings in a colour of the theme. */
    static Drawable tinted(Drawable own, int color) {
        if (own == null || own.getConstantState() == null) {
            return null;
        }
        Drawable copy = own.getConstantState().newDrawable().mutate();
        copy.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
        return new Whole(copy);
    }

    /** The theme's drawing for a row of the home menu, or null. A switch that is on is filled and white, like the open tab. */
    private static Icon drawn(View on, MenuItem item, boolean fox) {
        int id = item.getItemId(), size = Look.dp(on, 20);
        if (TextUtils.isEmpty(item.getTitle())) {
            boolean ghost = id == GHOST;
            Icon icon = new Icon(ghost ? Icon.GHOST : Icon.PLANE, size, Look.MUTED);
            if (active(ghost ? "fmGhostMode" : "getAirplaneMode")) {
                icon.state(Look.WHITE, true);
            }
            return icon;
        }
        int kind = fox ? Icon.FOX : id == NEW_GROUP ? Icon.NEW_GROUP : id == STARRED ? Icon.STAR : id == READ_ALL ? Icon.TICKS
                : id == SETTINGS ? Icon.GEAR
                : item.getActionView() != null && item.getActionView().getClass().getSimpleName().equals("GetProfile") ? Icon.PERSON : -1;
        return kind < 0 ? null : new Icon(kind, size, Look.MUTED);
    }

    private static boolean active(String mode) {
        try {
            return (Boolean) Class.forName("com.whatsapp.yo.yo").getMethod(mode).invoke(null);
        } catch (Exception error) {
            Log.w("Inari", "mode", error);
            return false;
        }
    }

    /** The mod's two switches in the home bar are icons with no name. */
    private static String name(MenuItem item, boolean plane) {
        boolean pt = Locale.getDefault().getLanguage().equals("pt");
        return item.getItemId() == GHOST ? pt ? "Modo fantasma" : "Ghost mode" : plane ? pt ? "Modo avião" : "Airplane mode" : "";
    }

    /** Opens the items that the bar does not already show, above or below the button that was pressed. */
    static void open(View button, View toolbar, HashSet<Integer> skip, View extra) {
        try {
            Menu menu = menu(toolbar);
            Activity activity = activity(button.getContext());
            if (activity != null) {
                activity.onPrepareOptionsMenu(menu);
            }
            View group = Look.find(toolbar, "ActionMenuView");
            HashSet<Integer> shown = new HashSet<>(skip);
            for (int i = 0; toolbar.isShown() && group instanceof ViewGroup && i < ((ViewGroup) group).getChildCount(); i++) {
                shown.add(((ViewGroup) group).getChildAt(i).getId());
            }
            show(button, menu, shown, extra, false, item -> run(menu, item));
        } catch (Throwable error) {
            Log.w("Inari", "menu", error);
        }
    }

    /** The items of a selection that its bar has no room for. */
    static void rest(View button, Menu menu, HashSet<Integer> shown, Action action) {
        show(button, menu, shown, null, false, action);
    }

    private static void show(View button, Menu items, HashSet<Integer> skip, View extra, boolean more, Action action) {
        Context context = button.getContext();
        LinearLayout rows = new LinearLayout(context);
        rows.setOrientation(LinearLayout.VERTICAL);
        int pad = Look.dp(button, 6), row = Look.dp(button, ROW), width = Look.dp(button, WIDTH), count = 0;
        rows.setPadding(pad, pad, pad, pad);
        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(rows);
        GradientDrawable sheet = new GradientDrawable();
        sheet.setColor(Look.SHEET);
        sheet.setCornerRadius(Look.dp(button, 18));
        sheet.setStroke(Look.dp(button, 1), Look.EDGE);
        scroll.setBackground(sheet);
        scroll.setClipToOutline(true);
        PopupWindow window = new PopupWindow(scroll, width, ViewGroup.LayoutParams.WRAP_CONTENT, true);
        ArrayList<MenuItem> chosen = new ArrayList<>(), rest = new ArrayList<>();
        HashMap<MenuItem, CharSequence> titles = new HashMap<>();
        boolean plane = false, home = false;
        String own = items instanceof SubMenu ? "" : settings();
        for (int i = 0; i < items.size(); i++) {
            MenuItem item = items.getItem(i);
            CharSequence title = item.getTitle();
            boolean named = !TextUtils.isEmpty(title);
            if (!named && item.getActionView() != null) {
                title = name(item, !plane);
                plane |= item.getItemId() != GHOST;
            }
            if (!item.isVisible() || skip.contains(item.getItemId()) || TextUtils.isEmpty(title)) {
                continue;
            }
            titles.put(item, title);
            home |= item.getItemId() == SETTINGS;
            boolean daily = !named || DAILY.contains(item.getItemId()) || title.toString().contentEquals(own);
            (daily ? chosen : rest).add(item);
        }
        if (home) {
            Collections.sort(chosen, (one, two) -> place(one) - place(two));
        } else {  // only the home menu is long enough to need two levels
            chosen.addAll(rest);
            rest.clear();
        }
        if (home && !more) {
            Silence.complete(context);
            flip(rows, window, Look.say("Silenciar Inari", "Silence Inari"), Icon.SILENT, Silence::on, () -> Silence.set(context, !Silence.on()));
            count++;
            if (Official.installed(context)) {
                official(rows, window);
                count++;
            }
        }
        if (more) {
            chosen = rest;
            rest = new ArrayList<>();
        } else if (extra != null && !TextUtils.isEmpty(extra.getContentDescription())) {  // the round button of the page
            row(rows, extra.getContentDescription(), new Icon(Icon.ADD, Look.dp(button, 20), Look.MUTED), true, window, extra::performClick);
            count++;
        }
        for (MenuItem item : chosen) {
            Drawable icon = home ? drawn(button, item, own.contentEquals(titles.get(item))) : null;
            row(rows, titles.get(item), icon == null ? icon(item, Look.MUTED) : icon, item.isEnabled(), window, () -> {
                if (item.hasSubMenu()) {
                    show(button, item.getSubMenu(), new HashSet<>(), null, false, action);
                } else {
                    action.run(item);
                }
            });
            count++;
        }
        if (!rest.isEmpty()) {
            boolean pt = Locale.getDefault().getLanguage().equals("pt");
            row(rows, pt ? "Mais" : "More", new Icon(Icon.MORE, Look.dp(button, 20), Look.MUTED), true, window,
                    () -> show(button, items, skip, null, true, action));
            count++;
        }
        if (count == 0) {
            return;
        }
        window.setBackgroundDrawable(new ColorDrawable(0));
        window.setElevation(Look.dp(button, 8));
        int[] at = new int[2];
        button.getLocationInWindow(at);
        View frame = button.getRootView();
        boolean above = at[1] > frame.getHeight() / 2;
        int height = count * row + 2 * pad, side = Look.dp(button, 12), gap = Look.dp(button, 6);
        int room = above ? at[1] - Look.dp(button, 60) : frame.getHeight() - at[1] - button.getHeight() - Look.dp(button, 60);
        window.setHeight(Math.min(height, room));
        window.setAnimationStyle(0);
        window.showAtLocation(button, Gravity.TOP | Gravity.START, frame.getWidth() - width - side,
                above ? at[1] - Math.min(height, room) - gap : at[1] + button.getHeight() + gap);
        // It grows out of the button that opened it, fast enough to feel immediate.
        scroll.setPivotX(width);
        scroll.setPivotY(above ? Math.min(height, room) : 0);
        scroll.setScaleX(0.94f);
        scroll.setScaleY(0.94f);
        scroll.setAlpha(0);
        scroll.animate().alpha(1).scaleX(1).scaleY(1).setDuration(110).setInterpolator(new DecelerateInterpolator(2)).start();
    }

    /** The switch that keeps the official app offline. */
    private static void official(LinearLayout rows, PopupWindow window) {
        Context context = rows.getContext();
        flip(rows, window, Look.say("Pausar oficial", Quick.NAME), Icon.MESSAGE, () -> Plan.paused(context), () -> {
            if (!Official.flip(context)) {
                window.dismiss();
                context.startActivity(Official.question(context));
            }
        });
    }

    /** Whether a switch of the menu is on. */
    private interface State {
        boolean on();
    }

    /** A row with a switch: it turns under the finger, then the menu closes. */
    private static void flip(LinearLayout rows, PopupWindow window, String title, int kind, State state, Runnable tap) {
        Context context = rows.getContext();
        row(rows, title, new Icon(kind, Look.dp(rows, 20), Look.MUTED), true, window, () -> { });
        View text = rows.getChildAt(rows.getChildCount() - 1);
        rows.removeView(text);
        FrameLayout line = new FrameLayout(context);
        line.addView(text, new FrameLayout.LayoutParams(-1, -1));
        Toggle toggle = new Toggle(context);
        toggle.setChecked(state.on());
        FrameLayout.LayoutParams end = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_VERTICAL | Gravity.END);
        end.setMarginEnd(Look.dp(rows, 12));
        line.addView(toggle, end);
        text.setOnClickListener(view -> {
            tap.run();
            toggle.setChecked(state.on());
            rows.postDelayed(window::dismiss, 280);
        });
        rows.addView(line, new LinearLayout.LayoutParams(-1, Look.dp(rows, ROW)));
    }

    private static void row(LinearLayout rows, CharSequence title, Drawable icon, boolean enabled, PopupWindow window, Runnable action) {
        TextView text = new TextView(rows.getContext());
        text.setText(title.toString());
        text.setTextSize(14);
        text.setTextColor(enabled ? Look.WHITE : Look.MUTED);
        text.setTypeface(Look.regular(rows.getContext()));
        text.setGravity(Gravity.CENTER_VERTICAL);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        text.setPadding(Look.dp(rows, 14), 0, Look.dp(rows, 14), 0);
        if (icon != null) {
            icon.setBounds(0, 0, Look.dp(rows, 20), Look.dp(rows, 20));
            text.setCompoundDrawablesRelative(icon, null, null, null);
            text.setCompoundDrawablePadding(Look.dp(rows, 12));
        }
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(Look.dp(rows, 12));
        text.setBackground(new RippleDrawable(ColorStateList.valueOf(0x1FFFFFFF), null, mask));
        text.setEnabled(enabled);
        text.setOnClickListener(view -> {
            window.dismiss();
            action.run();
        });
        rows.addView(text, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Look.dp(rows, ROW)));
    }
}
