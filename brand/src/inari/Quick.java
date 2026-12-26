package inari;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.Activity;
import android.app.PendingIntent;
import android.app.StatusBarManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.util.Log;

/**
 * A button among the phone's quick settings: one tap puts the official app offline or online, from anywhere. Android starts it
 * only for a tap or when the state changes, not every time the panel opens.
 */
@TargetApi(24)
public final class Quick extends TileService {
    static final String NAME = "Pause official";

    @Override
    public void onStartListening() {
        show();
    }

    @Override
    public void onClick() {
        if (Official.flip(this)) {
            show();
        } else {
            ask();
        }
    }

    /** Android shows its question about the VPN only over a screen. */
    @SuppressLint("StartActivityAndCollapseDeprecated")
    @SuppressWarnings("deprecation")
    private void ask() {
        Intent open = Official.question(this);
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 4, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        } else {
            startActivityAndCollapse(open);
        }
    }

    private void show() {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }
        boolean paused = Plan.paused(this);
        tile.setLabel(NAME);
        tile.setIcon(icon(this));
        tile.setState(!Official.installed(this) ? Tile.STATE_UNAVAILABLE : paused ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        if (Build.VERSION.SDK_INT >= 29) {
            tile.setSubtitle(!paused ? "Online" : Plan.visiting(this) ? "Online for a moment" : "Paused");
        }
        tile.updateTile();
    }

    private static Icon icon(Context context) {
        int size = Math.round(24 * context.getResources().getDisplayMetrics().density);
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        inari.Icon drawing = new inari.Icon(inari.Icon.MESSAGE, size, Look.WHITE);
        drawing.setBounds(0, 0, size, size);
        drawing.draw(new Canvas(bitmap));
        return Icon.createWithBitmap(bitmap);
    }

    /** The state changed somewhere else. */
    static void tell(Context context) {
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                requestListeningState(context, new ComponentName(context, Quick.class));
            } catch (RuntimeException error) {
                Log.w("Inari", "quick", error);
            }
        }
    }

    static boolean offers() {
        return Build.VERSION.SDK_INT >= 33;
    }

    /** Android asks whether to add the button. */
    static void offer(Activity activity) {
        if (offers()) {
            activity.getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(activity, Quick.class), NAME,
                    icon(activity), activity.getMainExecutor(), result -> Log.i("Inari", "quick settings button: " + result));
        }
    }
}
