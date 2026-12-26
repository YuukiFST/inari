package inari;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Who is online, asked to the app's own presence manager (X.0uI). It knows only what each contact shares with this account. */
final class Presence {
    private static Field manager;
    private static Method seen, watch;
    private static boolean off;

    private Presence() {}

    private static boolean person(Object jid) {
        String text = String.valueOf(jid);
        return text.endsWith("@s.whatsapp.net") || text.endsWith("@lid");
    }

    private static void open() throws Exception {
        if (manager == null) {
            Class<?> type = Class.forName("X.0uI");
            for (Method method : type.getMethods()) {
                if (method.getParameterTypes().length == 1 && method.getName().equals("A0C")) {
                    seen = method;  // 1: online now; else the time of the last visit, or 0
                } else if (method.getName().equals("A07Yo")) {
                    watch = method;  // asks the server once per contact and connection
                }
            }
            manager = type.getDeclaredField("hcopy");  // filled by the first question
            manager.setAccessible(true);
        }
    }

    static void watch(Object jid) {
        if (!off && person(jid)) {
            try {
                open();
                watch.invoke(null, jid);
            } catch (Throwable error) {
                off = true;
                android.util.Log.w("Inari", "presence", error);
            }
        }
    }

    static boolean online(Object jid) {
        if (!off && person(jid)) {
            try {
                open();
                Object known = manager.get(null);
                return known != null && ((Long) seen.invoke(known, jid)) == 1;
            } catch (Throwable error) {
                off = true;
                android.util.Log.w("Inari", "presence", error);
            }
        }
        return false;
    }
}
