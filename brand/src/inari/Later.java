package inari;

import android.app.Activity;
import android.app.Application;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.inspector.WindowInspector;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Time to change your mind after deleting or clearing chats. The app asks as always; when its button is tapped the question is only
 * hidden, and the button is pressed for real when the time is over or the screen is left. Until then nothing was deleted, so undo is
 * just closing the question, and an app that dies meanwhile has deleted nothing.
 */
final class Later implements Runnable, Application.ActivityLifecycleCallbacks {
    static final int DELETE = 0x7f0b2997, CLEAR = 0x7f0b2993;
    private static final int CONFIRM = android.R.id.button1, CANCEL = android.R.id.button2, CONFIRM_CLEAR = 0x7f0b35cf, OUTSIDE = 0x7f0b474d;
    private static final long WAIT_MS = 5000, SEEK_MS = 60, SEEK_END_MS = 15_000;

    private static final long GONE_MS = 8000;  // longer than the app takes to delete a chat

    private static Later pending;
    private static final HashMap<Object, Long> LEFT = new HashMap<>();

    private final View home;
    private final Pick pick;
    private final Set<Object> chats;
    private final boolean clear;
    private final long asked = SystemClock.uptimeMillis();
    private View window, button, bar;

    private Later(View home, Pick pick, boolean clear) throws Exception {
        this.home = home;
        this.pick = pick;
        this.clear = clear;
        chats = new HashSet<>(pick.chats());
    }

    /** Called when an item of the selection is about to run. */
    static void before(View home, Pick pick, int item) {
        if ((item == DELETE || item == CLEAR) && Build.VERSION.SDK_INT >= 29) {
            try {
                Later later = new Later(home, pick, item == CLEAR);
                home.postDelayed(later::seek, SEEK_MS);
            } catch (Exception error) {
                Log.w("Inari", "undo", error);  // the app then deletes as it always did, after its question
            }
        }
    }

    /** Whether this chat is on its way out: its row is dimmed. */
    static boolean holds(Object chat) {
        return pending != null && pending.chats.contains(chat);
    }

    /** Whether this chat has left the list already: from the moment it was confirmed until the app has deleted it. */
    static boolean leaves(Object chat) {
        if (LEFT.isEmpty()) {
            return false;
        }
        Long until = LEFT.get(chat);
        if (until != null && SystemClock.uptimeMillis() > until) {  // still there or back with a new message
            LEFT.remove(chat);
            return false;
        }
        return until != null;
    }

    private void leave(long until) {
        for (Object chat : clear ? Collections.emptySet() : chats) {
            LEFT.put(chat, until);
        }
    }

    /** Waits for the app's question to appear. */
    private void seek() {
        if (!home.isAttachedToWindow() || SystemClock.uptimeMillis() - asked > SEEK_END_MS || Build.VERSION.SDK_INT < 29) {
            return;
        }
        for (View root : WindowInspector.getGlobalWindowViews()) {
            View found = root == home.getRootView() ? null : root.findViewById(clear ? CONFIRM_CLEAR : CONFIRM);
            if (found != null && found.isShown()) {
                window = root;
                button = found;
                button.setOnTouchListener(this::touch);
                return;
            }
        }
        home.postDelayed(this::seek, SEEK_MS);
    }

    private boolean touch(View view, MotionEvent event) {
        int action = event.getActionMasked();
        if (!view.isEnabled()) {
            return false;
        }
        view.setPressed(action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE);
        if (action == MotionEvent.ACTION_UP && event.getX() >= 0 && event.getY() >= 0
                && event.getX() < view.getWidth() && event.getY() < view.getHeight()) {
            hold();
        }
        return true;
    }

    private void hold() {
        if (pending != null) {
            pending.run();
        }
        Activity activity = Popup.activity(home.getContext());
        if (activity == null || !(home.getParent() instanceof LinearLayout)) {
            button.performClick();
            return;
        }
        pending = this;
        leave(Long.MAX_VALUE);
        window.setVisibility(View.GONE);
        activity.getApplication().registerActivityLifecycleCallbacks(this);
        home.postDelayed(this, WAIT_MS);
        try {
            show();
            pick.close();
        } catch (Throwable error) {
            Log.w("Inari", "undo", error);
        }
    }

