package cc.holey.linenotificationenhancer;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.SharedPreferences;

final class AppIconSettings {
    static final String ORDER_VERSION_KEY = "app_icon_order_version";
    static final int ORDER_VERSION = 4;
    private static final int LAUNCHER_LAYOUTS = 11;
    private static final String[] COLORS = {"green", "blue", "yellow", "orange", "brown", "gray", "black", "white"};
    // Rows retain stored identities and launcher aliases across artwork renumbering.
    private static final int[][] RESOURCES = {
        {R.mipmap.app_icon_1_green, R.mipmap.app_icon_1_blue, R.mipmap.app_icon_1_yellow, R.mipmap.app_icon_1_orange, R.mipmap.app_icon_1_brown, R.mipmap.app_icon_1_gray, R.mipmap.app_icon_1_black, R.mipmap.app_icon_1_white},
        {R.mipmap.app_icon_2_green, R.mipmap.app_icon_2_blue, R.mipmap.app_icon_2_yellow, R.mipmap.app_icon_2_orange, R.mipmap.app_icon_2_brown, R.mipmap.app_icon_2_gray, R.mipmap.app_icon_2_black, R.mipmap.app_icon_2_white},
        {R.mipmap.app_icon_6_green, R.mipmap.app_icon_6_blue, R.mipmap.app_icon_6_yellow, R.mipmap.app_icon_6_orange, R.mipmap.app_icon_6_brown, R.mipmap.app_icon_6_gray, R.mipmap.app_icon_6_black, R.mipmap.app_icon_6_white},
        {R.mipmap.legacy_app_icon_4_green, R.mipmap.legacy_app_icon_4_blue, R.mipmap.legacy_app_icon_4_yellow, R.mipmap.legacy_app_icon_4_orange, R.mipmap.legacy_app_icon_4_brown, R.mipmap.legacy_app_icon_4_gray, R.mipmap.legacy_app_icon_4_black, R.mipmap.legacy_app_icon_4_white},
        {R.mipmap.legacy_app_icon_5_green, R.mipmap.legacy_app_icon_5_blue, R.mipmap.legacy_app_icon_5_yellow, R.mipmap.legacy_app_icon_5_orange, R.mipmap.legacy_app_icon_5_brown, R.mipmap.legacy_app_icon_5_gray, R.mipmap.legacy_app_icon_5_black, R.mipmap.legacy_app_icon_5_white},
        {R.mipmap.app_icon_4_green, R.mipmap.app_icon_4_blue, R.mipmap.app_icon_4_yellow, R.mipmap.app_icon_4_orange, R.mipmap.app_icon_4_brown, R.mipmap.app_icon_4_gray, R.mipmap.app_icon_4_black, R.mipmap.app_icon_4_white},
        {R.mipmap.app_icon_5_green, R.mipmap.app_icon_5_blue, R.mipmap.app_icon_5_yellow, R.mipmap.app_icon_5_orange, R.mipmap.app_icon_5_brown, R.mipmap.app_icon_5_gray, R.mipmap.app_icon_5_black, R.mipmap.app_icon_5_white},
        {R.mipmap.app_icon_3_green, R.mipmap.app_icon_3_blue, R.mipmap.app_icon_3_yellow, R.mipmap.app_icon_3_orange, R.mipmap.app_icon_3_brown, R.mipmap.app_icon_3_gray, R.mipmap.app_icon_3_black, R.mipmap.app_icon_3_white},
        {R.mipmap.app_icon_7_green, R.mipmap.app_icon_7_blue, R.mipmap.app_icon_7_yellow, R.mipmap.app_icon_7_orange, R.mipmap.app_icon_7_brown, R.mipmap.app_icon_7_gray, R.mipmap.app_icon_7_black, R.mipmap.app_icon_7_white},
        {R.mipmap.app_icon_8_green, R.mipmap.app_icon_8_blue, R.mipmap.app_icon_8_yellow, R.mipmap.app_icon_8_orange, R.mipmap.app_icon_8_brown, R.mipmap.app_icon_8_gray, R.mipmap.app_icon_8_black, R.mipmap.app_icon_8_white},
        {R.mipmap.app_icon_9_green, R.mipmap.app_icon_9_blue, R.mipmap.app_icon_9_yellow, R.mipmap.app_icon_9_orange, R.mipmap.app_icon_9_brown, R.mipmap.app_icon_9_gray, R.mipmap.app_icon_9_black, R.mipmap.app_icon_9_white}
    };

