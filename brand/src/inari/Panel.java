package inari;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

/** One page of the sign-in, over the app's own: the fox, what is happening, what it needs and one main button. */
final class Panel extends FrameLayout {
    private static final int BUTTON = 52, SIDE = 24;

    private final Activity activity;
    private final LinearLayout page, foot;
    private final TextView title, text, note;
    private final ProgressBar wait;
    private final int[] at = new int[2];
    private TextView main;
    private String name;

    Panel(Activity activity) {
        super(activity);
        this.activity = activity;
        setBackgroundColor(Look.INK);
        setClickable(true);  // nothing under it takes a tap
        setElevation(Look.dp(this, 30));
        setOutlineProvider(null);
        page = column();
        page.setPadding(Look.dp(this, SIDE), Look.dp(this, 48), Look.dp(this, SIDE), Look.dp(this, 16));
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(page);
        addView(scroll);
        ImageView fox = new ImageView(activity);
        fox.setImageDrawable(new Icon(Icon.FOX, Look.dp(this, 44), Look.WHITE));
        page.addView(fox, new LinearLayout.LayoutParams(Look.dp(this, 44), Look.dp(this, 44)));
        title = words(27, Look.WHITE, true);
        title.setLetterSpacing(-0.02f);
        if (Build.VERSION.SDK_INT >= 28) {
            title.setAccessibilityHeading(true);
        }
        text = words(15, Look.SOFT, false);
        note = words(14, Look.MUTED, false);
        note.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        note.setVisibility(GONE);
        wait = new ProgressBar(activity);
        wait.setIndeterminateTintList(ColorStateList.valueOf(Look.WHITE));
        wait.setVisibility(GONE);
        foot = column();
        put(page, title, 20);
        put(page, text, 8);
        LinearLayout.LayoutParams small = new LinearLayout.LayoutParams(Look.dp(this, 28), Look.dp(this, 28));
        small.topMargin = Look.dp(this, 16);
        page.addView(wait, small);
        put(page, note, 12);
        page.addView(new View(activity), new LinearLayout.LayoutParams(0, Look.dp(this, 24), 1));
        put(page, foot, 0);
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private TextView words(float size, int color, boolean strong) {
        TextView words = new TextView(activity);
        Look.text(words, size, color, strong ? Look.strong(activity) : Look.regular(activity));
        words.setLineSpacing(0, 1.15f);
        return words;
    }

    private void put(LinearLayout into, View view, int above) {
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(-1, -2);
        place.topMargin = Look.dp(this, above);
        into.addView(view, place);
    }

    void say(String head, String words) {
        title.setText(head);
        text.setText(words);
        Look.show(text, !words.isEmpty());
    }

    /** One line under the page's content: what went wrong or what comes next. Empty hides it. */
    void note(String words) {
        note.setText(words);
        Look.show(note, !words.isEmpty());
    }

    void waiting(boolean on) {
        Look.show(wait, on);
    }

    /** The white button. */
    void main(String label, Runnable tap) {
        if (main != null) {
            foot.removeView(main);
        }
        name = label;
        main = Sheet.button(activity, label, true, tap);
        Look.press(main);
        foot.addView(main, 0, new LinearLayout.LayoutParams(-1, Look.dp(this, BUTTON)));
    }

    /** A button at work keeps its place, says what it is doing and takes no second tap. */
    void busy(String doing) {
        main.setText(doing.isEmpty() ? name : doing);
        main.setEnabled(doing.isEmpty());
        main.setAlpha(doing.isEmpty() ? 1 : 0.5f);
    }

    /** A quiet way out under the main button. */
    void other(String label, Runnable tap) {
        TextView other = words(14, Look.MUTED, false);
        other.setText(label);
        other.setGravity(Gravity.CENTER);
        other.setOnClickListener(view -> tap.run());
        Look.press(other);
        foot.addView(other, new LinearLayout.LayoutParams(-1, Look.dp(this, 48)));
    }

    /** What the person agrees to with the main button, right over it. */
    void terms(CharSequence words, Runnable tap) {
        TextView terms = words(12.5f, Look.MUTED, false);
        terms.setText(words);
        terms.setPadding(0, Look.dp(this, 8), 0, Look.dp(this, 14));
        terms.setOnClickListener(view -> tap.run());
        foot.addView(terms, 0, new LinearLayout.LayoutParams(-1, -2));
    }

    /** Keeps clear of the bars and the keyboard, whether or not the app's own screen already did. True if something moved. */
    @SuppressWarnings("deprecation")  // the only way before Android 11
    boolean fit() {
        WindowInsets now = getRootWindowInsets();
        if (now == null || getHeight() == 0) {
            return false;
        }
        int over = now.getSystemWindowInsetTop(), under = now.getSystemWindowInsetBottom();
        if (Build.VERSION.SDK_INT >= 30) {
            Insets bars = now.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            over = bars.top;
            under = bars.bottom;
        }
        getLocationInWindow(at);
        int top = Math.max(0, over - at[1]), bottom = Math.max(0, under - (getRootView().getHeight() - at[1] - getHeight()));
        if (top == getPaddingTop() && bottom == getPaddingBottom()) {
            return false;
        }
        setPadding(0, top, 0, bottom);
        return true;
    }
}
