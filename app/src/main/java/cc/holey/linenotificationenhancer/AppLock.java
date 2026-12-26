package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * The optional app lock. Its settings have their own private file, so backups, imports, and resets never touch
 * them, and only a salted hash of the PIN or pattern is kept. Whether the app is unlocked is kept in memory:
 * a new process always starts locked.
 */
final class AppLock {
    private AppLock() { }

    private static final String KIND = "kind", SALT = "salt", HASH = "hash", ITERATIONS = "iterations",
        TIMEOUT = "timeout", BIOMETRICS = "biometrics", FAILURES = "failures", WAIT_UNTIL = "wait_until";

    private static boolean unlocked;
    /** App pages that are started now, and when the last one stopped; 0 while one is started. */
    private static int started;
    private static long leftAt;

    private static SharedPreferences prefs(Context context) { return context.getSharedPreferences("app_lock", Context.MODE_PRIVATE); }

    static boolean enabled(Context context) { return kind(context) != null; }

    /** {@link AppLockRules#PIN}, {@link AppLockRules#PATTERN}, or null while the lock is off. */
    static String kind(Context context) { return prefs(context).getString(KIND, null); }

    /** Whether app pages must stay covered. The debug-only screenshot demo shows fictional data and is never locked. */
    static boolean locked(Context context) { return !unlocked && !ScreenshotDemo.active() && enabled(context); }

    static void unlock(Context context) {
        unlocked = true;
        prefs(context).edit().remove(FAILURES).remove(WAIT_UNTIL).apply();
    }

    // ---------------------------------------------------------------- locking again

    static void pageStarted(Context context) {
        if (started++ == 0 && leftAt != 0 && AppLockRules.due(leftAt, SystemClock.elapsedRealtime(), timeout(context))) unlocked = false;
        leftAt = 0;
    }

    /** {@code rebuilding} is true when the page only stops to be rebuilt, as on rotation. */
    static void pageStopped(boolean rebuilding) {
        if (--started == 0 && !rebuilding) leftAt = SystemClock.elapsedRealtime();
    }

    /** The page the person left for something else, and when. */
    private static java.lang.ref.WeakReference<Object> leaving;
    private static long leavingAt;

    static void pageLeaving(Object page) {
        leaving = new java.lang.ref.WeakReference<>(page);
        leavingAt = SystemClock.elapsedRealtime();
    }

    /**
     * Android stops a page only a moment after another app covers it, so someone who returns quickly finds it
     * still started. The same page resuming after it was left, with no other app page in between, was away too.
     */
    static void pageResumed(Context page) {
        if (leaving != null && leaving.get() == page && AppLockRules.due(leavingAt, SystemClock.elapsedRealtime(), timeout(page))) unlocked = false;
        leaving = null;
    }

    static long timeout(Context context) {
        return AppLockRules.validTimeout(prefs(context).getLong(TIMEOUT, AppLockRules.DEFAULT_TIMEOUT));
    }

    static void setTimeout(Context context, long value) { prefs(context).edit().putLong(TIMEOUT, value).apply(); }

    static boolean biometricsChosen(Context context) { return enabled(context) && prefs(context).getBoolean(BIOMETRICS, false); }

    static void setBiometrics(Context context, boolean on) { prefs(context).edit().putBoolean(BIOMETRICS, on).apply(); }

    // ---------------------------------------------------------------- the PIN or pattern

    /** Saves a new PIN or pattern and turns the lock on, keeping its other settings; the app stays unlocked. */
    // Finish the write on the background thread before reporting that the lock is set.
    @android.annotation.SuppressLint("ApplySharedPref")
    static void set(Context context, String kind, String secret, Runnable saved) {
        Context app = context.getApplicationContext();
        background(() -> {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            byte[] hash = AppLockRules.hash(kind, secret, salt, AppLockRules.ITERATIONS);
            prefs(app).edit().putString(KIND, kind)
                .putString(SALT, Base64.getEncoder().encodeToString(salt))
                .putString(HASH, Base64.getEncoder().encodeToString(hash))
                .putInt(ITERATIONS, AppLockRules.ITERATIONS).remove(FAILURES).remove(WAIT_UNTIL).commit();
            return true;
        }, done -> { unlocked = true; saved.run(); });
    }

    static void turnOff(Context context) { prefs(context).edit().clear().apply(); }

    /** Checks an entered PIN or pattern. The attempt is counted first, so closing the app cannot avoid the wait. */
    // The background thread must finish recording the attempt before verifying it, and reset it before returning.
    @android.annotation.SuppressLint("ApplySharedPref")
    static void check(Context context, String secret, java.util.function.Consumer<Boolean> result) {
        Context app = context.getApplicationContext();
        SharedPreferences saved = prefs(app);
        background(() -> {
            int failures = (int) Math.min(Integer.MAX_VALUE, saved.getInt(FAILURES, 0) + 1L);
            saved.edit().putInt(FAILURES, failures)
                .putLong(WAIT_UNTIL, SystemClock.elapsedRealtime() + AppLockRules.wait(failures)).commit();
            boolean matches = AppLockRules.matches(saved.getString(KIND, ""), secret, Base64.getDecoder().decode(saved.getString(SALT, "")),
                saved.getInt(ITERATIONS, AppLockRules.ITERATIONS), Base64.getDecoder().decode(saved.getString(HASH, "")));
            if (matches) saved.edit().remove(FAILURES).remove(WAIT_UNTIL).commit();
            return matches;
        }, result);
    }

    /** Milliseconds until another attempt is allowed, or 0. */
    static long remainingWait(Context context) {
        SharedPreferences saved = prefs(context);
        return AppLockRules.remaining(saved.getLong(WAIT_UNTIL, 0), SystemClock.elapsedRealtime(), saved.getInt(FAILURES, 0));
    }

    /** Hashing is slow on purpose, so it runs off the main thread. */
    private static void background(java.util.function.BooleanSupplier work, java.util.function.Consumer<Boolean> result) {
        new Thread(() -> {
            boolean value = work.getAsBoolean();
            new Handler(Looper.getMainLooper()).post(() -> result.accept(value));
        }, "app-lock").start();
    }
}
