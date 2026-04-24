package com.wilddream.wordwhisper.app.ad.format

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxAdListener
import com.applovin.mediation.MaxAdRevenueListener
import com.applovin.mediation.MaxError
import com.applovin.mediation.ads.MaxAppOpenAd
import com.wilddream.wordwhisper.app.ad.TAG_AD
import com.wilddream.wordwhisper.app.util.AppLogger

// 广告类型：开屏广告（App Open）
class AppOpenAdController(
    activity: Activity,
    private val adUnitId: String,
    private var callback: Callback? = null,
    private val maxAutoRetryTimes: Int = 3,
    private val retryDelayMs: Long = 2000L
) : MaxAdListener, MaxAdRevenueListener {

    interface Callback {
        fun onAdReady(ad: MaxAd) {}
        fun onAdHidden(ad: MaxAd) {}
        fun onAdFailed(adUnitId: String, error: MaxError) {}
        fun onAdDisplayFailed(ad: MaxAd, error: MaxError) {}
    }

    private val ad by lazy {
        MaxAppOpenAd(adUnitId).apply {
            setListener(this@AppOpenAdController)
            setRevenueListener(this@AppOpenAdController)
        }
    }
    private val retryHandler = Handler(Looper.getMainLooper())
    private var pendingRetry: Runnable? = null
    private var retryCount = 0

    fun updateCallback(newCallback: Callback?) {
        AppLogger.d("AppOpen updateCallback", TAG_AD)
        callback = newCallback
    }

    fun load() {
        AppLogger.d("AppOpen load", TAG_AD)
        retryCount = 0
        clearPendingRetry()
        ad.loadAd()
    }

    fun isReady(): Boolean = ad.isReady

    fun show(placement: String? = null): Boolean {
        if (!ad.isReady) {
            AppLogger.w("AppOpen show skipped: not ready, trigger load", TAG_AD)
            clearPendingRetry()
            ad.loadAd()
            return false
        }
        AppLogger.d("AppOpen show placement=${placement ?: "default"}", TAG_AD)
        if (placement.isNullOrBlank()) ad.showAd() else ad.showAd(placement)
        return true
    }

    fun destroy() {
        AppLogger.d("AppOpen destroy", TAG_AD)
        clearPendingRetry()
        ad.destroy()
    }

    override fun onAdLoaded(ad: MaxAd) {
        AppLogger.d("AppOpen callback onAdLoaded", TAG_AD)
        retryCount = 0
        clearPendingRetry()
        callback?.onAdReady(ad)
    }

    override fun onAdDisplayed(ad: MaxAd) {
        AppLogger.d("AppOpen callback onAdDisplayed", TAG_AD)
    }

    override fun onAdHidden(ad: MaxAd) {
        AppLogger.d("AppOpen callback onAdHidden", TAG_AD)
        callback?.onAdHidden(ad) ?: Unit
    }

    override fun onAdClicked(ad: MaxAd) {
        AppLogger.d("AppOpen callback onAdClicked", TAG_AD)
    }

    override fun onAdLoadFailed(adUnitId: String, error: MaxError) {
        if (error.code == 204) {
            AppLogger.i("AppOpen no fill (code=204): 当前设备暂无可投放广告，非异常", TAG_AD)
        }
        if (retryCount < maxAutoRetryTimes) {
            retryCount++
            AppLogger.w(
                "AppOpen callback onAdLoadFailed: $error, retry=$retryCount/$maxAutoRetryTimes",
                TAG_AD
            )
            scheduleRetry { ad.loadAd() }
        } else {
            AppLogger.w("AppOpen callback onAdLoadFailed final: $error", TAG_AD)
            callback?.onAdFailed(adUnitId, error)
        }
    }

    override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) {
        AppLogger.w("AppOpen callback onAdDisplayFailed: $error", TAG_AD)
        callback?.onAdDisplayFailed(ad, error) ?: Unit
    }

    override fun onAdRevenuePaid(ad: MaxAd) {
        AppLogger.d("AppOpen callback onAdRevenuePaid", TAG_AD)
    }

    private fun scheduleRetry(action: () -> Unit) {
        clearPendingRetry()
        AppLogger.d("AppOpen scheduleRetry delay=${retryDelayMs}ms", TAG_AD)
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
