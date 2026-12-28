package inari;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.util.Log;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One switch for everything that calls the user. The mod's own switch stops notifications and calls, but not the tone of a message
 * in an open chat, its alerts about who is online or typing, or the sound of a hidden chat. What was on comes back afterwards.
 */
final class Silence {
    private static final String TONES = "conversation_sound", KEPT_APP = "app", KEPT_MOD = "mod", KEPT_HIDDEN = "hidden";
    private static final int APP_STORE = 140;  // the app's own number for X.08G, its main preferences
    private static final List<String> ALERTS = Arrays.asList("abu_saleh_toast_status_view", "yo_toast_status_override",
            "abu_saleh_toast_profile_view", "abu_saleh_toast_profile_override", "abu_saleh_toast_online_view",
            "abu_saleh_toast_online_Override", "abu_saleh_toast_typing_view", "abu_saleh_toast_typing_override");
    private static final String[] HIDDEN = {"_playsound", "_vibrate", "_shownotif"};

    private Silence() {}

    static boolean on() {
        return Options.on(Options.SILENT, true, false);
    }

    static void set(Context context, boolean quiet) {
        Options.set(Options.SILENT, quiet);
        rest(context, quiet);
    }

    /** For a silence that was turned on before this version: the rest follows it. */
    static void complete(Context context) {
        if (on()) {
            rest(context, true);
        }
    }

    private static void rest(Context context, boolean quiet) {
        SharedPreferences kept = context.getApplicationContext().getSharedPreferences("inari_silence", Context.MODE_PRIVATE);
        try {
            Object app = Class.forName("X.048").getMethod("A02", int.class).invoke(null, APP_STORE);
            Object chats = app.getClass().getMethod("A0I").invoke(app);
            SharedPreferences tones = (SharedPreferences) chats.getClass().getMethod("A02").invoke(chats);
            turn(kept, KEPT_APP, tones, quiet, tones.getBoolean(TONES, true) ? Collections.singleton(TONES) : Collections.emptySet());
        } catch (Exception error) {
            Log.w("Inari", "tones", error);
        }
        try {
            SharedPreferences mod = store("prefs"), own = store("a");
            Set<String> alerts = new HashSet<>(), hidden = new HashSet<>();
            for (String key : ALERTS) {
                if (mod.getBoolean(key, false)) {
                    alerts.add(key);
                }
            }
            for (String key : own.getAll().keySet()) {
                for (String end : HIDDEN) {
                    if (key.endsWith(end) && Boolean.TRUE.equals(own.getAll().get(key))) {
                        hidden.add(key);
                    }
                }
            }
            turn(kept, KEPT_MOD, mod, quiet, alerts);
            turn(kept, KEPT_HIDDEN, own, quiet, hidden);
        } catch (Exception error) {
            Log.w("Inari", "alerts", error);
        }
    }

    /** Turns off what is on now and remembers it, or turns on again what was remembered. */
    private static void turn(SharedPreferences kept, String name, SharedPreferences from, boolean quiet, Collection<String> now) {
        if (quiet && now.isEmpty()) {
            return;
        }
        Set<String> all = new HashSet<>(kept.getStringSet(name, new HashSet<>()));
        SharedPreferences.Editor edit = from.edit();
        if (quiet) {
            all.addAll(now);
        }
        for (String key : all) {
            edit.putBoolean(key, !quiet);
        }
        if (quiet) {  // remembered first: an app that dies in between must not forget what was on
            kept.edit().putStringSet(name, all).commit();
            edit.commit();
        } else {
            edit.commit();
            kept.edit().remove(name).commit();
        }
    }

    private static SharedPreferences store(String name) throws Exception {
        Field field = Class.forName("com.whatsapp.yo.shp").getDeclaredField(name);
        field.setAccessible(true);
        return (SharedPreferences) field.get(null);
    }

    /** Android's own switch for this app, which also hides the notices that make no sound. */
    static void system(Context context) {
        context.startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName()).putExtra("app_package", context.getPackageName())
                .putExtra("app_uid", context.getApplicationInfo().uid));
    }
}
