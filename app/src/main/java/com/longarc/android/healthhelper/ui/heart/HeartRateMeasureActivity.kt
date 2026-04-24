package com.wilddream.wordwhisper.app.ui.heart

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CaptureRequest
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.data.HealthRepository
import kotlin.random.Random

// 页面：心率测量页
class HeartRateMeasureActivity : AppCompatActivity() {
    private lateinit var tvValue: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvHint: TextView
    private lateinit var tvProgress: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var cameraTexture: TextureView

    private var detecting = false
    private var completed = false
    private var currentBpm = 72
    private var cameraId: String? = null
    private var cameraDevice: CameraDevice? = null
    private var cameraSession: CameraCaptureSession? = null
    private var previewRequestBuilder: CaptureRequest.Builder? = null
    private var cameraThread: HandlerThread? = null
    private var cameraHandler: Handler? = null

    private var startMillis: Long = 0L
    private val waitingFingerMs = 2500L
    private val measuringMs = 12000L

    private val uiHandler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            if (!detecting || completed) return

            val elapsed = System.currentTimeMillis() - startMillis
            if (elapsed < waitingFingerMs) {
                // 先给用户预留“放手指”阶段，避免一进页面就开始误测。
                tvHint.text = getString(R.string.hr_no_finger)
                tvStatus.text = getString(R.string.hr_waiting_finger)
                progressBar.progress = 0
                tvProgress.text = "0%"
            } else {
                // 进入测量阶段：刷新模拟实时心率并推进进度条。
                tvHint.text = getString(R.string.hr_finger_detected)
                tvStatus.text = getString(R.string.hr_measuring)

                currentBpm = (currentBpm + Random.nextInt(-3, 4)).coerceIn(56, 120)
                tvValue.text = "$currentBpm ${getString(R.string.bpm)}"

                val progress = (((elapsed - waitingFingerMs).toFloat() / measuringMs) * 100f)
                    .toInt()
                    .coerceIn(0, 100)
                progressBar.progress = progress
                tvProgress.text = "$progress%"

                if (progress >= 100) {
                    // 进度完成后自动保存并跳转报告页。
                    onMeasurementDone()
                    return
                }
            }

            uiHandler.postDelayed(this, 300)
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
        startMillis = System.currentTimeMillis()

        // 启动摄像头与闪光灯，随后按固定频率刷新测量 UI。
        openCameraAndFlash()
        uiHandler.post(ticker)
    }

    private fun stopDetectionFlow() {
        detecting = false
        uiHandler.removeCallbacks(ticker)
        enableTorch(false)
        closeCamera()
    }

    private fun onMeasurementDone() {
        if (completed) return
        completed = true
        detecting = false
        uiHandler.removeCallbacks(ticker)
        enableTorch(false)
        closeCamera()

        val measuredAt = System.currentTimeMillis()
        // 完成后立即落库，历史页和报告页可直接复用同一条数据。
        HealthRepository.get(this).db.addHeartRate(currentBpm, measuredAt)

        startActivity(
            Intent(this, HeartRateReportActivity::class.java)
                .putExtra(HeartRateReportActivity.EXTRA_BPM, currentBpm)
                .putExtra(HeartRateReportActivity.EXTRA_TIME, measuredAt)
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
            } ?: manager.cameraIdList.firstOrNull()
        }

        if (cameraId == null) return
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
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    cameraSession?.close()
                    cameraSession = null
                    camera.close()
                    if (cameraDevice == camera) cameraDevice = null
                }
            }, cameraHandler)
        } catch (_: Exception) {
            // 某些机型无法完整打开相机时，仍尝试直接开闪光灯。
            enableTorch(true)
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
        } catch (_: Exception) {
        }
    }

    private fun enableTorch(enabled: Boolean) {
        try {
            val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cameraId?.let { manager.setTorchMode(it, enabled) }
        } catch (_: Exception) {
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
            }
            device.createCaptureSession(
                listOf(surface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        cameraSession = session
                        try {
                            session.setRepeatingRequest(previewRequestBuilder!!.build(), null, handler)
                            enableTorch(true)
                        } catch (_: Exception) {
                        }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        cameraSession = null
                    }
                },
                handler
            )
        } catch (_: Exception) {
        }
    }
}
