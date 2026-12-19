package cc.holey.linenotificationenhancer;

public final class PhoneMakersTest {
    public static void main(String[] args) {
        assert PhoneMakers.SAMSUNG.equals(PhoneMakers.family("samsung", "samsung")) : "Samsung";
        assert PhoneMakers.XIAOMI.equals(PhoneMakers.family("Xiaomi", "Redmi")) : "Redmi";
        assert PhoneMakers.XIAOMI.equals(PhoneMakers.family("Xiaomi", "POCO")) : "POCO";
        assert PhoneMakers.XIAOMI.equals(PhoneMakers.family("Xiaomi", "Xiaomi")) : "Xiaomi";
        assert PhoneMakers.OPPO.equals(PhoneMakers.family("OPPO", "OPPO")) : "OPPO";
        assert PhoneMakers.OPPO.equals(PhoneMakers.family("realme", "realme")) : "realme";
        assert PhoneMakers.OPPO.equals(PhoneMakers.family("OnePlus", "OnePlus")) : "OnePlus";
        assert PhoneMakers.VIVO.equals(PhoneMakers.family("vivo", "iQOO")) : "iQOO";
        assert PhoneMakers.VIVO.equals(PhoneMakers.family("vivo", "vivo")) : "vivo";
        assert PhoneMakers.HUAWEI.equals(PhoneMakers.family("HUAWEI", "HUAWEI")) : "Huawei";
        assert PhoneMakers.HUAWEI.equals(PhoneMakers.family("HONOR", "HONOR")) : "Honor";
        assert PhoneMakers.family("Google", "google") == null : "Pixel needs no maker steps";
        assert PhoneMakers.family("motorola", "motorola") == null : "Near-stock Android";
        assert PhoneMakers.family(null, null) == null && PhoneMakers.family("", " ") == null : "Missing values";
        assert PhoneMakers.family("samsungish", "other") == null : "Only exact names match";
        System.out.println("PhoneMakersTest passed");
    }
}
