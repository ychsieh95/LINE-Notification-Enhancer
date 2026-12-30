package cc.holey.linenotificationenhancer;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import java.util.Set;

/** Debug-only ADB and launcher entry point for deterministic screenshot scenarios. */
public final class ScreenshotDemoActivity extends Activity {
    public static final String EXTRA_SCENARIO = "scenario";
    private static final Set<String> SCENARIOS = Set.of("home", "conversations", "empty-conversations", "conversation-detail", "settings",
        "themes", "notification-layout", "app-icons", "support-thanks", "support-tiers");

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        // The debug-only launcher icon sends no extras: open Conversations in the device language.
        boolean launcher = Intent.ACTION_MAIN.equals(getIntent().getAction()) && !getIntent().hasExtra(EXTRA_SCENARIO);
        if (launcher) getIntent().putExtra(EXTRA_SCENARIO, "conversations").putExtra("locale",
            "zh".equals(getResources().getConfiguration().getLocales().get(0).getLanguage()) ? "zh-TW" : "en-US");
        String scenario = getIntent().getStringExtra(EXTRA_SCENARIO);
        if (!SCENARIOS.contains(scenario)) {
            Log.e("ScreenshotDemo", "Unsupported scenario: " + scenario);
            throw new IllegalArgumentException("Unsupported screenshot scenario: " + scenario);
        }
        String locale = getIntent().getStringExtra("locale");
        if (!Set.of("zh-TW", "en-US").contains(locale)) {
            Log.e("ScreenshotDemo", "Unsupported locale: " + locale);
            throw new IllegalArgumentException("Unsupported screenshot locale: " + locale);
        }
        // Optional: --es theme dark and --es color blue|yellow|gray capture the other appearances.
        String theme = "dark".equals(getIntent().getStringExtra("theme")) ? "dark" : "white";
        String color = getIntent().getStringExtra("color");
        if (!Set.of("blue", "yellow", "gray").contains(color)) color = "green";
        ThemePreset preset = ThemePreset.fromValue(getIntent().getStringExtra("preset"));
        DebugScreenshotController.activate(scenario, locale, theme, color, preset);
        if ("flight".equals(getIntent().getStringExtra("birds"))) DebugScreenshotController.setBirdScene("flight");
        String menuBird = getIntent().getStringExtra("menu-bird");
        if ("perch".equals(menuBird) || "peek".equals(menuBird)) DebugScreenshotController.setMenuBird(menuBird);
        Intent target;
        // Home is now the Control center: status, setup, and every settings category.
        if ("home".equals(scenario)) target = new Intent(this, ControlCenterActivity.class);
        else if ("settings".equals(scenario)) target = new Intent(this, SettingsActivity.class);
        else if ("themes".equals(scenario)) target = new Intent(this, ThemeActivity.class);
        else if ("notification-layout".equals(scenario)) target = new Intent(this, NotificationLayoutActivity.class);
        else if ("app-icons".equals(scenario)) target = new Intent(this, AppIconActivity.class);
        // Support development: the lovebirds' thank-you, played as if a contribution had just completed, or the
        // tiers, which have fictional prices in standalone builds.
        else if ("support-thanks".equals(scenario) || "support-tiers".equals(scenario)) target = new Intent(this, SupportActivity.class);
        else {
            target = new Intent(this, MainActivity.class);
            if ("conversation-detail".equals(scenario)) target.putExtra(ConversationShortcuts.EXTRA_CHAT, DemoFixtures.DETAIL_ID);
        }
        target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(target);
        finish();
    }
}
