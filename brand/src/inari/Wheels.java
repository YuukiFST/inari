package inari;

import android.app.Activity;
import android.os.Build;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import java.text.DateFormatSymbols;
import java.util.Calendar;
import java.util.function.IntConsumer;

/** Asks for a day of the past on three wheels: one from years ago is a flick away, where a calendar takes it month by month. */
final class Wheels {
    private static final int OLDEST = 1950;

    private final Activity activity;
    private final NumberPicker day, month, year;
    private final Calendar now = Calendar.getInstance();

    /** @param since the day chosen before, or 0. The answer is 0 when the user takes it away. */
    static void day(Activity activity, String title, int since, IntConsumer answer) {
        new Wheels(activity, title, since, answer);
    }

    private Wheels(Activity activity, String title, int since, IntConsumer answer) {
        this.activity = activity;
        Sheet sheet = new Sheet(activity, title);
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
        sheet.show(wheels, since == 0 ? Look.say("Cancelar", "Cancel") : Look.say("Tirar", "Remove"), since == 0 ? null : () -> answer.accept(0),
                Look.say("Salvar", "Save"), () -> {
                    answer.accept(Since.of(year.getValue(), month.getValue(), day.getValue()));
                    sheet.dialog.dismiss();
                });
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
}
