package cc.holey.linenotificationenhancer;

/** Platform-independent rules for how a conversation card moves when the quick notification mode menu opens from the bottom of the list. */
final class ModeMenuMotions {
    static final String KEY = "mode_menu_card_motion";
    /** The card lifts in place; if the menu would cover it, the card alone floats up above the menu. */
    static final String FLOAT = "float";
    /** The card lifts in place; if the menu would cover it, the list scrolls it up and scrolls back on close. */
    static final String SCROLL = "scroll";
    /** The card lifts in place even if the menu covers it; the menu then names the conversation. */
    static final String STAY = "stay";
    static final String DEFAULT = FLOAT;
    /** Settings order: the default first. */
    static final String[] ALL = {FLOAT, SCROLL, STAY};
    private ModeMenuMotions() { }

    static boolean valid(String motion) {
        for (String value : ALL) if (value.equals(motion)) return true;
        return false;
    }

    static String validOrDefault(String motion) { return valid(motion) ? motion : DEFAULT; }

    /**
     * Where the lifted card's top goes, relative to the same coordinates as {@code cardTop}, when the list
     * is not scrolled. Returns {@code cardTop} when the menu leaves the card visible.
     */
    static int floatTop(int cardTop, int cardHeight, int sheetTop, int gap, int minTop) {
        int highest = sheetTop - gap - cardHeight;
        return cardTop <= highest ? cardTop : Math.max(minTop, highest);
    }

    /** How far the list must scroll down so the card ends above the menu, within what the list can scroll. */
    static int scrollBy(int cardTop, int cardHeight, int sheetTop, int gap, int scrollRemaining) {
        int overlap = cardTop + cardHeight + gap - sheetTop;
        return Math.max(0, Math.min(overlap, scrollRemaining));
    }
}