    private AppIconSettings() { }
    static int icon(Context context) {
        if (ScreenshotDemo.active()) return 1;
        SharedPreferences prefs = AppState.prefs(context);
        int value = prefs.getInt("app_icon", 1);
        int version = prefs.getInt(ORDER_VERSION_KEY, 0);
        if (version < ORDER_VERSION) {
            value = version == 0 && prefs.contains("app_icon") ? migrateOldIcon(value) : normalizeIcon(value);
            prefs.edit().putInt("app_icon", value).putInt(ORDER_VERSION_KEY, ORDER_VERSION).apply();
        }
        return normalizeIcon(value);
    }
    static String color(Context context) {
        if (ScreenshotDemo.active()) return "green";
        String value = AppState.prefs(context).getString("app_icon_color", "green");
        for (String available : COLORS) if (available.equals(value)) return value;
        return "green";
    }
    static int colorIndex(String color) {
        for (int i = 0; i < COLORS.length; i++) if (COLORS[i].equals(color)) return i;
        return 0;
    }
    static int resource(int icon, String color) {
        int safeIcon = normalizeIcon(icon);
        return RESOURCES[safeIcon - 1][colorIndex(color)];
    }
    static void set(Context context, int icon, String color) {
        int safeIcon = normalizeIcon(icon);
        String safeColor = COLORS[colorIndex(color)];
        AppState.prefs(context).edit().putInt("app_icon", safeIcon)
            .putString("app_icon_color", safeColor).putInt(ORDER_VERSION_KEY, ORDER_VERSION).apply();
    }
    /** Resolve old installations from their enabled launcher entry, not an unapplied preview. */
    static int applied(Context context) {
        if (ScreenshotDemo.active()) return 0;
        SharedPreferences prefs = AppState.prefs(context);
        int value = prefs.getInt("applied_app_icon", -1);
        if (value >= 0 && value < RESOURCES.length * COLORS.length
                && normalizeIcon(value / COLORS.length + 1) == value / COLORS.length + 1) return value;
        PackageManager manager = context.getPackageManager();
        for (int i = 0; i < RESOURCES.length * COLORS.length; i++) {
            if (normalizeIcon(i / COLORS.length + 1) != i / COLORS.length + 1) continue;
            int state = manager.getComponentEnabledSetting(component(context, i));
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    || state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && i == 0) {
                prefs.edit().putInt("applied_app_icon", i).apply();
                return i;
            }
        }
        return 0;
    }
    private static void applyNotificationIcon(Context context, int selected, boolean refresh) {
        AppState.prefs(context).edit().putInt("applied_app_icon", selected).apply();
        if (refresh) NotificationIcons.refresh(context);
    }
    static int appliedIcon(Context context) { return applied(context) / COLORS.length + 1; }
    static String appliedColor(Context context) { return COLORS[applied(context) % COLORS.length]; }
    /** Changes only launcher entries whose effective enabled state differs. The UI stays open. */
    static boolean apply(Context context) { return apply(context, true); }
    static boolean apply(Context context, boolean refreshNotifications) {
        int selected = (icon(context) - 1) * COLORS.length + colorIndex(color(context));
        // Resolve legacy installations before changing the launcher aliases they use to identify the old icon.
        boolean refresh = refreshNotifications && applied(context) != selected;
        PackageManager manager = context.getPackageManager();
        java.util.ArrayList<ComponentName> enable = new java.util.ArrayList<>();
        java.util.ArrayList<ComponentName> disable = new java.util.ArrayList<>();
        for (int i = 0; i < LAUNCHER_LAYOUTS * COLORS.length; i++) {
            ComponentName alias = component(context, i);
            int state = manager.getComponentEnabledSetting(alias);
            boolean enabled = state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                || state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && i == 0;
            if (i == selected && !enabled) enable.add(alias);
            else if (i != selected && enabled) disable.add(alias);
        }
        if (enable.isEmpty() && disable.isEmpty()) {
            applyNotificationIcon(context, selected, refresh);
            return false;
        }
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            java.util.ArrayList<PackageManager.ComponentEnabledSetting> changes = new java.util.ArrayList<>();
            for (ComponentName alias : enable) changes.add(new PackageManager.ComponentEnabledSetting(alias,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP));
            for (ComponentName alias : disable) changes.add(new PackageManager.ComponentEnabledSetting(alias,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP));
            manager.setComponentEnabledSettings(changes);
        } else {
            // Enable the replacement first so a launcher entry is always available.
            for (ComponentName alias : enable) manager.setComponentEnabledSetting(alias,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
            for (ComponentName alias : disable) manager.setComponentEnabledSetting(alias,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        }
        applyNotificationIcon(context, selected, refresh);
        return true;
    }
    private static ComponentName component(Context context, int index) {
        int icon = index / COLORS.length + 1;
        String color = COLORS[index % COLORS.length];
        String suffix = Character.toUpperCase(color.charAt(0)) + color.substring(1);
        // Release builds repackage non-component classes, so derive the alias package from a kept
        // manifest component instead of this class.
        String launcher = LauncherActivity.class.getName();
        return new ComponentName(context.getPackageName(), launcher.substring(0, launcher.lastIndexOf('.'))
            + ".Icon" + icon + suffix);
    }
    static int migrateOldIcon(int oldIcon) {
        return normalizeIcon(oldIcon == 4 ? 1 : oldIcon >= 1 && oldIcon <= 3 ? oldIcon + 1 : 5);
    }
    private static int normalizeIcon(int icon) { return icon >= 1 && icon <= 3 || icon >= 6 && icon <= 11 ? icon : 1; }
}
