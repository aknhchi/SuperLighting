package com.example.superlighting.data.local

import android.graphics.Color
import com.example.superlighting.domain.model.ColorMode
import com.example.superlighting.domain.model.EdgePreset

/**
 * Preset data cho Border Color.
 * - Giữ nguyên các preset legacy (id 0..11) để tương thích dữ liệu cũ.
 * - Bổ sung preset theo mode (mỗi mode 10 item) để UI đổi list theo radio.
 */
object EdgePresetData {

    private const val ONE_START = 100
    private const val TWO_START = 110
    private const val THREE_START = 120
    private const val FOUR_START = 130
    private const val CUSTOM_START = 140

    private const val MODE_COUNT = 10

    private fun p(id: Int, name: String, vararg hex: String): EdgePreset {
        return EdgePreset(
            id = id,
            name = name,
            colors = hex.map { Color.parseColor(it) }
        )
    }

    private val presets = listOf(
        // Legacy presets (để không vỡ dữ liệu đã lưu)
        p(0, "Neon", "#FF0000", "#FF0099", "#FF9900", "#00FFB3"),
        p(1, "Purple Mix", "#CCFF00", "#3300FF", "#FF00E6"),
        p(2, "Duo", "#FF0099", "#00FFB3"),
        p(3, "Orange", "#FF9900", "#FFD700"),
        p(4, "Fire", "#FF0000", "#FF0099", "#FF9900", "#00FFB3"),
        p(5, "Cool", "#FF0000", "#FF0099", "#FF9900", "#00FFB3"),
        p(6, "Candy", "#FF0000", "#FF0099", "#FF9900", "#00FFB3"),
        p(7, "Ocean", "#0033FF", "#00CCFF", "#00FFCC", "#0066FF"),
        p(8, "Rainbow", "#FF0000", "#00FF00", "#0000FF", "#FFFF00"),
        p(9, "Sunset", "#FF6B00", "#FF0066", "#FF9900", "#FFD700"),
        p(10, "Galaxy", "#6600FF", "#FF0066", "#0066FF", "#9933FF"),
        p(11, "Aurora", "#00FF66", "#0066FF", "#FF00FF", "#00FFFF"),

        // ONE_COLOR (100..109)
        p(100, "One 1", "#FF1744"),
        p(101, "One 2", "#E91E63"),
        p(102, "One 3", "#9C27B0"),
        p(103, "One 4", "#673AB7"),
        p(104, "One 5", "#3F51B5"),
        p(105, "One 6", "#2196F3"),
        p(106, "One 7", "#00BCD4"),
        p(107, "One 8", "#00C853"),
        p(108, "One 9", "#FF9800"),
        p(109, "One 10", "#FFD600"),

        // TWO_COLOR (110..119)
        p(110, "Two 1", "#FF1744", "#FF9100"),
        p(111, "Two 2", "#E91E63", "#00E5FF"),
        p(112, "Two 3", "#9C27B0", "#00C853"),
        p(113, "Two 4", "#3F51B5", "#00B0FF"),
        p(114, "Two 5", "#673AB7", "#FFEA00"),
        p(115, "Two 6", "#00BCD4", "#2979FF"),
        p(116, "Two 7", "#00C853", "#FFD600"),
        p(117, "Two 8", "#F50057", "#651FFF"),
        p(118, "Two 9", "#FF6D00", "#00BFA5"),
        p(119, "Two 10", "#D500F9", "#00E676"),

        // THREE_COLOR (120..129)
        p(120, "Three 1", "#FF1744", "#FF9100", "#FFD600"),
        p(121, "Three 2", "#E91E63", "#9C27B0", "#3D5AFE"),
        p(122, "Three 3", "#00BCD4", "#00C853", "#FFD600"),
        p(123, "Three 4", "#651FFF", "#00E5FF", "#00E676"),
        p(124, "Three 5", "#FF6D00", "#F50057", "#7C4DFF"),
        p(125, "Three 6", "#2979FF", "#00BFA5", "#64DD17"),
        p(126, "Three 7", "#AA00FF", "#00B0FF", "#FFEA00"),
        p(127, "Three 8", "#FF4081", "#00C853", "#00E5FF"),
        p(128, "Three 9", "#FF3D00", "#FFC400", "#76FF03"),
        p(129, "Three 10", "#C51162", "#304FFE", "#00E676"),

        // FOUR_COLOR (130..139)
        p(130, "Four 1", "#FF1744", "#FF9100", "#FFD600", "#00E676"),
        p(131, "Four 2", "#E91E63", "#9C27B0", "#3D5AFE", "#00E5FF"),
        p(132, "Four 3", "#FF6D00", "#F50057", "#651FFF", "#00B0FF"),
        p(133, "Four 4", "#2979FF", "#00BFA5", "#64DD17", "#FFEA00"),
        p(134, "Four 5", "#AA00FF", "#00E5FF", "#00E676", "#FFD600"),
        p(135, "Four 6", "#FF4081", "#7C4DFF", "#00C853", "#00B0FF"),
        p(136, "Four 7", "#FF3D00", "#FFC400", "#76FF03", "#00E5FF"),
        p(137, "Four 8", "#C51162", "#304FFE", "#00E676", "#FFD600"),
        p(138, "Four 9", "#F50057", "#651FFF", "#00BFA5", "#AEEA00"),
        p(139, "Four 10", "#D500F9", "#2979FF", "#00E5FF", "#69F0AE"),

        // CUSTOM (140..149)
        p(140, "Custom 1", "#111111", "#444444", "#888888", "#FFFFFF"),
        p(141, "Custom 2", "#1A237E", "#283593", "#3949AB", "#5C6BC0"),
        p(142, "Custom 3", "#004D40", "#00695C", "#00796B", "#26A69A"),
        p(143, "Custom 4", "#3E2723", "#4E342E", "#5D4037", "#8D6E63"),
        p(144, "Custom 5", "#263238", "#37474F", "#455A64", "#607D8B"),
        p(145, "Custom 6", "#212121", "#424242", "#616161", "#9E9E9E"),
        p(146, "Custom 7", "#311B92", "#4527A0", "#512DA8", "#673AB7"),
        p(147, "Custom 8", "#880E4F", "#AD1457", "#C2185B", "#E91E63"),
        p(148, "Custom 9", "#0D47A1", "#1565C0", "#1976D2", "#42A5F5"),
        p(149, "Custom 10", "#1B5E20", "#2E7D32", "#388E3C", "#66BB6A")
    )

