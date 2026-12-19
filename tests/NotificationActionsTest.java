package cc.holey.linenotificationenhancer;

/** Checks the saved order of the buttons on enhanced notifications. */
public final class NotificationActionsTest {
    public static void main(String[] args) {
        assert NotificationActions.DEFAULT.equals("configure,open_line") : "Configure comes first by default";
        assert NotificationActions.valid("open_line,configure") : "Either order is valid";
        assert !NotificationActions.valid(null) && !NotificationActions.valid("") : "Missing order is invalid";
        assert !NotificationActions.valid("configure") : "Every button must be named";
        assert !NotificationActions.valid("configure,configure") : "No button twice";
        assert !NotificationActions.valid("configure,open_line,") : "No empty names";
        assert !NotificationActions.valid("configure,bogus") : "No unknown buttons";
        assert NotificationActions.validOrDefault("bogus").equals(NotificationActions.DEFAULT) : "Invalid order falls back";
        assert NotificationActions.list("open_line,configure").get(0).equals("open_line") : "List follows the order";
        assert NotificationActions.list(null).get(0).equals("configure") : "List falls back to the default";
        assert NotificationActions.move(NotificationActions.DEFAULT, 0, 1).equals("open_line,configure") : "Move down";
        assert NotificationActions.move("open_line,configure", 1, 0).equals("configure,open_line") : "Move up";
        assert NotificationActions.move(NotificationActions.DEFAULT, 0, 9).equals("open_line,configure") : "Clamped target";
        assert NotificationActions.move(NotificationActions.DEFAULT, 1, 1).equals(NotificationActions.DEFAULT) : "Same place";
        System.out.println("NotificationActionsTest passed");
    }
}
