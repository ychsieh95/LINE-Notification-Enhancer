package cc.holey.linenotificationenhancer;

import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

/**
 * Support development: an optional one-time contribution through Google Play that unlocks nothing, in one of
 * several amounts. The prices come from Google Play, which is asked only once this page opens, and checkout
 * opens only when an amount is tapped.
 */
public final class SupportActivity extends InformationActivity implements ContributionBilling.Listener {
    private ContributionBilling billing;
    private FrameLayout supportStatus;
    /** Try again, or that prices are loading; hidden while there are amounts to choose from. */
    private Button supportButton;
    private LinearLayout supportTiers, tierRows;
    /** What the amount rows show now, so they are rebuilt only when something changed. */
    private String tiersShown;
    private LovebirdsThanksView supportThanks;
    /** Whether the debug-only demo has already played the thank-you on this visit. */
    private boolean demoThanked;
    /** The last contribution result shown, kept while the page is rebuilt. */
    private Contributions.Event supportEvent;
    /** Whether the last finished load found contributions unavailable; the message stays up while retrying. */
    private boolean supportUnavailable;

    @Override protected int titleResource() { return R.string.support_development; }
    @Override protected int introductionResource() { return R.string.support_development_body; }

    @Override protected void addSections(LinearLayout parent) {
        LinearLayout content = Ui.vertical(this);
        content.setId(R.id.support_development);
        parent.addView(content, Ui.fill());
        // The lovebirds' thank-you after a contribution completes; hidden until then.
        supportThanks = new LovebirdsThanksView(this);
        content.addView(supportThanks, Ui.fill());
        supportStatus = new FrameLayout(this);
        supportStatus.setId(R.id.support_status);
        supportStatus.setVisibility(View.GONE);
        content.addView(supportStatus, Ui.margins(Ui.fill(), this, 0, 0, 0, 16));
        supportTiers = Ui.vertical(this);
        tierRows = group(supportTiers, R.string.support_choose_amount);
        tierRows.setId(R.id.support_tiers);
        tiersShown = null;
        content.addView(supportTiers, Ui.fill());
        supportButton = Ui.button(this, getText(R.string.support_loading), R.drawable.ic_favorite, Ui.Kind.FILLED, this::supportTapped);
        supportButton.setId(R.id.support_button);
        content.addView(supportButton, Ui.fill());
        showSupport(false);
    }

    private void supportTapped() {
        if (billing.state() != Contributions.State.UNAVAILABLE) return;
        showEvent(null, false);
        billing.refresh();
    }

    private void tierTapped(Contributions.Tier tier) {
        if (billing.state() != Contributions.State.READY) return;
        showEvent(null, false);
        billing.checkout(this, tier);
    }

    private static int tierName(Contributions.Tier tier) {
        switch (tier) {
            case DRINK: return R.string.support_tier_drink;
            case COFFEE: return R.string.support_tier_coffee;
            case MEAL: return R.string.support_tier_meal;
            default: return R.string.support_tier_super;
        }
    }

    private static int tierIcon(Contributions.Tier tier) {
        switch (tier) {
            case DRINK: return R.drawable.ic_drink;
            case COFFEE: return R.drawable.ic_coffee;
            case MEAL: return R.drawable.ic_meal;
            default: return R.drawable.ic_favorite;
        }
    }

    /** Lists the amounts Google Play offers; they cannot be tapped while checkout is open. */
    private void showTiers(Contributions.State state) {
        boolean open = state == Contributions.State.CHECKOUT;
        StringBuilder shown = new StringBuilder().append(open ? billing.checkoutTier() : "ready");
        for (Contributions.Tier tier : Contributions.Tier.values()) shown.append('\n').append(billing.price(tier));
        if (shown.toString().equals(tiersShown)) return;
        tiersShown = shown.toString();
        tierRows.removeAllViews();
        for (Contributions.Tier tier : Contributions.Tier.values()) {
            String price = billing.price(tier);
            if (price == null) continue;
            LinearLayout row = Rows.link(tierRows, View.NO_ID, tierIcon(tier), getText(tierName(tier)),
                open && tier == billing.checkoutTier() ? getText(R.string.support_checkout_open) : price, () -> tierTapped(tier));
            row.setEnabled(!open);
            if (open) row.setAlpha(tier == billing.checkoutTier() ? .8f : .45f);
        }
    }

