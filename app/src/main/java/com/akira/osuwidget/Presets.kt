package com.akira.osuwidget

data class WidgetPreset(
    val name: String,
    val bgRes: Int,
    val textPrimary: Int,
    val textMuted: Int,
    val accent: Int
)

object Presets {
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val DARK_TEXT = 0xFF1A1A1A.toInt()
    private const val PINK = 0xFFFF66AA.toInt()

    val DARK: List<WidgetPreset> = listOf(
        WidgetPreset("Pink Night", R.drawable.preset_dark_pink, WHITE, 0xB3FFFFFF.toInt(), PINK),
        WidgetPreset("Midnight", R.drawable.preset_dark_midnight, WHITE, 0xB3FFFFFF.toInt(), 0xFF7AA2FF.toInt()),
        WidgetPreset("Teal", R.drawable.preset_dark_teal, WHITE, 0xB3FFFFFF.toInt(), 0xFF4FE0C6.toInt()),
        WidgetPreset("Rose", R.drawable.preset_dark_rose, WHITE, 0xB3FFFFFF.toInt(), 0xFFFF6B8A.toInt())
    )

    val LIGHT: List<WidgetPreset> = listOf(
        WidgetPreset("Peach", R.drawable.preset_light_peach, DARK_TEXT, 0x99000000.toInt(), 0xFFD63384.toInt()),
        WidgetPreset("Sky", R.drawable.preset_light_sky, DARK_TEXT, 0x99000000.toInt(), 0xFF2563EB.toInt()),
        WidgetPreset("Mint", R.drawable.preset_light_mint, DARK_TEXT, 0x99000000.toInt(), 0xFF15803D.toInt()),
        WidgetPreset("Lilac", R.drawable.preset_light_lilac, DARK_TEXT, 0x99000000.toInt(), 0xFF6D28D9.toInt())
    )

    val ALL: List<WidgetPreset> = DARK + LIGHT

    fun get(index: Int): WidgetPreset = ALL[index.coerceIn(0, ALL.size - 1)]
}
