package cc.holey.linenotificationenhancer;

import android.app.PendingIntent;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;

final class AppState {
    static final int MODE_POPUP = 0, MODE_NO_POPUP = 1, MODE_MUTE = 2;
    static final MessageBuffer BUFFER = new MessageBuffer();
    static final LinkedHashMap<String, PendingIntent> LINKS = new LinkedHashMap<>();
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("settings", Context.MODE_PRIVATE); }
    static MessageBuffer buffer(Context c) {
        BUFFER.setMessageLimit(MessageLimitSettings.value(c));
        PreviewStorage.load(c.getApplicationContext(), BUFFER, System.currentTimeMillis(), RetentionSettings.previewValue(c));
        return BUFFER;
    }
    static void savePreviews(Context c) {
        PreviewStorage.save(c.getApplicationContext(), BUFFER, System.currentTimeMillis(), RetentionSettings.previewValue(c));
    }
    static void clearPreviews(Context c) {
        BUFFER.clear();
        PreviewStorage.delete(c.getApplicationContext());
        StickerImages.clear(c);
    }
    static Context localized(Context context) {
        String demoLocale = ScreenshotDemo.locale();
        String tag = demoLocale != null ? demoLocale : prefs(context).getString("language", "system");
        Configuration configuration = new Configuration(context.getResources().getConfiguration());
        if ("system".equals(tag)) configuration.setLocales(android.content.res.Resources.getSystem().getConfiguration().getLocales());
        else configuration.setLocale(Locale.forLanguageTag(tag));
        return context.createConfigurationContext(configuration);
    }
    static boolean enabled(Context c, String id) {
        if (ScreenshotDemo.active()) {
            int tried = ScreenshotDemo.enabled(id);
            return tried >= 0 ? tried == 1 : DemoFixtures.notificationState(id) != DemoFixtures.NotificationState.OFF;
        }
        return prefs(c).getBoolean("enabled:" + id, true);
    }
    /** Turns a conversation's enhancement on or off; screenshot demo mode keeps the change in memory. */
    static void setEnabled(Context c, MessageBuffer.Chat chat, boolean on) {
        if (ScreenshotDemo.active()) { ScreenshotDemo.setEnabled(chat.id, on); return; }
        rememberConversation(c, chat);
        prefs(c).edit().putBoolean("enabled:" + chat.id, on).apply();
    }
    /**
     * Clears one conversation's captured messages, link, shortcut, and enhanced notification, keeping its
     * settings, so it stays listed only if it has some. Screenshot demo mode hides it in memory instead.
     */
    static void clearConversationPreviews(Context c, String id) {
        if (!ScreenshotDemo.deleteConversation(id)) {
            buffer(c).remove(id); savePreviews(c);
            if (!configured(c, id)) AvatarStore.forget(c, id);
        } else AvatarStore.forget(c, id);
        LINKS.remove(id);
        c.getSystemService(android.app.NotificationManager.class).cancel(id, 1);
        ConversationShortcuts.remove(c, id);
    }
    /** Mutes a conversation until {@code until}, leaving its mode to return to afterwards. */
    static void muteUntil(Context c, MessageBuffer.Chat chat, long until) {
        if (ScreenshotDemo.active()) { ScreenshotDemo.setMode(chat.id, MODE_MUTE); return; }
        rememberConversation(c, chat);
        prefs(c).edit().putLong("mute:" + chat.id, until).apply();
    }
    /** When a timed mute ends, or 0 when the conversation is not muted for a set time. */
    static long mutedUntil(Context c, String id) {
        if (ScreenshotDemo.active()) return 0;
        long until = prefs(c).getLong("mute:" + id, 0);
        return until > System.currentTimeMillis() ? until : 0;
    }
    static boolean configured(Context c, String id) {
        SharedPreferences settings = prefs(c);
        return settings.contains("enabled:" + id) || settings.contains("mode:" + id) || settings.contains("mute:" + id)
            || settings.contains("pinned:" + id) || settings.contains("hidden:" + id);
    }
    static void rememberConversation(Context c, MessageBuffer.Chat chat) {
        SharedPreferences settings = prefs(c);
        if (chat.title.equals(settings.getString("title:" + chat.id, null))
                && settings.getBoolean("group:" + chat.id, false) == chat.group) return;
        settings.edit().putString("title:" + chat.id, chat.title).putBoolean("group:" + chat.id, chat.group).apply();
    }
    static void migrateLegacyConversation(Context c, String legacyId, String id, String title, boolean group) {
        if (legacyId.equals(id) || !configured(c, legacyId) || configured(c, id)) return;
        SharedPreferences settings = prefs(c);
        SharedPreferences.Editor edit = settings.edit();
        if (settings.contains("enabled:" + legacyId))
            edit.putBoolean("enabled:" + id, settings.getBoolean("enabled:" + legacyId, true));
        if (settings.contains("mode:" + legacyId))
            edit.putInt("mode:" + id, settings.getInt("mode:" + legacyId, MODE_POPUP));
        if (settings.contains("mute:" + legacyId))
            edit.putLong("mute:" + id, settings.getLong("mute:" + legacyId, 0));
        if (settings.contains("pinned:" + legacyId))
            edit.putBoolean("pinned:" + id, settings.getBoolean("pinned:" + legacyId, false));
        if (settings.contains("hidden:" + legacyId))
            edit.putBoolean("hidden:" + id, settings.getBoolean("hidden:" + legacyId, false));
        edit.putString("title:" + id, title).putBoolean("group:" + id, group)
            .remove("enabled:" + legacyId).remove("mode:" + legacyId).remove("mute:" + legacyId)
            .remove("pinned:" + legacyId).remove("hidden:" + legacyId).remove("title:" + legacyId).remove("group:" + legacyId).apply();
        c.getSystemService(android.app.NotificationManager.class).cancel(legacyId, 1);
        ConversationShortcuts.remove(c, legacyId);
    }
    static List<MessageBuffer.Chat> conversations(Context c, long now) {
        List<MessageBuffer.Chat> demo = ScreenshotDemo.conversations();
        if (demo != null) return demo;
        List<MessageBuffer.Chat> result = buffer(c).snapshot(now, RetentionSettings.previewValue(c));
        savePreviews(c);
        LinkedHashSet<String> live = new LinkedHashSet<>();
        for (MessageBuffer.Chat chat : result) {
            live.add(chat.id);
            if (configured(c, chat.id)) rememberConversation(c, chat);
        }
        SharedPreferences settings = prefs(c);
        LinkedHashSet<String> configuredIds = configuredIds(c);
        List<MessageBuffer.Chat> saved = new ArrayList<>();
        for (String id : configuredIds) if (!live.contains(id))
            saved.add(new MessageBuffer.Chat(id, settings.getString("title:" + id,
                localized(c).getString(R.string.saved_conversation)), settings.getBoolean("group:" + id, false)));
        saved.sort((a, b) -> {
            int titleOrder = a.title.compareToIgnoreCase(b.title);
            return titleOrder != 0 ? titleOrder : a.id.compareTo(b.id);
        });
        result.addAll(saved);
        // Conversation pictures last only as long as their conversation is listed.
        LinkedHashSet<String> listed = new LinkedHashSet<>(live); listed.addAll(configuredIds);
        AvatarStore.retain(c, listed);
        return result;
    }
    /** Conversations with their own settings, which stay listed after their previews are gone. */
    static LinkedHashSet<String> configuredIds(Context c) {
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        for (String key : prefs(c).getAll().keySet())
            if (key.startsWith("enabled:") || key.startsWith("mode:") || key.startsWith("mute:") || key.startsWith("pinned:")
                    || key.startsWith("hidden:"))
                ids.add(key.substring(key.indexOf(':') + 1));
        return ids;
    }
    static void deleteConversation(Context c, String id) {
        if (ScreenshotDemo.deleteConversation(id)) {
            LINKS.remove(id); AvatarStore.forget(c, id);
            c.getSystemService(android.app.NotificationManager.class).cancel(id, 1);
            ConversationShortcuts.remove(c, id);
            return;
        }
        buffer(c).remove(id); savePreviews(c); LINKS.remove(id); AvatarStore.forget(c, id);
        prefs(c).edit().remove("enabled:" + id).remove("mode:" + id).remove("mute:" + id).remove("premute:" + id)
            .remove("pinned:" + id).remove("hidden:" + id).remove("title:" + id).remove("group:" + id).apply();
        c.getSystemService(android.app.NotificationManager.class).cancel(id, 1);
        ConversationShortcuts.remove(c, id);
        if (LineNotificationService.instance != null) LineNotificationService.instance.forgetConversation(id);
    }
    static int notificationMode(Context c, String id) {
        if (ScreenshotDemo.active()) {
            int tried = ScreenshotDemo.mode(id);
            if (tried >= MODE_POPUP && tried <= MODE_MUTE) return tried;
            switch (DemoFixtures.notificationState(id)) {
                case NO_POPUP: return MODE_NO_POPUP;
                case MUTED: return MODE_MUTE;
                default: return MODE_POPUP;
            }
        }
        int mode = prefs(c).getInt("mode:" + id, MODE_POPUP);
        return mode >= MODE_POPUP && mode <= MODE_MUTE ? mode : MODE_POPUP;
    }
    static void setNotificationMode(Context c, String id, int mode) {
        if (mode < MODE_POPUP || mode > MODE_MUTE) throw new IllegalArgumentException("Unknown notification mode");
        if (ScreenshotDemo.active()) { ScreenshotDemo.setMode(id, mode); return; }
        prefs(c).edit().putInt("mode:" + id, mode).remove("mute:" + id).remove("premute:" + id).apply();
    }
    /**
     * Mutes a conversation, remembering its mode, or unmutes it back to that mode (pop-up if unknown), as a
     * swipe set to Mute or unmute does. Returns whether it is now muted. Screenshot demo mode keeps the
     * change in memory, and unmuting there returns to the fixture's mode.
     */
    static boolean toggleMute(Context c, MessageBuffer.Chat chat) {
        boolean mute = !muted(c, chat.id);
        if (ScreenshotDemo.active()) {
            ScreenshotDemo.setMode(chat.id, mute ? MODE_MUTE : -1);
            if (!mute && muted(c, chat.id)) ScreenshotDemo.setMode(chat.id, MODE_POPUP);
            return mute;
        }
        rememberConversation(c, chat);
        if (mute) {
            int before = notificationMode(c, chat.id);
            setNotificationMode(c, chat.id, MODE_MUTE);
            prefs(c).edit().putInt("premute:" + chat.id, before == MODE_MUTE ? MODE_POPUP : before).apply();
        } else if (notificationMode(c, chat.id) == MODE_MUTE) {
            int before = prefs(c).getInt("premute:" + chat.id, MODE_POPUP);
            setNotificationMode(c, chat.id, before == MODE_NO_POPUP ? MODE_NO_POPUP : MODE_POPUP);
        } else prefs(c).edit().remove("mute:" + chat.id).apply();
        return mute;
    }
    /** Pinned conversations lead Conversations whatever the sort order; a pin keeps the conversation listed. */
    static boolean pinned(Context c, String id) {
        if (ScreenshotDemo.active()) return ScreenshotDemo.pinned(id);
        return prefs(c).getBoolean("pinned:" + id, false);
    }
    static void setPinned(Context c, MessageBuffer.Chat chat, boolean pinned) {
        if (ScreenshotDemo.active()) { ScreenshotDemo.setPinned(chat.id, pinned); return; }
        if (pinned) {
            prefs(c).edit().putBoolean("pinned:" + chat.id, true).apply();
            rememberConversation(c, chat);
        } else prefs(c).edit().remove("pinned:" + chat.id).apply();
    }
    /**
     * Hidden conversations leave the main Conversations list and show only under the Hidden filter; their
     * notifications are enhanced as before. Like a pin, hiding keeps the conversation listed there.
     */
    static boolean hidden(Context c, String id) {
        if (ScreenshotDemo.active()) return ScreenshotDemo.hidden(id);
        return prefs(c).getBoolean("hidden:" + id, false);
    }
    static void setHidden(Context c, MessageBuffer.Chat chat, boolean hidden) {
        if (ScreenshotDemo.active()) { ScreenshotDemo.setHidden(chat.id, hidden); return; }
        if (hidden) {
            prefs(c).edit().putBoolean("hidden:" + chat.id, true).apply();
            rememberConversation(c, chat);
        } else prefs(c).edit().remove("hidden:" + chat.id).apply();
    }
    static boolean muted(Context c, String id) {
        if (ScreenshotDemo.active()) return notificationMode(c, id) == MODE_MUTE;
        return notificationMode(c, id) == MODE_MUTE || prefs(c).getLong("mute:" + id, 0) > System.currentTimeMillis();
    }
    static void rememberLink(String id, PendingIntent intent) {
        if (intent != null) { LINKS.remove(id); LINKS.put(id, intent); }
        while (LINKS.size() > MessageBuffer.MAX_CHATS) LINKS.remove(LINKS.keySet().iterator().next());
    }
    static String hash(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder(bytes.length * 2);
            for (byte v : bytes) b.append(Character.forDigit(v >> 4 & 15, 16)).append(Character.forDigit(v & 15, 16));
            return b.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
