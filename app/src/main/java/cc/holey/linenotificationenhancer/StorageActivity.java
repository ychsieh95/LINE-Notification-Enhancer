package cc.holey.linenotificationenhancer;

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

    private TextView limitValue, storageValue, previewClearValue;
    private LinearLayout unlimitedBanner;

    @Override protected int titleResource() { return R.string.category_storage_privacy; }
    @Override protected int introductionResource() { return R.string.storage_intro; }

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

    /** Refreshes every value row and the Unlimited warning from the saved settings. */
    private void updateValues() {
        int limit = MessageLimitSettings.value(this);
        limitValue.setText(SettingSheets.limitLabel(this));
        unlimitedBanner.setVisibility(limit == MessageBuffer.UNLIMITED_MESSAGES ? View.VISIBLE : View.GONE);
        storageValue.setText(PreviewStorage.local(this) ? R.string.preview_storage_local : R.string.preview_storage_memory);
        previewClearValue.setText(SettingSheets.AUTO_CLEAR_LABELS[SettingSheets.autoClearIndex(RetentionSettings.previewValue(this))]);
    }
}
