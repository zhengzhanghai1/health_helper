package com.longarc.android.healthhelper.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.ui.bg.AddBloodSugarActivity
import com.longarc.android.healthhelper.ui.bp.AddBloodPressureActivity
import com.longarc.android.healthhelper.ui.heart.HeartRateHistoryActivity
import com.longarc.android.healthhelper.ui.heart.HeartRateMeasureActivity

class HomeFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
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
}
