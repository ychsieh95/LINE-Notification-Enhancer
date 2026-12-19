package cc.holey.linenotificationenhancer;

import android.Manifest;
import android.app.ActivityManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A setup checklist: live permission states plus explicitly marked, manufacturer-specific reviews. */
public final class PermissionsActivity extends InformationActivity {
    private boolean shown;

    @Override protected int titleResource() { return R.string.permissions; }
    @Override protected int introductionResource() { return R.string.permissions_intro; }

    @Override protected void onResume() {
        super.onResume();
        // Returning from Android settings: show the new states.
        if (shown) rebuild();
        shown = true;
    }

    @Override protected void addSections(LinearLayout parent) {
        int done = PermissionChecks.completed(this);
        LinearLayout progress = Ui.horizontal(this);
        progress.setId(R.id.permission_progress);
        progress.setPadding(dp(18), dp(18), dp(18), dp(18));
        progress.setBackground(Ui.rounded(this, color(done == 3 ? R.color.accent_surface : R.color.surface), 28));
        progress.addView(new Ui.Ring(this, done, 3, ACCENT), Ui.size(this, 64, 64));
        LinearLayout texts = Ui.vertical(this);
        texts.setPadding(dp(16), 0, 0, 0);
        texts.addView(Ui.heading(this, getString(R.string.permission_progress, done), Ui.Type.HEADLINE, INK));
        TextView detail = Ui.text(this, getText(done == 3 ? R.string.setup_complete : R.string.setup_incomplete), Ui.Type.BODY_SMALL, MUTED);
        detail.setPadding(0, dp(4), 0, 0);
        texts.addView(detail);
        progress.addView(texts, Ui.weight(1));
        LinearLayout.LayoutParams progressLayout = Ui.fill(); progressLayout.bottomMargin = dp(24);
        parent.addView(progress, progressLayout);

        LinearLayout required = group(parent, R.string.permission_required);
        item(required, R.drawable.ic_notification_access, R.string.permission_access, R.string.permission_access_body,
            PermissionChecks.notificationAccess(this),
            () -> StyledDialogs.confirm(this, R.drawable.ic_notification_access, R.string.access_dialog_title,
                R.string.access_dialog_message, R.string.open_settings, false,
                () -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));
        item(required, R.drawable.ic_notifications, R.string.permission_notifications, R.string.permission_notifications_body,
            LineNotificationService.canPublish(this), this::allowNotifications);
        item(required, R.drawable.ic_battery, R.string.permission_battery, R.string.permission_battery_body,
            PermissionChecks.batteryExempt(this), () -> PermissionChecks.batteryInstructions(this));

        LinearLayout suggested = group(parent, R.string.permission_suggested);
        // Some makers' battery managers can stop the app and never restart its listener. Show that
        // maker's own steps first; other phones get the general manufacturer review at the end.
        String maker = PhoneMakers.family(Build.MANUFACTURER, Build.BRAND);
        if (maker != null)
            item(suggested, R.drawable.ic_never_sleeping, makerTitle(maker), makerBody(maker), null,
                PhoneMakers.SAMSUNG.equals(maker) ? this::openSamsungBattery : () -> PermissionChecks.appSettings(this));
        Boolean background = Build.VERSION.SDK_INT >= 28 ? !getSystemService(ActivityManager.class).isBackgroundRestricted() : null;
        item(suggested, R.drawable.ic_background, R.string.permission_background, R.string.permission_background_body, background,
            () -> PermissionChecks.appSettings(this));
        item(suggested, R.drawable.ic_hourglass, R.string.permission_unused, R.string.permission_unused_body, null,
            () -> PermissionChecks.appSettings(this));
        if (maker == null)
            item(suggested, R.drawable.ic_settings, R.string.permission_manufacturer, R.string.permission_manufacturer_body, null, () -> {
                try { startActivity(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)); }
                catch (ActivityNotFoundException unavailable) { PermissionChecks.appSettings(this); }
            });

