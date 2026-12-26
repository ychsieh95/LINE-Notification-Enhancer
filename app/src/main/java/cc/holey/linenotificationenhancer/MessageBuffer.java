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
    private long revision;
    // Deletions can leave this lower bound too early, which only costs one extra expiry check.
    private long oldestTime = Long.MAX_VALUE;
    static int validMessageLimit(int value) {
        return value == UNLIMITED_MESSAGES || value >= MIN_MESSAGE_LIMIT && value <= MAX_MESSAGES
            ? value : DEFAULT_MESSAGE_LIMIT;
    }
    synchronized int messageLimit() { return messageLimit; }
    /** Changes whenever the stored conversations change, so {@link PreviewStorage} can skip saving the same content again. */
    synchronized long revision() { return revision; }
    /** Applies the limit to every stored conversation, dropping the oldest messages. Returns true if any were removed. */
    public synchronized boolean setMessageLimit(int limit) {
        int next = validMessageLimit(limit);
        if (messageLimit == next) return false;
        messageLimit = next;
        boolean trimmed = false;
        if (messageLimit == UNLIMITED_MESSAGES) return false;
        for (Chat chat : chats.values()) {
            int excess = chat.messages.size() - messageLimit;
            if (excess > 0) { chat.messages.subList(0, excess).clear(); trimmed = true; }
        }
        if (trimmed) revision++;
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
        if (!title.equals(chat.title) || chat.group != group) { chat.title = title; chat.group = group; revision++; }
        // Keep arrival order for equal timestamps. Only that group can contain an exact duplicate.
        int position = chat.messages.size();
        if (position > 0 && message.time < chat.latest()) {
            int low = 0;
            while (low < position) {
                int mid = (low + position) >>> 1;
                if (chat.messages.get(mid).time <= message.time) low = mid + 1;
                else position = mid;
            }
        }
        for (int i = position - 1; i >= 0; i--) {
            Message old = chat.messages.get(i);
            if (old.time != message.time) break;
            if (old.sender.equals(message.sender) && old.text.equals(message.text)) return false;
        }
        if (!chat.messages.isEmpty() && duplicateWindow > 0
                && duplicate(chat.messages.get(chat.messages.size() - 1), message, duplicateWindow)) return false;
        // A late arrival may still need a notification even if it falls outside the preview limit.
        if (position == 0 && messageLimit != UNLIMITED_MESSAGES && chat.messages.size() == messageLimit) return true;
        chat.messages.add(position, message); revision++;
        oldestTime = Math.min(oldestTime, message.time);
        if (messageLimit != UNLIMITED_MESSAGES && chat.messages.size() > messageLimit) chat.messages.remove(0);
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
    public synchronized void clear() { if (!chats.isEmpty()) { chats.clear(); revision++; } }
    public synchronized void remove(String id) { if (chats.remove(id) != null) revision++; }
    synchronized java.util.Set<String> liveIds(long now, long retention) {
        prune(now, retention);
        return new java.util.HashSet<>(chats.keySet());
    }
    synchronized void prune(long now, long retention) {
        if (AutoClear.live(oldestTime, now, retention)) return;
        oldestTime = Long.MAX_VALUE;
        java.util.Iterator<Map.Entry<String, Chat>> it = chats.entrySet().iterator();
        while (it.hasNext()) {
            Chat chat = it.next().getValue();
            // Messages are sorted, so only a prefix can have expired.
            int expired = 0;
            while (expired < chat.messages.size() && !AutoClear.live(chat.messages.get(expired).time, now, retention)) expired++;
            if (expired > 0) { chat.messages.subList(0, expired).clear(); revision++; }
            if (chat.messages.isEmpty()) it.remove();
            else oldestTime = Math.min(oldestTime, chat.messages.get(0).time);
        }
    }
}
