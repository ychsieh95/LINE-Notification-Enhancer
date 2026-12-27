package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.content.SharedPreferences;

final class BackupStorage {
    static ConversationBackup.Data snapshot(Context context, int sections) {
        ConversationBackup.Data data = new ConversationBackup.Data();
        SharedPreferences prefs = AppState.prefs(context);
        data.color = prefs.getString("color", "green");
        data.theme = prefs.getString("theme", "system");
        data.notificationLayout = NotificationLayoutSettings.value(context);
        data.customLayoutStyle = NotificationLayoutSettings.customStyle(context);
        data.language = prefs.getString("language", "system");
        data.process = prefs.getBoolean("master", true); data.replace = prefs.getBoolean("replace", false);
        data.configureAction = prefs.getBoolean("notification_action_configure", true);
        data.openLineAction = prefs.getBoolean("notification_action_open_line", true);
        data.actionOrder = NotificationActions.validOrDefault(prefs.getString(NotificationActions.KEY, NotificationActions.DEFAULT));
        data.appIcon = AppIconSettings.icon(context); data.appIconColor = AppIconSettings.color(context);
        data.previewAutoClearMs = RetentionSettings.previewValue(context);
        data.notificationAutoClearMs = RetentionSettings.notificationValue(context);
        data.localPreviewStorage = PreviewStorage.local(context);
        data.duplicateMessageWindowMs = DuplicateMessageSettings.value(context);
        data.messageLimit = MessageLimitSettings.value(context);
        data.dateTimeFormat = TimestampFormatter.style(context);
        data.modeIconStyle = ModeIcons.style(context);
        data.modeIconPosition = ModeIcons.position(context);
        data.modeMenuMotion = ModeIcons.menuMotion(context);
        data.swipeRight = RowGestures.swipeOrDefault(prefs.getString(RowGestures.SWIPE_RIGHT_KEY, null), RowGestures.SWIPE_RIGHT_DEFAULT);
        data.swipeLeft = RowGestures.swipeOrDefault(prefs.getString(RowGestures.SWIPE_LEFT_KEY, null), RowGestures.SWIPE_LEFT_DEFAULT);
        data.longPress = RowGestures.longPressOrDefault(prefs.getString(RowGestures.LONG_PRESS_KEY, null));
        data.shortButtons = prefs.getBoolean(RowGestures.SHORT_BUTTONS_KEY, false);
        data.deleteUndo = prefs.getBoolean(RowGestures.DELETE_UNDO_KEY, RowGestures.DELETE_UNDO_DEFAULT);
        data.callPopups = CallAlerts.enabled(context); data.callFullScreen = CallAlerts.fullScreenChosen(context);
        data.callButtonOrder = CallAlerts.buttonOrder(context); data.callGesture = CallAlerts.gesture(context);
        data.stickerImages = StickerImages.enabled(context);
        int sort = prefs.getInt(MainActivity.SORT_KEY, 0);
        data.conversationSort = sort < 0 || sort > ConversationBackup.MAX_CONVERSATION_SORT ? 0 : sort;
        data.oldestMessageFirst = prefs.getInt(MainActivity.MESSAGE_SORT_KEY, 1) != 0;
        data.allowScreenshots = prefs.getBoolean(ScreenshotSettings.KEY, true);
        data.screenshotHint = prefs.getBoolean(ScreenshotSettings.HINT_KEY, true);
        for (MessageBuffer.Chat chat : AppState.conversations(context, System.currentTimeMillis())) {
            ConversationBackup.Entry entry = new ConversationBackup.Entry(chat);
            entry.configured = true;
            entry.enabled = AppState.enabled(context, chat.id); entry.mode = AppState.notificationMode(context, chat.id);
            entry.muteUntil = prefs.getLong("mute:" + chat.id, 0);
            entry.pinned = AppState.pinned(context, chat.id);
            entry.hidden = AppState.hidden(context, chat.id);
            int premute = prefs.getInt("premute:" + chat.id, -1);
            entry.premute = premute == AppState.MODE_POPUP || premute == AppState.MODE_NO_POPUP ? premute : -1;
            data.entries.add(entry);
        }
        return ConversationBackup.select(data, sections);
    }
    static void merge(Context context, ConversationBackup.Data data) {
        long now = System.currentTimeMillis();
        SharedPreferences.Editor edit = AppState.prefs(context).edit();
        boolean appSettings = (data.sections & ConversationBackup.APP_SETTINGS) != 0;
        boolean conversationSettings = (data.sections & ConversationBackup.CONVERSATION_SETTINGS) != 0;
        boolean storageChanged = appSettings && data.hasPreviewStorage && data.localPreviewStorage != PreviewStorage.local(context);
        if (storageChanged) AppState.buffer(context); // Load existing previews before switching storage modes.
        if (appSettings) edit.putString("language", data.language).putBoolean("master", data.process)
            .putBoolean("replace", data.replace);
        if (appSettings && data.hasActionSwitches()) edit.putBoolean("notification_action_configure", data.configureAction)
            .putBoolean("notification_action_open_line", data.openLineAction);
        if (appSettings && data.hasAppIcon()) edit.putInt("app_icon", data.appIcon).putString("app_icon_color", data.appIconColor)
            .putInt(AppIconSettings.ORDER_VERSION_KEY, AppIconSettings.ORDER_VERSION);
        if (appSettings && data.hasAutoClear) edit.putLong(RetentionSettings.PREVIEW_KEY, data.previewAutoClearMs)
            .putLong(RetentionSettings.NOTIFICATION_KEY, data.notificationAutoClearMs);
        if (appSettings && data.hasPreviewStorage) edit.putBoolean(PreviewStorage.KEY, data.localPreviewStorage);
        if (appSettings && data.hasDuplicateMessageWindow)
            edit.putInt(DuplicateMessageSettings.KEY, data.duplicateMessageWindowMs);
        if (appSettings && data.hasMessageLimit) edit.putInt(MessageLimitSettings.KEY, data.messageLimit)
            .putString(TimestampFormatter.KEY, data.dateTimeFormat);
        if (appSettings && data.hasModeIconStyle) edit.putString(ModeIcons.KEY, data.modeIconStyle)
            .putString(ModeIcons.POSITION_KEY, data.modeIconPosition);
        if (appSettings && data.hasModeMenuMotion) edit.putString(ModeMenuMotions.KEY, data.modeMenuMotion);
        if (appSettings && data.hasActionOrder) edit.putString(NotificationActions.KEY, data.actionOrder);
        if (appSettings && data.hasRowGestures) edit.putString(RowGestures.SWIPE_RIGHT_KEY, data.swipeRight)
            .putString(RowGestures.SWIPE_LEFT_KEY, data.swipeLeft).putString(RowGestures.LONG_PRESS_KEY, data.longPress)
            .putBoolean(RowGestures.SHORT_BUTTONS_KEY, data.shortButtons).putBoolean(RowGestures.DELETE_UNDO_KEY, data.deleteUndo);
        if (appSettings && data.hasCallStickerSortScreenshot) edit.putBoolean(CallAlerts.PREF, data.callPopups)
            .putString(CallAlerts.LOCK_SCREEN_PREF, data.callFullScreen ? CallAlerts.LOCK_FULL_SCREEN : CallAlerts.LOCK_NOTIFICATION)
            .putString(CallAlerts.BUTTON_ORDER_PREF, data.callButtonOrder)
            .putBoolean(StickerImages.KEY, data.stickerImages)
            .putInt(MainActivity.SORT_KEY, data.conversationSort)
            .putInt(MainActivity.MESSAGE_SORT_KEY, data.oldestMessageFirst ? 1 : 0)
            .putBoolean(ScreenshotSettings.KEY, data.allowScreenshots).putBoolean(ScreenshotSettings.HINT_KEY, data.screenshotHint);
        if (appSettings && data.hasCallGesture) edit.putString(CallAlerts.GESTURE_PREF, data.callGesture);
        if (appSettings && data.color != null) edit.putString("color", data.color);
        if (appSettings && data.theme != null) edit.putString("theme", data.theme);
        if (appSettings && data.notificationLayout != null)
            edit.putString("notification_layout", data.notificationLayout);
        if (appSettings && data.customLayoutStyle != null)
            edit.putString("custom_layout_style", data.customLayoutStyle);
        java.util.Set<String> affected = new java.util.LinkedHashSet<>();
        for (ConversationBackup.Entry entry : data.entries) {
            MessageBuffer.Chat chat = entry.chat;
            if (conversationSettings && entry.configured) {
                edit.putString("title:" + chat.id, chat.title).putBoolean("group:" + chat.id, chat.group)
                    .putBoolean("enabled:" + chat.id, entry.enabled).putInt("mode:" + chat.id, entry.mode)
                    .putLong("mute:" + chat.id, entry.muteUntil);
                if (data.hasPins()) {
                    if (entry.pinned) edit.putBoolean("pinned:" + chat.id, true); else edit.remove("pinned:" + chat.id);
                }
                if (data.hasHidden()) {
                    if (entry.hidden) edit.putBoolean("hidden:" + chat.id, true); else edit.remove("hidden:" + chat.id);
                }
                if (data.hasPremute()) {
                    if (entry.premute >= 0) edit.putInt("premute:" + chat.id, entry.premute); else edit.remove("premute:" + chat.id);
                }
                affected.add(chat.id);
            }
        }
        edit.apply();
        // Turning Sticker images off deletes the cached images, as the switch does.
        if (appSettings && data.hasCallStickerSortScreenshot && !data.stickerImages) StickerImages.clear(context);
        long previewRetention = appSettings && data.hasAutoClear
            ? data.previewAutoClearMs : RetentionSettings.previewValue(context);
        ConversationBackup.mergeMessages(data, AppState.buffer(context), now, previewRetention);
        if (storageChanged) {
            PreviewStorage.settingChanged(context, AppState.BUFFER, now, previewRetention);
            AvatarStore.settingChanged(context);
        } else AppState.savePreviews(context);
        // Apply the icon first so the service can refresh all presentation settings in one pass.
        LineNotificationService service = LineNotificationService.instance;
        boolean processing = AppState.prefs(context).getBoolean("master", true);
        if (appSettings && data.hasAppIcon()) AppIconSettings.apply(context, processing && service == null);
        if (appSettings && service != null) service.createChannel();
        if (appSettings && !processing) MainActivity.withdrawNotifications(context);
        else if (processing && service != null && (appSettings || !affected.isEmpty()))
            service.applySettings(appSettings, affected);
        if (appSettings && service != null) service.refreshAll();
        context.sendBroadcast(new android.content.Intent(context.getPackageName() + ".UPDATED").setPackage(context.getPackageName()));
    }
}
