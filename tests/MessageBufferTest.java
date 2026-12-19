package cc.holey.linenotificationenhancer;

public final class MessageBufferTest {
    private static final long NOW = 1_800_000_000_000L;
    private static final long RETENTION = AutoClear.DAY;
    private static MessageBuffer.Message msg(String text, long time) { return new MessageBuffer.Message("Alice", text, time); }
    public static void main(String[] args) {
        MessageBuffer b = new MessageBuffer();
        assert b.add("room", "Project", true, msg("hello", NOW), NOW, RETENTION);
        assert !b.add("room", "Project", true, msg("hello", NOW), NOW, RETENTION) : "Repeated callback must deduplicate";
        assert b.add("room", "Project", true, msg("hello", NOW+1), NOW+1, RETENTION) : "Repeated text at a new time is a new message";
        assert !b.add("room", "Project", true, msg("hello", NOW+14), NOW+14, RETENTION, 50)
            : "Adjacent LINE retry inside the configured window must deduplicate";
        assert b.add("room", "Project", true, msg("hello", NOW+52), NOW+52, RETENTION, 50)
            : "Repeated text outside the configured window is a new message";
        assert b.add("room", "Project", true, new MessageBuffer.Message("Bob", "hello", NOW), NOW+1, RETENTION) : "Different senders are distinct";
        assert b.snapshot(NOW+52, RETENTION).get(0).messages.size() == 4;
        assert b.snapshot(NOW+1, RETENTION).get(0).group;
        MessageBuffer.Chat snapshot = b.snapshot(NOW+1, RETENTION).get(0);
        snapshot.messages.clear();
        assert b.snapshot(NOW+52, RETENTION).get(0).messages.size() == 4 : "Snapshots cannot mutate storage";
        assert !b.snapshot(NOW+52+RETENTION+1, AutoClear.NEVER).isEmpty() : "Disabled auto-clear expired messages";
        assert b.snapshot(NOW+52+RETENTION+1, RETENTION).isEmpty() : "Expire at retention boundary";
        assert !b.add("old", "Old", false, msg("expired", NOW-RETENTION), NOW, RETENTION);
        assert !b.add("empty", "Empty", false, msg("", NOW), NOW, RETENTION);
        for (int i=0; i<120; i++) b.add("many", "Many", false, msg("m"+i, NOW+i), NOW+120, RETENTION);
        assert b.snapshot(NOW+120, RETENTION).get(0).messages.size() == 100 : "Per-chat cap";
        assert b.snapshot(NOW+120, RETENTION).get(0).messages.get(0).text.equals("m20");
        MessageBuffer limited = new MessageBuffer();
        for (int i=0; i<300; i++) limited.add("long", "Long", false, msg("l"+i, NOW+i), NOW+300, RETENTION);
        assert limited.snapshot(NOW+300, RETENTION).get(0).messages.size() == 100 : "Default message limit";
        assert !limited.setMessageLimit(250) : "Raising the limit removes nothing";
        for (int i=300; i<600; i++) limited.add("long", "Long", false, msg("l"+i, NOW+i), NOW+600, RETENTION);
        assert limited.snapshot(NOW+600, RETENTION).get(0).messages.size() == 250 : "Raised message limit";
        assert limited.setMessageLimit(10) : "Lowering the limit trims existing conversations";
        assert limited.snapshot(NOW+600, RETENTION).get(0).messages.size() == 10;
        assert limited.snapshot(NOW+600, RETENTION).get(0).messages.get(0).text.equals("l590") : "Trim keeps newest messages";
        assert !limited.setMessageLimit(MessageBuffer.UNLIMITED_MESSAGES) : "Unlimited removes nothing";
        for (int i=600; i<1200; i++) limited.add("long", "Long", false, msg("l"+i, NOW+i), NOW+1200, RETENTION);
        assert limited.snapshot(NOW+1200, RETENTION).get(0).messages.size() == 610 : "Unlimited keeps every message";
        limited.setMessageLimit(-1);
        assert limited.messageLimit() == MessageBuffer.DEFAULT_MESSAGE_LIMIT : "Invalid limits fall back to the default";
        assert MessageBuffer.validMessageLimit(501) == MessageBuffer.DEFAULT_MESSAGE_LIMIT && MessageBuffer.validMessageLimit(500) == 500;
        b.add("many", "Many", false, msg("out of order", NOW+21), NOW+120, RETENTION);
        assert b.snapshot(NOW+120, RETENTION).get(0).latest() == NOW+119 : "Sort messages by event time";
        for (int i=0; i<60; i++) b.add("chat"+i, "Same display name", false, msg("x", NOW+200+i), NOW+300, RETENTION);
        assert b.snapshot(NOW+300, RETENTION).size() == 50 : "Global cap";
        assert b.snapshot(NOW+300, RETENTION).get(0).id.equals("chat59");
        b.remove("chat59");
        assert b.snapshot(NOW+300, RETENTION).size() == 49 : "Delete removes only one conversation";
        assert b.snapshot(NOW+300, RETENTION).stream().noneMatch(c -> c.id.equals("chat59"));
        b.remove("chat59");
        assert b.snapshot(NOW+300, RETENTION).size() == 49 : "Deleting a missing conversation is harmless";
        b.clear(); assert b.snapshot(NOW+300, RETENTION).isEmpty();
        System.out.println("PASS: deduplication, distinct senders, repeated messages, expiry, snapshots, ordering, caps, configurable message limit, scoped deletion, clear");
    }
}