        Button start = Ui.button(this, getText(R.string.start_using), R.drawable.ic_arrow_forward, Ui.Kind.FILLED, this::openConversations);
        start.setId(R.id.start_using);
        LinearLayout.LayoutParams startLayout = Ui.fill(); startLayout.topMargin = dp(4);
        parent.addView(start, startLayout);
    }

    /**
     * One check: a status mark (allowed, action required, or manual review), the name and a status label,
     * the explanation, and a button to the right Android settings while it is not done.
     */
    private void item(LinearLayout group, int icon, int title, int description, Boolean allowed, Runnable action) {
        boolean ready = Boolean.TRUE.equals(allowed);
        boolean manual = allowed == null;
        int tint = ready ? ACCENT : manual ? MUTED : color(R.color.danger_text);
        int fill = color(ready ? R.color.accent_surface : manual ? R.color.neutral_surface : R.color.danger_surface);
        LinearLayout item = Ui.vertical(this);
        item.setTag(null);
        item.setPadding(dp(18), dp(18), dp(18), dp(18));
        LinearLayout heading = Ui.horizontal(this);
        heading.setGravity(Gravity.TOP);
        FrameLayoutBadge badge = new FrameLayoutBadge(icon, ready ? R.drawable.ic_check : manual ? 0 : R.drawable.ic_warning, tint, fill);
        heading.addView(badge.view, Ui.size(this, 44, 44));
        LinearLayout body = Ui.vertical(this);
        body.setPadding(dp(14), 0, 0, 0);
        body.addView(Ui.heading(this, getText(title), Ui.Type.HEADLINE, INK));
        TextView status = Ui.text(this, getText(ready ? R.string.permission_ready
            : manual ? R.string.permission_manual : R.string.permission_needed), Ui.Type.CAPTION, tint);
        status.setTypeface(Ui.MEDIUM);
        status.setPadding(dp(10), dp(4), dp(10), dp(4));
        status.setBackground(Ui.rounded(this, fill, 12));
        LinearLayout.LayoutParams statusLayout = new LinearLayout.LayoutParams(-2, -2); statusLayout.topMargin = dp(6);
        body.addView(status, statusLayout);
        TextView detail = Ui.text(this, getText(description), Ui.Type.BODY_SMALL, MUTED);
        detail.setPadding(0, dp(10), 0, 0);
        body.addView(detail, Ui.fill());
        if (!ready) {
            Button settings = Ui.button(this, getText(manual ? R.string.review_settings : R.string.open_settings),
                R.drawable.ic_settings, manual ? Ui.Kind.TONAL : Ui.Kind.FILLED, action);
            LinearLayout.LayoutParams buttonLayout = Ui.fill(); buttonLayout.topMargin = dp(14);
            body.addView(settings, buttonLayout);
        }
        heading.addView(body, Ui.weight(1));
        item.addView(heading, Ui.fill());
        if (group.getChildCount() > 0) group.addView(Ui.divider(this, 76));
        group.addView(item, Ui.fill());
    }

    /** The check's icon in a tinted circle, with a small status mark at its corner. */
    private final class FrameLayoutBadge {
        final View view;
        FrameLayoutBadge(int icon, int mark, int tint, int fill) {
            android.widget.FrameLayout frame = new android.widget.FrameLayout(PermissionsActivity.this);
            ImageView base = Ui.badge(PermissionsActivity.this, icon, tint, fill, 40);
            frame.addView(base, new android.widget.FrameLayout.LayoutParams(dp(40), dp(40), Gravity.TOP | Gravity.START));
            if (mark != 0) {
                ImageView small = Ui.icon(PermissionsActivity.this, mark, color(R.color.surface));
                small.setBackground(Ui.oval(tint));
                int pad = dp(2); small.setPadding(pad, pad, pad, pad);
                frame.addView(small, new android.widget.FrameLayout.LayoutParams(dp(18), dp(18), Gravity.BOTTOM | Gravity.END));
            }
            view = frame;
        }
    }

    /** The name of the maker's own setting that keeps the app running. */
    private static int makerTitle(String maker) {
        switch (maker) {
            case PhoneMakers.SAMSUNG: return R.string.permission_maker_samsung;
            case PhoneMakers.XIAOMI: return R.string.permission_maker_xiaomi;
            case PhoneMakers.OPPO: return R.string.permission_maker_oppo;
            case PhoneMakers.VIVO: return R.string.permission_maker_vivo;
            default: return R.string.permission_maker_huawei;
        }
    }

    /** The maker's steps; all but Samsung's start from this app's App info page, which the button opens. */
    private static int makerBody(String maker) {
        switch (maker) {
            case PhoneMakers.SAMSUNG: return R.string.permission_maker_samsung_body;
            case PhoneMakers.XIAOMI: return R.string.permission_maker_xiaomi_body;
            case PhoneMakers.OPPO: return R.string.permission_maker_oppo_body;
            case PhoneMakers.VIVO: return R.string.permission_maker_vivo_body;
            default: return R.string.permission_maker_huawei_body;
        }
    }

    /** Samsung's Battery page, which lists Background usage limits; Android's battery settings otherwise. */
    private void openSamsungBattery() {
        try { startActivity(new Intent("com.samsung.android.sm.ACTION_BATTERY")); return; }
        catch (ActivityNotFoundException | SecurityException unavailable) { }
        try { startActivity(new Intent(Intent.ACTION_POWER_USAGE_SUMMARY)); }
        catch (ActivityNotFoundException | SecurityException unavailable) { PermissionChecks.appSettings(this); }
    }

    private void allowNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && !AppState.prefs(this).getBoolean("notification_permission_requested", false)) {
            AppState.prefs(this).edit().putBoolean("notification_permission_requested", true).apply();
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 33);
        } else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results); rebuild();
    }
}
