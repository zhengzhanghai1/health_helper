package com.longarc.android.healthhelper.ui.launch

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.longarc.android.healthhelper.MainActivity
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.ad.AdManager
import com.longarc.android.healthhelper.ad.format.AppOpenAdController
import com.longarc.android.healthhelper.util.FirebaseManager
import com.longarc.android.healthhelper.util.LocaleManager
import com.longarc.android.healthhelper.util.UserManager

// 页面：启动加载页
class LaunchLoadingActivity : AppCompatActivity() {
    private lateinit var progressBar: ProgressBar
    private lateinit var tvStatus: TextView
    private lateinit var tvProgress: TextView

    private var initDone = false
    private var appOpenLoadDone = false
    private var appOpenReady = false
    private var navigated = false
    private var appOpenController: AppOpenAdController? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val appOpenLoadTimeout = Runnable {
        if (appOpenLoadDone) return@Runnable
        appOpenLoadDone = true
        updateProgress(90, getString(R.string.loading_wait_ad))
        tryShowOrEnterMain()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        LocaleManager.applySavedLocale(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_launch_loading)

        progressBar = findViewById(R.id.progress_launch)
        tvStatus = findViewById(R.id.tv_launch_status)
        tvProgress = findViewById(R.id.tv_launch_progress)

        startInitFlow()
    }

    private fun startInitFlow() {
        updateProgress(10, getString(R.string.loading_initializing))

        updateProgress(25, getString(R.string.loading_prepare_user))
        val userId = UserManager.userId(this)

        updateProgress(40, getString(R.string.loading_init_firebase))
        FirebaseManager.init(this)

        updateProgress(55, getString(R.string.loading_init_ad))
        AdManager.init(this, userId) {
            runOnUiThread {
                initDone = true
                preloadAppOpen()
            }
        }
    }

    private fun preloadAppOpen() {
        updateProgress(70, getString(R.string.loading_load_app_open))
        appOpenController = AdManager.appOpen(this, object : AppOpenAdController.Callback {
            override fun onAdReady(ad: com.applovin.mediation.MaxAd) {
                appOpenReady = true
                appOpenLoadDone = true
                updateProgress(90, getString(R.string.loading_wait_ad))
                tryShowOrEnterMain()
            }

            override fun onAdFailed(adUnitId: String, error: com.applovin.mediation.MaxError) {
                appOpenReady = false
                appOpenLoadDone = true
                updateProgress(90, getString(R.string.loading_wait_ad))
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
        mainHandler.postDelayed(appOpenLoadTimeout, 8000)
    }

    private fun tryShowOrEnterMain() {
        if (!initDone || !appOpenLoadDone || navigated) return
        mainHandler.removeCallbacks(appOpenLoadTimeout)
        updateProgress(100, getString(R.string.loading_entering))
        if (appOpenReady) {
            val shown = appOpenController?.show("launch_loading") ?: false
            if (!shown) enterMain()
        } else {
            enterMain()
        }
    }

    private fun enterMain() {
        if (navigated || isFinishing || isDestroyed) return
        navigated = true
        mainHandler.removeCallbacks(appOpenLoadTimeout)
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun updateProgress(progress: Int, status: String) {
        progressBar.progress = progress
        tvStatus.text = status
        tvProgress.text = "$progress%"
    }

    override fun onDestroy() {
        super.onDestroy()
        mainHandler.removeCallbacks(appOpenLoadTimeout)
    }
}
