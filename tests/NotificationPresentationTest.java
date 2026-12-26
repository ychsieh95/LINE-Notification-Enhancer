package cc.holey.linenotificationenhancer;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import java.util.List;

/** Dependency-free device regression checks. No LINE messages are read or changed. */
public final class NotificationPresentationTest extends Instrumentation {
    private static final String ID = "notification-presentation-test";
    private static final String TITLE = "Avatar layout check";
    private boolean preview, cleanup, longMessage;
    private String previewLayout, previewStyle;

    @Override public void onCreate(Bundle args) {
        preview = "true".equals(args.getString("preview"));
        cleanup = "true".equals(args.getString("cleanup"));
        longMessage = "true".equals(args.getString("long"));
        previewLayout = args.getString("layout", NotificationLayoutSettings.NATIVE);
        previewStyle = args.getString("style");
        start();
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            runOnMainSync(() -> {
                Context context = getTargetContext();
                NotificationManager manager = context.getSystemService(NotificationManager.class);
                manager.cancel(ID, 1);
                ConversationShortcuts.remove(context, ID);
                if (cleanup) return;
                long now = System.currentTimeMillis();
                checkConversationIdentity(context, now);
                if (android.os.Build.VERSION.SDK_INT < 28) {
                    // Android 8 cannot render the Person-based native layout, but
                    // it must still exercise the API-26 structured-message path.
                    checkCompatibilityParsing(now);
                    checkRestartRetention(now);
                    return;
                }
                android.content.SharedPreferences prefs = AppState.prefs(context);
                String originalLayout = prefs.getString("notification_layout", NotificationLayoutSettings.NATIVE);
                prefs.edit().putString("notification_layout", NotificationLayoutSettings.NATIVE).commit();
                try {
                manager.createNotificationChannel(new NotificationChannel(LineNotificationService.CHANNEL,
                    "Conversations", NotificationManager.IMPORTANCE_LOW));
                Bitmap bitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bitmap);
                canvas.drawColor(Color.rgb(0, 130, 190));
                Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                paint.setColor(Color.WHITE); paint.setTextSize(128); paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("A", 96, 142, paint);
                Icon icon = Icon.createWithBitmap(bitmap);
                MessageBuffer.Chat chat = new MessageBuffer.Chat(ID, TITLE, false);
                chat.messages.add(new MessageBuffer.Message(TITLE, "Earlier test message", now - 1000));
                chat.messages.add(new MessageBuffer.Message(TITLE, "Latest test message", now));
                LineNotificationService service = new LineNotificationService();
                service.attachBaseContext(context);
                service.createChannel();
                PendingIntent open = PendingIntent.getActivity(context, 12345,
                    new Intent(context, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
                Notification notification = service.conversationNotification(chat, icon, open);
                MessageBuffer.Chat groupTitle = new MessageBuffer.Chat(ID + "-group", "Group", true);
                groupTitle.messages.add(new MessageBuffer.Message("Cole", "Group title check", now));
                Notification groupTitleNotification = service.conversationNotification(groupTitle, icon, open);
                check("Group".contentEquals(groupTitleNotification.extras.getCharSequence(
                    Notification.EXTRA_CONVERSATION_TITLE)), "Group conversation title missing");
                check(notification.getSmallIcon() != null
                        && notification.getSmallIcon().getResId() == NotificationIcons.resource(context),
                    "Status bar does not use the applied monochrome notification icon");
                checkActionLanguage(context, service, chat, icon, open);
                checkLayouts(context, service, chat, icon, open);
                checkNoTruncatedHint(context, service, icon, open, now);
                checkVisibleMessages(service, chat, notification, icon, open, now);
                checkCompatibilityParsing(now);
                checkModes(context, service, chat, icon, open);
                checkResetControls(context, service, chat, icon, open);
                checkSavedConversations(context, now);
                checkAvatarStorage(context, icon);
                checkQueuedPictures(context, icon);
                checkGroupPictures(service, context, icon);
                checkChatTypes();
                check(TITLE.contentEquals(notification.extras.getCharSequence(Notification.EXTRA_TITLE)), "Contact title missing");
                check(notification.extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE) == null,
                    "Direct chat was labeled as a group conversation");
                check(notification.contentView == null && notification.bigContentView == null, "Custom template overrides system avatar");
                List<Notification.MessagingStyle.Message> messages = LineNotificationService.messagesFromBundles(
                    notification.extras.getParcelableArray(Notification.EXTRA_MESSAGES));
                check(messages.size() == 2, "Message history missing");
                check(messages.get(1).getSenderPerson().getIcon() != null, "Sender avatar missing");
                String shortcutId = notification.getShortcutId();
                check(shortcutId != null, "Notification not linked to published conversation");
                ShortcutInfo shortcut = context.getSystemService(ShortcutManager.class).getShortcuts(
                    ShortcutManager.FLAG_MATCH_DYNAMIC | ShortcutManager.FLAG_MATCH_CACHED).stream()
                    .filter(s -> shortcutId.equals(s.getId())).findFirst().orElse(null);
                check(shortcut != null, "Published shortcut missing");
                check(TITLE.contentEquals(shortcut.getShortLabel()), "Shortcut title incorrect");
                checkShortcutReuse(context, chat, icon);
                // After the shortcut checks, since the periodic cleanup removes shortcuts of unlisted conversations.
                checkPreviewSaving(context, service, now);
                // Last, since pausing withdraws the app's notifications and shortcuts.
                checkPauseKeepsPreviews(context, icon, now);
                if (preview) {
                    MessageBuffer.Chat shown = chat;
                    if (NotificationLayoutSettings.ALIGNED.equals(previewLayout)) {
                        shown = new MessageBuffer.Chat(ID, "MTK_理財社_股票組", true);
                        shown.messages.add(new MessageBuffer.Message("Cole", "沒事的", now - 1000));
                        shown.messages.add(new MessageBuffer.Message("Cole", "搞不好明天又暴跌", now));
                        prefs.edit().putString("notification_layout", NotificationLayoutSettings.ALIGNED).commit();
                        if (previewStyle != null) prefs.edit().putString("custom_layout_style", previewStyle).commit();
                    }
                    if (longMessage) {
                        MessageBuffer.Chat cut = new MessageBuffer.Chat(ID, shown.title, shown.group);
                        cut.messages.addAll(shown.messages);
                        cut.messages.add(new MessageBuffer.Message(shown.messages.get(0).sender, longText(), now + 1));
                        shown = cut;
                        // Also keep it in the app so the conversation view can be checked.
                        for (MessageBuffer.Message message : cut.messages)
                            AppState.buffer(context).add(ID, cut.title, cut.group, message, now + 1, AutoClear.NEVER);
                        PreviewStorage.save(context, AppState.buffer(context), now + 1, RetentionSettings.previewValue(context));
                    }
                    manager.notify(ID, 1, service.conversationNotification(shown, icon, open));
                } else ConversationShortcuts.remove(context, ID);
                } finally {
                    prefs.edit().putString("notification_layout", originalLayout).commit();
                }
            });
            result.putString("stream", android.os.Build.VERSION.SDK_INT < 28
                ? "PASS: Android 8 structured-message compatibility, source identity isolation, and restart retention\n"
                : "PASS: native and aligned layouts, source identity isolation and migration, visible notification append, dismissal, duplicate suppression, metadata fallback, button order, shortcut reuse and invalidation, queued avatar writes, group member pictures, LINE chat types, avatar storage, preview saving and expiry, previews kept while paused, notification modes, cut-off messages without hints, saved empty conversations, scoped deletion\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable failure) {
            result.putString("stream", "FAIL: " + failure + "\n");
            finish(Activity.RESULT_CANCELED, result);
        }
    }

