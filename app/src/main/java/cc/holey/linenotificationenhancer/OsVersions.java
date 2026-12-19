package cc.holey.linenotificationenhancer;

import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The manufacturer's name and version for the system, such as "One UI 9.0", read from the system properties
 * each manufacturer sets. Returns null on stock Android or an unrecognized system, where the Android version
 * already says everything.
 */
final class OsVersions {
    private static final Pattern NUMBER = Pattern.compile("(\\d+(?:\\.\\d+)*)");
    private OsVersions() { }

    /** Reads {@code properties} (a system property getter that returns "" when unset) for the running system. */
    static String describe(String manufacturer, Function<String, String> properties) {
        String oneUi = oneUi(properties.apply("ro.build.version.oneui"));
        if (oneUi != null) return oneUi;
        String hyperOs = number(properties.apply("ro.mi.os.version.name"));
        if (hyperOs != null) return "HyperOS " + hyperOs;
        String miui = number(properties.apply("ro.miui.ui.version.name"));
        if (miui != null) return "MIUI " + miui;
        String oplus = number(properties.apply("ro.build.version.oplusrom"));
        if (oplus != null) {
            String maker = manufacturer == null ? "" : manufacturer.toLowerCase(Locale.ROOT);
            return (maker.contains("oneplus") ? "OxygenOS " : maker.contains("realme") ? "realme UI " : "ColorOS ") + oplus;
        }
        String magic = number(properties.apply("ro.build.version.magic"));
        if (magic != null) return "MagicOS " + magic;
        String emui = number(properties.apply("ro.build.version.emui"));
        if (emui != null) return "EMUI " + emui;
        String vivoName = clean(properties.apply("ro.vivo.os.name")), vivo = number(properties.apply("ro.vivo.os.version"));
        if (vivo != null) return (vivoName.isEmpty() ? "Funtouch OS" : vivoName) + " " + vivo;
        return null;
    }

    /**
     * The manufacturer and model, such as "samsung SM-S9110", with the manufacturer spelled as the phone maker
     * reports it. The manufacturer is not repeated when the model already starts with it.
     */
    static String deviceModel(String manufacturer, String model) {
        String maker = clean(manufacturer), name = clean(model);
        if (maker.isEmpty() || name.toLowerCase(Locale.ROOT).startsWith(maker.toLowerCase(Locale.ROOT))) return name;
        return (maker + " " + name).trim();
    }

    /** Samsung encodes One UI as MMmmpp: 90000 is One UI 9.0, 60100 is 6.1, and 50101 is 5.1.1. */
    static String oneUi(String value) {
        String text = clean(value);
        if (!text.matches("\\d{5,6}")) return null;
        int code = Integer.parseInt(text), major = code / 10000, minor = code / 100 % 100, patch = code % 100;
        if (major < 1) return null;
        return "One UI " + major + "." + minor + (patch > 0 ? "." + patch : "");
    }

    /** The first dotted number in a value such as "V14", "OS2.0", or "EmotionUI_14.2.0". */
    static String number(String value) {
        Matcher matcher = NUMBER.matcher(clean(value));
        return matcher.find() ? matcher.group(1) : null;
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }
}
