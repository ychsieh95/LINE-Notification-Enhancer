package cc.holey.linenotificationenhancer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Platform-independent rules for the order of the buttons on enhanced notifications. The order is saved
 * as the button names joined by commas, and must name every button exactly once.
 */
final class NotificationActions {
    static final String KEY = "notification_action_order";
    static final String CONFIGURE = "configure", OPEN_LINE = "open_line";
    /** Every button, in the default order. */
    static final String[] ALL = {CONFIGURE, OPEN_LINE};
    static final String DEFAULT = String.join(",", ALL);
    private NotificationActions() { }

    static boolean valid(String order) {
        if (order == null) return false;
        List<String> names = Arrays.asList(order.split(",", -1));
        if (names.size() != ALL.length) return false;
        for (String name : ALL) if (!names.contains(name)) return false;
        return true;
    }

    static String validOrDefault(String order) { return valid(order) ? order : DEFAULT; }

    /** The buttons in {@code order}, or in the default order when {@code order} is not valid. */
    static List<String> list(String order) { return new ArrayList<>(Arrays.asList(validOrDefault(order).split(","))); }

    /** {@code order} with the button at {@code from} moved to {@code to}; positions are clamped to the list. */
    static String move(String order, int from, int to) {
        List<String> names = list(order);
        int last = names.size() - 1;
        from = Math.max(0, Math.min(last, from)); to = Math.max(0, Math.min(last, to));
        names.add(to, names.remove(from));
        return String.join(",", names);
    }
}
