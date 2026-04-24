package com.longarc.android.healthhelper.ad.format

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

    val adView: MaxAdView = MaxAdView(adUnitId, MaxAdFormat.MREC, activity).apply {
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
        callback = newCallback
    }

    fun load() {
        retryCount = 0
        clearPendingRetry()
        adView.loadAd()
    }

    fun destroy() {
        clearPendingRetry()
        container.removeView(adView)
        adView.destroy()
    }

    override fun onAdLoaded(ad: MaxAd) {
        retryCount = 0
        clearPendingRetry()
        callback?.onAdReady(ad)
    }

    override fun onAdDisplayed(ad: MaxAd) = Unit

    override fun onAdHidden(ad: MaxAd) = Unit

    override fun onAdClicked(ad: MaxAd) = Unit

    override fun onAdLoadFailed(adUnitId: String, error: MaxError) {
        if (retryCount < maxAutoRetryTimes) {
            retryCount++
            scheduleRetry { adView.loadAd() }
        } else {
            callback?.onAdFailed(adUnitId, error)
        }
    }

    override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) = Unit

    override fun onAdExpanded(ad: MaxAd) = Unit

    override fun onAdCollapsed(ad: MaxAd) = Unit

    override fun onAdRevenuePaid(ad: MaxAd) = Unit

    private fun scheduleRetry(action: () -> Unit) {
        clearPendingRetry()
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
