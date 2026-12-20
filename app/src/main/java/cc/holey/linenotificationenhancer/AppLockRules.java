package cc.holey.linenotificationenhancer;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** The app lock's rules, free of Android classes: valid secrets, their hashes, retry waits, and when to lock again. */
final class AppLockRules {
    private AppLockRules() { }

    static final String PIN = "pin", PATTERN = "pattern";
    static final int PIN_LENGTH = 6, MIN_DOTS = 4;
    static final int ITERATIONS = 120_000;
    static final long MINUTE = 60_000;
    /** The suggested times the app can be left before it asks to unlock again; 0 asks every time. */
    static final long[] TIMEOUTS = {0, MINUTE, 5 * MINUTE, 15 * MINUTE, 30 * MINUTE, 60 * MINUTE};
    /** The longest custom time, one day. */
    static final int MAX_TIMEOUT_MINUTES = 24 * 60;
    static final long DEFAULT_TIMEOUT = 0;
    /** Wrong attempts allowed before each further one brings a longer wait. */
    static final int FREE_ATTEMPTS = 5;
    private static final long FIRST_WAIT = 30_000, LONGEST_WAIT = 15 * 60_000;

    /** A PIN is 6 digits. A pattern is at least 4 different dots, numbered 0 to 8 from the top left by rows. */
    static boolean valid(String kind, String secret) {
        if (secret == null) return false;
        if (PIN.equals(kind)) return secret.matches("[0-9]{" + PIN_LENGTH + "}");
        return PATTERN.equals(kind) && secret.matches("[0-8]{" + MIN_DOTS + ",9}") && secret.chars().distinct().count() == secret.length();
    }

    /** Adds {@code dot} to a pattern, with the dot the line crosses on the way if it is not used yet. */
    static String connect(String pattern, int dot) {
        if (dot < 0 || dot > 8 || pattern.indexOf('0' + dot) >= 0) return pattern;
        if (!pattern.isEmpty()) {
            int last = pattern.charAt(pattern.length() - 1) - '0';
            int rows = last / 3 + dot / 3, columns = last % 3 + dot % 3;
            if (rows % 2 == 0 && columns % 2 == 0) {
                int middle = rows / 2 * 3 + columns / 2;
                if (pattern.indexOf('0' + middle) < 0) pattern += middle;
            }
        }
        return pattern + dot;
    }

    static byte[] hash(String kind, String secret, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec((kind + ":" + secret).toCharArray(), salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException impossible) {
            // Every Android version the app supports provides this algorithm.
            throw new IllegalStateException(impossible);
        } finally {
            spec.clearPassword();
        }
    }

    static boolean matches(String kind, String secret, byte[] salt, int iterations, byte[] expected) {
        return expected.length > 0 && MessageDigest.isEqual(hash(kind, secret, salt, iterations), expected);
    }

    /** The wait after this many wrong attempts in a row: none at first, then 30 seconds, doubling up to 15 minutes. */
    static long wait(int failures) {
        if (failures < FREE_ATTEMPTS) return 0;
        return Math.min(LONGEST_WAIT, FIRST_WAIT << Math.min(failures - FREE_ATTEMPTS, 10));
    }

    /**
     * What is left of a wait that ends at {@code until}, on the clock that counts from the last restart.
     * Restarting the phone resets that clock, so the rest is never longer than the whole wait.
     */
    static long remaining(long until, long now, int failures) {
        return Math.max(0, Math.min(until - now, wait(failures)));
    }

    /** Whether the app, left at {@code leftAt}, has been away long enough to lock. */
    static boolean due(long leftAt, long now, long timeout) { return now - leftAt >= timeout; }

    static long validTimeout(long value) {
        return value >= 0 && value <= MAX_TIMEOUT_MINUTES * MINUTE && value % MINUTE == 0 ? value : DEFAULT_TIMEOUT;
    }
}
