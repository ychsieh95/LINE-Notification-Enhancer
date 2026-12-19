package cc.holey.linenotificationenhancer;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClient.BillingResponseCode;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ConsumeParams;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Support development through Google Play Billing: loads the price of each contribution tier, opens Google Play
 * checkout when the person taps one, and consumes paid contributions so the same account can contribute again.
 * Google Play is contacted only after Support development is opened, or at app start while a contribution is unfinished.
 * There is one instance per process, used on the main thread only.
 *
 * <p>The standalone SDK build script compiles {@code app/src/standalone/java}'s version of this class instead,
 * which has the same members and reports contributions as unavailable. Keep the two in step.
 */
final class ContributionBilling implements PurchasesUpdatedListener {
    /** Told about changes on the main thread. */
    interface Listener {
        void onContributionChanged();
        void onContributionEvent(Contributions.Event event);
    }

    private static final String PREFERENCES = "contributions";
    /** A contribution was started or is pending and has not been consumed yet: reconcile at app start. */
    private static final String OUTSTANDING = "outstanding";
    /** Purchase tokens already consumed and thanked for. */
    private static final String LEDGER = "consumed";

    /** Holds only the application context, which lives as long as the process. */
    @android.annotation.SuppressLint("StaticFieldLeak")
    private static ContributionBilling instance;

    static ContributionBilling get(Context context) {
        if (instance == null) instance = new ContributionBilling(context.getApplicationContext());
        return instance;
    }

    /** Called whenever a page comes to the foreground: finishes a contribution left unfinished. */
    static void resumed(Context context) {
        if (preferences(context).getBoolean(OUTSTANDING, false)) get(context).reconcile();
    }

    private final Context app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Listener> listeners = new ArrayList<>();
    /** Tokens being consumed now, and pending tokens already announced, so callbacks never repeat a message. */
    private final Set<String> consuming = new HashSet<>(), pendingAnnounced = new HashSet<>();
    private final List<Runnable> onConnected = new ArrayList<>(), onConnectionFailed = new ArrayList<>();
    private BillingClient client;
    private boolean connecting, setUp;
    private Contributions.State state = Contributions.State.LOADING;
    /** The tiers Google Play offers now; a tier it does not return is left out. */
    private final Map<Contributions.Tier, Offer> offers = new EnumMap<>(Contributions.Tier.class);
    /** The tier whose checkout is open, or null. */
    private Contributions.Tier checkoutTier;
    private boolean checkoutOpen, reconciling, reconcileAgain;

    /** What checkout needs for one tier, with its localized price. */
    private static final class Offer {
        final ProductDetails product;
        final String token, price;
        Offer(ProductDetails product, ProductDetails.OneTimePurchaseOfferDetails details) {
            this.product = product; token = details.getOfferToken(); price = details.getFormattedPrice();
        }
    }

