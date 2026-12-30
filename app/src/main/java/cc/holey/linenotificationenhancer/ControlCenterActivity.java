package cc.holey.linenotificationenhancer;

import android.content.Intent;
import android.os.Build;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ClickableSpan;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The Control center: whether LINE notifications are being processed, the two main switches, setup progress
 * while it is incomplete, and every setting category as a row that shows its current state.
 */
public final class ControlCenterActivity extends InformationActivity {
    private boolean shown;

    @Override protected int titleResource() { return R.string.control_center; }
    @Override protected int introductionResource() { return 0; }

    @Override protected void onResume() {
        super.onResume();
        // Settings change on the category pages; show the current summaries on return.
        if (shown) rebuild();
        shown = true;
    }

    @Override protected void addSections(LinearLayout parent) {
        // Status first, then the two main switches, each on its own surface so nothing nests three deep.
        parent.addView(status(), margins(Ui.fill(), 12));
        parent.addView(switches(), margins(Ui.fill(), 12));
        View suggestion = suggestion();
        if (suggestion != null) parent.addView(suggestion, margins(Ui.fill(), 12));
        // Setup only takes a prominent card while something is missing; once done it is a row in App settings.
        // While notification access is missing, the status card already shows the progress and leads to Permissions.
        boolean setupComplete = setupDone() == 3;
        if (!setupComplete && !accessRequired()) parent.addView(setup(), margins(Ui.fill(), 12));
        // The last of these cards leaves the same space before the first group as groups leave between them:
        // a group's bottom margin and the following heading's top padding.
        View last = parent.getChildAt(parent.getChildCount() - 1);
        ((LinearLayout.LayoutParams) last.getLayoutParams()).bottomMargin = dp(28);

        // What the app does with LINE's notifications, calls, and conversations, then how it looks and your data.
        LinearLayout line = group(parent, R.string.notifications_and_conversations);
        line.setId(R.id.category_line_tiles);
        Rows.link(line, R.id.tile_notifications, R.drawable.ic_notifications, getText(R.string.home_notifications), notificationsSummary(), () -> open(SettingsActivity.class));
        Rows.link(line, R.id.tile_calls, R.drawable.ic_line_call_answer, getText(R.string.home_line_calls), callsSummary(), () -> open(CallsActivity.class));
        Rows.link(line, R.id.tile_conversation_list, R.drawable.ic_chat, getText(R.string.category_conversation_list), listSummary(), () -> open(ConversationSettingsActivity.class));

        LinearLayout settings = group(parent, R.string.app_settings);
        settings.setId(R.id.category_tiles);
        Rows.link(settings, R.id.tile_appearance, R.drawable.ic_theme, getText(R.string.appearance), appearanceSummary(this), () -> open(ThemeActivity.class));
        Rows.link(settings, R.id.tile_storage, R.drawable.ic_privacy, getText(R.string.category_storage_privacy), storageSummary(), () -> open(StorageActivity.class));
        Rows.link(settings, R.id.tile_backup, R.drawable.ic_backup, getText(R.string.category_backup_data), getText(R.string.backup_data_summary), () -> open(BackupActivity.class));
        if (setupComplete) Rows.link(settings, R.id.tile_permissions, R.drawable.ic_permissions, getText(R.string.permissions),
            getString(R.string.permission_progress, 3), () -> open(PermissionsActivity.class));

        LinearLayout information = group(parent, R.string.more_information);
        // What changed comes first; feedback and Support development sit just before About.
        Rows.link(information, R.id.row_features, R.drawable.ic_features, getText(R.string.features), null, () -> open(FeaturesActivity.class));
        Rows.link(information, R.id.row_update_history, R.drawable.ic_update_history, getText(R.string.update_history), null, () -> open(UpdateHistoryActivity.class));
        Rows.link(information, R.id.row_privacy, R.drawable.ic_privacy, getText(R.string.privacy), null, () -> open(PrivacyActivity.class));
        Rows.link(information, R.id.row_contact, R.drawable.ic_email, getText(R.string.report_or_suggest), null, () -> open(ContactActivity.class));
        Rows.link(information, R.id.tile_support, R.drawable.ic_favorite, getText(R.string.support_development),
            getText(R.string.support_development_summary), () -> open(SupportActivity.class));
        Rows.link(information, R.id.row_about, R.drawable.ic_info, getText(R.string.about), appVersion(), () -> open(AboutActivity.class));
    }

