package cc.holey.linenotificationenhancer;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;

/** Exercise real theme selection, page palettes, dialogs, and retained pages. */
public final class ThemePresentationTest extends Instrumentation {
    private final ArrayList<Activity> opened = new ArrayList<>();
    private String restoreChoice;
    @Override public void onCreate(Bundle state) { restoreChoice = state == null ? null : state.getString("restore_theme"); start(); }
    @Override public void onStart() {
        Bundle result = new Bundle(); int code = Activity.RESULT_OK;
        android.content.SharedPreferences prefs = AppState.prefs(getTargetContext());
        boolean hadTheme = prefs.contains("theme"); String original = prefs.getString("theme", "system");
        boolean hadColor = prefs.contains("color"); String originalColor = prefs.getString("color", "green");
        final boolean restoreSaved = restoreChoice == null ? hadTheme : !restoreChoice.equals("default");
        final String restoreValue = restoreChoice == null ? original : restoreChoice;
        try {
            for (int index = 0; index < 3; index++) {
                ThemeActivity theme = (ThemeActivity) open(ThemeActivity.class, true);
                Activity changed = choose(theme, index);
                String expected = new String[] {"white", "dark", "system"}[index];
                check(prefs.getString("theme", "").equals(expected), "Theme choice was not saved");
                boolean dark = index == 1 || index == 2 && (android.content.res.Resources.getSystem().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
                verify(changed, dark);
                for (int color = 0; color < 4; color++) {
                    changed = chooseColor(changed, color); verify(changed, dark);
                }
                for (Class<? extends Activity> page : new Class[] {MainActivity.class, PermissionsActivity.class, AboutActivity.class}) {
                    Activity activity = open(page, true); verify(activity, dark);
                }
                Activity control = open(ControlCenterActivity.class, true); verify(control, dark);
            }
            result.putString("stream", "PASS: White/Dark/System persistence and recreation with all four color palettes, tinted dark surfaces, inline native controls, dialogs, and fresh pages\n");
        } catch (Throwable failure) {
            code = Activity.RESULT_CANCELED; result.putString("stream", "FAIL: " + failure + "\n");
        } finally {
            ui(() -> {
                android.content.SharedPreferences.Editor edit = prefs.edit();
                if (restoreSaved) edit.putString("theme", restoreValue); else edit.remove("theme");
                if (hadColor) edit.putString("color", originalColor); else edit.remove("color"); edit.apply();
                for (Activity activity : opened) if (!activity.isFinishing() && !activity.isDestroyed()) activity.finish();
            });
        }
        finish(code, result);
    }
    private Activity open(Class<? extends Activity> page, boolean fresh) {
        Intent intent = new Intent(getTargetContext(), page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (fresh) intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Activity activity = startActivitySync(intent); opened.add(activity); waitForIdleSync(); return activity;
    }
    private Activity choose(Activity activity, int index) {
        String expected = new String[] {"white", "dark", "system"}[index];
        if (expected.equals(AppState.prefs(activity).getString("theme", "system"))) {
            if (activity instanceof ThemeActivity) {
                int[] choices = {R.id.theme_white, R.id.theme_dark, R.id.theme_system};
                ui(() -> activity.findViewById(choices[index]).performClick());
            }
            return activity;
        }
        ActivityMonitor monitor = addMonitor(activity.getClass().getName(), null, false);
        int[] choices = {R.id.theme_white, R.id.theme_dark, R.id.theme_system};
        ui(() -> activity.findViewById(choices[index]).performClick());
        Activity changed = waitForMonitorWithTimeout(monitor, 5000); removeMonitor(monitor);
        check(changed != null, "Selecting theme " + index + " did not recreate " + activity.getClass().getSimpleName());
        opened.add(changed); waitForIdleSync(); return changed;
    }
    private Activity chooseColor(Activity activity, int index) {
        String expected = new String[] {"blue", "gray", "green", "yellow"}[index];
        if (expected.equals(ColorSettings.value(activity))) {
            int[] choices = {R.id.color_blue, R.id.color_gray, R.id.color_green, R.id.color_yellow};
            ui(() -> activity.findViewById(choices[index]).performClick());
            return activity;
        }
        ActivityMonitor monitor = addMonitor(activity.getClass().getName(), null, false);
        int[] choices = {R.id.color_blue, R.id.color_gray, R.id.color_green, R.id.color_yellow};
        ui(() -> activity.findViewById(choices[index]).performClick());
        Activity changed = waitForMonitorWithTimeout(monitor, 5000); removeMonitor(monitor);
        check(changed != null, "Color choice did not recreate page");
        opened.add(changed); waitForIdleSync(); return changed;
    }
    private void verify(Activity activity, boolean dark) {
        ui(() -> {
            int mode = activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            check(mode == (dark ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO), "Wrong theme mode on " + activity.getClass() + " mode=" + mode + " expectedDark=" + dark + " choice=" + AppState.prefs(activity).getString("theme", "system") + " base=" + (activity.getBaseContext().getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) + " fresh=" + (ThemeSettings.context(activity).getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) + " applied=" + applied(activity));
            String selectedColor = ColorSettings.value(activity);
            // Each accent tints its own page, surface, and accent; the order is blue, green, yellow, gray.
            int index = "blue".equals(selectedColor) ? 0 : "yellow".equals(selectedColor) ? 2 : "gray".equals(selectedColor) ? 3 : 1;
            int background = (dark ? new int[] {0xff0b0d12, 0xff0a0e0c, 0xff0f0e0a, 0xff0d0d0e}
                : new int[] {0xfff4f6fb, 0xfff3f6f3, 0xfff8f6ef, 0xfff4f5f6})[index];
            int surface = dark ? new int[] {0xff161a22, 0xff141a17, 0xff1b1912, 0xff18191b}[index] : 0xffffffff;
            int expectedAccent = (dark ? new int[] {0xffa9c3ff, 0xff7dd9ae, 0xffefcf6a, 0xffd3d6da}
                : new int[] {0xff2a5bd7, 0xff0a7a53, 0xff7c5c00, 0xff45494d})[index];
            android.util.TypedValue nativeAccent = new android.util.TypedValue();
            activity.getTheme().resolveAttribute(android.R.attr.colorAccent, nativeAccent, true);
            check(nativeAccent.data == expectedAccent, "Native controls ignored color choice");
            check(((NavigationActivity) activity).ACCENT == expectedAccent, "Page icons/text ignored color choice");
            check(ColorSettings.color(activity, R.color.surface) == surface, "Wrong card palette");
            ViewGroup content = activity.findViewById(android.R.id.content);
            check(((ColorDrawable) content.getChildAt(0).getBackground()).getColor() == background, "Page background ignored theme");
            // Conversations leads to the Control center; every other page leads back.
            View way = activity instanceof MainActivity ? activity.findViewById(R.id.open_control_center)
                : activity.findViewById(R.id.information_back);
            check(way != null && way.isShown(), "Theme change lost the page's navigation");
            AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(R.string.home_notifications).setMessage(R.string.settings_intro)
                .setPositiveButton(R.string.got_it, null).show();
            check((dialog.getContext().getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == mode,
                "Native dialog ignored selected theme");
            dialog.dismiss();
        });
    }
    private int applied(Activity activity) {
        try { java.lang.reflect.Field field = NavigationActivity.class.getDeclaredField("appliedNight"); field.setAccessible(true); return field.getInt(activity); }
        catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    }
    private void ui(Runnable action) {
        Throwable[] failure = new Throwable[1];
        runOnMainSync(() -> { try { action.run(); } catch (Throwable error) { failure[0] = error; } });
        if (failure[0] != null) throw new AssertionError(failure[0]);
    }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
