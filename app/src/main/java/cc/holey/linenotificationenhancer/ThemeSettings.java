package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

final class ThemeSettings {
    static int nightMode(Context context) {
        if (ScreenshotDemo.active()) return "dark".equals(ScreenshotDemo.theme()) ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO;
        String choice = AppState.prefs(context).getString("theme", "system");
        if ("dark".equals(choice)) return Configuration.UI_MODE_NIGHT_YES;
        if ("white".equals(choice)) return Configuration.UI_MODE_NIGHT_NO;
        return Resources.getSystem().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
    }
    static Context context(Context base) {
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | nightMode(base);
        return base.createConfigurationContext(config);
    }
    static String name(Context context) {
        String choice = ScreenshotDemo.active() ? ScreenshotDemo.theme() : AppState.prefs(context).getString("theme", "system");
        return context.getString("dark".equals(choice) ? R.string.theme_dark
            : "white".equals(choice) ? R.string.theme_white : R.string.system_settings);
    }
}
