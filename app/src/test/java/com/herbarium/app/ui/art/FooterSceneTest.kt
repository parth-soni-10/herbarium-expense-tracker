package com.herbarium.app.ui.art

import androidx.compose.ui.graphics.Color
import com.herbarium.app.ui.theme.ApothecaryColors
import com.herbarium.app.ui.theme.LightApothecary
import com.herbarium.app.ui.theme.NightApothecary
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class FooterSceneTest {

    private fun channel(value: Float): Double {
        val c = value.toDouble()
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun assertReadable(name: String, colors: ApothecaryColors) {
        val p = footerScenePalette(colors)
        val marks = mapOf(
            "shelf" to p.wood,
            "shelf shadow" to p.woodDark,
            "outline" to p.line,
            "herb liquid" to p.liquid,
            "stem" to p.leaf,
            "leaf" to p.leafLight,
            "blossom" to p.flower,
            "tea" to p.tea,
            "steam" to p.steam,
            "lantern" to p.lantern,
            "bottle" to p.bottle,
            "sparkle" to p.sparkle,
        )
        val weak = marks.mapNotNull { (part, color) ->
            val ratio = contrast(color, colors.background)
            if (ratio >= 3.0) null else "$part ${"%.2f".format(ratio)}:1"
        }
        assertTrue(
            "$name: these parts are under 3:1 against the background: ${weak.joinToString()}",
            weak.isEmpty(),
        )
    }

    @Test
    fun theShelfSceneReadsInDaylight() {
        assertReadable("light", LightApothecary)
    }

    @Test
    fun theShelfSceneReadsAtNight() {
        assertReadable("dark", NightApothecary)
    }
}
