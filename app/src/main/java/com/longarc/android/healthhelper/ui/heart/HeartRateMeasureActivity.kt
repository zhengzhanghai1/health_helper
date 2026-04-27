package com.wilddream.wordwhisper.app.ui.heart

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.data.HealthRepository
import com.wilddream.wordwhisper.app.ui.common.RingProgressView
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.math.roundToInt
import kotlin.math.max

// 页面：心率测量页
class HeartRateMeasureActivity : AppCompatActivity() {
    private enum class PulseType {
        GREEN, RED
    }

    private data class FrameStats(
        val red: Float,
        val green: Float,
        val blue: Float,
        val luminanceVariance: Float
    ) {

        // 业务逻辑：用红通道相对强度作为简化脉搏波形信号。
        val pulseSignal: Float
            get() = red - (green + blue) * 0.5f
    }

    private lateinit var tvValue: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvHint: TextView
    private lateinit var tvProgress: TextView
    private lateinit var progressBar: RingProgressView
    private lateinit var cameraTexture: TextureView

    private var detecting = false
    private var completed = false
    private var currentBpm = 0
    private var liveBpm = 0

    private var cameraId: String? = null
    private var cameraDevice: CameraDevice? = null
    private var cameraSession: CameraCaptureSession? = null
    private var previewRequestBuilder: CaptureRequest.Builder? = null
    private var cameraThread: HandlerThread? = null
    private var cameraHandler: Handler? = null
    private var torchEnabled = false

    private var fingerStableStartMillis = 0L
    private var measuringStartMillis = 0L
    private var bpmStartMillis = 0L
    private val fingerStableRequiredMs = 1200L
    private val measuringMs = 12000L
    private val maxMeasuringMs = 22000L
    private var fingerConfidence = 0

    private val signalTimestamps = ArrayDeque<Long>()
    private val signalValues = ArrayDeque<Float>()
    private val bpmCandidates = ArrayDeque<Int>()
    private val stableBpmTimeline = ArrayDeque<Pair<Long, Int>>()
    private var highBpmStreak = 0

    // 业务逻辑：参照 MainActivity.java 的节拍检测状态机（滚动均值 + 颜色状态切换）。
    private var pulseType = PulseType.GREEN
    private var pulseAverageIndex = 0
    private val pulseAverageArray = IntArray(4)
    private var pulseBeats = 0.0
    private var pulseBeatsIndex = 0
    private val pulseBeatsArray = IntArray(3)
    private var pulseWindowStartMs = 0L

    private val uiHandler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            if (!detecting || completed) return

            if (!torchEnabled) {
                tvHint.text = getString(R.string.hr_waiting_camera)
                tvStatus.text = getString(R.string.hr_waiting_camera)
                progressBar.setProgress(0)
                tvProgress.text = "0%"
                uiHandler.postDelayed(this, 120)
                return
            }

            val now = System.currentTimeMillis()
            val stats = sampleFrameStats()
            if (stats == null) {
                tvHint.text = getString(R.string.hr_waiting_camera)
                tvStatus.text = getString(R.string.hr_waiting_finger)
                progressBar.setProgress(0)
                tvProgress.text = "0%"
                uiHandler.postDelayed(this, 120)
                return
            }

            val fingerLikely = isFingerLikely(stats)
            fingerConfidence = if (fingerLikely) {
                (fingerConfidence + 2).coerceAtMost(10)
            } else {
                (fingerConfidence - 1).coerceAtLeast(0)
            }

            if (fingerConfidence < 1) {
                // 业务逻辑：未检测到手指时，重置本轮采样，防止噪声干扰结果。
                fingerStableStartMillis = 0L
                measuringStartMillis = 0L
                signalTimestamps.clear()
                signalValues.clear()
                bpmCandidates.clear()
                stableBpmTimeline.clear()
                highBpmStreak = 0
                resetPulseDetector()
                currentBpm = 0
                liveBpm = 0
                bpmStartMillis = 0L
                tvValue.text = "0 ${getString(R.string.bpm)}"
                tvHint.text = getString(R.string.hr_no_finger)
                tvStatus.text = getString(R.string.hr_waiting_finger)
                progressBar.setProgress(0)
                tvProgress.text = "0%"
                uiHandler.postDelayed(this, 120)
                return
            }

