package cc.holey.linenotificationenhancer;

import java.io.IOException;
import java.util.Arrays;

public final class ConversationBackupTest {
    private static final long NOW = 1_800_000_000_000L;
    public static void main(String[] args) throws Exception {
        ConversationBackup.Data data = new ConversationBackup.Data();
        data.language = "zh-TW"; data.theme = "dark"; data.color = "blue";
        data.notificationLayout = "aligned";
        data.customLayoutStyle = "inbox";
        data.process = false; data.replace = true; data.configureAction = false; data.openLineAction = false;
        data.appIcon = 3; data.appIconColor = "blue";
        data.previewAutoClearMs = 7 * AutoClear.DAY;
        data.notificationAutoClearMs = 30 * AutoClear.DAY;
        data.localPreviewStorage = true;
        data.duplicateMessageWindowMs = 73;
        data.messageLimit = 250;
        data.dateTimeFormat = TimestampStyles.ISO;
        data.modeIconStyle = ModeIconStyles.EYE;
        data.modeIconPosition = ModeIconPositions.BEFORE_NAME;
        data.modeMenuMotion = ModeMenuMotions.STAY;
        data.actionOrder = "open_line,configure";
        data.swipeRight = RowGestures.ACTIONS; data.swipeLeft = RowGestures.NONE; data.longPress = RowGestures.ACTIONS;
        data.shortButtons = true; data.deleteUndo = true;
        data.callPopups = true; data.callFullScreen = false; data.callButtonOrder = "AID"; data.stickerImages = true;
        data.callGesture = CallRules.GESTURE_CENTER;
        data.conversationSort = 2; data.oldestMessageFirst = false; data.allowScreenshots = false; data.screenshotHint = false;
        MessageBuffer.Chat chat = new MessageBuffer.Chat("a".repeat(64), "測試聊天室 🐱", true);
        chat.messages.add(new MessageBuffer.Message("小明", "你好\n<>&\u0000🐱", NOW));
        chat.messages.add(new MessageBuffer.Message("小明", "expired", NOW - AutoClear.DAY));
        ConversationBackup.Entry entry = new ConversationBackup.Entry(chat);
        entry.configured = true; entry.enabled = false; entry.mode = 1; entry.muteUntil = NOW + 60000; entry.pinned = true; entry.hidden = true; entry.premute = 1;
        data.entries.add(entry);
        ConversationBackup.Entry empty = new ConversationBackup.Entry(new MessageBuffer.Chat("b".repeat(64), "Saved without history", false));
        empty.configured = true; empty.mode = 2; data.entries.add(empty);
        byte[] bytes = ConversationBackup.encode(data);
        ConversationBackup.Data decoded = ConversationBackup.decode(bytes);
        assert decoded.language.equals("zh-TW") && !decoded.process && decoded.replace;
        ConversationBackup.Entry restored = decoded.entries.get(0);
        assert restored.chat.title.equals(chat.title) && restored.chat.group;
        assert restored.configured && !restored.enabled && restored.mode == 1 && restored.muteUntil == entry.muteUntil;
        assert restored.pinned && !decoded.entries.get(1).pinned : "Pins round-trip";
        assert restored.hidden && !decoded.entries.get(1).hidden : "Hidden conversations round-trip in v19";
        assert restored.chat.messages.get(0).text.equals(chat.messages.get(0).text) : "Unicode and control characters round trip";
        assert decoded.entries.get(1).configured && decoded.entries.get(1).chat.messages.isEmpty();
        assert decoded.sections == ConversationBackup.ALL;
        assert decoded.theme.equals("dark");
        assert decoded.color.equals("blue");
        assert decoded.notificationLayout.equals("aligned");
        assert decoded.customLayoutStyle.equals("inbox");
        assert !decoded.configureAction && !decoded.openLineAction;
        assert decoded.appIcon == 3 && decoded.appIconColor.equals("blue");
        assert decoded.previewAutoClearMs == 7 * AutoClear.DAY
            && decoded.notificationAutoClearMs == 30 * AutoClear.DAY && decoded.hasAutoClear;
        assert decoded.localPreviewStorage && decoded.hasPreviewStorage;
        assert decoded.duplicateMessageWindowMs == 73 && decoded.hasDuplicateMessageWindow;
        assert decoded.messageLimit == 250 && decoded.hasMessageLimit && decoded.dateTimeFormat.equals(TimestampStyles.ISO);
        assert decoded.modeIconStyle.equals(ModeIconStyles.EYE) && decoded.hasModeIconStyle
            && decoded.modeIconPosition.equals(ModeIconPositions.BEFORE_NAME);
        assert decoded.modeMenuMotion.equals(ModeMenuMotions.STAY) && decoded.hasModeMenuMotion;
        assert decoded.actionOrder.equals("open_line,configure") && decoded.hasActionOrder : "Button order round-trips in v16";
        assert decoded.swipeRight.equals(RowGestures.ACTIONS) && decoded.swipeLeft.equals(RowGestures.NONE)
            && decoded.longPress.equals(RowGestures.ACTIONS) && decoded.hasRowGestures : "Swipe and long press actions round-trip in v18";
        assert decoded.shortButtons && decoded.deleteUndo : "Short-swipe buttons and Undo round-trip in v18";
        assert decoded.entries.get(0).premute == 1 && decoded.entries.get(1).premute == -1
            : "Remembered modes round-trip in v18";
        int gestureBytes = 4 + RowGestures.ACTIONS.length() + 4 + RowGestures.NONE.length() + 4 + RowGestures.ACTIONS.length()
            + 2 + data.entries.size();
        checkCallStickerSortScreenshot(decoded);
        // Six switches, the sort order, and the call button order with its length.
        int addedBytes = 6 + 4 + 4 + data.callButtonOrder.length();
        byte[] v20 = Arrays.copyOf(bytes, bytes.length - 4 - data.callGesture.length()); v20[7] = 20;
        ConversationBackup.Data older = ConversationBackup.decode(v20);
        checkCallStickerSortScreenshot(older);
        assert decoded.hasCallGesture && decoded.callGesture.equals("center") && !older.hasCallGesture && older.callGesture.equals("up")
            && !ConversationBackup.select(older, ConversationBackup.APP_SETTINGS).hasCallGesture
            : "The call button gesture round-trips in v21, and v20 files leave it unchanged";
        byte[] v19 = Arrays.copyOf(v20, v20.length - addedBytes); v19[7] = 19;
        ConversationBackup.Data before = ConversationBackup.decode(v19);
        assert !before.hasCallStickerSortScreenshot && before.entries.get(0).hidden && !before.callPopups && !before.stickerImages
            && !ConversationBackup.select(before, ConversationBackup.APP_SETTINGS).hasCallStickerSortScreenshot
            : "v19 files leave the call, sticker image, sort, and screenshot settings unchanged";
        byte[] v18 = Arrays.copyOf(v19, v19.length - data.entries.size()); v18[7] = 18;
        ConversationBackup.Data unhidden = ConversationBackup.decode(v18);
        assert !unhidden.entries.get(0).hidden && unhidden.entries.get(0).pinned && unhidden.hasRowGestures
            : "v18 files import with every conversation shown";
        byte[] v17 = Arrays.copyOf(v18, v18.length - gestureBytes); v17[7] = 17;
        ConversationBackup.Data old = ConversationBackup.decode(v17);
        assert !old.hasRowGestures && old.swipeRight.equals(RowGestures.SWIPE_RIGHT_DEFAULT)
            && old.swipeLeft.equals(RowGestures.SWIPE_LEFT_DEFAULT) && old.longPress.equals(RowGestures.LONG_PRESS_DEFAULT)
            && old.entries.get(0).pinned && !old.shortButtons && old.deleteUndo == RowGestures.DELETE_UNDO_DEFAULT && old.entries.get(0).premute == -1
            : "v17 files keep pins and use the default gestures";
        byte[] v16 = Arrays.copyOf(v17, v17.length - data.entries.size()); v16[7] = 16;
        assert !ConversationBackup.decode(v16).entries.get(0).pinned
            && ConversationBackup.decode(v16).actionOrder.equals("open_line,configure") : "v16 files import unpinned";
        byte[] v15 = Arrays.copyOf(v16, v16.length - 4 - "open_line,configure".length()); v15[7] = 15;
        assert !ConversationBackup.decode(v15).hasActionOrder
            && ConversationBackup.decode(v15).actionOrder.equals(NotificationActions.DEFAULT)
            && ConversationBackup.decode(v15).modeMenuMotion.equals(ModeMenuMotions.STAY) : "v15 files use the default button order";
        byte[] v14 = Arrays.copyOf(v15, v15.length - 4 - ModeMenuMotions.STAY.length()); v14[7] = 14;
        assert !ConversationBackup.decode(v14).hasModeMenuMotion
            && ConversationBackup.decode(v14).modeMenuMotion.equals(ModeMenuMotions.DEFAULT)
            && ConversationBackup.decode(v14).modeIconPosition.equals(ModeIconPositions.BEFORE_NAME);
        byte[] v13 = Arrays.copyOf(v14, v14.length - 4 - ModeIconStyles.EYE.length()
            - 4 - ModeIconPositions.BEFORE_NAME.length()); v13[7] = 13;
        assert !ConversationBackup.decode(v13).hasModeIconStyle
            && ConversationBackup.decode(v13).modeIconStyle.equals(ModeIconStyles.DEFAULT)
            && ConversationBackup.decode(v13).modeIconPosition.equals(ModeIconPositions.DEFAULT)
            && ConversationBackup.decode(v13).dateTimeFormat.equals(TimestampStyles.ISO);
        byte[] v12 = Arrays.copyOf(v13, v13.length - 4 - 4 - TimestampStyles.ISO.length()); v12[7] = 12;
        assert !ConversationBackup.decode(v12).hasMessageLimit
            && ConversationBackup.decode(v12).messageLimit == MessageBuffer.DEFAULT_MESSAGE_LIMIT
            && ConversationBackup.decode(v12).dateTimeFormat.equals(TimestampStyles.DEFAULT);
        byte[] v11 = Arrays.copyOf(v12, v12.length - 4); v11[7] = 11;
        assert !ConversationBackup.decode(v11).hasDuplicateMessageWindow;
        byte[] v10 = Arrays.copyOf(v11, v11.length - 1); v10[7] = 10;
        assert !ConversationBackup.decode(v10).hasPreviewStorage;
        byte[] v9 = Arrays.copyOf(v10, v10.length - 16); v9[7] = 9;
        assert !ConversationBackup.decode(v9).hasAutoClear;
        byte[] v8 = v9.clone(); v8[7] = 8;
        assert ConversationBackup.decode(v8).appIcon == 4
            : "Version 8 icon numbering was not migrated";
        byte[] v7 = Arrays.copyOf(v8, v8.length - 12); v7[7] = 7;
        assert ConversationBackup.decode(v7).appIcon == 1 && ConversationBackup.decode(v7).appIconColor.equals("green");
        byte[] v6 = Arrays.copyOf(v7, v7.length - 2); v6[7] = 6;
        assert ConversationBackup.decode(v6).configureAction && ConversationBackup.decode(v6).openLineAction;
        ConversationBackup.Data early = ConversationBackup.select(ConversationBackup.decode(v6), ConversationBackup.ALL);
        assert !early.hasActionSwitches() && !early.hasAppIcon() && !early.hasPins() && !early.hasPremute() && !early.hasHidden();
        assert ConversationBackup.decode(v7).hasActionSwitches() && !ConversationBackup.decode(v7).hasAppIcon();
        assert ConversationBackup.decode(v8).hasAppIcon();
        assert !ConversationBackup.select(ConversationBackup.decode(v16), ConversationBackup.CONVERSATION_SETTINGS).hasPins();
        assert old.hasPins() && !old.hasPremute() && !old.hasHidden();
        assert unhidden.hasPremute() && !unhidden.hasHidden() && before.hasHidden();
        byte[] v5 = Arrays.copyOf(v6, v6.length - 9); v5[7] = 5;
        assert ConversationBackup.decode(v5).customLayoutStyle == null
            && ConversationBackup.decode(v5).notificationLayout.equals("aligned");
        byte[] v4 = Arrays.copyOf(v5, v5.length - 11); v4[7] = 4;
        assert ConversationBackup.decode(v4).notificationLayout == null && ConversationBackup.decode(v4).color.equals("blue");
        byte[] v3 = Arrays.copyOf(v4, v4.length - 8); v3[7] = 3;
        assert ConversationBackup.decode(v3).color == null && ConversationBackup.decode(v3).theme.equals("dark");
        // v2 omits the appended theme; v1 also omits the section mask.
        byte[] v2 = Arrays.copyOf(v3, v3.length - 8); v2[7] = 2;
        assert ConversationBackup.decode(v2).theme == null : "Older backups must not overwrite theme";
        byte[] legacy = new byte[v2.length - 4];
        System.arraycopy(v2, 0, legacy, 0, 8); legacy[7] = 1;
        System.arraycopy(v2, 12, legacy, 8, v2.length - 12);
        assert ConversationBackup.decode(legacy).sections == ConversationBackup.ALL;
        assert ConversationBackup.decode(legacy).theme == null;
        assert ConversationBackup.decode(legacy).entries.get(0).chat.messages.size() == 2;
        for (int mask = 1; mask <= ConversationBackup.ALL; mask++) {
            ConversationBackup.Data scoped = ConversationBackup.select(data, mask);
            ConversationBackup.Data roundTrip = ConversationBackup.decode(ConversationBackup.encode(scoped));
            assert roundTrip.sections == mask;
            assert roundTrip.callGesture.equals((mask & ConversationBackup.APP_SETTINGS) != 0 ? "center" : "up") : "Call button gesture follows the app settings section";
            if ((mask & ConversationBackup.APP_SETTINGS) != 0) checkCallStickerSortScreenshot(roundTrip);
            else assert !roundTrip.callPopups && roundTrip.callFullScreen && !roundTrip.stickerImages && roundTrip.allowScreenshots : "Unselected settings leaked";
            if ((mask & ConversationBackup.APP_SETTINGS) != 0) assert roundTrip.language.equals("zh-TW") && !roundTrip.process && roundTrip.theme.equals("dark") && roundTrip.color.equals("blue") && roundTrip.notificationLayout.equals("aligned") && roundTrip.customLayoutStyle.equals("inbox") && !roundTrip.configureAction && !roundTrip.openLineAction && roundTrip.appIcon == 3 && roundTrip.appIconColor.equals("blue") && roundTrip.previewAutoClearMs == 7 * AutoClear.DAY && roundTrip.notificationAutoClearMs == 30 * AutoClear.DAY && roundTrip.localPreviewStorage && roundTrip.duplicateMessageWindowMs == 73 && roundTrip.messageLimit == 250 && roundTrip.dateTimeFormat.equals(TimestampStyles.ISO) && roundTrip.modeIconStyle.equals(ModeIconStyles.EYE) && roundTrip.modeIconPosition.equals(ModeIconPositions.BEFORE_NAME) && roundTrip.modeMenuMotion.equals(ModeMenuMotions.STAY);
            else assert roundTrip.language.equals("system") && roundTrip.process && !roundTrip.replace && roundTrip.theme.equals("system") && roundTrip.color.equals("green") && roundTrip.notificationLayout.equals("native") && roundTrip.customLayoutStyle.equals("big_text") && roundTrip.configureAction && roundTrip.openLineAction && roundTrip.appIcon == 1 && roundTrip.appIconColor.equals("green");
            if ((mask & (ConversationBackup.CONVERSATION_SETTINGS | ConversationBackup.MESSAGES)) == 0) assert roundTrip.entries.isEmpty();
            else {
                ConversationBackup.Entry item = roundTrip.entries.get(0);
                if ((mask & ConversationBackup.CONVERSATION_SETTINGS) != 0) assert item.configured && !item.enabled && item.mode == 1 && item.pinned && item.hidden && item.premute == 1;
                else assert !item.configured && item.enabled && item.mode == 0 && item.muteUntil == 0 && !item.pinned && !item.hidden && item.premute == -1;
                if ((mask & ConversationBackup.MESSAGES) == 0) {
                    assert item.chat.messages.isEmpty();
                    assert !new String(ConversationBackup.encode(scoped), java.nio.charset.StandardCharsets.UTF_8).contains("你好") : "Unselected previews leaked";
                    MessageBuffer untouched = new MessageBuffer();
                    ConversationBackup.mergeMessages(roundTrip, untouched, NOW, AutoClear.DAY);
                    assert untouched.snapshot(NOW, AutoClear.DAY).isEmpty();
                } else assert item.chat.messages.size() == 2;
            }
        }
        ConversationBackup.Data appOnly = ConversationBackup.select(data, ConversationBackup.APP_SETTINGS);
        assert ConversationBackup.select(appOnly, ConversationBackup.CONVERSATION_SETTINGS).sections == 0;
        assert ConversationBackup.select(appOnly, ConversationBackup.ALL).sections == ConversationBackup.APP_SETTINGS;
        byte[] badSections = bytes.clone(); Arrays.fill(badSections, 8, 12, (byte) 0); rejects(badSections);
        badSections[11] = 8; rejects(badSections);
        for (int i = 0; i < bytes.length; i++) rejects(Arrays.copyOf(bytes, i));
        byte[] unknownVersion = bytes.clone(); unknownVersion[7] = 22; rejects(unknownVersion);
        byte[] badPin = v17.clone(); badPin[badPin.length - 1] = 2; rejects(badPin);
        byte[] badGesture = v18.clone(); badGesture[badGesture.length - data.entries.size() - 3] = 'x'; rejects(badGesture);
        byte[] badPremute = v18.clone(); badPremute[badPremute.length - 1] = 5; rejects(badPremute);
        byte[] badSwitch = v18.clone(); badSwitch[badSwitch.length - data.entries.size() - 1] = 2; rejects(badSwitch);
        byte[] badHidden = v19.clone(); badHidden[badHidden.length - 1] = 2; rejects(badHidden);
        byte[] badHeader = bytes.clone(); badHeader[0] = 0; rejects(badHeader);
        rejects(Arrays.copyOf(bytes, bytes.length + 1));
        rejects(new byte[ConversationBackup.MAX_BYTES + 1]);
        byte[] invalidUtf8 = bytes.clone(); invalidUtf8[16] = (byte) 0xff; rejects(invalidUtf8);
        byte[] badLength = bytes.clone(); Arrays.fill(badLength, 12, 16, (byte) 0xff); rejects(badLength);
        byte[] badBoolean = bytes.clone(); badBoolean[21] = 2; rejects(badBoolean);
        byte[] badSwipe = bytes.clone(); badSwipe[badSwipe.length - 1] = 2; rejects(badSwipe);
        byte[] badScreenshot = v20.clone(); badScreenshot[badScreenshot.length - 1] = 2; rejects(badScreenshot);
        data.callButtonOrder = "AAA"; rejectsEncode(data); data.callButtonOrder = "AID";
        data.callGesture = "spin"; rejectsEncode(data); data.callGesture = CallRules.GESTURE_CENTER;
        data.conversationSort = -1; rejectsEncode(data);
        data.conversationSort = ConversationBackup.MAX_CONVERSATION_SORT + 1; rejectsEncode(data); data.conversationSort = 2;
        entry.mode = 99; rejectsEncode(data); entry.mode = 1;
        data.entries.add(entry); rejectsEncode(data); data.entries.remove(data.entries.size() - 1);
        data.language = "system";
        assert ConversationBackup.decode(ConversationBackup.encode(data)).language.equals("system") : "System language survives export/import";
        data.language = "unsupported"; rejectsEncode(data); data.language = "zh-TW";
        for (String theme : new String[] {"white", "dark", "system"}) {
            data.theme = theme;
            assert ConversationBackup.decode(ConversationBackup.encode(data)).theme.equals(theme);
        }
        data.theme = "invalid"; rejectsEncode(data); data.theme = "system";
        for (String color : new String[] {"blue", "green", "yellow", "gray"}) {
            data.color = color;
            assert ConversationBackup.decode(ConversationBackup.encode(data)).color.equals(color);
        }
        data.color = "invalid"; rejectsEncode(data); data.color = "green";
        for (String layout : new String[] {"native", "aligned"}) {
            data.notificationLayout = layout;
            assert ConversationBackup.decode(ConversationBackup.encode(data)).notificationLayout.equals(layout);
        }
        data.notificationLayout = "invalid"; rejectsEncode(data); data.notificationLayout = "native";
        for (String renderer : new String[] {"big_text", "inbox", "remote_views"}) {
            data.customLayoutStyle = renderer;
            assert ConversationBackup.decode(ConversationBackup.encode(data)).customLayoutStyle.equals(renderer);
        }
        data.customLayoutStyle = "invalid"; rejectsEncode(data); data.customLayoutStyle = "big_text";
        data.appIcon = 0; rejectsEncode(data);
        data.appIcon = 12; rejectsEncode(data); data.appIcon = 1;
        for (int icon : new int[] {1, 2, 3, 6, 7, 8, 9, 10, 11})
            for (String iconColor : new String[] {"orange", "brown", "black", "white"}) {
                data.appIcon = icon; data.appIconColor = iconColor;
                ConversationBackup.Data iconBackup = ConversationBackup.decode(ConversationBackup.encode(data));
                assert iconBackup.appIcon == icon && iconBackup.appIconColor.equals(iconColor);
                assert ConversationBackup.select(iconBackup, ConversationBackup.APP_SETTINGS).appIconColor.equals(iconColor);
            }
        data.appIcon = 1;
        data.appIconColor = "invalid"; rejectsEncode(data); data.appIconColor = "green";
        data.previewAutoClearMs = 2 * AutoClear.DAY; rejectsEncode(data);
        data.previewAutoClearMs = AutoClear.NEVER;
        data.notificationAutoClearMs = 2 * AutoClear.DAY; rejectsEncode(data);
        data.notificationAutoClearMs = AutoClear.NEVER;
        data.duplicateMessageWindowMs = 0; rejectsEncode(data);
        data.duplicateMessageWindowMs = 1001; rejectsEncode(data);
        data.duplicateMessageWindowMs = 73;
        data.messageLimit = -1; rejectsEncode(data);
        data.messageLimit = 501; rejectsEncode(data);
        data.messageLimit = 250;
        data.dateTimeFormat = "bogus"; rejectsEncode(data);
        data.dateTimeFormat = TimestampStyles.SMART;
        data.modeIconStyle = "bogus"; rejectsEncode(data);
        data.modeIconStyle = ModeIconStyles.DEFAULT;
        data.modeIconPosition = "bogus"; rejectsEncode(data);
        data.modeIconPosition = ModeIconPositions.AFTER_NAME;
        assert ConversationBackup.decode(ConversationBackup.encode(data)).modeIconPosition.equals(ModeIconPositions.AFTER_NAME) : "After-name icon position round-trips";
        data.modeIconPosition = ModeIconPositions.DEFAULT;
        data.actionOrder = "configure,configure"; rejectsEncode(data);
        data.actionOrder = NotificationActions.DEFAULT;
        data.modeMenuMotion = "bogus"; rejectsEncode(data);
        data.modeMenuMotion = ModeMenuMotions.SCROLL;
        assert ConversationBackup.decode(ConversationBackup.encode(data)).modeMenuMotion.equals(ModeMenuMotions.SCROLL) : "Scroll card motion round-trips";
        data.modeMenuMotion = ModeMenuMotions.DEFAULT;
        MessageBuffer merged = new MessageBuffer();
        merged.add(chat.id, chat.title, chat.group, chat.messages.get(0), NOW, AutoClear.DAY);
        ConversationBackup.mergeMessages(decoded, merged, NOW, AutoClear.DAY);
        assert merged.snapshot(NOW, AutoClear.DAY).get(0).messages.size() == 1 : "Import merge skips duplicates and expired messages";
        MessageBuffer fresh = new MessageBuffer();
        ConversationBackup.mergeMessages(decoded, fresh, NOW, AutoClear.DAY);
        assert fresh.snapshot(NOW, AutoClear.DAY).size() == 1 && fresh.snapshot(NOW, AutoClear.DAY).get(0).messages.size() == 1;
        ConversationBackup.mergeMessages(decoded, fresh, NOW + AutoClear.DAY, AutoClear.DAY);
        assert fresh.snapshot(NOW + AutoClear.DAY, AutoClear.DAY).isEmpty() : "Expired backups do not resurrect messages";
        System.out.println("PASS: scoped backups, optional previews, theme/color/layout/action/icon/auto-clear/storage/duplicate-window/message-limit/date-time-format/mode-icon/card-motion/button-order choices, pins, hidden conversations, swipe and long press actions, call/sticker-image/sort/screenshot settings, v1-v20 compatibility, Unicode, settings, empty configured conversations, truncation, version, size, UTF-8, lengths, duplicates, expiry");
    }
    private static void checkCallStickerSortScreenshot(ConversationBackup.Data data) {
        assert data.hasCallStickerSortScreenshot && data.callPopups && !data.callFullScreen && data.callButtonOrder.equals("AID")
            && data.stickerImages && data.conversationSort == 2 && !data.oldestMessageFirst
            && !data.allowScreenshots && !data.screenshotHint : "Call, sticker image, sort, and screenshot settings round-trip in v20";
    }
    private static void rejects(byte[] bytes) throws Exception {
        try { ConversationBackup.decode(bytes); throw new AssertionError("Invalid backup accepted"); }
        catch (IOException expected) { }
    }
    private static void rejectsEncode(ConversationBackup.Data data) throws Exception {
        try { ConversationBackup.encode(data); throw new AssertionError("Invalid export accepted"); }
        catch (IOException expected) { }
    }
}
