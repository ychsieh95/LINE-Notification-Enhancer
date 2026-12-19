package cc.holey.linenotificationenhancer;

import android.content.Context;

/** Chooses between Android's sender-avatar layout and an aligned text history. */
final class NotificationLayoutSettings {
    static final String NATIVE = "native", ALIGNED = "aligned";
    static final String BIG_TEXT = "big_text", INBOX = "inbox", REMOTE_VIEWS = "remote_views";

    static String value(Context context) {
        if (ScreenshotDemo.active()) return ALIGNED;
        String value = AppState.prefs(context).getString("notification_layout", NATIVE);
        return ALIGNED.equals(value) ? ALIGNED : NATIVE;
    }

    static boolean aligned(Context context) { return ALIGNED.equals(value(context)); }

    static String customStyle(Context context) {
        if (ScreenshotDemo.active()) return BIG_TEXT;
        String value = AppState.prefs(context).getString("custom_layout_style", BIG_TEXT);
        if (BIG_TEXT.equals(value) || INBOX.equals(value) || REMOTE_VIEWS.equals(value)) return value;
        return BIG_TEXT;
    }

    static void set(Context context, String value) {
        String selected = ALIGNED.equals(value) ? ALIGNED : NATIVE;
        AppState.prefs(context).edit().putString("notification_layout", selected).apply();
        if (LineNotificationService.instance != null)
            LineNotificationService.instance.applyLayoutSetting();
    }

    static void setCustomStyle(Context context, String value) {
        String selected = BIG_TEXT.equals(value) ? BIG_TEXT
            : INBOX.equals(value) ? INBOX
            : REMOTE_VIEWS.equals(value) ? REMOTE_VIEWS : BIG_TEXT;
        AppState.prefs(context).edit().putString("custom_layout_style", selected).apply();
        if (LineNotificationService.instance != null)
            LineNotificationService.instance.applyLayoutSetting();
    }

    static String name(Context context) {
        return context.getString(aligned(context)
            ? R.string.notification_layout_aligned : R.string.notification_layout_native);
    }
}
