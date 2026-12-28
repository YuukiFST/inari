package inari;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;
import java.text.DateFormatSymbols;
import java.util.Calendar;
import java.util.function.IntConsumer;

/** Asks for a day of the past on three wheels: one from years ago is a flick away, where a calendar takes it month by month. */
final class Wheels {
    private static final int OLDEST = 1950;

    private final Activity activity;
    private final Dialog dialog;
    private final LinearLayout page;
    private final NumberPicker day, month, year;
    private final Calendar now = Calendar.getInstance();

    /** @param since the day chosen before, or 0. The answer is 0 when the user takes it away. */
    static void day(Activity activity, String title, int since, IntConsumer answer) {
        new Wheels(activity, title, since, answer);
    }

    private Wheels(Activity activity, String title, int since, IntConsumer answer) {
        this.activity = activity;
        dialog = new Dialog(activity, android.R.style.Theme_Material_Dialog_NoActionBar);
        page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        int side = Look.dp(page, 20);
        page.setPadding(side, side, side, side);
        page.setBackground(shape(28, Look.SHEET));
        TextView head = new TextView(activity);
        Look.text(head, 18, Look.WHITE, Look.strong(activity));
        head.setText(title);
        page.addView(head);

        LinearLayout wheels = new LinearLayout(activity);
        Calendar at = since == 0 ? now : Since.day(since);
        day = wheel(wheels, 2);
        month = wheel(wheels, 4);
        year = wheel(wheels, 3);
        year.setMinValue(OLDEST);
        year.setMaxValue(now.get(Calendar.YEAR));
        year.setWrapSelectorWheel(false);
        year.setValue(at.get(Calendar.YEAR));
        month.setMinValue(1);
        month.setDisplayedValues(new DateFormatSymbols().getMonths());
        month.setMaxValue(12);
        month.setValue(at.get(Calendar.MONTH) + 1);
        day.setMinValue(1);
        day.setMaxValue(31);
        day.setValue(at.get(Calendar.DAY_OF_MONTH));
        fit();
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(-1, -2);
        place.setMargins(0, Look.dp(page, 8), 0, Look.dp(page, 16));
        page.addView(wheels, place);

        LinearLayout buttons = new LinearLayout(activity);
        buttons.addView(button(since == 0 ? Look.say("Cancelar", "Cancel") : Look.say("Tirar", "Remove"), false, () -> {
            if (since != 0) {
                answer.accept(0);
            }
        }), new LinearLayout.LayoutParams(0, Look.dp(page, 48), 1));
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, Look.dp(page, 48), 1);
        right.setMarginStart(Look.dp(page, 10));
        buttons.addView(button(Look.say("Salvar", "Save"), true, () -> {
            page.clearFocus();  // a wheel still turning keeps the value it shows
            answer.accept(Since.of(year.getValue(), month.getValue(), day.getValue()));
        }), right);
        page.addView(buttons);

        dialog.setContentView(page);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(0));
        window.setLayout(Math.min(Look.dp(page, 340), activity.getResources().getDisplayMetrics().widthPixels - 2 * side), -2);
        dialog.show();
    }

    private NumberPicker wheel(LinearLayout wheels, float part) {
        NumberPicker wheel = new NumberPicker(activity);
        wheel.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);  // no keyboard on a tap
        if (Build.VERSION.SDK_INT >= 29) {
            wheel.setTextColor(Look.WHITE);
            wheel.setSelectionDividerHeight(Look.dp(wheel, 1));
        }
        wheel.setOnValueChangedListener((view, from, to) -> fit());
        wheels.addView(wheel, new LinearLayout.LayoutParams(0, -2, part));
        return wheel;
    }

    /** Only days that exist, and none after today. */
    private void fit() {
        boolean lately = year.getValue() == now.get(Calendar.YEAR);
        limit(month, lately ? now.get(Calendar.MONTH) + 1 : 12);
        boolean here = lately && month.getValue() == now.get(Calendar.MONTH) + 1;
        Calendar first = Since.day(Since.of(year.getValue(), month.getValue(), 1));
        limit(day, here ? now.get(Calendar.DAY_OF_MONTH) : first.getActualMaximum(Calendar.DAY_OF_MONTH));
    }

    private static void limit(NumberPicker wheel, int most) {
        if (wheel.getMaxValue() != most) {
            wheel.setMaxValue(most);
        }
    }

    private View button(String name, boolean main, Runnable tap) {
        TextView button = new TextView(activity);
        Look.text(button, 15, main ? Look.INK : Look.WHITE, Look.strong(activity));
        button.setText(name);
        button.setGravity(Gravity.CENTER);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(main ? 0x29000000 : 0x1FFFFFFF),
                shape(16, main ? Look.WHITE : Look.EDGE), shape(16, Look.WHITE)));
        button.setOnClickListener(view -> {
            tap.run();
            dialog.dismiss();
        });
        return button;
    }

    private GradientDrawable shape(float round, int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(Look.dp(page, round));
        shape.setColor(color);
        return shape;
    }
}
