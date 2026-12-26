package cc.holey.linenotificationenhancer;

import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;

final class PermissionChecks {
    static boolean notificationAccess(Context context) {
        String enabled = Settings.Secure.getString(context.getContentResolver(), "enabled_notification_listeners");
        if (enabled == null) return false;
        ComponentName component = new ComponentName(context, LineNotificationService.class);
        for (String part : enabled.split(":")) if (component.equals(ComponentName.unflattenFromString(part))) return true;
        return false;
    }
    static boolean batteryExempt(Context context) {
        return context.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(context.getPackageName());
    }
    static int completed(Context context) {
        return (notificationAccess(context) ? 1 : 0) + (LineNotificationService.canPublish(context) ? 1 : 0)
            + (batteryExempt(context) ? 1 : 0);
    }
    static void appSettings(android.app.Activity activity) {
        activity.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.parse("package:" + activity.getPackageName())));
    }
    static void batteryInstructions(android.app.Activity activity) {
        StyledDialogs.confirm(activity, R.drawable.ic_battery, R.string.battery_dialog_title, R.string.battery_dialog_message,
            R.string.allow, false, () -> requestBatteryExemption(activity));
    }
    // Only after the user's confirmation. Real-time processing depends on LINE's local notifications,
    // which this app cannot receive via its own FCM messages. Reassess if that delivery model changes.
    @android.annotation.SuppressLint("BatteryLife")
    private static void requestBatteryExemption(android.app.Activity activity) {
        try {
            activity.startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                android.net.Uri.parse("package:" + activity.getPackageName())));
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            StyledDialogs.confirm(activity, R.drawable.ic_battery, R.string.battery_settings, R.string.battery_setup_steps,
                R.string.open_settings, false, () -> appSettings(activity));
        }
    }
}
