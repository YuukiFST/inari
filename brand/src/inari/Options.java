package inari;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

/** The settings of the mod, read and written through its own class, so every part of it sees a change at once. */
final class Options {
    static final String SCREENS = "com.whatsapp.youbasha.ui.YoSettings.", KEY = "inari.key";
    static final String SILENT = "cancelNotification", SEEN = "yoHideSeen", REPLY = "yoBlueOnReply", LOCK = "applockV2";
    private static final String STORE = "com.whatsapp.yo.shp";

    private Options() {}

    /** One switch; "own" are the privacy settings, which live in a file of their own. */
    static boolean on(String key, boolean own, boolean otherwise) {
        try {
            return (boolean) Class.forName(STORE).getMethod(own ? "getBooleanPriv" : "getBoolean", String.class, boolean.class)
                    .invoke(null, key, otherwise);
        } catch (Exception error) {
            Log.w("Inari", "setting " + key, error);
            return otherwise;
        }
    }

    static void set(String key, boolean on) {
        try {
            Class.forName(STORE).getMethod("setBooleanPriv", String.class, boolean.class).invoke(null, key, on);
        } catch (Exception error) {
            Log.w("Inari", "setting " + key, error);
        }
    }

    /** The home screen is built again on the way back: some settings are read only once. */
    static void restart() {
        try {
            Class.forName(SCREENS + "BaseSettingsActivity").getMethod("setMustRestart", boolean.class).invoke(null, true);
        } catch (Exception error) {
            Log.w("Inari", "restart", error);
        }
    }

    static boolean locked() {
        try {
            Class<?> store = Class.forName(STORE);
            boolean chosen = !"".equals(store.getMethod("getStringPriv", String.class, String.class).invoke(null, "lock_typeV2", ""));
            return on(LOCK, true, false) && chosen
                    || (boolean) Class.forName("com.whatsapp.youbasha.ui.lockV2.LockUtils").getMethod("isWAStockFPEnabled").invoke(null);
        } catch (Exception error) {
            Log.w("Inari", "lock", error);
            return false;
        }
    }

    /** Opens a screen of the settings, at one of them if a key is given. */
    static void open(Context context, String screen, String title, String key) {
        context.startActivity(new Intent().setClassName(context, SCREENS + screen).putExtra("title", title).putExtra(KEY, key));
    }
}
