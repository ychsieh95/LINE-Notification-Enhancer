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
        System.out.println("CallRulesTest passed");
    }
}
