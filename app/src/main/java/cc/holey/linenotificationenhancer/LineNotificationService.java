package cc.holey.linenotificationenhancer;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.os.*;
import android.service.notification.*;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.StyleSpan;
import android.widget.RemoteViews;
import java.io.File;
import java.util.*;

public final class LineNotificationService extends NotificationListenerService {
    static final String LINE_PACKAGE = "jp.naver.line.android", CHANNEL = "line_conversations";
    static final String POPUP_CHANNEL = "line_conversations_popup";
    static final String VISIBLE_MESSAGES = "line.visible_messages";
    /** Android's MessagingStyle picture for a conversation as a whole. */
    private static final String CONVERSATION_ICON = "android.conversationIcon";
    private static final String VISIBLE_TITLE = "line.visible_title", VISIBLE_GROUP = "line.visible_group";
    /** LINE's own extras: the chat's identifier, whose first letter gives its type, and the OpenChat flag. */
    static final String LINE_CHAT_ID = "line.chat.id", LINE_OPENCHAT = "line.square.notification";
    static LineNotificationService instance;
    private static volatile boolean connected;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, String> fallbackVersions = new LinkedHashMap<>();
    private final Map<String, String> sources = new LinkedHashMap<>();
    private final Runnable expiry = new Runnable() {
        @Override public void run() { refreshAll(); handler.postDelayed(this, 60_000); }
    };

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(AppState.localized(base));
    }

    private String localizedString(int resource) {
        return AppState.localized(this).getString(resource);
    }

    void createChannel() {
        NotificationChannel channel = new NotificationChannel(CHANNEL, localizedString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(localizedString(R.string.channel_description));
        channel.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
        NotificationChannel popup = new NotificationChannel(POPUP_CHANNEL, localizedString(R.string.popup_channel_name), NotificationManager.IMPORTANCE_HIGH);
        popup.setDescription(localizedString(R.string.popup_channel_description));
        popup.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        getSystemService(NotificationManager.class).createNotificationChannel(popup);
        CallAlerts.createChannel(AppState.localized(this));
    }

    void updateLanguage() {
        createChannel();
        // Notification action labels are part of the posted notification. Repost
        // visible conversations so Configure/Open LINE immediately follow the
        // language selected inside the app, without waiting for another message.
        applyLayoutSetting();
    }
    @Override public void onConfigurationChanged(android.content.res.Configuration configuration) {
        super.onConfigurationChanged(configuration);
        createChannel();
    }

    @Override public void onCreate() {
        super.onCreate(); instance = this;
        createChannel();
        // Rebuild enhanced notifications left visible across an app update so
        // presentation fixes apply without waiting for another LINE message.
        handler.post(this::applyLayoutSetting);
        // Warm stored previews once the listener is idle, without delaying pending notifications
        // or racing a settings change, clear or import on the main thread.
        Looper.myQueue().addIdleHandler(() -> {
            if (instance == this && AppState.prefs(this).getBoolean("master", true)
                    && !ScreenshotDemo.active() && PreviewStorage.local(this)) AppState.buffer(this);
            return false;
        });
        handler.postDelayed(expiry, 60_000);
    }
    @Override public void onDestroy() {
        handler.removeCallbacks(expiry); if (instance == this) { instance = null; connected = false; } super.onDestroy();
    }
    @Override public void onListenerConnected() {
        connected = true;
        // Keep checking in the background, so a later disconnection recovers without opening the app.
        ListenerWatchdog.schedule(this);
        try { for (StatusBarNotification sbn : getActiveNotifications()) onNotificationPosted(sbn); }
        catch (SecurityException ignored) { }
    }
    @Override public void onListenerDisconnected() {
        connected = false;
        // Stop publishing stale previews when access is revoked or the listener disconnects.
        getSystemService(NotificationManager.class).cancelAll();
        ConversationShortcuts.clear(this);
    }
    /** True while Android delivers notifications to this process's listener. */
    static boolean connected() { return connected; }
    /**
     * Brings the listener back when notification access is still granted but the listener is not
     * connected. When the system kills the process, for example to free memory, some phones,
     * including Samsung phones, keep Android's binding to the listener but never restart it, and
     * requestRebind does nothing because Android still considers it bound. Binding to the service
     * briefly recreates it, and Android then delivers its own pending binding, which connects the
     * listener. Binding, unlike starting a service, is also allowed from the background check.
     */
    static void reconnectIfNeeded(Context context) {
        if (connected || !PermissionChecks.notificationAccess(context)) return;
        Context app = context.getApplicationContext();
        ServiceConnection connection = new ServiceConnection() {
            private boolean released;
            private void release() {
                if (released) return;
                released = true;
                try { app.unbindService(this); } catch (RuntimeException ignored) { }
            }
            @Override public void onServiceConnected(ComponentName name, IBinder service) { release(); }
            @Override public void onServiceDisconnected(ComponentName name) { }
            @Override public void onBindingDied(ComponentName name) { release(); }
            @Override public void onNullBinding(ComponentName name) { release(); }
        };
        try {
            if (!app.bindService(new Intent(app, LineNotificationService.class), connection, Context.BIND_AUTO_CREATE))
                app.unbindService(connection);
        } catch (RuntimeException ignored) { }
    }
    static boolean canPublish(Context c) {
        return notificationsAllowed(c) && (channelEnabled(c, CHANNEL) || channelEnabled(c, POPUP_CHANNEL));
    }
    private static boolean notificationsAllowed(Context c) {
        return c.getSystemService(NotificationManager.class).areNotificationsEnabled()
            && (Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED);
    }
    private static boolean channelEnabled(Context c, String channelId) {
        NotificationChannel channel = c.getSystemService(NotificationManager.class).getNotificationChannel(channelId);
        return channel == null || channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
    }
    private static String channelFor(Context c, String id) {
        return AppState.notificationMode(c, id) == AppState.MODE_NO_POPUP ? CHANNEL : POPUP_CHANNEL;
    }
    private static String text(CharSequence s) { return s == null ? "" : s.toString(); }

    /**
     * Whether LINE's notification comes from a group or OpenChat, by LINE's own extras: an OpenChat is
     * flagged as a square notification, and a chat identifier starts with u for one person, c for a group,
     * r for an older multi-person chat, or m for an OpenChat. Returns null when LINE sent neither, so the
     * caller falls back to Android's notification shape. Only the first letter is read; the identifier is
     * never kept.
     */
    static Boolean lineGroup(Bundle extras) {
        if (extras.getBoolean(LINE_OPENCHAT)) return true;
        String id = text(extras.getCharSequence(LINE_CHAT_ID));
        if (id.isEmpty()) return null;
        switch (id.charAt(0)) {
            case 'u': return false;
            case 'c': case 'r': case 'm': return true;
            default: return null;
        }
    }

    /**
     * Whether LINE's notification comes from an OpenChat: flagged as a square notification, or with a chat
     * identifier starting with m. Without LINE's chat type, a group notification without a message list
     * is taken as one, since LINE posts OpenChat messages as plain text.
     */
    static boolean lineOpenChat(Bundle extras, boolean group) {
        if (extras.getBoolean(LINE_OPENCHAT)) return true;
        Boolean lineGroup = lineGroup(extras);
        if (lineGroup != null) return text(extras.getCharSequence(LINE_CHAT_ID)).startsWith("m");
        return group && !extras.containsKey(Notification.EXTRA_MESSAGES);
    }

    static String sourceIdentity(StatusBarNotification posted) {
        String shortcut = posted.getNotification().getShortcutId();
        if (shortcut != null && !shortcut.isEmpty()) return "shortcut:" + shortcut;
        // Android keeps this key stable while the source app updates the same
        // notification, and separates notifications that merely share a title.
        return "notification:" + posted.getKey();
    }

    static List<Notification.MessagingStyle.Message> messagesFromBundles(Parcelable[] bundles) {
        if (bundles == null) return Collections.emptyList();
        List<Notification.MessagingStyle.Message> messages = new ArrayList<>(bundles.length);
        for (Parcelable item : bundles) {
            if (!(item instanceof Bundle)) continue;
            Bundle bundle = (Bundle) item;
            try {
                if (!bundle.containsKey("text") || !bundle.containsKey("time")) continue;
                CharSequence body = bundle.getCharSequence("text");
                long time = bundle.getLong("time");
                CharSequence senderName = bundle.getCharSequence("sender");
                Notification.MessagingStyle.Message message;
                if (Build.VERSION.SDK_INT >= 28) {
                    Person sender = bundle.getParcelable("sender_person");
                    if (sender == null && senderName != null)
                        sender = new Person.Builder().setName(senderName).build();
                    message = new Notification.MessagingStyle.Message(body, time, sender);
                } else {
                    message = new Notification.MessagingStyle.Message(body, time, senderName);
                }
                messages.add(message);
            } catch (RuntimeException ignored) {
                // Ignore malformed third-party message bundles, matching the platform parser.
            }
        }
        return messages;
    }

    private static Notification.MessagingStyle.Message latestMessage(
            List<Notification.MessagingStyle.Message> messages) {
        // MessagingStyle stores messages in display order, including when LINE
        // omits their timestamps. Walk backwards to get the newest readable item.
        for (int i = messages.size() - 1; i >= 0; i--) {
            Notification.MessagingStyle.Message message = messages.get(i);
            if (!text(message.getText()).isEmpty()) return message;
        }
        return null;
    }

    /**
     * A one-to-one chat's or OpenChat's picture, as LINE shows it: Android's conversation icon when LINE
     * supplies one, otherwise LINE's large icon, or the sender's picture when that is all LINE supplied.
     * Returns null when LINE supplied no picture. A group has no picture of its own in the app; it keeps
     * its members' pictures instead, through {@link #senderIcon}.
     */
    Icon conversationIcon(Notification notification, Bundle extras, Notification.MessagingStyle.Message latest) {
        Parcelable shared = extras.getParcelable(CONVERSATION_ICON);
        if (shared instanceof Icon) return (Icon) shared;
        Icon icon = notification.getLargeIcon();
        Parcelable expandedIcon = extras.getParcelable(Notification.EXTRA_LARGE_ICON_BIG);
        if (icon == null && expandedIcon instanceof Icon) icon = (Icon) expandedIcon;
        if (icon == null && expandedIcon instanceof Bitmap) icon = Icon.createWithBitmap((Bitmap) expandedIcon);
        // Some LINE versions put the only available avatar on the message sender
        // rather than on the notification itself.
        return icon != null ? icon : senderIcon(latest);
    }

    /** The picture of the message's sender, or null when LINE supplied none, as in OpenChats. */
    static Icon senderIcon(Notification.MessagingStyle.Message message) {
        return Build.VERSION.SDK_INT >= 28 && message != null && message.getSenderPerson() != null
            ? message.getSenderPerson().getIcon() : null;
    }

    /** Opt-in demo measurements in microseconds. Never log identifiers or notification content. */
    private static final class Timing {
        static final String TAG = "ReplacementTiming";
        final long start = SystemClock.elapsedRealtimeNanos();
        long parsed, pictures, buffered, shortcutStart, shortcutEnd, built;

        void report() {
            long end = SystemClock.elapsedRealtimeNanos();
            android.util.Log.d(TAG, "parse=" + (parsed - start) / 1000
                + " avatars=" + (pictures - parsed) / 1000 + " buffer=" + (buffered - pictures) / 1000
                + " build=" + (built - buffered - (shortcutEnd - shortcutStart)) / 1000
                + " shortcut=" + (shortcutEnd - shortcutStart) / 1000
                + " postAndCancel=" + (end - built) / 1000 + " total=" + (end - start) / 1000);
        }
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (!LINE_PACKAGE.equals(sbn.getPackageName())) return;
        Timing timing = getPackageName().endsWith(".debug") && android.util.Log.isLoggable(Timing.TAG, android.util.Log.DEBUG)
            ? new Timing() : null;
        if (ScreenshotDemo.active() || !AppState.prefs(this).getBoolean("master", true)) return;
        Notification n = sbn.getNotification();
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        // Calls are never captured, replaced, or muted. When LINE's call cannot pop up, the app may
        // show its own ringing pop-up with LINE's buttons.
        if (CallAlerts.handle(this, sbn, lineImportance(sbn.getKey()))) return;
        if (n.category != null && !Notification.CATEGORY_MESSAGE.equals(n.category)) return;
        Bundle extras = n.extras;
        String conversationTitle = text(extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
        String notificationTitle = text(extras.getCharSequence(Notification.EXTRA_TITLE));
        String subText = text(extras.getCharSequence(Notification.EXTRA_SUB_TEXT));
        Parcelable[] bundles = extras.getParcelableArray(Notification.EXTRA_MESSAGES);
        List<Notification.MessagingStyle.Message> messages = messagesFromBundles(bundles);
        final String groupKey = "android.isGroupConversation";
        // LINE's own chat type comes first; it also marks groups that LINE does not flag for Android, such
        // as a group without a name. Without it, Android MessagingStyle uses one group-conversation shape
        // for both LINE groups and open chats: an explicit flag takes priority; otherwise, a conversation
        // title is the platform signal that this is not one-to-one.
        Boolean lineGroup = lineGroup(extras);
        boolean group = lineGroup != null ? lineGroup : extras.containsKey(groupKey)
            ? extras.getBoolean(groupKey) : !conversationTitle.isEmpty();
        // LINE OpenChat notifications commonly put the sender in EXTRA_TITLE and
        // the OpenChat name in EXTRA_SUB_TEXT. Treat that secondary name as the
        // conversation identity instead of creating a conversation for each user.
        // Without LINE's chat type, a differing subtext is also the sign of a group.
        if (lineGroup == null && !subText.isEmpty() && !subText.equals(notificationTitle)) group = true;
        String title = group && !subText.isEmpty() ? subText : conversationTitle;
        if (title.isEmpty()) title = notificationTitle;
        if (title.isEmpty()) title = localizedString(R.string.fallback_conversation);
        String id = AppState.hash(sourceIdentity(sbn));
        // Preserve an existing name-based configuration once, then retire the
        // ambiguous identifier so another same-named chat starts independently.
        String legacyId = AppState.hash("conversation-name:" + title);
        AppState.migrateLegacyConversation(this, legacyId, id, title, group);
        if (AppState.configured(this, id)) AppState.rememberConversation(this, new MessageBuffer.Chat(id, title, group));
        if (!AppState.enabled(this, id)) return;
        sources.put(sbn.getKey(), id);
        while (sources.size() > 200) sources.remove(sources.keySet().iterator().next());
        AppState.rememberLink(id, n.contentIntent);
        // Muting also covers notifications with no readable text, such as photos.
        boolean muted = AppState.muted(this, id);
        if (muted) {
            getSystemService(NotificationManager.class).cancel(id, 1);
            cancelNotification(sbn.getKey());
        }
        boolean changed = false;
        boolean readable = false;
        MessageBuffer.Message incoming = null;
        long now = System.currentTimeMillis();
        Notification.MessagingStyle.Message latest = latestMessage(messages);
        if (timing != null) timing.parsed = SystemClock.elapsedRealtimeNanos();
        // LINE's large icon is a one-to-one chat's or an OpenChat's own picture. In a group it is the latest
        // sender's, so a group keeps none and shows its initial, including over one kept by earlier versions.
        boolean memberPicture = group && !lineOpenChat(extras, group);
        Icon picture = memberPicture ? null : conversationIcon(n, extras, latest);
        if (picture != null) AvatarStore.remember(this, id, picture);
        else if (memberPicture) AvatarStore.forgetPicture(this, id);
        // LINE adds the sticker's public image address to sticker notifications. Keep it only when
        // Sticker images is on, so the setting decides whether the app ever goes online.
        String sticker = StickerImages.enabled(this)
            ? StickerUrls.valid(text(extras.getCharSequence(StickerUrls.EXTRA))) : null;
        if (latest != null) {
            readable = true;
            long time = latest.getTimestamp() > 0 ? latest.getTimestamp() : sbn.getPostTime();
            String sender = text(latest.getSender());
            if (sender.isEmpty()) sender = group && !notificationTitle.isEmpty() ? notificationTitle : title;
            // Each member's picture appears beside their messages in the conversation.
            Icon face = group ? senderIcon(latest) : null;
            if (face != null) AvatarStore.remember(this, AvatarStore.sender(id, sender), face);
            incoming = new MessageBuffer.Message(sender, text(latest.getText()), Math.min(time, now), sticker);
            if (timing != null) timing.pictures = SystemClock.elapsedRealtimeNanos();
            changed = AppState.buffer(this).add(id, title, group, incoming, now,
                RetentionSettings.previewValue(this), DuplicateMessageSettings.value(this));
        } else {
            // EXTRA_BIG_TEXT can contain accumulated lines. EXTRA_TEXT is LINE's
            // latest single-message preview, so prefer it when MessagingStyle is
            // not available.
            String body = text(extras.getCharSequence(Notification.EXTRA_TEXT));
            if (body.isEmpty()) body = text(extras.getCharSequence(Notification.EXTRA_BIG_TEXT));
            if (body.isEmpty()) return;
            readable = true;
            String version = AppState.hash(title + "\u0000" + body + "\u0000" + n.when);
            if (!version.equals(fallbackVersions.get(sbn.getKey()))) {
                fallbackVersions.put(sbn.getKey(), version);
                while (fallbackVersions.size() > 200) fallbackVersions.remove(fallbackVersions.keySet().iterator().next());
                long time = n.when > 0 ? Math.min(n.when, now) : Math.min(sbn.getPostTime(), now);
                String sender = group && !notificationTitle.isEmpty() ? notificationTitle : title;
                incoming = new MessageBuffer.Message(sender, body, time, sticker);
                if (timing != null) timing.pictures = SystemClock.elapsedRealtimeNanos();
                changed = AppState.buffer(this).add(id, title, group, incoming, now,
                    RetentionSettings.previewValue(this), DuplicateMessageSettings.value(this));
            }
        }
        if (!readable) return; // Never replace an attachment-only notification with older text.
        if (!muted) {
            // Always establish a visible replacement before removing LINE's notification.
            if (timing != null) timing.buffered = SystemClock.elapsedRealtimeNanos();
            boolean published = changed ? publish(id, title, group, incoming, timing) : enhancedVisible(id);
            if (published && AppState.prefs(this).getBoolean("replace", false)) {
                cancelNotification(sbn.getKey());
                if (timing != null && changed) timing.report();
            }
            // Show the text first, then repost quietly once the sticker image is cached.
            if (published && incoming != null && incoming.sticker != null)
                StickerImages.fetch(this, incoming.sticker, id, () -> handler.post(() -> applyChatSettings(id)));
        }
        if (changed) {
            AppState.savePreviews(this);
            sendBroadcast(new Intent(getPackageName() + ".UPDATED").setPackage(getPackageName()));
        }
    }
    /** The importance Android applies to a posted LINE notification, after the user's channel settings. */
    private int lineImportance(String key) {
        try {
            RankingMap rankings = getCurrentRanking();
            Ranking ranking = new Ranking();
            if (rankings != null && rankings.getRanking(key, ranking)) return ranking.getImportance();
        } catch (SecurityException ignored) { }
        return NotificationManager.IMPORTANCE_UNSPECIFIED;
    }
    @Override public void onNotificationRemoved(StatusBarNotification sbn) {
        if (LINE_PACKAGE.equals(sbn.getPackageName())) CallAlerts.removed(this, sbn.getKey());
    }
    private boolean enhancedVisible(String id) {
        return activeNotification(id) != null;
    }
    private Notification activeNotification(String id) {
        for (StatusBarNotification n : getSystemService(NotificationManager.class).getActiveNotifications()) {
            if (id.equals(n.getTag()) && n.getId() == 1) return n.getNotification();
        }
        return null;
    }

    private static int historyLines(MessageBuffer.Chat chat, int start) {
        int lines = 0;
        String previous = null;
        for (int i = start; i < chat.messages.size(); i++) {
            MessageBuffer.Message message = chat.messages.get(i);
            if (chat.group && !message.sender.equals(previous)) { lines++; previous = message.sender; }
            lines++;
        }
        return lines;
    }

    private static int historyStart(MessageBuffer.Chat chat) {
        int start = chat.messages.size() - 1;
        while (start > 0 && historyLines(chat, start - 1) <= 12) start--;
        return start;
    }

    private static CharSequence history(MessageBuffer.Chat chat) {
        int start = historyStart(chat);
        SpannableStringBuilder result = new SpannableStringBuilder();
        String previous = null;
        for (int i = start; i < chat.messages.size(); i++) {
            MessageBuffer.Message message = chat.messages.get(i);
            if (chat.group && !message.sender.equals(previous)) {
                if (result.length() > 0) result.append('\n');
                int headingStart = result.length();
                result.append(message.sender);
                result.setSpan(new StyleSpan(Typeface.BOLD), headingStart, result.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                previous = message.sender;
            }
            if (result.length() > 0) result.append('\n');
            result.append(message.text);
        }
        return result;
    }

    private RemoteViews alignedContent(MessageBuffer.Chat chat) {
        RemoteViews content = new RemoteViews(getPackageName(), R.layout.notification_aligned_expanded);
        content.setTextViewText(R.id.aligned_title, chat.title);
        int start = chat.messages.size() - 1;
        while (start > 0 && historyLines(chat, start - 1) <= 6) start--;
        String previous = null;
        for (int i = start; i < chat.messages.size(); i++) {
            MessageBuffer.Message message = chat.messages.get(i);
            if (chat.group && !message.sender.equals(previous)) {
                RemoteViews sender = new RemoteViews(getPackageName(), R.layout.notification_aligned_sender);
                sender.setTextViewText(R.id.aligned_sender, message.sender);
                content.addView(R.id.aligned_history, sender);
                previous = message.sender;
            }
            Bitmap image = stickerBitmap(message);
            if (image != null) {
                RemoteViews sticker = new RemoteViews(getPackageName(), R.layout.notification_aligned_sticker);
                sticker.setImageViewBitmap(R.id.aligned_sticker, image);
                sticker.setContentDescription(R.id.aligned_sticker, message.text);
                content.addView(R.id.aligned_history, sticker);
                continue;
            }
            RemoteViews body = new RemoteViews(getPackageName(), R.layout.notification_aligned_message);
            body.setTextViewText(R.id.aligned_message, message.text);
            content.addView(R.id.aligned_history, body);
        }
        return content;
    }

    /** The cached image for a sticker message while Sticker images is on, or null. */
    private File stickerImage(MessageBuffer.Message message) { return StickerImages.shown(this, message); }

    /** A small copy of a cached sticker, sized for the aligned custom layout. */
    private Bitmap stickerBitmap(MessageBuffer.Message message) {
        return StickerImages.bitmap(stickerImage(message), Math.round(96 * getResources().getDisplayMetrics().density));
    }

    private Notification.Style alignedInboxStyle(MessageBuffer.Chat chat) {
        Notification.InboxStyle style = new Notification.InboxStyle().setBigContentTitle(chat.title);
        int start = chat.messages.size() - 1;
        while (start > 0 && historyLines(chat, start - 1) <= 6) start--;
        String previous = null;
        for (int i = start; i < chat.messages.size(); i++) {
            MessageBuffer.Message message = chat.messages.get(i);
            if (chat.group && !message.sender.equals(previous)) {
                SpannableStringBuilder sender = new SpannableStringBuilder(message.sender);
                sender.setSpan(new StyleSpan(Typeface.BOLD), 0, sender.length(),
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                style.addLine(sender);
                previous = message.sender;
            }
            style.addLine(message.text);
        }
        return style;
    }

    private Notification.Style conversationStyle(MessageBuffer.Chat chat, Icon icon, String custom, Context localized) {
        if (custom != null) {
            if (NotificationLayoutSettings.BIG_TEXT.equals(custom))
                return new Notification.BigTextStyle().setBigContentTitle(chat.title).bigText(history(chat));
            if (NotificationLayoutSettings.INBOX.equals(custom)) return alignedInboxStyle(chat);
            return new Notification.DecoratedCustomViewStyle();
        }
        if (Build.VERSION.SDK_INT < 28) {
            return new Notification.BigTextStyle().setBigContentTitle(chat.title).bigText(history(chat));
        }
        // A sender Person with an icon lets System UI render a conversation
        // avatar with the app badge, instead of treating it as a content image.
        Person self = new Person.Builder().setName(localized.getString(R.string.app_name))
            .setKey("self").build();
        Notification.MessagingStyle style = new Notification.MessagingStyle(self)
            .setGroupConversation(chat.group);
        if (chat.group) style.setConversationTitle(chat.title);
        for (int i = historyStart(chat); i < chat.messages.size(); i++) {
            MessageBuffer.Message message = chat.messages.get(i);
            String name = chat.group && !message.sender.isEmpty() ? message.sender : chat.title;
            Person.Builder sender = new Person.Builder().setName(name)
                .setKey(chat.id + ":" + AppState.hash(name));
            // A one-to-one chat's sender is the conversation; a group member has their own picture.
            Icon face = chat.group ? AvatarStore.icon(this, AvatarStore.sender(chat.id, name)) : icon;
            if (face != null) sender.setIcon(face);
            Notification.MessagingStyle.Message item =
                new Notification.MessagingStyle.Message(message.text, message.time, sender.build());
            // System UI shows an image message inline and keeps the text for accessibility.
            File image = stickerImage(message);
            if (image != null) item.setData(StickerImages.MIME, StickerImages.uri(this, image));
            style.addMessage(item);
        }
        return style;
    }

    static MessageBuffer.Chat notificationConversation(String id, String title, boolean group,
            Notification existing, MessageBuffer.Message incoming, long now, long retention) {
        return notificationConversation(id, title, group, existing, incoming, now, retention, 0);
    }
    static MessageBuffer.Chat notificationConversation(String id, String title, boolean group,
            Notification existing, MessageBuffer.Message incoming, long now, long retention,
            long duplicateWindow) {
        MessageBuffer.Chat chat = new MessageBuffer.Chat(id, title, group);
        if (existing != null) {
            Parcelable[] saved = existing.extras.getParcelableArray(VISIBLE_MESSAGES);
            if (saved != null) {
                for (Parcelable item : saved) if (item instanceof Bundle) {
                    Bundle message = (Bundle) item;
                    long time = message.getLong("time");
                    String body = message.getString("text", "");
                    if (!body.isEmpty() && AutoClear.live(time, now, retention))
                        chat.messages.add(new MessageBuffer.Message(message.getString("sender", title), body, time,
                            message.getString("sticker")));
                }
            } else {
                // Read the currently visible MessagingStyle notification from
                // earlier builds, without consulting the app's preview buffer.
                Parcelable[] bundles = existing.extras.getParcelableArray(Notification.EXTRA_MESSAGES);
                if (bundles != null) for (Notification.MessagingStyle.Message message
                        : messagesFromBundles(bundles)) {
                    long time = message.getTimestamp();
                    String sender = text(message.getSender());
                    if (!text(message.getText()).isEmpty() && AutoClear.live(time, now, retention))
                        chat.messages.add(new MessageBuffer.Message(sender.isEmpty() ? title : sender, text(message.getText()), time));
                }
                if (bundles == null) {
                    String body = text(existing.extras.getCharSequence(Notification.EXTRA_BIG_TEXT));
                    if (body.isEmpty()) body = text(existing.extras.getCharSequence(Notification.EXTRA_TEXT));
                    if (!body.isEmpty() && AutoClear.live(existing.when, now, retention))
                        chat.messages.add(new MessageBuffer.Message(group ? "" : title, body, existing.when));
                }
            }
        }
        if (incoming != null) {
            boolean duplicate = false;
            for (MessageBuffer.Message old : chat.messages)
                if (old.time == incoming.time && old.sender.equals(incoming.sender) && old.text.equals(incoming.text)) duplicate = true;
            if (!duplicate && !chat.messages.isEmpty()) duplicate = MessageBuffer.duplicate(
                chat.messages.get(chat.messages.size() - 1), incoming, duplicateWindow);
            if (!duplicate) chat.messages.add(incoming);
        }
        return chat;
    }
    private boolean publish(String id, String title, boolean group, MessageBuffer.Message incoming, Timing timing) {
        Notification existing = activeNotification(id);
        MessageBuffer.Chat chat = notificationConversation(id, title, group, existing, incoming,
            System.currentTimeMillis(), RetentionSettings.notificationValue(this),
            DuplicateMessageSettings.value(this));
        return publish(chat, existing, true, timing);
    }
    private boolean publish(MessageBuffer.Chat chat, Notification existing, boolean alert, Timing timing) {
        String id = chat.id;
        String channel = channelFor(this, id);
        if (!notificationsAllowed(this) || !channelEnabled(this, channel)
                || !AppState.enabled(this, id) || AppState.muted(this, id)) return false;
        if (chat.messages.isEmpty()) return false;
        Icon icon = AvatarStore.icon(this, id);
        if (icon == null && existing != null && !chat.group) icon = existing.getLargeIcon();
        PendingIntent open = AppState.LINKS.get(id);
        if (open == null && existing != null) open = existing.contentIntent;
        if (open == null) open = PendingIntent.getActivity(this, id.hashCode(),
            new Intent(this, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = conversationNotification(chat, icon, open, channel, alert, timing);
        if (timing != null) timing.built = SystemClock.elapsedRealtimeNanos();
        try { getSystemService(NotificationManager.class).notify(id, 1, notification); return true; }
        catch (SecurityException e) { return false; }
    }

    Notification conversationNotification(MessageBuffer.Chat chat, Icon icon, PendingIntent open) {
        return conversationNotification(chat, icon, open, channelFor(this, chat.id), true, null);
    }
    private Notification conversationNotification(MessageBuffer.Chat chat, Icon icon, PendingIntent open, String channel, boolean alert, Timing timing) {
        // LINE shows a group's latest sender rather than the group's picture, so a group shows its colored initial.
        if (icon == null && chat.group) icon = Ui.monogramIcon(this, chat.id, chat.title);
        MessageBuffer.Message latest = chat.messages.get(chat.messages.size() - 1);
        String preview = chat.group && !latest.sender.isEmpty()
            ? latest.sender + ": " + latest.text : latest.text;
        Context localized = AppState.localized(this);
        SharedPreferences settings = AppState.prefs(this);
        String custom = NotificationLayoutSettings.aligned(this) ? NotificationLayoutSettings.customStyle(this) : null;
        // Store only the notification's displayed messages inside Android's
        // notification, including the BigTextStyle fallback on Android 8.
        int start = historyStart(chat);
        Bundle[] displayed = new Bundle[chat.messages.size() - start];
        for (int i = start; i < chat.messages.size(); i++) {
            MessageBuffer.Message message = chat.messages.get(i);
            Bundle item = new Bundle();
            item.putString("sender", message.sender); item.putString("text", message.text); item.putLong("time", message.time);
            if (message.sticker != null) item.putString("sticker", message.sticker);
            displayed[i - start] = item;
        }
        Bundle metadata = new Bundle();
        metadata.putParcelableArray(VISIBLE_MESSAGES, displayed);
        metadata.putString(VISIBLE_TITLE, chat.title); metadata.putBoolean(VISIBLE_GROUP, chat.group);
        Notification.Builder builder = NotificationIcons.style(this, new Notification.Builder(this, channel))
            .addExtras(metadata).setContentTitle(chat.title)
            // Let System UI place and badge the conversation avatar in its icon
            // slot, rather than drawing a second avatar inside custom content.
            .setLargeIcon(icon)
            .setContentText(preview)
            .setStyle(conversationStyle(chat, icon, custom, localized))
            .setContentIntent(open).setAutoCancel(true).setOnlyAlertOnce(!alert)
            .setWhen(chat.latest()).setShowWhen(true)
            .setCategory(Notification.CATEGORY_MESSAGE).setVisibility(Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(NotificationIcons.style(this, new Notification.Builder(this, channel))
                .setContentTitle(localized.getString(R.string.app_name)).setContentText(localized.getString(R.string.notification_new_messages)).build());
        long retention = RetentionSettings.notificationValue(this);
        if (retention != AutoClear.NEVER)
            builder.setTimeoutAfter(Math.max(1, AutoClear.expiry(chat.latest(), retention) - System.currentTimeMillis()));
        if (NotificationLayoutSettings.REMOTE_VIEWS.equals(custom))
            builder.setCustomBigContentView(alignedContent(chat));
        Intent configureIntent = new Intent(this, MainActivity.class)
            .setAction(getPackageName() + ".CONFIGURE_CONVERSATION." + chat.id)
            .putExtra(ConversationShortcuts.EXTRA_CHAT, chat.id)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent configure = PendingIntent.getActivity(this, chat.id.hashCode() ^ 0x434f4e46,
            configureIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        // The button starts an activity so System UI closes the shade before LINE opens.
        PendingIntent openLine = OpenLineActivity.intent(this, chat.id, open);
        // Buttons appear in the order chosen in Notifications → Buttons on notifications.
        for (String action : NotificationActions.list(settings.getString(NotificationActions.KEY, null))) {
            if (NotificationActions.CONFIGURE.equals(action) && settings.getBoolean("notification_action_configure", true))
                builder.addAction(new Notification.Action.Builder(
                    R.drawable.ic_tune, localized.getString(R.string.configure_conversation), configure).build());
            if (NotificationActions.OPEN_LINE.equals(action) && settings.getBoolean("notification_action_open_line", true))
                builder.addAction(new Notification.Action.Builder(
                    R.drawable.ic_open_external, localized.getString(R.string.open_line), openLine).build());
        }
        // Publishing the shortcut before the notification is required for the
        // conversation avatar in System UI, including the collapsed template.
        if (timing != null) timing.shortcutStart = SystemClock.elapsedRealtimeNanos();
        String shortcutId = ConversationShortcuts.publish(this, chat, icon);
        if (timing != null) timing.shortcutEnd = SystemClock.elapsedRealtimeNanos();
        if (shortcutId != null) builder.setShortcutId(shortcutId);
        return builder.build();
    }
    void applyChatSettings(String id) {
        applyChatSettings(id, activeNotification(id));
    }
    private void applyChatSettings(String id, Notification existing) {
        if (!AppState.enabled(this, id) || AppState.muted(this, id)) {
            getSystemService(NotificationManager.class).cancel(id, 1);
            ConversationShortcuts.remove(this, id);
        } else if (existing != null) {
            String title = existing.extras.getString(VISIBLE_TITLE);
            if (title == null) title = text(existing.extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
            if (title.isEmpty()) title = text(existing.extras.getCharSequence(Notification.EXTRA_TITLE));
            boolean group = existing.extras.getBoolean(VISIBLE_GROUP, existing.extras.getBoolean("android.isGroupConversation"));
            MessageBuffer.Chat chat = notificationConversation(id, title, group, existing, null,
                System.currentTimeMillis(), RetentionSettings.notificationValue(this));
            if (chat.messages.isEmpty()) {
                getSystemService(NotificationManager.class).cancel(id, 1);
                ConversationShortcuts.remove(this, id);
            } else if (publish(chat, existing, false, null)) replaceOriginals(id);
        }
        if (AppState.muted(this, id)) {
            for (Map.Entry<String,String> entry : sources.entrySet()) if (entry.getValue().equals(id)) cancelNotification(entry.getKey());
        }
    }
    private void replaceOriginals(String id) {
        if (!AppState.prefs(this).getBoolean("replace", false) || !enhancedVisible(id)) return;
        try {
            StatusBarNotification[] active = getActiveNotifications();
            if (active == null) return;
            for (StatusBarNotification original : active)
                if (LINE_PACKAGE.equals(original.getPackageName()) && id.equals(sources.get(original.getKey())))
                    cancelNotification(original.getKey());
        } catch (SecurityException ignored) { }
    }
    void applyReplacementSetting() {
        if (!AppState.prefs(this).getBoolean("replace", false)
                || !AppState.prefs(this).getBoolean("master", true)) return;
        try {
            // Reconcile originals already present when the switch is enabled.
            // Reprocessing still requires a visible replacement before dismissal.
            StatusBarNotification[] active = getActiveNotifications();
            if (active == null) return;
            for (StatusBarNotification original : active)
                if (LINE_PACKAGE.equals(original.getPackageName())) onNotificationPosted(original);
        } catch (SecurityException ignored) { }
    }
    void applyLayoutSetting() { applySettings(true, Collections.emptySet()); }

    /** Only Android's existing notifications supply content. Also enforce mutes without a visible replacement. */
    void applySettings(boolean allVisible, Set<String> affected) {
        StatusBarNotification[] active = getSystemService(NotificationManager.class).getActiveNotifications();
        Set<String> remaining = new LinkedHashSet<>(affected);
        if (active != null) for (StatusBarNotification posted : active) {
            String id = posted.getTag();
            if (posted.getId() != 1 || id == null) continue;
            if (remaining.remove(id) || allVisible) applyChatSettings(id, posted.getNotification());
        }
        for (String id : remaining) applyChatSettings(id, null);
    }
    void applyRetentionSetting() {
        applyLayoutSetting();
        refreshAll();
    }
    void forgetConversation(String id) {
        Iterator<Map.Entry<String, String>> iterator = sources.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, String> source = iterator.next();
            if (id.equals(source.getValue())) { fallbackVersions.remove(source.getKey()); iterator.remove(); }
        }
    }
    void clearSession() {
        AppState.clearPreviews(this); AppState.LINKS.clear(); AvatarStore.clear(this); fallbackVersions.clear(); sources.clear();
        getSystemService(NotificationManager.class).cancelAll();
        ConversationShortcuts.clear(this);
    }
    static boolean notificationStillLive(Notification notification, long now, long retention) {
        long latest = notification.when;
        Parcelable[] saved = notification.extras.getParcelableArray(VISIBLE_MESSAGES);
        if (saved != null) for (Parcelable item : saved) if (item instanceof Bundle)
            latest = Math.max(latest, ((Bundle) item).getLong("time"));
        return AutoClear.live(latest, now, retention);
    }
    void refreshAll() {
        long now = System.currentTimeMillis();
        long retention = RetentionSettings.notificationValue(this);
        Set<String> live = AppState.buffer(this).liveIds(now, RetentionSettings.previewValue(this));
        // Expired previews also leave the saved file; nothing is written when none expired.
        AppState.savePreviews(this);
        // Android owns visible notification content across process restarts. Keep
        // those conversations live even though the process-local preview buffer
        // starts empty, and cancel only enhanced notifications that have expired.
        for (StatusBarNotification posted : getSystemService(NotificationManager.class).getActiveNotifications()) {
            if (posted.getId() != 1 || posted.getTag() == null
                    || !posted.getNotification().extras.containsKey(VISIBLE_MESSAGES)) continue;
            if (notificationStillLive(posted.getNotification(), now, retention)) live.add(posted.getTag());
            else getSystemService(NotificationManager.class).cancel(posted.getTag(), posted.getId());
        }
        ConversationShortcuts.retain(this, live);
        AppState.LINKS.keySet().retainAll(live);
        Set<String> pictures = new HashSet<>(live); pictures.addAll(AppState.configuredIds(this));
        AvatarStore.retain(this, pictures);
    }
}
