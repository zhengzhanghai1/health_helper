package com.wilddream.wordwhisper.app.ad.format

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxAdFormat
import com.applovin.mediation.MaxAdRevenueListener
import com.applovin.mediation.MaxAdViewAdListener
import com.applovin.mediation.MaxError
import com.applovin.mediation.ads.MaxAdView
import com.wilddream.wordwhisper.app.ad.TAG_AD
import com.wilddream.wordwhisper.app.util.AppLogger

// 广告类型：MREC 广告
class MrecAdController(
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

    val adView: MaxAdView = MaxAdView(adUnitId, MaxAdFormat.MREC).apply {
        setListener(this@MrecAdController)
        setRevenueListener(this@MrecAdController)
    }
    private val retryHandler = Handler(Looper.getMainLooper())
    private var pendingRetry: Runnable? = null
    private var retryCount = 0

    init {
        container.removeAllViews()
        container.addView(adView)
    }

    fun updateCallback(newCallback: Callback?) {
        AppLogger.d("Mrec updateCallback", TAG_AD)
        callback = newCallback
    }

    fun load() {
        AppLogger.d("Mrec load", TAG_AD)
        retryCount = 0
        clearPendingRetry()
        adView.loadAd()
    }

    fun destroy() {
        AppLogger.d("Mrec destroy", TAG_AD)
        clearPendingRetry()
        container.removeView(adView)
        adView.destroy()
    }

    override fun onAdLoaded(ad: MaxAd) {
        AppLogger.d("Mrec callback onAdLoaded", TAG_AD)
        retryCount = 0
        clearPendingRetry()
        callback?.onAdReady(ad)
    }

    override fun onAdDisplayed(ad: MaxAd) {
        AppLogger.d("Mrec callback onAdDisplayed", TAG_AD)
    }

    override fun onAdHidden(ad: MaxAd) {
        AppLogger.d("Mrec callback onAdHidden", TAG_AD)
    }

    override fun onAdClicked(ad: MaxAd) {
        AppLogger.d("Mrec callback onAdClicked", TAG_AD)
    }

    override fun onAdLoadFailed(adUnitId: String, error: MaxError) {
        if (error.code == 204) {
            AppLogger.i("Mrec no fill (code=204): 当前设备暂无可投放广告，非异常", TAG_AD)
        }
        if (retryCount < maxAutoRetryTimes) {
            retryCount++
            AppLogger.w(
                "Mrec callback onAdLoadFailed: $error, retry=$retryCount/$maxAutoRetryTimes",
                TAG_AD
            )
            scheduleRetry { adView.loadAd() }
        } else {
            AppLogger.w("Mrec callback onAdLoadFailed final: $error", TAG_AD)
            callback?.onAdFailed(adUnitId, error)
        }
    }

    override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) {
        AppLogger.w("Mrec callback onAdDisplayFailed: $error", TAG_AD)
    }

    override fun onAdExpanded(ad: MaxAd) {
        AppLogger.d("Mrec callback onAdExpanded", TAG_AD)
    }

    override fun onAdCollapsed(ad: MaxAd) {
        AppLogger.d("Mrec callback onAdCollapsed", TAG_AD)
    }

    override fun onAdRevenuePaid(ad: MaxAd) {
        AppLogger.d("Mrec callback onAdRevenuePaid", TAG_AD)
    }

    private fun scheduleRetry(action: () -> Unit) {
        clearPendingRetry()
        AppLogger.d("Mrec scheduleRetry delay=${retryDelayMs}ms", TAG_AD)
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
