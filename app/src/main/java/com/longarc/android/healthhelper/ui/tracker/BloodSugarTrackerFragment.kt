package com.longarc.android.healthhelper.ui.tracker

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.fragment.app.Fragment
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.model.BloodSugarState
import com.longarc.android.healthhelper.ui.bg.AddBloodSugarActivity
import com.longarc.android.healthhelper.ui.bg.BloodSugarHistoryActivity
import com.longarc.android.healthhelper.ui.common.BloodSugarBarChartView
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.ui.reminder.ReminderListActivity

class BloodSugarTrackerFragment : Fragment() {
    private lateinit var stateSpinner: Spinner
    private lateinit var bgChart: BloodSugarBarChartView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_bg_tracker, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        stateSpinner = view.findViewById(R.id.sp_state_filter)
        bgChart = view.findViewById(R.id.view_bg_chart)

        val labels = BloodSugarState.entries.map { UiTextMapper.bgStateText(requireContext(), it) }
        stateSpinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, labels)
        stateSpinner.setSelection(0)
        stateSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                refresh(BloodSugarState.entries[position])
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }

        view.findViewById<View>(R.id.btn_bg_add).setOnClickListener {
            startActivity(Intent(requireContext(), AddBloodSugarActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_bg_history).setOnClickListener {
            startActivity(Intent(requireContext(), BloodSugarHistoryActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_bg_reminder).setOnClickListener {
            startActivity(Intent(requireContext(), ReminderListActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        if (::stateSpinner.isInitialized) {
            refresh(BloodSugarState.entries[stateSpinner.selectedItemPosition])
        }
    }

    private fun refresh(state: BloodSugarState) {
        val records = HealthRepository.get(requireContext()).db
            .getBloodSugarHistory(state, 500)
            .sortedBy { it.measuredAt }
        bgChart.setRecords(records)
    }
}