    private LinearLayout.LayoutParams margins(LinearLayout.LayoutParams layout, float bottom) {
        layout.bottomMargin = dp(bottom); return layout;
    }

    private boolean processing() { return ScreenshotDemo.active() || AppState.prefs(this).getBoolean("master", true); }
    private int setupDone() { return ScreenshotDemo.active() ? 3 : PermissionChecks.completed(this); }

    /** Whether missing notification access is what keeps LINE notifications from being processed. */
    private boolean accessRequired() {
        return !ScreenshotDemo.active() && processing() && !PermissionChecks.notificationAccess(this);
    }

    /** Whether LINE notifications are being processed: a pulse, one line of state, and one short detail. */
    private View status() {
        boolean accessRequired = accessRequired();
        boolean listening = processing() && !accessRequired;
        int tint = listening ? ACCENT : color(accessRequired ? R.color.danger_text : R.color.paused_text);
        int fill = color(accessRequired ? R.color.danger_surface : R.color.paused_surface);

        LinearLayout card = Ui.vertical(this);
        card.setId(R.id.status_card);
        // Only a problem gets a colored card. The normal state is a plain line under the title, so it never
        // looks like the tinted suggestion below it.
        if (listening) card.setPadding(dp(2), dp(2), dp(6), dp(6));
        else {
            card.setBackground(Ui.rounded(this, fill, 24));
            card.setPadding(dp(16), dp(14), dp(18), dp(14));
        }
        LinearLayout status = Ui.horizontal(this);
        status.addView(new Ui.Pulse(this, tint, listening), Ui.size(this, 40, 40));
        LinearLayout texts = Ui.vertical(this);
        texts.setPadding(dp(12), 0, 0, 0);
        TextView state = Ui.heading(this, getText(listening ? R.string.listening
            : accessRequired ? R.string.listener_access_alert : R.string.listener_paused), Ui.Type.HEADLINE, tint);
        texts.addView(state);
        TextView detail = Ui.text(this, getText(listening ? R.string.status_listening_detail
            : accessRequired ? R.string.listener_access_required : R.string.status_paused_detail), Ui.Type.BODY_SMALL,
            listening ? MUTED : tint);
        detail.setPadding(0, dp(2), 0, 0);
        texts.addView(detail);
        if (accessRequired) {
            TextView progress = Ui.text(this, getString(R.string.permission_progress, setupDone()), Ui.Type.BODY_SMALL, tint);
            progress.setPadding(0, dp(6), 0, 0);
            texts.addView(progress);
        }
        status.addView(texts, Ui.weight(1));
        card.addView(status, Ui.fill());
        if (accessRequired) {
            Button fix = Ui.button(this, getText(R.string.review_permissions), R.drawable.ic_permissions, Ui.Kind.DANGER,
                () -> open(PermissionsActivity.class));
            fix.setId(R.id.tile_permissions);
            LinearLayout.LayoutParams fixLayout = Ui.fill(); fixLayout.topMargin = dp(12);
            card.addView(fix, fixLayout);
        }
        return card;
    }

    /**
     * Turns processing of LINE notifications on or off. Off, the app's own notifications and conversation
     * shortcuts are withdrawn, since it no longer follows LINE, but conversations, previews, and avatars stay;
     * only Clear all previews removes them.
     */
    static void setProcessing(android.content.Context context, boolean on) {
        AppState.prefs(context).edit().putBoolean("master", on).apply();
        if (!on) MainActivity.withdrawNotifications(context);
    }

    /** The two switches that decide what happens to LINE notifications. */
    private View switches() {
        boolean demo = ScreenshotDemo.active();
        LinearLayout switches = Ui.group(this);
        Rows.toggle(switches, R.id.process_notifications_switch, 0, getText(R.string.process_notifications), null, processing(), on -> {
            setProcessing(this, on);
            rebuild();
        });
        boolean replace = !demo && AppState.prefs(this).getBoolean("replace", false);
        Rows.toggle(switches, R.id.replace_notifications_switch, 0, getText(R.string.replace_notifications),
            getText(R.string.replace_notifications_notice), replace, on -> {
                AppState.prefs(this).edit().putBoolean("replace", on).apply();
                if (on && LineNotificationService.instance != null) LineNotificationService.instance.applyReplacementSetting();
                rebuild();
            });
        return switches;
    }

