package com.longarc.android.healthhelper.ui.tracker

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.ui.bp.AddBloodPressureActivity
import com.longarc.android.healthhelper.ui.bp.BloodPressureHistoryActivity
import com.longarc.android.healthhelper.ui.bp.BloodPressureOverviewActivity
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.ui.reminder.ReminderListActivity

class BloodPressureTrackerFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_bp_tracker, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val db = HealthRepository.get(requireContext()).db
        val latest = db.getLatestBloodPressure()

        val latestView = view.findViewById<TextView>(R.id.tv_bp_latest)
        val typeView = view.findViewById<TextView>(R.id.tv_bp_latest_type)
        if (latest != null) {
            latestView.text = "${latest.systolic}/${latest.diastolic} ${getString(R.string.mmhg)}"
            typeView.text = UiTextMapper.bpTypeText(requireContext(), latest.type)
        } else {
            latestView.text = getString(R.string.no_data)
            typeView.text = ""
        }

        view.findViewById<View>(R.id.btn_bp_add).setOnClickListener {
            startActivity(Intent(requireContext(), AddBloodPressureActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_bp_overview).setOnClickListener {
            startActivity(Intent(requireContext(), BloodPressureOverviewActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_bp_history).setOnClickListener {
            startActivity(Intent(requireContext(), BloodPressureHistoryActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_bp_reminder).setOnClickListener {
            startActivity(Intent(requireContext(), ReminderListActivity::class.java))
        }
    }
}
