package inari;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.util.Log;
import android.util.LruCache;
import android.view.View;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The painted banners and frames. Each is painted once, away from the screen's thread, and the views that need it wait. */
final class Art {
    private static final int FADE_MS = 160;
    private static final LruCache<String, Bitmap> READY = new LruCache<String, Bitmap>(12 << 20) {
        @Override
        protected int sizeOf(String name, Bitmap picture) {
            return picture.getByteCount();
        }
    };
    private static final HashMap<String, List<View>> WAITING = new HashMap<>();
    private static final ExecutorService PAINTER = Executors.newSingleThreadExecutor(work -> new Thread(work, "inari-art"));

    private Art() {}

    static Bitmap banner(View view, Motif motif, int width, int height) {
        return get(view, motif, false, width, height);
    }

    /** A square picture with the photo in its middle, in the measures of Rim. */
    static Bitmap frame(View view, Motif motif, int side) {
        return get(view, motif, true, side, side);
    }

    /** The picture, or null: the view is drawn again once it is ready. Only from the screen's thread. */
    private static Bitmap get(View view, Motif motif, boolean frame, int width, int height) {
        String name = motif + (frame ? "/frame/" : "/banner/") + width + "/" + height;
        Bitmap ready = READY.get(name);
        if (ready != null || width <= 0 || height <= 0) {
            return ready;
        }
        List<View> waiting = WAITING.get(name);
        if (waiting != null) {
            waiting.add(view);
            return null;
        }
        waiting = new ArrayList<>();
        waiting.add(view);
        WAITING.put(name, waiting);
        float dp = view.getResources().getDisplayMetrics().density;
        PAINTER.execute(() -> {
            Bitmap made = paint(motif, frame, width, height, dp);
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                if (made != null) {
                    READY.put(name, made);
                }
                for (View one : WAITING.remove(name)) {
                    if (made != null) {
                        one.invalidate();
                    }
                }
            });
        });
        return null;
    }

    private static Bitmap paint(Motif motif, boolean frame, int width, int height, float dp) {
        try {
            Bitmap picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(picture);
            if (frame) {
                canvas.translate(width / 2f, height / 2f);
                canvas.scale(width / Rim.SIDE, height / Rim.SIDE);
                Rim.paint(canvas, motif);
            } else {
                Sash.card(canvas, motif, width, height, dp);
            }
            picture.prepareToDraw();
            return picture;
        } catch (Throwable error) {  // no memory for it: the row stays plain
            Log.w("Inari", "art", error);
            return null;
        }
    }

    /** Gives a row of the chat list the banner and the frame of its chat. */
    static void dress(Strips.Row row, Object key) {
        if (key == null) {
            return;
        }
        if (row.styled != Kin.version || !key.equals(row.key)) {
            row.styled = Kin.version;
            Kin.Style style = Kin.of(key);
            if (style.frame != row.band.frame) {
                row.band.frame = style.frame;
                row.band.invalidate();
            }
            row.banner = style.banner;
        }
        View bar = (View) row.content.getParent();
        if (row.banner == null && !(bar.getBackground() instanceof Banner)) {
            return;
        }
        // Looked at every time: the app gives the row a background of its own whenever it fills it in.
        if (!(bar.getBackground() instanceof Banner)) {
            bar.setBackground(new Banner(bar, Look.dp(bar, Strips.CARD), Look.dp(bar, 2)));
        }
        ((Banner) bar.getBackground()).show(row.banner);
    }

    /** The banner as the background of a row, a little lighter under the finger. */
    static final class Banner extends Drawable {
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG), light = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final View host;
        private final int side, top;
        private Motif motif;
        private long asked;
        private boolean pressed;

        /** Margins in pixels. */
        Banner(View host, int side, int top) {
            this.host = host;
            this.side = side;
            this.top = top;
            light.setColor(0x14FFFFFF);
        }

        void show(Motif now) {
            if (now != motif) {
                motif = now;
                asked = 0;
                invalidateSelf();
            }
        }

        @Override
        public void draw(Canvas canvas) {
            int width = getBounds().width() - 2 * side, height = getBounds().height() - 2 * top;
            Bitmap picture = motif == null ? null : banner(host, motif, width, height);
            if (picture == null) {
                asked = -1;  // it was not ready, so it comes in softly
                return;
            }
            long now = SystemClock.uptimeMillis();
            if (asked < 0) {
                asked = now;
            }
            float seen = asked == 0 ? 1 : Math.min(1, (now - asked + 16f) / FADE_MS);
            paint.setAlpha(Math.round(255 * seen));
            canvas.save();
            canvas.translate(getBounds().left + side, getBounds().top + top);
            if (host.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL) {
                canvas.scale(-1, 1, width / 2f, 0);
            }
            canvas.drawBitmap(picture, 0, 0, paint);
            if (pressed) {
                float round = Look.dp(host, Sash.ROUND);
                canvas.drawRoundRect(0, 0, width, height, round, round, light);
            }
            canvas.restore();
            if (seen < 1) {
                host.postInvalidateOnAnimation();
            }
        }

        @Override
        public boolean isStateful() {
            return true;
        }

        @Override
        protected boolean onStateChange(int[] states) {
            boolean now = false;
            for (int state : states) {
                now |= state == android.R.attr.state_pressed;
            }
            if (now == pressed) {
                return false;
            }
            pressed = now;
            invalidateSelf();
            return true;
        }

        @Override
        public void setAlpha(int alpha) {}

        @Override
        public void setColorFilter(ColorFilter filter) {}

        @Override
        @SuppressWarnings("deprecation")  // abstract in Drawable: it must be here
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
