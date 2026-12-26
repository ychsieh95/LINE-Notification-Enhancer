package cc.holey.linenotificationenhancer;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import java.util.ArrayList;

/** Launch through the real alias and exercise Apply across delayed package-change broadcasts. */
public final class AppIconFlowTest extends Instrumentation {
    private final ArrayList<Activity> opened = new ArrayList<>();
    private static final String[] COLORS = {"Green", "Blue", "Yellow", "Orange", "Brown", "Gray", "Black", "White"};
    @Override public void onCreate(Bundle args) { start(); }
    @Override public void onStart() {
        Bundle result = new Bundle(); int code = Activity.RESULT_OK;
        Context context = getTargetContext();
        android.content.SharedPreferences prefs = AppState.prefs(context);
        boolean hadIcon = prefs.contains("app_icon"), hadColor = prefs.contains("app_icon_color");
        int originalApplied = AppIconSettings.applied(context);
        int originalIcon = AppIconSettings.icon(context);
        String originalColor = AppIconSettings.color(context);
        PackageManager manager = context.getPackageManager();
        ArrayList<ComponentName> aliases = new ArrayList<>();
        ArrayList<Integer> originalStates = new ArrayList<>();
        for (int icon = 1; icon <= 11; icon++) for (String color : COLORS) {
            ComponentName alias = new ComponentName(context.getPackageName(), AppIconSettings.class.getPackage().getName()
                + ".Icon" + icon + color);
            aliases.add(alias); originalStates.add(manager.getComponentEnabledSetting(alias));
        }
        try {
            ComponentName retired = aliases.get(3 * COLORS.length);
            manager.setComponentEnabledSetting(retired, PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP);
            check(AppIconSettings.apply(context), "Enabled retired launcher entry was not cleaned up");
            check(manager.getComponentEnabledSetting(retired) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                "Retired launcher entry remained enabled");
            for (ActivityManager.AppTask task : context.getSystemService(ActivityManager.class).getAppTasks())
                task.finishAndRemoveTask();
            AppIconSettings.set(context, AppIconSettings.appliedIcon(context), AppIconSettings.appliedColor(context));
            MainActivity main = launch(context, true);
            AppIconActivity initial = openIcon(context);
            AppIconActivity page = checkImmediateApply(context, initial);
            ui(() -> {
                int[] identities = {1, 2, 8, 6, 7, 3, 9, 10, 11};
                int[] labels = {R.string.app_icon_dots, R.string.app_icon_line, R.string.app_icon_message_plus,
                    R.string.app_icon_dots_sparkle, R.string.app_icon_line_sparkle, R.string.app_icon_message,
                    R.string.app_icon_stack, R.string.app_icon_bell_inbox, R.string.app_icon_organizer};
                int[] resources = {R.mipmap.app_icon_1_green, R.mipmap.app_icon_2_green, R.mipmap.app_icon_3_green,
                    R.mipmap.app_icon_4_green, R.mipmap.app_icon_5_green, R.mipmap.app_icon_6_green,
                    R.mipmap.app_icon_7_green, R.mipmap.app_icon_8_green, R.mipmap.app_icon_9_green};
                int[] previous = null;
                for (int slot = 0; slot < identities.length; slot++) {
                    android.view.View option = page.findViewById(layoutId(context, identities[slot]));
                    check(option.getContentDescription().equals(page.getString(labels[slot])), "Numbered icon has the wrong label");
                    check(AppIconSettings.resource(identities[slot], "green") == resources[slot], "Numbered artwork does not match its saved identity");
                    int[] current = new int[2]; option.getLocationOnScreen(current);
                    if (previous != null) check(previous[1] < current[1] || previous[1] == current[1] && previous[0] < current[0],
                        "Numbered icon choices are out of order");
                    previous = current;
                }
            });
            int task = page.getTaskId();
            check(SystemDialogs.awaitFocus(this, page.getWindow()), "Icon page did not take focus");
            for (int icon : new int[] {1, 2, 8, 6, 7, 3, 9, 10, 11})
            for (int color : new int[] {R.id.app_icon_color_white, R.id.app_icon_color_black}) {
                ui(() -> {
                    page.findViewById(layoutId(context, icon)).performClick();
                    page.findViewById(color).performClick();
                    check(!AppIconSettings.apply(page), "Applying the same choice changed launcher entries again");
                });
                // DONT_KILL_APP package-change broadcasts may be delayed by the platform.
                long deadline = SystemClock.uptimeMillis() + 12000;
                do {
                    waitForIdleSync();
                    boolean[] focused = new boolean[1];
                    ui(() -> {
                        check(!main.isFinishing() && !main.isDestroyed(), "Applying closed the main screen");
                        check(!page.isFinishing() && !page.isDestroyed(), "Applying closed the icon page");
                        check(page.getTaskId() == task, "Applying replaced the task");
                        focused[0] = page.hasWindowFocus();
                    });
                    check(focused[0] || SystemDialogs.recoverFocus(this, page.getWindow()), "Applying hid the icon page");
                    SystemClock.sleep(250);
                } while (SystemClock.uptimeMillis() < deadline);
                String expected = color == R.id.app_icon_color_white ? "White" : "Black";
                int enabled = 0;
                for (ComponentName alias : aliases) {
                    int state = manager.getComponentEnabledSetting(alias);
                    boolean active = state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        || state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && alias.getClassName().endsWith(".Icon1Green");
                    if (active) {
                        enabled++;
                        check(alias.getClassName().endsWith(".Icon" + icon + expected), "Wrong launcher entry enabled");
                    }
                }
                check(enabled == 1, "Expected exactly one launcher icon");
            }
            context.startActivity(manager.getLaunchIntentForPackage(context.getPackageName()));
            SystemClock.sleep(1000); waitForIdleSync();
            boolean returned = SystemDialogs.awaitFocus(this, main.getWindow());
            ui(() -> {
                check(returned && !main.isDestroyed(), "Launcher tap did not return to the existing main screen");
                check(page.isFinishing(), "Launcher tap did not clear the old detail screen");
            });
            result.putString("stream", "PASS: retired launcher cleanup, no Save action, immediate layout/color apply, direct back, applied-state display and recreation, real launcher entry, stable main/task, white/black apply, delayed package broadcasts, idempotence, one enabled icon, launcher return\n");
        } catch (Throwable failure) {
            code = Activity.RESULT_CANCELED; result.putString("stream", "FAIL: " + failure + "\n");
        } finally {
            // Restore the original launcher state, including any saved-but-unapplied selection.
            for (int pass = 0; pass < 2; pass++) for (int i = 0; i < aliases.size(); i++) {
                int desired = originalStates.get(i);
                boolean enabled = desired == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    || desired == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && i == 0;
                if ((pass == 0) == enabled && manager.getComponentEnabledSetting(aliases.get(i)) != desired)
                    manager.setComponentEnabledSetting(aliases.get(i), desired, PackageManager.DONT_KILL_APP);
            }
            android.content.SharedPreferences.Editor edit = prefs.edit();
            if (hadIcon) edit.putInt("app_icon", originalIcon); else edit.remove("app_icon");
            if (hadColor) edit.putString("app_icon_color", originalColor); else edit.remove("app_icon_color");
            edit.putInt("applied_app_icon", originalApplied).commit();
            NotificationIcons.refresh(context);
            ui(() -> { for (Activity activity : opened) if (!activity.isDestroyed()) activity.finish(); });
        }
        finish(code, result);
    }
    private AppIconActivity openIcon(Context context) {
        AppIconActivity page = (AppIconActivity) startActivitySync(new Intent(context, AppIconActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        opened.add(page); waitForIdleSync(); return page;
    }
    private int layoutId(Context context, int icon) {
        int number = switch (icon) { case 8 -> 3; case 6 -> 4; case 7 -> 5; case 3 -> 6; case 9 -> 7; case 10 -> 8; case 11 -> 9; default -> icon; };
        return context.getResources().getIdentifier("app_icon_" + number, "id", context.getPackageName());
    }
    private int colorId(Context context, String color) {
        return context.getResources().getIdentifier("app_icon_color_" + color, "id", context.getPackageName());
    }
    private AppIconActivity checkImmediateApply(Context context, AppIconActivity initial) {
        int appliedIcon = AppIconSettings.appliedIcon(context); String appliedColor = AppIconSettings.appliedColor(context);
        int nextIcon = appliedIcon == 2 ? 1 : 2;
        String nextColor = appliedColor.equals("yellow") ? "blue" : "yellow";
        ui(() -> {
            android.view.ViewGroup toolbar = (android.view.ViewGroup) initial.findViewById(R.id.information_back).getParent();
            for (int i = 0; i < toolbar.getChildCount(); i++)
                check(!(toolbar.getChildAt(i) instanceof android.widget.ImageButton) || toolbar.getChildAt(i).getId() == R.id.information_back,
                    "App icon page still shows a toolbar Save action");
            check(((android.widget.Checkable) initial.findViewById(layoutId(context, appliedIcon))).isChecked()
                && ((android.widget.Checkable) initial.findViewById(colorId(context, appliedColor))).isChecked(),
                "Page does not show the applied icon");
            initial.findViewById(colorId(context, nextColor)).performClick();
            check(AppIconSettings.appliedColor(context).equals(nextColor) && AppIconSettings.color(context).equals(nextColor),
                "Color choice was not applied immediately");
            initial.findViewById(layoutId(context, nextIcon)).performClick();
            check(AppIconSettings.appliedIcon(context) == nextIcon && AppIconSettings.icon(context) == nextIcon,
                "Layout choice was not applied immediately");
        });
        // Leaving needs no confirmation and keeps the applied choice.
        ui(() -> initial.findViewById(R.id.information_back).performClick());
        waitForIdleSync();
        check(initial.isFinishing(), "Back did not leave the icon page directly");
        check(AppIconSettings.appliedIcon(context) == nextIcon && AppIconSettings.appliedColor(context).equals(nextColor),
            "Leaving changed the applied icon");
        // A saved choice that was never applied (older backup imports) is not shown as applied.
        AppIconSettings.set(context, appliedIcon, appliedColor);
        AppIconActivity reopened = openIcon(context);
        ui(() -> check(((android.widget.Checkable) reopened.findViewById(layoutId(context, nextIcon))).isChecked()
            && ((android.widget.Checkable) reopened.findViewById(colorId(context, nextColor))).isChecked(),
            "Reopened page does not show the launcher icon"));
        ActivityMonitor monitor = addMonitor(AppIconActivity.class.getName(), null, false);
        ui(reopened::recreate);
        AppIconActivity restored = (AppIconActivity) waitForMonitorWithTimeout(monitor, 5000); removeMonitor(monitor);
        check(restored != null, "Icon page was not recreated"); opened.add(restored); waitForIdleSync();
        ui(() -> check(((android.widget.Checkable) restored.findViewById(layoutId(context, nextIcon))).isChecked(),
            "Recreation lost the applied layout"));
        return restored;
    }
    private MainActivity launch(Context context, boolean fresh) {
        ActivityMonitor monitor = addMonitor(MainActivity.class.getName(), null, false);
        Intent launch = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        check(launch != null, "No launcher intent");
        if (fresh) launch.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(launch);
        MainActivity main = (MainActivity) waitForMonitorWithTimeout(monitor, 5000);
        removeMonitor(monitor);
        check(main != null, "Launcher did not open the stable main screen");
        opened.add(main); waitForIdleSync();
        return main;
    }
    private void ui(Runnable action) {
        Throwable[] failure = new Throwable[1];
        runOnMainSync(() -> { try { action.run(); } catch (Throwable error) { failure[0] = error; } });
        if (failure[0] != null) throw new AssertionError(failure[0]);
    }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
