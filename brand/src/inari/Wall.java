package inari;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import java.io.InputStream;
import java.lang.reflect.Field;

/** The theme's pictures behind a chat. The chosen one takes the place of WhatsApp's own background only: a wallpaper the user chose stays. */
final class Wall extends Drawable {
    private static final int PLACE = 0x7f0b1062;
    private static final String DOODLES = "X.VMm", MOVING = "X.VOP";
    /** One wallpaper: its name, its file, and the part shown behind the title of the settings: size, left and top in widths. */
    static final class Art {
        final String name, file;
        final float size, left, top;

        Art(String name, String file, float size, float left, float top) {
            this.name = name;
            this.file = file;
            this.size = size;
            this.left = left;
            this.top = top;
        }
    }

    static final Art[] ALL = {new Art("Sakura", "sakura", 1.15f, 0.22f, -0.7f), new Art("Black", null, 0, 0, 0)};
    private static final String CHOICE = "wallpaper";

    private static Bitmap kept;  // held while the app lives: read again on every chat, it came too late and the chat stayed black
    private static Art keptArt, chosen;

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Art art;
    private final Bitmap picture;  // null is plain black

    private Wall(Art art, Bitmap picture) {
        this.art = art;
        this.picture = picture;
    }

    static SharedPreferences store(Context context) {  // one copy: see Plan.store
        return context.getApplicationContext().getSharedPreferences("inari_look", Context.MODE_PRIVATE);
    }

    static Art chosen(Context context) {
        if (chosen == null) {
            String name = store(context).getString(CHOICE, ALL[0].name);
            chosen = ALL[0];
            for (Art art : ALL) {
                if (art.name.equals(name)) {
                    chosen = art;
                }
            }
        }
        return chosen;
    }

    static void choose(Context context, Art art) {
        chosen = art;
        store(context).edit().putString(CHOICE, art.name).apply();
    }

    /** Follows the background of one chat. The app sets it late, and again when the wallpaper changes. */
    static final class Hook {
        private ImageView place;
        private Drawable seen;
        private boolean loading;
        private Drawable before;  // what a motif took the place of

        /** @param motif what this chat wears, or null for the background of all chats */
        void sync(View header, Motif motif) throws Exception {
            if (place == null || !place.isAttachedToWindow()) {
                View found = header.getRootView().findViewById(PLACE);
                place = found instanceof ImageView ? (ImageView) found : null;
                seen = null;
                loading = false;
                before = null;
            }
            Drawable now = place == null ? null : inner(place.getDrawable());
            if (now == null) {
                return;
            }
            if (motif != null) {
                if (!(now instanceof Backdrop) || ((Backdrop) now).motif != motif) {
                    before = now instanceof Backdrop ? before : now;
                    hang(new Backdrop(place, motif));
                }
                return;
            }
            if (now instanceof Backdrop && before != null) {
                hang(before);
                before = null;
                seen = null;
                return;
            }
            Art art = chosen(header.getContext());
            boolean ours = now instanceof Wall;
            if (loading || ours && ((Wall) now).art == art || !ours && now == seen) {
                return;
            }
            seen = now;
            if (!ours && !own(now)) {
                return;
            }
            if (art.file == null || ready(header.getContext()) != null) {
                hang(art, ready(header.getContext()));
                return;
            }
            loading = true;
            fetch(header, () -> {
                loading = false;
                seen = null;  // the app may have changed the background meanwhile: look again, and in a new frame
                header.invalidate();
                place.invalidate();
            });
        }

        private void hang(Art art, Bitmap picture) {
            hang(new Wall(art, picture));
        }

        private void hang(Drawable picture) {
            try {
                seen = picture;
                place.getClass().getMethod("setDrawable", Drawable.class).invoke(place, seen);
            } catch (Exception error) {
                Log.w("Inari", "wallpaper", error);
            }
        }
    }

    /** The chosen picture, if it is in memory. */
    static Bitmap ready(Context context) {
        return keptArt == chosen(context) ? kept : null;
    }

    /** Reads the picture away from the screen's thread, then runs the task on it. Nothing runs if it cannot be read. */
    static void fetch(View on, Runnable after) {
        Context context = on.getContext().getApplicationContext();
        Art art = chosen(context);
        if (art.file == null || ready(context) != null) {
            after.run();
            return;
        }
        new Thread(() -> {
            Bitmap read = read(context, art, 1);
            on.post(() -> {
                if (read != null) {
                    kept = read;
                    keptArt = art;
                    after.run();
                }
            });
        }, "inari-wall").start();
    }

    /** @param part 1 for the whole picture, 2 for half its size */
    static Bitmap read(Context context, Art art, int part) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = part;
        if (Build.VERSION.SDK_INT >= 26) {
            options.inPreferredConfig = Bitmap.Config.HARDWARE;  // one copy, in graphics memory
        }
        try (InputStream file = context.getAssets().open("inari/" + art.file + ".webp")) {
            return BitmapFactory.decodeStream(file, null, options);
        } catch (Throwable error) {
            Log.w("Inari", "wallpaper", error);
            return null;
        }
    }

    /**
     * Whether WhatsApp drew this background itself: its doodles, which every chat colour paints in tones of its own, or
     * plain black. A photo, a gradient or a solid colour somebody chose is none of these.
     */
    private static boolean own(Drawable drawable) throws Exception {
        boolean own = drawable.getClass().getName().equals(DOODLES) || plain(drawable);
        if (!own) {
            Log.i("Inari", "wallpaper kept: " + drawable.getClass().getName());
        }
        return own;
    }

    /** The background itself, out of the frame that lets it move with the phone. */
    private static Drawable inner(Drawable drawable) throws Exception {
        if (drawable != null && drawable.getClass().getName().equals(MOVING)) {
            for (Field field : drawable.getClass().getDeclaredFields()) {
                if (field.getType() == Drawable.class) {
                    field.setAccessible(true);
                    return (Drawable) field.get(drawable);
                }
            }
        }
        return drawable;
    }

    /** Whether a background is nothing but the theme's black. */
    private static boolean plain(Drawable drawable) {
        int width = 24, height = 48;
        Rect bounds = drawable.copyBounds();
        Bitmap small = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        try {
            drawable.setBounds(0, 0, width, height);
            drawable.draw(new Canvas(small));
        } catch (RuntimeException error) {  // a picture that only the graphics card can draw
            return false;
        } finally {
            drawable.setBounds(bounds);
        }
        int[] pixels = new int[width * height];
        small.getPixels(pixels, 0, width, 0, 0, width, height);
        for (int pixel : pixels) {
            int away = Math.max(Math.abs((pixel >> 16 & 255) - 8), Math.max(Math.abs((pixel >> 8 & 255) - 8), Math.abs((pixel & 255) - 8)));
            if (pixel >>> 24 != 255 || away > 3) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void draw(Canvas canvas) {
        if (picture != null && (canvas.isHardwareAccelerated() || Build.VERSION.SDK_INT < 26)) {
            canvas.drawBitmap(picture, null, getBounds(), paint);
        } else {  // plain black, and such a picture cannot be copied into an ordinary one
            canvas.drawColor(Look.INK);
        }
    }

    @Override
    public int getIntrinsicWidth() {
        return picture == null ? -1 : picture.getWidth();
    }

    @Override
    public int getIntrinsicHeight() {
        return picture == null ? -1 : picture.getHeight();
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
        paint.setColorFilter(filter);
        invalidateSelf();
    }

    @Override
    @SuppressWarnings("deprecation")  // abstract in Drawable: it must be here
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
