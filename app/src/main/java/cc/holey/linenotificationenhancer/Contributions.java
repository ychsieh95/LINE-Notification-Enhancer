package cc.holey.linenotificationenhancer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Support development: an optional, voluntary one-time contribution through Google Play. It unlocks nothing;
 * every feature stays free. This class holds the decisions that do not need Google Play, so they can be
 * tested on their own; {@link ContributionBilling} talks to Google Play.
 */
final class Contributions {
    private Contributions() { }

    /** The amounts to choose from, in page order: consumable one-time products in Play Console. Keep the IDs only here. */
    enum Tier {
        DRINK("sponsor_tier_1"), COFFEE("sponsor_tier_2"), MEAL("sponsor_tier_3"), SUPER("sponsor_tier_4");

        final String productId;
        Tier(String productId) { this.productId = productId; }

        /** The tier that {@code productId} belongs to, or null. */
        static Tier of(String productId) {
            for (Tier tier : values()) if (tier.productId.equals(productId)) return tier;
            return null;
        }
    }

    /** The single product of versions 1.2.2 to 1.2.5: no longer offered, but its purchases are still finished. */
    static final String LEGACY_PRODUCT_ID = "support_development";

    /** Whether a purchase of these products is a contribution, including one from an earlier version. */
    static boolean isContribution(Collection<String> productIds) {
        if (productIds == null) return false;
        for (String id : productIds) if (LEGACY_PRODUCT_ID.equals(id) || Tier.of(id) != null) return true;
        return false;
    }

    /** How many purchase tokens the ledger keeps, newest last. */
    static final int LEDGER_SIZE = 20;
    /** Consumption attempts for one purchase in one session before waiting for the next reconciliation. */
    static final int CONSUME_ATTEMPTS = 4;

    /** What the Support development card shows. */
    enum State {
        /** Connecting to Google Play or loading the prices. */
        LOADING,
        /** At least one tier has a price and checkout can open. */
        READY,
        /** Google Play checkout is open. */
        CHECKOUT,
        /** Google Play billing or every tier is unavailable; the person can try again. */
        UNAVAILABLE
    }

    /** A result to show once. */
    enum Event { THANKED, PENDING, CANCELED, FAILED }

    /** The purchase states that matter here, mirroring {@code Purchase.PurchaseState}. */
    enum PurchaseState { PURCHASED, PENDING, OTHER }

    /** What to do with a purchase that Google Play reported. */
    enum Action {
        /** Not a contribution product, or already handled: leave it alone. */
        IGNORE,
        /** Payment is pending: do not consume it, and check again later. */
        WAIT,
        /** Paid: consume it so the same account can contribute again, then thank once. */
        CONSUME
    }

    /**
     * Decides what to do with one purchase. Only a contribution product in the purchased state is
     * consumed, and a token already consumed or being consumed is never consumed or thanked twice.
     */
    static Action decide(Collection<String> productIds, PurchaseState state, String token,
            Collection<String> finished, Collection<String> consuming) {
        if (!isContribution(productIds) || token == null || token.isEmpty()) return Action.IGNORE;
        if (state == PurchaseState.PENDING) return Action.WAIT;
        if (state != PurchaseState.PURCHASED) return Action.IGNORE;
        if (finished.contains(token) || consuming.contains(token)) return Action.IGNORE;
        return Action.CONSUME;
    }

    /** Milliseconds to wait before consumption attempt {@code attempt} (1 for the first retry), or -1 to stop. */
    static long retryDelay(int attempt) {
        if (attempt < 1 || attempt >= CONSUME_ATTEMPTS) return -1;
        return 1000L << (attempt - 1);
    }

    /** Reads the ledger of consumed purchase tokens, stored one per line. */
    static List<String> readLedger(String stored) {
        List<String> tokens = new ArrayList<>();
        if (stored == null) return tokens;
        for (String line : stored.split("\n")) if (!line.isEmpty() && !tokens.contains(line)) tokens.add(line);
        return tokens;
    }

    /** Adds {@code token} to the ledger, keeping only the newest {@link #LEDGER_SIZE} tokens. */
    static String addToLedger(String stored, String token) {
        List<String> tokens = readLedger(stored);
        tokens.remove(token);
        tokens.add(token);
        while (tokens.size() > LEDGER_SIZE) tokens.remove(0);
        return String.join("\n", tokens);
    }
}
