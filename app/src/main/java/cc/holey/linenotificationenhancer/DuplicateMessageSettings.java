package cc.holey.linenotificationenhancer;

import android.content.Context;

/** Configures the narrow timestamp window used to collapse LINE notification retries. */
final class DuplicateMessageSettings {
    static final String KEY = "duplicate_message_window_ms";
    private DuplicateMessageSettings() { }

    static int value(Context context) {
        return MessageBuffer.validDuplicateWindow(AppState.prefs(context).getInt(
            KEY, MessageBuffer.DEFAULT_DUPLICATE_WINDOW_MS));
    }
}
