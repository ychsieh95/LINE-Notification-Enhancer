package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.util.AtomicFile;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Private-device persistence for the bounded preview buffer; on by default, with Memory only as the alternative. */
final class PreviewStorage {
    static final String KEY = "preview_storage_local";
    private static final String FILE = "message-previews";
    /** Version 2 adds each message's sticker image address; version 1 files still load. */
    private static final int MAGIC = 0x4c4e5056, VERSION = 2;
    private static boolean loaded;
    /** The buffer revision the file holds, or -1 before the first save. */
    private static long savedRevision = -1;

    static synchronized void load(Context context, MessageBuffer buffer, long now, long retention) {
        if (loaded) return;
        loaded = true;
        if (!local(context)) return;
        AtomicFile file = file(context);
        try (DataInputStream input = new DataInputStream(new BufferedInputStream(file.openRead()))) {
            if (input.readInt() != MAGIC) throw new IOException("Unsupported preview file");
            int version = input.readInt();
            if (version != 1 && version != VERSION) throw new IOException("Unsupported preview file");
            int chats = input.readInt();
            if (chats < 0 || chats > MessageBuffer.MAX_CHATS) throw new IOException("Invalid preview count");
            for (int i = 0; i < chats; i++) {
                String id = readText(input, 128), title = readText(input, 16384);
                boolean group = input.readBoolean();
                int messages = input.readInt();
                if (id.isEmpty() || title.isEmpty() || messages < 0)
                    throw new IOException("Invalid preview");
                for (int j = 0; j < messages; j++) {
                    String sender = readText(input, 16384), text = readText(input, 1024 * 1024);
                    long time = input.readLong();
                    String sticker = version >= 2 ? StickerUrls.valid(readText(input, StickerUrls.MAX_LENGTH)) : null;
                    if (text.isEmpty() || time < 0) throw new IOException("Invalid message");
                    buffer.add(id, title, group, new MessageBuffer.Message(sender, text, time, sticker), now, retention);
                }
            }
            if (input.read() != -1) throw new IOException("Unexpected preview content");
        } catch (IOException invalid) {
            file.delete();
            buffer.clear();
        }
        save(context, buffer, now, retention);
    }

    /** Removes expired previews and saves the rest, unless the file already holds the same content. */
    static synchronized void save(Context context, MessageBuffer buffer, long now, long retention) {
        if (!local(context)) return;
        List<MessageBuffer.Chat> chats;
        long revision;
        AtomicFile file = file(context);
        synchronized (buffer) {
            buffer.prune(now, retention);
            revision = buffer.revision();
            if (revision == savedRevision && file.getBaseFile().exists()) return;
            chats = buffer.snapshot(now, retention);
        }
        FileOutputStream stream = null;
        try {
            stream = file.startWrite();
            DataOutputStream output = new DataOutputStream(new BufferedOutputStream(stream));
            output.writeInt(MAGIC); output.writeInt(VERSION); output.writeInt(chats.size());
            for (MessageBuffer.Chat chat : chats) {
                writeText(output, chat.id, 128); writeText(output, chat.title, 16384); output.writeBoolean(chat.group);
                output.writeInt(chat.messages.size());
                for (MessageBuffer.Message message : chat.messages) {
                    writeText(output, message.sender, 16384); writeText(output, message.text, 1024 * 1024);
                    output.writeLong(message.time);
                    writeText(output, message.sticker == null ? "" : message.sticker, StickerUrls.MAX_LENGTH);
                }
            }
            output.flush(); file.finishWrite(stream); savedRevision = revision;
        } catch (IOException failure) {
            if (stream != null) file.failWrite(stream);
        }
    }

    static synchronized void settingChanged(Context context, MessageBuffer buffer, long now, long retention) {
        loaded = true;
        if (local(context)) save(context, buffer, now, retention); else file(context).delete();
    }

    static boolean local(Context context) { return AppState.prefs(context).getBoolean(KEY, true); }
    static void delete(Context context) { file(context).delete(); }
    private static AtomicFile file(Context context) { return new AtomicFile(new java.io.File(context.getFilesDir(), FILE)); }
    private static void writeText(DataOutputStream output, String value, int max) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > max) throw new IOException("Preview text too long");
        output.writeInt(bytes.length); output.write(bytes);
    }
    private static String readText(DataInputStream input, int max) throws IOException {
        int length = input.readInt();
        if (length < 0 || length > max) throw new IOException("Invalid preview text");
        byte[] bytes = new byte[length]; input.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
