package cc.holey.linenotificationenhancer;

/** Shared auto-clear durations and expiry calculations. */
final class AutoClear {
    static final long NEVER = 0;
    static final long DAY = 24L * 60 * 60 * 1000;
    static final long[] VALUES = {NEVER, DAY, 3 * DAY, 7 * DAY, 30 * DAY};

    private AutoClear() { }

    static boolean valid(long value) {
        for (long option : VALUES) if (option == value) return true;
        return false;
    }

    static boolean live(long time, long now, long retention) {
        return retention == NEVER || time > now - retention;
    }

    static long expiry(long time, long retention) {
        return retention == NEVER ? Long.MAX_VALUE : time + retention;
    }
}
