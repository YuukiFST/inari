package inari;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.util.Calendar;

/**
 * When the official app is offline. WhatsApp logs linked devices out if the phone's own app is not used for 14 days, so it
 * is due for a visit before that: 10 days after the last one, or on a day of the week if the user prefers. A notification
 * asks for it and stays until it is done; the official app is offline again a few minutes later.
 */
final class Plan {
    static final long VISIT = 3 * 60_000L;
    static final int TEN_DAYS = 0;  // in the place of a day of the week
    static final String TICK = "inari.TICK";
    private static final long DAY = 24 * 60 * 60_000L;
    private static final String PAUSED = "paused", UNTIL = "until", LAST = "last", NEXT = "next", QUIET = "was_silent",
            DAY_OF_WEEK = "day", MINUTE = "minute";

    private static SharedPreferences store;

    private Plan() {}

    /** One copy for the whole app: WhatsApp's own getSharedPreferences gives an activity and a service different ones. */
    private static synchronized SharedPreferences store(Context context) {
        if (store == null) {
            store = context.getApplicationContext().getSharedPreferences("inari_pause", Context.MODE_PRIVATE);
        }
        return store;
    }

    static boolean paused(Context context) {
        return store(context).getBoolean(PAUSED, false);
    }

    /** Offline right now: paused, and not in the middle of a visit. */
    static boolean blocked(Context context) {
        return paused(context) && !visiting(context);
    }

    static boolean visiting(Context context) {
        long left = store(context).getLong(UNTIL, 0) - System.currentTimeMillis();
        return left > 0 && left <= VISIT;
    }

    /** The next visit, and whether it is time for it. */
    static long next(Context context) {
        return store(context).getLong(NEXT, store(context).getLong(LAST, 0) + 10 * DAY);
    }

    static boolean due(Context context) {
        return blocked(context) && System.currentTimeMillis() >= next(context);
    }

    /** With the official app offline, this one is the app that rings; the old choice comes back afterwards. */
    static void set(Context context, boolean pause) {
        SharedPreferences store = store(context);
        if (pause == paused(context)) {
            return;
        }
        SharedPreferences.Editor edit = store.edit().putBoolean(PAUSED, pause).putLong(UNTIL, 0);
        if (pause) {
            edit.putLong(LAST, System.currentTimeMillis()).putBoolean(QUIET, Options.on(Options.SILENT, true, false));
            Options.set(Options.SILENT, false);
        } else if (store.getBoolean(QUIET, false)) {
            Options.set(Options.SILENT, true);
        }
        edit.commit();  // the service reads it next, maybe in a new process
        plan(context);
        Pause.apply(context);
    }

    /** Lets the official app through for a few minutes. */
    static void visit(Context context) {
        long now = System.currentTimeMillis();
        store(context).edit().putLong(UNTIL, now + VISIT).putLong(LAST, now).commit();
        plan(context);
        Pause.apply(context);
    }

    static void when(Context context, int day, int minute) {
        store(context).edit().putInt(DAY_OF_WEEK, day).putInt(MINUTE, minute).commit();
        plan(context);
    }

    static int day(Context context) {
        return store(context).getInt(DAY_OF_WEEK, TEN_DAYS);
    }

    static int minute(Context context) {
        return store(context).getInt(MINUTE, 10 * 60);
    }

    /** Sets the next visit: never later than 10 days after the last one. */
    private static void plan(Context context) {
        long last = store(context).getLong(LAST, 0), at = last + 10 * DAY;
        if (day(context) != TEN_DAYS) {
            Calendar next = Calendar.getInstance();
            next.setTimeInMillis(Math.max(System.currentTimeMillis(), last + 2 * DAY));
            long from = next.getTimeInMillis();
            next.set(Calendar.HOUR_OF_DAY, minute(context) / 60);
            next.set(Calendar.MINUTE, minute(context) % 60);
            next.set(Calendar.SECOND, 0);
            while (next.getTimeInMillis() < from || next.get(Calendar.DAY_OF_WEEK) != day(context)) {
                next.add(Calendar.DAY_OF_MONTH, 1);
            }
            at = Math.min(at, next.getTimeInMillis());
        }
        store(context).edit().putLong(NEXT, at).commit();
        schedule(context);
    }

    /** One alarm at a time, the end of a visit or the next one, and the reminder on the screen while one is due. */
    static void schedule(Context context) {
        Quick.tell(context);
        PendingIntent tick = PendingIntent.getBroadcast(context, 1, new Intent(context, Clock.class).setAction(TICK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        alarms.cancel(tick);
        if (due(context)) {
            Clock.remind(context);
            return;
        }
        Clock.done(context);
        if (paused(context)) {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                    visiting(context) ? store(context).getLong(UNTIL, 0) : next(context), tick);
        }
    }
}
