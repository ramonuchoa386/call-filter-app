package com.example.callfilter.adapter.output

import android.app.Activity
import android.content.Context
import com.example.callfilter.BuildConfig
import com.example.callfilter.domain.port.input.AdOutcome
import com.example.callfilter.domain.port.output.AnalyticsEvent
import com.example.callfilter.domain.port.output.AnalyticsPort
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class AdMobRewardedAdapter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val analytics: AnalyticsPort
) {
    private var ad: RewardedAd? = null

    fun preload() {
        RewardedAd.load(
            context,
            BuildConfig.ADMOB_REWARDED_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(loaded: RewardedAd) {
                    ad = loaded
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    analytics.log(AnalyticsEvent.AdFailed(error.code.toString()))
                    ad = null
                }
            }
        )
    }

    private suspend fun ensureConsent(activity: Activity) {
        suspendCancellableCoroutine<Unit> { continuation ->
            val parameters = ConsentRequestParameters.Builder().build()
            UserMessagingPlatform.getConsentInformation(context).requestConsentInfoUpdate(
                activity,
                parameters,
                ConsentInformation.OnConsentInfoUpdateSuccessListener {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ ->
                        continuation.resume(Unit)
                    }
                },
                ConsentInformation.OnConsentInfoUpdateFailureListener { _ ->
                    continuation.resume(Unit)
                }
            )
        }
    }

    suspend fun show(activity: Activity): AdOutcome {
        ensureConsent(activity)
        val atual = ad ?: return AdOutcome.Unavailable("sem_inventario").also { preload() }
        return suspendCancellableCoroutine { continuation ->
            var rewarded = false
            atual.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    ad = null
                    preload()
                    continuation.resume(if (rewarded) AdOutcome.Rewarded else AdOutcome.Dismissed)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    analytics.log(AnalyticsEvent.AdFailed(error.code.toString()))
                    ad = null
                    preload()
                    continuation.resume(AdOutcome.Unavailable("falha_exibicao"))
                }
            }
            atual.show(activity) {
                rewarded = true
                analytics.log(AnalyticsEvent.AdCompleted)
            }
            analytics.log(AnalyticsEvent.AdStarted)
        }
    }
}
