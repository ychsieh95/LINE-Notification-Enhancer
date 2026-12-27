package cc.holey.linenotificationenhancer;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.util.*;

/** Versioned, bounded backup format. This is not encryption. */
final class ConversationBackup {
    static final int MAX_BYTES = 8 * 1024 * 1024, MAX_CONVERSATIONS = 2000;
    /** Per-conversation import ceiling; MAX_BYTES bounds the total, so unlimited histories stay importable. */
    static final int MAX_MESSAGES_PER_CONVERSATION = 100_000;
    static final int APP_SETTINGS = 1, CONVERSATION_SETTINGS = 2, MESSAGES = 4, ALL = 7;
    private static final int MAGIC = 0x4c4e4542, VERSION = 21;
    /** The highest sort order of Conversations: latest, oldest, name ascending, and name descending. */
    static final int MAX_CONVERSATION_SORT = 3;
    static final class Data {
        int sections = ALL;
        // Retain field availability across section selection, including conversation-only imports.
        int sourceVersion = VERSION;
        boolean hasActionSwitches() { return sourceVersion >= 7; }
        boolean hasAppIcon() { return sourceVersion >= 8; }
        boolean hasPins() { return sourceVersion >= 17; }
        boolean hasPremute() { return sourceVersion >= 18; }
        boolean hasHidden() { return sourceVersion >= 19; }
        String language = "system";
        String theme = "system";
        String color = "green";
        String notificationLayout = "native";
        String customLayoutStyle = "big_text";
        String appIconColor = "green";
        int appIcon = 1;
        long previewAutoClearMs = AutoClear.NEVER;
        long notificationAutoClearMs = AutoClear.NEVER;
        boolean hasAutoClear = true;
        boolean localPreviewStorage, hasPreviewStorage = true;
        int duplicateMessageWindowMs = MessageBuffer.DEFAULT_DUPLICATE_WINDOW_MS;
        boolean hasDuplicateMessageWindow = true;
        int messageLimit = MessageBuffer.DEFAULT_MESSAGE_LIMIT;
        boolean hasMessageLimit = true;
        String dateTimeFormat = TimestampStyles.DEFAULT;
        String modeIconStyle = ModeIconStyles.DEFAULT;
        String modeIconPosition = ModeIconPositions.DEFAULT;
        boolean hasModeIconStyle = true;
        String modeMenuMotion = ModeMenuMotions.DEFAULT;
        boolean hasModeMenuMotion = true;
        String actionOrder = NotificationActions.DEFAULT;
        boolean hasActionOrder = true;
        String swipeRight = RowGestures.SWIPE_RIGHT_DEFAULT, swipeLeft = RowGestures.SWIPE_LEFT_DEFAULT;
        String longPress = RowGestures.LONG_PRESS_DEFAULT;
        boolean shortButtons, deleteUndo = RowGestures.DELETE_UNDO_DEFAULT;
        boolean hasRowGestures = true;
        boolean callPopups, callFullScreen = true;
        String callButtonOrder = CallRules.DEFAULT_ORDER;
        boolean stickerImages;
        int conversationSort;
        boolean oldestMessageFirst = true;
        boolean allowScreenshots = true, screenshotHint = true;
        /** Whether the backup has the call, sticker image, sort, and screenshot settings above. */
        boolean hasCallStickerSortScreenshot = true;
        /** How the call screen's buttons work; since v21. */
        String callGesture = CallRules.DEFAULT_GESTURE;
        boolean hasCallGesture = true;
        boolean process = true, replace, configureAction = true, openLineAction = true;
        final List<Entry> entries = new ArrayList<>();
    }
    static final class Entry {
        final MessageBuffer.Chat chat;
        boolean configured, enabled = true, pinned, hidden;
        int mode;
        /** The mode a swipe-muted conversation returns to when unmuted, or -1 when there is none. */
        int premute = -1;
        long muteUntil;
        Entry(MessageBuffer.Chat chat) { this.chat = chat; }
    }
    static byte[] encode(Data data) throws IOException {
        if (data.entries.size() > MAX_CONVERSATIONS) throw new IOException("Too many conversations");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(MAGIC); out.writeInt(VERSION); out.writeInt(data.sections);
        writeText(out, data.language, 32); out.writeBoolean(data.process); out.writeBoolean(data.replace);
        out.writeInt(data.entries.size());
        for (Entry entry : data.entries) {
            MessageBuffer.Chat chat = entry.chat;
            writeText(out, chat.id, 128); writeText(out, chat.title, 16384); out.writeBoolean(chat.group);
            out.writeBoolean(entry.configured); out.writeBoolean(entry.enabled); out.writeInt(entry.mode); out.writeLong(entry.muteUntil);
            if (chat.messages.size() > MAX_MESSAGES_PER_CONVERSATION) throw new IOException("Too many messages");
            out.writeInt(chat.messages.size());
            for (MessageBuffer.Message message : chat.messages) {
                writeText(out, message.sender, 16384); writeText(out, message.text, 1024 * 1024); out.writeLong(message.time);
                if (bytes.size() > MAX_BYTES) throw new IOException("Backup too large");
            }
        }
        writeText(out, data.theme == null ? "system" : data.theme, 32);
        writeText(out, data.color == null ? "green" : data.color, 32);
        writeText(out, data.notificationLayout == null ? "native" : data.notificationLayout, 32);
        writeText(out, data.customLayoutStyle == null ? "big_text" : data.customLayoutStyle, 32);
        out.writeBoolean(data.configureAction); out.writeBoolean(data.openLineAction);
        out.writeInt(data.appIcon); writeText(out, data.appIconColor == null ? "green" : data.appIconColor, 32);
        out.writeLong(data.previewAutoClearMs); out.writeLong(data.notificationAutoClearMs);
        out.writeBoolean(data.localPreviewStorage);
        out.writeInt(data.duplicateMessageWindowMs);
        if (MessageBuffer.validMessageLimit(data.messageLimit) != data.messageLimit) throw new IOException("Invalid message limit");
        out.writeInt(data.messageLimit);
        if (!TimestampStyles.valid(data.dateTimeFormat)) throw new IOException("Invalid date and time format");
        writeText(out, data.dateTimeFormat, 32);
        if (!ModeIconStyles.valid(data.modeIconStyle)) throw new IOException("Invalid notification mode icon style");
        writeText(out, data.modeIconStyle, 32);
        if (!ModeIconPositions.valid(data.modeIconPosition)) throw new IOException("Invalid notification mode icon position");
        writeText(out, data.modeIconPosition, 32);
        if (!ModeMenuMotions.valid(data.modeMenuMotion)) throw new IOException("Invalid notification mode menu card motion");
        writeText(out, data.modeMenuMotion, 32);
        if (!NotificationActions.valid(data.actionOrder)) throw new IOException("Invalid notification button order");
        writeText(out, data.actionOrder, 64);
        for (Entry entry : data.entries) out.writeBoolean(entry.pinned);
        checkRowGestures(data);
        writeText(out, data.swipeRight, 32); writeText(out, data.swipeLeft, 32); writeText(out, data.longPress, 32);
        out.writeBoolean(data.shortButtons); out.writeBoolean(data.deleteUndo);
        for (Entry entry : data.entries) {
            if (entry.premute < -1 || entry.premute > 1) throw new IOException("Invalid remembered notification mode");
            out.writeByte(entry.premute);
        }
        for (Entry entry : data.entries) out.writeBoolean(entry.hidden);
        out.writeBoolean(data.callPopups); out.writeBoolean(data.callFullScreen); writeText(out, data.callButtonOrder, 8);
        out.writeBoolean(data.stickerImages);
        out.writeInt(data.conversationSort); out.writeBoolean(data.oldestMessageFirst);
        out.writeBoolean(data.allowScreenshots); out.writeBoolean(data.screenshotHint);
        writeText(out, data.callGesture, 8);
        out.flush();
        if (bytes.size() > MAX_BYTES) throw new IOException("Backup too large");
        byte[] result = bytes.toByteArray();
        decode(result); // Never export a file the importer cannot validate.
        return result;
    }
    static Data decode(byte[] bytes) throws IOException {
        if (bytes.length > MAX_BYTES) throw new IOException("Backup too large");
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        if (in.readInt() != MAGIC) throw new IOException("Unsupported backup");
        int version = in.readInt();
        if ((version < 1 || version > VERSION)) throw new IOException("Unsupported backup");
        Data data = new Data();
        data.sourceVersion = version;
        data.sections = version == 1 ? ALL : in.readInt();
        if (data.sections < 1 || (data.sections & ~ALL) != 0) throw new IOException("Invalid backup sections");
        data.language = readText(in, 32);
        if (!data.language.equals("system") && !data.language.equals("en-US") && !data.language.equals("zh-TW")) throw new IOException("Invalid language");
        data.process = readBoolean(in); data.replace = readBoolean(in);
        int count = readCount(in, MAX_CONVERSATIONS);
        Set<String> ids = new HashSet<>();
        int totalMessages = 0;
        for (int i = 0; i < count; i++) {
            String id = readText(in, 128), title = readText(in, 16384);
            if (!id.matches("[a-f0-9]{64}") || !ids.add(id) || title.isEmpty()) throw new IOException("Invalid conversation");
            Entry entry = new Entry(new MessageBuffer.Chat(id, title, readBoolean(in)));
            entry.configured = readBoolean(in); entry.enabled = readBoolean(in);
            entry.mode = in.readInt(); entry.muteUntil = in.readLong();
            if (entry.mode < 0 || entry.mode > 2 || entry.muteUntil < 0) throw new IOException("Invalid conversation settings");
            int messages = readCount(in, MAX_MESSAGES_PER_CONVERSATION);
            totalMessages += messages;
            if (totalMessages > MAX_MESSAGES_PER_CONVERSATION) throw new IOException("Too many messages");
            for (int j = 0; j < messages; j++) {
                String sender = readText(in, 16384), body = readText(in, 1024 * 1024);
                long time = in.readLong();
                if (body.isEmpty() || time < 0) throw new IOException("Invalid message");
                entry.chat.messages.add(new MessageBuffer.Message(sender, body, time));
            }
            data.entries.add(entry);
        }
        data.theme = version >= 3 ? readText(in, 32) : null;
        if (data.theme != null && !data.theme.equals("system") && !data.theme.equals("white") && !data.theme.equals("dark"))
            throw new IOException("Invalid theme");
        data.color = version >= 4 ? readText(in, 32) : null;
        if (data.color != null && !data.color.equals("blue") && !data.color.equals("green")
                && !data.color.equals("yellow") && !data.color.equals("gray")) throw new IOException("Invalid color");
        data.notificationLayout = version >= 5 ? readText(in, 32) : null;
        if (data.notificationLayout != null && !data.notificationLayout.equals("native")
                && !data.notificationLayout.equals("aligned"))
            throw new IOException("Invalid notification layout");
        data.customLayoutStyle = version >= 6 ? readText(in, 32) : null;
        if (data.customLayoutStyle != null && !data.customLayoutStyle.equals("big_text")
                && !data.customLayoutStyle.equals("inbox")
                && !data.customLayoutStyle.equals("remote_views"))
            throw new IOException("Invalid custom layout style");
        data.configureAction = !data.hasActionSwitches() || readBoolean(in);
        data.openLineAction = !data.hasActionSwitches() || readBoolean(in);
        int storedIcon = data.hasAppIcon() ? in.readInt() : 4;
        data.appIcon = version >= 9 ? storedIcon : migrateOldIcon(storedIcon);
        data.appIconColor = data.hasAppIcon() ? readText(in, 32) : "green";
        if (data.appIcon < 1 || data.appIcon > 11) throw new IOException("Invalid app icon");
        if (!data.appIconColor.equals("green") && !data.appIconColor.equals("blue")
                && !data.appIconColor.equals("yellow") && !data.appIconColor.equals("orange")
                && !data.appIconColor.equals("brown") && !data.appIconColor.equals("gray")
                && !data.appIconColor.equals("black") && !data.appIconColor.equals("white"))
            throw new IOException("Invalid app icon color");
        data.hasAutoClear = version >= 10;
        if (data.hasAutoClear) {
            data.previewAutoClearMs = in.readLong(); data.notificationAutoClearMs = in.readLong();
        }
        if (data.hasAutoClear && (!AutoClear.valid(data.previewAutoClearMs)
                || !AutoClear.valid(data.notificationAutoClearMs))) throw new IOException("Invalid auto-clear time");
        data.hasPreviewStorage = version >= 11;
        if (data.hasPreviewStorage) data.localPreviewStorage = readBoolean(in);
        data.hasDuplicateMessageWindow = version >= 12;
        if (data.hasDuplicateMessageWindow) data.duplicateMessageWindowMs = in.readInt();
        if (data.hasDuplicateMessageWindow
                && MessageBuffer.validDuplicateWindow(data.duplicateMessageWindowMs) != data.duplicateMessageWindowMs)
            throw new IOException("Invalid duplicate-message window");
        data.hasMessageLimit = version >= 13;
        if (data.hasMessageLimit) data.messageLimit = in.readInt();
        if (data.hasMessageLimit && MessageBuffer.validMessageLimit(data.messageLimit) != data.messageLimit)
            throw new IOException("Invalid message limit");
        if (data.hasMessageLimit) data.dateTimeFormat = readText(in, 32);
        if (!TimestampStyles.valid(data.dateTimeFormat)) throw new IOException("Invalid date and time format");
        data.hasModeIconStyle = version >= 14;
        if (data.hasModeIconStyle) data.modeIconStyle = readText(in, 32);
        if (!ModeIconStyles.valid(data.modeIconStyle)) throw new IOException("Invalid notification mode icon style");
        if (data.hasModeIconStyle) data.modeIconPosition = readText(in, 32);
        if (!ModeIconPositions.valid(data.modeIconPosition)) throw new IOException("Invalid notification mode icon position");
        data.hasModeMenuMotion = version >= 15;
        if (data.hasModeMenuMotion) data.modeMenuMotion = readText(in, 32);
        if (!ModeMenuMotions.valid(data.modeMenuMotion)) throw new IOException("Invalid notification mode menu card motion");
        data.hasActionOrder = version >= 16;
        if (data.hasActionOrder) data.actionOrder = readText(in, 64);
        if (!NotificationActions.valid(data.actionOrder)) throw new IOException("Invalid notification button order");
        if (data.hasPins()) for (Entry entry : data.entries) entry.pinned = readBoolean(in);
        data.hasRowGestures = version >= 18;
        if (data.hasRowGestures) {
            data.swipeRight = readText(in, 32); data.swipeLeft = readText(in, 32); data.longPress = readText(in, 32);
            data.shortButtons = readBoolean(in); data.deleteUndo = readBoolean(in);
            for (Entry entry : data.entries) {
                int premute = in.readByte();
                if (premute < -1 || premute > 1) throw new IOException("Invalid remembered notification mode");
                entry.premute = premute;
            }
        }
        checkRowGestures(data);
        if (data.hasHidden()) for (Entry entry : data.entries) entry.hidden = readBoolean(in);
        data.hasCallStickerSortScreenshot = version >= 20;
        if (data.hasCallStickerSortScreenshot) {
            data.callPopups = readBoolean(in); data.callFullScreen = readBoolean(in); data.callButtonOrder = readText(in, 8);
            if (!CallRules.validOrder(data.callButtonOrder).equals(data.callButtonOrder)) throw new IOException("Invalid call button order");
            data.stickerImages = readBoolean(in);
            data.conversationSort = in.readInt();
            if (data.conversationSort < 0 || data.conversationSort > MAX_CONVERSATION_SORT) throw new IOException("Invalid conversation sort order");
            data.oldestMessageFirst = readBoolean(in);
            data.allowScreenshots = readBoolean(in); data.screenshotHint = readBoolean(in);
        }
        data.hasCallGesture = version >= 21;
        if (data.hasCallGesture) {
            data.callGesture = readText(in, 8);
            if (!CallRules.validGesture(data.callGesture).equals(data.callGesture)) throw new IOException("Invalid call button gesture");
        }
        if (in.read() != -1) throw new IOException("Unexpected backup content");
        return data;
    }
    private static void checkRowGestures(Data data) throws IOException {
        if (!RowGestures.validSwipe(data.swipeRight) || !RowGestures.validSwipe(data.swipeLeft)
                || !RowGestures.validLongPress(data.longPress)) throw new IOException("Invalid swipe or long press action");
    }
    private static int migrateOldIcon(int oldIcon) {
        return oldIcon == 4 ? 1 : oldIcon >= 1 && oldIcon <= 3 ? oldIcon + 1 : 5;
    }
    static void mergeMessages(Data data, MessageBuffer buffer, long now, long retention) {
        if ((data.sections & MESSAGES) == 0) return;
        for (Entry entry : data.entries)
            for (MessageBuffer.Message message : entry.chat.messages)
                buffer.add(entry.chat.id, entry.chat.title, entry.chat.group,
                    new MessageBuffer.Message(message.sender, message.text, Math.min(message.time, now)), now, retention);
    }
    /** Copy only selected sections; never retain unselected private message text. */
    static Data select(Data source, int requested) {
        Data selected = new Data(); selected.sections = source.sections & requested & ALL;
        selected.sourceVersion = source.sourceVersion;
        if ((selected.sections & APP_SETTINGS) != 0) {
            selected.language = source.language; selected.theme = source.theme; selected.color = source.color;
            selected.notificationLayout = source.notificationLayout;
            selected.customLayoutStyle = source.customLayoutStyle;
            selected.process = source.process; selected.replace = source.replace;
            selected.configureAction = source.configureAction; selected.openLineAction = source.openLineAction;
            selected.appIcon = source.appIcon; selected.appIconColor = source.appIconColor;
            selected.previewAutoClearMs = source.previewAutoClearMs;
            selected.notificationAutoClearMs = source.notificationAutoClearMs;
            selected.localPreviewStorage = source.localPreviewStorage;
            selected.hasPreviewStorage = source.hasPreviewStorage;
            selected.duplicateMessageWindowMs = source.duplicateMessageWindowMs;
            selected.hasDuplicateMessageWindow = source.hasDuplicateMessageWindow;
            selected.messageLimit = source.messageLimit;
            selected.hasMessageLimit = source.hasMessageLimit;
            selected.dateTimeFormat = source.dateTimeFormat;
            selected.modeIconStyle = source.modeIconStyle;
            selected.modeIconPosition = source.modeIconPosition;
            selected.hasModeIconStyle = source.hasModeIconStyle;
            selected.modeMenuMotion = source.modeMenuMotion;
            selected.hasModeMenuMotion = source.hasModeMenuMotion;
            selected.actionOrder = source.actionOrder;
            selected.hasActionOrder = source.hasActionOrder;
            selected.swipeRight = source.swipeRight; selected.swipeLeft = source.swipeLeft;
            selected.longPress = source.longPress; selected.hasRowGestures = source.hasRowGestures;
            selected.shortButtons = source.shortButtons; selected.deleteUndo = source.deleteUndo;
            selected.hasAutoClear = source.hasAutoClear;
            selected.callPopups = source.callPopups; selected.callFullScreen = source.callFullScreen;
            selected.callButtonOrder = source.callButtonOrder; selected.stickerImages = source.stickerImages;
            selected.conversationSort = source.conversationSort; selected.oldestMessageFirst = source.oldestMessageFirst;
            selected.allowScreenshots = source.allowScreenshots; selected.screenshotHint = source.screenshotHint;
            selected.hasCallStickerSortScreenshot = source.hasCallStickerSortScreenshot;
            selected.callGesture = source.callGesture; selected.hasCallGesture = source.hasCallGesture;
        }
        if ((selected.sections & (CONVERSATION_SETTINGS | MESSAGES)) != 0) for (Entry original : source.entries) {
            MessageBuffer.Chat chat = original.chat;
            Entry entry = new Entry(new MessageBuffer.Chat(chat.id, chat.title, chat.group));
            if ((selected.sections & CONVERSATION_SETTINGS) != 0) {
                entry.configured = original.configured; entry.enabled = original.enabled;
                entry.mode = original.mode; entry.muteUntil = original.muteUntil; entry.pinned = original.pinned;
                entry.hidden = original.hidden;
                entry.premute = original.premute;
            }
            if ((selected.sections & MESSAGES) != 0) entry.chat.messages.addAll(chat.messages);
            if ((selected.sections & CONVERSATION_SETTINGS) != 0 || !entry.chat.messages.isEmpty()) selected.entries.add(entry);
        }
        return selected;
    }
    private static boolean readBoolean(DataInputStream in) throws IOException {
        int value = in.readUnsignedByte();
        if (value > 1) throw new IOException("Invalid boolean");
        return value == 1;
    }
    private static int readCount(DataInputStream in, int max) throws IOException {
        int count = in.readInt();
        if (count < 0 || count > max) throw new IOException("Invalid length");
        return count;
    }
    private static void writeText(DataOutputStream out, String text, int max) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > max) throw new IOException("Text too long");
        out.writeInt(bytes.length); out.write(bytes);
    }
    private static String readText(DataInputStream in, int max) throws IOException {
        int length = readCount(in, max);
        if (length > in.available()) throw new EOFException();
        byte[] bytes = new byte[length]; in.readFully(bytes);
        return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
    }
}
