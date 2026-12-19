package cc.holey.linenotificationenhancer;

import java.util.ArrayList;
import java.util.List;

/**
 * Platform-independent rules for what swiping and long-pressing a row in Conversations does. Each swipe
 * direction has its own action; by default swiping right pins or unpins, swiping left deletes, and a long
 * press pins or unpins.
 */
final class RowGestures {
    static final String SWIPE_RIGHT_KEY = "swipe_right_action";
    static final String SWIPE_LEFT_KEY = "swipe_left_action";
    static final String LONG_PRESS_KEY = "long_press_action";
    /** Whether a short swipe stops partway and shows buttons; off by default. */
    static final String SHORT_BUTTONS_KEY = "swipe_short_buttons";
    /** Whether deleting with a gesture removes at once and offers Undo instead of asking. */
    static final String DELETE_UNDO_KEY = "swipe_delete_undo";
    /** Deleting with a gesture offers Undo instead of asking unless turned off. */
    static final boolean DELETE_UNDO_DEFAULT = true;

    /** Pins the conversation, or unpins it if it is already pinned. */
    static final String PIN = "pin";
    /** Hides the conversation from the main list, or shows a hidden one there again. */
    static final String HIDE = "hide";
    /** Mutes the conversation, or returns a muted one to the mode it had before. */
    static final String MUTE = "mute";
    /** Opens the quick notification mode menu for the conversation. */
    static final String MODE = "mode";
    /** Turns the conversation's enhancement off, or back on. */
    static final String ENHANCE = "enhance";
    /** Asks to leave for the conversation in LINE, as the Open in LINE button does. */
    static final String OPEN_LINE = "open_line";
    /** Removes the conversation's enhanced notification from the notification shade. */
    static final String DISMISS = "dismiss";
    /** Asks to clear the conversation's captured messages, keeping its settings. */
    static final String CLEAR = "clear";
    /** Asks to delete the conversation, or deletes it with Undo when that is on. */
    static final String DELETE = "delete";
    /** Opens a sheet naming the conversation, with every action. */
    static final String ACTIONS = "actions";
    /** The row does not move sideways in this direction. */
    static final String NONE = "none";

    static final String SWIPE_RIGHT_DEFAULT = PIN;
    static final String SWIPE_LEFT_DEFAULT = DELETE;
    static final String LONG_PRESS_DEFAULT = PIN;
    /** Settings order for either swipe direction. */
    static final String[] SWIPES = {PIN, HIDE, MUTE, MODE, ENHANCE, OPEN_LINE, DISMISS, CLEAR, DELETE, ACTIONS, NONE};
    /** Settings order for a long press, the default first; a long press is never off. */
    static final String[] LONG_PRESSES = {PIN, HIDE, MUTE, MODE, ENHANCE, OPEN_LINE, DISMISS, CLEAR, DELETE, ACTIONS};
    /** The most buttons a short swipe shows. */
    static final int MAX_BUTTONS = 3;

    private RowGestures() { }

    static boolean validSwipe(String action) { return contains(SWIPES, action); }

    static boolean validLongPress(String action) { return contains(LONG_PRESSES, action); }

    static String swipeOrDefault(String action, String fallback) { return validSwipe(action) ? action : fallback; }

    static String longPressOrDefault(String action) { return validLongPress(action) ? action : LONG_PRESS_DEFAULT; }

    /** Whether the row slides away before the action runs, because the action removes it from the list shown. */
    static boolean slidesOff(String action) { return DELETE.equals(action) || HIDE.equals(action); }

    /** Whether the action changes notification modes, which apply only while enhancement is on. */
    static boolean needsEnhancement(String action) { return MUTE.equals(action) || MODE.equals(action); }

    /**
     * The action a long press runs for a conversation: one that needs enhancement shows actions instead when
     * enhancement is off, so a long press always does something.
     */
    static String forConversation(String action, boolean enhanced) {
        return needsEnhancement(action) && !enhanced ? ACTIONS : action;
    }

    /**
     * The buttons a short swipe shows on the side it reveals: this direction's action, the other
     * direction's, then More for the actions sheet, without repeats, Off, or actions the conversation
     * cannot use.
     */
    static List<String> buttons(String side, String other, boolean enhanced) {
        List<String> result = new ArrayList<>();
        for (String action : new String[] {side, other, ACTIONS}) {
            if (action == null || NONE.equals(action) || (needsEnhancement(action) && !enhanced) || result.contains(action)) continue;
            result.add(action);
            if (result.size() == MAX_BUTTONS) break;
        }
        return result;
    }

    private static boolean contains(String[] values, String value) {
        for (String candidate : values) if (candidate.equals(value)) return true;
        return false;
    }
}
