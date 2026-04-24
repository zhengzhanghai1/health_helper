package com.longarc.android.healthhelper.ad

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import com.applovin.mediation.nativeAds.MaxNativeAdViewBinder
import com.applovin.sdk.AppLovinMediationProvider
import com.applovin.sdk.AppLovinSdk
import com.applovin.sdk.AppLovinSdkInitializationConfiguration
import com.longarc.android.healthhelper.ad.format.AppOpenAdController
import com.longarc.android.healthhelper.ad.format.BannerAdController
import com.longarc.android.healthhelper.ad.format.InterstitialAdController
import com.longarc.android.healthhelper.ad.format.MrecAdController
import com.longarc.android.healthhelper.ad.format.NativeAdController
import com.longarc.android.healthhelper.ad.format.RewardedAdController
import com.longarc.android.healthhelper.util.AppLogger

@SuppressLint("StaticFieldLeak")
object AdManager {
    @Volatile
    private var initialized = false

    @Volatile
    private var appContext: Context? = null

    private var interstitial: InterstitialAdController? = null
    private var rewarded: RewardedAdController? = null
    private var appOpen: AppOpenAdController? = null
    private var interstitialCallback: InterstitialAdController.Callback? = null
    private var rewardedCallback: RewardedAdController.Callback? = null
    private val bannerMap = mutableMapOf<String, BannerAdController>()
    private val mrecMap = mutableMapOf<String, MrecAdController>()
    private val nativeMap = mutableMapOf<String, NativeAdController>()

    /**
     * MAX SDK 初始化入口：按官方初始化配置执行，并可选设置用户ID。
     */
    fun init(context: Context, userId: String? = null, onComplete: ((Boolean) -> Unit)? = null) {
        AppLogger.d("init called, hasUserId=${!userId.isNullOrBlank()}", TAG_AD)
        appContext = context.applicationContext
        if (initialized) {
            AppLogger.d("MAX init skipped: already initialized", TAG_AD)
            if (!userId.isNullOrBlank()) setUserId(userId)
            onComplete?.invoke(true)
            return
        }

        synchronized(this) {
            if (initialized) {
                AppLogger.d("MAX init skipped in synchronized: already initialized", TAG_AD)
                if (!userId.isNullOrBlank()) setUserId(userId)
                onComplete?.invoke(true)
                return
            }

            val safeContext = context.applicationContext
            val initConfig = AppLovinSdkInitializationConfiguration
                .builder(ApplovinConfig.SDK_KEY)
                .setMediationProvider(AppLovinMediationProvider.MAX)
                .build()
            AppLogger.i("MAX init start", TAG_AD)

            AppLovinSdk.getInstance(safeContext).initialize(initConfig) {
                AppLogger.i("MAX init completed", TAG_AD)
                if (!userId.isNullOrBlank()) setUserId(userId)
                initialized = true
                // MAX 初始化完成后自动预加载插屏和激励，保证后续可直接判定 ready 后展示。
                (context as? Activity)?.let { activity ->
                    AppLogger.d("MAX init complete, auto preload interstitial/rewarded", TAG_AD)
                    preloadInterstitial(activity, interstitialCallback)
                    preloadRewarded(activity, rewardedCallback)
                }
                onComplete?.invoke(true)
            }
        }
    }

    /**
     * 给 MAX 统一设置用户ID，建议与业务 userId 保持一致。
     */
    fun setUserId(userId: String) {
        if (userId.isBlank()) {
            AppLogger.w("setUserId skipped: blank userId", TAG_AD)
            return
        }
        val safeContext = appContext ?: run {
            AppLogger.w("setUserId skipped: appContext is null", TAG_AD)
            return
        }
        AppLogger.d("setUserId", TAG_AD)
        AppLovinSdk.getInstance(safeContext).settings.userIdentifier = userId
    }

    /**
     * 打开 MAX Mediation Debugger 调试页。
     * 返回 true 表示已发起展示，false 表示缺少可用 context。
     */
    fun showMediationDebugger(context: Context? = null): Boolean {
        val safeContext = context?.applicationContext ?: appContext ?: run {
            AppLogger.w("showMediationDebugger skipped: no context", TAG_AD)
            return false
        }
        appContext = safeContext
        AppLogger.d("showMediationDebugger", TAG_AD)
        AppLovinSdk.getInstance(safeContext).showMediationDebugger()
        return true
    }

    // --- 插屏（预加载模式，共用一个 UnitId） ---
    private fun getOrCreateInterstitial(
        activity: Activity,
        callback: InterstitialAdController.Callback? = null
    ): InterstitialAdController {
        AppLogger.d("getOrCreateInterstitial", TAG_AD)
        interstitialCallback = callback
        val old = interstitial
        if (old != null && old.isBoundTo(activity)) {
            AppLogger.d("reuse interstitial controller", TAG_AD)
            old.updateCallback(buildInterstitialInternalCallback(old))
            return old
        }
        AppLogger.d("create new interstitial controller", TAG_AD)
        old?.destroy()
        return InterstitialAdController(
            activity = activity,
            adUnitId = ApplovinConfig.INTERSTITIAL_AD_UNIT_ID,
            callback = null
        ).also { interstitial = it }
            .also { it.updateCallback(buildInterstitialInternalCallback(it)) }
    }

