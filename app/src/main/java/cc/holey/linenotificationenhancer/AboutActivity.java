package cc.holey.linenotificationenhancer;

import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class AboutActivity extends InformationActivity {
    /** Taps on the app icon that reveal the lovebirds, and the longest pause between two of them. */
    private static final int LOVEBIRD_TAPS = 7;
    private static final long LOVEBIRD_TAP_GAP = 1500;
    private int iconTaps;
    private long lastIconTap;
    private boolean lovebirdsShown;

    @Override protected int titleResource() { return R.string.about; }
    @Override protected int introductionResource() { return 0; }
    @Override protected void addSections(LinearLayout parent) {
        // The app's own icon, name, and version, then what it is for.
        LinearLayout hero = Ui.vertical(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(24), dp(28), dp(24), dp(24));
        hero.setBackground(Ui.rounded(this, color(R.color.accent_surface), 28));
        ImageView icon = new ImageView(this);
        icon.setImageResource(AppIconSettings.resource(AppIconSettings.appliedIcon(this), AppIconSettings.appliedColor(this)));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        hero.addView(icon, Ui.size(this, 88, 88));
        addLovebirds(hero, icon);
        TextView name = Ui.heading(this, getText(R.string.app_name), Ui.Type.TITLE, INK);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(14), 0, 0);
        hero.addView(name, Ui.fill());
        TextView version = Ui.text(this, appVersion(), Ui.Type.BODY_SMALL, MUTED);
        version.setId(R.id.about_version);
        version.setGravity(Gravity.CENTER);
        version.setPadding(0, dp(4), 0, 0);
        version.setTextIsSelectable(true);
        hero.addView(version, Ui.fill());
        TextView purpose = Ui.text(this, getString(R.string.about_purpose) + "\n\n" + getString(R.string.about_independent_body),
            Ui.Type.BODY, INK);
        purpose.setGravity(Gravity.CENTER);
        purpose.setPadding(0, dp(16), 0, 0);
        hero.addView(purpose, Ui.fill());
        LinearLayout.LayoutParams heroLayout = Ui.fill(); heroLayout.bottomMargin = dp(16);
        parent.addView(hero, heroLayout);
        section(parent, R.string.about_local_title, R.string.about_local_body);
        linkSection(parent, R.string.official_website, R.string.visit_official_website, getString(R.string.official_website_url));
        // The license and where to get the source, as the AGPL asks.
        section(parent, R.string.about_open_source_title, R.string.about_open_source_body);
        LinearLayout openSource = group(parent, 0);
        String license = getString(R.string.license_url), source = getString(R.string.source_code_url);
        Rows.external(openSource, R.id.row_license, R.drawable.ic_open_external, getText(R.string.view_license),
            android.net.Uri.parse(license).getHost(), () -> openLink(license));
        Rows.external(openSource, R.id.row_source_code, R.drawable.ic_open_external, getText(R.string.view_source_code),
            android.net.Uri.parse(source).getHost(), () -> openLink(source));
    }

    /**
     * The easter egg: tapping the app icon seven times in a row shows two lovebirds under it. They stay for the
     * rest of the visit, including when the page is rebuilt for a new language or appearance.
     */
    private void addLovebirds(LinearLayout hero, ImageView icon) {
        LinearLayout birds = Ui.vertical(this);
        birds.setId(R.id.about_lovebirds);
        birds.setGravity(Gravity.CENTER_HORIZONTAL);
        birds.addView(new LovebirdsView(this), Ui.fill());
        birds.setPadding(0, dp(4), 0, 0);
        birds.setVisibility(lovebirdsShown ? View.VISIBLE : View.GONE);
        hero.addView(birds, Ui.fill());
        icon.setId(R.id.about_icon);
        icon.setOnClickListener(view -> {
            long now = android.os.SystemClock.uptimeMillis();
            iconTaps = now - lastIconTap <= LOVEBIRD_TAP_GAP ? iconTaps + 1 : 1;
            lastIconTap = now;
            if (lovebirdsShown || iconTaps < LOVEBIRD_TAPS) return;
            lovebirdsShown = true;
            view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            birds.setVisibility(View.VISIBLE);
            if (Ui.motion()) {
                birds.setAlpha(0f);
                birds.setScaleX(.9f); birds.setScaleY(.9f);
                birds.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(420)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(1.4f)).start();
            }
        });
    }

    @Override protected void onSaveInstanceState(android.os.Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("lovebirds", lovebirdsShown);
    }

    @Override public void onCreate(android.os.Bundle state) {
        if (state != null) lovebirdsShown = state.getBoolean("lovebirds");
        super.onCreate(state);
    }
}
