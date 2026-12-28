package inari;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.SystemClock;
import android.text.InputType;
import android.util.Log;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import java.util.Collection;
import java.util.Collections;

/** Asks for the new name of a person without leaving the app. */
final class Rename {
    private static final int LONGEST = 100, LOOK_MS = 300, FLASH_MS = 1500;

    private final Activity activity;
    private final Sheet sheet;
    private final EditText box;
    private final String tel, before;
    private final Runnable outside;
    private boolean busy;

    /** @param before the name in the phone's contacts, or what the person calls themselves after a "~"
     *  @param outside the way through the phone's contacts app, for when this one is not allowed to write them */
    static void ask(Activity activity, String tel, String before, Runnable outside) {
        new Rename(activity, tel, before, outside);
    }

    private Rename(Activity activity, String tel, String before, Runnable outside) {
        this.activity = activity;
        this.tel = tel;
        this.before = before;
        this.outside = outside;
        boolean number = before.startsWith("+");
        sheet = new Sheet(activity, Look.say("Nome do contato", "Contact name"));
        box = new EditText(activity);
        Look.text(box, 17, Look.WHITE, Look.regular(activity));
        box.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        box.setTypeface(Look.regular(activity));  // the input type resets it
        box.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(LONGEST)});
        box.setHint(Look.say("Nome", "Name"));
        box.setHintTextColor(Look.MUTED);
        box.setBackground(sheet.shape(16, Look.EDGE));
        int side = Look.dp(box, 16);
        box.setPadding(side, Look.dp(box, 13), side, Look.dp(box, 13));
        box.setText(number ? "" : before.startsWith("~") ? before.substring(1).trim() : before);
        box.setSelection(box.length());
        box.setImeOptions(EditorInfo.IME_ACTION_DONE);
        box.setOnEditorActionListener((view, action, key) -> {
            save();
            return true;
        });
        sheet.dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        sheet.show(box, Look.say("Cancelar", "Cancel"), null, Look.say("Salvar", "Save"), this::save);
        box.requestFocus();
    }

    private void save() {
        String name = box.getText().toString().trim();
        if (name.isEmpty() || busy) {
            return;
        }
        if (name.equals(before)) {
            sheet.dialog.dismiss();
            return;
        }
        busy = true;
        if (allowed()) {
            write(name);
        } else {
            activity.requestPermissions(new String[] {Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS}, 0);
            box.postDelayed(() -> wait(name, SystemClock.uptimeMillis()), LOOK_MS);
        }
    }

    private boolean allowed() {
        return activity.checkSelfPermission(Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED
                && activity.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED;
    }

    /** The answer goes to the app's own page, so this looks for it once the question of the system is gone. */
    private void wait(String name, long since) {
        if (!sheet.dialog.isShowing()) {
            return;
        }
        if (allowed()) {
            write(name);
        } else if (box.hasWindowFocus() && SystemClock.uptimeMillis() - since > FLASH_MS) {
            sheet.dialog.dismiss();
            outside.run();
        } else {
            box.postDelayed(() -> wait(name, since), LOOK_MS);
        }
    }

    private void write(String name) {
        new Thread(() -> {
            boolean saved = false;
            try {
                Book.write(activity, tel, before, name);
                saved = true;
                show(name);
            } catch (Exception error) {  // saved but not shown: it comes from the official app, as before
                Log.w("Inari", "rename", error);
            }
            boolean done = saved;
            activity.runOnUiThread(() -> {
                if (activity.isDestroyed()) {
                    return;
                }
                sheet.dialog.dismiss();
                if (!done) {
                    outside.run();
                }
            });
        }, "inari-name").start();
    }

    /** Gives the app the name at once, the way it takes one that arrives from the official WhatsApp. */
    private void show(String name) throws Exception {
        String user = tel.replaceAll("[^0-9]", "");
        Class<?> person = Class.forName("com.whatsapp.infra.core.jid.UserJid"), type = Class.forName("X.11R"), id = Class.forName("X.1CA");
        Object maker = person.getField("Companion").get(null);
        Object jid = maker.getClass().getMethod("A01", String.class).invoke(maker, user + "@s.whatsapp.net");
        Object known = store(1617).getClass().getMethod("A0D", Class.forName("X.0CL")).invoke(store(1617), jid);
        if (known == null) {
            known = type.getConstructor(Class.forName("X.0CL")).newInstance(jid);
        }
        type.getField("A02").set(known, id.getConstructor(long.class, String.class).newInstance(-3L, user));
        Object names = type.getMethod("A07").invoke(known);
        int space = name.indexOf(' ');
        names.getClass().getMethod("A01", String.class).invoke(names, name);
        names.getClass().getMethod("A03", String.class).invoke(names, space < 0 ? name : name.substring(0, space));
        names.getClass().getMethod("A02", String.class).invoke(names, space < 0 ? "" : name.substring(space));
        Object store = store(1616);
        store.getClass().getMethod("A13", Collection.class, boolean.class).invoke(store, Collections.singleton(known), false);
    }

    private static Object store(int id) throws Exception {
        return Class.forName("X.048").getMethod("A02", int.class).invoke(null, id);
    }
}
