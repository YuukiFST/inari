package abu9aleh.mas.Bubble;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.Log;
import inari.Bubble;

/**
 * Stands in for the mod's class of the same name, which the build renames to BubbleStylf: WhatsApp asks here for the
 * bubble of a message. The theme answers, unless a bubble style was chosen in the mod's settings. No context means
 * "the pressed one" (see VKe.A0X_CustomBubble in brand_edits.py).
 */
public final class BubbleStyle {
    private static final String MOD = "abu9aleh.mas.Bubble.BubbleStylf";

    private BubbleStyle() {}

    public static boolean isStockBubble() {
        return false;
    }

    public static Drawable getIncomingBubble(Context context, boolean next) {
        Drawable chosen = chosen("getIncomingBubble", next);
        return chosen != null ? chosen : Bubble.of(false, next, context == null);
    }

    public static Drawable getOutgoingBubble(Context context, boolean next) {
        Drawable chosen = chosen("getOutgoingBubble", next);
        return chosen != null ? chosen : Bubble.of(true, next, context == null);
    }

    private static Drawable chosen(String side, boolean next) {
        try {
            Class<?> mod = Class.forName(MOD);
            if (Boolean.TRUE.equals(mod.getMethod("isStockBubble").invoke(null))) {
                return null;
            }
            Object context = Class.forName("com.whatsapp.yo.yo").getMethod("getCtx").invoke(null);
            return (Drawable) mod.getMethod(side, Context.class, boolean.class).invoke(null, context, next);
        } catch (Exception error) {
            Log.w("Inari", "bubble", error);
            return null;
        }
    }
}
