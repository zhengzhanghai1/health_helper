package com.longarc.android.healthhelper.ui.language

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.longarc.android.healthhelper.R
import com.longarc.android.healthhelper.util.LocaleManager

// 页面：语言选择页
class LanguageActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_language)
        com.longarc.android.healthhelper.util.SystemBarInsets.applyEdgeToEdge(this)
        findViewById<TextView>(R.id.tv_top_title).text = getString(R.string.language)
        findViewById<android.view.View>(R.id.btn_top_back).setOnClickListener { finish() }

        val recycler = findViewById<RecyclerView>(R.id.recycler_languages)
        recycler.layoutManager = LinearLayoutManager(this)

        val languages = listOf(
            LangItem("da", getString(R.string.lang_danish)),
            LangItem("de", getString(R.string.lang_german)),
            LangItem("en-US", getString(R.string.lang_english_us)),
            LangItem("es", getString(R.string.lang_spanish)),
            LangItem("fi", getString(R.string.lang_finnish)),
            LangItem("fr", getString(R.string.lang_french)),
            LangItem("it", getString(R.string.lang_italian)),
            LangItem("ja", getString(R.string.lang_japanese)),
            LangItem("ko", getString(R.string.lang_korean)),
            LangItem("nl", getString(R.string.lang_dutch)),
            LangItem("nb", getString(R.string.lang_norwegian)),
            LangItem("pl", getString(R.string.lang_polish)),
            LangItem("pt", getString(R.string.lang_portuguese)),
            LangItem("sv", getString(R.string.lang_swedish)),
            LangItem("ar", getString(R.string.lang_arabic)),
            LangItem("ms", getString(R.string.lang_malay)),
            LangItem("ro", getString(R.string.lang_romanian)),
            LangItem("th", getString(R.string.lang_thai)),
            LangItem("tr", getString(R.string.lang_turkish)),
            LangItem("vi", getString(R.string.lang_vietnamese)),
            LangItem("zh-CN", getString(R.string.lang_zh_cn)),
            LangItem("zh-TW", getString(R.string.lang_zh_tw))
        )

        // 业务逻辑：进入页面默认选中当前生效语言，避免用户无法直观看到当前语言状态。
        val currentTag = LocaleManager.getSavedLocaleTag(this)
        recycler.adapter = LanguageAdapter(languages, currentTag) {
            LocaleManager.setLocale(this, it)
            recreate()
        }
    }

    data class LangItem(val tag: String, val name: String)
}
