package cc.holey.linenotificationenhancer;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.service.notification.StatusBarNotification;

/** Check all layouts/colors, applied-versus-preview state, and silent updates of existing notifications. */
public final class NotificationIconTest extends Instrumentation {
    private static final String TAG = "notification-icon-regression";
    @Override public void onCreate(Bundle args) { start(); }
    @Override public void onStart() {
        Context context = getTargetContext();
        android.content.SharedPreferences prefs = AppState.prefs(context);
        int originalApplied = AppIconSettings.applied(context);
        int originalIcon = AppIconSettings.icon(context);
        String originalColor = AppIconSettings.color(context);
        boolean hadRetention = prefs.contains(RetentionSettings.NOTIFICATION_KEY);
        long originalRetention = prefs.getLong(RetentionSettings.NOTIFICATION_KEY, AutoClear.NEVER);
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        LineNotificationService service = new LineNotificationService(); service.attachBaseContext(context);
        service.createChannel();
        Bundle result = new Bundle(); int code = Activity.RESULT_OK;
        try {
            check(manager.areNotificationsEnabled(), "Notification permission is needed for device checks");
            // The expiry check needs a timeout; the default Never posts notifications without one.
            prefs.edit().putLong(RetentionSettings.NOTIFICATION_KEY, AutoClear.DAY).commit();
            // A saved preview must not change notification appearance before Apply.
            int appliedResource = NotificationIcons.resource(context), appliedColor = NotificationIcons.color(context);
            AppIconSettings.set(context, originalIcon == 1 ? 5 : 1, originalColor.equals("blue") ? "green" : "blue");
            check(NotificationIcons.resource(context) == appliedResource && NotificationIcons.color(context) == appliedColor,
                "Unapplied preview changed notifications");
            int[] icons = {R.drawable.ic_notification_1, R.drawable.ic_notification_2,
                R.drawable.ic_notification_6, R.drawable.ic_notification_4,
                R.drawable.ic_notification_5, R.drawable.ic_notification_3,
                R.drawable.ic_notification_7, R.drawable.ic_notification_8, R.drawable.ic_notification_9};
            int[] layouts = {1, 2, 3, 6, 7, 8, 9, 10, 11};
            int[] colors = {0xff4bc563, 0xff013dc0, 0xffffdd00, 0xffff8a00, 0xffc9a452, 0xff606060, 0xff000000, 0xffffffff};
            MessageBuffer.Chat chat = new MessageBuffer.Chat(TAG, "Icon regression", false);
            long when = System.currentTimeMillis() - 60000;
            chat.messages.add(new MessageBuffer.Message("Sender", "Keep this message", when));
            PendingIntent open = PendingIntent.getActivity(context, 9345, new Intent(context, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
            for (int layout = 0; layout < layouts.length; layout++) {
                Bitmap image = BitmapFactory.decodeResource(context.getResources(), icons[layout]);
                int transparent = 0, visible = 0;
                for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) {
                    int pixel = image.getPixel(x, y);
                    if (Color.alpha(pixel) == 0) transparent++;
                    else {
                        visible++;
                        check((pixel & 0xffffff) == 0xffffff, "Small icon contains colored pixels");
                    }
                }
                check(visible > 0 && transparent > visible / 3, "Small icon lacks artwork or a transparent background");
                image.recycle();
                for (int color = 0; color < 8; color++) {
                    prefs.edit().putInt("applied_app_icon", (layouts[layout] - 1) * 8 + color).commit();
                    Notification built = service.conversationNotification(chat, android.graphics.drawable.Icon.createWithResource(context, R.mipmap.app_icon_2_blue), open);
                    check(built.getSmallIcon().getResId() == icons[layout] && built.color == colors[color], "Wrong notification appearance");
                    check(built.publicVersion.getSmallIcon().getResId() == icons[layout]
                        && built.publicVersion.color == colors[color], "Public notification does not match");
                }
            }
            prefs.edit().putInt("applied_app_icon", 0).commit();
            Notification before = service.conversationNotification(chat, android.graphics.drawable.Icon.createWithResource(context, R.mipmap.app_icon_2_blue), open);
            manager.notify(TAG, 1, before);
            await(manager, R.drawable.ic_notification_1, colors[0]);
            prefs.edit().putInt("applied_app_icon", 10).commit(); // LINE text / Yellow.
            NotificationIcons.refresh(context);
            Notification after = await(manager, R.drawable.ic_notification_2, colors[2]);
            check((after.flags & Notification.FLAG_ONLY_ALERT_ONCE) != 0, "Icon refresh can alert again");
            check(before.when == after.when && before.getChannelId().equals(after.getChannelId()), "Refresh changed timestamp or channel");
            check(after.getTimeoutAfter() <= before.getTimeoutAfter() && after.getTimeoutAfter() > 0, "Refresh extended expiry");
            check(before.contentIntent.equals(after.contentIntent), "Refresh changed the conversation action");
            check(after.getLargeIcon() != null && after.getLargeIcon().getResId() == R.mipmap.app_icon_2_blue, "Refresh replaced the conversation avatar");
            check((before.actions == null ? 0 : before.actions.length) == (after.actions == null ? 0 : after.actions.length), "Refresh changed action buttons");
            check(before.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
                .equals(after.extras.getCharSequence(Notification.EXTRA_TEXT).toString()), "Refresh changed message text");
            check(after.publicVersion.getSmallIcon().getResId() == R.drawable.ic_notification_2
                && after.publicVersion.color == colors[2], "Existing public notification was not updated");
            manager.cancel(TAG, 1);
            long deadline = SystemClock.uptimeMillis() + 3000;
            while (find(manager) != null && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(50);
            NotificationIcons.refresh(context);
            check(find(manager) == null, "Refresh resurrected a dismissed notification");
            result.putString("stream", "PASS: 72 icon/color choices, monochrome artwork, public versions, preview isolation, existing notification refresh, quiet updates, preserved content/actions/expiry, no resurrection\n");
        } catch (Throwable failure) {
            code = Activity.RESULT_CANCELED; result.putString("stream", "FAIL: " + failure + "\n");
        } finally {
            manager.cancel(TAG, 1); ConversationShortcuts.remove(context, TAG);
            AppIconSettings.set(context, originalIcon, originalColor);
            prefs.edit().putInt("applied_app_icon", originalApplied).commit();
            if (hadRetention) prefs.edit().putLong(RetentionSettings.NOTIFICATION_KEY, originalRetention).commit();
            else prefs.edit().remove(RetentionSettings.NOTIFICATION_KEY).commit();
            NotificationIcons.refresh(context);
        }
        finish(code, result);
    }
    private static Notification await(NotificationManager manager, int resource, int color) {
        long deadline = SystemClock.uptimeMillis() + 5000;
        do {
            Notification notification = find(manager);
            if (notification != null && notification.getSmallIcon().getResId() == resource && notification.color == color) return notification;
            SystemClock.sleep(50);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError("Visible notification did not update");
    }
    private static Notification find(NotificationManager manager) {
        for (StatusBarNotification posted : manager.getActiveNotifications())
            if (TAG.equals(posted.getTag())) return posted.getNotification();
        return null;
    }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
