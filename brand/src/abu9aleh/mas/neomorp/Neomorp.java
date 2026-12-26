package abu9aleh.mas.neomorp;

import inari.Replies;

/**
 * The mod's code refers to this class but does not have it. f2.autoReplyHandler asks here, for every message that arrives,
 * whether there is any automatic reply to look for (see feature_edits.py).
 */
public final class Neomorp {
    private Neomorp() {}

    public static boolean isNeomorph() {
        return Replies.any();
    }
}