    private ContributionBilling(Context app) { this.app = app; }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
    }

    void addListener(Listener listener) { if (!listeners.contains(listener)) listeners.add(listener); }
    void removeListener(Listener listener) { listeners.remove(listener); }
    Contributions.State state() { return state; }
    /** The tier's localized price from Google Play, or null when it is not loaded or not offered. */
    String price(Contributions.Tier tier) { Offer offer = offers.get(tier); return offer == null ? null : offer.price; }
    /** The tier whose checkout is open, or null. */
    Contributions.Tier checkoutTier() { return checkoutTier; }

    /** Loads the prices again and finishes any unfinished contribution; for opening Support development and for Try again. */
    void refresh() {
        if (checkoutOpen) return;
        if (state != Contributions.State.READY) setState(Contributions.State.LOADING);
        connect(() -> { queryProducts(); reconcile(); }, () -> {
            offers.clear();
            setState(Contributions.State.UNAVAILABLE);
        });
    }

    /** Opens Google Play checkout for a tier, unless one is already open or the tier is not offered. */
    void checkout(Activity activity, Contributions.Tier tier) {
        Offer offer = offers.get(tier);
        if (checkoutOpen || state != Contributions.State.READY || offer == null || client == null) return;
        checkoutOpen = true;
        checkoutTier = tier;
        setState(Contributions.State.CHECKOUT);
        setOutstanding(true);
        BillingFlowParams params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(Collections.singletonList(BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(offer.product).setOfferToken(offer.token).build()))
            .build();
        BillingResult result = client.launchBillingFlow(activity, params);
        if (result.getResponseCode() != BillingResponseCode.OK) checkoutEnded(result.getResponseCode());
    }

    // ---------------------------------------------------------------- connection

    private void connect(Runnable ready, Runnable failed) {
        // With automatic reconnection, calls on a client that was set up reconnect by themselves.
        if (client != null && setUp) { ready.run(); return; }
        onConnected.add(ready);
        onConnectionFailed.add(failed);
        if (connecting) return;
        connecting = true;
        if (client == null) client = BillingClient.newBuilder(app)
            .setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .build();
        client.startConnection(new BillingClientStateListener() {
            @Override public void onBillingSetupFinished(BillingResult result) {
                main.post(() -> connected(result.getResponseCode() == BillingResponseCode.OK));
            }
            @Override public void onBillingServiceDisconnected() {
                // Automatic reconnection handles a lost connection; only a setup that never finished fails here.
                main.post(() -> { if (connecting) connected(false); });
            }
        });
    }

    private void connected(boolean ok) {
        if (!connecting) return;
        connecting = false;
        setUp = ok;
        if (!ok && client != null) { client.endConnection(); client = null; }
        List<Runnable> actions = new ArrayList<>(ok ? onConnected : onConnectionFailed);
        onConnected.clear(); onConnectionFailed.clear();
        for (Runnable action : actions) action.run();
    }

    // ---------------------------------------------------------------- price

    private void queryProducts() {
        List<QueryProductDetailsParams.Product> products = new ArrayList<>();
        for (Contributions.Tier tier : Contributions.Tier.values()) products.add(QueryProductDetailsParams.Product.newBuilder()
            .setProductId(tier.productId).setProductType(BillingClient.ProductType.INAPP).build());
        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder().setProductList(products).build();
        client.queryProductDetailsAsync(params, (result, details) -> main.post(() -> {
            offers.clear();
            if (result.getResponseCode() == BillingResponseCode.OK && details != null) {
                for (ProductDetails candidate : details.getProductDetailsList()) {
                    Contributions.Tier tier = Contributions.Tier.of(candidate.getProductId());
                    ProductDetails.OneTimePurchaseOfferDetails eligible = tier == null ? null : eligibleOffer(candidate);
                    if (eligible != null) offers.put(tier, new Offer(candidate, eligible));
                }
            }
            if (!checkoutOpen) setState(offers.isEmpty() ? Contributions.State.UNAVAILABLE : Contributions.State.READY);
        }));
    }

    /** The purchase option to offer: the base price when Google Play lists it, otherwise the first eligible offer. */
    private static ProductDetails.OneTimePurchaseOfferDetails eligibleOffer(ProductDetails details) {
        List<ProductDetails.OneTimePurchaseOfferDetails> offers = details.getOneTimePurchaseOfferDetailsList();
        if (offers == null) return null;
        ProductDetails.OneTimePurchaseOfferDetails first = null;
        for (ProductDetails.OneTimePurchaseOfferDetails offer : offers) {
            if (offer.getOfferToken() == null || offer.getOfferToken().isEmpty()) continue;
            if (offer.getOfferId() == null) return offer;
            if (first == null) first = offer;
        }
        return first;
    }

    // ---------------------------------------------------------------- purchases

    @Override public void onPurchasesUpdated(BillingResult result, List<Purchase> purchases) {
        main.post(() -> {
            int code = result.getResponseCode();
            boolean fromCheckout = checkoutOpen;
            if (code == BillingResponseCode.OK && purchases != null) {
                handle(purchases);
                if (fromCheckout) checkoutEnded(code);
            } else if (fromCheckout) {
                checkoutEnded(code);
            } else if (code == BillingResponseCode.ITEM_ALREADY_OWNED) {
                reconcile();
            }
        });
    }

    private void checkoutEnded(int code) {
        checkoutOpen = false;
        checkoutTier = null;
        if (code == BillingResponseCode.USER_CANCELED) emit(Contributions.Event.CANCELED);
        else if (code == BillingResponseCode.ITEM_ALREADY_OWNED) reconcile();
        else if (code != BillingResponseCode.OK) emit(Contributions.Event.FAILED);
        // Google Play advises against reusing product details, so load them again for the next contribution.
        setState(offers.isEmpty() ? Contributions.State.UNAVAILABLE : Contributions.State.READY);
        if (client != null && setUp) queryProducts();
        if (code != BillingResponseCode.OK) reconcile();
    }

    /** Finds purchases Google Play has not reported yet, such as pending payments that have since completed. */
    void reconcile() {
        if (reconciling) { reconcileAgain = true; return; }
        reconciling = true;
        connect(() -> client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
            (result, purchases) -> main.post(() -> {
                if (result.getResponseCode() == BillingResponseCode.OK && purchases != null) {
                    boolean outstanding = false;
                    for (Purchase purchase : purchases) if (Contributions.isContribution(productIds(purchase))) {
                        int purchaseState = purchase.getPurchaseState();
                        if (purchaseState == Purchase.PurchaseState.PENDING || purchaseState == Purchase.PurchaseState.PURCHASED) outstanding = true;
                    }
                    handle(purchases);
                    setOutstanding(outstanding || checkoutOpen || !consuming.isEmpty());
                }
                reconciled();
            })), this::reconciled);
    }

    private void reconciled() {
        reconciling = false;
        if (reconcileAgain) { reconcileAgain = false; reconcile(); }
    }

    private void handle(List<Purchase> purchases) {
        List<String> finished = Contributions.readLedger(preferences(app).getString(LEDGER, null));
        for (Purchase purchase : purchases) {
            String token = purchase.getPurchaseToken();
            Contributions.Action action = Contributions.decide(productIds(purchase), purchaseState(purchase), token, finished, consuming);
            if (action == Contributions.Action.WAIT) {
                setOutstanding(true);
                if (pendingAnnounced.add(token)) emit(Contributions.Event.PENDING);
            } else if (action == Contributions.Action.CONSUME) {
                consume(token, 0);
            }
        }
    }

    private static List<String> productIds(Purchase purchase) {
        List<String> ids = new ArrayList<>();
        for (Purchase.Product product : purchase.getProductsList()) ids.add(product.getProductId());
        return ids;
    }

    private static Contributions.PurchaseState purchaseState(Purchase purchase) {
        switch (purchase.getPurchaseState()) {
            case Purchase.PurchaseState.PURCHASED: return Contributions.PurchaseState.PURCHASED;
            case Purchase.PurchaseState.PENDING: return Contributions.PurchaseState.PENDING;
            default: return Contributions.PurchaseState.OTHER;
        }
    }

    /** Consumes a paid contribution, retrying failures that can pass; others wait for the next reconciliation. */
    private void consume(String token, int attempt) {
        consuming.add(token);
        setOutstanding(true);
        ConsumeParams params = ConsumeParams.newBuilder().setPurchaseToken(token).build();
        connect(() -> client.consumeAsync(params, (result, consumed) -> main.post(() -> {
            int code = result.getResponseCode();
            // Not owned means an earlier attempt already consumed it.
            if (code == BillingResponseCode.OK || code == BillingResponseCode.ITEM_NOT_OWNED) {
                consuming.remove(token);
                pendingAnnounced.remove(token);
                SharedPreferences preferences = preferences(app);
                boolean first = !Contributions.readLedger(preferences.getString(LEDGER, null)).contains(token);
                preferences.edit().putString(LEDGER, Contributions.addToLedger(preferences.getString(LEDGER, null), token)).apply();
                if (first) emit(Contributions.Event.THANKED);
                reconcile();
                return;
            }
            retryLater(token, attempt, retryable(code));
        })), () -> retryLater(token, attempt, true));
    }

    private void retryLater(String token, int attempt, boolean retryable) {
        long delay = retryable ? Contributions.retryDelay(attempt + 1) : -1;
        if (delay >= 0) main.postDelayed(() -> consume(token, attempt + 1), delay);
        else consuming.remove(token); // Still outstanding: the next app start or Support development visit tries again.
    }

    private static boolean retryable(int code) {
        return code == BillingResponseCode.SERVICE_DISCONNECTED || code == BillingResponseCode.SERVICE_UNAVAILABLE
            || code == BillingResponseCode.NETWORK_ERROR || code == BillingResponseCode.ERROR;
    }

    // ---------------------------------------------------------------- state

    private void setOutstanding(boolean outstanding) {
        SharedPreferences preferences = preferences(app);
        if (preferences.getBoolean(OUTSTANDING, false) != outstanding) preferences.edit().putBoolean(OUTSTANDING, outstanding).apply();
    }

    private void setState(Contributions.State next) {
        state = next;
        for (Listener listener : new ArrayList<>(listeners)) listener.onContributionChanged();
    }

    private void emit(Contributions.Event event) {
        if (listeners.isEmpty()) {
            // A contribution finished while Support development was closed, for example a pending payment that completed.
            if (event == Contributions.Event.THANKED) Toast.makeText(app, R.string.support_thanks, Toast.LENGTH_LONG).show();
            return;
        }
        for (Listener listener : new ArrayList<>(listeners)) listener.onContributionEvent(event);
    }
}
