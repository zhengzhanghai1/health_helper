package com.longarc.android.healthhelper.ad.format

import android.app.Activity
import android.view.ViewGroup
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxAdFormat
import com.applovin.mediation.MaxAdRevenueListener
import com.applovin.mediation.MaxAdViewAdListener
import com.applovin.mediation.MaxError
import com.applovin.mediation.ads.MaxAdView

// 广告类型：MREC 广告
class MrecAdController(
    activity: Activity,
    private val adUnitId: String,
    private val container: ViewGroup,
    private var callback: Callback? = null
) : MaxAdViewAdListener, MaxAdRevenueListener {

    interface Callback {
        fun onAdReady(ad: MaxAd) {}
        fun onAdFailed(adUnitId: String, error: MaxError) {}
    }

    val adView: MaxAdView = MaxAdView(adUnitId, MaxAdFormat.MREC, activity).apply {
        setListener(this@MrecAdController)
        setRevenueListener(this@MrecAdController)
    }

    init {
        container.removeAllViews()
        container.addView(adView)
    }

    fun updateCallback(newCallback: Callback?) {
        callback = newCallback
    }

    fun load() = adView.loadAd()

    fun destroy() {
        container.removeView(adView)
        adView.destroy()
    }

    override fun onAdLoaded(ad: MaxAd) = callback?.onAdReady(ad) ?: Unit

    override fun onAdDisplayed(ad: MaxAd) = Unit

    override fun onAdHidden(ad: MaxAd) = Unit

    override fun onAdClicked(ad: MaxAd) = Unit

    override fun onAdLoadFailed(adUnitId: String, error: MaxError) =
        callback?.onAdFailed(adUnitId, error) ?: Unit

    override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) = Unit

    override fun onAdExpanded(ad: MaxAd) = Unit

    override fun onAdCollapsed(ad: MaxAd) = Unit

    override fun onAdRevenuePaid(ad: MaxAd) = Unit
}
