package cc.holey.linenotificationenhancer;

import java.util.Arrays;
import java.util.List;

public final class RowGesturesTest {
    public static void main(String[] args) {
        assert RowGestures.PIN.equals(RowGestures.SWIPE_RIGHT_DEFAULT) : "Swiping right pins by default";
        assert RowGestures.DELETE.equals(RowGestures.SWIPE_LEFT_DEFAULT) : "Swiping left deletes by default";
        assert RowGestures.PIN.equals(RowGestures.LONG_PRESS_DEFAULT) && RowGestures.LONG_PRESSES[0].equals(RowGestures.LONG_PRESS_DEFAULT)
            : "A long press pins by default, listed first";
        for (String action : RowGestures.SWIPES) assert RowGestures.validSwipe(action) : "Listed swipe is valid: " + action;
        for (String action : RowGestures.LONG_PRESSES) assert RowGestures.validLongPress(action) : "Listed long press is valid: " + action;
        // A long press offers every swipe action except Off.
        assert RowGestures.LONG_PRESSES.length == RowGestures.SWIPES.length - 1 && !RowGestures.validLongPress(RowGestures.NONE)
            : "A long press offers every action but Off";
        for (String action : RowGestures.SWIPES) if (!RowGestures.NONE.equals(action))
            assert RowGestures.validLongPress(action) : "Long press lacks " + action;
        assert !RowGestures.validSwipe("archive") && !RowGestures.validSwipe(null) && !RowGestures.validLongPress(null)
            : "Unknown actions are rejected";
        assert RowGestures.swipeOrDefault("archive", RowGestures.SWIPE_LEFT_DEFAULT).equals(RowGestures.DELETE)
            && RowGestures.swipeOrDefault(RowGestures.NONE, RowGestures.SWIPE_LEFT_DEFAULT).equals(RowGestures.NONE)
            : "Unknown swipes fall back to the direction's default; Off is kept";
        assert RowGestures.longPressOrDefault("archive").equals(RowGestures.PIN) : "Unknown long presses fall back to Pin";
        for (String action : RowGestures.SWIPES)
            assert RowGestures.slidesOff(action) == (RowGestures.DELETE.equals(action) || RowGestures.HIDE.equals(action))
                : "Only Delete and Hide slide the row away: " + action;
        assert RowGestures.validSwipe(RowGestures.HIDE) && RowGestures.validLongPress(RowGestures.HIDE)
            && !RowGestures.needsEnhancement(RowGestures.HIDE) : "Hide is offered for swipes and long presses, with or without enhancement";
        // Mode changes need enhancement; a long press shows actions instead when it is off.
        assert RowGestures.needsEnhancement(RowGestures.MUTE) && RowGestures.needsEnhancement(RowGestures.MODE)
            && !RowGestures.needsEnhancement(RowGestures.ENHANCE) && !RowGestures.needsEnhancement(RowGestures.OPEN_LINE)
            : "Only Mute and notification mode need enhancement";
        assert RowGestures.forConversation(RowGestures.MUTE, false).equals(RowGestures.ACTIONS)
            && RowGestures.forConversation(RowGestures.MODE, false).equals(RowGestures.ACTIONS)
            && RowGestures.forConversation(RowGestures.MUTE, true).equals(RowGestures.MUTE)
            && RowGestures.forConversation(RowGestures.ENHANCE, false).equals(RowGestures.ENHANCE)
            : "Without enhancement, mode changes fall back to Show actions";
        // Short-swipe buttons: this side, the other side, then More, without repeats or unusable actions.
        assert RowGestures.buttons(RowGestures.PIN, RowGestures.DELETE, true)
            .equals(Arrays.asList(RowGestures.PIN, RowGestures.DELETE, RowGestures.ACTIONS)) : "Default buttons";
        assert RowGestures.buttons(RowGestures.DELETE, RowGestures.PIN, true)
            .equals(Arrays.asList(RowGestures.DELETE, RowGestures.PIN, RowGestures.ACTIONS)) : "Buttons start with this side";
        assert RowGestures.buttons(RowGestures.NONE, RowGestures.PIN, true)
            .equals(Arrays.asList(RowGestures.PIN, RowGestures.ACTIONS)) : "Off is skipped";
        assert RowGestures.buttons(RowGestures.ACTIONS, RowGestures.ACTIONS, true)
            .equals(Arrays.asList(RowGestures.ACTIONS)) : "More appears once";
        assert RowGestures.buttons(RowGestures.MUTE, RowGestures.MODE, false)
            .equals(Arrays.asList(RowGestures.ACTIONS)) : "Mode changes are skipped without enhancement";
        List<String> most = RowGestures.buttons(RowGestures.CLEAR, RowGestures.DISMISS, true);
        assert most.size() <= RowGestures.MAX_BUTTONS && most.get(most.size() - 1).equals(RowGestures.ACTIONS) : "More ends the buttons";
        assert RowGestures.DELETE_UNDO_DEFAULT : "Deleting with a gesture offers Undo instead of asking by default";
        System.out.println("RowGesturesTest passed");
    }
}
