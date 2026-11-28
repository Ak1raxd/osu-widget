package com.akira.osuwidget

import android.content.Context
import android.view.Gravity
import android.view.ViewGroup
import android.widget.TextView

object StatChips {
    fun create(
        context: Context,
        format: String,
        selected: Set<String>,
        onChanged: (MutableSet<String>) -> Unit
    ): FlowLayout {
        val flow = FlowLayout(context)
        val current = selected.toMutableSet()
        val includeAvatar = format == "wide"
        val defs = StatsCatalog.ALL.filter { includeAvatar || it.key != "avatar" }
        for (def in defs) {
            val chip = TextView(context)
            chip.text = context.getString(def.labelRes)
            chip.textSize = 13f
            chip.gravity = Gravity.CENTER
            chip.setPadding(dp(context, 12), dp(context, 8), dp(context, 12), dp(context, 8))
            var on = def.key in current
            applyStyle(context, chip, on)
            chip.setOnClickListener {
                on = !on
                if (on) current.add(def.key) else current.remove(def.key)
                applyStyle(context, chip, on)
                onChanged(current)
            }
            val params = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            flow.addView(chip, params)
        }
        return flow
    }

    private fun applyStyle(context: Context, chip: TextView, selected: Boolean) {
        chip.setBackgroundResource(
            if (selected) R.drawable.chip_stat_selected else R.drawable.chip_stat_normal
        )
        chip.setTextColor(
            context.getColor(if (selected) R.color.button_primary_text else R.color.text_primary)
        )
    }

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()
}
