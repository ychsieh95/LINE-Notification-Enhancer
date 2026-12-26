package cc.holey.linenotificationenhancer;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;

/** Android's own fingerprint and face prompt, available to apps on Android 9 and later. */
final class AppLockBiometrics {
    private AppLockBiometrics() { }

    enum Status { UNSUPPORTED, NOT_SET_UP, READY }

    static Status status(Context context) {
        if (Build.VERSION.SDK_INT < 28) return Status.UNSUPPORTED;
        return Checks.status(context);
    }

    /** Whether unlocking with biometrics is turned on and possible now. */
    static boolean usable(Context context) { return AppLock.biometricsChosen(context) && status(context) == Status.READY; }

    /**
     * Shows the prompt. {@code failed} gets a message to show, or null when the prompt was only closed. Cancel the
     * returned signal when the page stops.
     */
    static CancellationSignal ask(Activity activity, int title, int cancelLabel, Runnable accepted,
            java.util.function.Consumer<CharSequence> failed) {
        CancellationSignal cancel = new CancellationSignal();
        Prompt.show(activity, activity.getText(title), activity.getText(cancelLabel), cancel, accepted, failed);
        return cancel;
    }

    private static final class Checks {
        @SuppressWarnings("deprecation")
        static Status status(Context context) {
            // Android 9 cannot check enrollment until it displays the prompt.
            if (Build.VERSION.SDK_INT < 29)
                return context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
                    ? Status.READY : Status.UNSUPPORTED;
            BiometricManager manager = context.getSystemService(BiometricManager.class);
            if (manager == null) return Status.UNSUPPORTED;
            int result = Build.VERSION.SDK_INT >= 30 ? manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                : manager.canAuthenticate();
            return result == BiometricManager.BIOMETRIC_SUCCESS ? Status.READY
                : result == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ? Status.NOT_SET_UP : Status.UNSUPPORTED;
        }
    }

    private static final class Prompt {
        static void show(Activity activity, CharSequence title, CharSequence cancelLabel, CancellationSignal cancel,
                Runnable accepted, java.util.function.Consumer<CharSequence> failed) {
            if (Build.VERSION.SDK_INT < 28) { failed.accept(null); return; }
            BiometricPrompt.Builder builder = new BiometricPrompt.Builder(activity).setTitle(title)
                .setNegativeButton(cancelLabel, activity.getMainExecutor(), (dialog, which) -> failed.accept(null));
            // A recognized face unlocks right away, without a further tap.
            if (Build.VERSION.SDK_INT >= 29) builder.setConfirmationRequired(false);
            if (Build.VERSION.SDK_INT >= 30) builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK);
            builder.build().authenticate(cancel, activity.getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                    if (!cancel.isCanceled()) accepted.run();
                }
                @Override public void onAuthenticationError(int code, CharSequence message) {
                    if (cancel.isCanceled()) return;
                    failed.accept(code == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED || code == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                        ? null : message);
                }
            });
        }
    }
}
