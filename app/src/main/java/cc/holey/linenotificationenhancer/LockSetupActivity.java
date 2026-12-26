package cc.holey.linenotificationenhancer;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

/** Confirms the current PIN or pattern before a lock setting changes, or sets a new one by entering it twice. */
public final class LockSetupActivity extends LockPageActivity {
    private static final String EXTRA_NEW_KIND = "new_kind", EXTRA_ALLOW_BIOMETRICS = "allow_biometrics";
    private String newKind, first;
    private boolean asked;

    /** Confirms that the person can unlock the app; the result is RESULT_OK if so. */
    static Intent confirm(Context context, boolean allowBiometrics) {
        return new Intent(context, LockSetupActivity.class).putExtra(EXTRA_ALLOW_BIOMETRICS, allowBiometrics);
    }

    /** Sets a new PIN or pattern; the result is RESULT_OK once it is saved. */
    static Intent create(Context context, String kind) { return new Intent(context, LockSetupActivity.class).putExtra(EXTRA_NEW_KIND, kind); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        newKind = getIntent().getStringExtra(EXTRA_NEW_KIND);
        String kind = newKind != null ? newKind : AppLock.kind(this);
        if (kind == null) { finish(); return; }
        show(kind, true);
        if (newKind != null) start();
        else {
            prompt(pin() ? R.string.app_lock_enter_pin : R.string.app_lock_draw_pattern, getText(R.string.app_lock_confirm_first));
            if (biometrics()) link(R.id.app_lock_use_biometrics, R.drawable.ic_fingerprint, R.string.app_lock_use_biometrics,
                () -> askBiometrics(this::confirmed));
        }
    }

    private boolean pin() { return AppLockRules.PIN.equals(newKind != null ? newKind : AppLock.kind(this)); }
    private boolean biometrics() { return newKind == null && getIntent().getBooleanExtra(EXTRA_ALLOW_BIOMETRICS, false) && AppLockBiometrics.usable(this); }

    @Override protected void onResume() {
        super.onResume();
        if (!asked && biometrics() && !AppLock.locked(this)) { asked = true; askBiometrics(this::confirmed); }
    }

    @Override protected boolean checksSavedLock() { return newKind == null; }
    @Override protected void leave() { finish(); }

    private void confirmed() { setResult(RESULT_OK); finish(); }

    private void start() {
        first = null;
        prompt(pin() ? R.string.app_lock_new_pin : R.string.app_lock_new_pattern, pin()
            ? getResources().getQuantityString(R.plurals.app_lock_new_pin_hint, AppLockRules.PIN_LENGTH, AppLockRules.PIN_LENGTH)
            : getResources().getQuantityString(R.plurals.app_lock_new_pattern_hint, AppLockRules.MIN_DOTS, AppLockRules.MIN_DOTS));
    }

    @Override protected void entered(String secret) {
        if (newKind == null) { check(secret, this::confirmed); return; }
        if (first == null) {
            first = secret;
            clearEntry();
            prompt(pin() ? R.string.app_lock_repeat_pin : R.string.app_lock_repeat_pattern, getText(R.string.app_lock_repeat_hint));
        } else if (first.equals(secret)) {
            setBusy(true);
            AppLock.set(this, newKind, secret, () -> { if (!isDestroyed()) confirmed(); });
        } else {
            start();
            reject(getText(pin() ? R.string.app_lock_pins_differ : R.string.app_lock_patterns_differ));
        }
    }
}
