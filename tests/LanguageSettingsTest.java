package cc.holey.linenotificationenhancer;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.SystemClock;
import java.util.ArrayList;

/** Exercise real language-button clicks and the resulting saved-state recreation. */
public final class LanguageSettingsTest extends Instrumentation {
    private final ArrayList<Activity> opened = new ArrayList<>();
    private volatile int creations;

    @Override public void callActivityOnCreate(Activity activity, Bundle state) {
        creations++;
        super.callActivityOnCreate(activity, state);
    }

    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }

    @Override public void onStart() {
        Bundle result = new Bundle();
        int code = Activity.RESULT_OK;
        SharedPreferences prefs = AppState.prefs(getTargetContext());
        boolean hadLanguage = prefs.contains("language");
        String original = prefs.getString("language", "system");
        try {
            prefs.edit().putString("language", "en-US").commit();
            for (Class<? extends Activity> page : java.util.List.<Class<? extends Activity>>of(ThemeActivity.class)) {
                Activity current = open(page);
                current = change(current, 2, "zh-TW");
                check("zh-TW".equals(prefs.getString("language", "")), "Chinese selection was not saved");
                current = change(current, 1, "en-US");
                runOnMainSync(current::finish);
            }
            DebugScreenshotController.activate("themes", "en-US");
            for (Class<? extends Activity> page : java.util.List.<Class<? extends Activity>>of(ThemeActivity.class)) {
                Activity current = open(page);
                current = change(current, 2, "zh-TW");
                check("週末散步團".equals(ScreenshotDemo.conversations().get(0).title),
                    "Fake messages did not follow Chinese selection");
                check("en-US".equals(prefs.getString("language", "")), "Preview changed saved language");
                current = change(current, 1, "en-US");
                check("Weekend Walk".equals(ScreenshotDemo.conversations().get(0).title),
                    "Fake messages did not follow English selection");
                current = change(current, 0, "system");
                check("en-US".equals(prefs.getString("language", "")), "System preview changed saved language");
                runOnMainSync(current::finish);
                ScreenshotDemo.setLocale("en-US");
            }
            result.putString("stream", "PASS: Appearance language choices, stable recreation, English/Chinese/system previews, localized fake messages, unchanged saved preview settings\n");
        } catch (Throwable failure) {
            code = Activity.RESULT_CANCELED;
            result.putString("stream", "FAIL: " + failure + "\n");
        } finally {
            runOnMainSync(() -> {
                for (Activity activity : opened) if (!activity.isDestroyed()) activity.finish();
                try {
                    java.lang.reflect.Field selected = DebugScreenshotController.class.getDeclaredField("selected");
                    selected.setAccessible(true); selected.set(null, null);
                } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
                SharedPreferences.Editor restore = prefs.edit();
                if (hadLanguage) restore.putString("language", original); else restore.remove("language");
                restore.commit();
            });
            finish(code, result);
        }
    }

    private Activity open(Class<? extends Activity> page) {
        Activity activity = startActivitySync(new Intent(getTargetContext(), page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        opened.add(activity); return activity;
    }

    private Activity change(Activity activity, int option, String tag) {
        int before = creations;
        ActivityMonitor monitor = addMonitor(activity.getClass().getName(), null, false);
        try {
            // Same path as choosing an option in the Appearance language sheet.
            runOnMainSync(() -> LanguageSettings.choose(activity, option));
            Activity translated = waitForMonitorWithTimeout(monitor, 5000);
            check(translated != null, "Language selection did not recreate " + activity.getClass().getSimpleName());
            opened.add(translated);
            SystemClock.sleep(750);
            check(creations == before + 1, "Language selection caused repeated recreation: " + (creations - before));
            runOnMainSync(() -> {
                check(!translated.isDestroyed() && !translated.isChangingConfigurations(), "Translated page did not settle");
                check(LanguageSettings.selectedIndex(translated) == option, "Recreated page reverted the language selection");
                String desired = "system".equals(tag)
                    ? android.content.res.Resources.getSystem().getConfiguration().getLocales().get(0).getLanguage()
                    : java.util.Locale.forLanguageTag(tag).getLanguage();
                check(desired.equals(translated.getResources().getConfiguration().getLocales().get(0).getLanguage()),
                    "Translated page retained its previous locale");
            });
            return translated;
        } finally { removeMonitor(monitor); }
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