    /** Turning processing off keeps conversations, previews, and avatars; only Clear all previews removes them. */
    private static void checkPauseKeepsPreviews(Context context, Icon icon, long now) {
        android.content.SharedPreferences prefs = AppState.prefs(context);
        boolean originalProcessing = prefs.getBoolean("master", true), originalLocal = PreviewStorage.local(context);
        String id = ID + "-paused";
        try {
            prefs.edit().putBoolean(PreviewStorage.KEY, true).commit();
            AppState.buffer(context).add(id, "Paused test conversation", false,
                new MessageBuffer.Message("Rin", "Still here after pausing", now), now, 0);
            AppState.savePreviews(context);
            AvatarStore.remember(context, id, icon);
            awaitPictures();
            ControlCenterActivity.setProcessing(context, false);
            check(!prefs.getBoolean("master", true), "Processing did not turn off");
            MessageBuffer.Chat kept = AppState.conversations(context, now).stream().filter(c -> c.id.equals(id)).findFirst().orElse(null);
            check(kept != null && !kept.messages.isEmpty() && "Still here after pausing".equals(kept.messages.get(kept.messages.size() - 1).text),
                "Turning processing off cleared the previews");
            check(AvatarStore.stored(context, id), "Turning processing off removed the conversation's picture");
            ControlCenterActivity.setProcessing(context, true);
            check(prefs.getBoolean("master", false), "Processing did not turn back on");
        } finally {
            AppState.deleteConversation(context, id);
            prefs.edit().putBoolean("master", originalProcessing).putBoolean(PreviewStorage.KEY, originalLocal).commit();
        }
    }

