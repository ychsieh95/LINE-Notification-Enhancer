package cc.holey.linenotificationenhancer;

public final class ModeMenuMotionsTest {
    public static void main(String[] args) {
        assert ModeMenuMotions.FLOAT.equals(ModeMenuMotions.DEFAULT) : "Floating above the menu is the default";
        assert ModeMenuMotions.ALL[0].equals(ModeMenuMotions.DEFAULT) : "The default is listed first";
        for (String motion : ModeMenuMotions.ALL) assert ModeMenuMotions.valid(motion) : "Listed motion is valid: " + motion;
        assert !ModeMenuMotions.valid("lift") && !ModeMenuMotions.valid(null) : "Unknown motions are rejected";
        assert ModeMenuMotions.DEFAULT.equals(ModeMenuMotions.validOrDefault("unknown")) : "Unknown motions fall back to the default";
        // Screen of 2000 px, menu from 1400, 16 px gap, cards 200 px tall, nothing above 80.
        assert ModeMenuMotions.floatTop(300, 200, 1400, 16, 80) == 300 : "A card the menu leaves visible stays in place";
        assert ModeMenuMotions.floatTop(1184, 200, 1400, 16, 80) == 1184 : "A card exactly above the gap stays in place";
        assert ModeMenuMotions.floatTop(1500, 200, 1400, 16, 80) == 1184 : "A covered card floats to just above the menu";
        assert ModeMenuMotions.floatTop(900, 200, 200, 16, 80) == 80 : "A very tall menu never pushes the card off the top";
        assert ModeMenuMotions.scrollBy(300, 200, 1400, 16, 5000) == 0 : "A visible card needs no scrolling";
        assert ModeMenuMotions.scrollBy(1500, 200, 1400, 16, 5000) == 316 : "A covered card scrolls just above the menu";
        assert ModeMenuMotions.scrollBy(1500, 200, 1400, 16, 120) == 120 : "Scrolling stops where the list ends";
        System.out.println("ModeMenuMotionsTest passed");
    }
}
