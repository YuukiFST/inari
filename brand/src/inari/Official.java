package inari;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.net.VpnService;
import android.text.format.DateFormat;
import android.text.format.DateUtils;
import java.text.DateFormatSymbols;
import java.util.Calendar;

/** The block of the settings that puts the official app offline: asks for what Android needs and says how it stands. */
final class Official {
    private static final String ASK = "inari.ask";

    private final Activity activity;
    private boolean asked;

    Official(Activity activity) {
        this.activity = activity;
    }

    static boolean installed(Context context) {
        return context.getPackageManager().getLaunchIntentForPackage(Pause.OFFICIAL) != null;
    }

    /** One tap: offline or online. False if Android has to ask about the VPN first. */
    static boolean flip(Context context) {
        boolean pause = !Plan.paused(context);
        if (pause && VpnService.prepare(context) != null) {
            return false;
        }
        Plan.set(context, pause);
        return true;
    }

    /** Opens the settings, which ask that question. */
    static Intent question(Context context) {
        return new Intent().setClassName(context, Options.SCREENS + "AllSettings").putExtra(ASK, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    void flip() {
        if (!flip(activity)) {
            asked = true;
            activity.startActivityForResult(VpnService.prepare(activity), 0);
        }
    }

    /** What the reminder, the quick settings or the menu opened this screen for. */
    void arrived() {
        Intent from = activity.getIntent();
        if (from.getBooleanExtra(Clock.VISIT, false)) {
            from.removeExtra(Clock.VISIT);
            visit();
        } else if (from.getBooleanExtra(ASK, false)) {
            from.removeExtra(ASK);
            if (!Plan.paused(activity)) {
                flip();
            }
        }
    }

    /** On the way back from that question. */
    void answered() {
        if (asked) {
            asked = false;
            if (VpnService.prepare(activity) == null) {
                Plan.set(activity, true);
            }
        } else if (Plan.paused(activity) && VpnService.prepare(activity) == null) {
            Pause.apply(activity);  // after an update or a crash
        }
    }

    /** The user came from the reminder. */
    private void visit() {
        if (Plan.paused(activity) && installed(activity)) {
            Plan.visit(activity);
            activity.startActivity(activity.getPackageManager().getLaunchIntentForPackage(Pause.OFFICIAL));
        }
    }

    String state() {
        if (!Plan.paused(activity)) {
            return "Online, it sends its own ticks";
        }
        if (Plan.visiting(activity)) {
            return "Online for 3 minutes, then paused again";
        }
        if (!Pause.up()) {
            return "Pausing…";
        }
        if (Plan.due(activity)) {
            return "Paused. Hold to open it for a moment";
        }
        return "Paused. Reminder " + DateUtils.formatDateTime(activity, Plan.next(activity),
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_WEEKDAY | DateUtils.FORMAT_ABBREV_ALL);
    }

    /** A long press: a visit now, or when to be reminded of the next one. */
    boolean choose(Runnable after) {
        if (!Plan.paused(activity)) {
            return false;
        }
        String[] days = new DateFormatSymbols().getWeekdays(), choices = new String[Quick.offers() ? 10 : 9];
        choices[0] = "Open it now for 3 minutes";
        choices[1] = "Remind me after 10 days";
        for (int day = Calendar.SUNDAY; day <= Calendar.SATURDAY; day++) {
            choices[day + 1] = "Remind me every " + days[day];
        }
        if (Quick.offers()) {
            choices[9] = "Add a button to the quick settings";
        }
        new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert).setItems(choices, (dialog, which) -> {
            if (which == 0) {
                visit();
                return;
            }
            if (which == 9) {
                Quick.offer(activity);
                return;
            }
            if (which == 1) {
                Plan.when(activity, Plan.TEN_DAYS, Plan.minute(activity));
                after.run();
                return;
            }
            new TimePickerDialog(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert, (picker, hour, minute) -> {
                Plan.when(activity, which - 1, hour * 60 + minute);
                after.run();
            }, Plan.minute(activity) / 60, Plan.minute(activity) % 60, DateFormat.is24HourFormat(activity)).show();
        }).show();
        return true;
    }
}
