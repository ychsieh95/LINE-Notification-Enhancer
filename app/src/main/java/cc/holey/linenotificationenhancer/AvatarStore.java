package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Conversation pictures from LINE's notifications, kept the way message previews are: always in memory,
 * and also in the app's private storage while Storage &amp; privacy → Preview storage is On device. A
 * one-to-one chat keeps its picture under the conversation's identifier; a group keeps each member's
 * picture under {@link #sender}. A picture stays only while its conversation is listed, and goes with
 * removed previews or conversations. Pictures are never included in backups or Android cloud backup.
 */
final class AvatarStore {
    private AvatarStore() { }
    private static final String DIRECTORY = "conversation-pictures";
    /** Large enough for the 52dp list avatar and the notification's large icon on dense screens. */
    private static final int SIZE = 192;
    /** Room for each listed conversation's picture and several members' pictures per group. */
    private static final int MEMORY_LIMIT = MessageBuffer.MAX_CHATS * 8;
    /** Separates a conversation's identifier from a member's name in {@link #sender} keys. */
    private static final char SEPARATOR = '\u0000';
    private static final LinkedHashMap<String, Bitmap> MEMORY = new LinkedHashMap<>();
    private static final Set<String> MISSING = new HashSet<>();
    private static Set<String> retained;
    // Keep PNG encoding off the notification thread. Reads and removals share the file lock
    // with writes, but in-memory lookups never wait for compression or a disk flush.
    private static final Object FILES = new Object();
    // Package-visible so device tests can pause and drain the queue deterministically.
    static final ExecutorService WRITER = Executors.newSingleThreadExecutor();
    private static final Set<String> pending = new HashSet<>();
    // Failed writes must be retried even if an older file still exists.
    private static final Set<Bitmap> unsaved = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /** The key of a group member's picture, kept with and removed with conversation {@code id}. */
    static String sender(String id, String name) { return id + SEPARATOR + name; }

    /** Keeps the picture LINE supplied for {@code id}, replacing any earlier one. */
    static void remember(Context context, String id, Icon icon) {
        if (icon == null || id == null) return;
        Bitmap bitmap = render(context, icon);
        if (bitmap == null) return;
        boolean local = PreviewStorage.local(context);
        synchronized (AvatarStore.class) {
            Bitmap previous = MEMORY.remove(id);
            if (previous != null && previous.sameAs(bitmap) && (!local
                    || pending.contains(id) || !unsaved.contains(previous) && stored(context, id))) {
                MEMORY.put(id, previous);
                return;
            }
            retained = null;
            MEMORY.put(id, bitmap); MISSING.remove(id);
            while (MEMORY.size() > MEMORY_LIMIT) MEMORY.remove(MEMORY.keySet().iterator().next());
            if (!local || !pending.add(id)) return;
        }
        Context app = context.getApplicationContext();
        WRITER.execute(() -> {
            synchronized (FILES) {
                Bitmap current;
                synchronized (AvatarStore.class) {
                    pending.remove(id);
                    current = MEMORY.get(id);
                }
                // A newer picture supersedes queued work. Never recreate a deleted picture
                // or save one after switching to memory-only storage.
                if (current != null && PreviewStorage.local(app)) write(app, id, current);
            }
        });
    }

    /** The picture for {@code id}, or null when LINE has not supplied one that is still kept. */
    static Icon icon(Context context, String id) {
        Bitmap bitmap = bitmap(context, id);
        return bitmap == null ? null : Icon.createWithBitmap(bitmap);
    }

    static Bitmap bitmap(Context context, String id) {
        if (id == null) return null;
        synchronized (AvatarStore.class) {
            Bitmap kept = MEMORY.get(id);
            if (kept != null || MISSING.contains(id) || ScreenshotDemo.active() || !PreviewStorage.local(context)) return kept;
        }
        Bitmap loaded;
        synchronized (FILES) { loaded = read(context, id); }
        synchronized (AvatarStore.class) {
            if (loaded == null) MISSING.add(id);
            else if (!MEMORY.containsKey(id)) {
                MEMORY.put(id, loaded);
                while (MEMORY.size() > MEMORY_LIMIT) MEMORY.remove(MEMORY.keySet().iterator().next());
            }
            return MEMORY.get(id);
        }
    }

    /** Removes one picture, a conversation's or a member's, leaving any others. */
    static void forgetPicture(Context context, String key) {
        synchronized (AvatarStore.class) {
            MEMORY.remove(key);
            if (!MISSING.add(key)) return;
        }
        synchronized (FILES) {
            File stored = file(context, key);
            if (!stored.delete() && stored.exists()) synchronized (AvatarStore.class) { MISSING.remove(key); }
        }
    }

    /** Removes one conversation's picture, and its members' pictures, from memory and storage. */
    static void forget(Context context, String id) {
        String members = id + SEPARATOR;
        synchronized (AvatarStore.class) {
            MEMORY.keySet().removeIf(key -> key.equals(id) || key.startsWith(members));
            MISSING.removeIf(key -> key.equals(id) || key.startsWith(members));
        }
        synchronized (FILES) {
            File[] files = directory(context).listFiles();
            String own = name(id), prefix = AppState.hash(id) + "-";
            if (files != null) for (File stored : files)
                if (stored.getName().equals(own) || stored.getName().startsWith(prefix)) stored.delete();
        }
    }

    /** Removes every picture from memory and storage. */
    static void clear(Context context) {
        dropMemory();
        synchronized (FILES) { deleteDirectory(context); }
    }

    /** Keeps only the pictures of {@code ids}, in memory and in storage. */
    static void retain(Context context, Collection<String> ids) {
        synchronized (AvatarStore.class) {
            if (retained != null && retained.equals(ids)) return;
            retained = new HashSet<>(ids);
            MEMORY.keySet().removeIf(key -> !ids.contains(conversation(key)));
            MISSING.clear();
        }
        Set<String> names = new HashSet<>();
        for (String id : ids) names.add(name(id));
        synchronized (FILES) {
            File[] files = directory(context).listFiles();
            if (files != null) for (File stored : files) {
                // A member's picture is named after its conversation, then a dash.
                String file = stored.getName(), owner = file.contains("-") ? file.substring(0, file.indexOf('-')) + ".png" : file;
                if (!names.contains(owner) && !stored.delete()) synchronized (AvatarStore.class) { retained = null; }
            }
        }
    }

    /** Drops the in-memory copies only, as a process restart does. Used by the device tests. */
    static synchronized void dropMemory() { MEMORY.clear(); MISSING.clear(); retained = null; }

    /** Whether a stored copy of {@code id}'s picture exists. Used by the device tests. */
    static boolean stored(Context context, String id) { return file(context, id).isFile(); }

    /** Follows a Preview storage change: save the pictures in memory, or delete the stored copies. */
    static void settingChanged(Context context) {
        synchronized (AvatarStore.class) { retained = null; }
        synchronized (FILES) {
            if (!PreviewStorage.local(context)) { deleteDirectory(context); return; }
            LinkedHashMap<String, Bitmap> current;
            synchronized (AvatarStore.class) { current = new LinkedHashMap<>(MEMORY); MISSING.clear(); }
            for (java.util.Map.Entry<String, Bitmap> entry : current.entrySet()) write(context, entry.getKey(), entry.getValue());
        }
    }

    /** Draws LINE's picture into a square bitmap owned by this app, so it outlives LINE's notification. */
    private static Bitmap render(Context context, Icon icon) {
        Drawable drawable;
        try { drawable = icon.loadDrawable(context); } catch (RuntimeException unavailable) { return null; }
        if (drawable == null) return null;
        int width = drawable.getIntrinsicWidth(), height = drawable.getIntrinsicHeight();
        int size = width > 0 && height > 0 ? Math.min(SIZE, Math.max(width, height)) : SIZE;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        if (width > 0 && height > 0) {
            // Center-crop to a square, matching how the avatar is shown.
            float scale = Math.max(size / (float) width, size / (float) height);
            int w = Math.round(width * scale), h = Math.round(height * scale);
            int left = (size - w) / 2, top = (size - h) / 2;
            drawable.setBounds(left, top, left + w, top + h);
        } else drawable.setBounds(0, 0, size, size);
        drawable.draw(canvas);
        return bitmap;
    }

    private static void write(Context context, String id, Bitmap bitmap) {
        File folder = directory(context);
        if (!folder.isDirectory() && !folder.mkdirs()) {
            synchronized (AvatarStore.class) { unsaved.add(bitmap); }
            return;
        }
        AtomicFile file = new AtomicFile(file(context, id));
        FileOutputStream stream = null;
        try {
            stream = file.startWrite();
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw new IOException("Cannot encode picture");
            file.finishWrite(stream);
            synchronized (AvatarStore.class) { unsaved.remove(bitmap); }
        } catch (IOException failure) {
            if (stream != null) file.failWrite(stream);
            synchronized (AvatarStore.class) { unsaved.add(bitmap); }
        }
    }

    private static Bitmap read(Context context, String id) {
        File stored = file(context, id);
        if (!stored.isFile()) return null;
        try (FileInputStream input = new AtomicFile(stored).openRead()) {
            Bitmap bitmap = BitmapFactory.decodeStream(input);
            if (bitmap == null) stored.delete();
            return bitmap;
        } catch (IOException | RuntimeException unreadable) {
            stored.delete();
            return null;
        }
    }

    private static void deleteDirectory(Context context) {
        File[] files = directory(context).listFiles();
        if (files != null) for (File stored : files) stored.delete();
        directory(context).delete();
    }

    private static File directory(Context context) { return new File(context.getApplicationContext().getFilesDir(), DIRECTORY); }
    /** The conversation a picture key belongs to. */
    private static String conversation(String key) {
        int separator = key.indexOf(SEPARATOR);
        return separator < 0 ? key : key.substring(0, separator);
    }
    /**
     * Files are named by a hash, so a conversation's identifier or a member's name is never written as a
     * file name. A member's picture starts with its conversation's hash, so it is removed with it.
     */
    private static String name(String id) {
        String owner = conversation(id);
        return owner.equals(id) ? AppState.hash(id) + ".png" : AppState.hash(owner) + "-" + AppState.hash(id) + ".png";
    }
    private static File file(Context context, String id) { return new File(directory(context), name(id)); }
}
