package cc.holey.linenotificationenhancer;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;

/**
 * Opens the conversation in LINE from a notification's Open in LINE button.
 * System UI collapses the notification shade for a button only when the button
 * starts an activity, and LINE's own link is often not one; this activity is,
 * so the shade closes and LINE's link is sent from here.
 */
public final class OpenLineActivity extends Activity {
    private static final String EXTRA_LINK = "link";

    /** The button's intent: this activity, carrying LINE's link for the conversation. */
    static PendingIntent intent(Context context, String chatId, PendingIntent link) {
        Intent intent = new Intent(context, OpenLineActivity.class)
            .setAction(context.getPackageName() + ".OPEN_LINE." + chatId)
            .putExtra(EXTRA_LINK, link)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        return PendingIntent.getActivity(context, chatId.hashCode() ^ 0x4f50454e, intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        PendingIntent link = Build.VERSION.SDK_INT >= 33
            ? getIntent().getParcelableExtra(EXTRA_LINK, PendingIntent.class)
            : getIntent().getParcelableExtra(EXTRA_LINK);
        if (link != null) send(this, link);
        finish();
        overridePendingTransition(0, 0);
    }

    /** Sends LINE's link, letting it bring LINE forward while this app is in front. */
    @SuppressWarnings("deprecation")
    static void send(Context context, PendingIntent link) {
        Bundle options = null;
        if (Build.VERSION.SDK_INT >= 34) {
            ActivityOptions allow = ActivityOptions.makeBasic();
            allow.setPendingIntentBackgroundActivityStartMode(Build.VERSION.SDK_INT >= 36
                ? ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                : ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
            options = allow.toBundle();
        }
        try { link.send(context, 0, null, null, null, null, options); }
        catch (PendingIntent.CanceledException ignored) { }
    }
}
