package cc.holey.linenotificationenhancer;

import android.view.View;
import java.lang.reflect.Method;
import java.util.List;

/** Release-safe bridge: the controller class exists only in the debug source set. */
final class ScreenshotDemo {
    private static final String CONTROLLER = "cc.holey.linenotificationenhancer.DebugScreenshotController";
    // Notification processing checks the demo state several times. Resolve the optional class
    // once so production builds do not throw a ClassNotFoundException on every check.
    private static final Class<?> controller = findController();
    private ScreenshotDemo() {}

    private static Class<?> findController() {
        try { return Class.forName(CONTROLLER); }
        catch (ClassNotFoundException absent) { return null; }
    }

    static boolean active() { return Boolean.TRUE.equals(call("active")); }
    static String scenario() { Object value = call("scenario"); return value instanceof String ? (String) value : null; }
    @SuppressWarnings("unchecked")
    static List<MessageBuffer.Chat> conversations() {
        Object value = call("conversations");
        return value instanceof List ? (List<MessageBuffer.Chat>) value : null;
    }
    static long now() { return active() ? DemoFixtures.REFERENCE_TIME : System.currentTimeMillis(); }
    /** The demo's theme, "white" or "dark", so screenshots can show both appearances. */
    static String theme() { Object value = call("theme"); return "dark".equals(value) ? "dark" : "white"; }
    /** The demo's accent color; green unless a capture asks for another. */
    static String color() { Object value = call("color"); return value instanceof String ? (String) value : "green"; }
    static ThemePreset preset() {
        Object value = call("preset");
        return value instanceof ThemePreset ? (ThemePreset) value : ThemePreset.CLASSIC;
    }
    static String birdScene() {
        Object value = call("birdScene");
        return value instanceof String ? (String) value : "perch";
    }
    static String menuBird() {
        Object value = call("menuBird");
        return value instanceof String ? (String) value : "";
    }
    static void setPreset(ThemePreset preset) {
        if (controller == null) return;
        try {
            controller.getDeclaredMethod("setPreset", ThemePreset.class).invoke(null, preset);
        } catch (ReflectiveOperationException ignored) {
            // The controller is absent from production builds.
        }
    }
    static String locale() { Object value = call("locale"); return value instanceof String ? (String) value : null; }
    static void setLocale(String locale) {
        try {
            Class.forName(CONTROLLER).getDeclaredMethod("setLocale", String.class).invoke(null, locale);
        } catch (ReflectiveOperationException ignored) {
            // The controller is absent from production builds.
        }
    }
    /** Leaves demo mode, so the normal launcher icon never shows fictional data in the same process. */
    static void deactivate() { call("deactivate"); }
    static boolean deleteConversation(String id) {
        try {
            Object value = Class.forName(CONTROLLER).getDeclaredMethod("deleteConversation", String.class).invoke(null, id);
            return Boolean.TRUE.equals(value);
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }
    static boolean pinned(String id) {
        try {
            return Boolean.TRUE.equals(Class.forName(CONTROLLER).getDeclaredMethod("pinned", String.class).invoke(null, id));
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }
    static void setPinned(String id, boolean pinned) {
        try {
            Class.forName(CONTROLLER).getDeclaredMethod("setPinned", String.class, boolean.class).invoke(null, id, pinned);
        } catch (ReflectiveOperationException ignored) {
            // The controller is absent from production builds.
        }
    }
    static boolean hidden(String id) {
        try {
            return Boolean.TRUE.equals(Class.forName(CONTROLLER).getDeclaredMethod("hidden", String.class).invoke(null, id));
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }
    static void setHidden(String id, boolean hidden) {
        try {
            Class.forName(CONTROLLER).getDeclaredMethod("setHidden", String.class, boolean.class).invoke(null, id, hidden);
        } catch (ReflectiveOperationException ignored) {
            // The controller is absent from production builds.
        }
    }
    /** A notification mode tried in demo mode, or -1 for the fixture's own. */
    static int mode(String id) {
        try {
            Object mode = Class.forName(CONTROLLER).getDeclaredMethod("mode", String.class).invoke(null, id);
            return mode instanceof Integer ? (Integer) mode : -1;
        } catch (ReflectiveOperationException ignored) {
            return -1;
        }
    }
    static void setMode(String id, int mode) {
        try {
            Class.forName(CONTROLLER).getDeclaredMethod("setMode", String.class, int.class).invoke(null, id, mode);
        } catch (ReflectiveOperationException ignored) {
            // The controller is absent from production builds.
        }
    }
    /** Enhancement tried in demo mode: 1 on, 0 off, or -1 for the fixture's own. */
    static int enabled(String id) {
        try {
            Object on = Class.forName(CONTROLLER).getDeclaredMethod("enabled", String.class).invoke(null, id);
            return on instanceof Integer ? (Integer) on : -1;
        } catch (ReflectiveOperationException ignored) {
            return -1;
        }
    }
    static void setEnabled(String id, boolean on) {
        try {
            Class.forName(CONTROLLER).getDeclaredMethod("setEnabled", String.class, boolean.class).invoke(null, id, on);
        } catch (ReflectiveOperationException ignored) {
            // The controller is absent from production builds.
        }
    }
    static void markReady(View view) {
        if (active()) view.setContentDescription("screenshot-ready:" + scenario());
    }

    private static Object call(String name) {
        if (controller == null) return null;
        try {
            Method method = controller.getDeclaredMethod(name);
            return method.invoke(null);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }
}
