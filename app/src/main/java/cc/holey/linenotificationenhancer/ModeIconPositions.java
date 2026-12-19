package cc.holey.linenotificationenhancer;

/** Platform-independent identifiers for where the closer conversation list shows the notification mode icon. */
final class ModeIconPositions {
    /** Aligned icon column before a right-aligned time column. */
    static final String TIME_COLUMN = "time_column";
    /** Icon directly beside each time; icons follow the time width. */
    static final String BESIDE_TIME = "beside_time";
    /** Aligned icon column with each time left-aligned right after the icon. */
    static final String TIME_AFTER_ICON = "time_after_icon";
    /** Icon before the name; the preview starts at the card edge. */
    static final String BEFORE_NAME = "before_name";
    /** Icon before the name; the preview is indented to line up with the name. */
    static final String BEFORE_NAME_INDENTED = "before_name_indented";
    /** Icon right after the name text; a long name is shortened so the icon stays visible. */
    static final String AFTER_NAME = "after_name";
    static final String DEFAULT = AFTER_NAME;
    /** Settings order: the default first, then the icon's place from the start of the row to the end. */
    static final String[] ALL = {AFTER_NAME, BEFORE_NAME, BEFORE_NAME_INDENTED, BESIDE_TIME, TIME_COLUMN, TIME_AFTER_ICON};
    private ModeIconPositions() { }

    static boolean valid(String position) {
        for (String value : ALL) if (value.equals(position)) return true;
        return false;
    }

    static String validOrDefault(String position) { return valid(position) ? position : DEFAULT; }

    static boolean beforeName(String position) {
        return BEFORE_NAME.equals(position) || BEFORE_NAME_INDENTED.equals(position);
    }
}