    fun preloadInterstitial(activity: Activity, callback: InterstitialAdController.Callback? = null) {
        AppLogger.d("preloadInterstitial", TAG_AD)
        getOrCreateInterstitial(activity, callback).load()
    }

    fun isInterstitialReady(): Boolean = interstitial?.isReady() == true

    fun showInterstitial(
        activity: Activity,
        placement: String? = null,
        callback: InterstitialAdController.Callback? = null
    ) {
        AppLogger.d("showInterstitial placement=${placement ?: "default"}", TAG_AD)
        getOrCreateInterstitial(activity, callback).show(activity, placement)
    }

    // --- 激励（预加载模式，共用一个 UnitId） ---
    private fun getOrCreateRewarded(
        activity: Activity,
        callback: RewardedAdController.Callback? = null
    ): RewardedAdController {
        AppLogger.d("getOrCreateRewarded", TAG_AD)
        rewardedCallback = callback
        val old = rewarded
        if (old != null && old.isBoundTo(activity)) {
            AppLogger.d("reuse rewarded controller", TAG_AD)
            old.updateCallback(buildRewardedInternalCallback(old))
            return old
        }
        AppLogger.d("create new rewarded controller", TAG_AD)
        old?.destroy()
        return RewardedAdController(
            activity = activity,
            adUnitId = ApplovinConfig.REWARDED_AD_UNIT_ID,
            callback = null
        ).also { rewarded = it }
            .also { it.updateCallback(buildRewardedInternalCallback(it)) }
    }

    fun preloadRewarded(activity: Activity, callback: RewardedAdController.Callback? = null) {
        AppLogger.d("preloadRewarded", TAG_AD)
        getOrCreateRewarded(activity, callback).load()
    }

    fun isRewardedReady(): Boolean = rewarded?.isReady() == true

    fun showRewarded(
        activity: Activity,
        placement: String? = null,
        callback: RewardedAdController.Callback? = null
    ) {
        AppLogger.d("showRewarded placement=${placement ?: "default"}", TAG_AD)
        getOrCreateRewarded(activity, callback).show(activity, placement)
    }

    // --- 开屏 ---
    fun appOpen(
        activity: Activity,
        callback: AppOpenAdController.Callback? = null
    ): AppOpenAdController {
        AppLogger.d("appOpen controller request", TAG_AD)
        val old = appOpen
        if (old != null) {
            AppLogger.d("reuse appOpen controller", TAG_AD)
            old.updateCallback(callback)
            return old
        }
        AppLogger.d("create new appOpen controller", TAG_AD)
        return AppOpenAdController(
            activity = activity,
            adUnitId = ApplovinConfig.APP_OPEN_AD_UNIT_ID,
            callback = callback
        ).also { appOpen = it }
    }

    // --- Banner ---
    fun banner(
        activity: Activity,
        container: ViewGroup,
        callback: BannerAdController.Callback? = null
    ): BannerAdController {
        AppLogger.d("banner controller request", TAG_AD)
        val adUnitId = ApplovinConfig.BANNER_AD_UNIT_ID
        bannerMap.remove(adUnitId)?.destroy()
        return BannerAdController(activity, adUnitId, container, callback).also {
            bannerMap[adUnitId] = it
        }
    }

    // --- MREC ---
    fun mrec(
        activity: Activity,
        container: ViewGroup,
        autoLoad: Boolean = true,
        callback: MrecAdController.Callback? = null
    ): MrecAdController {
        AppLogger.d("mrec controller request autoLoad=$autoLoad", TAG_AD)
        val adUnitId = ApplovinConfig.MREC_AD_UNIT_ID
        mrecMap.remove(adUnitId)?.destroy()
        return MrecAdController(activity, adUnitId, container, callback).also {
            mrecMap[adUnitId] = it
            if (autoLoad) it.load()
        }
    }

    /**
     * 释放某个 MREC Controller，并从缓存中移除。
     */
    fun releaseMrec(controller: MrecAdController?) {
        if (controller == null) {
            AppLogger.w("releaseMrec skipped: controller is null", TAG_AD)
            return
        }
        val target = mrecMap.entries.firstOrNull { it.value === controller } ?: return
        AppLogger.d("releaseMrec by controller", TAG_AD)
        target.value.destroy()
        mrecMap.remove(target.key)
    }

    /**
     * 释放统一 MREC 广告位对应的 Controller。
     */
    fun releaseMrec() {
        AppLogger.d("releaseMrec default", TAG_AD)
        mrecMap.remove(ApplovinConfig.MREC_AD_UNIT_ID)?.destroy()
    }

