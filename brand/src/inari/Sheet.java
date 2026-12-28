package inari;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A small question over the page: a title, what it asks with, and two buttons. */
final class Sheet {
    final Dialog dialog;
    private final Activity activity;
    private final LinearLayout page;

    Sheet(Activity activity, String title) {
        this.activity = activity;
        dialog = new Dialog(activity, android.R.style.Theme_Material_Dialog_NoActionBar);
        page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        int side = Look.dp(page, 20);
        page.setPadding(side, side, side, side);
        page.setBackground(shape(28, Look.SHEET));
        TextView head = new TextView(activity);
        Look.text(head, 18, Look.WHITE, Look.strong(activity));
        head.setText(title);
        page.addView(head);
    }

    /** @param no what the left button does besides closing, or null
     *  @param yes the right button; the sheet stays open until {@link Dialog#dismiss} */
    void show(View body, String left, Runnable no, String right, Runnable yes) {
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(-1, -2);
        place.setMargins(0, Look.dp(page, 8), 0, Look.dp(page, 16));
        page.addView(body, place);
        LinearLayout buttons = new LinearLayout(activity);
        buttons.addView(button(activity, left, false, () -> {
            if (no != null) {
                no.run();
            }
            dialog.dismiss();
        }), new LinearLayout.LayoutParams(0, Look.dp(page, 48), 1));
        LinearLayout.LayoutParams beside = new LinearLayout.LayoutParams(0, Look.dp(page, 48), 1);
        beside.setMarginStart(Look.dp(page, 10));
        buttons.addView(button(activity, right, true, yes), beside);
        page.addView(buttons);
        dialog.setContentView(page);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(0));
        window.setLayout(Math.min(Look.dp(page, 340), activity.getResources().getDisplayMetrics().widthPixels - Look.dp(page, 40)), -2);
        dialog.show();
    }

    static TextView button(Activity activity, String name, boolean main, Runnable tap) {
        TextView button = new TextView(activity);
        Look.text(button, 15, main ? Look.INK : Look.WHITE, Look.strong(activity));
        button.setText(name);
        button.setGravity(Gravity.CENTER);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(main ? 0x29000000 : 0x1FFFFFFF),
                round(button, 16, main ? Look.WHITE : Look.EDGE), round(button, 16, Look.WHITE)));
        button.setOnClickListener(view -> tap.run());
        return button;
    }

    GradientDrawable shape(float round, int color) {
        return round(page, round, color);
    }

    static GradientDrawable round(View on, float round, int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(Look.dp(on, round));
        shape.setColor(color);
        return shape;
    }
}
