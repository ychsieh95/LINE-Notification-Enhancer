package cc.holey.linenotificationenhancer;

import java.util.Map;

public final class OsVersionsTest {
    public static void main(String[] args) {
        assert "One UI 9.0".equals(OsVersions.oneUi("90000")) : "One UI 9.0";
        assert "One UI 6.1".equals(OsVersions.oneUi("60100")) : "One UI minor version";
        assert "One UI 5.1.1".equals(OsVersions.oneUi("50101")) : "One UI patch version";
        assert OsVersions.oneUi("") == null && OsVersions.oneUi(null) == null : "Missing One UI version";
        assert OsVersions.oneUi("abc") == null && OsVersions.oneUi("00000") == null : "Invalid One UI version";

        assert "One UI 9.0".equals(describe("samsung", Map.of("ro.build.version.oneui", "90000"))) : "Samsung";
        assert "HyperOS 2.0".equals(describe("Xiaomi", Map.of("ro.mi.os.version.name", "OS2.0", "ro.miui.ui.version.name", "V816"))) : "HyperOS wins over MIUI";
        assert "MIUI 14".equals(describe("Xiaomi", Map.of("ro.miui.ui.version.name", "V14"))) : "MIUI";
        assert "OxygenOS 15.0.0".equals(describe("OnePlus", Map.of("ro.build.version.oplusrom", "V15.0.0"))) : "OnePlus";
        assert "ColorOS 15.0".equals(describe("OPPO", Map.of("ro.build.version.oplusrom", "V15.0"))) : "OPPO";
        assert "realme UI 6.0".equals(describe("realme", Map.of("ro.build.version.oplusrom", "V6.0"))) : "realme";
        assert "EMUI 14.2.0".equals(describe("HUAWEI", Map.of("ro.build.version.emui", "EmotionUI_14.2.0"))) : "EMUI";
        assert "MagicOS 8.0".equals(describe("HONOR", Map.of("ro.build.version.magic", "MagicOS_8.0", "ro.build.version.emui", "EmotionUI_14.0"))) : "MagicOS wins over EMUI";
        assert "OriginOS 5.0".equals(describe("vivo", Map.of("ro.vivo.os.name", "OriginOS", "ro.vivo.os.version", "5.0"))) : "vivo";
        assert describe("Google", Map.of()) == null : "Stock Android has no separate OS version";
        assert "samsung SM-S9110".equals(OsVersions.deviceModel("samsung", "SM-S9110")) : "Manufacturer keeps the maker's spelling";
        assert "OnePlus CPH2581".equals(OsVersions.deviceModel("OnePlus", "CPH2581")) : "Manufacturer casing is kept";
        assert "HUAWEI ALN-AL00".equals(OsVersions.deviceModel("HUAWEI", "ALN-AL00")) : "Upper-case manufacturer is kept";
        assert "Google Pixel 9".equals(OsVersions.deviceModel("Google", "Pixel 9")) : "Manufacturer before model";
        assert "motorola edge 50".equals(OsVersions.deviceModel("motorola", "motorola edge 50")) : "Manufacturer is not repeated";
        assert "SM-S9110".equals(OsVersions.deviceModel("", "SM-S9110")) && "".equals(OsVersions.deviceModel(null, null)) : "Missing values";
        System.out.println("OsVersionsTest passed");
    }

    private static String describe(String manufacturer, Map<String, String> properties) {
        return OsVersions.describe(manufacturer, key -> properties.getOrDefault(key, ""));
    }
}
