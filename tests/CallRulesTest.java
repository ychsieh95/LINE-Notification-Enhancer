package cc.holey.linenotificationenhancer;

public final class CallRulesTest {
    public static void main(String[] args) {
        assert CallRules.isCall("call", false, 0) : "Call category is a call";
        assert CallRules.isCall(null, true, 0) : "A full-screen notification without a category is a call";
        assert CallRules.isCall(null, false, CallRules.CALL_TYPE_INCOMING) : "CallStyle type marks a call";
        assert !CallRules.isCall("msg", false, 0) && !CallRules.isCall(null, false, 0) : "Messages are not calls";

        assert CallRules.incoming(CallRules.CALL_TYPE_INCOMING, false, true, 0) : "CallStyle incoming type wins";
        assert !CallRules.incoming(2, true, false, 2) : "CallStyle ongoing type is not ringing";
        assert CallRules.incoming(0, true, false, 0) : "Full-screen call is ringing";
        assert CallRules.incoming(0, false, false, 2) : "Answer and Decline buttons mark a ringing call";
        assert !CallRules.incoming(0, true, true, 2) : "A call timer means the call is in progress";
        assert !CallRules.incoming(0, false, false, 1) : "A single Hang up button is not a ringing call";

        assert CallRules.needsPopup(true, 3) && CallRules.needsPopup(true, 1) : "LINE pop-up off needs this app's pop-up";
        assert !CallRules.needsPopup(true, CallRules.IMPORTANCE_HIGH) && !CallRules.needsPopup(true, 5) : "LINE still pops up";
        assert !CallRules.needsPopup(true, CallRules.IMPORTANCE_NONE) : "Blocked LINE calls stay blocked";
        assert !CallRules.needsPopup(true, -1000) : "Unknown importance does not alert";
        assert !CallRules.needsPopup(false, 3) : "The setting is off";

        assert CallRules.lineActions(0) == 0 && CallRules.lineActions(2) == 2 && CallRules.lineActions(4) == 2
            : "At most two LINE buttons leave room for Ignore";
        assert !CallRules.needsFullScreenPermission(false, 36, false) : "Notification choice needs no permission";
        assert !CallRules.needsFullScreenPermission(true, 33, false) : "Android 13 and earlier grant it at install";
        assert CallRules.needsFullScreenPermission(true, 34, false) : "Android 14 needs the user's permission";
        assert !CallRules.needsFullScreenPermission(true, 36, true) : "Granted permission needs no prompt";
        assert CallRules.role(true, false) == CallRules.ROLE_ANSWER : "LINE's answer intent is Answer";
        assert CallRules.role(false, true) == CallRules.ROLE_DECLINE : "LINE's decline intent is Decline";
        assert CallRules.role(false, false) == CallRules.ROLE_OTHER : "Unknown buttons stay neutral";
        assert CallRules.role(true, true) == CallRules.ROLE_OTHER : "An ambiguous button stays neutral";
        assert CallRules.position(CallRules.ROLE_DECLINE) < CallRules.position(CallRules.ROLE_OTHER)
            && CallRules.position(CallRules.ROLE_OTHER) < CallRules.position(CallRules.ROLE_IGNORE)
            && CallRules.position(CallRules.ROLE_IGNORE) < CallRules.position(CallRules.ROLE_ANSWER)
            : "One row: Decline, other buttons, Ignore, Answer";
        assert CallRules.ORDERS.length == 6 : "Every order of the three buttons is offered";
        assert java.util.Arrays.stream(CallRules.ORDERS).distinct().count() == 6 : "Orders are distinct";
        for (String order : CallRules.ORDERS) {
            int[] roles = CallRules.roles(order);
            assert roles.length == 3 : "Each order has three buttons";
            for (int i = 0; i < roles.length; i++)
                assert CallRules.position(roles[i], order) == i * 2 : "Positions follow the order: " + order;
            int other = CallRules.position(CallRules.ROLE_OTHER, order);
            assert other == CallRules.position(CallRules.ROLE_IGNORE, order) - 1 : "Other LINE buttons sit just before Ignore";
        }
        assert CallRules.validOrder(null).equals(CallRules.DEFAULT_ORDER) : "A missing order uses the default";
        assert CallRules.validOrder("XYZ").equals(CallRules.DEFAULT_ORDER) : "An unknown order uses the default";
        assert CallRules.DEFAULT_ORDER.equals("DIA") : "The default matches Android's call notification";
        assert CallRules.position(CallRules.ROLE_ANSWER, "AID") < CallRules.position(CallRules.ROLE_IGNORE, "AID")
            && CallRules.position(CallRules.ROLE_IGNORE, "AID") < CallRules.position(CallRules.ROLE_DECLINE, "AID")
            : "Answer, Ignore, Decline";
        for (String gesture : new String[] {CallRules.GESTURE_TAP, CallRules.GESTURE_UP, CallRules.GESTURE_CENTER})
            assert CallRules.validGesture(gesture).equals(gesture) : "Known gestures are kept: " + gesture;
        assert CallRules.move("DIA", 0, 2).equals("IAD") && CallRules.move("DIA", 2, 0).equals("ADI") && CallRules.move("DIA", 1, 2).equals("DAI")
            : "A dragged button lands in its new place";
        for (String order : CallRules.ORDERS) for (int from = 0; from < 3; from++) for (int to = 0; to < 3; to++) {
            String moved = CallRules.move(order, from, to);
            assert CallRules.validOrder(moved).equals(moved) && (from != to || moved.equals(order)) : "Every move is a known order: " + order;
        }
        assert CallRules.validGesture(null).equals(CallRules.GESTURE_UP) && CallRules.validGesture("spin").equals(CallRules.GESTURE_UP)
            : "Swipe up is the default";
        for (String order : CallRules.ORDERS) {
            boolean answerLeft = CallRules.leftOfCenter(CallRules.ROLE_ANSWER, order), declineLeft = CallRules.leftOfCenter(CallRules.ROLE_DECLINE, order);
            assert answerLeft != declineLeft : "One button on each side: " + order;
            assert declineLeft == order.indexOf('D') < order.indexOf('A') : "The sides follow the order: " + order;
        }
        assert CallRules.swipeProgress(50, 0, 100, 0) == 0.5f && CallRules.swipeProgress(-50, 0, -100, 0) == 0.5f
            : "Either side moves toward the center";
        assert CallRules.swipeProgress(0, -50, 0, -100) == 0.5f : "A button moves up";
        assert CallRules.swipeProgress(-50, 0, 100, 0) == 0 && CallRules.swipeProgress(0, 80, 100, 0) == 0
            : "Moving away or across does nothing";
        assert CallRules.swipeProgress(300, 0, 100, 0) == 1 : "The button stops at the end of the swipe";
        assert CallRules.swipeProgress(10, 10, 0, 0) == 0 : "No way to go is no progress";
        assert CallRules.swiped(CallRules.SWIPE_NEEDED) && CallRules.swiped(1) && !CallRules.swiped(0.6f) && !CallRules.swiped(0)
            : "A swipe must cover most of the way";
        assert CallRules.SWIPE_HOP < CallRules.SWIPE_NEEDED : "A hop is only a hint";
        System.out.println("CallRulesTest passed");
    }
}
