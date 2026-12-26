package cc.holey.linenotificationenhancer;

import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The layout shared by the lock screen and its setup: what to enter, the number pad or pattern, and links below. */
abstract class LockPageActivity extends NavigationActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable countDown = this::countDown;
    private TextView title, message;
    private PinPad pin;
    private PatternView pattern;
    private boolean busy, waiting;
    private CancellationSignal biometrics;
    /** Links under the number pad or pattern. */
    protected LinearLayout links;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (android.os.Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
            android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::leave);
    }

    /** What Back does. */
    protected abstract void leave();
    /** A valid PIN or pattern was entered. */
    protected abstract void entered(String secret);

    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed() { leave(); }

    protected void show(String kind, boolean closeButton) {
        boolean pinChosen = AppLockRules.PIN.equals(kind);
        boolean side = getResources().getConfiguration().screenHeightDp < 520
            && getResources().getConfiguration().screenWidthDp > getResources().getConfiguration().screenHeightDp;
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        // Without this, Android tints the whole page as focused after a hardware key was used.
        scroll.setFocusable(false);
        LinearLayout page = side ? Ui.horizontal(this) : Ui.vertical(this);
        page.setGravity(Gravity.CENTER);
        page.setPadding(dp(24), dp(side ? 8 : 56), dp(24), dp(side ? 8 : 24));

        LinearLayout heading = Ui.vertical(this);
        heading.setGravity(Gravity.CENTER_HORIZONTAL);
        heading.addView(Ui.badge(this, R.drawable.ic_lock, ACCENT, color(R.color.accent_surface), 56));
        title = Ui.heading(this, "", Ui.Type.TITLE, INK);
        title.setId(R.id.app_lock_title);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(18), 0, 0);
        heading.addView(title, Ui.fill());
        message = Ui.text(this, "", Ui.Type.BODY_SMALL, MUTED);
        message.setId(R.id.app_lock_message);
        message.setGravity(Gravity.CENTER);
        message.setPadding(0, dp(6), 0, 0);
        // Room for two lines, so the keys stay in place when the message changes.
        message.setMinLines(2);
        message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE);
        heading.addView(message, Ui.fill());
        page.addView(heading, side ? Ui.weight(1) : Ui.fill());

        LinearLayout entry = Ui.vertical(this);
        entry.setGravity(Gravity.CENTER_HORIZONTAL);
        if (pinChosen) {
            pin = new PinPad(this, side, this::submit);
            entry.addView(pin, new LinearLayout.LayoutParams(-2, -2));
        } else {
            pattern = new PatternView(this, this::submit);
            pattern.setId(R.id.app_lock_pattern);
            entry.addView(pattern, side ? Ui.size(this, 260, 260) : Ui.size(this, 300, 300));
        }
        links = Ui.vertical(this);
        links.setGravity(Gravity.CENTER_HORIZONTAL);
        links.setPadding(0, dp(12), 0, 0);
        LinearLayout.LayoutParams entryLayout = side ? Ui.weight(1) : Ui.fill();
        if (!side) entryLayout.topMargin = dp(16);
        page.addView(entry, entryLayout);
        (side ? heading : entry).addView(links, Ui.fill());
        scroll.addView(page, new FrameLayout.LayoutParams(-1, -1));
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        ImageButton back = Ui.tonalIconButton(this, R.drawable.ic_arrow_back, getString(R.string.back), this::leave);
        FrameLayout.LayoutParams backLayout = new FrameLayout.LayoutParams(dp(44), dp(44), Gravity.TOP | Gravity.START);
        back.setVisibility(closeButton ? View.VISIBLE : View.GONE);
        root.addView(back, backLayout);
        Ui.insets(root, (left, top, right, bottom) -> {
            scroll.setPadding(left, top, right, bottom);
            backLayout.topMargin = top + dp(10); backLayout.leftMargin = left + dp(10); backLayout.rightMargin = right + dp(10);
            back.requestLayout();
        });
        setContentView(root);
    }

    protected void link(int id, int icon, int label, Runnable action) {
        View button = Ui.button(this, getText(label), icon, Ui.Kind.TEXT, action);
        button.setId(id);
        links.addView(button, new LinearLayout.LayoutParams(-2, -2));
    }

    protected void prompt(int titleText, CharSequence messageText) {
        title.setText(titleText);
        say(messageText, false);
    }

    protected void say(CharSequence text, boolean error) {
        message.setTextColor(error ? color(R.color.danger_text) : MUTED);
        message.setText(text);
    }

    protected void clearEntry() { if (pin != null) pin.clear(); if (pattern != null) pattern.clear(); }

    /** Shows a wrong entry in red with an explanation, then makes room for the next one. */
    protected void reject(CharSequence text) {
        say(text, true);
        if (pin != null) pin.showError();
        if (pattern != null) { pattern.showError(); pattern.postDelayed(pattern::clearError, 900); }
    }

    private void submit(String secret) {
        if (busy || waiting) return;
        if (!AppLockRules.valid(pin != null ? AppLockRules.PIN : AppLockRules.PATTERN, secret)) {
            // The number pad only hands over complete PINs, so this is a pattern that is too short.
            reject(getResources().getQuantityString(R.plurals.app_lock_pattern_short, AppLockRules.MIN_DOTS, AppLockRules.MIN_DOTS));
            return;
        }
        entered(secret);
    }

    private void updateEnabled() {
        boolean on = !busy && !waiting;
        if (pin != null) pin.setEnabled(on);
        if (pattern != null) pattern.setEnabled(on);
    }

    protected void setBusy(boolean on) { busy = on; updateEnabled(); }

    /** Checks the entry against the saved PIN or pattern, and counts wrong attempts. */
    protected void check(String secret, Runnable accepted) {
        setBusy(true);
        AppLock.check(this, secret, matches -> {
            if (isFinishing() || isDestroyed()) return;
            setBusy(false);
            if (matches) { accepted.run(); return; }
            reject(getText(pin != null ? R.string.app_lock_wrong_pin : R.string.app_lock_wrong_pattern));
            countDown();
        });
    }

    /** While too many wrong attempts have been made, says how long to wait. */
    private void countDown() {
        handler.removeCallbacks(countDown);
        long rest = AppLock.remainingWait(this);
        boolean was = waiting;
        waiting = rest > 0;
        if (waiting != was) {
            updateEnabled();
            clearEntry();
            if (!waiting) say(getText(R.string.app_lock_try_again), false);
        }
        if (!waiting) { message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE); return; }
        long seconds = (rest + 999) / 1000;
        say(getString(R.string.app_lock_wait, android.text.format.DateUtils.formatElapsedTime(seconds)), true);
        // Announce the wait once instead of every second.
        message.setAccessibilityLiveRegion(was ? View.ACCESSIBILITY_LIVE_REGION_NONE : View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE);
        handler.postDelayed(countDown, 1000);
    }

    /** Offers the biometric prompt, if it is turned on and ready. */
    protected void askBiometrics(Runnable accepted) {
        cancelBiometrics();
        biometrics = AppLockBiometrics.ask(this, R.string.app_lock_biometric_title,
            pin != null ? R.string.app_lock_use_pin : R.string.app_lock_use_pattern, accepted,
            text -> { if (text != null && !waiting) say(text, true); });
    }

    private void cancelBiometrics() {
        if (biometrics != null) biometrics.cancel();
        biometrics = null;
    }

    @Override protected void onStart() { super.onStart(); if (checksSavedLock()) countDown(); }

    /** Whether entries are checked against the saved lock, so its waits apply. */
    protected abstract boolean checksSavedLock();

    @Override protected void onStop() {
        handler.removeCallbacks(countDown);
        cancelBiometrics();
        super.onStop();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        return pin != null && pin.key(event) || super.dispatchKeyEvent(event);
    }
}