    /**
     * A one-to-one chat or OpenChat uses LINE's picture. A group has no picture of its own; it keeps each
     * member's picture for their messages, kept and removed with the conversation.
     */
    private static void checkGroupPictures(LineNotificationService service, Context context, Icon otherIcon) {
        Bitmap face = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
        new Canvas(face).drawColor(Color.rgb(220, 90, 60));
        Icon member = Icon.createWithBitmap(face);
        Person sender = new Person.Builder().setName("Cole").setIcon(member).build();
        Notification.MessagingStyle.Message latest = new Notification.MessagingStyle.Message("Picture check", 1, sender);
        Notification.MessagingStyle style = new Notification.MessagingStyle(sender).addMessage(latest);
        Notification large = new Notification.Builder(context, LineNotificationService.CHANNEL)
            .setSmallIcon(android.R.drawable.sym_def_app_icon).setLargeIcon(otherIcon).setStyle(style).build();
        check(service.conversationIcon(large, large.extras, latest) == large.getLargeIcon(),
            "One-to-one chat or OpenChat lost LINE's large icon");
        Notification noPicture = new Notification.Builder(context, LineNotificationService.CHANNEL)
            .setSmallIcon(android.R.drawable.sym_def_app_icon).setStyle(style).build();
        check(service.conversationIcon(noPicture, noPicture.extras, latest) == member,
            "One-to-one chat without a large icon ignored the sender's picture");
        noPicture.extras.putParcelable("android.conversationIcon", otherIcon);
        check(service.conversationIcon(noPicture, noPicture.extras, latest) == otherIcon,
            "Android's conversation icon was ignored");
        // LINE posts OpenChat messages as plain text whose large icon is the OpenChat's own picture.
        Notification openChat = new Notification.Builder(context, LineNotificationService.CHANNEL)
            .setSmallIcon(android.R.drawable.sym_def_app_icon).setLargeIcon(otherIcon)
            .setContentTitle("Cole").setSubText("Fictional OpenChat").setContentText("OpenChat picture check")
            .setStyle(new Notification.BigTextStyle().bigText("OpenChat picture check")).build();
        openChat.extras.putBoolean(LineNotificationService.LINE_OPENCHAT, true);
        check(LineNotificationService.lineOpenChat(openChat.extras, true)
                && service.conversationIcon(openChat, openChat.extras, null) == openChat.getLargeIcon(),
            "OpenChat lost its own picture");
        check(LineNotificationService.senderIcon(latest) == member, "Group member's picture was not read");
        check(LineNotificationService.senderIcon(null) == null, "OpenChat message without a sender had a picture");

        android.content.SharedPreferences prefs = AppState.prefs(context);
        boolean originalLocal = PreviewStorage.local(context);
        String originalLayout = prefs.getString("notification_layout", null);
        String group = ID + "-group-pictures", other = ID + "-group-other";
        String cole = AvatarStore.sender(group, "Cole"), dana = AvatarStore.sender(group, "Dana");
        try {
            prefs.edit().putBoolean(PreviewStorage.KEY, true).commit();
            AvatarStore.remember(context, cole, member);
            AvatarStore.remember(context, AvatarStore.sender(other, "Cole"), member);
            awaitPictures();
            check(AvatarStore.stored(context, cole) && AvatarStore.bitmap(context, cole) != null, "Member's picture was not kept");
            check(AvatarStore.bitmap(context, group) == null, "Member's picture became the group's picture");
            check(AvatarStore.bitmap(context, dana) == null, "Member without a picture got another member's");
            AvatarStore.forgetPicture(context, group);
            check(AvatarStore.stored(context, cole), "Forgetting the group's picture removed a member's picture");
            AvatarStore.dropMemory();
            check(AvatarStore.bitmap(context, cole) != null, "Member's picture did not reload after restart");

            MessageBuffer.Chat chat = new MessageBuffer.Chat(group, "Fictional group", true);
            chat.messages.add(new MessageBuffer.Message("Cole", "Member picture check", 1));
            chat.messages.add(new MessageBuffer.Message("Dana", "No picture check", 2));
            prefs.edit().putString("notification_layout", NotificationLayoutSettings.NATIVE).commit();
            PendingIntent open = PendingIntent.getActivity(context, 12346,
                new Intent(context, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
            Notification posted = service.conversationNotification(chat, null, open);
            List<Notification.MessagingStyle.Message> shown = LineNotificationService.messagesFromBundles(
                posted.extras.getParcelableArray(Notification.EXTRA_MESSAGES));
            check(shown.size() == 2 && shown.get(0).getSenderPerson().getIcon() != null,
                "Group notification lost the member's picture");
            check(shown.get(1).getSenderPerson().getIcon() == null, "Member without a picture got one");
            check(posted.getLargeIcon() != null, "Group without a picture did not show its initial");

            AvatarStore.retain(context, java.util.Collections.singleton(group));
            check(AvatarStore.stored(context, cole), "Listed group's member picture was removed");
            check(!AvatarStore.stored(context, AvatarStore.sender(other, "Cole")), "Unlisted group's member picture was kept");
            AvatarStore.forget(context, group);
            check(!AvatarStore.stored(context, cole) && AvatarStore.bitmap(context, cole) == null,
                "Removed group kept its member's picture");
        } finally {
            AvatarStore.forget(context, group);
            AvatarStore.forget(context, other);
            context.getSystemService(NotificationManager.class).cancel(group, 1);
            android.content.SharedPreferences.Editor restore = prefs.edit().putBoolean(PreviewStorage.KEY, originalLocal);
            if (originalLayout == null) restore.remove("notification_layout"); else restore.putString("notification_layout", originalLayout);
            restore.commit();
        }
    }

    /** LINE's own extras decide whether a chat is one-to-one, a group, or an OpenChat, as seen on LINE's notifications. */
    private static void checkChatTypes() {
        check(chatType("u0123456789abcdef", false) == Boolean.FALSE, "One-to-one chat was read as a group");
        check(chatType("c0123456789abcdef", false) == Boolean.TRUE, "Group was not read as a group");
        check(chatType("r0123456789abcdef", false) == Boolean.TRUE, "Multi-person chat was not read as a group");
        check(chatType("m0123456789abcdef", false) == Boolean.TRUE, "OpenChat was not read as a group");
        check(chatType(null, true) == Boolean.TRUE, "OpenChat flag was ignored");
        check(chatType(null, false) == null, "Notification without LINE's chat type did not fall back");
        check(chatType("x0123456789abcdef", false) == null, "Unknown chat type did not fall back");
        // Only an OpenChat keeps LINE's picture as its own; a group's is the latest sender's.
        check(openChat("m0123456789abcdef", false, true), "OpenChat identifier was not read as an OpenChat");
        check(openChat(null, true, true), "OpenChat flag was not read as an OpenChat");
        check(!openChat("c0123456789abcdef", false, true), "Group was read as an OpenChat");
        check(!openChat("u0123456789abcdef", false, false), "One-to-one chat was read as an OpenChat");
        check(openChat(null, false, true), "Plain-text group notification without LINE's chat type was not an OpenChat");
    }

    private static boolean openChat(String id, boolean flag, boolean group) {
        Bundle extras = new Bundle();
        if (id != null) extras.putString(LineNotificationService.LINE_CHAT_ID, id);
        if (flag) extras.putBoolean(LineNotificationService.LINE_OPENCHAT, true);
        return LineNotificationService.lineOpenChat(extras, group);
    }

    private static Boolean chatType(String id, boolean openChat) {
        Bundle extras = new Bundle();
        if (id != null) extras.putString(LineNotificationService.LINE_CHAT_ID, id);
        if (openChat) extras.putBoolean(LineNotificationService.LINE_OPENCHAT, true);
        return LineNotificationService.lineGroup(extras);
    }

    /** The saved preview file is rewritten only when previews change, and the periodic cleanup removes expired text from it. */
    private static void checkPreviewSaving(Context context, LineNotificationService service, long now) {
        android.content.SharedPreferences prefs = AppState.prefs(context);
        boolean originalLocal = PreviewStorage.local(context);
        long originalRetention = RetentionSettings.previewValue(context);
        int originalLimit = MessageLimitSettings.value(context);
        List<MessageBuffer.Chat> original = AppState.buffer(context).snapshot(now, originalRetention);
        java.io.File file = new java.io.File(context.getFilesDir(), "message-previews");
        String id = ID + "-saving", expired = "Expired fictional preview", kept = "Recent fictional preview";
        try {
            prefs.edit().putBoolean(PreviewStorage.KEY, true).putLong(RetentionSettings.PREVIEW_KEY, AutoClear.NEVER)
                .putInt(MessageLimitSettings.KEY, MessageBuffer.UNLIMITED_MESSAGES).commit();
            AppState.buffer(context).add(id, "Saving check", false,
                new MessageBuffer.Message("Rin", expired, now - 31 * AutoClear.DAY), now, AutoClear.NEVER);
            AppState.buffer(context).add(id, "Saving check", false, new MessageBuffer.Message("Rin", kept, now), now, AutoClear.NEVER);
            AppState.savePreviews(context);
            check(contains(file, expired) && contains(file, kept), "New previews were not saved");
            check(file.setLastModified(1_000_000_000_000L), "Could not mark the preview file");
            long marked = file.lastModified();
            AppState.conversations(context, now);
            service.refreshAll();
            check(file.lastModified() == marked, "Unchanged previews were written again");
            prefs.edit().putLong(RetentionSettings.PREVIEW_KEY, 30 * AutoClear.DAY).commit();
            service.refreshAll();
            check(!contains(file, expired), "Periodic cleanup left expired text in the preview file");
            check(contains(file, kept), "Periodic cleanup removed a recent preview from the file");
            check(file.delete(), "Could not delete the preview file");
            AppState.savePreviews(context);
            check(contains(file, kept), "A missing preview file was not written again");
            // Apply the global limit to the fixture alone, then restore the original snapshot below.
            AppState.BUFFER.clear();
            AppState.buffer(context).add(id, "Saving check", false, new MessageBuffer.Message("Rin", expired, now - 1), now, 0);
            AppState.buffer(context).add(id, "Saving check", false, new MessageBuffer.Message("Rin", kept, now), now, 0);
            AppState.savePreviews(context);
            MessageLimitSettings.apply(context, 1);
            check(!contains(file, expired) && contains(file, kept), "Lowering the limit left old text on disk");
            MessageLimitSettings.apply(context, 100);
            check(!contains(file, expired), "Raising the limit restored old text");
            checkStickerCleanup(context);
        } finally {
            prefs.edit().putLong(RetentionSettings.PREVIEW_KEY, originalRetention)
                .putInt(MessageLimitSettings.KEY, originalLimit).commit();
            AppState.BUFFER.clear();
            for (MessageBuffer.Chat chat : original) for (MessageBuffer.Message message : chat.messages)
                AppState.buffer(context).add(chat.id, chat.title, chat.group, message, now, originalRetention);
            AppState.deleteConversation(context, id);
            prefs.edit().putBoolean(PreviewStorage.KEY, originalLocal).commit();
            if (!originalLocal) PreviewStorage.delete(context);
        }
    }

    private static void checkStickerCleanup(Context context) {
        Context isolated = new android.content.ContextWrapper(context) {
            @Override public java.io.File getCacheDir() { return new java.io.File(context.getCacheDir(), "cleanup-test"); }
        };
        java.io.File directory = StickerImages.directory(isolated);
        java.io.File marker = new java.io.File(directory, "fictional.png");
        try {
            check(directory.isDirectory() || directory.mkdirs(), "Cannot create test cache");
            java.nio.file.Files.write(marker.toPath(), new byte[] {1});
            AppState.clearPreviews(isolated);
            check(!marker.exists(), "Clearing previews without a listener left cached stickers");
        } catch (java.io.IOException failure) { throw new AssertionError(failure); }
        finally { marker.delete(); directory.delete(); isolated.getCacheDir().delete(); }
    }

    private static boolean contains(java.io.File file, String text) {
        try {
            return new String(java.nio.file.Files.readAllBytes(file.toPath()), java.nio.charset.StandardCharsets.UTF_8).contains(text);
        } catch (java.io.IOException failure) { throw new AssertionError("Could not read the preview file", failure); }
    }

    /** Conversation pictures follow Preview storage: saved on device, reloaded after a restart, and removed with it. */
    private static ShortcutInfo dynamicShortcut(Context context, String id) {
        return context.getSystemService(ShortcutManager.class).getShortcuts(ShortcutManager.FLAG_MATCH_DYNAMIC)
            .stream().filter(s -> id.equals(s.getId())).findFirst().orElseThrow(() -> new AssertionError("Missing shortcut"));
    }

    private static void checkShortcutReuse(Context context, MessageBuffer.Chat chat, Icon icon) {
        String id = ConversationShortcuts.publish(context, chat, icon);
        ShortcutInfo original = dynamicShortcut(context, id);
        android.os.SystemClock.sleep(5);
        check(id.equals(ConversationShortcuts.publish(context, chat, icon))
                && dynamicShortcut(context, id).getLastChangedTimestamp() == original.getLastChangedTimestamp(),
            "Unchanged shortcut was republished");
        Bitmap changed = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        changed.eraseColor(Color.GREEN);
        Icon replacement = Icon.createWithBitmap(changed);
        ConversationShortcuts.publish(context, chat, replacement);
        check(dynamicShortcut(context, id).getLastChangedTimestamp() > original.getLastChangedTimestamp(),
            "Changed avatar did not refresh shortcut");
        MessageBuffer.Chat renamed = new MessageBuffer.Chat(chat.id, "New test name", false);
        ConversationShortcuts.publish(context, renamed, replacement);
        check(renamed.title.contentEquals(dynamicShortcut(context, id).getShortLabel()), "Shortcut kept the old name");
        context.getSystemService(ShortcutManager.class).removeDynamicShortcuts(java.util.Collections.singletonList(id));
        ConversationShortcuts.publish(context, renamed, replacement);
        check(renamed.title.contentEquals(dynamicShortcut(context, id).getShortLabel()), "Removed shortcut was not restored");
        ConversationShortcuts.publish(context, chat, icon);
    }

    private static void awaitPictures() {
        try {
            AvatarStore.WRITER.submit(() -> {}).get(5, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception failure) { throw new AssertionError("Avatar writes stalled", failure); }
    }

    private static void checkQueuedPictures(Context context, Icon icon) {
        android.content.SharedPreferences prefs = AppState.prefs(context);
        boolean local = PreviewStorage.local(context);
        String id = ID + "-queued";
        try {
            for (boolean remove : new boolean[]{true, false}) {
                prefs.edit().putBoolean(PreviewStorage.KEY, true).commit();
                java.util.concurrent.CountDownLatch gate = new java.util.concurrent.CountDownLatch(1);
                AvatarStore.WRITER.execute(() -> {
                    try { gate.await(5, java.util.concurrent.TimeUnit.SECONDS); }
                    catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
                });
                try {
                    AvatarStore.remember(context, id, icon);
                    check(AvatarStore.bitmap(context, id) != null && !AvatarStore.stored(context, id),
                        "Notification waited for avatar storage");
                    if (remove) AvatarStore.forget(context, id);
                    else {
                        prefs.edit().putBoolean(PreviewStorage.KEY, false).commit();
                        AvatarStore.settingChanged(context);
                    }
                } finally { gate.countDown(); }
                awaitPictures();
                check(!AvatarStore.stored(context, id), "Queued avatar restored a removed file");
            }
        } finally {
            AvatarStore.forget(context, id);
            prefs.edit().putBoolean(PreviewStorage.KEY, local).commit();
            AvatarStore.settingChanged(context);
        }
    }

    private static void checkAvatarStorage(Context context, Icon icon) {
        android.content.SharedPreferences prefs = AppState.prefs(context);
        boolean originalLocal = PreviewStorage.local(context);
        String kept = ID + "-picture-kept", dropped = ID + "-picture-dropped";
        try {
            prefs.edit().putBoolean(PreviewStorage.KEY, true).commit();
            AvatarStore.remember(context, kept, icon);
            AvatarStore.remember(context, dropped, icon);
            awaitPictures();
            check(AvatarStore.stored(context, kept) && AvatarStore.stored(context, dropped), "On-device picture was not saved");
            java.io.File picture = new java.io.File(new java.io.File(context.getFilesDir(), "conversation-pictures"),
                AppState.hash(kept) + ".png");
            check(picture.setLastModified(1_000_000_000_000L), "Could not mark the picture");
            long marked = picture.lastModified();
            AvatarStore.remember(context, kept, icon);
            awaitPictures();
            check(picture.lastModified() == marked, "The same avatar was written twice");
            AvatarStore.dropMemory();
            Bitmap reloaded = AvatarStore.bitmap(context, kept);
            check(reloaded != null, "Saved picture did not reload after restart");
            check(reloaded.getWidth() == reloaded.getHeight() && reloaded.getWidth() > 0 && reloaded.getWidth() <= 192,
                "Saved picture has the wrong size: " + reloaded.getWidth() + "x" + reloaded.getHeight());
            check(AvatarStore.icon(context, kept) != null, "Saved picture is not available to notifications");

            prefs.edit().putBoolean(PreviewStorage.KEY, false).commit();
            AvatarStore.settingChanged(context);
            check(!AvatarStore.stored(context, kept) && !AvatarStore.stored(context, dropped), "Memory only kept stored pictures");
            check(AvatarStore.bitmap(context, kept) != null, "Memory only lost the in-memory picture");
            AvatarStore.dropMemory();
            check(AvatarStore.bitmap(context, kept) == null, "Memory-only picture survived a restart");

            prefs.edit().putBoolean(PreviewStorage.KEY, true).commit();
            AvatarStore.remember(context, kept, icon);
            AvatarStore.remember(context, dropped, icon);
            awaitPictures();
            AvatarStore.retain(context, java.util.Collections.singleton(kept));
            check(AvatarStore.stored(context, kept) && !AvatarStore.stored(context, dropped), "Picture of an unlisted conversation was kept");
            check(AvatarStore.bitmap(context, dropped) == null, "Unlisted conversation's picture stayed in memory");
            AvatarStore.forget(context, kept);
            check(!AvatarStore.stored(context, kept) && AvatarStore.bitmap(context, kept) == null, "Removed conversation kept its picture");
        } finally {
            AvatarStore.forget(context, kept);
            AvatarStore.forget(context, dropped);
            prefs.edit().putBoolean(PreviewStorage.KEY, originalLocal).commit();
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @SuppressWarnings("deprecation")
    private static void checkConversationIdentity(Context context, long now) {
        Notification first = new Notification.Builder(context, LineNotificationService.CHANNEL)
            .setSmallIcon(R.drawable.ic_chat).setContentTitle("Same title").build();
        Notification second = new Notification.Builder(context, LineNotificationService.CHANNEL)
            .setSmallIcon(R.drawable.ic_chat).setContentTitle("Same title").build();
        android.service.notification.StatusBarNotification firstPosted =
            new android.service.notification.StatusBarNotification("jp.naver.line.android", "jp.naver.line.android",
                7, "conversation-a", 1, 1, 0, first, android.os.Process.myUserHandle(), now);
        android.service.notification.StatusBarNotification secondPosted =
            new android.service.notification.StatusBarNotification("jp.naver.line.android", "jp.naver.line.android",
                7, "conversation-b", 1, 1, 0, second, android.os.Process.myUserHandle(), now);
        String firstId = AppState.hash(LineNotificationService.sourceIdentity(firstPosted));
        String secondId = AppState.hash(LineNotificationService.sourceIdentity(secondPosted));
        check(!firstId.equals(secondId), "Same-titled source notifications share an identity");
        android.content.SharedPreferences prefs = AppState.prefs(context);
        String legacyId = AppState.hash("conversation-name:Same title");
        try {
            prefs.edit().putBoolean("enabled:" + legacyId, false)
                .putInt("mode:" + legacyId, AppState.MODE_NO_POPUP).commit();
            AppState.migrateLegacyConversation(context, legacyId, firstId, "Same title", false);
            check(!AppState.enabled(context, firstId)
                    && AppState.notificationMode(context, firstId) == AppState.MODE_NO_POPUP,
                "Legacy conversation controls were not migrated");
            check(!AppState.configured(context, legacyId), "Ambiguous legacy identity remains configured");
        } finally {
            AppState.deleteConversation(context, legacyId);
            AppState.deleteConversation(context, firstId);
            AppState.deleteConversation(context, secondId);
        }
    }

    private static void checkActionLanguage(Context context, LineNotificationService service,
            MessageBuffer.Chat chat, Icon icon, PendingIntent open) {
        android.content.SharedPreferences prefs = AppState.prefs(context);
        boolean hadLanguage = prefs.contains("language");
        String original = prefs.getString("language", "en-US");
        boolean hadConfigure = prefs.contains("notification_action_configure");
        boolean originalConfigure = prefs.getBoolean("notification_action_configure", true);
        boolean hadOpen = prefs.contains("notification_action_open_line");
        boolean originalOpen = prefs.getBoolean("notification_action_open_line", true);
        String originalOrder = prefs.getString(NotificationActions.KEY, null);
        try {
            prefs.edit().putBoolean("notification_action_configure", true)
                .putBoolean("notification_action_open_line", true).remove(NotificationActions.KEY).commit();
            for (String language : new String[] {"en-US", "zh-TW"}) {
                prefs.edit().putString("language", language).commit();
                Notification notification = service.conversationNotification(chat, icon, open);
                Notification.Action[] actions = notification.actions;
                Context localized = AppState.localized(context);
                check(actions != null && actions.length == 2, "Notification actions missing");
                check(localized.getString(R.string.configure_conversation).contentEquals(actions[0].title),
                    "Configure action ignored app language: " + language);
                check(localized.getString(R.string.open_line).contentEquals(actions[1].title),
                    "Open LINE action ignored app language: " + language);
            }
            prefs.edit().putString("language", "en-US").putString(NotificationActions.KEY, "open_line,configure").commit();
            Notification reordered = service.conversationNotification(chat, icon, open);
            check(reordered.actions != null && reordered.actions.length == 2
                && AppState.localized(context).getString(R.string.open_line).contentEquals(reordered.actions[0].title)
                && AppState.localized(context).getString(R.string.configure_conversation).contentEquals(reordered.actions[1].title),
                "Notification buttons ignored the chosen order");
            prefs.edit().putString(NotificationActions.KEY, "bogus").commit();
            Notification fallback = service.conversationNotification(chat, icon, open);
            check(AppState.localized(context).getString(R.string.configure_conversation).contentEquals(fallback.actions[0].title),
                "An invalid button order did not fall back to the default");
            prefs.edit().remove(NotificationActions.KEY).putBoolean("notification_action_configure", false).commit();
            Notification openOnly = service.conversationNotification(chat, icon, open);
            check(openOnly.actions != null && openOnly.actions.length == 1
                && AppState.localized(context).getString(R.string.open_line).contentEquals(openOnly.actions[0].title),
                "Configure action cannot be hidden independently");
            prefs.edit().putBoolean("notification_action_open_line", false).commit();
            Notification noActions = service.conversationNotification(chat, icon, open);
            check(noActions.actions == null || noActions.actions.length == 0,
                "Notification actions cannot both be hidden");
        } finally {
            android.content.SharedPreferences.Editor restore = prefs.edit();
            if (hadLanguage) restore.putString("language", original); else restore.remove("language");
            if (hadConfigure) restore.putBoolean("notification_action_configure", originalConfigure);
            else restore.remove("notification_action_configure");
            if (hadOpen) restore.putBoolean("notification_action_open_line", originalOpen);
            else restore.remove("notification_action_open_line");
            if (originalOrder != null) restore.putString(NotificationActions.KEY, originalOrder);
            else restore.remove(NotificationActions.KEY);
            restore.commit();
        }
    }

    private static void checkLayouts(Context context, LineNotificationService service,
            MessageBuffer.Chat chat, Icon icon, PendingIntent open) {
        android.content.SharedPreferences prefs = AppState.prefs(context);
        String original = prefs.getString("notification_layout", NotificationLayoutSettings.NATIVE);
        String originalCustom = prefs.getString("custom_layout_style", NotificationLayoutSettings.BIG_TEXT);
        try {
            prefs.edit().putString("notification_layout", NotificationLayoutSettings.ALIGNED)
                .putString("custom_layout_style", NotificationLayoutSettings.BIG_TEXT).commit();
            Notification bigText = service.conversationNotification(chat, icon, open);
            check(bigText.bigContentView == null
                && bigText.extras.getCharSequence(Notification.EXTRA_BIG_TEXT) != null,
                "BigTextStyle renderer missing");
            prefs.edit().putString("custom_layout_style", NotificationLayoutSettings.INBOX).commit();
            Notification inbox = service.conversationNotification(chat, icon, open);
            check(inbox.bigContentView == null
                && inbox.extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES) != null,
                "InboxStyle renderer missing");
            prefs.edit().putString("custom_layout_style", NotificationLayoutSettings.REMOTE_VIEWS).commit();
            Notification aligned = service.conversationNotification(chat, icon, open);
            check(aligned.contentView == null && aligned.bigContentView != null,
                "Aligned expanded custom view missing");
            check(aligned.bigContentView.getLayoutId() == R.layout.notification_aligned_expanded,
                "Aligned expanded custom view uses the wrong layout");
            check(aligned.getLargeIcon() != null, "Aligned style lost conversation image");
            check(aligned.extras.getParcelableArray(Notification.EXTRA_MESSAGES) == null,
                "Aligned style retained sender-avatar rows");
            check(aligned.getShortcutId() != null, "Aligned style lost conversation shortcut");
            MessageBuffer.Chat group = new MessageBuffer.Chat(ID, "Group", true);
            group.messages.add(new MessageBuffer.Message("Cole", "Bold sender check", System.currentTimeMillis()));
            Notification groupNotification = service.conversationNotification(group, icon, open);
            android.view.View expanded = groupNotification.bigContentView.apply(context, null);
            android.widget.TextView sender = expanded.findViewById(R.id.aligned_sender);
            check(sender != null && "Cole".contentEquals(sender.getText()), "Aligned sender row is missing");
            check(sender.getTypeface() != null && sender.getTypeface().isBold(),
                "Aligned sender TextView is not bold");
        } finally {
            prefs.edit().putString("notification_layout", original)
                .putString("custom_layout_style", originalCustom).commit();
        }
    }

    /** Fictional text exactly as long as the part of a message LINE keeps. */
    private static String longText() {
        StringBuilder text = new StringBuilder();
        for (int i = 1; text.length() < TruncatedMessages.LIMIT; i++) text.append(String.format(java.util.Locale.ROOT, "%03d ", i));
        return text.substring(0, TruncatedMessages.LIMIT);
    }

    /** The hint for a message LINE cut short belongs to the conversation view only, never a notification. */
    private static void checkNoTruncatedHint(Context context, LineNotificationService service, Icon icon,
            PendingIntent open, long now) {
        String hint = context.getString(R.string.message_truncated_hint);
        MessageBuffer.Chat chat = new MessageBuffer.Chat(ID, "Group", true);
        chat.messages.add(new MessageBuffer.Message("Cole", longText(), now - 1000));
        chat.messages.add(new MessageBuffer.Message("Dana", "Reply after it", now));
        List<Notification.MessagingStyle.Message> messages = LineNotificationService.messagesFromBundles(
            service.conversationNotification(chat, icon, open).extras.getParcelableArray(Notification.EXTRA_MESSAGES));
        check(longText().contentEquals(messages.get(messages.size() - 2).getText()),
            "Native layout changed a cut-off message");
        android.content.SharedPreferences prefs = AppState.prefs(context);
        String original = prefs.getString("notification_layout", NotificationLayoutSettings.NATIVE);
        String originalCustom = prefs.getString("custom_layout_style", NotificationLayoutSettings.BIG_TEXT);
        try {
            prefs.edit().putString("notification_layout", NotificationLayoutSettings.ALIGNED)
                .putString("custom_layout_style", NotificationLayoutSettings.BIG_TEXT).commit();
            check(!service.conversationNotification(chat, icon, open).extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                .toString().contains(hint), "Standard text layout shows the truncated-message hint");
            prefs.edit().putString("custom_layout_style", NotificationLayoutSettings.INBOX).commit();
            for (CharSequence line : service.conversationNotification(chat, icon, open).extras
                    .getCharSequenceArray(Notification.EXTRA_TEXT_LINES))
                check(!hint.contentEquals(line), "Message list layout shows the truncated-message hint");
            prefs.edit().putString("custom_layout_style", NotificationLayoutSettings.REMOTE_VIEWS).commit();
            android.view.View expanded = service.conversationNotification(chat, icon, open).bigContentView.apply(context, null);
            java.util.ArrayList<android.view.View> rows = new java.util.ArrayList<>();
            expanded.findViewsWithText(rows, hint, android.view.View.FIND_VIEWS_WITH_TEXT);
            check(rows.isEmpty(), "Bold sender names layout shows the truncated-message hint");
        } finally {
            prefs.edit().putString("notification_layout", original)
                .putString("custom_layout_style", originalCustom).commit();
        }
    }

    private static void checkSavedConversations(Context context, long now) {
        String savedId = ID + "-saved", peerId = ID + "-peer";
        try {
            MessageBuffer.Chat saved = new MessageBuffer.Chat(savedId, "Saved test conversation", true);
            MessageBuffer.Chat peer = new MessageBuffer.Chat(peerId, "Unrelated saved conversation", false);
            AppState.rememberConversation(context, saved);
            AppState.setNotificationMode(context, savedId, AppState.MODE_NO_POPUP);
            AppState.prefs(context).edit().putBoolean("enabled:" + savedId, false).putLong("mute:" + savedId, now + 60000).commit();
            AppState.rememberConversation(context, peer);
            AppState.setNotificationMode(context, peerId, AppState.MODE_MUTE);
            MessageBuffer.Chat restored = AppState.conversations(context, now).stream()
                .filter(c -> c.id.equals(savedId)).findFirst().orElse(null);
            check(restored != null && restored.messages.isEmpty(), "Configured conversation disappears without history");
            check(saved.title.equals(restored.title) && restored.group, "Saved name or conversation type lost");
            check(!AppState.enabled(context, savedId), "Empty conversation lost configuration");
            AppState.setPinned(context, saved, true);
            check(AppState.pinned(context, savedId) && !AppState.pinned(context, peerId), "Pin did not apply to only its conversation");
            // Swipe to mute remembers the mode and unmuting returns to it.
            AppState.setNotificationMode(context, savedId, AppState.MODE_NO_POPUP);
            check(AppState.toggleMute(context, saved) && AppState.muted(context, savedId), "Swipe mute did not mute");
            check(AppState.prefs(context).getInt("premute:" + savedId, -1) == AppState.MODE_NO_POPUP, "Mute did not remember the mode");
            check(!AppState.toggleMute(context, saved) && AppState.notificationMode(context, savedId) == AppState.MODE_NO_POPUP
                && !AppState.prefs(context).contains("premute:" + savedId), "Unmute did not return to the earlier mode");
            check(AppState.notificationMode(context, peerId) == AppState.MODE_MUTE, "Mute toggled another conversation");
            // A timed mute keeps the mode and unmutes without changing it.
            AppState.muteUntil(context, saved, System.currentTimeMillis() + 60000);
            check(AppState.muted(context, savedId) && AppState.notificationMode(context, savedId) == AppState.MODE_NO_POPUP
                && AppState.mutedUntil(context, savedId) > 0, "Timed mute did not mute while keeping the mode");
            check(!AppState.toggleMute(context, saved) && !AppState.muted(context, savedId)
                && AppState.notificationMode(context, savedId) == AppState.MODE_NO_POPUP && !AppState.prefs(context).contains("mute:" + savedId),
                "Unmuting a timed mute changed the mode or left the mute");
            // Enhancement turns off and on; clearing previews keeps settings and the listing.
            AppState.setEnabled(context, saved, false);
            check(!AppState.enabled(context, savedId), "Turning enhancement off did not stick");
            AppState.setEnabled(context, saved, true);
            AppState.BUFFER.add(savedId, saved.title, true, new MessageBuffer.Message("Fictional sender", "Fictional preview", now), now, AutoClear.NEVER);
            AppState.clearConversationPreviews(context, savedId);
            check(AppState.conversations(context, now).stream().anyMatch(c -> c.id.equals(savedId) && c.messages.isEmpty())
                && AppState.notificationMode(context, savedId) == AppState.MODE_NO_POPUP && AppState.enabled(context, savedId),
                "Clearing previews lost the conversation or its settings");
            AppState.toggleMute(context, saved);
            AppState.LINKS.put(savedId, PendingIntent.getActivity(context, 23456,
                new Intent(context, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
            AppState.deleteConversation(context, savedId);
            check(AppState.conversations(context, now).stream().noneMatch(c -> c.id.equals(savedId)), "Deleted saved conversation still listed");
            check(AppState.enabled(context, savedId) && AppState.notificationMode(context, savedId) == AppState.MODE_POPUP
                && !AppState.muted(context, savedId), "Delete did not reset all conversation controls");
            for (String prefix : new String[] {"enabled:", "mode:", "mute:", "premute:", "pinned:", "title:", "group:"})
                check(!AppState.prefs(context).contains(prefix + savedId), "Deleted metadata remains: " + prefix);
            AppState.setPinned(context, saved, true);
            check(AppState.conversations(context, now).stream().anyMatch(c -> c.id.equals(savedId) && c.title.equals(saved.title)),
                "Pinned conversation without other settings is hidden");
            AppState.setPinned(context, saved, false);
            check(!AppState.prefs(context).contains("pinned:" + savedId), "Unpinning left the pin saved");
            check(!AppState.LINKS.containsKey(savedId), "Deleted conversation link remains");
            check(AppState.notificationMode(context, peerId) == AppState.MODE_MUTE, "Delete affected another conversation");
            AppState.setNotificationMode(context, savedId, AppState.MODE_NO_POPUP);
            check(AppState.conversations(context, now).stream().anyMatch(c -> c.id.equals(savedId)), "Older configuration without saved name is hidden");
        } finally {
            AppState.deleteConversation(context, savedId);
            AppState.deleteConversation(context, peerId);
        }
    }

    private static void checkVisibleMessages(LineNotificationService service, MessageBuffer.Chat recorded,
            Notification existing, Icon icon, PendingIntent open, long now) {
        MessageBuffer.Message incoming = new MessageBuffer.Message(TITLE, "New incoming message", now + 1);
        MessageBuffer.Chat appended = LineNotificationService.notificationConversation(ID, TITLE, false, existing, incoming, now, AutoClear.NEVER);
        check(appended.messages.size() == 3, "Existing notification messages were not retained");
        check("Earlier test message".equals(appended.messages.get(0).text), "Visible earlier message lost");
        check("New incoming message".equals(appended.messages.get(2).text), "New message not appended");
        Notification updated = service.conversationNotification(appended, icon, open);
        MessageBuffer.Chat duplicate = LineNotificationService.notificationConversation(ID, TITLE, false, updated, incoming, now, AutoClear.NEVER);
        check(duplicate.messages.size() == 3, "Same incoming message appended twice");
        MessageBuffer.Chat repeatedText = LineNotificationService.notificationConversation(ID, TITLE, false, updated,
            new MessageBuffer.Message(TITLE, incoming.text, now + 2), now, AutoClear.NEVER);
        check(repeatedText.messages.size() == 4, "Distinct repeated message lost");
        MessageBuffer.Chat lineRetry = LineNotificationService.notificationConversation(ID, TITLE, false, updated,
            new MessageBuffer.Message(TITLE, incoming.text, now + 14), now, AutoClear.NEVER, 50);
        check(lineRetry.messages.size() == 3, "LINE retry inside configured window was displayed twice");
        // The app's recorded chat still has its earlier messages. A missing
        // active notification must nevertheless start with only the new one.
        check(recorded.messages.size() == 2, "Fixture changed");
        MessageBuffer.Chat fresh = LineNotificationService.notificationConversation(ID, TITLE, false, null, incoming, now, AutoClear.NEVER);
        check(fresh.messages.size() == 1 && fresh.messages.get(0) == incoming, "Dismissed history restored");
        MessageBuffer.Chat modeChange = LineNotificationService.notificationConversation(ID, TITLE, false, updated, null, now, AutoClear.NEVER);
        check(modeChange.messages.size() == 3, "Mode change replaced visible messages");
        Notification textFallback = updated.clone();
        textFallback.extras.remove(Notification.EXTRA_MESSAGES);
        MessageBuffer.Chat fallback = LineNotificationService.notificationConversation(ID, TITLE, false, textFallback, incoming, now, AutoClear.NEVER);
        check(fallback.messages.size() == 3, "Notification metadata fallback lost or duplicated messages");
        Notification legacy = new Notification.Builder(service, LineNotificationService.CHANNEL)
            .setSmallIcon(R.drawable.ic_chat)
            .setStyle(new Notification.MessagingStyle(new Person.Builder().setName("Self").build())
                .addMessage("Visible legacy message", now, new Person.Builder().setName(TITLE).build())).build();
        MessageBuffer.Chat migrated = LineNotificationService.notificationConversation(ID, TITLE, false, legacy, incoming, now, AutoClear.NEVER);
        check(migrated.messages.size() == 2, "Existing native notification did not migrate");
        Notification legacyText = new Notification.Builder(service, LineNotificationService.CHANNEL)
            .setSmallIcon(R.drawable.ic_chat).setWhen(now)
            .setStyle(new Notification.BigTextStyle().bigText("Visible text notification")).build();
        MessageBuffer.Chat textMigrated = LineNotificationService.notificationConversation(ID, TITLE, false, legacyText, incoming, now, AutoClear.NEVER);
        check(textMigrated.messages.size() == 2 && "Visible text notification".equals(textMigrated.messages.get(0).text),
            "Existing expanded text notification did not migrate");
        MessageBuffer.Chat expired = LineNotificationService.notificationConversation(ID, TITLE, false, existing, incoming,
            now + AutoClear.DAY + 1, AutoClear.DAY);
        check(expired.messages.size() == 1, "Expired visible messages retained");
        check(LineNotificationService.notificationStillLive(updated, now, AutoClear.DAY), "Fresh notification considered expired");
        check(!LineNotificationService.notificationStillLive(updated, now + AutoClear.DAY + 1, AutoClear.DAY),
            "Expired notification considered live after restart");
    }

    private static void checkCompatibilityParsing(long now) {
        Bundle valid = new Bundle();
        valid.putCharSequence("text", "Structured message"); valid.putLong("time", now);
        valid.putCharSequence("sender", TITLE);
        Bundle malformed = new Bundle(); malformed.putCharSequence("text", "Missing timestamp");
        List<Notification.MessagingStyle.Message> messages = LineNotificationService.messagesFromBundles(
            new android.os.Parcelable[] {valid, malformed});
        check(messages.size() == 1, "Compatible structured-message parser accepted malformed data");
        check("Structured message".contentEquals(messages.get(0).getText()), "Structured message text lost");
        check(TITLE.contentEquals(messages.get(0).getSender()), "Structured message sender lost");
    }

    private static void checkRestartRetention(long now) {
        Bundle visible = new Bundle(); visible.putString("text", "Visible message"); visible.putLong("time", now);
        Notification notification = new Notification(); notification.when = now;
        notification.extras.putParcelableArray(LineNotificationService.VISIBLE_MESSAGES,
            new android.os.Parcelable[] {visible});
        check(LineNotificationService.notificationStillLive(notification, now + AutoClear.DAY + 1, AutoClear.NEVER),
            "Disabled auto-clear expired notification");
        check(LineNotificationService.notificationStillLive(notification, now, AutoClear.DAY), "Fresh notification considered expired");
        check(!LineNotificationService.notificationStillLive(notification, now + AutoClear.DAY + 1, AutoClear.DAY),
            "Expired notification considered live after restart");
    }

    private static void checkModes(Context context, LineNotificationService service,
            MessageBuffer.Chat chat, Icon icon, PendingIntent open) {
        android.content.SharedPreferences prefs = AppState.prefs(context);
        // This ID is reserved for synthetic test data; do not touch real chats.
        prefs.edit().remove("mode:" + ID).remove("mute:" + ID).commit();
        try {
            check(AppState.notificationMode(context, ID) == AppState.MODE_POPUP, "Default mode is not pop-up");
            check(!AppState.muted(context, ID), "New conversation is muted");
            Notification popup = service.conversationNotification(chat, icon, open);
            check(LineNotificationService.POPUP_CHANNEL.equals(popup.getChannelId()), "Wrong pop-up channel");
            check((popup.flags & Notification.FLAG_ONLY_ALERT_ONCE) == 0, "Subsequent messages cannot alert");
            check(popup.getChannelId().equals(popup.publicVersion.getChannelId()), "Public notification uses wrong channel");
            AppState.setNotificationMode(context, ID, AppState.MODE_NO_POPUP);
            check(AppState.prefs(context).getInt("mode:" + ID, -1) == AppState.MODE_NO_POPUP, "Mode not saved");
            check(!AppState.muted(context, ID), "No-pop-up mode incorrectly mutes all notifications");
            Notification quiet = service.conversationNotification(chat, icon, open);
            check(LineNotificationService.CHANNEL.equals(quiet.getChannelId()), "Wrong no-pop-up channel");
            check(quiet.getChannelId().equals(quiet.publicVersion.getChannelId()), "Quiet public notification uses wrong channel");
            AppState.setNotificationMode(context, ID, AppState.MODE_MUTE);
            check(AppState.muted(context, ID), "Persistent mute not applied");
            AppState.setNotificationMode(context, ID, AppState.MODE_POPUP);
            prefs.edit().putLong("mute:" + ID, System.currentTimeMillis() + 60000).commit();
            check(AppState.muted(context, ID), "Existing temporary mute not respected");
            AppState.setNotificationMode(context, ID, AppState.MODE_POPUP);
            check(!AppState.muted(context, ID), "Selecting pop-ups does not clear temporary mute");
            prefs.edit().putInt("mode:" + ID, 99).commit();
            check(AppState.notificationMode(context, ID) == AppState.MODE_POPUP, "Invalid mode does not use default");
        } finally {
            prefs.edit().remove("mode:" + ID).remove("mute:" + ID).commit();
        }
    }

    /** Android posts notifications asynchronously, so wait for the test's notification to appear on the channel. */
    private static Notification awaitChannel(NotificationManager manager, String channel) {
        for (int attempt = 0; attempt < 100; attempt++) {
            for (android.service.notification.StatusBarNotification posted : manager.getActiveNotifications())
                if (ID.equals(posted.getTag()) && posted.getId() == 1 && channel.equals(posted.getNotification().getChannelId()))
                    return posted.getNotification();
            android.os.SystemClock.sleep(50);
        }
        return null;
    }

    private static void checkResetControls(Context context, LineNotificationService service,
            MessageBuffer.Chat chat, Icon icon, PendingIntent open) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        android.content.SharedPreferences prefs = AppState.prefs(context);
        prefs.edit().putInt("mode:" + ID, AppState.MODE_NO_POPUP).putBoolean("hidden:" + ID, true).commit();
        try {
            manager.notify(ID, 1, service.conversationNotification(chat, icon, open));
            check(awaitChannel(manager, LineNotificationService.CHANNEL) != null, "Notification without pop-ups did not appear");
            MainActivity.resetChatControls(context, service, java.util.Arrays.asList(
                "enabled:" + ID, "mode:" + ID, "mute:" + ID, "hidden:" + ID, "title:" + ID, "group:" + ID));
            check(awaitChannel(manager, LineNotificationService.POPUP_CHANNEL) != null,
                "Reset controls did not refresh the visible notification channel");
            check(!prefs.contains("mode:" + ID), "Reset controls retained the saved notification mode");
            prefs.edit().putInt("mode:" + ID, AppState.MODE_NO_POPUP).commit();
            service.applySettings(true, java.util.Collections.singleton(ID));
            Notification updated = awaitChannel(manager, LineNotificationService.CHANNEL);
            check(updated != null && (updated.flags & Notification.FLAG_ONLY_ALERT_ONCE) != 0 && updated.when == chat.latest(),
                "Combined import changed the message time or did not refresh the channel quietly");
            prefs.edit().remove("mode:" + ID).commit();
            check(!AppState.hidden(context, ID) && !AppState.configured(context, ID), "Reset controls left the conversation hidden");
        } finally {
            manager.cancel(ID, 1);
            prefs.edit().remove("enabled:" + ID).remove("mode:" + ID).remove("mute:" + ID).remove("hidden:" + ID)
                .remove("title:" + ID).remove("group:" + ID).commit();
        }
    }
}