    /** Matches the amounts, button, and message to the contribution's state. */
    private void showSupport(boolean announce) {
        if (supportButton == null || billing == null) return;
        Contributions.State state = billing.state();
        // Keep the message while the prices load again: removing it would shorten the page and scroll it.
        if (state != Contributions.State.LOADING) supportUnavailable = state == Contributions.State.UNAVAILABLE;
        boolean choose = state == Contributions.State.READY || state == Contributions.State.CHECKOUT;
        boolean unavailable = state == Contributions.State.UNAVAILABLE;
        if (choose) showTiers(state);
        supportTiers.setVisibility(choose ? View.VISIBLE : View.GONE);
        supportButton.setVisibility(choose ? View.GONE : View.VISIBLE);
        Ui.setLabel(supportButton, getText(unavailable ? R.string.support_retry : R.string.support_loading));
        android.graphics.drawable.Drawable icon = getDrawable(unavailable ? R.drawable.ic_reset : R.drawable.ic_favorite);
        if (icon != null) {
            icon = icon.mutate();
            icon.setBounds(0, 0, dp(20), dp(20));
            supportButton.setCompoundDrawablesRelative(icon, null, null, null);
        }
        supportButton.setEnabled(unavailable);
        showEvent(supportEvent, announce);
    }

    /** Shows a contribution result above the amounts, the unavailable message, or nothing. */
    private void showEvent(Contributions.Event event, boolean announce) {
        supportEvent = event;
        if (supportStatus == null) return;
        supportStatus.removeAllViews();
        LinearLayout banner = null;
        int title = 0;
        if (event == Contributions.Event.THANKED) {
            banner = Banners.suggestion(this, title = R.string.support_thanks);
        } else if (event == Contributions.Event.PENDING) {
            banner = Banners.suggestion(this, title = R.string.support_pending_title);
            Banners.text(banner, getText(R.string.support_pending_body));
        } else if (event == Contributions.Event.FAILED) {
            banner = Banners.warning(this, title = R.string.support_failed_title);
            Banners.text(banner, getText(R.string.support_failed_body));
        } else if (supportUnavailable) {
            banner = Banners.warning(this, title = R.string.support_unavailable_title);
            Banners.text(banner, getText(R.string.support_unavailable_body));
        }
        if (banner == null) { supportStatus.setVisibility(View.GONE); return; }
        supportStatus.addView(banner);
        supportStatus.setVisibility(View.VISIBLE);
        if (announce) banner.announceForAccessibility(getString(title));
    }

    @Override public void onContributionChanged() { showSupport(false); }

    @Override public void onContributionEvent(Contributions.Event event) {
        // Canceling checkout needs no message: the page simply returns to how it was.
        supportEvent = event == Contributions.Event.CANCELED ? null : event;
        showSupport(true);
        if (event == Contributions.Event.THANKED && supportThanks != null) {
            supportThanks.play();
            // Once the stage has opened, scroll so the birds and the thank-you message below them are in view.
            View content = findViewById(R.id.support_development);
            supportThanks.postDelayed(() -> {
                if (content.isAttachedToWindow()) content.requestRectangleOnScreen(new android.graphics.Rect(0, 0, content.getWidth(), supportStatus.getBottom()));
            }, 500);
        }
    }

    @Override public void onCreate(android.os.Bundle state) {
        billing = ContributionBilling.get(this);
        billing.addListener(this);
        super.onCreate(state);
    }

    @Override protected void onResume() {
        super.onResume();
        // Load the prices again on each visit: Google Play advises against reusing old product details.
        billing.refresh();
        // Debug-only demo: show the thank-you as if a contribution had just completed, with no purchase.
        if (!demoThanked && ScreenshotDemo.active() && "support-thanks".equals(ScreenshotDemo.scenario()) && supportButton != null) {
            demoThanked = true;
            supportButton.postDelayed(() -> onContributionEvent(Contributions.Event.THANKED), 800);
        }
    }

    @Override protected void onDestroy() {
        billing.removeListener(this);
        super.onDestroy();
    }
}
