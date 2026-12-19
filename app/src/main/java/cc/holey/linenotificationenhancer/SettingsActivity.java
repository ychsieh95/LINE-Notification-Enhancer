package cc.holey.linenotificationenhancer;

import android.content.Intent;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** How enhanced notifications look and behave: layout, buttons, sticker images, and delivery. */
public final class SettingsActivity extends InformationActivity {
    private TextView duplicateValue, notificationClearValue;
    private boolean shown;

    @Override protected int titleResource() { return R.string.home_notifications; }
    @Override protected int introductionResource() { return R.string.settings_intro; }

    @Override protected void onResume() {
        super.onResume();
        // The layout is chosen on its own page; show the current choice on return.
        if (shown) rebuild();
        shown = true;
    }

    @Override protected void addSections(LinearLayout parent) {
        LinearLayout look = group(parent, R.string.notification_layout);
        LinearLayout layout = Ui.horizontal(this);
        layout.setId(R.id.settings_notification_layout);
        layout.setPadding(dp(14), dp(14), dp(16), dp(14));
        ImageView preview = new ImageView(this);
        boolean aligned = NotificationLayoutSettings.aligned(this);
        preview.setImageResource(aligned ? R.drawable.preview_layout_aligned : R.drawable.preview_layout_native);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.setBackground(Ui.rounded(this, color(R.color.neutral_surface), 14));
        preview.setClipToOutline(true);
        preview.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        layout.addView(preview, Ui.size(this, 96, 64));
        LinearLayout texts = Ui.vertical(this);
        texts.setPadding(dp(14), 0, dp(8), 0);
        texts.addView(Ui.text(this, NotificationLayoutSettings.name(this), Ui.Type.HEADLINE, INK));
        TextView detail = Ui.text(this, getText(aligned ? customStyleName() : R.string.notification_layout_intro), Ui.Type.BODY_SMALL, MUTED);
        detail.setPadding(0, dp(2), 0, 0);
        texts.addView(detail);
        layout.addView(texts, Ui.weight(1));
        layout.addView(Ui.icon(this, R.drawable.ic_arrow_forward, MUTED), Ui.size(this, 20, 20));
        layout.setGravity(Gravity.CENTER_VERTICAL);
        Ui.pressable(layout, 0);
        layout.setFocusable(true);
        layout.setContentDescription(getString(R.string.notification_layout) + ": " + NotificationLayoutSettings.name(this));
        Ui.announceAs(layout, android.widget.Button.class);
        layout.setOnClickListener(view -> open(NotificationLayoutActivity.class));
        look.addView(layout, Ui.fill());

        LinearLayout actions = group(parent, R.string.notification_buttons);
        note(actions, R.string.notification_actions_notice);
        LinearLayout buttons = Ui.vertical(this);
        buttons.setId(R.id.notification_action_list);
        actions.addView(buttons, Ui.fill());
        fillActionButtons(buttons);

        LinearLayout stickers = group(parent, R.string.sticker_images);
        note(stickers, R.string.sticker_images_notice);
        android.widget.Switch[] holder = new android.widget.Switch[1];
        holder[0] = Rows.toggle(stickers, R.id.sticker_images_switch, R.drawable.ic_sticker, getText(R.string.show_sticker_images), null,
            StickerImages.enabled(this), checked -> {
                if (checked == StickerImages.enabled(this)) return;
                if (checked) {
                    // Network use needs consent: the switch stays off until the details are accepted.
                    holder[0].setChecked(false);
                    StyledDialogs.confirm(this, R.drawable.ic_privacy, R.string.sticker_images,
                        R.string.sticker_images_details, R.string.turn_on, false, () -> {
                            StickerImages.set(this, true);
                            holder[0].setChecked(true);
                            if (LineNotificationService.instance != null) LineNotificationService.instance.applyLayoutSetting();
                        });
                    return;
                }
                StickerImages.set(this, false);
                // Repost visible conversations so turning this off removes images right away.
                if (LineNotificationService.instance != null) LineNotificationService.instance.applyLayoutSetting();
            });

        LinearLayout delivery = group(parent, R.string.notification_delivery);
        duplicateValue = Rows.value(delivery, R.id.settings_duplicate_filter, R.drawable.ic_duplicate_messages, getText(R.string.duplicate_message_filter), "", () ->
            SettingSheets.number(this, R.drawable.ic_duplicate_messages, R.string.duplicate_message_filter, R.string.duplicate_message_filter_notice,
                R.string.duplicate_message_window_label, R.id.duplicate_message_window, DuplicateMessageSettings.value(this),
                MessageBuffer.MIN_DUPLICATE_WINDOW_MS, MessageBuffer.MAX_DUPLICATE_WINDOW_MS, false, value -> {
                    AppState.prefs(this).edit().putInt(DuplicateMessageSettings.KEY, value).apply();
                    updateValues();
                }));
        notificationClearValue = Rows.value(delivery, R.id.settings_notification_auto_clear, R.drawable.ic_hourglass,
            getText(R.string.notification_auto_clear), "", () -> SettingSheets.autoClear(this, false, this::updateValues));
        Rows.external(delivery, R.id.notification_settings_row, R.drawable.ic_notifications, getText(R.string.notification_settings),
            getText(R.string.notification_settings_detail), () -> startActivity(
                new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())));
        updateValues();
    }

    private int customStyleName() {
        String style = NotificationLayoutSettings.customStyle(this);
        return NotificationLayoutSettings.INBOX.equals(style) ? R.string.custom_style_inbox
            : NotificationLayoutSettings.REMOTE_VIEWS.equals(style) ? R.string.custom_style_remote_views : R.string.custom_style_big_text;
    }

    private void updateValues() {
        duplicateValue.setText(getString(R.string.duplicate_message_window_value, SettingSheets.number(this, DuplicateMessageSettings.value(this))));
        notificationClearValue.setText(SettingSheets.AUTO_CLEAR_LABELS[SettingSheets.autoClearIndex(RetentionSettings.notificationValue(this))]);
    }

    /**
     * The notification buttons in their saved order, each with a switch and a drag handle. Dropping a button
     * in a new place saves the order and updates visible notifications.
     */
    private void fillActionButtons(LinearLayout list) {
        list.removeAllViews();
        String order = NotificationActions.validOrDefault(
            AppState.prefs(this).getString(NotificationActions.KEY, NotificationActions.DEFAULT));
        java.util.List<View> rows = new java.util.ArrayList<>(), handles = new java.util.ArrayList<>();
        java.util.List<CharSequence> names = new java.util.ArrayList<>();
        for (String action : NotificationActions.list(order)) {
            boolean configure = NotificationActions.CONFIGURE.equals(action);
            int label = configure ? R.string.show_configure_action : R.string.show_open_line_action;
            Switch control = actionSwitch(list, configure ? R.id.notification_action_configure : R.id.notification_action_open_line,
                configure ? R.drawable.ic_tune : R.drawable.ic_open_external, label,
                configure ? "notification_action_configure" : "notification_action_open_line");
            LinearLayout row = (LinearLayout) control.getParent();
            row.setPadding(dp(6), row.getPaddingTop(), row.getPaddingRight(), row.getPaddingBottom());
            ImageView handle = Ui.icon(this, R.drawable.ic_drag_handle, MUTED);
            handle.setId(configure ? R.id.notification_action_configure_handle : R.id.notification_action_open_line_handle);
            handle.setPadding(dp(10), dp(10), dp(10), dp(10));
            LinearLayout.LayoutParams handleLayout = Ui.size(this, 44, 44);
            handleLayout.gravity = Gravity.CENTER_VERTICAL; handleLayout.setMarginEnd(dp(2));
            row.addView(handle, 0, handleLayout);
            rows.add(row); handles.add(handle); names.add(getText(configure ? R.string.configure_conversation : R.string.open_line));
        }
        // Dividers start where the text starts, which is now after the handle and the icon.
        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            if (!rows.contains(child) && child.getLayoutParams() instanceof LinearLayout.LayoutParams)
                ((LinearLayout.LayoutParams) child.getLayoutParams()).setMarginStart(dp(6 + 44 + 2 + 40 + 14));
        }
        ReorderableList.attach(this, rows, handles, names, (from, to) -> {
            String moved = NotificationActions.move(order, from, to);
            AppState.prefs(this).edit().putString(NotificationActions.KEY, moved).apply();
            if (LineNotificationService.instance != null) LineNotificationService.instance.applyLayoutSetting();
            CharSequence name = names.get(from);
            fillActionButtons(list);
            list.announceForAccessibility(getString(R.string.moved_to_position, name, to + 1));
        });
    }

    private Switch actionSwitch(LinearLayout group, int id, int icon, int label, String key) {
        return Rows.toggle(group, id, icon, getText(label), null, ScreenshotDemo.active() || AppState.prefs(this).getBoolean(key, true), checked -> {
            AppState.prefs(this).edit().putBoolean(key, checked).apply();
            if (LineNotificationService.instance != null) LineNotificationService.instance.applyLayoutSetting();
        });
    }
}