            if (fingerStableStartMillis == 0L) fingerStableStartMillis = now
            val stableElapsed = now - fingerStableStartMillis
            if (stableElapsed < fingerStableRequiredMs) {
                // 业务逻辑：手指贴合初期先做稳定，减少手抖导致的误判。
                tvHint.text = getString(R.string.hr_finger_detected)
                tvStatus.text = getString(R.string.hr_collecting_signal)
                progressBar.setProgress(0)
                tvProgress.text = "0%"
                uiHandler.postDelayed(this, 120)
                return
            }

            if (measuringStartMillis == 0L) measuringStartMillis = now

            tvHint.text = getString(R.string.hr_finger_detected)
            tvStatus.text = getString(R.string.hr_measuring)

            addSignalSample(now, stats.pulseSignal)
            val rawRealtimeBpm = updateBpmFromReference(stats.red.roundToInt(), now)
            rawRealtimeBpm?.let { rawBpm ->
                // 业务逻辑：实时显示当前算法值，不等待稳定输出。
                liveBpm = rawBpm
                tvValue.text = "$rawBpm ${getString(R.string.bpm)}"
                if (bpmStartMillis == 0L) bpmStartMillis = now
                applyStableBpm(rawBpm)?.let { stableBpm ->
                    currentBpm = stableBpm
                    stableBpmTimeline.addLast(now to stableBpm)
                    while (stableBpmTimeline.isNotEmpty() && now - stableBpmTimeline.first().first > 10_000L) {
                        stableBpmTimeline.removeFirst()
                    }
                }
            }

            val measuringElapsed = now - measuringStartMillis
            val progressElapsed = if (bpmStartMillis > 0L) now - bpmStartMillis else 0L
            val progress = ((progressElapsed.toFloat() / measuringMs) * 100f)
                .toInt()
                .coerceIn(0, 100)
            progressBar.setProgress(progress)
            tvProgress.text = "$progress%"

            if (progress >= 100) {
                if (currentBpm !in 40..190) {
                    // 业务逻辑：若稳定值尚未形成，回退使用实时值完成本次测量。
                    currentBpm = liveBpm.takeIf { it in 40..190 } ?: currentBpm
                }
                onMeasurementDone()
                return
            }

            if (measuringElapsed >= maxMeasuringMs && currentBpm !in 40..190) {
                // 业务逻辑：长时间无有效脉搏信号时，明确提示并重开一轮采样。
                tvHint.text = getString(R.string.hr_no_stable_signal)
                tvStatus.text = getString(R.string.hr_waiting_finger)
                measuringStartMillis = 0L
                fingerStableStartMillis = 0L
                bpmStartMillis = 0L
                signalTimestamps.clear()
                signalValues.clear()
                bpmCandidates.clear()
                stableBpmTimeline.clear()
                highBpmStreak = 0
                resetPulseDetector()
            }

