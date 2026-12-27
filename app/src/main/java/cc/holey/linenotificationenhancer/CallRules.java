package cc.holey.linenotificationenhancer;

/** Decides which LINE notifications are calls and when this app shows its own incoming-call pop-up. */
final class CallRules {
    /** Notification.CATEGORY_CALL. */
    static final String CATEGORY_CALL = "call";
    /** Notification.CallStyle's android.callType values; 0 means LINE did not set one. */
    static final int CALL_TYPE_UNKNOWN = 0, CALL_TYPE_INCOMING = 1;
    /** NotificationManager importance values: blocked, and the lowest level that pops up. */
    static final int IMPORTANCE_NONE = 0, IMPORTANCE_HIGH = 4;
    /** LINE's own call buttons copied to the pop-up; the third slot is this app's Ignore. */
    static final int MAX_LINE_ACTIONS = 2;
    private CallRules() { }

    /** A call is never treated as a message, even when LINE leaves its category empty. */
    static boolean isCall(String category, boolean fullScreen, int callType) {
        return CATEGORY_CALL.equals(category) || fullScreen || callType != CALL_TYPE_UNKNOWN;
    }

    /** Separates a ringing call from LINE's notification for a call in progress. */
    static boolean incoming(int callType, boolean fullScreen, boolean chronometer, int actions) {
        if (callType != CALL_TYPE_UNKNOWN) return callType == CALL_TYPE_INCOMING;
        if (chronometer) return false;
        return fullScreen || actions >= 2;
    }

    /** Pop up only when the setting is on and Android will not pop up LINE's own call notification. */
    static boolean needsPopup(boolean enabled, int lineImportance) {
        return enabled && lineImportance > IMPORTANCE_NONE && lineImportance < IMPORTANCE_HIGH;
    }

    /** Android 14 added a user-controlled permission for full-screen notifications. */
    static final int FULL_SCREEN_PERMISSION_SDK = 34;

    /** Whether to ask for the full-screen permission: Full screen is chosen but Android would not allow it. */
    static boolean needsFullScreenPermission(boolean fullScreenChosen, int sdk, boolean permitted) {
        return fullScreenChosen && sdk >= FULL_SCREEN_PERMISSION_SDK && !permitted;
    }

    /** What one of LINE's call buttons does, so it can be colored: answer green, decline red, others neutral. */
    static final int ROLE_OTHER = 0, ROLE_ANSWER = 1, ROLE_DECLINE = 2;
    /** This app's own Ignore button, which only silences the pop-up. */
    static final int ROLE_IGNORE = 3;

    /**
     * The left-to-right button orders the user can choose, as letters for Decline, Ignore, and Answer.
     * The first matches Android's call notification: Decline on the left, Answer on the right.
     */
    static final String[] ORDERS = {"DIA", "AID", "DAI", "ADI", "IDA", "IAD"};
    static final String DEFAULT_ORDER = ORDERS[0];

    static String validOrder(String order) {
        for (String known : ORDERS) if (known.equals(order)) return known;
        return DEFAULT_ORDER;
    }

    /** {@code order} with the button at place {@code from} moved to place {@code to}. */
    static String move(String order, int from, int to) {
        StringBuilder moved = new StringBuilder(validOrder(order));
        char button = moved.charAt(from);
        return moved.deleteCharAt(from).insert(to, button).toString();
    }

    /** The roles of {@code order}, left to right. */
    static int[] roles(String order) {
        String valid = validOrder(order);
        int[] roles = new int[valid.length()];
        for (int i = 0; i < roles.length; i++) roles[i] = role(valid.charAt(i));
        return roles;
    }

    private static int role(char letter) {
        return letter == 'D' ? ROLE_DECLINE : letter == 'A' ? ROLE_ANSWER : ROLE_IGNORE;
    }

    /** Left-to-right place in the default order. */
    static int position(int role) {
        return position(role, DEFAULT_ORDER);
    }

    /**
     * Left-to-right place in the chosen order. A LINE button that is neither Answer nor Decline
     * sits just before Ignore, so the app's own button stays where the user put it.
     */
    static int position(int role, String order) {
        String valid = validOrder(order);
        if (role == ROLE_OTHER) return valid.indexOf('I') * 2 - 1;
        char letter = role == ROLE_DECLINE ? 'D' : role == ROLE_ANSWER ? 'A' : 'I';
        return valid.indexOf(letter) * 2;
    }

    /**
     * LINE's CallStyle notification names its Answer and Decline intents, which identifies each button
     * whatever language its label is in. A button matching neither stays neutral.
     */
    static int role(boolean answerIntent, boolean declineIntent) {
        if (answerIntent == declineIntent) return ROLE_OTHER;
        return answerIntent ? ROLE_ANSWER : ROLE_DECLINE;
    }

    /** How the call screen's buttons work: a tap, a swipe up, or a swipe to a circle in the center. */
    static final String GESTURE_TAP = "tap", GESTURE_UP = "up", GESTURE_CENTER = "center";
    static final String DEFAULT_GESTURE = GESTURE_UP;

    static String validGesture(String gesture) {
        return GESTURE_TAP.equals(gesture) || GESTURE_CENTER.equals(gesture) ? gesture : DEFAULT_GESTURE;
    }

    /** How far up a full swipe up is. */
    static final int SWIPE_UP_DP = 120;
    /**
     * How much of a full swipe a call button must cover before letting go counts, and how much of it a
     * tapped button hops to show the way.
     */
    static final float SWIPE_NEEDED = 0.7f, SWIPE_HOP = 0.16f;

    /** Whether Answer or Decline sits left of the center when swiped there: the chosen order without Ignore. */
    static boolean leftOfCenter(int role, String order) {
        return role == ROLE_ANSWER ? position(ROLE_ANSWER, order) < position(ROLE_DECLINE, order)
            : position(ROLE_DECLINE, order) < position(ROLE_ANSWER, order);
    }

    /**
     * How far along the straight way ({@code toX}, {@code toY}) of a full swipe a finger that moved
     * ({@code x}, {@code y}) has brought a button: 0 at its place, 1 at the end. Moving away stays 0.
     */
    static float swipeProgress(float x, float y, float toX, float toY) {
        float length = toX * toX + toY * toY;
        return length == 0 ? 0 : Math.max(0, Math.min(1, (x * toX + y * toY) / length));
    }

    /** Whether letting go here uses the button; sliding back first cancels. */
    static boolean swiped(float progress) { return progress >= SWIPE_NEEDED; }

    static int lineActions(int available) {
        return Math.max(0, Math.min(available, MAX_LINE_ACTIONS));
    }
}
