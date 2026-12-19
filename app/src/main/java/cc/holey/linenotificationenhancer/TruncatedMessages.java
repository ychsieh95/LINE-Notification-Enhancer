package cc.holey.linenotificationenhancer;

/**
 * Recognizes messages that LINE cut short, so the conversation view can offer to open LINE for the rest.
 *
 * <p>LINE delivers at most {@link #LIMIT} characters of a message's text in its notification and
 * adds no ellipsis, so a message of exactly that length is treated as cut off. Stored messages always
 * keep LINE's text unchanged.
 */
final class TruncatedMessages {
    /** The longest text LINE keeps in a notification, in UTF-16 units. */
    static final int LIMIT = 1024;
    static final String ELLIPSIS = "…";

    private TruncatedMessages() {}

    static boolean truncated(String text) { return text != null && text.length() >= LIMIT; }
}
