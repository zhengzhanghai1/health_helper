package com.longarc.android.healthhelper.ui.tracker

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.data.HealthRepository
import com.longarc.android.healthhelper.model.BloodSugarState
import com.longarc.android.healthhelper.ui.bg.AddBloodSugarActivity
import com.longarc.android.healthhelper.ui.bg.BloodSugarHistoryActivity
import com.longarc.android.healthhelper.ui.bg.BloodSugarOverviewActivity
import com.longarc.android.healthhelper.ui.common.UiTextMapper
import com.longarc.android.healthhelper.ui.reminder.ReminderListActivity

class BloodSugarTrackerFragment : Fragment() {
    private lateinit var stateSpinner: Spinner
    private lateinit var latestValue: TextView
    private lateinit var latestType: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_bg_tracker, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        stateSpinner = view.findViewById(R.id.sp_state_filter)
        latestValue = view.findViewById(R.id.tv_bg_latest)
        latestType = view.findViewById(R.id.tv_bg_latest_type)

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
        view.findViewById<View>(R.id.btn_bg_overview).setOnClickListener {
            startActivity(Intent(requireContext(), BloodSugarOverviewActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_bg_history).setOnClickListener {
            startActivity(Intent(requireContext(), BloodSugarHistoryActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_bg_reminder).setOnClickListener {
            startActivity(Intent(requireContext(), ReminderListActivity::class.java))
        }
    }

    private fun refresh(state: BloodSugarState) {
        val latest = HealthRepository.get(requireContext()).db.getLatestBloodSugar(state)
        if (latest == null) {
            latestValue.text = getString(R.string.no_data)
            latestType.text = ""
        } else {
            latestValue.text = String.format("%.1f %s", latest.valueMmolL, getString(R.string.mmol_l))
            latestType.text = UiTextMapper.bgTypeText(requireContext(), latest.type)
        }
    }
}
