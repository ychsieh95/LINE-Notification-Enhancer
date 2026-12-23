package cc.holey.linenotificationenhancer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bounded in-memory message storage. {@link PreviewStorage} also saves it on the device unless Message preview
 * storage is Memory only. File backups require explicit export.
 */
public final class MessageBuffer {
    /** MAX_MESSAGES is the largest numeric message limit; UNLIMITED_MESSAGES disables count trimming. */
    public static final int MAX_CHATS = 50, MAX_MESSAGES = 500;
    static final int UNLIMITED_MESSAGES = 0, MIN_MESSAGE_LIMIT = 1, DEFAULT_MESSAGE_LIMIT = 100;
    static final int MIN_DUPLICATE_WINDOW_MS = 1, MAX_DUPLICATE_WINDOW_MS = 1000;
    static final int DEFAULT_DUPLICATE_WINDOW_MS = 50;
    public static final class Message {
        public final String sender, text;
        public final long time;
        /** LINE's public sticker image URL, or null. {@link #text} stays the readable fallback. */
        public final String sticker;
        public Message(String sender, String text, long time) { this(sender, text, time, null); }
        public Message(String sender, String text, long time, String sticker) {
            this.sender = sender; this.text = text; this.time = time;
            this.sticker = sticker == null || sticker.isEmpty() ? null : sticker;
        }
    }
    public static final class Chat {
        public final String id;
        public String title;
        public boolean group;
        public final List<Message> messages = new ArrayList<>();
        Chat(String id, String title, boolean group) { this.id = id; this.title = title; this.group = group; }
        public long latest() { return messages.isEmpty() ? 0 : messages.get(messages.size() - 1).time; }
    }
    private final LinkedHashMap<String, Chat> chats = new LinkedHashMap<>();
    private int messageLimit = DEFAULT_MESSAGE_LIMIT;
    static int validMessageLimit(int value) {
        return value == UNLIMITED_MESSAGES || value >= MIN_MESSAGE_LIMIT && value <= MAX_MESSAGES
            ? value : DEFAULT_MESSAGE_LIMIT;
    }
    synchronized int messageLimit() { return messageLimit; }
    /** Applies the limit to every stored conversation, dropping the oldest messages. Returns true if any were removed. */
    public synchronized boolean setMessageLimit(int limit) {
        messageLimit = validMessageLimit(limit);
        boolean trimmed = false;
        if (messageLimit == UNLIMITED_MESSAGES) return false;
        for (Chat chat : chats.values())
            while (chat.messages.size() > messageLimit) { chat.messages.remove(0); trimmed = true; }
        return trimmed;
    }
    public synchronized boolean add(String id, String title, boolean group, Message message, long now, long retention) {
        return add(id, title, group, message, now, retention, 0);
    }
    public synchronized boolean add(String id, String title, boolean group, Message message, long now, long retention,
            long duplicateWindow) {
        prune(now, retention);
        if (message.text == null || message.text.isEmpty() || !AutoClear.live(message.time, now, retention)) return false;
        Chat chat = chats.get(id);
        if (chat == null) { chat = new Chat(id, title, group); chats.put(id, chat); }
        chat.title = title; chat.group = group;
        for (Message old : chat.messages) {
            if (old.time == message.time && old.sender.equals(message.sender) && old.text.equals(message.text)) return false;
        }
        if (!chat.messages.isEmpty() && duplicateWindow > 0
                && duplicate(chat.messages.get(chat.messages.size() - 1), message, duplicateWindow)) return false;
        chat.messages.add(message);
        chat.messages.sort((a,b) -> Long.compare(a.time, b.time));
        while (messageLimit != UNLIMITED_MESSAGES && chat.messages.size() > messageLimit) chat.messages.remove(0);
        while (chats.size() > MAX_CHATS) {
            String oldest = null; long time = Long.MAX_VALUE;
            for (Chat c : chats.values()) if (oldest == null || c.latest() < time) { oldest = c.id; time = c.latest(); }
            chats.remove(oldest);
        }
        return true;
    }
    static boolean duplicate(Message first, Message second, long window) {
        return first.sender.equals(second.sender) && first.text.equals(second.text)
            && Math.abs(first.time - second.time) <= window;
    }
    static int validDuplicateWindow(int value) {
        return value >= MIN_DUPLICATE_WINDOW_MS && value <= MAX_DUPLICATE_WINDOW_MS
            ? value : DEFAULT_DUPLICATE_WINDOW_MS;
    }
    public synchronized List<Chat> snapshot(long now, long retention) {
        prune(now, retention);
        List<Chat> result = new ArrayList<>();
        for (Chat c : chats.values()) {
            Chat copy = new Chat(c.id, c.title, c.group); copy.messages.addAll(c.messages); result.add(copy);
        }
        result.sort((a,b) -> Long.compare(b.latest(), a.latest()));
        return result;
    }
    public synchronized void clear() { chats.clear(); }
    public synchronized void remove(String id) { chats.remove(id); }
    private void prune(long now, long retention) {
        java.util.Iterator<Map.Entry<String, Chat>> it = chats.entrySet().iterator();
        while (it.hasNext()) {
            Chat chat = it.next().getValue();
            chat.messages.removeIf(m -> !AutoClear.live(m.time, now, retention));
            if (chat.messages.isEmpty()) it.remove();
        }
    }
}
