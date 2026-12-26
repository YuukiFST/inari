package inari;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The theme's wallpapers side by side, each with two messages over it. A tap hangs one at once, in every chat without its own. */
final class Gallery {
    private final Activity activity;
    private final Dialog dialog;
    private final Card[] cards = new Card[Wall.ALL.length];
    private boolean open = true;

    private Gallery(Activity activity, Runnable changed) {
        this.activity = activity;
        dialog = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar);
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = new LinearLayout(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Deck.button(activity, Icon.BACK, "Back", dialog::dismiss), new LinearLayout.LayoutParams(Look.dp(page, 48), -1));
        TextView title = new TextView(activity);
        Look.text(title, 17, Look.WHITE, Look.strong(activity));
        title.setText("Wallpaper");
        top.addView(title);
        page.addView(top, new LinearLayout.LayoutParams(-1, Look.dp(page, 48)));
        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout grid = new LinearLayout(activity);
        grid.setOrientation(LinearLayout.VERTICAL);
        int side = Look.dp(page, Look.SIDE), gap = Look.dp(page, 10);
        grid.setPadding(side, Look.dp(page, 6), side, side);
        int width = (activity.getResources().getDisplayMetrics().widthPixels - 2 * side - gap) / 2;
        LinearLayout row = null;
        for (int i = 0; i < cards.length; i++) {
            Wall.Art art = Wall.ALL[i];
            Card card = cards[i] = new Card(art);
            card.setOnClickListener(view -> {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                Wall.choose(activity, art);
                for (Card other : cards) {
                    other.invalidate();
                }
                changed.run();
            });
            if (i % 2 == 0) {
                row = new LinearLayout(activity);
                LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-1, -2);
                at.topMargin = i == 0 ? 0 : gap;
                grid.addView(row, at);
            }
            LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(width, width * 8 / 5);
            at.setMarginStart(i % 2 == 0 ? 0 : gap);
            row.addView(card, at);
        }
        TextView note = new TextView(activity);
        Look.text(note, 13, Look.MUTED, Look.regular(activity));
        note.setText("A chat with a wallpaper of its own keeps it.");
        note.setGravity(Gravity.CENTER);
        grid.addView(note, new LinearLayout.LayoutParams(-1, Look.dp(page, 48)));
        scroll.addView(grid);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        dialog.setContentView(page);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Look.INK));
        window.setWindowAnimations(android.R.style.Animation_Toast);
        dialog.setOnDismissListener(gone -> open = false);
        dialog.show();
        new Thread(this::load, "inari-gallery").start();
    }

    static void open(Activity activity, Runnable changed) {
        new Gallery(activity, changed);
    }

    /** One small copy after the other, so the page itself opens at once. */
    private void load() {
        for (Card card : cards) {
            if (!open) {
                return;
            }
            Bitmap small = card.art.file == null ? null : Wall.read(activity.getApplicationContext(), card.art, 2);
            if (small != null) {
                card.post(() -> card.fill(small));
            }
        }
    }

    private final class Card extends View {
        final Wall.Art art;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF place = new RectF();
        private final Drawable in = inari.Bubble.of(false, false, false), out = inari.Bubble.of(true, false, false);
        private Bitmap picture;
        private long filled;

        Card(Wall.Art art) {
            super(activity);
            this.art = art;
            setContentDescription(art.name);
            setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), Look.dp(view, 18));
                }
            });
            setClipToOutline(true);
            Look.press(this);
        }

        void fill(Bitmap small) {
            picture = small;
            filled = android.os.SystemClock.uptimeMillis();
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float dp = getResources().getDisplayMetrics().density;
            int width = getWidth(), height = getHeight();
            canvas.drawColor(Look.INK);
            if (picture != null) {
                float seen = Math.min(1, (android.os.SystemClock.uptimeMillis() - filled) / 160f);
                paint.setAlpha((int) (255 * seen));
                place.set(0, 0, width, (float) width * picture.getHeight() / picture.getWidth());
                canvas.drawBitmap(picture, null, place, paint);
                paint.setAlpha(255);
                if (seen < 1) {
                    postInvalidateOnAnimation();
                }
            }
            int low = height - Look.dp(this, 42);
            in.setBounds(0, low - Look.dp(this, 74), width * 6 / 10, low - Look.dp(this, 38));
            in.draw(canvas);
            out.setBounds(width * 5 / 10, low - Look.dp(this, 38), width, low - Look.dp(this, 2));
            out.draw(canvas);
            boolean on = Wall.chosen(activity) == art;
            paint.setStyle(Paint.Style.FILL);
            paint.setTypeface(on ? Look.strong(activity) : Look.regular(activity));
            paint.setTextSize(14 * dp);
            paint.setColor(on ? Look.WHITE : 0xFFB8B8B8);
            canvas.drawText(art.name, 14 * dp, height - 15 * dp, paint);
            if (on) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(4 * dp);  // half of it falls outside the card
                paint.setColor(Look.WHITE);
                canvas.drawRoundRect(0, 0, width, height, 18 * dp, 18 * dp, paint);
                paint.setStyle(Paint.Style.FILL);
            }
        }
    }
}
