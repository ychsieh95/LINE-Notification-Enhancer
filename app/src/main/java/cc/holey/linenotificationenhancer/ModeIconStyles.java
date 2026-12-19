package cc.holey.linenotificationenhancer;

/** Platform-independent identifiers for the notification mode icon style setting. */
final class ModeIconStyles {
    static final String PHONE = "phone", BELL = "bell", BELL_BADGE = "bell_badge", FILLED_BELL = "filled_bell",
        BUBBLE = "bubble", BUBBLE_MARK = "bubble_mark", BANNER = "banner", EYE = "eye", BOX = "box", TRAY = "tray";
    static final String DEFAULT = PHONE;
    /** Settings order; the default comes first. */
    static final String[] ALL = {PHONE, BELL, BELL_BADGE, FILLED_BELL, BUBBLE, BUBBLE_MARK, BANNER, EYE, BOX, TRAY};
    private ModeIconStyles() { }

    static boolean valid(String style) {
        for (String value : ALL) if (value.equals(style)) return true;
        return false;
    }

    static String validOrDefault(String style) { return valid(style) ? style : DEFAULT; }
}
