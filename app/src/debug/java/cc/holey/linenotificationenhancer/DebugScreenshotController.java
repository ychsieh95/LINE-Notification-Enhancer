package cc.holey.linenotificationenhancer;

import java.util.List;
import java.util.HashSet;
import java.util.Set;

/** Process-local selector. It never reads or writes production preferences or message storage. */
final class DebugScreenshotController {
    private static String selected;
    private static String language = "zh-TW";
    private static String appearance = "white", accent = "green";
    private static ThemePreset preset = ThemePreset.CLASSIC;
    private static String birdScene = "perch";
    private static String menuBird = "";
    private static final Set<String> deleted = new HashSet<>(), pins = new HashSet<>(), hides = new HashSet<>();
    static void activate(String scenario, String locale) { activate(scenario, locale, "white", "green"); }
    static void activate(String scenario, String locale, String theme, String color) {
        activate(scenario, locale, theme, color, ThemePreset.CLASSIC);
    }
    static void activate(String scenario, String locale, String theme, String color, ThemePreset themePreset) {
        selected = scenario; language = locale; appearance = theme; accent = color; preset = themePreset;
        birdScene = "perch";
        menuBird = "";
        deleted.clear(); pins.clear(); hides.clear(); modes.clear(); enabled.clear();
    }
    static String theme() { return appearance; }
    static String color() { return accent; }
    static ThemePreset preset() { return preset; }
    static void setPreset(ThemePreset value) { preset = value; }
    static String birdScene() { return birdScene; }
    static void setBirdScene(String scene) { birdScene = scene; }
    static String menuBird() { return menuBird; }
    static void setMenuBird(String bird) { menuBird = bird; }
    static void setLocale(String locale) { language = locale; }
    static void deactivate() {
        activate(null, "zh-TW", "white", "green");
    }
    static boolean active() { return selected != null; }
    static String scenario() { return selected; }
    static String locale() { return active() ? language : null; }
    static List<MessageBuffer.Chat> conversations() {
        String locale = "system".equals(language)
            ? ("zh".equals(android.content.res.Resources.getSystem().getConfiguration().getLocales().get(0).getLanguage())
                ? "zh-TW" : "en-US") : language;
        if (!active()) return null;
        if ("empty-conversations".equals(selected)) return List.of();
        List<MessageBuffer.Chat> conversations = DemoFixtures.conversations(locale);
        conversations.removeIf(chat -> deleted.contains(chat.id));
        return conversations;
    }
    private static final java.util.Map<String, Integer> modes = new java.util.HashMap<>();
    static int mode(String id) { Integer mode = active() ? modes.get(id) : null; return mode == null ? -1 : mode; }
    static void setMode(String id, int mode) { if (!active()) return; if (mode < 0) modes.remove(id); else modes.put(id, mode); }
    private static final java.util.Map<String, Boolean> enabled = new java.util.HashMap<>();
    static int enabled(String id) { Boolean on = active() ? enabled.get(id) : null; return on == null ? -1 : on ? 1 : 0; }
    static void setEnabled(String id, boolean on) { if (active()) enabled.put(id, on); }
    static boolean deleteConversation(String id) { pins.remove(id); hides.remove(id); modes.remove(id); enabled.remove(id); return active() && deleted.add(id); }
    static boolean pinned(String id) { return active() && pins.contains(id); }
    static void setPinned(String id, boolean pinned) { if (!active()) return; if (pinned) pins.add(id); else pins.remove(id); }
    static boolean hidden(String id) { return active() && hides.contains(id); }
    static void setHidden(String id, boolean hidden) { if (!active()) return; if (hidden) hides.add(id); else hides.remove(id); }
}
