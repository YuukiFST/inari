package inari;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.NinePatchDrawable;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** The bubble of a message: soft corners, tight ones on the writer's side, and a hair of light around it. No tail. */
public final class Bubble {
    private static final int IN = 0xFF141414, OUT = 0xFF2B2B2B, IN_PRESSED = 0xFF202020, OUT_PRESSED = 0xFF383838;
    private static final int EDGE = 0x12FFFFFF;
    private static final float ROUND = 18, TIGHT = 6;
    /** Room WhatsApp leaves around the shape, in dp: the message is laid out for a tail on the writer's side. */
    private static final float TOP = 2, BOTTOM = 4, IN_LEFT = 10, IN_RIGHT = 2, OUT_LEFT = 5, OUT_RIGHT = 9;

    private Bubble() {}

    /** The motif of the chat on the screen. The app makes each bubble once for all chats, so the colour is chosen while it is drawn. */
    static Motif motif;

    /** @param next whether the same person wrote the message above */
    public static Drawable of(boolean mine, boolean next, boolean pressed) {
        Rect room = room(mine);
        Bitmap picture = picture(mine, next, mine ? pressed ? OUT_PRESSED : OUT : pressed ? IN_PRESSED : IN, EDGE);
        return new Dyed(picture, room, mine, next, pressed);
    }

    private static Rect room(boolean mine) {
        float dp = Resources.getSystem().getDisplayMetrics().density;
        return new Rect((int) ((mine ? OUT_LEFT : IN_LEFT) * dp), (int) (TOP * dp),
                (int) ((mine ? OUT_RIGHT : IN_RIGHT) * dp), (int) (BOTTOM * dp));
    }

    /** The colour of a bubble in a chat with this motif: dark, so the text keeps its contrast, and nearer to the accent on the user's side. */
    static int color(Motif motif, boolean mine, boolean pressed) {
        int color = Shapes.mix(motif.to, mine ? motif.accent : 0xFFFFFFFF, mine ? 0.24f : 0.07f);
        return pressed ? Shapes.mix(color, 0xFFFFFFFF, 0.08f) : color;
    }

    private static Bitmap picture(boolean mine, boolean next, int color, int edge) {
        float dp = Resources.getSystem().getDisplayMetrics().density;
        Rect room = room(mine);
        int side = 2 * Math.round(ROUND * dp) + 2;
        Bitmap picture = Bitmap.createBitmap(room.left + side + room.right, room.top + side + room.bottom, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(picture);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        canvas.drawPath(shape(room, side, 0, dp, mine, next), paint);
        float line = Math.max(1, dp * 0.6f);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(line);
        paint.setColor(edge);
        canvas.drawPath(shape(room, side, line / 2, dp, mine, next), paint);
        return picture;
    }

    private static byte[] stretch(Rect room) {
        int round = Math.round(ROUND * Resources.getSystem().getDisplayMetrics().density);
        return stretch(room.left + round, room.top + round);
    }

    /** The theme's bubble, which takes the colours of the chat's motif when there is one. */
    private static final class Dyed extends NinePatchDrawable {
        private final Rect room;
        private final boolean mine, next, pressed;
        private Motif worn;
        private NinePatchDrawable dyed;

        Dyed(Bitmap picture, Rect room, boolean mine, boolean next, boolean pressed) {
            super(Resources.getSystem(), picture, stretch(room), room, null);
            this.room = room;
            this.mine = mine;
            this.next = next;
            this.pressed = pressed;
        }

        @Override
        public void draw(Canvas canvas) {
            Motif now = motif;
            if (now == null) {
                super.draw(canvas);
                return;
            }
            if (now != worn) {
                worn = now;
                Bitmap picture = picture(mine, next, color(now, mine, pressed), Shapes.alpha(now.accent, mine ? 0.3f : 0.2f));
                dyed = new NinePatchDrawable(Resources.getSystem(), picture, stretch(room), room, null);
            }
            dyed.setBounds(getBounds());
            dyed.setAlpha(getAlpha());
            dyed.setColorFilter(getColorFilter());
            dyed.draw(canvas);
        }
    }

    private static Path shape(Rect room, int side, float inset, float dp, boolean mine, boolean next) {
        float round = ROUND * dp - inset, tight = TIGHT * dp - inset, first = next ? tight : round;
        float[] corners = mine
                ? new float[] {round, round, first, first, tight, tight, round, round}
                : new float[] {first, first, round, round, round, round, tight, tight};
        Path path = new Path();
        path.addRoundRect(new RectF(room.left + inset, room.top + inset, room.left + side - inset, room.top + side - inset),
                corners, Path.Direction.CW);
        return path;
    }

    /** Nine-patch data: the two pixels from x and from y on stretch, everything else keeps its size. */
    private static byte[] stretch(int x, int y) {
        ByteBuffer data = ByteBuffer.allocate(84).order(ByteOrder.nativeOrder());
        data.put((byte) 1).put((byte) 2).put((byte) 2).put((byte) 9);
        data.position(32);  // offsets and padding stay zero: the drawable gets its padding on its own
        data.putInt(x).putInt(x + 2).putInt(y).putInt(y + 2);
        for (int i = 0; i < 9; i++) {
            data.putInt(1);  // no single colour in this piece
        }
        return data.array();
    }
}
