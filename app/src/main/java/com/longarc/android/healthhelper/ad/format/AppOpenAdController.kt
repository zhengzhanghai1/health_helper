package com.longarc.android.healthhelper.ad.format

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxAdListener
import com.applovin.mediation.MaxAdRevenueListener
import com.applovin.mediation.MaxError
import com.applovin.mediation.ads.MaxAppOpenAd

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
        MaxAppOpenAd(adUnitId, activity).apply {
            setListener(this@AppOpenAdController)
            setRevenueListener(this@AppOpenAdController)
        }
    }
    private val retryHandler = Handler(Looper.getMainLooper())
    private var pendingRetry: Runnable? = null
    private var retryCount = 0

    fun updateCallback(newCallback: Callback?) {
        callback = newCallback
    }

    fun load() {
        retryCount = 0
        clearPendingRetry()
        ad.loadAd()
    }

    fun isReady(): Boolean = ad.isReady

    fun show(placement: String? = null): Boolean {
        if (!ad.isReady) {
            clearPendingRetry()
            ad.loadAd()
            return false
        }
        if (placement.isNullOrBlank()) ad.showAd() else ad.showAd(placement)
        return true
    }

    fun destroy() {
        clearPendingRetry()
        ad.destroy()
    }

    override fun onAdLoaded(ad: MaxAd) {
        retryCount = 0
        clearPendingRetry()
        callback?.onAdReady(ad)
    }

    override fun onAdDisplayed(ad: MaxAd) = Unit

    override fun onAdHidden(ad: MaxAd) = callback?.onAdHidden(ad) ?: Unit

    override fun onAdClicked(ad: MaxAd) = Unit

    override fun onAdLoadFailed(adUnitId: String, error: MaxError) {
        if (retryCount < maxAutoRetryTimes) {
            retryCount++
            scheduleRetry { ad.loadAd() }
        } else {
            callback?.onAdFailed(adUnitId, error)
        }
    }

    override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) =
        callback?.onAdDisplayFailed(ad, error) ?: Unit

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
