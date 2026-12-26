package inari;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;
import java.io.File;

/** Keeps the mod's automatic replies and scheduled messages from costing battery while there are none. */
public final class Replies {
    private static final String RULES = "AutoMessage.db", PLANS = "DBScheduler.db", RECEIVER = "com.whatsapp.yo.autoschedreply.Receiver";
    private static final int REQUEST = 12345;  // ListMessages.q

    private static File rules, log;
    private static long stamp = -1;
    private static boolean any;

    private Replies() {}

    /** Whether there is an automatic reply. The file is read again only after it changed; in doubt the mod looks for itself. */
    public static synchronized boolean any() {
        try {
            if (rules == null) {
                Context context = (Context) Class.forName("com.whatsapp.yo.yo").getMethod("getCtx").invoke(null);
                rules = context.getApplicationContext().getDatabasePath(RULES);
                log = new File(rules.getPath() + "-wal");
            }
            long now = 31 * rules.lastModified() + log.lastModified();
            if (now != stamp) {
                any = filled(rules, "automsg");
                stamp = now;
            }
            return any;
        } catch (Throwable error) {
            stamp = -1;
            Log.w("Inari", "replies", error);
            return true;
        }
    }

    /** The list of scheduled messages wakes the phone every minute once it was opened, even when it is empty. That ends here. */
    static void rest(Context context) {
        Context app = context.getApplicationContext();
        new Thread(() -> {
            try {
                Intent intent = new Intent(app, Class.forName(RECEIVER));
                PendingIntent alarm = PendingIntent.getBroadcast(app, REQUEST, intent, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_MUTABLE);
                if (alarm != null && !filled(app.getDatabasePath(PLANS), "Scheduler")) {
                    app.getSystemService(AlarmManager.class).cancel(alarm);
                    alarm.cancel();
                }
            } catch (Throwable error) {
                Log.w("Inari", "schedule", error);
            }
        }, "inari-rest").start();
    }

    private static boolean filled(File file, String table) {
        if (!file.exists()) {
            return false;
        }
        try (SQLiteDatabase base = SQLiteDatabase.openDatabase(file.getPath(), null, SQLiteDatabase.OPEN_READONLY);
                Cursor rows = base.rawQuery("SELECT 1 FROM " + table + " LIMIT 1", null)) {
            return rows.moveToFirst();
        }
    }
}
