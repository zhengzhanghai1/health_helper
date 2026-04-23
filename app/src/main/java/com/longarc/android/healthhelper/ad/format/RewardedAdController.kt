package com.longarc.android.healthhelper.ad.format

import android.app.Activity
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxAdRevenueListener
import com.applovin.mediation.MaxError
import com.applovin.mediation.MaxReward
import com.applovin.mediation.MaxRewardedAdListener
import com.applovin.mediation.ads.MaxRewardedAd

// 广告类型：激励视频广告
class RewardedAdController(
    private val activity: Activity,
    private val adUnitId: String,
    private var callback: Callback? = null,
    private val maxAutoRetryTimes: Int = 3
) : MaxRewardedAdListener, MaxAdRevenueListener {

    interface Callback {
        fun onAdReady(ad: MaxAd) {}
        fun onAdHidden(ad: MaxAd) {}
        fun onAdFailed(adUnitId: String, error: MaxError) {}
        fun onAdDisplayFailed(ad: MaxAd, error: MaxError) {}
        fun onUserRewarded(ad: MaxAd, reward: MaxReward) {}
    }

    private val ad by lazy {
        MaxRewardedAd.getInstance(adUnitId, activity).apply {
            setListener(this@RewardedAdController)
            setRevenueListener(this@RewardedAdController)
        }
    }
    private var retryCount = 0

    fun updateCallback(newCallback: Callback?) {
        callback = newCallback
    }

    fun isBoundTo(target: Activity): Boolean = activity === target

    fun load() {
        retryCount = 0
        ad.loadAd()
    }

    fun isReady(): Boolean = ad.isReady

    fun show(target: Activity = activity, placement: String? = null) {
        if (!ad.isReady) {
            ad.loadAd()
            return
        }
        if (placement.isNullOrBlank()) ad.showAd(target) else ad.showAd(placement, target)
    }

    fun destroy() = ad.destroy()

    override fun onAdLoaded(ad: MaxAd) {
        retryCount = 0
        callback?.onAdReady(ad)
    }

    override fun onAdDisplayed(ad: MaxAd) = Unit

    override fun onAdHidden(ad: MaxAd) = callback?.onAdHidden(ad) ?: Unit

    override fun onAdClicked(ad: MaxAd) = Unit

    override fun onAdLoadFailed(adUnitId: String, error: MaxError) {
        if (retryCount < maxAutoRetryTimes) {
            retryCount++
            ad.loadAd()
        } else {
            callback?.onAdFailed(adUnitId, error)
        }
    }

    override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) =
        callback?.onAdDisplayFailed(ad, error) ?: Unit

    override fun onUserRewarded(ad: MaxAd, reward: MaxReward) =
        callback?.onUserRewarded(ad, reward) ?: Unit

    override fun onAdRevenuePaid(ad: MaxAd) = Unit
}
