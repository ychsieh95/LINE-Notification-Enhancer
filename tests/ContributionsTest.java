package cc.holey.linenotificationenhancer;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public final class ContributionsTest {
    public static void main(String[] args) {
        List<String> product = List.of(Contributions.Tier.COFFEE.productId);
        Set<String> none = Collections.emptySet();
        Contributions.PurchaseState paid = Contributions.PurchaseState.PURCHASED;

        List<String> ids = new java.util.ArrayList<>();
        for (Contributions.Tier tier : Contributions.Tier.values()) {
            ids.add(tier.productId);
            assert Contributions.Tier.of(tier.productId) == tier : "A product ID finds its tier";
            assert Contributions.decide(List.of(tier.productId), paid, "a", none, none) == Contributions.Action.CONSUME
                : "Every tier is consumed, so it can be chosen again";
        }
        assert ids.equals(List.of("sponsor_tier_1", "sponsor_tier_2", "sponsor_tier_3", "sponsor_tier_4"))
            : "The product IDs in Play Console, in page order";
        assert Contributions.Tier.of("support_development") == null : "The earlier product is no longer offered";
        assert Contributions.decide(List.of("support_development"), paid, "a", none, none) == Contributions.Action.CONSUME
            : "Purchases of the earlier product are still finished";
        assert Contributions.decide(product, paid, "a", none, none) == Contributions.Action.CONSUME : "Paid contributions are consumed";
        assert Contributions.decide(product, Contributions.PurchaseState.PENDING, "a", none, none) == Contributions.Action.WAIT
            : "Pending payments are left unconsumed";
        assert Contributions.decide(product, Contributions.PurchaseState.OTHER, "a", none, none) == Contributions.Action.IGNORE
            : "Purchases in other states are ignored";
        assert Contributions.decide(List.of("other_product"), paid, "a", none, none) == Contributions.Action.IGNORE
            : "Other products are ignored";
        assert Contributions.decide(null, paid, "a", none, none) == Contributions.Action.IGNORE : "Missing products are ignored";
        assert Contributions.decide(product, paid, "", none, none) == Contributions.Action.IGNORE : "Missing tokens are ignored";
        assert Contributions.decide(product, paid, "a", Set.of("a"), none) == Contributions.Action.IGNORE
            : "A consumed token is not consumed or thanked again";
        assert Contributions.decide(product, paid, "a", none, Set.of("a")) == Contributions.Action.IGNORE
            : "A duplicate callback does not start a second consumption";
        assert Contributions.decide(product, Contributions.PurchaseState.PENDING, "a", Set.of("a"), none) == Contributions.Action.WAIT
            : "Pending is reported before the ledger is checked";

        assert Contributions.retryDelay(0) == -1 : "The first attempt is not a retry";
        assert Contributions.retryDelay(1) == 1000 && Contributions.retryDelay(2) == 2000 && Contributions.retryDelay(3) == 4000
            : "Retries back off";
        assert Contributions.retryDelay(Contributions.CONSUME_ATTEMPTS) == -1 : "Retries stop after the last attempt";

        assert Contributions.readLedger(null).isEmpty() && Contributions.readLedger("").isEmpty() : "An empty ledger has no tokens";
        String ledger = Contributions.addToLedger(null, "a");
        ledger = Contributions.addToLedger(ledger, "b");
        ledger = Contributions.addToLedger(ledger, "a");
        assert Contributions.readLedger(ledger).equals(List.of("b", "a")) : "Adding a token again moves it to the end without duplicates";
        for (int i = 0; i < Contributions.LEDGER_SIZE + 5; i++) ledger = Contributions.addToLedger(ledger, "t" + i);
        List<String> tokens = Contributions.readLedger(ledger);
        assert tokens.size() == Contributions.LEDGER_SIZE : "The ledger keeps a bounded number of tokens";
        assert tokens.get(tokens.size() - 1).equals("t" + (Contributions.LEDGER_SIZE + 4)) && !tokens.contains("a")
            : "The oldest tokens are dropped first";
        System.out.println("ContributionsTest passed");
    }
}
