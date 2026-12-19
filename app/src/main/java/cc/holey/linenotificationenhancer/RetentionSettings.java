package cc.holey.linenotificationenhancer;

import android.content.Context;

/** Configures optional automatic cleanup for previews and enhanced notifications. */
final class RetentionSettings {
    static final String PREVIEW_KEY = "preview_auto_clear_ms";
    static final String NOTIFICATION_KEY = "notification_auto_clear_ms";
    private RetentionSettings() { }

    static long previewValue(Context context) { return value(context, PREVIEW_KEY); }
    static long notificationValue(Context context) { return value(context, NOTIFICATION_KEY); }

    private static long value(Context context, String key) {
        long stored = AppState.prefs(context).getLong(key, AutoClear.NEVER);
        return AutoClear.valid(stored) ? stored : AutoClear.NEVER;
    }
}
