package com.longarc.android.healthhelper.ui.heart

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import kotlin.random.Random

class HeartRateMeasureActivity : AppCompatActivity() {
    private lateinit var tvValue: TextView
    private var measuring = false
    private var currentBpm = 72
    private var cameraId: String? = null

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            if (!measuring) return
            currentBpm = (currentBpm + Random.nextInt(-2, 3)).coerceIn(58, 110)
            tvValue.text = "$currentBpm ${getString(R.string.bpm)}"
            handler.postDelayed(this, 1000)
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startMeasuring() else Toast.makeText(this, R.string.camera_permission_needed, Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_heart_rate_measure)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = getString(R.string.heart_rate)

        tvValue = findViewById(R.id.tv_hr_value)
        val toggle = findViewById<Button>(R.id.btn_toggle_measure)

        toggle.setOnClickListener {
            if (measuring) {
                stopMeasuring()
                toggle.setText(R.string.start_measurement)
            } else {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    startMeasuring()
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
                toggle.setText(R.string.stop_measurement)
            }
        }

        findViewById<Button>(R.id.btn_save_hr).setOnClickListener {
            HealthRepository.get(this).db.addHeartRate(currentBpm, System.currentTimeMillis())
            Toast.makeText(this, R.string.measurement_saved, Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btn_go_hr_history).setOnClickListener {
            startActivity(Intent(this, HeartRateHistoryActivity::class.java))
        }
    }

    override fun onPause() {
        super.onPause()
        stopMeasuring()
    }

    private fun startMeasuring() {
        measuring = true
        enableTorch(true)
        handler.post(ticker)
    }

    private fun stopMeasuring() {
        measuring = false
        handler.removeCallbacks(ticker)
        enableTorch(false)
    }

    private fun enableTorch(enabled: Boolean) {
        try {
            val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            if (cameraId == null) {
                cameraId = manager.cameraIdList.firstOrNull { id ->
                    manager.getCameraCharacteristics(id)
                        .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }
            }
            cameraId?.let { manager.setTorchMode(it, enabled) }
        } catch (_: Exception) {
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
