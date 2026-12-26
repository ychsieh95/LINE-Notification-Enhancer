package cc.holey.linenotificationenhancer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;

/** Controls whether app pages may appear in screenshots, screen recordings, and recent-app previews. */
final class ScreenshotSettings {
    static final String KEY = "allow_screenshots";
    static final String HINT_KEY = "screenshot_hint";
    static final String EXTRA_FOCUS = "focus_screen_privacy";
    private ScreenshotSettings() {}

    static boolean allowed(Context context) {
        return ScreenshotDemo.active() || AppState.prefs(context).getBoolean(KEY, true);
    }

    static boolean hintEnabled(Context context) {
        return !ScreenshotDemo.active() && AppState.prefs(context).getBoolean(HINT_KEY, true);
    }

    static void apply(Activity activity) {
        boolean lock = !ScreenshotDemo.active() && AppLock.enabled(activity);
        // With the app lock on, recent-app previews must not show pages. Before Android 13, only blocking
        // screenshots altogether does that.
        if (Build.VERSION.SDK_INT >= 33) activity.setRecentsScreenshotEnabled(!lock);
        if (allowed(activity) && (!lock || Build.VERSION.SDK_INT >= 33)) activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        else activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }

    /** Starts screenshot detection for a visible page. Android reports captures only on Android 14 and later. */
    static Object startDetection(Activity activity, boolean settingsPage) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null;
        AlertDialog[] shown = new AlertDialog[1];
        return Detection.register(activity, () -> {
            if (shown[0] == null || !shown[0].isShowing()) shown[0] = showHint(activity, settingsPage);
        });
    }

    static void stopDetection(Activity activity, Object callback) {
        if (callback != null) Detection.unregister(activity, callback);
    }

    static AlertDialog showHint(Activity activity, boolean settingsPage) {
        if (activity.isFinishing() || activity.isDestroyed() || !hintEnabled(activity)) return null;
        boolean blocked = !allowed(activity);
        int message = blocked
            ? (settingsPage ? R.string.screenshot_blocked_hint_settings_page : R.string.screenshot_blocked_hint_message)
            : (settingsPage ? R.string.screenshot_hint_settings_page : R.string.screenshot_hint_message);
        AlertDialog[] shown = new AlertDialog[1];
        LinearLayout content = StyledDialogs.content(activity,
            blocked ? R.drawable.ic_warning : R.drawable.ic_screenshot_privacy,
            blocked ? R.string.screenshot_blocked_hint_title : R.string.screenshot_hint_title,
            message, blocked, () -> shown[0].dismiss());
        content.findViewById(android.R.id.title).setId(R.id.screenshot_hint_title);
        content.findViewById(android.R.id.message).setId(R.id.screenshot_hint_message);
        addActions(activity, content, settingsPage,
            () -> {
                AppState.prefs(activity).edit().putBoolean(HINT_KEY, false).apply();
                View control = activity.findViewById(R.id.screenshot_hint);
                if (control instanceof android.widget.Switch) ((android.widget.Switch) control).setChecked(false);
                shown[0].dismiss();
            },
            () -> {
                shown[0].dismiss();
                if (!settingsPage) openSettings(activity);
            });
        shown[0] = StyledDialogs.present(activity, content, null);
        return shown[0];
    }

    private static void addActions(Activity activity, LinearLayout content, boolean settingsPage,
            Runnable dismissForever, Runnable positive) {
        LinearLayout actions = StyledDialogs.actions(activity);
        StyledDialogs.action(activity, actions, R.string.screenshot_hint_dismiss_forever, dismissForever);
        StyledDialogs.primary(activity, actions, settingsPage ? R.string.got_it : R.string.screenshot_hint_open_settings, false, positive);
        content.addView(actions, new LinearLayout.LayoutParams(-1, -2));
    }

    static void openSettings(Activity activity) {
        activity.startActivity(new Intent(activity, StorageActivity.class).putExtra(EXTRA_FOCUS, true));
    }

    private static final class Detection {
        static Object register(Activity activity, Runnable action) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null;
            Activity.ScreenCaptureCallback callback = action::run;
            activity.registerScreenCaptureCallback(activity.getMainExecutor(), callback);
            return callback;
        }

        static void unregister(Activity activity, Object callback) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return;
            activity.unregisterScreenCaptureCallback((Activity.ScreenCaptureCallback) callback);
        }
    }
}
