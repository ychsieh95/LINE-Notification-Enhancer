package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

/**
 * How each swipe and long press action looks and what it calls, shared by Conversations and its Try it
 * page so both show the same colours, icons, and labels.
 */
final class RowGestureActions {
    /** What an action does to one conversation; Try it keeps the results on its own page. */
    interface Target {
        void pin(View row);
        void hide(View row);
        void mute(View row);
        void mode(View row);
        void enhance(View row);
        void openLine();
        void dismiss();
        void clear();
        /** {@code cancelled} slides a swiped row back if the delete does not go ahead. */
        void delete(Runnable cancelled);
        void actions();
    }

    /** The conversation's state that changes an action's icon or label. */
    static final class State {
        boolean pinned, hidden, muted, enabled = true;
        int mode = AppState.MODE_POPUP;
    }

    private RowGestureActions() { }

    static int fill(Context c, String action) {
        switch (action) {
            case RowGestures.PIN: return Ui.color(c, R.color.accent);
            case RowGestures.HIDE: return 0xFF6D4C7D;
            case RowGestures.MUTE: return 0xFF5B5F97;
            case RowGestures.MODE: return 0xFF2F6F8F;
            case RowGestures.ENHANCE: return 0xFF7A5B12;
            case RowGestures.OPEN_LINE: return 0xFF2E7D4F;
            case RowGestures.DISMISS: return 0xFF4F6470;
            case RowGestures.CLEAR: return 0xFF9A4A16;
            case RowGestures.DELETE: return c.getColor(R.color.danger_fill);
            default: return 0xFF55625C;
        }
    }

    static int icon(Context c, String action, State state) {
        switch (action) {
            case RowGestures.PIN: return R.drawable.ic_pin;
            case RowGestures.HIDE: return state.hidden ? R.drawable.ic_unhide : R.drawable.ic_hide;
            case RowGestures.MUTE: return state.muted ? R.drawable.ic_mode_popup_bell : R.drawable.ic_mode_mute;
            case RowGestures.MODE: return ModeIcons.icon(c, state.muted ? AppState.MODE_MUTE : state.mode);
            case RowGestures.ENHANCE: return state.enabled ? R.drawable.ic_enhancement_off : R.drawable.ic_enhancement_on;
            case RowGestures.OPEN_LINE: return R.drawable.ic_open_external;
            case RowGestures.DISMISS: return R.drawable.ic_close;
            case RowGestures.CLEAR: return R.drawable.ic_clear_all;
            case RowGestures.DELETE: return R.drawable.ic_delete;
            default: return R.drawable.ic_more;
        }
    }

    /** The short label shown behind a swiped row and on its buttons. */
    static CharSequence label(Context c, String action, State state, boolean button) {
        switch (action) {
            case RowGestures.PIN: return c.getText(state.pinned ? R.string.unpin : R.string.pin_to_top);
            case RowGestures.HIDE: return c.getText(state.hidden ? R.string.unhide : R.string.hide);
            case RowGestures.MUTE: return c.getText(state.muted ? R.string.unmute : R.string.mute);
            case RowGestures.MODE: return c.getText(R.string.notification_mode);
            case RowGestures.ENHANCE: return c.getText(state.enabled ? R.string.enhance_off : R.string.enhance_on);
            case RowGestures.OPEN_LINE: return c.getText(R.string.open_line);
            case RowGestures.DISMISS: return c.getText(R.string.dismiss_notification);
            case RowGestures.CLEAR: return c.getText(R.string.clear_previews);
            case RowGestures.DELETE: return c.getText(R.string.delete);
            default: return c.getText(button ? R.string.more_actions : R.string.gesture_actions);
        }
    }

    /** What screen readers call the action on the row. */
    static CharSequence spoken(Context c, String action, State state) {
        switch (action) {
            case RowGestures.MODE: return c.getText(R.string.change_notification_mode);
            case RowGestures.DELETE: return c.getText(R.string.delete_conversation);
            default: return label(c, action, state, false);
        }
    }

    /** Whether the conversation can use the action; Off and mode changes without enhancement cannot. */
    static boolean available(String action, State state) {
        return action != null && !RowGestures.NONE.equals(action) && (state.enabled || !RowGestures.needsEnhancement(action));
    }

    /** Runs the action; {@code row} anchors anything that lifts the row, and {@code cancelled} undoes a slide. */
    static void run(String action, Target target, View row, Runnable cancelled) {
        switch (action) {
            case RowGestures.PIN: target.pin(row); break;
            case RowGestures.HIDE: target.hide(row); break;
            case RowGestures.MUTE: target.mute(row); break;
            case RowGestures.MODE: target.mode(row); break;
            case RowGestures.ENHANCE: target.enhance(row); break;
            case RowGestures.OPEN_LINE: target.openLine(); break;
            case RowGestures.DISMISS: target.dismiss(); break;
            case RowGestures.CLEAR: target.clear(); break;
            case RowGestures.DELETE: target.delete(cancelled); break;
            default: target.actions();
        }
    }

    /** The swipe action for one direction, or null when it is off or the conversation cannot use it. */
    static SwipeRow.Action swipe(Context c, String action, State state, Target target, SwipeRow[] row) {
        if (!available(action, state)) return null;
        return new SwipeRow.Action(fill(c, action), icon(c, action, state), label(c, action, state, false),
            RowGestures.slidesOff(action), () -> run(action, target, row[0], () -> row[0].reset()));
    }

    /** The buttons a short swipe shows on one side, or none when short-swipe buttons are off. */
    static List<SwipeRow.Action> buttons(Context c, boolean on, String side, String other, State state, Target target, SwipeRow[] row) {
        List<SwipeRow.Action> result = new ArrayList<>();
        if (!on) return result;
        for (String action : RowGestures.buttons(side, other, state.enabled))
            result.add(new SwipeRow.Action(fill(c, action), icon(c, action, state), label(c, action, state, true), false,
                () -> run(action, target, row[0], null)));
        return result;
    }
}