    /** While original notifications are replaced, suggests turning off LINE's own pop-ups. */
    private View suggestion() {
        if (ScreenshotDemo.active() || !AppState.prefs(this).getBoolean("replace", false)) return null;
        LinearLayout banner = Banners.suggestion(this, R.string.banner_suggested);
        String popupLearnMore = getString(R.string.call_popups_learn_more);
        boolean samsung = "samsung".equalsIgnoreCase(Build.MANUFACTURER);
        String notice = getString(samsung ? R.string.original_popup_tip_samsung : R.string.original_popup_tip, popupLearnMore);
        SpannableString linked = new SpannableString(notice);
        int start = notice.lastIndexOf(popupLearnMore);
        linked.setSpan(new ClickableSpan() {
            @Override public void onClick(View view) {
                StyledDialogs.info(ControlCenterActivity.this, R.drawable.ic_notifications,
                    R.string.original_popup_title, R.string.original_popup_details);
            }
        }, start, start + popupLearnMore.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        Banners.text(banner, linked);
        Banners.action(banner, R.string.banner_open_settings, () -> startActivity(
            new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, LineNotificationService.LINE_PACKAGE)));
        return banner;
    }

    /** Setup progress while something is missing: a ring of completed checks, leading to Permissions. */
    private View setup() {
        int done = setupDone();
        LinearLayout card = Ui.horizontal(this);
        card.setId(R.id.tile_permissions);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        Ui.surface(card, color(R.color.warning_surface), 24);
        card.addView(new Ui.Ring(this, done, 3, getColor(R.color.warning_text)), Ui.size(this, 44, 44));
        LinearLayout texts = Ui.vertical(this);
        texts.setPadding(dp(14), 0, dp(8), 0);
        texts.addView(Ui.text(this, getText(R.string.finish_setup), Ui.Type.HEADLINE, INK));
        TextView progress = Ui.text(this, getString(R.string.permission_progress, done), Ui.Type.BODY_SMALL, MUTED);
        progress.setPadding(0, dp(2), 0, 0);
        texts.addView(progress);
        card.addView(texts, Ui.weight(1));
        card.addView(Ui.icon(this, R.drawable.ic_arrow_forward, MUTED), Ui.size(this, 20, 20));
        card.setFocusable(true);
        card.setContentDescription(getString(R.string.finish_setup) + ", " + progress.getText());
        Ui.announceAs(card, Button.class);
        card.setOnClickListener(view -> open(PermissionsActivity.class));
        return card;
    }

    private CharSequence callsSummary() {
        if (ScreenshotDemo.active() || !CallAlerts.enabled(this)) return getText(R.string.state_off);
        return getString(R.string.summary_pair, getString(R.string.state_on),
            getString(CallAlerts.fullScreenChosen(this) ? R.string.call_lock_full_screen_short : R.string.call_lock_notification_short));
    }

    private CharSequence notificationsSummary() {
        String layout = NotificationLayoutSettings.name(this);
        return StickerImages.enabled(this) ? getString(R.string.summary_pair, layout, getString(R.string.show_sticker_images)) : layout;
    }

    private CharSequence listSummary() {
        boolean compact = AppState.prefs(this).getBoolean(MainActivity.VIEW_KEY, true);
        int[] sorts = {R.string.sort_latest, R.string.sort_oldest, R.string.sort_name_ascending, R.string.sort_name_descending};
        int sort = AppState.prefs(this).getInt(MainActivity.SORT_KEY, 0);
        return getString(R.string.summary_pair, getString(compact ? R.string.view_normal : R.string.view_detail),
            getString(sorts[sort < 0 || sort > 3 ? 0 : sort]));
    }

    private CharSequence storageSummary() {
        return getString(R.string.summary_pair, getString(PreviewStorage.local(this) ? R.string.storage_local_short
            : R.string.preview_storage_memory), SettingSheets.limitLabel(this));
    }

    /** Theme, accent color, and language. */
    static String appearanceSummary(android.app.Activity activity) {
        ThemePreset preset = ThemePreset.current(activity);
        String palette = preset == ThemePreset.CLASSIC ? ColorSettings.name(activity) : activity.getString(preset.label);
        return activity.getString(R.string.summary_pair, activity.getString(R.string.summary_pair,
            ThemeSettings.name(activity), palette), LanguageSettings.summaryName(activity));
    }
}
