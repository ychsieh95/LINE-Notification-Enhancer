package cc.holey.linenotificationenhancer;

/** Platform-independent identifiers for the message date and time format setting. */
final class TimestampStyles {
    static final String SMART = "smart", TIME = "time", DATE_TIME = "date_time", ISO = "iso";
    static final String DEFAULT = SMART;
    static final String[] ALL = {SMART, TIME, DATE_TIME, ISO};
    private TimestampStyles() { }

    static boolean valid(String style) {
        for (String value : ALL) if (value.equals(style)) return true;
        return false;
    }

    static String validOrDefault(String style) { return valid(style) ? style : DEFAULT; }
}
