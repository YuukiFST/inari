package inari;

import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;

/** The surface under one settings row. Rows that follow each other form one block, round at its two ends. */
final class Slab extends RippleDrawable {
    static final int TOP = 1, BOTTOM = 2, ALONE = 3, COLOR = 0xFF121212;

    private final int ends;

    private Slab(View view, int ends, int color) {
        super(ColorStateList.valueOf(0x26FFFFFF), shape(view, ends, color), shape(view, ends, 0xFFFFFFFF));
        this.ends = ends;
    }

    static GradientDrawable shape(View view, int ends, int color) {
        float top = (ends & TOP) != 0 ? Look.dp(view, 18) : 0, bottom = (ends & BOTTOM) != 0 ? Look.dp(view, 18) : 0;
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadii(new float[] {top, top, top, top, bottom, bottom, bottom, bottom});
        return shape;
    }

    /** Puts the right surface under a row, if it has another one now. */
    static void under(View row, int ends) {
        if (!(row.getBackground() instanceof Slab) || ((Slab) row.getBackground()).ends != ends) {
            row.setBackground(new Slab(row, ends, COLOR));
        }
    }
}
