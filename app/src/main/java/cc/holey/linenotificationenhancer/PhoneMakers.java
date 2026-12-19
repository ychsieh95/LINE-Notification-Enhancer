package cc.holey.linenotificationenhancer;

import java.util.Locale;

/**
 * Groups phone makers whose own battery managers can stop the app in the background and not restart it,
 * so the Permissions page can show that maker's steps. Phones of one group share the same settings.
 */
final class PhoneMakers {
    static final String SAMSUNG = "samsung", XIAOMI = "xiaomi", OPPO = "oppo", VIVO = "vivo", HUAWEI = "huawei";
    private PhoneMakers() { }

    /**
     * The group for a phone's manufacturer and brand, as Android reports them, or null for any other phone,
     * including Pixel and near-stock Android, which need nothing beyond Unrestricted battery use.
     */
    static String family(String manufacturer, String brand) {
        String maker = lower(manufacturer), name = lower(brand);
        if (is(maker, name, "samsung")) return SAMSUNG;
        // Redmi and POCO phones report Xiaomi as their manufacturer, but check the brand too.
        if (is(maker, name, "xiaomi", "redmi", "poco")) return XIAOMI;
        // OPPO, realme, and OnePlus share the same ColorOS-based battery settings.
        if (is(maker, name, "oppo", "realme", "oneplus")) return OPPO;
        // iQOO phones are made by vivo.
        if (is(maker, name, "vivo", "iqoo")) return VIVO;
        // Honor phones keep Huawei's launch management, including on MagicOS.
        if (is(maker, name, "huawei", "honor")) return HUAWEI;
        return null;
    }

    private static boolean is(String maker, String brand, String... names) {
        for (String name : names) if (maker.equals(name) || brand.equals(name)) return true;
        return false;
    }

    private static String lower(String value) { return value == null ? "" : value.trim().toLowerCase(Locale.ROOT); }
}
