package cc.holey.linenotificationenhancer;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** What the app keeps, for how long, and whether its pages can appear in screenshots. */
public final class StorageActivity extends InformationActivity {
    /** Opens this page at the message storage group. */
    static final String EXTRA_FOCUS_MESSAGE_STORAGE = "focus_message_storage";
    /** With {@link #EXTRA_FOCUS_MESSAGE_STORAGE}: the ID of the storage row whose sheet to open. */
    static final String EXTRA_OPEN_SETTING = "open_setting";

    private static final int REQUEST_NEW_LOCK = 1, REQUEST_NEW_SECRET = 2, REQUEST_TURN_OFF = 3, REQUEST_CHANGE = 4, REQUEST_BIOMETRICS = 5;
    static final int[] LOCK_TIMEOUT_LABELS = {R.string.app_lock_timeout_0, R.string.app_lock_timeout_1,
        R.string.app_lock_timeout_5, R.string.app_lock_timeout_15,
        R.string.app_lock_timeout_30, R.string.app_lock_timeout_60};

    private boolean shown, biometricsRequested;
    private CancellationSignal biometrics;
    private TextView limitValue, storageValue, previewClearValue;
    private LinearLayout unlimitedBanner;

    @Override protected int titleResource() { return R.string.category_storage_privacy; }
    @Override protected int introductionResource() { return R.string.storage_intro; }

    @Override public void onCreate(Bundle state) {
        biometricsRequested = state != null && state.getBoolean("biometrics_requested");
        super.onCreate(state);
    }

