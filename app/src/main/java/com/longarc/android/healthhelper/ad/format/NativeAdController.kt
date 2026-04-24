package com.wilddream.wordwhisper.app.ad.format

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxAdRevenueListener
import com.applovin.mediation.MaxError
import com.applovin.mediation.nativeAds.MaxNativeAdListener
import com.applovin.mediation.nativeAds.MaxNativeAdLoader
import com.applovin.mediation.nativeAds.MaxNativeAdView
import com.applovin.mediation.nativeAds.MaxNativeAdViewBinder
import com.wilddream.wordwhisper.app.ad.TAG_AD
import com.wilddream.wordwhisper.app.util.AppLogger

// 广告类型：Native 原生广告
class NativeAdController(
    activity: Activity,
    private val adUnitId: String,
    private val container: ViewGroup,
    private val binder: MaxNativeAdViewBinder,
    private var callback: Callback? = null,
    private val maxAutoRetryTimes: Int = 3,
    private val retryDelayMs: Long = 2000L
) : MaxNativeAdListener(), MaxAdRevenueListener {

    interface Callback {
        fun onNativeAdLoaded(nativeAdView: MaxNativeAdView?, ad: MaxAd) {}
        fun onNativeAdLoadFailed(adUnitId: String, error: MaxError) {}
    }

    private val loader: MaxNativeAdLoader = MaxNativeAdLoader(adUnitId).apply {
        setNativeAdListener(this@NativeAdController)
        setRevenueListener(this@NativeAdController)
    }
    private val retryHandler = Handler(Looper.getMainLooper())
    private var pendingRetry: Runnable? = null

    private var loadedAd: MaxAd? = null
    private var retryCount = 0

    fun updateCallback(newCallback: Callback?) {
        AppLogger.d("Native updateCallback", TAG_AD)
        callback = newCallback
    }

    fun load() {
        AppLogger.d("Native load", TAG_AD)
        retryCount = 0
        clearPendingRetry()
        loader.loadAd(MaxNativeAdView(binder, container.context))
    }

    fun destroy() {
        AppLogger.d("Native destroy", TAG_AD)
        clearPendingRetry()
        loadedAd?.let { loader.destroy(it) }
        loadedAd = null
        container.removeAllViews()
        loader.destroy()
    }

    override fun onNativeAdLoaded(nativeAdView: MaxNativeAdView?, ad: MaxAd) {
        AppLogger.d("Native callback onNativeAdLoaded", TAG_AD)
        retryCount = 0
        clearPendingRetry()
        loadedAd?.let { loader.destroy(it) }
        loadedAd = ad
        container.removeAllViews()
        nativeAdView?.let { container.addView(it) }
        callback?.onNativeAdLoaded(nativeAdView, ad)
    }

    override fun onNativeAdLoadFailed(adUnitId: String, error: MaxError) {
        if (error.code == 204) {
            AppLogger.i("Native no fill (code=204): 当前设备暂无可投放广告，非异常", TAG_AD)
        }
        if (retryCount < maxAutoRetryTimes) {
            retryCount++
            AppLogger.w(
                "Native callback onNativeAdLoadFailed: $error, retry=$retryCount/$maxAutoRetryTimes",
                TAG_AD
            )
            scheduleRetry { loader.loadAd(MaxNativeAdView(binder, container.context)) }
        } else {
            AppLogger.w("Native callback onNativeAdLoadFailed final: $error", TAG_AD)
            callback?.onNativeAdLoadFailed(adUnitId, error)
        }
    }

    override fun onNativeAdClicked(ad: MaxAd) {
        AppLogger.d("Native callback onNativeAdClicked", TAG_AD)
    }

    override fun onNativeAdExpired(ad: MaxAd) {
        AppLogger.w("Native callback onNativeAdExpired", TAG_AD)
    }

    override fun onAdRevenuePaid(ad: MaxAd) {
        AppLogger.d("Native callback onAdRevenuePaid", TAG_AD)
    }

    private fun scheduleRetry(action: () -> Unit) {
        clearPendingRetry()
        AppLogger.d("Native scheduleRetry delay=${retryDelayMs}ms", TAG_AD)
        pendingRetry = Runnable {
            pendingRetry = null
            action()
        }
        retryHandler.postDelayed(pendingRetry!!, retryDelayMs)
    }

    private fun clearPendingRetry() {
        pendingRetry?.let { retryHandler.removeCallbacks(it) }
        pendingRetry = null
    }
}
