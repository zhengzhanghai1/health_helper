package com.wilddream.wordwhisper.app.ui.tracker

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.wilddream.wordwhisper.app.R
import com.wilddream.wordwhisper.app.data.HealthRepository
import com.wilddream.wordwhisper.app.model.BloodSugarState
import com.wilddream.wordwhisper.app.ui.bg.AddBloodSugarActivity
import com.wilddream.wordwhisper.app.ui.bg.BloodSugarHistoryActivity
import com.wilddream.wordwhisper.app.ui.common.BloodSugarBarChartView
import com.wilddream.wordwhisper.app.ui.common.UiTextMapper
import com.wilddream.wordwhisper.app.ui.reminder.ReminderListActivity
import java.util.Calendar

class BloodSugarTrackerFragment : Fragment() {
    private lateinit var stateLabel: TextView
    private lateinit var stateSelectButton: View
    private lateinit var bgChart: BloodSugarBarChartView
    private var selectedState: BloodSugarState = BloodSugarState.ALL

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_bg_tracker, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        stateSelectButton = view.findViewById(R.id.btn_bg_state_select)
        stateLabel = view.findViewById(R.id.tv_bg_state_filter)
        bgChart = view.findViewById(R.id.view_bg_chart)

        stateSelectButton.setOnClickListener {
            // 状态筛选弹出菜单：切换后立即刷新图表数据。
            PopupMenu(requireContext(), stateSelectButton).apply {
                BloodSugarState.entries.forEachIndexed { index, state ->
                    menu.add(0, index, index, UiTextMapper.bgStateText(requireContext(), state))
                }
                setOnMenuItemClickListener { item ->
                    selectedState = BloodSugarState.entries[item.itemId.coerceIn(0, BloodSugarState.entries.lastIndex)]
                    refresh(selectedState)
                    true
                }
                show()
            }
        }
        refreshStateLabel()

        view.findViewById<View>(R.id.btn_bg_add).setOnClickListener {
            startActivity(Intent(requireContext(), BloodSugarHistoryActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_bg_history).setOnClickListener {
            startActivity(Intent(requireContext(), AddBloodSugarActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_bg_reminder).setOnClickListener {
            startActivity(Intent(requireContext(), ReminderListActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        if (::stateLabel.isInitialized) refresh(selectedState)
    }

    private fun refresh(state: BloodSugarState) {
        refreshStateLabel()
        // 业务逻辑：血糖记录页默认展示最近 7 天，避免历史数据过多导致图表拥挤。
        val startMs = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, -6)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val endMs = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        val records = HealthRepository.get(requireContext()).db
            .getBloodSugarHistory(state, 500)
            .filter { it.measuredAt in startMs..endMs }
            .sortedBy { it.measuredAt }
        bgChart.setRecords(records)
    }

    private fun refreshStateLabel() {
        // 文案变化后请求重布局，保证按钮宽度随内容自适应。
        stateLabel.text = UiTextMapper.bgStateText(requireContext(), selectedState)
        stateSelectButton.requestLayout()
    }
}
