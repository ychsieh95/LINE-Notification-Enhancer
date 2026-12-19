package cc.holey.linenotificationenhancer;

import android.content.Context;

/** Configures how many messages each stored conversation keeps. */
final class MessageLimitSettings {
    static final String KEY = "conversation_message_limit";
    private MessageLimitSettings() { }

    static int value(Context context) {
        return MessageBuffer.validMessageLimit(AppState.prefs(context).getInt(KEY, MessageBuffer.DEFAULT_MESSAGE_LIMIT));
    }

    /** Saves and applies a new limit to all stored conversations. */
    static void apply(Context context, int limit) {
        AppState.prefs(context).edit().putInt(KEY, MessageBuffer.validMessageLimit(limit)).apply();
        if (AppState.buffer(context).setMessageLimit(value(context))) AppState.savePreviews(context);
        context.sendBroadcast(new android.content.Intent(context.getPackageName() + ".UPDATED").setPackage(context.getPackageName()));
    }
}
