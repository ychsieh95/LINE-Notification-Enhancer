package cc.holey.linenotificationenhancer;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.List;

/**
 * Serves cached sticker images read-only. The provider is not exported; Android grants System UI
 * temporary read access to the images that a posted notification refers to.
 */
public final class StickerProvider extends ContentProvider {
    static String authority(Context context) { return context.getPackageName() + ".stickers"; }

    @Override public boolean onCreate() { return true; }

    private File file(Uri uri) throws FileNotFoundException {
        List<String> segments = uri.getPathSegments();
        if (getContext() == null || segments.size() != 1 || !segments.get(0).matches("[0-9a-f]{64}\\.png"))
            throw new FileNotFoundException("Unknown sticker");
        File file = new File(StickerImages.directory(getContext()), segments.get(0));
        if (!file.isFile()) throw new FileNotFoundException("Unknown sticker");
        return file;
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new SecurityException("Read-only");
        return ParcelFileDescriptor.open(file(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public String getType(Uri uri) { return StickerImages.MIME; }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] arguments, String order) {
        File file;
        try { file = file(uri); } catch (FileNotFoundException missing) { return null; }
        MatrixCursor cursor = new MatrixCursor(new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        cursor.addRow(new Object[] {file.getName(), file.length()});
        return cursor;
    }

    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String selection, String[] arguments) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] arguments) {
        throw new UnsupportedOperationException();
    }
}
