package inari;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.util.LruCache;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

/** The photo at the start of one chat row, in its own colours, with the online dot. The app's own photo button lies under it. */
final class Band extends View {
    private static final Paint FLAT = new Paint(Paint.ANTI_ALIAS_FLAG);

    private static final Paint CHECK = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** The last photos seen, by chat: the app blanks its photo views while it loads them again or opens a photo full screen. */
    private static final LruCache<Object, Bitmap> SEEN = new LruCache<>(80);

    static {
        CHECK.setColor(Look.WHITE);
        CHECK.setStrokeCap(Paint.Cap.ROUND);
    }

    private final Paint letter = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint photo = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF place = new RectF();
    private final TextView name;
    private final float size;
    private Object shown, owner;
    ImageView source;  // the app's round photo
    Motif frame;
    boolean online, chosen;

    Band(Context context, TextView name, float size) {
        super(context);
        this.name = name;
        this.size = size;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** Follows the app's photo view. Called before a frame, it does work only when the photo is another one. */
    void sync(Object chat) {
        Drawable drawable = source == null ? null : source.getDrawable();
        Object now = drawable instanceof BitmapDrawable ? ((BitmapDrawable) drawable).getBitmap() : drawable;
        if (now instanceof Bitmap && now == shown) {
            if (chat != null && !chat.equals(owner)) {  // still there a frame later, so it is this chat's
                owner = chat;
                SEEN.put(chat, (Bitmap) now);
            }
            return;
        }
        if (!(now instanceof Bitmap) && chat != null && SEEN.get(chat) != null) {
            now = SEEN.get(chat);
        }
        if (now == shown) {
            return;
        }
        owner = null;
        shown = now;
        photo.setShader(null);
        if (now instanceof Bitmap) {  // anything else is the app's drawing for a contact with no photo
            try {
                photo.setShader(Photos.fill((Bitmap) now, Look.dp(this, size), Look.dp(this, size)));
                ((Bitmap) now).prepareToDraw();  // sent to graphics memory before the frame needs it
            } catch (Throwable error) {  // the letter stays
                Log.w("Inari", "photo", error);
            }
        }
        invalidate();
    }

    /** A photo of this chat that is already in memory, for the pages where the list is not. */
    static void keep(Object chat, Bitmap picture) {
        if (picture != null && SEEN.get(chat) == null) {
            SEEN.put(chat, picture);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float dp = getResources().getDisplayMetrics().density;
        float left = (getWidth() - size * dp) / 2, top = (getHeight() - size * dp) / 2;
        place.set(left, top, left + size * dp, top + size * dp);
        if (photo.getShader() != null) {
            canvas.save();
            canvas.translate(left, top);
            place.offsetTo(0, 0);
            canvas.drawRoundRect(place, size * 0.3f * dp, size * 0.3f * dp, photo);
            canvas.restore();
            place.offsetTo(left, top);
        } else {
            FLAT.setColor(Look.BLANK);
            canvas.drawRoundRect(place, size * 0.3f * dp, size * 0.3f * dp, FLAT);
            CharSequence text = name == null ? "" : name.getText();
            int first = text.length() == 0 ? ' ' : Character.codePointAt(text, 0);
            if (Character.isLetter(first)) {
                letter.setTypeface(Look.regular(getContext()));
                letter.setTextSize(16 * dp);
                letter.setTextAlign(Paint.Align.CENTER);
                letter.setColor(Look.SOFT);
                canvas.drawText(new String(Character.toChars(Character.toUpperCase(first))), place.centerX(),
                        place.centerY() - (letter.ascent() + letter.descent()) / 2, letter);
            }
        }
        Bitmap rim = frame == null ? null : Art.frame(this, frame, Math.round(size * dp * Rim.SIDE / Rim.PHOTO));
        if (rim != null) {
            canvas.drawBitmap(rim, (getWidth() - rim.getWidth()) / 2f, (getHeight() - rim.getHeight()) / 2f, null);
        }
        if (chosen) {
            FLAT.setColor(0xB3080808);
            canvas.drawRoundRect(place, size * 0.3f * dp, size * 0.3f * dp, FLAT);
            CHECK.setStrokeWidth(2.4f * dp);
            float x = place.centerX(), y = place.centerY();
            canvas.drawLine(x - 7 * dp, y + 0.5f * dp, x - 2 * dp, y + 5.5f * dp, CHECK);
            canvas.drawLine(x - 2 * dp, y + 5.5f * dp, x + 7.5f * dp, y - 5 * dp, CHECK);
        } else if (online) {
            float x = place.right - 2.5f * dp, y = place.bottom - 2.5f * dp;
            FLAT.setColor(Look.INK);
            canvas.drawCircle(x, y, 6.5f * dp, FLAT);
            FLAT.setColor(Look.LIVE);
            canvas.drawCircle(x, y, 4.2f * dp, FLAT);
        }
    }
}
