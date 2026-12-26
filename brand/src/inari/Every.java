package inari;

import android.content.Context;
import android.preference.CheckBoxPreference;
import android.util.AttributeSet;

/**
 * One switch for what the mod splits by contacts, groups and broadcasts. It is on when all of them are; the lists under it
 * still change each one alone.
 */
@SuppressWarnings("deprecation")  // the settings screens of the mod are made of these
public final class Every extends CheckBoxPreference {
    static final String READ = "inari_read";
    private static final String[] KEYS = {READ, "inari_receipt", "inari_typing", "inari_played"};
    private static final String[][] PARTS = {{"yoHideReadC", "yoHideReadG", "yoHideReadB"},
        {"yoHideReceiptC", "yoHideReceiptG", "yoHideReceiptB"}, {"yoHideComposeC", "yoHideComposeG"},
        {"yoHidePlayV3C", "yoHidePlayV3G", "yoHidePlayB"}};

    public Every(Context context, AttributeSet attrs) {
        super(context, attrs);
        setPersistent(false);
    }

    private static String[] parts(String key) {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i].equals(key)) {
                return PARTS[i];
            }
        }
        return new String[0];
    }

    static boolean on(String key) {
        for (String part : parts(key)) {
            if (!Options.on(part, true, false)) {
                return false;
            }
        }
        return parts(key).length > 0;
    }

    static void set(String key, boolean on) {
        for (String part : parts(key)) {
            Options.set(part, on);
        }
    }

    void refresh() {
        setChecked(on(getKey()));
    }

    @Override
    protected void onSetInitialValue(boolean restore, Object otherwise) {
        refresh();
    }

    @Override
    protected void onClick() {
        set(getKey(), !isChecked());
        refresh();
    }
}
