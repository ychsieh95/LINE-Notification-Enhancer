package cc.holey.linenotificationenhancer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;

/** The lock screen over every app page while the app is locked. Back leaves the app; it never reveals the page below. */
public final class LockActivity extends LockPageActivity {
    /** The biometric prompt opens by itself once each time the lock screen appears. */
    private boolean asked;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        String kind = AppLock.kind(this);
        if (kind == null) { finish(); return; }
        boolean pin = AppLockRules.PIN.equals(kind);
        show(kind, false);
        prompt(pin ? R.string.app_lock_enter_pin : R.string.app_lock_draw_pattern, getText(R.string.app_lock_locked));
        if (AppLockBiometrics.usable(this)) link(R.id.app_lock_use_biometrics, R.drawable.ic_fingerprint,
            R.string.app_lock_use_biometrics, () -> askBiometrics(this::unlock));
        link(R.id.app_lock_forgot, 0, pin ? R.string.app_lock_forgot_pin : R.string.app_lock_forgot_pattern, this::forgot);
    }

    @Override protected boolean lockable() { return false; }
    @Override protected boolean checksSavedLock() { return true; }
    @Override protected void leave() { moveTaskToBack(true); }
    @Override protected void entered(String secret) { check(secret, this::unlock); }

    private void unlock() {
        AppLock.unlock(this);
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override protected void onResume() {
        super.onResume();
        // Another window of the app may have been unlocked, or the lock turned off, in the meantime.
        if (!AppLock.locked(this)) { if (!isFinishing()) finish(); return; }
        if (!asked && AppLockBiometrics.usable(this)) { asked = true; askBiometrics(this::unlock); }
    }

    @Override protected void onStop() {
        super.onStop();
        asked = false;
    }

    /** Nothing can reveal a forgotten PIN or pattern, so explain the ways back in. */
    private void forgot() {
        StyledDialogs.confirm(this, R.drawable.ic_lock, AppLockRules.PIN.equals(AppLock.kind(this)) ? R.string.app_lock_forgot_pin
                : R.string.app_lock_forgot_pattern, R.string.app_lock_forgot_body, R.string.app_lock_open_app_info, false,
            () -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null))));
    }
}
