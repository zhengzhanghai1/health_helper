package com.longarc.android.healthhelper.ui.tracker

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.google.android.material.tabs.TabLayoutMediator
import com.longarc.android.healthhelper.R

class TrackerFragment : Fragment() {
    private val initialTab by lazy { arguments?.getInt(ARG_INITIAL_TAB, 0)?.coerceIn(0, 1) ?: 0 }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_tracker, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val pager = view.findViewById<androidx.viewpager2.widget.ViewPager2>(R.id.tracker_pager)
        val tabs = view.findViewById<com.google.android.material.tabs.TabLayout>(R.id.tracker_tabs)

        pager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount(): Int = 2

            override fun createFragment(position: Int): Fragment {
                return if (position == 0) BloodPressureTrackerFragment() else BloodSugarTrackerFragment()
            }
        }

        TabLayoutMediator(tabs, pager) { tab, position ->
            tab.text = if (position == 0) getString(R.string.bp_tab) else getString(R.string.bg_tab)
        }.attach()

        pager.setCurrentItem(initialTab, false)
    }

    companion object {
        private const val ARG_INITIAL_TAB = "arg_initial_tab"

        fun newInstance(initialTab: Int): TrackerFragment {
            return TrackerFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_INITIAL_TAB, initialTab)
                }
            }
        }
    }
}
