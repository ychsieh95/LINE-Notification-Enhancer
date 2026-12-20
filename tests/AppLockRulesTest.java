package cc.holey.linenotificationenhancer;

public final class AppLockRulesTest {
    public static void main(String[] args) {
        // PINs
        assert AppLockRules.valid(AppLockRules.PIN, "123456") && AppLockRules.valid(AppLockRules.PIN, "000000");
        assert !AppLockRules.valid(AppLockRules.PIN, "12345") && !AppLockRules.valid(AppLockRules.PIN, "1234567");
        assert !AppLockRules.valid(AppLockRules.PIN, "12a456") && !AppLockRules.valid(AppLockRules.PIN, null);
        // Patterns
        assert AppLockRules.valid(AppLockRules.PATTERN, "0124") && AppLockRules.valid(AppLockRules.PATTERN, "012345678");
        assert !AppLockRules.valid(AppLockRules.PATTERN, "012") && !AppLockRules.valid(AppLockRules.PATTERN, "0120");
        assert !AppLockRules.valid(AppLockRules.PATTERN, "0129") && !AppLockRules.valid("other", "1234");
        assert AppLockRules.connect("", 4).equals("4");
        assert AppLockRules.connect("0", 2).equals("012") : "a straight line includes the dot between";
        assert AppLockRules.connect("0", 6).equals("036") && AppLockRules.connect("0", 8).equals("048");
        assert AppLockRules.connect("2", 6).equals("246") && AppLockRules.connect("8", 0).equals("840");
        assert AppLockRules.connect("10", 2).equals("102") : "a dot already used is crossed without repeating it";
        assert AppLockRules.connect("0", 5).equals("05") && AppLockRules.connect("0", 7).equals("07");
        assert AppLockRules.connect("01", 0).equals("01") && AppLockRules.connect("01", 9).equals("01");

        // Hashes
        byte[] salt = {1, 2, 3, 4}, other = {1, 2, 3, 5};
        byte[] hash = AppLockRules.hash(AppLockRules.PIN, "1234", salt, 1000);
        assert hash.length == 32;
        assert AppLockRules.matches(AppLockRules.PIN, "1234", salt, 1000, hash);
        assert !AppLockRules.matches(AppLockRules.PIN, "1235", salt, 1000, hash);
        assert !AppLockRules.matches(AppLockRules.PATTERN, "1234", salt, 1000, hash) : "a pattern never matches a PIN";
        assert !AppLockRules.matches(AppLockRules.PIN, "1234", other, 1000, hash);
        assert !AppLockRules.matches(AppLockRules.PIN, "1234", salt, 1000, new byte[0]);

        // Waits
        assert AppLockRules.wait(0) == 0 && AppLockRules.wait(4) == 0;
        assert AppLockRules.wait(5) == 30_000 && AppLockRules.wait(6) == 60_000 && AppLockRules.wait(7) == 120_000;
        assert AppLockRules.wait(10) == 900_000 && AppLockRules.wait(Integer.MAX_VALUE) == 900_000;
        assert AppLockRules.remaining(40_000, 10_000, 5) == 30_000 && AppLockRules.remaining(40_000, 41_000, 5) == 0;
        assert AppLockRules.remaining(9_000_000, 1_000, 5) == 30_000 : "a restart never makes the wait longer";
        assert AppLockRules.remaining(9_000_000, 1_000, 0) == 0;

        // Locking again
        assert AppLockRules.due(1000, 1000, 0) && !AppLockRules.due(1000, 60_999, 60_000) && AppLockRules.due(1000, 61_000, 60_000);
        assert AppLockRules.validTimeout(60_000) == 60_000 && AppLockRules.validTimeout(5) == AppLockRules.DEFAULT_TIMEOUT;
        assert AppLockRules.validTimeout(45 * 60_000) == 45 * 60_000 : "a custom time is kept";
        assert AppLockRules.validTimeout(24 * 60 * 60_000) == 24 * 60 * 60_000 && AppLockRules.validTimeout(1441L * 60_000) == 0;
        assert AppLockRules.validTimeout(-60_000) == 0;
        for (long timeout : AppLockRules.TIMEOUTS) assert AppLockRules.validTimeout(timeout) == timeout;
        System.out.println("App lock rules tests passed");
    }
}
