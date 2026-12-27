package com.isdow.apps.ultranoti;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Base64;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.util.Consumer;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClient.BillingResponseCode;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class AdRemovalBilling {
    private static final String TAG = "AdRemovalBilling";
    private static final String PRODUCT_ID = "remove_ads";
    private static final String BUY_OPTION_ID = "buy";
    private static final String OWNED_KEY = "owned";

    enum Ownership {
        CHECKING, AVAILABLE, PENDING, OWNED, UNAVAILABLE
    }

    static final class Offer {
        final String price;
        private final ProductDetails product;
        private final String token;

        Offer(ProductDetails product, ProductDetails.OneTimePurchaseOfferDetails details) {
            this.product = product;
            price = details.getFormattedPrice();
            token = details.getOfferToken();
        }
    }

    private static AdRemovalBilling instance;

    // Activities and Play callbacks access this process-wide client on the main thread.
    static AdRemovalBilling get(Context context) {
        if (instance == null) {
            instance = new AdRemovalBilling(context.getApplicationContext());
        }
        return instance;
    }

    private final Context context;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final SharedPreferences cache;
    private final PublicKey publicKey;
    private final BillingClient client;
    private final MutableLiveData<Ownership> ownership;
    private final List<Consumer<Boolean>> connectionRequests = new ArrayList<>();
    private final Set<String> acknowledging = new HashSet<>();
    private boolean connectedOnce;
    private boolean purchaseFlowOpen;
    private int ownershipRequest;

    private AdRemovalBilling(Context context) {
        this.context = context;
        cache = context.getSharedPreferences("ad_removal", Context.MODE_PRIVATE);
        publicKey = readPublicKey(context.getString(R.string.play_billing_public_key));
        ownership = new MutableLiveData<>(cache.getBoolean(OWNED_KEY, false)
                ? Ownership.OWNED : Ownership.CHECKING);
        client = BillingClient.newBuilder(context)
                .setListener((result, purchases) -> mainHandler.post(
                        () -> onPurchasesUpdated(result, purchases)))
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .enableAutoServiceReconnection()
                .build();
    }

    LiveData<Ownership> ownership() {
        return ownership;
    }

    void refresh(@Nullable Consumer<Boolean> completion) {
        int request = ++ownershipRequest;
        withBilling(ready -> {
            if (!ready) {
                finishRefresh(request, null, completion);
                return;
            }

            QueryPurchasesParams params = QueryPurchasesParams.newBuilder()
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build();
            client.queryPurchasesAsync(params, (result, purchases) -> mainHandler.post(() ->
                    finishRefresh(request, isOk(result) ? purchases : null, completion)));
        });
    }

    void queryOffer(Consumer<Offer> completion) {
        withBilling(ready -> {
            if (!ready) {
                completion.accept(null);
                return;
            }

            QueryProductDetailsParams.Product product = QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(PRODUCT_ID)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build();
            QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                    .setProductList(Collections.singletonList(product))
                    .build();
            client.queryProductDetailsAsync(params, (result, products) -> mainHandler.post(() ->
                    completion.accept(isOk(result) ? findOffer(products.getProductDetailsList()) : null)));
        });
    }

    void launchPurchase(Activity activity, Offer offer) {
        if (purchaseFlowOpen || ownership.getValue() == Ownership.OWNED
                || ownership.getValue() == Ownership.PENDING) {
            return;
        }

        BillingFlowParams.ProductDetailsParams product = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(offer.product)
                .setOfferToken(offer.token)
                .build();
        BillingFlowParams params = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(Collections.singletonList(product))
                .build();
        BillingResult result = client.launchBillingFlow(activity, params);
        purchaseFlowOpen = isOk(result);
        if (!purchaseFlowOpen) {
            onPurchasesUpdated(result, null);
        }
    }

    private void withBilling(Consumer<Boolean> request) {
        if (publicKey == null || connectedOnce) {
            request.accept(publicKey != null);
            return;
        }

        connectionRequests.add(request);
        if (connectionRequests.size() > 1) {
            return;
        }

        client.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(BillingResult result) {
                mainHandler.post(() -> {
                    connectedOnce = isOk(result);
                    List<Consumer<Boolean>> waiting = new ArrayList<>(connectionRequests);
                    connectionRequests.clear();
                    for (Consumer<Boolean> callback : waiting) {
                        callback.accept(connectedOnce);
                    }
                });
            }

            @Override
            public void onBillingServiceDisconnected() {
                // The billing client reconnects on the next request.
            }
        });
    }

    private void finishRefresh(int request, @Nullable List<Purchase> purchases,
                               @Nullable Consumer<Boolean> completion) {
        if (request != ownershipRequest) {
            // An older snapshot must not overwrite a purchase update or a newer query.
            if (completion != null) {
                refresh(completion);
            }
            return;
        }

        Ownership result = purchases == null ? Ownership.UNAVAILABLE : processPurchases(purchases);
        if (result != Ownership.UNAVAILABLE || (ownership.getValue() != Ownership.OWNED
                && ownership.getValue() != Ownership.PENDING)) {
            setOwnership(result);
        }
        if (completion != null) {
            completion.accept(result != Ownership.UNAVAILABLE);
        }
    }

    private void onPurchasesUpdated(BillingResult result, @Nullable List<Purchase> purchases) {
        purchaseFlowOpen = false;
        switch (result.getResponseCode()) {
            case BillingResponseCode.OK:
                Ownership updated = purchases == null ? Ownership.AVAILABLE : processPurchases(purchases);
                if (updated == Ownership.OWNED || (updated == Ownership.PENDING
                        && ownership.getValue() != Ownership.OWNED)) {
                    ownershipRequest++;
                    setOwnership(updated);
                } else if (updated == Ownership.UNAVAILABLE) {
                    showCheckoutError();
                }
                break;
            case BillingResponseCode.ITEM_ALREADY_OWNED:
                refresh(null);
                break;
            case BillingResponseCode.USER_CANCELED:
                break;
            default:
                showCheckoutError();
                break;
        }
    }

    private Ownership processPurchases(List<Purchase> purchases) {
        Ownership result = Ownership.AVAILABLE;
        for (Purchase purchase : purchases) {
            if (!purchase.getProducts().contains(PRODUCT_ID)
                    || !context.getPackageName().equals(purchase.getPackageName())) {
                continue;
            }
            if (purchase.getPurchaseState() == Purchase.PurchaseState.PENDING) {
                result = Ownership.PENDING;
            } else if (purchase.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
                if (TextUtils.isEmpty(purchase.getPurchaseToken()) || !verifyPurchase(purchase)) {
                    return Ownership.UNAVAILABLE;
                }
                acknowledge(purchase, true);
                return Ownership.OWNED;
            }
        }
        return result;
    }

    private void setOwnership(Ownership state) {
        boolean owned = state == Ownership.OWNED;
        if (cache.getBoolean(OWNED_KEY, false) != owned) {
            cache.edit().putBoolean(OWNED_KEY, owned).apply();
        }
        ownership.setValue(state);
    }

    private void acknowledge(Purchase purchase, boolean retry) {
        String token = purchase.getPurchaseToken();
        if (purchase.isAcknowledged() || !acknowledging.add(token)) {
            return;
        }
        AcknowledgePurchaseParams params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(token)
                .build();
        client.acknowledgePurchase(params, result -> mainHandler.post(() -> {
            acknowledging.remove(token);
            if (!isOk(result)) {
                Log.w(TAG, "Purchase acknowledgment response: " + result.getResponseCode());
                if (retry && result.getResponseCode() != BillingResponseCode.ITEM_NOT_OWNED) {
                    mainHandler.postDelayed(() -> acknowledge(purchase, false), 5000);
                }
            }
        }));
    }

    private static Offer findOffer(List<ProductDetails> products) {
        for (ProductDetails product : products) {
            List<ProductDetails.OneTimePurchaseOfferDetails> options = product.getOneTimePurchaseOfferDetailsList();
            if (!PRODUCT_ID.equals(product.getProductId()) || options == null) {
                continue;
            }
            for (ProductDetails.OneTimePurchaseOfferDetails option : options) {
                if (BUY_OPTION_ID.equals(option.getPurchaseOptionId()) && TextUtils.isEmpty(option.getOfferId())
                        && option.getRentalDetails() == null && !TextUtils.isEmpty(option.getOfferToken())) {
                    return new Offer(product, option);
                }
            }
        }
        return null;
    }

    private static PublicKey readPublicKey(String encodedKey) {
        if (encodedKey.isEmpty()) {
            return null;
        }
        try {
            byte[] key = Base64.decode(encodedKey, Base64.DEFAULT);
            return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(key));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            Log.w(TAG, "Invalid Google Play billing public key");
            return null;
        }
    }

    private boolean verifyPurchase(Purchase purchase) {
        if (publicKey == null || TextUtils.isEmpty(purchase.getSignature())) {
            return false;
        }
        try {
            byte[] signature = Base64.decode(purchase.getSignature(), Base64.DEFAULT);
            return verifySignature(publicKey, purchase.getOriginalJson(), signature);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    static boolean verifySignature(PublicKey key, String purchaseJson, byte[] signature)
            throws GeneralSecurityException {
        // Google Play signs the purchase JSON with SHA1withRSA.
        Signature verifier = Signature.getInstance("SHA1withRSA");
        verifier.initVerify(key);
        verifier.update(purchaseJson.getBytes(StandardCharsets.UTF_8));
        return verifier.verify(signature);
    }

    private void showCheckoutError() {
        Toast.makeText(context, R.string.ad_removal_purchase_error, Toast.LENGTH_SHORT).show();
    }

    private static boolean isOk(BillingResult result) {
        return result.getResponseCode() == BillingResponseCode.OK;
    }
}
