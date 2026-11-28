package com.akira.osuwidget

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import com.akira.osuwidget.widget.WidgetRenderer
import com.akira.osuwidget.widget.WidgetSpecs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs

    private lateinit var inputUsername: EditText
    private lateinit var spinnerMode: Spinner
    private lateinit var txtStatus: TextView
    private lateinit var btnRefresh: Button

    private lateinit var profileSection: View
    private lateinit var appearanceSection: View
    private lateinit var tabProfile: TextView
    private lateinit var tabAppearance: TextView
    private lateinit var btnFormatWide: Button
    private lateinit var btnFormatSmall: Button
    private lateinit var seekFont: SeekBar
    private lateinit var txtFontValue: TextView
    private lateinit var statsContainer: LinearLayout
    private lateinit var txtCapacity: TextView
    private lateinit var presetsContainer: LinearLayout
    private lateinit var btnThemeLight: Button
    private lateinit var btnThemeDark: Button
    private lateinit var btnLangEn: Button
    private lateinit var btnLangRu: Button

    private var activeTab = 0
    private var editingFormat = "wide"

    private val modes = listOf(
        "osu!standard" to "osu",
        "osu!taiko" to "taiko",
        "osu!catch" to "fruits",
        "osu!mania" to "mania"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        applyStoredAppearance()

        if (!prefs.onboarded) {
            startActivity(Intent(this, OnboardingActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        inputUsername = findViewById(R.id.inputUsername)
        spinnerMode = findViewById(R.id.spinnerMode)
        txtStatus = findViewById(R.id.txtStatus)
        btnRefresh = findViewById(R.id.btnRefresh)

        profileSection = findViewById(R.id.profileSection)
        appearanceSection = findViewById(R.id.appearanceSection)
        tabProfile = findViewById(R.id.tabProfile)
        tabAppearance = findViewById(R.id.tabAppearance)
        btnFormatWide = findViewById(R.id.btnFormatWide)
        btnFormatSmall = findViewById(R.id.btnFormatSmall)
        seekFont = findViewById(R.id.seekFont)
        txtFontValue = findViewById(R.id.txtFontValue)
        statsContainer = findViewById(R.id.statsContainer)
        txtCapacity = findViewById(R.id.txtCapacity)
        presetsContainer = findViewById(R.id.presetsContainer)
        btnThemeLight = findViewById(R.id.btnThemeLight)
        btnThemeDark = findViewById(R.id.btnThemeDark)
        btnLangEn = findViewById(R.id.btnLangEn)
        btnLangRu = findViewById(R.id.btnLangRu)

        if (savedInstanceState != null) {
            activeTab = savedInstanceState.getInt(STATE_TAB, 0)
            editingFormat = savedInstanceState.getString(STATE_FORMAT, "wide") ?: "wide"
        }

        spinnerMode.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            modes.map { it.first }
        )

        tabProfile.setOnClickListener { selectTab(0) }
        tabAppearance.setOnClickListener { selectTab(1) }

        btnFormatWide.setOnClickListener {
            editingFormat = "wide"
            rebuildAppearance()
        }
        btnFormatSmall.setOnClickListener {
            editingFormat = "small"
            rebuildAppearance()
        }
        seekFont.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val scale = FontScale.forProgress(progress)
                prefs.setFontScale(editingFormat, scale)
                txtFontValue.text = FontScale.format(scale)
                updateCapacity()
                rebuildPreview()
                WidgetRenderer.updateAll(this@MainActivity)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        btnThemeLight.setOnClickListener { setTheme("light") }
        btnThemeDark.setOnClickListener { setTheme("dark") }
        btnLangEn.setOnClickListener { setLanguage("en") }
        btnLangRu.setOnClickListener { setLanguage("ru") }

        findViewById<Button>(R.id.btnSave).setOnClickListener { saveSettings() }
        btnRefresh.setOnClickListener { refreshNow() }

        loadProfile()
        selectTab(activeTab)
        rebuildAppearance()
        WidgetRenderer.updateAll(this)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(STATE_TAB, activeTab)
        outState.putString(STATE_FORMAT, editingFormat)
        super.onSaveInstanceState(outState)
    }

    private fun applyStoredAppearance() {
        val desired = if (prefs.theme == "light") {
            AppCompatDelegate.MODE_NIGHT_NO
        } else {
            AppCompatDelegate.MODE_NIGHT_YES
        }
        if (AppCompatDelegate.getDefaultNightMode() != desired) {
            AppCompatDelegate.setDefaultNightMode(desired)
        }
        if (prefs.appliedLanguage != prefs.language) {
            prefs.appliedLanguage = prefs.language
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(prefs.language)
            )
        }
    }

    private fun setTheme(theme: String) {
        if (prefs.theme == theme) return
        prefs.theme = theme
        AppCompatDelegate.setDefaultNightMode(
            if (theme == "light") AppCompatDelegate.MODE_NIGHT_NO else AppCompatDelegate.MODE_NIGHT_YES
        )
    }

    private fun setLanguage(language: String) {
        if (prefs.language == language) return
        prefs.language = language
        prefs.appliedLanguage = language
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language))
    }

    private fun selectTab(index: Int) {
        activeTab = index
        profileSection.visibility = if (index == 0) View.VISIBLE else View.GONE
        appearanceSection.visibility = if (index == 1) View.VISIBLE else View.GONE
        tabProfile.setTextColor(getColor(if (index == 0) R.color.osu_pink else R.color.text_muted))
        tabAppearance.setTextColor(getColor(if (index == 1) R.color.osu_pink else R.color.text_muted))
        if (index == 1) rebuildAppearance()
    }

    private fun rebuildAppearance() {
        styleToggle(btnFormatWide, editingFormat == "wide")
        styleToggle(btnFormatSmall, editingFormat == "small")
        syncFontSeek()
        rebuildStats()
        rebuildPresets()
        styleToggle(btnThemeLight, prefs.theme == "light")
        styleToggle(btnThemeDark, prefs.theme == "dark")
        styleToggle(btnLangEn, prefs.language == "en")
        styleToggle(btnLangRu, prefs.language == "ru")
        updateCapacity()
        rebuildPreview()
    }

    private fun syncFontSeek() {
        val scale = prefs.fontScaleFor(editingFormat)
        seekFont.progress = FontScale.toProgress(scale)
        txtFontValue.text = FontScale.format(scale)
    }

    private fun rebuildStats() {
        statsContainer.removeAllViews()
        val selected = prefs.statsFor(editingFormat)
        val chips = StatChips.create(this, editingFormat, selected) { updated ->
            prefs.setStats(editingFormat, updated)
            updateCapacity()
            WidgetRenderer.updateAll(this)
            rebuildPreview()
        }
        statsContainer.addView(
            chips,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun rebuildPresets() {
        presetsContainer.removeAllViews()
        val presets = Presets.ALL
        val selectedIndex = prefs.presetFor(editingFormat)
        presets.forEachIndexed { index, preset ->
            val button = Button(this)
            val params = LinearLayout.LayoutParams(dp(96), dp(56))
            params.marginEnd = dp(8)
            button.layoutParams = params
            button.setBackgroundResource(preset.bgRes)
            button.setTextColor(preset.textPrimary)
            button.text = if (index == selectedIndex) "${preset.name} ✓" else preset.name
            button.textSize = 12f
            button.isAllCaps = false
            button.setOnClickListener {
                prefs.setPreset(editingFormat, index)
                rebuildPresets()
                rebuildPreview()
                WidgetRenderer.updateAll(this)
            }
            presetsContainer.addView(button)
        }
    }

    private fun rebuildPreview() {
        val container = findViewById<FrameLayout>(R.id.widgetPreview)
        container.removeAllViews()
        val spec = WidgetSpecs.byFormat(editingFormat)
        val preset = Presets.get(prefs.presetFor(editingFormat))
        val stats = prefs.cachedStats ?: Stats.sample(
            prefs.username?.takeIf { it.isNotBlank() } ?: "username",
            prefs.mode
        )
        val scale = prefs.fontScaleFor(editingFormat)
        val view = layoutInflater.inflate(spec.layoutId, container, false)
        WidgetRenderer.bindPreview(view, spec, preset, stats, prefs.statsFor(editingFormat), scale)
        val width = if (editingFormat == "small") dp(150) else ViewGroup.LayoutParams.MATCH_PARENT
        val params = FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.gravity = Gravity.CENTER_HORIZONTAL
        params.topMargin = dp(4)
        params.bottomMargin = dp(4)
        view.layoutParams = params
        container.addView(view)
    }

    private fun updateCapacity() {
        val scale = prefs.fontScaleFor(editingFormat)
        val capacity = WidgetSpecs.byFormat(editingFormat).capacityFor(scale)
        val count = prefs.statsFor(editingFormat).count { it != "avatar" }
        txtCapacity.text = if (count > capacity) {
            getString(R.string.capacity_warning, capacity, count)
        } else {
            getString(R.string.capacity_ok, count, capacity)
        }
        txtCapacity.setTextColor(getColor(if (count > capacity) R.color.osu_pink else R.color.text_muted))
    }

    private fun styleToggle(button: Button, selected: Boolean) {
        val background = getColor(if (selected) R.color.button_primary else R.color.button_secondary_bg)
        val foreground = getColor(if (selected) R.color.button_primary_text else R.color.button_secondary_text)
        button.backgroundTintList = ColorStateList.valueOf(background)
        button.setTextColor(foreground)
    }

    private fun loadProfile() {
        inputUsername.setText(prefs.username.orEmpty())
        val index = modes.indexOfFirst { it.second == prefs.mode }.coerceAtLeast(0)
        spinnerMode.setSelection(index)
        showCachedInfo()
    }

    private fun saveSettings() {
        val username = inputUsername.text.toString().trim()
        if (username.isEmpty()) {
            toast(getString(R.string.nickname_required))
            return
        }
        prefs.username = username
        prefs.mode = modes[spinnerMode.selectedItemPosition].second
        toast(getString(R.string.saved))
        WorkScheduler.schedulePeriodic(this)
        refreshNow()
    }

    private fun refreshNow() {
        val username = prefs.username
        if (username.isNullOrBlank()) {
            toast(getString(R.string.nickname_required))
            return
        }
        btnRefresh.isEnabled = false
        txtStatus.text = getString(R.string.loading)
        lifecycleScope.launch {
            try {
                val stats = withContext(Dispatchers.IO) {
                    val fetched = OsuApi.fetchStats(prefs.apiBase, username, prefs.mode)
                    prefs.saveStats(fetched)
                    AvatarLoader.ensure(this@MainActivity, fetched.avatarUrl)
                    fetched
                }
                WidgetRenderer.updateAll(this@MainActivity)
                txtStatus.text = getString(R.string.updated_at, timeText(stats.fetchedAt))
                toast(getString(R.string.done))
                rebuildAppearance()
            } catch (e: Exception) {
                txtStatus.text = getString(R.string.error_prefix, e.message ?: "unknown")
            } finally {
                btnRefresh.isEnabled = true
            }
        }
    }

    private fun showCachedInfo() {
        val stats = prefs.cachedStats
        txtStatus.text = if (stats != null) {
            getString(R.string.updated_at, timeText(stats.fetchedAt))
        } else {
            getString(R.string.not_configured)
        }
    }

    private fun timeText(timestamp: Long): String =
        SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(timestamp))

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    companion object {
        private const val STATE_TAB = "state_tab"
        private const val STATE_FORMAT = "state_format"
    }
}
