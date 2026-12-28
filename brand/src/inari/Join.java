package inari;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

/**
 * An empty view inside every screen of the sign-in. It covers the app's screen with a page of the theme and presses the app's own
 * buttons, so one tap goes from "disconnected" to the official app asking whether to link this one. The QR code of the app is a link
 * that opens that question, but the official app still wants its camera to see the code, on another screen. The 8-character code was
 * tried and the server answered 400 to it.
 */
public final class Join extends View implements ViewTreeObserver.OnPreDrawListener {
    private static final String LINK = "com.whatsapp.companionmode.registration.ui.", QR = "RegisterAsCompanionActivity";
    private static final String DEVICES = "https://wa.me/settings/linked_devices#";  // what the QR code says, before its own data
    private static final int RECONNECT = 0x7f0b1049, ACCEPT = 0x7f0b16f0;
    private static final long TRIP_MS = 20_000, STUCK_MS = 12_000, LOOK_MS = 250, SLOW_MS = 25_000;
    private static final int LINKED = 2, OWN = 1;  // how the app marks in the package manager what this phone's app is

    private static long trip;  // until when the screens pass by on their own, after the one tap
    private static boolean original;  // the user asked for the app's own screens

    private Activity activity;
    private Panel panel;
    private long since;
    private boolean done, waiting;

