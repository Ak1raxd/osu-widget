package com.akira.osuwidget

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import com.akira.osuwidget.widget.WidgetRenderer
import com.akira.osuwidget.widget.WidgetSpecs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OnboardingActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var stepLabel: TextView
    private lateinit var stepTitle: TextView
    private lateinit var stepSubtitle: TextView
    private lateinit var stepContent: LinearLayout
    private lateinit var stepError: TextView
    private lateinit var btnBack: Button
    private lateinit var btnNext: Button

    private var step = 0
    private var chosenFormat = "wide"
    private var chosenPreset = 0
    private var chosenFontScale = 1f
    private val selectedStats = LinkedHashSet<String>()
    private var inputNick: EditText? = null

    private val totalSteps = 5

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        applyStoredAppearance()

        setContentView(R.layout.activity_onboarding)
        stepLabel = findViewById(R.id.stepLabel)
        stepTitle = findViewById(R.id.stepTitle)
        stepSubtitle = findViewById(R.id.stepSubtitle)
        stepContent = findViewById(R.id.stepContent)
        stepError = findViewById(R.id.stepError)
        btnBack = findViewById(R.id.btnBack)
        btnNext = findViewById(R.id.btnNext)

        val validKeys = StatsCatalog.ALL.map { it.key }.toSet()
        if (savedInstanceState != null) {
            step = savedInstanceState.getInt(STATE_STEP, 0)
            chosenFormat = savedInstanceState.getString(STATE_FORMAT, "wide") ?: "wide"
            chosenPreset = savedInstanceState.getInt(STATE_PRESET, 0)
            chosenFontScale = savedInstanceState.getFloat(STATE_FONT, 1f)
            savedInstanceState.getStringArrayList(STATE_STATS)?.let {
                selectedStats.clear()
                selectedStats.addAll(it)
            }
        } else {
            selectedStats.addAll(Prefs.DEFAULT_STATS_WIDE)
        }
        selectedStats.retainAll(validKeys)

        btnBack.setOnClickListener {
            if (step > 0) {
                step--
                renderStep()
            }
        }
        btnNext.setOnClickListener { handleNext() }

        renderStep()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(STATE_STEP, step)
        outState.putString(STATE_FORMAT, chosenFormat)
        outState.putInt(STATE_PRESET, chosenPreset)
        outState.putFloat(STATE_FONT, chosenFontScale)
        outState.putStringArrayList(STATE_STATS, ArrayList(selectedStats))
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

    private fun handleNext() {
        when (step) {
            0 -> {
                step++
                renderStep()
            }
            1 -> {
                val nick = inputNick?.text?.toString()?.trim().orEmpty()
                if (nick.isEmpty()) {
                    showError(getString(R.string.nickname_required))
                    return
                }
                prefs.username = nick
                fetchAndAdvance(nick)
            }
            2 -> {
                step++
                renderStep()
            }
            3 -> {
                if (selectedStats.none { it != "avatar" }) {
                    showError(getString(R.string.onboarding_stats_required))
                    return
                }
                step++
                renderStep()
            }
            4 -> finishOnboarding()
        }
    }

    private fun fetchAndAdvance(nick: String) {
        btnNext.isEnabled = false
        btnBack.isEnabled = false
        showError(getString(R.string.loading))
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val stats = OsuApi.fetchStats(prefs.apiBase, nick, prefs.mode)
                    prefs.saveStats(stats)
                    AvatarLoader.ensure(applicationContext, stats.avatarUrl)
                }
            } catch (_: Exception) {
            } finally {
                btnNext.isEnabled = true
                btnBack.isEnabled = true
                hideError()
                step++
                renderStep()
            }
        }
    }

    private fun finishOnboarding() {
        val base = selectedStats.toSet()
        prefs.setStats("wide", base)
        prefs.setStats("small", base - "avatar")
        prefs.setPreset("wide", chosenPreset)
        prefs.setPreset("small", chosenPreset)
        prefs.setFontScale("wide", chosenFontScale)
        prefs.setFontScale("small", chosenFontScale)
        prefs.onboarded = true
        WorkScheduler.schedulePeriodic(this)
        WidgetRenderer.updateAll(this)
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun renderStep() {
        stepContent.removeAllViews()
        inputNick = null
        hideError()
        stepLabel.text = getString(R.string.onboarding_step, step + 1, totalSteps)
        btnBack.visibility = if (step == 0) View.INVISIBLE else View.VISIBLE
        btnNext.text = if (step == totalSteps - 1) {
            getString(R.string.onboarding_finish)
        } else {
            getString(R.string.onboarding_next)
        }

        when (step) {
            0 -> {
                stepTitle.text = getString(R.string.onboarding_title_language)
                stepSubtitle.text = getString(R.string.onboarding_subtitle_language)
                buildLanguage()
            }
            1 -> {
                stepTitle.text = getString(R.string.hint_username)
                stepSubtitle.text = ""
                buildNickname()
            }
            2 -> {
                stepTitle.text = getString(R.string.onboarding_title_theme)
                stepSubtitle.text = getString(R.string.onboarding_subtitle_language)
                buildTheme()
            }
            3 -> {
                stepTitle.text = getString(R.string.onboarding_title_widget)
                stepSubtitle.text = getString(R.string.onboarding_subtitle_widget)
                buildWidgetSettings()
            }
            4 -> {
                stepTitle.text = getString(R.string.onboarding_title_preset)
                stepSubtitle.text = getString(R.string.onboarding_subtitle_preset)
                buildPreset()
            }
        }
    }

    private fun buildLanguage() {
        addOption(getString(R.string.language_en), prefs.language == "en") {
            prefs.language = "en"
            prefs.appliedLanguage = "en"
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en"))
        }
        addOption(getString(R.string.language_ru), prefs.language == "ru") {
            prefs.language = "ru"
            prefs.appliedLanguage = "ru"
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ru"))
        }
    }

    private fun buildNickname() {
        val edit = EditText(this)
        edit.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        edit.hint = getString(R.string.hint_username)
        edit.setText(prefs.username.orEmpty())
        edit.setSingleLine(true)
        edit.setTextColor(getColor(R.color.text_primary))
        edit.setHintTextColor(getColor(R.color.text_faint))
        edit.backgroundTintList = ColorStateList.valueOf(getColor(R.color.osu_pink))
        stepContent.addView(edit)
        inputNick = edit
    }

    private fun buildTheme() {
        addOption(getString(R.string.theme_light), prefs.theme == "light") {
            prefs.theme = "light"
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
        addOption(getString(R.string.theme_dark), prefs.theme == "dark") {
            prefs.theme = "dark"
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        }
    }

    private fun buildWidgetSettings() {
        val previewHost = FrameLayout(this)
        val previewParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        previewParams.bottomMargin = dp(12)
        previewHost.layoutParams = previewParams
        stepContent.addView(previewHost)

        val warning = TextView(this)
        warning.setTextColor(getColor(R.color.osu_pink))
        warning.textSize = 13f
        val warningParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        warningParams.bottomMargin = dp(6)
        warning.layoutParams = warningParams
        warning.visibility = View.GONE

        addFormatRow()
        addFontSlider(previewHost, warning)

        stepContent.addView(warning)
        updateStatsWarning(warning)

        val chips = StatChips.create(this, chosenFormat, selectedStats) { updated ->
            selectedStats.clear()
            selectedStats.addAll(updated)
            updateStatsWarning(warning)
            refreshPreview(previewHost)
        }
        stepContent.addView(
            chips,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        refreshPreview(previewHost)
    }

    private fun addFormatRow() {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        val rowParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        rowParams.bottomMargin = dp(8)
        row.layoutParams = rowParams
        val options = listOf(
            "wide" to getString(R.string.format_wide),
            "small" to getString(R.string.format_small)
        )
        options.forEachIndexed { index, (value, label) ->
            val button = Button(this)
            val params = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            if (index > 0) params.marginStart = dp(8)
            button.layoutParams = params
            button.isAllCaps = false
            button.text = label
            val selected = chosenFormat == value
            button.backgroundTintList = ColorStateList.valueOf(
                getColor(if (selected) R.color.button_primary else R.color.button_secondary_bg)
            )
            button.setTextColor(
                getColor(if (selected) R.color.button_primary_text else R.color.button_secondary_text)
            )
            button.setOnClickListener {
                chosenFormat = value
                renderStep()
            }
            row.addView(button)
        }
        stepContent.addView(row)
    }

    private fun addFontSlider(previewHost: FrameLayout, warning: TextView) {
        val label = TextView(this)
        label.text = getString(R.string.font_size)
        label.setTextColor(getColor(R.color.text_muted))
        label.textSize = 13f
        val labelParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        labelParams.topMargin = dp(4)
        labelParams.bottomMargin = dp(4)
        label.layoutParams = labelParams
        stepContent.addView(label)

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val rowParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        rowParams.bottomMargin = dp(8)
        row.layoutParams = rowParams

        val valueView = TextView(this)
        valueView.setTextColor(getColor(R.color.text_muted))
        valueView.textSize = 13f
        valueView.text = FontScale.format(chosenFontScale)

        val seek = SeekBar(this)
        seek.max = 100
        seek.progress = FontScale.toProgress(chosenFontScale)
        seek.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        val valueParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        valueParams.marginStart = dp(12)
        valueView.layoutParams = valueParams

        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                chosenFontScale = FontScale.forProgress(progress)
                valueView.text = FontScale.format(chosenFontScale)
                refreshPreview(previewHost)
                updateStatsWarning(warning)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        row.addView(seek)
        row.addView(valueView)
        stepContent.addView(row)
    }

    private fun refreshPreview(host: FrameLayout) {
        host.removeAllViews()
        val spec = WidgetSpecs.byFormat(chosenFormat)
        val preset = Presets.get(chosenPreset)
        val stats = prefs.cachedStats ?: Stats.sample(
            prefs.username?.takeIf { it.isNotBlank() } ?: "username",
            prefs.mode
        )
        val view = layoutInflater.inflate(spec.layoutId, host, false)
        WidgetRenderer.bindPreview(view, spec, preset, stats, selectedStats, chosenFontScale)
        val width = if (chosenFormat == "small") dp(150) else ViewGroup.LayoutParams.MATCH_PARENT
        val params = FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.gravity = Gravity.CENTER_HORIZONTAL
        host.addView(view, params)
    }

    private fun updateStatsWarning(view: TextView) {
        val capacity = WidgetSpecs.byFormat(chosenFormat).capacityFor(chosenFontScale)
        val count = selectedStats.count { it != "avatar" }
        if (count > capacity) {
            view.text = getString(R.string.capacity_warning, capacity, count)
            view.visibility = View.VISIBLE
        } else {
            view.visibility = View.GONE
        }
    }

    private fun buildPreset() {
        chosenPreset = chosenPreset.coerceIn(0, Presets.ALL.size - 1)
        val previewHost = FrameLayout(this)
        val previewParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        previewParams.bottomMargin = dp(12)
        previewHost.layoutParams = previewParams
        stepContent.addView(previewHost)
        refreshPreview(previewHost)

        val flow = FlowLayout(this)
        val flowParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        stepContent.addView(flow, flowParams)

        Presets.ALL.forEachIndexed { index, preset ->
            val button = Button(this)
            button.layoutParams = ViewGroup.LayoutParams(dp(150), dp(56))
            button.setBackgroundResource(preset.bgRes)
            button.setTextColor(preset.textPrimary)
            button.text = if (index == chosenPreset) "${preset.name} ✓" else preset.name
            button.textSize = 12f
            button.isAllCaps = false
            button.setOnClickListener {
                chosenPreset = index
                renderStep()
            }
            flow.addView(button)
        }
    }

    private fun addOption(text: String, selected: Boolean, onClick: () -> Unit) {
        val button = Button(this)
        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        params.bottomMargin = dp(8)
        button.layoutParams = params
        button.isAllCaps = false
        button.text = if (selected) "$text ✓" else text
        val background = getColor(if (selected) R.color.button_primary else R.color.button_secondary_bg)
        val foreground = getColor(if (selected) R.color.button_primary_text else R.color.button_secondary_text)
        button.backgroundTintList = ColorStateList.valueOf(background)
        button.setTextColor(foreground)
        button.setOnClickListener { onClick() }
        stepContent.addView(button)
    }

    private fun showError(message: String) {
        stepError.text = message
        stepError.visibility = View.VISIBLE
    }

    private fun hideError() {
        stepError.visibility = View.GONE
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val STATE_STEP = "state_step"
        private const val STATE_FORMAT = "state_format"
        private const val STATE_PRESET = "state_preset"
        private const val STATE_FONT = "state_font"
        private const val STATE_STATS = "state_stats"
    }
}
