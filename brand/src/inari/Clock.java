package inari;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

/** Wakes for the plan of the official app: after the phone starts, after an update, when a visit is due or ends. */
public final class Clock extends BroadcastReceiver {
    static final String VISIT = "inari.visit";
    private static final int REMINDER = 0x1ba81, ENDED = 0x1ba82;

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            if (Plan.paused(context)) {
                Plan.schedule(context);
                Pause.apply(context);
            }
        } catch (Exception error) {
            Log.w("Inari", "clock", error);
        }
    }

    /** Stays until the visit is made: swiped away, it comes here again and is put back. */
    static void remind(Context context) {
        PendingIntent again = PendingIntent.getBroadcast(context, 3, new Intent(context, Clock.class).setAction(Plan.TICK + ".AGAIN"),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        show(context, REMINDER, builder(context, "inari_visit", "Reminder to open the official app", true)
                .setOngoing(true).setOnlyAlertOnce(true).setDeleteIntent(again), "Open the official WhatsApp for a moment",
                "This keeps Inari linked. Tap here: it goes online for 3 minutes, then it is paused again.");
    }

    static void ended(Context context) {
        show(context, ENDED, builder(context, "inari_pause", "Official app online again", false).setAutoCancel(true),
                "The official WhatsApp is online again", "Another VPN is on, or its permission was removed, so the pause ended.");
    }

    static void done(Context context) {
        notes(context).cancel(REMINDER);
    }

    private static void show(Context context, int id, Notification.Builder note, String title, String text) {
        Intent open = new Intent().setClassName(context, Options.SCREENS + "AllSettings").putExtra(VISIT, id == REMINDER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        notes(context).notify(id, note.setSmallIcon(android.R.drawable.stat_notify_sync).setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(PendingIntent.getActivity(context, id, open,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build());
    }

    private static NotificationManager notes(Context context) {
        return (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    @SuppressWarnings("deprecation")  // channels came with Android 8
    private static Notification.Builder builder(Context context, String channel, String name, boolean quiet) {
        if (Build.VERSION.SDK_INT < 26) {
            return new Notification.Builder(context);
        }
        notes(context).createNotificationChannel(new NotificationChannel(channel, name,
                quiet ? NotificationManager.IMPORTANCE_LOW : NotificationManager.IMPORTANCE_DEFAULT));
        return new Notification.Builder(context, channel);
    }
}
