package cc.holey.linenotificationenhancer;

import android.app.Activity;
import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/**
 * Support development in APKs from the standalone SDK build script, which builds without the Google Play
 * Billing Library: contributions are always unavailable, except that
 * the debug-only support-tiers demo shows the tiers with fictional prices. It replaces {@code app/src/main/java}'s version of
 * this class in that build only, so it keeps the same members. Gradle builds use the Google Play version.
 */
final class ContributionBilling {
    interface Listener {
        void onContributionChanged();
        void onContributionEvent(Contributions.Event event);
    }

    private static ContributionBilling instance;
    private final List<Listener> listeners = new ArrayList<>();

    static ContributionBilling get(Context context) {
        if (instance == null) instance = new ContributionBilling();
        return instance;
    }

    static void resumed(Context context) { }

    private ContributionBilling() { }

    void addListener(Listener listener) { if (!listeners.contains(listener)) listeners.add(listener); }
    void removeListener(Listener listener) { listeners.remove(listener); }
    Contributions.State state() { return demo() ? Contributions.State.READY : Contributions.State.UNAVAILABLE; }
    String price(Contributions.Tier tier) { return demo() ? "NT$" + new int[] {30, 60, 150, 300}[tier.ordinal()] : null; }
    Contributions.Tier checkoutTier() { return null; }
    private static boolean demo() { return ScreenshotDemo.active() && "support-tiers".equals(ScreenshotDemo.scenario()); }

    void refresh() {
        for (Listener listener : new ArrayList<>(listeners)) listener.onContributionChanged();
    }

    void checkout(Activity activity, Contributions.Tier tier) { }

    void reconcile() { }
}