    public Join(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(true);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        activity = Popup.activity(getContext());
        getViewTreeObserver().addOnPreDrawListener(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(this);
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onPreDraw() {
        try {
            if (!done) {
                done = true;
                open();
                return panel == null;  // the first frame already is the new page
            }
            return panel == null || !panel.fit();
        } catch (Throwable error) {  // the app's own screen is still there and works
            Log.w("Inari", "join", error);
            leave();
            return true;
        }
    }

    private void open() {
        String screen = activity == null ? "" : activity.getClass().getSimpleName();
        boolean start = screen.equals("EULA") || screen.equals("RegisterPhone") || screen.equals(QR);
        if (original && start) {
            return;
        }
        Panel page = new Panel(activity);
        switch (screen) {
            case "CompanionPostLogoutActivity":
                page.say(Look.say("O Inari foi desconectado", "Inari was disconnected"),
                        Look.say("Para voltar, o oficial escaneia o QR code do Inari em outra tela, como a de um PC.",
                                "To come back, the official app scans Inari's QR code on another screen, like a PC."));
                begin(page, Look.say("Reconectar", "Reconnect"));
                break;
            case "EULA":
            case "RegisterPhone":
            case QR:
                boolean here = Official.installed(activity);
                if (!here && screen.equals(QR)) {
                    return;  // the official app is on another phone, which scans the code
                }
                page.say(Look.say("Conectar ao seu WhatsApp", "Connect to your WhatsApp"), here
                        ? Look.say("O oficial escaneia o QR code do Inari em outra tela, como a de um PC. Ele continua funcionando neste celular.",
                                "The official app scans Inari's QR code on another screen, like a PC. It keeps working on this phone.")
                        : Look.say("Escaneie o QR code com o celular do oficial.", "Scan the QR code with the phone of the official app."));
                begin(page, Look.say("Conectar", "Connect"));
                page.other(screen.equals(QR) ? Look.say("Mostrar QR code", "Show the QR code") : Look.say("Outras opções", "Other options"), this::own);
                break;
            case "CompanionBootstrapActivity":
                page.say(Look.say("Conectado", "Connected"),
                        Look.say("Trazendo suas conversas. Deixe o Inari aberto.", "Bringing your chats. Keep Inari open."));
                page.waiting(true);
                break;
            default:
                return;
        }
        ViewGroup content = activity.findViewById(android.R.id.content);
        for (int i = 0; i < content.getChildCount(); i++) {
            content.getChildAt(i).setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
        content.addView(page, new ViewGroup.LayoutParams(-1, -1));
        panel = page;
        if (SystemClock.uptimeMillis() < trip && start) {
            page.post(this::go);
        }
    }

    /** The app's own screen, as it always was. */
    private void own() {
        original = true;
        if (activity.getClass().getSimpleName().equals("RegisterPhone")) {
            mark(OWN);
        }
        leave();
    }

    private void leave() {
        if (panel == null) {
            return;
        }
        ViewGroup content = (ViewGroup) panel.getParent();
        content.removeView(panel);
        panel = null;
        for (int i = 0; i < content.getChildCount(); i++) {
            content.getChildAt(i).setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        }
    }

    /** The page with the one tap. It also accepts the terms, so it says so. */
    private void begin(Panel page, String label) {
        page.main(label, () -> {
            original = false;
            trip = SystemClock.uptimeMillis() + TRIP_MS;
            go();
        });
        page.terms(Look.say("Ao continuar, você aceita os Termos e a Política de Privacidade do WhatsApp. Toque para ler.",
                "By continuing, you accept WhatsApp's Terms and Privacy Policy. Tap to read."),
                () -> activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.whatsapp.com/legal"))));
    }

    /** On to the next screen, the way the app goes there. */
    private void go() {
        if (panel == null) {
            return;
        }
        panel.busy(Look.say("Conectando…", "Connecting…"));
        try {
            switch (activity.getClass().getSimpleName()) {
                case "CompanionPostLogoutActivity":
                    press(RECONNECT);
                    break;
                case "EULA":
                    press(ACCEPT);
                    break;
                case QR:
                    trip = 0;
                    since = SystemClock.uptimeMillis();
                    if (!waiting) {
                        waiting = true;
                        look();
                    }
                    return;
                default:
                    mark(LINKED);
                    activity.startActivity(new Intent().setClassName(activity, LINK + QR).putExtra("entry_point", "entry_phone_reg"));
            }
        } catch (RuntimeException error) {
            Log.w("Inari", "join", error);
            leave();
            return;
        }
        still();
        postDelayed(() -> {
            if (panel != null) {
                panel.busy("");
            }
        }, STUCK_MS);
    }

    @SuppressWarnings("deprecation")  // the new way starts at Android 14
    private void still() {
        activity.overridePendingTransition(0, 0);
    }

    private void press(int... ids) {
        for (int id : ids) {
            View button = activity.findViewById(id);
            if (button != null && button.hasOnClickListeners()) {
                button.performClick();
                return;
            }
        }
        throw new IllegalStateException("no button on " + activity.getClass().getSimpleName());
    }

    /** What the QR screen does when it opens: from now on the app starts as a linked device. */
    private static void mark(int as) {
        try {
            Class<?> type = Class.forName("X.0KV");
            type.getMethod("A01", int.class).invoke(type.getDeclaredConstructor().newInstance(), as);
        } catch (Exception error) {
            Log.w("Inari", "linked device", error);
        }
    }

    /** Waits for the app to have a QR code that is still good, then hands it over. */
    private void look() {
        if (panel == null || !isAttachedToWindow()) {
            return;
        }
        try {
            Object model = activity.getClass().getField("A00").get(activity), live = model.getClass().getField("A09").get(model);
            Object state = live.getClass().getMethod("A07").invoke(live);
            String kind = state == null ? "" : state.getClass().getName();
            if (kind.equals("X.MSo")) {
                waiting = false;
                hand((String) state.getClass().getField("A00").get(state));
                return;
            }
            if (kind.equals("X.MSn") && state.getClass().getField("A00").getBoolean(state)) {
                again();  // the codes ran out while nobody used them
            }
        } catch (ReflectiveOperationException | RuntimeException error) {
            Log.w("Inari", "qr", error);
            leave();  // the QR code itself is right there
            return;
        }
        if (SystemClock.uptimeMillis() - since > SLOW_MS) {
            waiting = false;
            panel.busy("");
            panel.note(Look.say("Está demorando. Confira a internet e tente de novo.", "This is slow. Check the internet and try again."));
            return;
        }
        postDelayed(this::look, LOOK_MS);
    }

    /** The app's own "tap to reload", which it only builds once the codes ran out. */
    private void again() throws ReflectiveOperationException {
        Object lazy = activity.getClass().getField("A0Q").get(activity), stub = lazy.getClass().getMethod("getValue").invoke(lazy);
        tap((View) stub.getClass().getMethod("A03").invoke(stub));
    }

    private static boolean tap(View view) {
        if (view == null) {
            return false;
        }
        if (view.hasOnClickListeners()) {
            return view.performClick();
        }
        if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                if (tap(((ViewGroup) view).getChildAt(i))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Opens the official app at "link this device?". Only that app may get the link: it holds the keys of this one. */
    private void hand(String data) {
        if (Plan.paused(activity)) {
            Plan.visit(activity);
        }
        panel.say(Look.say("Confirme no WhatsApp", "Confirm in WhatsApp"),
                Look.say("Ele pede a digital e abre a câmera. Aponte para o QR code em outra tela e volte para o Inari.",
                        "It asks for your fingerprint and opens the camera. Point it at the QR code on another screen, then come back."));
        panel.main(Look.say("Abrir o WhatsApp", "Open WhatsApp"), this::go);
        panel.note("");
        activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(DEVICES + data)).setPackage(Pause.OFFICIAL)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
}