    fun getAllPresets(): List<EdgePreset> = presets

    fun getPresetsByMode(mode: ColorMode): List<EdgePreset> {
        val ids = when (mode) {
            ColorMode.ONE_COLOR -> (ONE_START until ONE_START + MODE_COUNT)
            ColorMode.TWO_COLOR -> (TWO_START until TWO_START + MODE_COUNT)
            ColorMode.THREE_COLOR -> (THREE_START until THREE_START + MODE_COUNT)
            ColorMode.FOUR_COLOR -> (FOUR_START until FOUR_START + MODE_COUNT)
            ColorMode.CUSTOM -> (CUSTOM_START until CUSTOM_START + MODE_COUNT)
        }
        return ids.mapNotNull { id -> presets.firstOrNull { it.id == id } }
    }

    fun getPresetColors(index: Int): List<Int> {
        return presets.firstOrNull { it.id == index }?.colors ?: presets.first().colors
    }

    fun getPreset(index: Int): EdgePreset {
        return presets.firstOrNull { it.id == index } ?: presets.first()
    }

    fun resolveColorMode(presetId: Int, colors: List<Int>): ColorMode {
        return when (presetId) {
            in ONE_START until ONE_START + MODE_COUNT -> ColorMode.ONE_COLOR
            in TWO_START until TWO_START + MODE_COUNT -> ColorMode.TWO_COLOR
            in THREE_START until THREE_START + MODE_COUNT -> ColorMode.THREE_COLOR
            in FOUR_START until FOUR_START + MODE_COUNT -> ColorMode.FOUR_COLOR
            in CUSTOM_START until CUSTOM_START + MODE_COUNT -> ColorMode.CUSTOM
            else -> when (colors.size) {
                1 -> ColorMode.ONE_COLOR
                2 -> ColorMode.TWO_COLOR
                3 -> ColorMode.THREE_COLOR
                4 -> ColorMode.FOUR_COLOR
                else -> ColorMode.FOUR_COLOR
            }
        }
    }
}
