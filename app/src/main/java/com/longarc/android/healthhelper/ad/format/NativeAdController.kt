package com.longarc.android.healthhelper.ad.format

import android.app.Activity
import android.view.ViewGroup
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxAdRevenueListener
import com.applovin.mediation.MaxError
import com.applovin.mediation.nativeAds.MaxNativeAdListener
import com.applovin.mediation.nativeAds.MaxNativeAdLoader
import com.applovin.mediation.nativeAds.MaxNativeAdView
import com.applovin.mediation.nativeAds.MaxNativeAdViewBinder

// 广告类型：Native 原生广告
class NativeAdController(
    activity: Activity,
    private val adUnitId: String,
    private val container: ViewGroup,
    private val binder: MaxNativeAdViewBinder,
    private var callback: Callback? = null
) : MaxNativeAdListener(), MaxAdRevenueListener {

    interface Callback {
        fun onNativeAdLoaded(nativeAdView: MaxNativeAdView?, ad: MaxAd) {}
        fun onNativeAdLoadFailed(adUnitId: String, error: MaxError) {}
    }

    private val loader: MaxNativeAdLoader = MaxNativeAdLoader(adUnitId, activity).apply {
        setNativeAdListener(this@NativeAdController)
        setRevenueListener(this@NativeAdController)
    }

    private var loadedAd: MaxAd? = null

    fun updateCallback(newCallback: Callback?) {
        callback = newCallback
    }

    fun load() {
        loader.loadAd(MaxNativeAdView(binder, container.context))
    }

    fun destroy() {
        loadedAd?.let { loader.destroy(it) }
        loadedAd = null
        container.removeAllViews()
        loader.destroy()
    }

    override fun onNativeAdLoaded(nativeAdView: MaxNativeAdView?, ad: MaxAd) {
        loadedAd?.let { loader.destroy(it) }
        loadedAd = ad
        container.removeAllViews()
        nativeAdView?.let { container.addView(it) }
        callback?.onNativeAdLoaded(nativeAdView, ad)
    }

    override fun onNativeAdLoadFailed(adUnitId: String, error: MaxError) {
        callback?.onNativeAdLoadFailed(adUnitId, error)
    }

    override fun onNativeAdClicked(ad: MaxAd) {
        Unit
    }

    override fun onNativeAdExpired(ad: MaxAd) {
        Unit
    }

    override fun onAdRevenuePaid(ad: MaxAd) {
        Unit
    }
}
