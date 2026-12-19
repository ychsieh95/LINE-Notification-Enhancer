package cc.holey.linenotificationenhancer;

import android.app.Person;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.util.Log;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;

/** System conversation metadata; message bodies and LINE links stay in memory. */
final class ConversationShortcuts {
    private static final String PREFIX = "line-chat:";
    static final String EXTRA_CHAT = "conversation_id";

    static String publish(Context context, MessageBuffer.Chat chat, Icon icon) {
        if (Build.VERSION.SDK_INT < 30) return null;
        String id = PREFIX + chat.id;
        try {
            // A shortcut can outlive LINE's resource or URI access. Give Android
            // an owned bitmap instead of retaining a reference to LINE's icon.
            Icon avatar = shortcutIcon(context, icon);
            Person person = new Person.Builder().setName(chat.title).setKey(chat.id)
                .setIcon(avatar).build();
            ShortcutInfo shortcut = new ShortcutInfo.Builder(context, id)
                .setShortLabel(chat.title).setLongLabel(chat.title)
                .setIcon(avatar).setPerson(person).setLongLived(true)
                .setIntent(new Intent(context, MainActivity.class).setAction(Intent.ACTION_VIEW)
                    .putExtra(EXTRA_CHAT, chat.id))
                .build();
            // Unlike addDynamicShortcuts, push handles the launcher's dynamic
            // shortcut limit. Older long-lived entries can remain cached.
            ShortcutManager manager = context.getSystemService(ShortcutManager.class);
            manager.pushDynamicShortcut(shortcut);
            // A rate-limited push can be ignored. Only link a published entry.
            for (ShortcutInfo entry : manager.getShortcuts(
                    ShortcutManager.FLAG_MATCH_DYNAMIC | ShortcutManager.FLAG_MATCH_CACHED)) {
                if (id.equals(entry.getId())) return id;
            }
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            Log.w("ConversationShortcuts", "Cannot publish conversation shortcut", e);
        }
        return null;
    }

    private static Icon shortcutIcon(Context context, Icon icon) {
        Drawable drawable = icon == null ? null : icon.loadDrawable(context);
        if (drawable == null) return Icon.createWithResource(context, R.drawable.ic_chat);
        int size = 192;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        int width = Math.max(1, drawable.getIntrinsicWidth());
        int height = Math.max(1, drawable.getIntrinsicHeight());
        float scale = Math.max((float) size / width, (float) size / height);
        int scaledWidth = Math.round(width * scale), scaledHeight = Math.round(height * scale);
        int left = (size - scaledWidth) / 2, top = (size - scaledHeight) / 2;
        drawable.setBounds(left, top, left + scaledWidth, top + scaledHeight);
        drawable.draw(new Canvas(bitmap));
        Bitmap round = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        new Canvas(round).drawCircle(size / 2f, size / 2f, size / 2f, paint);
        return Icon.createWithBitmap(round);
    }

    static void retain(Context context, Set<String> live) {
        if (Build.VERSION.SDK_INT < 30) return;
        try {
            ShortcutManager manager = context.getSystemService(ShortcutManager.class);
            ArrayList<String> expired = new ArrayList<>();
            for (ShortcutInfo entry : manager.getShortcuts(
                    ShortcutManager.FLAG_MATCH_DYNAMIC | ShortcutManager.FLAG_MATCH_CACHED)) {
                String id = entry.getId();
                if (id.startsWith(PREFIX) && !live.contains(id.substring(PREFIX.length()))) expired.add(id);
            }
            if (!expired.isEmpty()) manager.removeLongLivedShortcuts(expired);
        } catch (IllegalStateException | SecurityException e) {
            Log.w("ConversationShortcuts", "Cannot remove conversation shortcuts", e);
        }
    }

    static void clear(Context context) { retain(context, Collections.emptySet()); }

    static void remove(Context context, String chatId) {
        if (Build.VERSION.SDK_INT < 30) return;
        try {
            context.getSystemService(ShortcutManager.class)
                .removeLongLivedShortcuts(Collections.singletonList(PREFIX + chatId));
        } catch (IllegalStateException | SecurityException e) {
            Log.w("ConversationShortcuts", "Cannot remove conversation shortcut", e);
        }
    }
}