    @Override public void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("biometrics_requested", biometricsRequested);
    }

    @Override protected void onResume() {
        super.onResume();
        // The lock changes on its own pages, and fingerprints in Android settings.
        if (shown) rebuild();
        shown = true;
        if (biometricsRequested && !AppLock.locked(this)) { biometricsRequested = false; tryBiometrics(); }
    }

    @Override protected void onStop() {
        if (biometrics != null) biometrics.cancel();
        biometrics = null;
        super.onStop();
    }

    @Override protected void addSections(LinearLayout parent) {
        LinearLayout storage = group(parent, R.string.message_storage);
        limitValue = Rows.value(storage, R.id.settings_message_limit, R.drawable.ic_chat, getText(R.string.message_limit), "", () ->
            SettingSheets.number(this, R.drawable.ic_chat, R.string.message_limit, R.string.message_limit_notice,
                R.string.message_limit_label, R.id.message_limit, MessageLimitSettings.value(this),
                MessageBuffer.MIN_MESSAGE_LIMIT, MessageBuffer.MAX_MESSAGES, true, value -> {
                    MessageLimitSettings.apply(this, value);
                    updateValues();
                }));
        unlimitedBanner = SettingSheets.unlimitedWarning(this);
        Rows.block(storage, unlimitedBanner, 0, 8);
        storageValue = Rows.value(storage, R.id.settings_preview_storage, R.drawable.ic_privacy, getText(R.string.preview_storage), "", () ->
            choiceDialog(R.drawable.ic_privacy, R.string.preview_storage, R.string.preview_storage_notice,
                new CharSequence[] {getString(R.string.preview_storage_local), getString(R.string.preview_storage_memory)},
                PreviewStorage.local(this) ? 0 : 1, index -> {
                    AppState.prefs(this).edit().putBoolean(PreviewStorage.KEY, index == 0).apply();
                    PreviewStorage.settingChanged(this, AppState.buffer(this), System.currentTimeMillis(), RetentionSettings.previewValue(this));
                    AvatarStore.settingChanged(this);
                    updateValues();
                }));
        previewClearValue = Rows.value(storage, R.id.settings_preview_auto_clear, R.drawable.ic_clear_all, getText(R.string.preview_auto_clear), "",
            () -> SettingSheets.autoClear(this, true, this::updateValues));
        updateValues();

        addAppLock(group(parent, R.string.app_lock));

        LinearLayout privacy = group(parent, R.string.screen_privacy);
        note(privacy, R.string.allow_screenshots_notice);
        Switch screenshots = Rows.toggle(privacy, R.id.allow_screenshots, R.drawable.ic_screenshot_privacy, getText(R.string.allow_screenshots),
            null, ScreenshotSettings.allowed(this), checked -> {
                AppState.prefs(this).edit().putBoolean(ScreenshotSettings.KEY, checked).apply();
                ScreenshotSettings.apply(this);
            });
        Rows.toggle(privacy, R.id.screenshot_hint, R.drawable.ic_info, getText(R.string.show_screenshot_hint), null,
            ScreenshotDemo.active() || AppState.prefs(this).getBoolean(ScreenshotSettings.HINT_KEY, true),
            checked -> AppState.prefs(this).edit().putBoolean(ScreenshotSettings.HINT_KEY, checked).apply());

        LinearLayout more = group(parent, 0);
        Rows.link(more, R.id.row_privacy, R.drawable.ic_privacy, getText(R.string.privacy), getText(R.string.privacy_intro),
            () -> open(PrivacyActivity.class));

        if (getIntent().getBooleanExtra(ScreenshotSettings.EXTRA_FOCUS, false)) {
            getIntent().removeExtra(ScreenshotSettings.EXTRA_FOCUS);
            scrollTo(privacy, screenshots);
        } else if (getIntent().getBooleanExtra(EXTRA_FOCUS_MESSAGE_STORAGE, false)) {
            getIntent().removeExtra(EXTRA_FOCUS_MESSAGE_STORAGE);
            scrollTo(storage, null);
            // Open the requested setting's sheet right away, as if its row were selected.
            int row = getIntent().getIntExtra(EXTRA_OPEN_SETTING, 0);
            getIntent().removeExtra(EXTRA_OPEN_SETTING);
            View target = row == 0 ? null : storage.findViewById(row);
            if (target != null) parent.post(target::performClick);
        }
    }

    // ---------------------------------------------------------------- app lock

    private void addAppLock(LinearLayout lock) {
        lock.setId(R.id.app_lock_group);
        note(lock, R.string.app_lock_notice);
        boolean on = AppLock.enabled(this);
        Switch[] control = new Switch[1];
        control[0] = Rows.toggle(lock, R.id.app_lock_switch, R.drawable.ic_lock, getText(R.string.app_lock_switch), null, on, checked -> {
            if (checked == AppLock.enabled(this)) return;
            // The switch moves only once a PIN or pattern is set, or the current one is confirmed.
            control[0].setChecked(!checked);
            if (checked) chooseKind(REQUEST_NEW_LOCK);
            else startActivityForResult(LockSetupActivity.confirm(this, true), REQUEST_TURN_OFF);
        });
        if (!on) return;
        Rows.value(lock, R.id.app_lock_method, AppLockRules.PIN.equals(AppLock.kind(this)) ? R.drawable.ic_dialpad : R.drawable.ic_pattern,
            getText(R.string.app_lock_method), getText(AppLockRules.PIN.equals(AppLock.kind(this)) ? R.string.app_lock_pin : R.string.app_lock_pattern),
            () -> startActivityForResult(LockSetupActivity.confirm(this, true), REQUEST_CHANGE));
        AppLockBiometrics.Status status = AppLockBiometrics.status(this);
        if (status == AppLockBiometrics.Status.NOT_SET_UP)
            Rows.external(lock, R.id.app_lock_biometrics_setup, R.drawable.ic_fingerprint, getText(R.string.app_lock_biometrics),
                getText(R.string.app_lock_biometrics_not_set_up), () -> launchExternal(new Intent(Settings.ACTION_SECURITY_SETTINGS)));
        else if (status == AppLockBiometrics.Status.READY) {
            Switch[] fingerprint = new Switch[1];
            fingerprint[0] = Rows.toggle(lock, R.id.app_lock_biometrics, R.drawable.ic_fingerprint, getText(R.string.app_lock_biometrics),
                getText(R.string.app_lock_biometrics_detail), AppLock.biometricsChosen(this), checked -> {
                    if (checked == AppLock.biometricsChosen(this)) return;
                    if (!checked) { AppLock.setBiometrics(this, false); return; }
                    // Anyone whose fingerprint is on the phone could turn this on, so the PIN or pattern comes first.
                    fingerprint[0].setChecked(false);
                    startActivityForResult(LockSetupActivity.confirm(this, false), REQUEST_BIOMETRICS);
                });
        }
        Rows.value(lock, R.id.app_lock_timeout, R.drawable.ic_hourglass, getText(R.string.app_lock_timeout), timeoutLabel(AppLock.timeout(this)),
            this::chooseTimeout);
        if (Build.VERSION.SDK_INT < 33) note(lock, R.string.app_lock_screenshots_note);
    }

    private CharSequence timeoutLabel(long timeout) {
        for (int i = 0; i < AppLockRules.TIMEOUTS.length; i++) if (AppLockRules.TIMEOUTS[i] == timeout) return getText(LOCK_TIMEOUT_LABELS[i]);
        int minutes = (int) (timeout / AppLockRules.MINUTE);
        return getResources().getQuantityString(R.plurals.app_lock_timeout_minutes, minutes, minutes);
    }

    /** The suggested times, a custom time if one is set, and a last option that enters another one. */
    private void chooseTimeout() {
        long current = AppLock.timeout(this);
        java.util.List<Long> times = new java.util.ArrayList<>();
        for (long time : AppLockRules.TIMEOUTS) times.add(time);
        if (!times.contains(current)) times.add(current);
        CharSequence[] labels = new CharSequence[times.size() + 1];
        for (int i = 0; i < times.size(); i++) labels[i] = timeoutLabel(times.get(i));
        labels[times.size()] = getText(R.string.app_lock_timeout_custom);
        choiceDialog(R.drawable.ic_hourglass, R.string.app_lock_timeout, R.string.app_lock_timeout_notice, labels, times.indexOf(current), index -> {
            if (index < times.size()) { setTimeout(times.get(index)); return; }
            SettingSheets.number(this, R.drawable.ic_hourglass, R.string.app_lock_timeout, R.string.app_lock_timeout_custom_notice,
                R.string.app_lock_timeout_custom_label, R.id.app_lock_timeout_minutes, (int) (current / AppLockRules.MINUTE),
                0, AppLockRules.MAX_TIMEOUT_MINUTES, false, minutes -> setTimeout(minutes * AppLockRules.MINUTE));
        });
    }

    private void setTimeout(long value) { AppLock.setTimeout(this, value); rebuild(); }

    private void chooseKind(int request) {
        StyledDialogs.choice(this, R.drawable.ic_lock, R.string.app_lock_method, getText(R.string.app_lock_method_notice),
            new CharSequence[] {getText(R.string.app_lock_pin), getText(R.string.app_lock_pattern)},
            new CharSequence[] {getText(R.string.app_lock_pin_detail), getText(R.string.app_lock_pattern_detail)},
            new int[] {R.drawable.ic_dialpad, R.drawable.ic_pattern}, -1, index -> startActivityForResult(
                LockSetupActivity.create(this, index == 0 ? AppLockRules.PIN : AppLockRules.PATTERN), request));
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK) return;
        switch (request) {
            case REQUEST_NEW_LOCK:
                if (AppLockBiometrics.status(this) == AppLockBiometrics.Status.READY)
                    StyledDialogs.confirm(this, R.drawable.ic_fingerprint, R.string.app_lock_biometrics, R.string.app_lock_biometrics_offer,
                        R.string.not_now, R.string.turn_on, false, this::tryBiometrics);
                break;
            case REQUEST_TURN_OFF: AppLock.turnOff(this); break;
            case REQUEST_CHANGE: chooseKind(REQUEST_NEW_SECRET); break;
            // The prompt needs the page in front, so it waits for onResume.
            case REQUEST_BIOMETRICS: biometricsRequested = true; break;
            default: break;
        }
    }

    /** Turns biometric unlock on after it has worked once. */
    private void tryBiometrics() {
        biometrics = AppLockBiometrics.ask(this, R.string.app_lock_biometrics_try, R.string.cancel,
            () -> { AppLock.setBiometrics(this, true); rebuild(); },
            text -> { if (text != null) android.widget.Toast.makeText(this, text, android.widget.Toast.LENGTH_LONG).show(); });
    }

    /** Refreshes every value row and the Unlimited warning from the saved settings. */
    private void updateValues() {
        int limit = MessageLimitSettings.value(this);
        limitValue.setText(SettingSheets.limitLabel(this));
        unlimitedBanner.setVisibility(limit == MessageBuffer.UNLIMITED_MESSAGES ? View.VISIBLE : View.GONE);
        storageValue.setText(PreviewStorage.local(this) ? R.string.preview_storage_local : R.string.preview_storage_memory);
        previewClearValue.setText(SettingSheets.AUTO_CLEAR_LABELS[SettingSheets.autoClearIndex(RetentionSettings.previewValue(this))]);
    }
}
