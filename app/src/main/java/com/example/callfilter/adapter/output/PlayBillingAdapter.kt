package com.example.callfilter.adapter.output

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.example.callfilter.domain.port.output.EntitlementPort
import com.example.callfilter.domain.port.output.PremiumRepository
import com.example.callfilter.domain.port.output.PurchaseState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import javax.inject.Inject
import javax.inject.Singleton
import com.example.callfilter.di.IoDispatcher

@Singleton
class PlayBillingAdapter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val premiumRepository: PremiumRepository,
    @param:IoDispatcher private val io: CoroutineDispatcher
) : EntitlementPort {
    private val scope = CoroutineScope(SupervisorJob() + io)

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                handlePurchase(purchase)
            }
        }
    }

    private val billingClient = BillingClient.newBuilder(context)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    init {
        scope.launch {
            val state = currentPurchaseState()
            if (state != null) {
                premiumRepository.setPremium(state == PurchaseState.PURCHASED)
            }
        }
    }

    private suspend fun conectado(): Boolean = suspendCancellableCoroutine { continuation ->
        if (billingClient.isReady) {
            continuation.resume(true)
            return@suspendCancellableCoroutine
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                continuation.resume(billingResult.responseCode == BillingClient.BillingResponseCode.OK)
            }

            override fun onBillingServiceDisconnected() = Unit
        })
    }

    override suspend fun currentPurchaseState(): PurchaseState? {
        if (!conectado()) return null
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        return suspendCancellableCoroutine { continuation ->
            billingClient.queryPurchasesAsync(params) { result, purchases ->
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    continuation.resume(null)
                    return@queryPurchasesAsync
                }
                val purchase = purchases.firstOrNull { it.products.contains(PRODUCT_ID) }
                when (purchase?.purchaseState) {
                    Purchase.PurchaseState.PURCHASED -> {
                        scope.launch { acknowledgeIfNeeded(purchase) }
                        continuation.resume(PurchaseState.PURCHASED)
                    }
                    Purchase.PurchaseState.PENDING -> continuation.resume(PurchaseState.PENDING)
                    else -> continuation.resume(PurchaseState.NONE)
                }
            }
        }
    }

    suspend fun launchPurchase(activity: Activity): BillingResult {
        if (!conectado()) return BillingResult.newBuilder()
            .setResponseCode(BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE).build()
        val product = queryProduct() ?: return BillingResult.newBuilder()
            .setResponseCode(BillingClient.BillingResponseCode.ITEM_UNAVAILABLE).build()
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(product)
                    .build()
            ))
            .build()
        return billingClient.launchBillingFlow(activity, params)
    }

    private suspend fun queryProduct(): ProductDetails? {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(PRODUCT_ID)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            ))
            .build()
        return suspendCancellableCoroutine { continuation ->
            billingClient.queryProductDetailsAsync(params) { result, productDetailsResult ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    val products = productDetailsResult.productDetailsList
                    continuation.resume(if (products.isEmpty()) null else products[0])
                } else {
                    continuation.resume(null)
                }
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
            purchase.products.contains(PRODUCT_ID)
        ) {
            scope.launch {
                acknowledgeIfNeeded(purchase)
                premiumRepository.setPremium(true)
            }
        }
    }

    private suspend fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        suspendCancellableCoroutine<Unit> { continuation ->
            billingClient.acknowledgePurchase(params) { _ ->
                continuation.resume(Unit)
            }
        }
    }

    companion object {
        const val PRODUCT_ID = "premium_lifetime"
    }
}