package cc.holey.linenotificationenhancer;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Instrumentation;
import android.app.UiAutomation;
import android.os.SystemClock;
import android.view.Window;
import android.view.accessibility.AccessibilityNodeInfo;

/**
 * Keeps Android's own error dialogs, such as "System UI isn't responding" on a virtual device that has just started,
 * from failing the device tests: they take the focus from the app although the app did nothing wrong.
 */
final class SystemDialogs {
    private static final long TIMEOUT_MS = 10_000;
    private SystemDialogs() { }

    /** Waits for a window that has just opened to take the focus, closing any Android error dialog in the way. */
    static boolean awaitFocus(Instrumentation test, Window window) { return await(test, window, false); }

    /** After a window lost the focus: true only if an Android error dialog took it and it came back once that closed. */
    static boolean recoverFocus(Instrumentation test, Window window) { return await(test, window, true); }

    private static boolean await(Instrumentation test, Window window, boolean dialogRequired) {
        long started = SystemClock.uptimeMillis();
        boolean closed = false;
        do {
            boolean[] focused = new boolean[1];
            test.runOnMainSync(() -> focused[0] = window.getDecorView().hasWindowFocus());
            if (focused[0]) return closed || !dialogRequired;
            // A window that is still opening has no focus for a moment, so look for a dialog only after that.
            if (dialogRequired || SystemClock.uptimeMillis() - started > 1000) closed |= close(test);
            SystemClock.sleep(100);
        } while (SystemClock.uptimeMillis() - started < TIMEOUT_MS);
        return false;
    }

    /** Taps Wait, or Close app when the app has already crashed, in an Android error dialog that has the focus. */
    private static boolean close(Instrumentation test) {
        UiAutomation automation = test.getUiAutomation();
        AccessibilityServiceInfo info = automation.getServiceInfo();
        if (info == null) return false;
        if ((info.flags & AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS) == 0) {
            info.flags |= AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
            automation.setServiceInfo(info);
        }
        AccessibilityNodeInfo root = automation.getRootInActiveWindow();
        if (root == null) return false;
        for (String button : new String[] {"android:id/aerr_wait", "android:id/aerr_close"})
            for (AccessibilityNodeInfo node : root.findAccessibilityNodeInfosByViewId(button))
                if (node.isVisibleToUser() && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
        return false;
    }
}
