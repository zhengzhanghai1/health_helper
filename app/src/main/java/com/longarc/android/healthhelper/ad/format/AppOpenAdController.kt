package com.longarc.android.healthhelper.ad.format

import android.app.Activity
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxAdListener
import com.applovin.mediation.MaxAdRevenueListener
import com.applovin.mediation.MaxError
import com.applovin.mediation.ads.MaxAppOpenAd

// 广告类型：开屏广告（App Open）
class AppOpenAdController(
    activity: Activity,
    private val adUnitId: String,
    private var callback: Callback? = null
) : MaxAdListener, MaxAdRevenueListener {

    interface Callback {
        fun onAdReady(ad: MaxAd) {}
        fun onAdHidden(ad: MaxAd) {}
        fun onAdFailed(adUnitId: String, error: MaxError) {}
        fun onAdDisplayFailed(ad: MaxAd, error: MaxError) {}
    }

    private val ad by lazy {
        MaxAppOpenAd(adUnitId, activity).apply {
            setListener(this@AppOpenAdController)
            setRevenueListener(this@AppOpenAdController)
        }
    }

    fun updateCallback(newCallback: Callback?) {
        callback = newCallback
    }

    fun load() = ad.loadAd()

    fun isReady(): Boolean = ad.isReady

    fun show(placement: String? = null): Boolean {
        if (!ad.isReady) {
            ad.loadAd()
            return false
        }
        if (placement.isNullOrBlank()) ad.showAd() else ad.showAd(placement)
        return true
    }

    fun destroy() = ad.destroy()

    override fun onAdLoaded(ad: MaxAd) = callback?.onAdReady(ad) ?: Unit

    override fun onAdDisplayed(ad: MaxAd) = Unit

    override fun onAdHidden(ad: MaxAd) = callback?.onAdHidden(ad) ?: Unit

    override fun onAdClicked(ad: MaxAd) = Unit

    override fun onAdLoadFailed(adUnitId: String, error: MaxError) =
        callback?.onAdFailed(adUnitId, error) ?: Unit

    override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) =
        callback?.onAdDisplayFailed(ad, error) ?: Unit

    override fun onAdRevenuePaid(ad: MaxAd) = Unit
}
