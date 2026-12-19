package cc.holey.linenotificationenhancer;

import android.app.Activity;

final class LanguageSettings {
    private static final String[] TAGS = {"system", "en-US", "zh-TW"};
    private LanguageSettings() { }

    static CharSequence[] labels(Activity activity) {
        return new CharSequence[] {activity.getString(R.string.system_settings), activity.getString(R.string.english_us),
            activity.getString(R.string.traditional_chinese_tw)};
    }

    private static String current(Activity activity) {
        return ScreenshotDemo.locale() != null ? ScreenshotDemo.locale()
            : AppState.prefs(activity).getString("language", "system");
    }

    /** The chosen language for summaries; System language rather than System settings, which the theme also uses. */
    static String summaryName(Activity activity) {
        int index = selectedIndex(activity);
        return index == 0 ? activity.getString(R.string.system_language) : labels(activity)[index].toString();
    }

    static int selectedIndex(Activity activity) {
        String current = current(activity);
        for (int i = 0; i < TAGS.length; i++) if (TAGS[i].equals(current)) return i;
        return 0;
    }

    /** Saves the language at {@code index} in {@link #labels} and rebuilds the page in it. */
    static void choose(Activity activity, int index) {
        if (TAGS[index].equals(current(activity))) return;
        if (ScreenshotDemo.active()) ScreenshotDemo.setLocale(TAGS[index]);
        else {
            AppState.prefs(activity).edit().putString("language", TAGS[index]).apply();
            if (LineNotificationService.instance != null) LineNotificationService.instance.updateLanguage();
        }
        if (activity instanceof NavigationActivity) ((NavigationActivity) activity).restart();
        else activity.recreate();
    }
}
