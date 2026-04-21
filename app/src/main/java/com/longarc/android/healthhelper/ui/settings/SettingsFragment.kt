package com.longarc.android.healthhelper.ui.settings

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.ui.language.LanguageActivity
import com.longarc.android.healthhelper.ui.reminder.ReminderListActivity

class SettingsFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<View>(R.id.btn_reminder).setOnClickListener {
            startActivity(Intent(requireContext(), ReminderListActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_language).setOnClickListener {
            startActivity(Intent(requireContext(), LanguageActivity::class.java))
        }
        view.findViewById<View>(R.id.btn_privacy).setOnClickListener {
            startActivity(Intent(requireContext(), PrivacyPolicyActivity::class.java))
        }

        val version = requireContext().packageManager
            .getPackageInfo(requireContext().packageName, 0).versionName
        view.findViewById<TextView>(R.id.tv_version).text = getString(R.string.version) + " v" + version
    }
}
