package com.wilddream.wordwhisper.app.ui.launch

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.wilddream.wordwhisper.app.MainActivity
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.ad.AdManager
import com.wilddream.wordwhisper.app.ad.format.AppOpenAdController
import com.wilddream.wordwhisper.app.util.FcmManager
import com.wilddream.wordwhisper.app.util.FirebaseManager
import com.wilddream.wordwhisper.app.util.LocaleManager
import com.wilddream.wordwhisper.app.util.UserManager

// 页面：启动加载页
class LaunchLoadingActivity : AppCompatActivity() {
    companion object {
        private const val TOTAL_PROGRESS_MS = 10_000L
        private const val EARLY_COMPLETE_MS = 8_000L
        private const val FAST_FINISH_MS = 2_000L
    }

    private lateinit var progressBar: ProgressBar

    private var initDone = false
    private var appOpenLoadDone = false
    private var appOpenReady = false
    private var navigated = false
    private var appOpenController: AppOpenAdController? = null

    private var launchStartAtMs: Long = 0L
    private var displayedProgress = 0f
    private var completedAtMs: Long? = null
    private var completedAtProgress = 0f
    private var pendingContinue = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private val progressTick = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed || navigated) return

            val now = SystemClock.elapsedRealtime()
            val desired = calculateDesiredProgress(now)
            if (desired > displayedProgress) {
                displayedProgress = desired
                progressBar.progress = displayedProgress.toInt()
            }

            if (pendingContinue && displayedProgress >= 100f) {
                continueAfterProgressDone()
                return
            }
            mainHandler.postDelayed(this, 16L)
        }
    }

    private val appOpenLoadTimeout = Runnable {
        if (appOpenLoadDone) return@Runnable
        appOpenLoadDone = true
        tryShowOrEnterMain()
    }

    // 业务逻辑：全局兜底，启动 10 秒内必须收口，避免初始化回调异常导致卡在启动页。
    private val launchDeadlineTimeout = Runnable {
        if (navigated) return@Runnable
        if (!initDone) initDone = true
        if (!appOpenLoadDone) appOpenLoadDone = true
        tryShowOrEnterMain()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        LocaleManager.applySavedLocale(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_launch_loading)

        progressBar = findViewById(R.id.progress_launch)
        launchStartAtMs = SystemClock.elapsedRealtime()

        mainHandler.postDelayed(launchDeadlineTimeout, TOTAL_PROGRESS_MS)
        mainHandler.post(progressTick)
        startInitFlow()
    }

    private fun startInitFlow() {
        val userId = UserManager.userId(this)

        FirebaseManager.init(this)
        // 启动阶段初始化 FCM：确保 token 及时生成并缓存。
        FcmManager.init(this)

        AdManager.init(this, userId) {
            runOnUiThread {
                initDone = true
                preloadAppOpen()
            }
        }
    }

    private fun preloadAppOpen() {
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (isDebuggable) {
            // 业务逻辑：Debug 包跳过开屏广告，避免开发调试时被广告流程打断。
            appOpenReady = false
            appOpenLoadDone = true
            tryShowOrEnterMain()
            return
        }

        appOpenController = AdManager.appOpen(this, object : AppOpenAdController.Callback {
            override fun onAdReady(ad: com.applovin.mediation.MaxAd) {
                appOpenReady = true
                appOpenLoadDone = true
                tryShowOrEnterMain()
            }

            override fun onAdFailed(adUnitId: String, error: com.applovin.mediation.MaxError) {
                appOpenReady = false
                appOpenLoadDone = true
                tryShowOrEnterMain()
            }

            override fun onAdHidden(ad: com.applovin.mediation.MaxAd) {
                enterMain()
            }

            override fun onAdDisplayFailed(
                ad: com.applovin.mediation.MaxAd,
                error: com.applovin.mediation.MaxError
            ) {
                enterMain()
            }
        })
        appOpenController?.load()
        val elapsed = SystemClock.elapsedRealtime() - launchStartAtMs
        val remainToDeadline = (TOTAL_PROGRESS_MS - elapsed).coerceAtLeast(0L)
        mainHandler.postDelayed(appOpenLoadTimeout, remainToDeadline)
    }

    private fun tryShowOrEnterMain() {
        if (!initDone || !appOpenLoadDone || navigated) return
        mainHandler.removeCallbacks(appOpenLoadTimeout)
        if (completedAtMs == null) {
            completedAtMs = SystemClock.elapsedRealtime()
            completedAtProgress = displayedProgress
        }
        pendingContinue = true
    }

    private fun continueAfterProgressDone() {
        pendingContinue = false
        if (appOpenReady) {
            val shown = appOpenController?.show("launch_loading") ?: false
            if (!shown) enterMain()
            return
        }
        enterMain()
    }

    private fun enterMain() {
        if (navigated || isFinishing || isDestroyed) return
        navigated = true
        mainHandler.removeCallbacks(appOpenLoadTimeout)
        mainHandler.removeCallbacks(launchDeadlineTimeout)
        mainHandler.removeCallbacks(progressTick)
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    // 业务逻辑：基线进度 10 秒线性到 100；若 8 秒前已完成，则从完成时刻起 2 秒内补到 100。
    private fun calculateDesiredProgress(nowMs: Long): Float {
        val elapsed = nowMs - launchStartAtMs
        val baseProgress = ((elapsed.coerceAtMost(TOTAL_PROGRESS_MS) / TOTAL_PROGRESS_MS.toFloat()) * 100f)
            .coerceIn(0f, 100f)
        val finishAt = completedAtMs ?: return baseProgress
        val finishElapsed = finishAt - launchStartAtMs
        if (finishElapsed >= EARLY_COMPLETE_MS) return baseProgress

        val boostFraction = ((nowMs - finishAt).coerceAtMost(FAST_FINISH_MS) / FAST_FINISH_MS.toFloat())
            .coerceIn(0f, 1f)
        val boostedProgress = completedAtProgress + (100f - completedAtProgress) * boostFraction
        return maxOf(baseProgress, boostedProgress).coerceAtMost(100f)
    }

    override fun onDestroy() {
        super.onDestroy()
        mainHandler.removeCallbacks(appOpenLoadTimeout)
        mainHandler.removeCallbacks(launchDeadlineTimeout)
        mainHandler.removeCallbacks(progressTick)
    }
}
