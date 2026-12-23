package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Optional sticker images. When the setting is on, the app downloads a sticker's public image from
 * LINE's sticker server and keeps a small private cache. Nothing else is sent over the network.
 */
final class StickerImages {
    static final String KEY = "sticker_images";
    static final String MIME = "image/png";
    private static final String DIRECTORY = "stickers";
    private static final int MAX_BYTES = 1024 * 1024, MAX_SIDE = 1024, MAX_FILES = 200, TIMEOUT_MS = 10_000;
    private static final ExecutorService DOWNLOADS = Executors.newSingleThreadExecutor();
    private static final PendingDownloads PENDING = new PendingDownloads();
    private StickerImages() { }

    static boolean enabled(Context context) { return AppState.prefs(context).getBoolean(KEY, false); }

    /** Turns the setting on or off; turning it off deletes every cached image. */
    static void set(Context context, boolean on) {
        AppState.prefs(context).edit().putBoolean(KEY, on).apply();
        if (!on) clear(context);
    }

    static void clear(Context context) {
        File[] files = directory(context).listFiles();
        if (files != null) for (File file : files) file.delete();
    }

    /** The cached image for a sticker address, or null when it has not been downloaded. */
    static File cached(Context context, String url) {
        if (url == null) return null;
        File file = new File(directory(context), name(url));
        return file.isFile() ? file : null;
    }

    /** The cached image for a message while the setting is on, or null so the message shows its text. */
    static File shown(Context context, MessageBuffer.Message message) {
        return message.sticker != null && enabled(context) ? cached(context, message.sticker) : null;
    }

    /** Decodes a cached image no larger than {@code side} pixels on its longer edge, or null. */
    static Bitmap bitmap(File file, int side) {
        if (file == null) return null;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getPath(), options);
        options.inSampleSize = 1;
        while (Math.max(options.outWidth, options.outHeight) / (options.inSampleSize * 2) >= side) options.inSampleSize *= 2;
        options.inJustDecodeBounds = false;
        Bitmap decoded = BitmapFactory.decodeFile(file.getPath(), options);
        if (decoded == null || Math.max(decoded.getWidth(), decoded.getHeight()) <= side) return decoded;
        float scale = side / (float) Math.max(decoded.getWidth(), decoded.getHeight());
        return Bitmap.createScaledBitmap(decoded, Math.max(1, Math.round(decoded.getWidth() * scale)),
            Math.max(1, Math.round(decoded.getHeight() * scale)), true);
    }

    /** A read-only content address that Android's notification UI can be granted. */
    static Uri uri(Context context, File file) {
        return new Uri.Builder().scheme("content").authority(StickerProvider.authority(context))
            .appendPath(file.getName()).build();
    }

    /**
     * Downloads the sticker in the background unless it is cached, already downloading, or the setting
     * is off. {@code done} runs on the download thread only after a new image is saved, also when another
     * {@code owner}, such as a conversation, already started the same download.
     */
    static void fetch(Context context, String url, Object owner, Runnable done) {
        Context app = context.getApplicationContext();
        if (!enabled(app) || StickerUrls.valid(url) == null || cached(app, url) != null) return;
        if (!PENDING.add(url, owner, done)) return;
        DOWNLOADS.execute(() -> {
            boolean saved = false;
            try {
                saved = enabled(app) && save(app, url, download(url));
            } catch (IOException | RuntimeException ignored) {
                // The text fallback stays visible; a later message with this sticker tries again.
            } finally {
                List<Runnable> waiting = PENDING.finish(url);
                if (saved && enabled(app)) waiting.forEach(Runnable::run);
            }
        });
    }

    private static byte[] download(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        try {
            connection.setConnectTimeout(TIMEOUT_MS); connection.setReadTimeout(TIMEOUT_MS);
            connection.setInstanceFollowRedirects(false); connection.setUseCaches(false);
            connection.setRequestProperty("Accept", "image/*");
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) throw new IOException("HTTP status");
            String type = connection.getContentType();
            if (type != null && !type.startsWith("image/")) throw new IOException("Not an image");
            if (connection.getContentLengthLong() > MAX_BYTES) throw new IOException("Image too large");
            try (InputStream input = connection.getInputStream()) {
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                byte[] buffer = new byte[16 * 1024];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    output.write(buffer, 0, read);
                    if (output.size() > MAX_BYTES) throw new IOException("Image too large");
                }
                return output.toByteArray();
            }
        } finally {
            connection.disconnect();
        }
    }

    /** Decodes the downloaded bytes and stores a re-encoded PNG, so only a valid image is ever cached. */
    private static boolean save(Context context, String url, byte[] bytes) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options(); bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0
                || bounds.outWidth > MAX_SIDE * 4 || bounds.outHeight > MAX_SIDE * 4) return false;
        BitmapFactory.Options options = new BitmapFactory.Options(); options.inSampleSize = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / options.inSampleSize > MAX_SIDE) options.inSampleSize *= 2;
        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
        if (bitmap == null) return false;
        File directory = directory(context);
        if (!directory.isDirectory() && !directory.mkdirs()) return false;
        File target = new File(directory, name(url)), temporary = new File(directory, target.getName() + ".tmp");
        try (FileOutputStream output = new FileOutputStream(temporary)) {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) throw new IOException("Encode failed");
        } finally {
            bitmap.recycle();
        }
        if (!temporary.renameTo(target)) { temporary.delete(); return false; }
        trim(directory);
        return true;
    }

    /** Keeps the cache to the most recently saved images. */
    private static void trim(File directory) {
        File[] files = directory.listFiles();
        if (files == null || files.length <= MAX_FILES) return;
        Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        for (int i = MAX_FILES; i < files.length; i++) files[i].delete();
    }

    static File directory(Context context) { return new File(context.getCacheDir(), DIRECTORY); }

    /** A stable file name that does not reveal the address. */
    static String name(String url) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(url.getBytes(StandardCharsets.UTF_8));
            StringBuilder name = new StringBuilder(digest.length * 2 + 4);
            for (byte b : digest) name.append(Character.forDigit(b >> 4 & 15, 16)).append(Character.forDigit(b & 15, 16));
            return name.append(".png").toString();
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
