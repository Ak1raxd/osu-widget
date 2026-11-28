package com.akira.osuwidget.widget

import com.akira.osuwidget.R

data class WidgetSpec(
    val format: String,
    val layoutId: Int,
    val hasMode: Boolean,
    val hasAvatar: Boolean,
    val columns: Int,
    val rowIds: IntArray,
    val slotIds: IntArray,
    val labelIds: IntArray,
    val valueIds: IntArray,
    val usernameSp: Float,
    val modeSp: Float,
    val labelSp: Float,
    val valueSp: Float
) {
    fun capacityFor(scale: Float): Int {
        return if (format == "wide") {
            if (scale <= 0.85f) 9 else 6
        } else {
            4
        }
    }
}

object WidgetSpecs {
    val wide = WidgetSpec(
        format = "wide",
        layoutId = R.layout.widget_osu_wide,
        hasMode = true,
        hasAvatar = true,
        columns = 3,
        rowIds = intArrayOf(R.id.row_w1, R.id.row_w2, R.id.row_w3),
        slotIds = intArrayOf(
            R.id.slot_w1, R.id.slot_w2, R.id.slot_w3,
            R.id.slot_w4, R.id.slot_w5, R.id.slot_w6,
            R.id.slot_w7, R.id.slot_w8, R.id.slot_w9
        ),
        labelIds = intArrayOf(
            R.id.label_w1, R.id.label_w2, R.id.label_w3,
            R.id.label_w4, R.id.label_w5, R.id.label_w6,
            R.id.label_w7, R.id.label_w8, R.id.label_w9
        ),
        valueIds = intArrayOf(
            R.id.value_w1, R.id.value_w2, R.id.value_w3,
            R.id.value_w4, R.id.value_w5, R.id.value_w6,
            R.id.value_w7, R.id.value_w8, R.id.value_w9
        ),
        usernameSp = 14f,
        modeSp = 11f,
        labelSp = 9f,
        valueSp = 15f
    )

    val small = WidgetSpec(
        format = "small",
        layoutId = R.layout.widget_osu_small,
        hasMode = false,
        hasAvatar = false,
        columns = 2,
        rowIds = intArrayOf(R.id.row_s1, R.id.row_s2),
        slotIds = intArrayOf(R.id.slot_s1, R.id.slot_s2, R.id.slot_s3, R.id.slot_s4),
        labelIds = intArrayOf(R.id.label_s1, R.id.label_s2, R.id.label_s3, R.id.label_s4),
        valueIds = intArrayOf(R.id.value_s1, R.id.value_s2, R.id.value_s3, R.id.value_s4),
        usernameSp = 12f,
        modeSp = 0f,
        labelSp = 8f,
        valueSp = 13f
    )

    fun byFormat(format: String): WidgetSpec = if (format == "small") small else wide
}
