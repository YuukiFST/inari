package inari;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.net.Network;
import android.net.VpnService;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import java.io.IOException;

/**
 * Keeps the official app offline. A local VPN takes the traffic of that one app and leads nowhere: nothing is read, nothing
 * is sent and no other app passes through it. While the VPN is up the system itself keeps this service alive.
 */
public final class Pause extends VpnService {
    static final String OFFICIAL = "com.whatsapp";
    private static final ServiceConnection LINK = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            if (binder instanceof Own) {
                ((Own) binder).service().follow();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {}
    };
    private static Pause running;

    private ParcelFileDescriptor wall;

    private final class Own extends Binder {
        Pause service() {
            return Pause.this;
        }
    }

    /** Makes the block match the plan: up, or down while the official app is let through. */
    static void apply(Context context) {
        Context app = context.getApplicationContext();
        if (Plan.blocked(app)) {
            try {
                app.startService(new Intent(app, Pause.class));  // so the system brings it back if the app is killed
            } catch (IllegalStateException background) {
                Log.i("Inari", "pause: bound only, the app is in the background");
            }
        }
        if (running != null) {
            running.follow();
        } else if (Plan.blocked(app)) {
            app.bindService(new Intent(app, Pause.class), LINK, Context.BIND_AUTO_CREATE);
        }
    }

    static boolean up() {
        return running != null && running.wall != null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        running = this;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return intent != null && SERVICE_INTERFACE.equals(intent.getAction()) ? super.onBind(intent) : new Own();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {  // also how the system starts it again
        follow();
        return Plan.blocked(this) ? START_STICKY : START_NOT_STICKY;
    }

    private void follow() {
        try {
            if (!Plan.blocked(this)) {
                close();
                stopSelf();
            } else if (wall == null) {
                Builder builder = new Builder().setSession("WhatsApp paused by Inari").addAllowedApplication(OFFICIAL)
                        .addAddress("10.111.222.1", 32).addRoute("0.0.0.0", 0)
                        .addAddress("fd00:111:222::1", 128).addRoute("::", 0)
                        .setUnderlyingNetworks(new Network[0]);
                if (Build.VERSION.SDK_INT >= 29) {
                    builder.setMetered(false);
                }
                wall = builder.establish();
                if (wall == null) {  // Android took the permission back while the app was closed
                    ended();
                }
            }
        } catch (Exception error) {
            Log.w("Inari", "pause", error);
        }
    }

    private void close() throws IOException {
        if (wall != null) {
            wall.close();
            wall = null;
        }
    }

    /** Another VPN took the place, or the user ended this one in the system settings. */
    @Override
    public void onRevoke() {
        ended();
        super.onRevoke();
    }

    private void ended() {
        Plan.set(this, false);  // closes the tunnel too
        Clock.ended(this);
    }

    @Override
    public void onDestroy() {
        running = null;
        super.onDestroy();
    }
}
