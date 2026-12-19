package cc.holey.linenotificationenhancer;

public final class TruncatedMessagesTest {
    public static void main(String[] args) {
        StringBuilder text = new StringBuilder();
        while (text.length() < TruncatedMessages.LIMIT) text.append("001 002 ");
        String full = text.substring(0, TruncatedMessages.LIMIT);
        assert !TruncatedMessages.truncated(null);
        assert !TruncatedMessages.truncated("");
        assert !TruncatedMessages.truncated(full.substring(0, TruncatedMessages.LIMIT - 1)) : "A message under LINE's limit is complete";
        assert TruncatedMessages.truncated(full) : "A message at LINE's limit was cut off";
        System.out.println("TruncatedMessagesTest passed");
    }
}