    // --- Native ---
    fun native(
        activity: Activity,
        container: ViewGroup,
        binder: MaxNativeAdViewBinder,
        autoLoad: Boolean = true,
        callback: NativeAdController.Callback? = null
    ): NativeAdController {
        AppLogger.d("native controller request autoLoad=$autoLoad", TAG_AD)
        val adUnitId = ApplovinConfig.NATIVE_AD_UNIT_ID
        nativeMap.remove(adUnitId)?.destroy()
        return NativeAdController(activity, adUnitId, container, binder, callback).also {
            nativeMap[adUnitId] = it
            if (autoLoad) it.load()
        }
    }

    /**
     * 释放某个 Native Controller，并从缓存中移除。
     */
    fun releaseNative(controller: NativeAdController?) {
        if (controller == null) {
            AppLogger.w("releaseNative skipped: controller is null", TAG_AD)
            return
        }
        val target = nativeMap.entries.firstOrNull { it.value === controller } ?: return
        AppLogger.d("releaseNative by controller", TAG_AD)
        target.value.destroy()
        nativeMap.remove(target.key)
    }

    /**
     * 释放统一 Native 广告位对应的 Controller。
     */
    fun releaseNative() {
        AppLogger.d("releaseNative default", TAG_AD)
        nativeMap.remove(ApplovinConfig.NATIVE_AD_UNIT_ID)?.destroy()
    }

    /**
     * 清理全部广告实例，建议在应用退出或调试重置时调用。
     */
    fun destroyAll() {
        AppLogger.i("destroyAll ads", TAG_AD)
        interstitial?.destroy()
        rewarded?.destroy()
        appOpen?.destroy()
        bannerMap.values.forEach { it.destroy() }
        mrecMap.values.forEach { it.destroy() }
        nativeMap.values.forEach { it.destroy() }

        interstitial = null
        rewarded = null
        appOpen = null
        interstitialCallback = null
        rewardedCallback = null
        bannerMap.clear()
        mrecMap.clear()
        nativeMap.clear()
    }

    private fun buildInterstitialInternalCallback(
        controller: InterstitialAdController
    ): InterstitialAdController.Callback {
        return object : InterstitialAdController.Callback {
            override fun onAdReady(ad: com.applovin.mediation.MaxAd) {
                AppLogger.d("interstitial callback onAdReady", TAG_AD)
                interstitialCallback?.onAdReady(ad)
            }

            override fun onAdHidden(ad: com.applovin.mediation.MaxAd) {
                AppLogger.d("interstitial callback onAdHidden -> preload", TAG_AD)
                interstitialCallback?.onAdHidden(ad)
                // 关闭后自动加载下一条，保证下一次有机会秒开。
                controller.load()
            }

            override fun onAdFailed(adUnitId: String, error: com.applovin.mediation.MaxError) {
                AppLogger.w("interstitial callback onAdFailed: $error", TAG_AD)
                interstitialCallback?.onAdFailed(adUnitId, error)
            }

            override fun onAdDisplayFailed(
                ad: com.applovin.mediation.MaxAd,
                error: com.applovin.mediation.MaxError
            ) {
                AppLogger.w("interstitial callback onAdDisplayFailed: $error -> preload", TAG_AD)
                interstitialCallback?.onAdDisplayFailed(ad, error)
                // 展示失败时也重新预加载，避免后续断档。
                controller.load()
            }
        }
    }

    private fun buildRewardedInternalCallback(
        controller: RewardedAdController
    ): RewardedAdController.Callback {
        return object : RewardedAdController.Callback {
            override fun onAdReady(ad: com.applovin.mediation.MaxAd) {
                AppLogger.d("rewarded callback onAdReady", TAG_AD)
                rewardedCallback?.onAdReady(ad)
            }

            override fun onAdHidden(ad: com.applovin.mediation.MaxAd) {
                AppLogger.d("rewarded callback onAdHidden -> preload", TAG_AD)
                rewardedCallback?.onAdHidden(ad)
                // 关闭后自动加载下一条，保证激励流程可连续触发。
                controller.load()
            }

            override fun onAdFailed(adUnitId: String, error: com.applovin.mediation.MaxError) {
                AppLogger.w("rewarded callback onAdFailed: $error", TAG_AD)
                rewardedCallback?.onAdFailed(adUnitId, error)
            }

            override fun onAdDisplayFailed(
                ad: com.applovin.mediation.MaxAd,
                error: com.applovin.mediation.MaxError
            ) {
                AppLogger.w("rewarded callback onAdDisplayFailed: $error -> preload", TAG_AD)
                rewardedCallback?.onAdDisplayFailed(ad, error)
                controller.load()
            }

            override fun onUserRewarded(
                ad: com.applovin.mediation.MaxAd,
                reward: com.applovin.mediation.MaxReward
            ) {
                AppLogger.d("rewarded callback onUserRewarded", TAG_AD)
                rewardedCallback?.onUserRewarded(ad, reward)
            }
        }
    }
}
