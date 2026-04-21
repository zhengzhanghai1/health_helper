package com.longarc.android.healthhelper.ui.home

import android.content.Intent
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.model.BloodPressureType
import com.longarc.android.healthhelper.model.BloodSugarType
import com.longarc.android.healthhelper.ui.bg.AddBloodSugarActivity
import com.longarc.android.healthhelper.ui.bp.AddBloodPressureActivity
import com.longarc.android.healthhelper.ui.heart.HeartRateHistoryActivity
import com.longarc.android.healthhelper.ui.heart.HeartRateMeasureActivity

class HomeFragment : Fragment() {
    private var bpValueView: TextView? = null
    private var bgValueView: TextView? = null
    private var heartAnimView: ImageView? = null
    private var ecgAnimView: ImageView? = null
    private var ecgMoveAnimator: ObjectAnimator? = null
    private var ecgAlphaAnimator: ObjectAnimator? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        bpValueView = view.findViewById(R.id.tv_home_bp_value)
        bgValueView = view.findViewById(R.id.tv_home_bg_value)
        heartAnimView = view.findViewById(R.id.iv_home_heart_anim)
        ecgAnimView = view.findViewById(R.id.iv_home_ecg_anim)

        view.findViewById<View>(R.id.btn_measure_heart).setOnClickListener {
            startActivity(Intent(requireContext(), HeartRateMeasureActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_heart_history).setOnClickListener {
            startActivity(Intent(requireContext(), HeartRateHistoryActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_go_bp).setOnClickListener {
            startActivity(Intent(requireContext(), AddBloodPressureActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_go_bg).setOnClickListener {
            startActivity(Intent(requireContext(), AddBloodSugarActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshLatestRecords()
        startCardAnimations()
    }

    override fun onPause() {
        super.onPause()
        heartAnimView?.clearAnimation()
        ecgAnimView?.clearAnimation()
        ecgMoveAnimator?.cancel()
        ecgAlphaAnimator?.cancel()
    }

    private fun refreshLatestRecords() {
        val db = HealthRepository.get(requireContext()).db

        val latestBp = db.getLatestBloodPressure()
        if (latestBp == null) {
            bpValueView?.text = "--/-- ${getString(R.string.mmhg)}"
            bpValueView?.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
        } else {
            bpValueView?.text = "${latestBp.systolic}/${latestBp.diastolic} ${getString(R.string.mmhg)}"
            val bpColor = when (latestBp.type) {
                BloodPressureType.LOW -> R.color.type_low
                BloodPressureType.IDEAL, BloodPressureType.NORMAL -> R.color.type_normal
                BloodPressureType.NORMAL_HIGH -> R.color.type_high
                BloodPressureType.HYPERTENSION -> R.color.type_hyper
            }
            bpValueView?.setTextColor(ContextCompat.getColor(requireContext(), bpColor))
        }

        val latestBg = db.getLatestBloodSugar()
        if (latestBg == null) {
            bgValueView?.text = "-- ${getString(R.string.mmol_l)}"
            bgValueView?.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
        } else {
            bgValueView?.text = String.format("%.1f %s", latestBg.valueMmolL, getString(R.string.mmol_l))
            val bgColor = when (latestBg.type) {
                BloodSugarType.HYPO -> R.color.type_low
                BloodSugarType.NORMAL -> R.color.type_normal
                BloodSugarType.ELEVATED -> R.color.type_high
                BloodSugarType.HYPER -> R.color.type_hyper
            }
            bgValueView?.setTextColor(ContextCompat.getColor(requireContext(), bgColor))
        }
    }

    private fun startCardAnimations() {
        val heartAnimation = AnimationUtils.loadAnimation(requireContext(), R.anim.heart_beat)
        heartAnimView?.startAnimation(heartAnimation)

        ecgMoveAnimator?.cancel()
        ecgAlphaAnimator?.cancel()

        ecgAnimView?.let { wave ->
            ecgMoveAnimator = ObjectAnimator.ofFloat(wave, View.TRANSLATION_X, -6f, 6f).apply {
                duration = 700
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                start()
            }
            ecgAlphaAnimator = ObjectAnimator.ofFloat(wave, View.ALPHA, 0.76f, 1f).apply {
                duration = 700
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                start()
            }
        }
    }
}