    /** The time is over: the app's button is pressed. */
    @Override
    public void run() {
        if (pending == this) {
            close();
            leave(SystemClock.uptimeMillis() + GONE_MS);
            button.performClick();
            home.postDelayed(home::invalidate, GONE_MS + 100);
        }
    }

    private void undo() {
        if (pending != this) {
            return;
        }
        close();
        LEFT.keySet().removeAll(chats);
        View cancel = window.findViewById(CANCEL), outside = window.findViewById(OUTSIDE);
        if (cancel != null && cancel.hasOnClickListeners()) {
            cancel.performClick();
        } else if (outside != null && outside.hasOnClickListeners()) {
            outside.performClick();
        } else {
            window.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK));
            window.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK));
        }
    }

    private void close() {
        pending = null;
        home.removeCallbacks(this);
        Activity activity = Popup.activity(home.getContext());
        if (activity != null) {
            activity.getApplication().unregisterActivityLifecycleCallbacks(this);
        }
        View old = bar;
        if (old != null) {  // its last frames also bring the rows back
            old.animate().alpha(0).setDuration(120).withEndAction(() -> ((ViewGroup) old.getParent()).removeView(old)).start();
        }
    }

    private static boolean pt() {
        return Locale.getDefault().getLanguage().equals("pt");
    }

    private String said() {
        boolean one = chats.size() == 1;
        String verb = pt() ? clear ? "Limpando" : "Apagando" : clear ? "Clearing" : "Deleting";
        return verb + " " + chats.size() + " " + (pt() ? one ? "conversa" : "conversas" : one ? "chat" : "chats");
    }

    @SuppressWarnings("deprecation")  // deprecated only from the Android 16 SDK on
    private void show() {
        FrameLayout card = new FrameLayout(home.getContext());
        GradientDrawable sheet = new GradientDrawable();
        sheet.setColor(Look.SHEET);
        sheet.setCornerRadius(Look.dp(home, 14));
        sheet.setStroke(Look.dp(home, 1), Look.EDGE);
        card.setBackground(sheet);
        card.setClipToOutline(true);
        card.setElevation(Look.dp(home, 20));
        TextView text = new TextView(home.getContext()), undo = new TextView(home.getContext());
        text.setText(said());
        undo.setText(pt() ? "Desfazer" : "Undo");
        for (TextView view : new TextView[] {text, undo}) {
            view.setTextSize(14);
            view.setTextColor(view == text ? Look.SOFT : Look.WHITE);
            view.setTypeface(view == text ? Look.regular(home.getContext()) : Look.strong(home.getContext()));
            view.setGravity(Gravity.CENTER_VERTICAL);
            view.setPadding(Look.dp(home, 16), 0, Look.dp(home, 16), 0);
        }
        undo.setOnClickListener(view -> undo());
        Look.press(undo);
        card.addView(text, new FrameLayout.LayoutParams(-2, -1, Gravity.START));
        card.addView(undo, new FrameLayout.LayoutParams(-2, -1, Gravity.END));
        View time = new View(home.getContext());  // how long the choice stays open
        time.setBackgroundColor(Look.MUTED);
        card.addView(time, new FrameLayout.LayoutParams(-1, Look.dp(home, 2), Gravity.BOTTOM));
        LinearLayout page = (LinearLayout) home.getParent();
        int height = Look.dp(home, 48), side = Look.dp(home, 12), above = Look.dp(home, Home.HEIGHT + 8);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, height);
        params.setMargins(side, -height - above, side, above);  // over the page, and no room taken from it
        page.addView(card, params);
        bar = card;
        card.setAlpha(0);
        card.setTranslationY(Look.dp(home, 12));
        card.animate().alpha(1).translationY(0).setDuration(140).setInterpolator(new DecelerateInterpolator(2)).start();
        time.setPivotX(0);
        time.animate().scaleX(0).setDuration(WAIT_MS).setInterpolator(new LinearInterpolator()).start();
        card.announceForAccessibility(text.getText());
    }

    @Override
    public void onActivityPaused(Activity activity) {
        if (activity == Popup.activity(home.getContext())) {
            run();
        }
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle state) {}

    @Override
    public void onActivityStarted(Activity activity) {}

    @Override
    public void onActivityResumed(Activity activity) {}

    @Override
    public void onActivityStopped(Activity activity) {}

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle state) {}

    @Override
    public void onActivityDestroyed(Activity activity) {}
}
