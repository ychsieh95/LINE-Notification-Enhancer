package cc.holey.linenotificationenhancer;

public final class SwipeDecisionsTest {
    public static void main(String[] args) {
        int width = 1000; float fling = 400; int tray = 240;
        // The threshold: 40% of the width, either way.
        assert !SwipeDecisions.armed(400, width, 0) && SwipeDecisions.armed(401, width, 0) && SwipeDecisions.armed(-401, width, 0)
            : "Past 40% the action is armed";
        assert !SwipeDecisions.armed(500, 0, 0) : "A row without width is never armed";
        // On a phone-sized row, three buttons are wider than 40%: the action arms only clearly past them.
        int phone = 411;
        assert !SwipeDecisions.armed(200, phone, tray) && !SwipeDecisions.armed(240, phone, tray) && !SwipeDecisions.armed(300, phone, tray)
            : "Never armed while the buttons show or just past them";
        assert SwipeDecisions.armed(302, phone, tray) && SwipeDecisions.armed(-302, phone, tray) : "Armed 15% of the width past the buttons";
        assert SwipeDecisions.armed(401, width, 80) && !SwipeDecisions.armed(400, width, 80) : "Narrow buttons keep the 40% threshold";
        assert SwipeDecisions.release(200, phone, 0, fling, true, tray) == SwipeDecisions.Release.REVEAL
            : "A drag past 40% that is still within the buttons opens them";
        assert SwipeDecisions.release(280, phone, 0, fling, true, tray) == SwipeDecisions.Release.REVEAL
            : "A slow drag just past the buttons opens them";
        assert SwipeDecisions.release(320, phone, 0, fling, true, tray) == SwipeDecisions.Release.RUN : "A long drag still runs";
        // Releasing without buttons.
        assert SwipeDecisions.release(450, width, 0, fling, true, 0) == SwipeDecisions.Release.RUN : "Past the threshold runs";
        assert SwipeDecisions.release(300, width, 0, fling, true, 0) == SwipeDecisions.Release.BACK : "Short of it springs back";
        assert SwipeDecisions.release(200, width, 900, fling, true, 0) == SwipeDecisions.Release.RUN : "A quick fling runs";
        assert SwipeDecisions.release(100, width, 900, fling, true, 0) == SwipeDecisions.Release.BACK : "A tiny fling does not";
        assert SwipeDecisions.release(200, width, -900, fling, true, 0) == SwipeDecisions.Release.BACK : "A fling back does not run";
        assert SwipeDecisions.release(-450, width, 0, fling, true, 0) == SwipeDecisions.Release.RUN : "Leftward works the same";
        assert SwipeDecisions.release(450, width, 0, fling, false, 0) == SwipeDecisions.Release.BACK : "No action, nothing runs";
        assert SwipeDecisions.release(0, width, 900, fling, true, tray) == SwipeDecisions.Release.BACK : "No movement, nothing happens";
        // Releasing with buttons.
        assert SwipeDecisions.release(150, width, 0, fling, true, tray) == SwipeDecisions.Release.REVEAL : "Half the buttons stays open";
        assert SwipeDecisions.release(100, width, 0, fling, true, tray) == SwipeDecisions.Release.BACK : "Less closes";
        assert SwipeDecisions.release(200, width, 900, fling, true, tray) == SwipeDecisions.Release.REVEAL
            : "A fling within the buttons opens them rather than running";
        assert SwipeDecisions.release(300, width, 900, fling, true, tray) == SwipeDecisions.Release.RUN : "A fling past them runs";
        assert SwipeDecisions.release(450, width, 0, fling, true, tray) == SwipeDecisions.Release.RUN : "A full swipe still runs";
        assert SwipeDecisions.release(450, width, 0, fling, false, tray) == SwipeDecisions.Release.REVEAL
            : "Without an action, a long drag shows the buttons";
        // Where a drag may go.
        assert SwipeDecisions.clamp(500, true, 0, true, 0) == 500 && SwipeDecisions.clamp(-500, true, 0, true, 0) == -500 : "Free both ways";
        assert SwipeDecisions.clamp(500, false, 0, true, 0) == 0 : "No action or buttons, no movement";
        assert SwipeDecisions.clamp(500, false, tray, true, 0) == tray : "Buttons only, up to their width";
        assert SwipeDecisions.clamp(-500, true, 0, false, tray) == -tray : "The same on the left";
        System.out.println("SwipeDecisionsTest passed");
    }
}