            uiHandler.postDelayed(this, 120)
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startDetectionFlow()
        } else {
            tvHint.text = getString(R.string.camera_permission_needed)
            Toast.makeText(this, R.string.camera_permission_needed, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_heart_rate_measure)
        com.wilddream.wordwhisper.app.util.SystemBarInsets.applyEdgeToEdge(this)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.heart_rate)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        tvValue = findViewById(R.id.tv_hr_value)
        tvStatus = findViewById(R.id.tv_hr_status)
        tvHint = findViewById(R.id.tv_hr_hint)
        tvProgress = findViewById(R.id.tv_hr_progress_text)
        progressBar = findViewById(R.id.progress_hr)
        cameraTexture = findViewById(R.id.texture_hr_camera)

        cameraTexture.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                if (detecting && !completed) openCameraAndFlash()
            }

            override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit

            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean = true

            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startDetectionFlow()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onPause() {
        super.onPause()
        stopDetectionFlow()
    }

    private fun startDetectionFlow() {
        if (detecting || completed) return
        detecting = true
        fingerStableStartMillis = 0L
        measuringStartMillis = 0L
        bpmStartMillis = 0L
        currentBpm = 0
        liveBpm = 0
        fingerConfidence = 0
        signalTimestamps.clear()
        signalValues.clear()
        bpmCandidates.clear()
        stableBpmTimeline.clear()
        highBpmStreak = 0
        resetPulseDetector()
        tvValue.text = "0 ${getString(R.string.bpm)}"
        tvStatus.text = getString(R.string.hr_waiting_camera)
        tvHint.text = getString(R.string.hr_no_finger)
        progressBar.setProgress(0)
        tvProgress.text = "0%"

        // 启动摄像头与闪光灯，随后按固定频率刷新测量 UI。
        openCameraAndFlash()
        uiHandler.post(ticker)
    }

    private fun stopDetectionFlow() {
        detecting = false
        uiHandler.removeCallbacks(ticker)
        try {
            previewRequestBuilder?.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF)
            val request = previewRequestBuilder?.build()
            if (request != null) {
                cameraSession?.setRepeatingRequest(request, null, cameraHandler)
            }
        } catch (_: Exception) {
        }
        enableTorch(false)
        closeCamera()
        signalTimestamps.clear()
        signalValues.clear()
        bpmCandidates.clear()
        stableBpmTimeline.clear()
        highBpmStreak = 0
        resetPulseDetector()
        liveBpm = 0
        bpmStartMillis = 0L
        fingerConfidence = 0
    }

    private fun onMeasurementDone() {
        if (completed) return
        completed = true
        detecting = false
        uiHandler.removeCallbacks(ticker)
        enableTorch(false)
        closeCamera()

        val measuredAt = System.currentTimeMillis()
        val stressLevel = evaluateStressLevel(currentBpm)
        // 完成后立即落库，历史页和报告页可直接复用同一条数据。
        HealthRepository.get(this).db.addHeartRate(currentBpm, measuredAt)

        startActivity(
            Intent(this, HeartRateReportActivity::class.java)
                .putExtra(HeartRateReportActivity.EXTRA_BPM, currentBpm)
                .putExtra(HeartRateReportActivity.EXTRA_TIME, measuredAt)
                .putExtra(HeartRateReportActivity.EXTRA_STRESS_LEVEL, stressLevel)
        )
        finish()
    }

    private fun openCameraAndFlash() {
        val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        if (cameraId == null) {
            // 优先选择可开闪光灯的后置相机，提高可测性。
            cameraId = manager.cameraIdList.firstOrNull { id ->
                val c = manager.getCameraCharacteristics(id)
                val flash = c.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val back = c.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING) ==
                    android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK
                flash && back
            }
        }

        if (cameraId == null) {
            showTorchUnsupported()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return
        if (!cameraTexture.isAvailable) return

        if (cameraThread == null) {
            cameraThread = HandlerThread("hr-camera").also { it.start() }
            cameraHandler = Handler(cameraThread!!.looper)
        }

        if (cameraDevice != null) {
            startPreviewSession()
            enableTorch(true)
            return
        }

        try {
            manager.openCamera(cameraId!!, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    startPreviewSession()
                    enableTorch(true)
                }

                override fun onDisconnected(camera: CameraDevice) {
                    cameraSession?.close()
                    cameraSession = null
                    camera.close()
                    if (cameraDevice == camera) cameraDevice = null
                    torchEnabled = false
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    cameraSession?.close()
                    cameraSession = null
                    camera.close()
                    if (cameraDevice == camera) cameraDevice = null
                    torchEnabled = false
                }
            }, cameraHandler)
        } catch (_: Exception) {
            showTorchUnsupported()
        }
    }

    private fun closeCamera() {
        try {
            cameraSession?.close()
            cameraSession = null
            cameraDevice?.close()
            cameraDevice = null
            cameraThread?.quitSafely()
            cameraThread = null
            cameraHandler = null
            torchEnabled = false
        } catch (_: Exception) {
        }
    }

    private fun enableTorch(enabled: Boolean): Boolean {
        try {
            val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = cameraId ?: return false
            manager.setTorchMode(id, enabled)
            return true
        } catch (_: Exception) {
            return false
        }
    }

    private fun startPreviewSession() {
        val device = cameraDevice ?: return
        val texture = cameraTexture.surfaceTexture ?: return
        val handler = cameraHandler ?: return
        if (cameraTexture.width <= 0 || cameraTexture.height <= 0) return

        texture.setDefaultBufferSize(cameraTexture.width, cameraTexture.height)
        val surface = Surface(texture)
        try {
            previewRequestBuilder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(surface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO)
                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                // 业务逻辑：在会话请求中显式开启常亮闪光，兼容部分机型 setTorchMode 无效的问题。
                set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH)
            }
            device.createCaptureSession(
                listOf(surface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        cameraSession = session
                        try {
                            session.setRepeatingRequest(previewRequestBuilder!!.build(), null, handler)
                            // 业务逻辑：会话可稳定输出画面即视为可检测；torchMode 失败不再阻断流程。
                            torchEnabled = true
                            enableTorch(true)
                        } catch (_: Exception) {
                            showTorchUnsupported()
                        }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        cameraSession = null
                        showTorchUnsupported()
                    }
                },
                handler
            )
        } catch (_: Exception) {
            showTorchUnsupported()
        }
    }

    private fun showTorchUnsupported() {
        runOnUiThread {
            torchEnabled = false
            tvHint.text = getString(R.string.hr_flash_required)
            tvStatus.text = getString(R.string.hr_waiting_camera)
            progressBar.setProgress(0)
            tvProgress.text = "0%"
        }
    }

    private fun sampleFrameStats(): FrameStats? {
        if (!cameraTexture.isAvailable || cameraTexture.width <= 0 || cameraTexture.height <= 0) return null
        val bitmap = try {
            cameraTexture.getBitmap(72, 72)
        } catch (_: Exception) {
            null
        } ?: return null


        return bitmap.usePixels { pixels ->
            val bw = bitmap.width
            val bh = bitmap.height
            val centerW = (bw * 0.26f).toInt().coerceAtLeast(10)
            val centerH = (bh * 0.26f).toInt().coerceAtLeast(10)
            val left = (bw - centerW) / 2
            val top = (bh - centerH) / 2
            val right = left + centerW
            val bottom = top + centerH

            var r = 0L
            var g = 0L
            var b = 0L
            var lumaSum = 0.0
            var count = 0
            for (y in top until bottom) {
                val rowStart = y * bw
                for (x in left until right) {
                    val pixel = pixels[rowStart + x]
                    val pr = (pixel shr 16) and 0xFF
                    val pg = (pixel shr 8) and 0xFF
                    val pb = pixel and 0xFF
                    r += pr
                    g += pg
                    b += pb
                    lumaSum += (pr * 0.299 + pg * 0.587 + pb * 0.114)
                    count++
                }
            }
            if (count <= 0) return@usePixels null
            val safeCount = count.coerceAtLeast(1)
            val lumaMean = lumaSum / safeCount
            var lumaVarianceSum = 0.0
            for (y in top until bottom) {
                val rowStart = y * bw
                for (x in left until right) {
                    val pixel = pixels[rowStart + x]
                    val pr = (pixel shr 16) and 0xFF
                    val pg = (pixel shr 8) and 0xFF
                    val pb = pixel and 0xFF
                    val luma = (pr * 0.299 + pg * 0.587 + pb * 0.114)
                    val d = luma - lumaMean
                    lumaVarianceSum += d * d
                }
            }
            FrameStats(
                red = r.toFloat() / safeCount,
                green = g.toFloat() / safeCount,
                blue = b.toFloat() / safeCount,
                luminanceVariance = (lumaVarianceSum / safeCount).toFloat()
            )
        }
    }

    private fun isFingerLikely(stats: FrameStats): Boolean {
        // 业务逻辑：手指覆盖时通常“红色偏高 + 画面更均匀”，用组合条件提升机型适配性。
        val avg = (stats.red + stats.green + stats.blue) / 3f
        val redDominance = stats.red - (stats.green + stats.blue) * 0.5f
        val redRatio = stats.red / ((stats.green + stats.blue) * 0.5f + 1f)
        val smoothScene = stats.luminanceVariance < 2200f

        val strong = stats.red > 55f && redRatio > 1.05f && redDominance > 4f
        val lowLight = avg > 18f && redRatio > 1.10f && redDominance > 2f
        val smoothRed = smoothScene && stats.red > 40f && redRatio > 1.03f
        // 业务逻辑：部分机型手指覆盖后不一定明显偏红，因此增加“低纹理覆盖”兜底判定。
        val stronglySaturatedRed = stats.red > 170f && stats.red > stats.green + 5f && stats.red > stats.blue + 5f
        val nearObjectCovered = stats.luminanceVariance < 900f && avg in 12f..220f
        val balancedWarmScene = nearObjectCovered && (redRatio > 0.92f || redDominance > -3f)
        return strong || lowLight || smoothRed || stronglySaturatedRed || balancedWarmScene
    }

    private inline fun <T> Bitmap.usePixels(block: (IntArray) -> T): T {
        val pixels = IntArray(width * height)
        getPixels(pixels, 0, width, 0, 0, width, height)
        return try {
            block(pixels)
        } finally {
            recycle()
        }
    }

    private fun addSignalSample(timestampMs: Long, value: Float) {
        signalTimestamps.addLast(timestampMs)
        signalValues.addLast(value)
        while (signalTimestamps.isNotEmpty() && timestampMs - signalTimestamps.first() > 12_000L) {
            signalTimestamps.removeFirst()
            signalValues.removeFirst()
        }
    }

    private fun resetPulseDetector() {
        pulseType = PulseType.GREEN
        pulseAverageArray.fill(0)
        pulseAverageIndex = 0
        pulseBeats = 0.0
        pulseBeatsArray.fill(0)
        pulseBeatsIndex = 0
        pulseWindowStartMs = 0L
    }

    private fun updateBpmFromReference(redAvg: Int, nowMs: Long): Int? {
        if (redAvg <= 0 || redAvg >= 255) return null
        if (pulseWindowStartMs == 0L) pulseWindowStartMs = nowMs

        var avgSum = 0
        var avgCnt = 0
        for (v in pulseAverageArray) {
            if (v > 0) {
                avgSum += v
                avgCnt++
            }
        }
        val rollingAverage = if (avgCnt > 0) (avgSum / avgCnt) else redAvg

        var newType = pulseType
        if (redAvg < rollingAverage) {
            newType = PulseType.RED
            if (newType != pulseType) {
                pulseBeats++
            }
        } else if (redAvg > rollingAverage) {
            newType = PulseType.GREEN
        }

        pulseAverageArray[pulseAverageIndex] = redAvg
        pulseAverageIndex = (pulseAverageIndex + 1) % pulseAverageArray.size
        if (newType != pulseType) {
            pulseType = newType
        }

        val totalSec = (nowMs - pulseWindowStartMs) / 1000.0
        if (totalSec < 2.0) return null

        val dpm = ((pulseBeats / totalSec) * 60.0).roundToInt()
        pulseWindowStartMs = nowMs
        pulseBeats = 0.0

        // 业务逻辑：与参考实现一致，过滤明显无效区间与过暗场景。
        if (dpm !in 30..180 || redAvg < 40) return null

        pulseBeatsArray[pulseBeatsIndex] = dpm
        pulseBeatsIndex = (pulseBeatsIndex + 1) % pulseBeatsArray.size

        var beatSum = 0
        var beatCnt = 0
        for (v in pulseBeatsArray) {
            if (v > 0) {
                beatSum += v
                beatCnt++
            }
        }
        if (beatCnt == 0) return null
        return beatSum / beatCnt
    }

    private fun applyStableBpm(rawBpm: Int): Int? {
        if (rawBpm !in 40..190) return null

        // 业务逻辑：高心率值需要连续确认，避免被倍频误判瞬间拉到 150+。
        if (rawBpm > 120) {
            highBpmStreak += 1
            val baseline = if (stableBpmTimeline.isEmpty()) null else stableBpmTimeline.map { it.second }.average()
            if (currentBpm == 0 && highBpmStreak < 6) return null
            if (currentBpm in 40..110 && highBpmStreak < 4) return null
            if (baseline != null && baseline < 100.0 && rawBpm > baseline + 28.0 && highBpmStreak < 8) return null
        } else {
            highBpmStreak = 0
        }

        // 业务逻辑：单次突变过大通常是噪声，先丢弃离群点。
        if (currentBpm in 40..190 && abs(rawBpm - currentBpm) > 35) return null

        bpmCandidates.addLast(rawBpm)
        while (bpmCandidates.size > 7) bpmCandidates.removeFirst()

        val sorted = bpmCandidates.sorted()
        val median = sorted[sorted.size / 2]
        val smoothed = ((median + sorted.average()) / 2f).roundToInt()
        if (currentBpm !in 40..190) return smoothed

        // 业务逻辑：限制每次刷新最大变化，避免 150/70 这种来回跳。
        val delta = smoothed - currentBpm
        if (abs(delta) <= 3) return smoothed
        return currentBpm + delta.coerceIn(-3, 3)
    }

    private fun estimateBpm(): Int? {
        if (signalValues.size < 24) return null
        val ts = signalTimestamps.toList()
        val raw = signalValues.toList()
        if (ts.size < 24 || raw.size != ts.size) return null

        val smoothed = FloatArray(raw.size)
        for (i in raw.indices) {
            val p0 = raw[(i - 1).coerceAtLeast(0)]
            val p1 = raw[i]
            val p2 = raw[(i + 1).coerceAtMost(raw.lastIndex)]
            smoothed[i] = (p0 + p1 + p2) / 3f
        }

        val mean = smoothed.average().toFloat()
        var variance = 0f
        for (v in smoothed) {
            val d = v - mean
            variance += d * d
        }
        val std = sqrt(variance / smoothed.size.coerceAtLeast(1))
        if (std < 0.08f) return null

        val threshold = mean + std * 0.35f
        val minPeakGapMs = 320L

        var lastPeakTs = Long.MIN_VALUE
        var peakCount = 0
        for (i in 1 until smoothed.lastIndex) {
            val v = smoothed[i]
            if (v < threshold) continue
            if (v <= smoothed[i - 1] || v < smoothed[i + 1]) continue
            val t = ts[i]
            if (t - lastPeakTs < minPeakGapMs) continue
            lastPeakTs = t
            peakCount++
        }
        if (peakCount < 2) return null

        val durationSec = (ts.last() - ts.first()) / 1000f
        if (durationSec < 5f) return null

        val bpm = ((peakCount * 60f) / durationSec).roundToInt()
        return bpm.takeIf { it in 40..190 }
    }

    private fun estimateBpmRelaxed(): Int? {
        if (signalValues.size < 16) return null
        val ts = signalTimestamps.toList()
        val raw = signalValues.toList()
        if (ts.size < 16 || raw.size != ts.size) return null

        val mean = raw.average().toFloat()
        var variance = 0f
        for (v in raw) {
            val d = v - mean
            variance += d * d
        }
        val std = sqrt(variance / raw.size.coerceAtLeast(1))
        if (std < 0.03f) return null

        val threshold = mean + std * 0.15f
        val minPeakGapMs = 260L
        var lastPeakTs = Long.MIN_VALUE
        var peakCount = 0
        for (i in 1 until raw.lastIndex) {
            val v = raw[i]
            if (v < threshold) continue
            if (v <= raw[i - 1] || v < raw[i + 1]) continue
            val t = ts[i]
            if (t - lastPeakTs < minPeakGapMs) continue
            lastPeakTs = t
            peakCount++
        }
        if (peakCount < 2) return null

        val durationSec = (ts.last() - ts.first()) / 1000f
        if (durationSec < 4f) return null
        val bpm = ((peakCount * 60f) / durationSec).roundToInt()
        return bpm.takeIf { it in 40..190 }
    }

    private fun estimateBpmAutoCorrelation(): Int? {
        if (signalValues.size < 30) return null
        val raw = signalValues.toList()
        val ts = signalTimestamps.toList()
        if (raw.size != ts.size || raw.size < 30) return null

        val mean = raw.average().toFloat()
        val centered = FloatArray(raw.size) { i -> raw[i] - mean }
        val power = centered.sumOf { (it * it).toDouble() }.toFloat()
        if (power <= 1e-5f) return null

        val avgDt = ((ts.last() - ts.first()).toFloat() / max(1, ts.size - 1)).coerceAtLeast(80f)
        val minLag = (333f / avgDt).roundToInt().coerceAtLeast(2) // ~180 BPM
        val maxLag = (1500f / avgDt).roundToInt().coerceAtMost(centered.lastIndex - 2) // ~40 BPM
        if (maxLag <= minLag) return null

        var bestLag = -1
        var bestCorr = -1f
        val corrByLag = FloatArray(maxLag + 1) { -1f }
        for (lag in minLag..maxLag) {
            var num = 0f
            var denA = 0f
            var denB = 0f
            for (i in 0 until centered.size - lag) {
                val a = centered[i]
                val b = centered[i + lag]
                num += a * b
                denA += a * a
                denB += b * b
            }
            val den = kotlin.math.sqrt((denA * denB).toDouble()).toFloat().coerceAtLeast(1e-5f)
            val corr = num / den
            corrByLag[lag] = corr
            if (corr > bestCorr) {
                bestCorr = corr
                bestLag = lag
            }
        }

        if (bestLag <= 0 || bestCorr < 0.55f) return null
        var selectedLag = bestLag
        // 业务逻辑：自相关常见“倍频误判”（70 被识别成 140），检测并优先回退到二倍滞后。
        val bpmFromBest = (60_000f / (bestLag * avgDt)).roundToInt()
        if (bpmFromBest >= 108) {
            var bestHarmonicLag = -1
            var bestHarmonicCorr = -1f
            for (multiple in 2..3) {
                val target = bestLag * multiple
                for (lag in (target - 1)..(target + 1)) {
                    if (lag < minLag || lag > maxLag) continue
                    val c = corrByLag[lag]
                    if (c > bestHarmonicCorr) {
                        bestHarmonicCorr = c
                        bestHarmonicLag = lag
                    }
                }
            }
            if (bestHarmonicLag > 0 && bestHarmonicCorr >= bestCorr * 0.62f) {
                selectedLag = bestHarmonicLag
            }
        }
        val bpm = (60_000f / (selectedLag * avgDt)).roundToInt()
        return bpm.takeIf { it in 40..190 }
    }

    private fun evaluateStressLevel(bpm: Int): Int {
        if (bpm <= 0) return HeartRateReportActivity.STRESS_MEDIUM

        val samples = stableBpmTimeline.map { it.second }
        val std = if (samples.size >= 4) {
            val mean = samples.average()
            var variance = 0.0
            for (v in samples) {
                val d = v - mean
                variance += d * d
            }
            kotlin.math.sqrt(variance / samples.size)
        } else 0.0

        // 业务逻辑：用心率水平 + 采样波动综合估算压力等级。
        var score = 0
        score += when {
            bpm >= 100 -> 2
            bpm >= 85 -> 1
            else -> 0
        }
        score += when {
            std >= 9.0 -> 2
            std >= 6.0 -> 1
            else -> 0
        }

        return when {
            score >= 3 -> HeartRateReportActivity.STRESS_HIGH
            score >= 1 -> HeartRateReportActivity.STRESS_MEDIUM
            else -> HeartRateReportActivity.STRESS_LOW
        }
    }
}
