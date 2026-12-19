package cc.holey.linenotificationenhancer;

/** Platform-independent decisions for a sideways drag on a list row; SwipeRow does the drawing. */
final class SwipeDecisions {
    /** Share of the row's width past which releasing runs the action. */
    static final float THRESHOLD = 0.4f;
    /** Share of the row's width a quick fling must cover to run the action. */
    static final float FLING_SHARE = 0.15f;
    /** Share of the button tray a short drag must cover to stay open on release. */
    static final float REVEAL_SHARE = 0.5f;
    /** Share of the row's width a drag must go past the buttons before releasing runs the action. */
    static final float PAST_TRAY_SHARE = 0.15f;

    enum Release { BACK, RUN, REVEAL }

    private SwipeDecisions() { }

    /**
     * Whether releasing at {@code x} would run the action, ignoring speed: past 40% of the width and, when a
     * short swipe shows buttons {@code tray} wide, clearly past them too, so a drag never runs while they show.
     */
    static boolean armed(float x, int width, int tray) {
        if (width <= 0) return false;
        float limit = width * THRESHOLD;
        if (tray > 0) limit = Math.max(limit, tray + width * PAST_TRAY_SHARE);
        return Math.abs(x) > limit;
    }

    /**
     * What releasing does. {@code canRun} says whether this direction has an action and {@code tray} is the
     * width of its buttons, or 0 when a short swipe shows none.
     */
    static Release release(float x, int width, float velocity, float minFling, boolean canRun, int tray) {
        if (x == 0) return Release.BACK;
        boolean fling = Math.abs(velocity) > minFling && Math.signum(velocity) == Math.signum(x) && Math.abs(x) > width * FLING_SHARE;
        if (canRun && (armed(x, width, tray) || (fling && (tray == 0 || Math.abs(x) > tray)))) return Release.RUN;
        if (tray > 0 && Math.abs(x) >= tray * REVEAL_SHARE) return Release.REVEAL;
        return Release.BACK;
    }

    /**
     * Where the row may sit while dragged to {@code x}: not past an edge whose direction has neither an
     * action nor buttons, and no further than the buttons when there is no action.
     */
    static float clamp(float x, boolean rightRuns, int rightTray, boolean leftRuns, int leftTray) {
        if (x > 0) return rightRuns ? x : Math.min(x, rightTray);
        if (x < 0) return leftRuns ? x : Math.max(x, -leftTray);
        return 0;
    }
}
