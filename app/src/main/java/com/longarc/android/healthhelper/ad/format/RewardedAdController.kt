package com.wilddream.wordwhisper.app.ad.format

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxAdRevenueListener
import com.applovin.mediation.MaxError
import com.applovin.mediation.MaxReward
import com.applovin.mediation.MaxRewardedAdListener
import com.applovin.mediation.ads.MaxRewardedAd
import com.wilddream.wordwhisper.app.ad.TAG_AD
import com.wilddream.wordwhisper.app.util.AppLogger

// 广告类型：激励视频广告
class RewardedAdController(
    private val activity: Activity,
    private val adUnitId: String,
    private var callback: Callback? = null,
    private val maxAutoRetryTimes: Int = 3,
    private val retryDelayMs: Long = 2000L
) : MaxRewardedAdListener, MaxAdRevenueListener {

    interface Callback {
        fun onAdReady(ad: MaxAd) {}
        fun onAdHidden(ad: MaxAd) {}
        fun onAdFailed(adUnitId: String, error: MaxError) {}
        fun onAdDisplayFailed(ad: MaxAd, error: MaxError) {}
        fun onUserRewarded(ad: MaxAd, reward: MaxReward) {}
    }

    private val ad by lazy {
        MaxRewardedAd.getInstance(adUnitId).apply {
            setListener(this@RewardedAdController)
            setRevenueListener(this@RewardedAdController)
        }
    }
    private val retryHandler = Handler(Looper.getMainLooper())
    private var pendingRetry: Runnable? = null
    private var retryCount = 0

    fun updateCallback(newCallback: Callback?) {
        AppLogger.d("Rewarded updateCallback", TAG_AD)
        callback = newCallback
    }

    fun isBoundTo(target: Activity): Boolean = activity === target

    fun load() {
        AppLogger.d("Rewarded load", TAG_AD)
        retryCount = 0
        clearPendingRetry()
        ad.loadAd()
    }

    fun isReady(): Boolean = ad.isReady

    fun show(target: Activity = activity, placement: String? = null) {
        if (!ad.isReady) {
            AppLogger.w("Rewarded show skipped: not ready, trigger load", TAG_AD)
            clearPendingRetry()
            ad.loadAd()
            return
        }
        AppLogger.d("Rewarded show placement=${placement ?: "default"}", TAG_AD)
        if (placement.isNullOrBlank()) ad.showAd(target) else ad.showAd(placement, target)
    }

    fun destroy() {
        AppLogger.d("Rewarded destroy", TAG_AD)
        clearPendingRetry()
        ad.destroy()
    }

    override fun onAdLoaded(ad: MaxAd) {
        AppLogger.d("Rewarded callback onAdLoaded", TAG_AD)
        retryCount = 0
        clearPendingRetry()
        callback?.onAdReady(ad)
    }

    override fun onAdDisplayed(ad: MaxAd) {
        AppLogger.d("Rewarded callback onAdDisplayed", TAG_AD)
    }

    override fun onAdHidden(ad: MaxAd) {
        AppLogger.d("Rewarded callback onAdHidden", TAG_AD)
        callback?.onAdHidden(ad) ?: Unit
    }

    override fun onAdClicked(ad: MaxAd) {
        AppLogger.d("Rewarded callback onAdClicked", TAG_AD)
    }

    override fun onAdLoadFailed(adUnitId: String, error: MaxError) {
        if (error.code == 204) {
            AppLogger.i("Rewarded no fill (code=204): 当前设备暂无可投放广告，非异常", TAG_AD)
        }
        if (retryCount < maxAutoRetryTimes) {
            retryCount++
            AppLogger.w(
                "Rewarded callback onAdLoadFailed: $error, retry=$retryCount/$maxAutoRetryTimes",
                TAG_AD
            )
            scheduleRetry { ad.loadAd() }
        } else {
            AppLogger.w("Rewarded callback onAdLoadFailed final: $error", TAG_AD)
            callback?.onAdFailed(adUnitId, error)
        }
    }

    override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) {
        AppLogger.w("Rewarded callback onAdDisplayFailed: $error", TAG_AD)
        callback?.onAdDisplayFailed(ad, error) ?: Unit
    }

    override fun onUserRewarded(ad: MaxAd, reward: MaxReward) {
        AppLogger.d("Rewarded callback onUserRewarded", TAG_AD)
        callback?.onUserRewarded(ad, reward) ?: Unit
    }

    override fun onAdRevenuePaid(ad: MaxAd) {
        AppLogger.d("Rewarded callback onAdRevenuePaid", TAG_AD)
    }

    private fun scheduleRetry(action: () -> Unit) {
        clearPendingRetry()
        AppLogger.d("Rewarded scheduleRetry delay=${retryDelayMs}ms", TAG_AD)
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
