package com.wilddream.wordwhisper.app.ad.format

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxAdRevenueListener
import com.applovin.mediation.MaxAdViewAdListener
import com.applovin.mediation.MaxError
import com.applovin.mediation.ads.MaxAdView
import com.wilddream.wordwhisper.app.ad.TAG_AD
import com.wilddream.wordwhisper.app.util.AppLogger

// 广告类型：Banner 广告
class BannerAdController(
    activity: Activity,
    private val adUnitId: String,
    private val container: ViewGroup,
    private var callback: Callback? = null,
    private val maxAutoRetryTimes: Int = 3,
    private val retryDelayMs: Long = 2000L
) : MaxAdViewAdListener, MaxAdRevenueListener {

    interface Callback {
        fun onAdReady(ad: MaxAd) {}
        fun onAdFailed(adUnitId: String, error: MaxError) {}
    }

    val adView: MaxAdView = MaxAdView(adUnitId).apply {
        setListener(this@BannerAdController)
        setRevenueListener(this@BannerAdController)
    }
    private val retryHandler = Handler(Looper.getMainLooper())
    private var pendingRetry: Runnable? = null
    private var retryCount = 0

    init {
        container.removeAllViews()
        container.addView(adView)
    }

    fun updateCallback(newCallback: Callback?) {
        AppLogger.d("Banner updateCallback", TAG_AD)
        callback = newCallback
    }

    fun load() {
        AppLogger.d("Banner load", TAG_AD)
        retryCount = 0
        clearPendingRetry()
        adView.loadAd()
    }

    fun destroy() {
        AppLogger.d("Banner destroy", TAG_AD)
        clearPendingRetry()
        container.removeView(adView)
        adView.destroy()
    }

    override fun onAdLoaded(ad: MaxAd) {
        AppLogger.d("Banner callback onAdLoaded", TAG_AD)
        retryCount = 0
        clearPendingRetry()
        callback?.onAdReady(ad)
    }

    override fun onAdDisplayed(ad: MaxAd) {
        AppLogger.d("Banner callback onAdDisplayed", TAG_AD)
    }

    override fun onAdHidden(ad: MaxAd) {
        AppLogger.d("Banner callback onAdHidden", TAG_AD)
    }

    override fun onAdClicked(ad: MaxAd) {
        AppLogger.d("Banner callback onAdClicked", TAG_AD)
    }

    override fun onAdLoadFailed(adUnitId: String, error: MaxError) {
        if (error.code == 204) {
            AppLogger.i("Banner no fill (code=204): 当前设备暂无可投放广告，非异常", TAG_AD)
        }
        if (retryCount < maxAutoRetryTimes) {
            retryCount++
            AppLogger.w(
                "Banner callback onAdLoadFailed: $error, retry=$retryCount/$maxAutoRetryTimes",
                TAG_AD
            )
            scheduleRetry { adView.loadAd() }
        } else {
            AppLogger.w("Banner callback onAdLoadFailed final: $error", TAG_AD)
            callback?.onAdFailed(adUnitId, error)
        }
    }

    override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) {
        AppLogger.w("Banner callback onAdDisplayFailed: $error", TAG_AD)
    }

    override fun onAdExpanded(ad: MaxAd) {
        AppLogger.d("Banner callback onAdExpanded", TAG_AD)
    }

    override fun onAdCollapsed(ad: MaxAd) {
        AppLogger.d("Banner callback onAdCollapsed", TAG_AD)
    }

    override fun onAdRevenuePaid(ad: MaxAd) {
        AppLogger.d("Banner callback onAdRevenuePaid", TAG_AD)
    }

    private fun scheduleRetry(action: () -> Unit) {
        clearPendingRetry()
        AppLogger.d("Banner scheduleRetry delay=${retryDelayMs}ms", TAG_AD)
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
