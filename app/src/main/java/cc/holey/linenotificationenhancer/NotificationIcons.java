package cc.holey.linenotificationenhancer;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.service.notification.StatusBarNotification;

/** Monochrome layout artwork and accent tint follow the applied launcher choice. */
final class NotificationIcons {
    private static final int[] ICONS = {R.drawable.ic_notification_1, R.drawable.ic_notification_2,
        R.drawable.ic_notification_6, 0, 0, // Retired layouts 4 and 5 cannot be applied.
        R.drawable.ic_notification_4, R.drawable.ic_notification_5, R.drawable.ic_notification_3,
        R.drawable.ic_notification_7, R.drawable.ic_notification_8, R.drawable.ic_notification_9};
    private static final int[] COLORS = {0xff4bc563, 0xff013dc0, 0xffffdd00, 0xffff8a00,
        0xffc9a452, 0xff606060, 0xff000000, 0xffffffff};

    private NotificationIcons() { }

    static int resource(Context context) { return ICONS[AppIconSettings.applied(context) / COLORS.length]; }
    static int color(Context context) { return COLORS[AppIconSettings.applied(context) % COLORS.length]; }

    static Notification.Builder style(Context context, Notification.Builder builder) {
        return builder.setSmallIcon(resource(context)).setColor(color(context));
    }

    /** Update only currently visible enhanced notifications, preserving their content and expiry. */
    static void refresh(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        long now = System.currentTimeMillis();
        long retention = RetentionSettings.notificationValue(context);
        for (StatusBarNotification posted : manager.getActiveNotifications()) {
            Notification existing = posted.getNotification();
            if (posted.getId() != 1 || posted.getTag() == null
                    || !existing.extras.containsKey(LineNotificationService.VISIBLE_MESSAGES)) continue;
            Notification.Builder builder = style(context, Notification.Builder.recoverBuilder(context, existing))
                .setOnlyAlertOnce(true);
            if (retention != AutoClear.NEVER)
                builder.setTimeoutAfter(Math.max(1, AutoClear.expiry(existing.when, retention) - now));
            if (existing.publicVersion != null)
                builder.setPublicVersion(style(context, Notification.Builder.recoverBuilder(context, existing.publicVersion)).build());
            try { manager.notify(posted.getTag(), posted.getId(), builder.build()); }
            catch (SecurityException ignored) { /* Notification permission can be revoked during Apply. */ }
        }
    }
}
