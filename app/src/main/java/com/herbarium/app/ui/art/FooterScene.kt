package com.herbarium.app.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.herbarium.app.ui.theme.ApothecaryColors
import com.herbarium.app.ui.theme.herb

/**
 * Colours for the footer scene, taken from the current theme tokens and nudged so the
 * same little shelf reads clearly on the cream day palette and the dark night one.
 */
data class FooterScenePalette(
    val wood: Color,
    val woodDark: Color,
    val glass: Color,
    val line: Color,
    val liquid: Color,
    val leaf: Color,
    val leafLight: Color,
    val flower: Color,
    val cup: Color,
    val tea: Color,
    val steam: Color,
    val lantern: Color,
    val lanternGlow: Color,
    val bottle: Color,
    val sparkle: Color,
)

fun footerScenePalette(colors: ApothecaryColors): FooterScenePalette {
    val dark = colors.isDark
    return FooterScenePalette(
        wood = lerp(colors.accent, colors.foreground, if (dark) 0.18f else 0.44f),
        woodDark = lerp(colors.accent, colors.foreground, if (dark) 0.34f else 0.60f),
        glass = lerp(colors.card, colors.background, if (dark) 0.16f else 0.08f),
        line = if (dark) lerp(colors.mutedForeground, colors.card, 0.18f) else colors.mutedForeground,
        liquid = lerp(colors.jade, colors.foreground, if (dark) 0f else 0.08f),
        leaf = lerp(colors.success, colors.foreground, if (dark) 0f else 0.10f),
        leafLight = if (dark) lerp(colors.success, colors.yellow, 0.28f) else colors.success,
        flower = lerp(colors.pink, colors.destructive, if (dark) 0.10f else 0.85f),
        cup = lerp(colors.card, colors.background, if (dark) 0.06f else 0.02f),
        tea = lerp(colors.accent, colors.foreground, if (dark) 0.14f else 0.36f),
        steam = lerp(colors.mutedForeground, colors.foreground, if (dark) 0.16f else 0.12f),
        lantern = if (dark) {
            lerp(colors.yellow, colors.accent, 0.18f)
        } else {
            lerp(lerp(colors.yellow, colors.accent, 0.50f), colors.foreground, 0.34f)
        },
        lanternGlow = if (dark) {
            colors.yellow.copy(alpha = 0.18f)
        } else {
            colors.accent.copy(alpha = 0.15f)
        },
        bottle = lerp(colors.lavender, colors.foreground, if (dark) 0.04f else 0.30f),
        sparkle = if (dark) colors.yellow else colors.primary,
    )
}

/**
 * A quiet apothecary shelf for the foot of the home page: a medicine jar, a potted
 * sprig, a steaming cup, a paper lantern and a small bottle. Drawn with a handful of
 * primitives in the theme palette, so it stays light and calm in both themes.
 */
@Composable
fun HerbFooterScene(modifier: Modifier = Modifier) {
    val palette = footerScenePalette(herb)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(124.dp),
    ) {
        drawFooterScene(palette)
    }
}

private fun DrawScope.drawFooterScene(p: FooterScenePalette) {
    val w = size.width
    val h = size.height
    val left = w * 0.06f
    val span = w * 0.88f
    val shelfY = h * 0.80f
    val stroke = (h * 0.013f).coerceAtLeast(1.2f)
    fun xAt(fraction: Float) = left + span * fraction

    // Soft evening glow behind the lantern.
    drawCircle(p.lanternGlow, radius = h * 0.50f, center = Offset(xAt(0.68f), h * 0.46f))

    // Floating sparkles, a little pollen in the air.
    drawSparkle(Offset(xAt(0.06f), h * 0.30f), h * 0.040f, p.sparkle)
    drawSparkle(Offset(xAt(0.93f), h * 0.20f), h * 0.032f, p.sparkle)
    drawSparkle(Offset(xAt(0.42f), h * 0.10f), h * 0.024f, p.sparkle.copy(alpha = 0.75f))
    drawCircle(p.sparkle.copy(alpha = 0.45f), h * 0.012f, Offset(xAt(0.24f), h * 0.14f))
    drawCircle(p.sparkle.copy(alpha = 0.40f), h * 0.010f, Offset(xAt(0.80f), h * 0.08f))

    // The wooden shelf and its soft shadow.
    drawRoundRect(
        color = p.wood,
        topLeft = Offset(left, shelfY),
        size = Size(span, h * 0.060f),
        cornerRadius = CornerRadius(h * 0.030f),
    )
    drawRoundRect(
        color = p.woodDark,
        topLeft = Offset(left + span * 0.03f, shelfY + h * 0.066f),
        size = Size(span * 0.94f, h * 0.020f),
        cornerRadius = CornerRadius(h * 0.010f),
    )

    drawMedicineJar(
        cx = xAt(0.13f),
        bodyW = span * 0.105f,
        bodyH = h * 0.40f,
        shelfY = shelfY,
        stroke = stroke,
        p = p,
    )
    drawPottedHerb(
        cx = xAt(0.31f),
        potW = span * 0.090f,
        potH = h * 0.155f,
        plantH = h * 0.27f,
        shelfY = shelfY,
        stroke = stroke,
        p = p,
    )
    drawTeacup(
        cx = xAt(0.50f),
        cupW = span * 0.115f,
        cupH = h * 0.205f,
        shelfY = shelfY,
        stroke = stroke,
        p = p,
    )
    drawLantern(
        cx = xAt(0.69f),
        bodyW = span * 0.105f,
        bodyH = h * 0.34f,
        shelfY = shelfY,
        stroke = stroke,
        p = p,
    )
    drawBottle(
        cx = xAt(0.86f),
        bodyW = span * 0.066f,
        bodyH = h * 0.23f,
        shelfY = shelfY,
        stroke = stroke,
        p = p,
    )
}

private fun DrawScope.drawMedicineJar(
    cx: Float,
    bodyW: Float,
    bodyH: Float,
    shelfY: Float,
    stroke: Float,
    p: FooterScenePalette,
) {
    val top = shelfY - bodyH
    val left = cx - bodyW / 2f
    val radius = CornerRadius(bodyW * 0.24f)

    // cork and neck
    drawRoundRect(
        color = p.wood,
        topLeft = Offset(cx - bodyW * 0.26f, top - bodyH * 0.11f),
        size = Size(bodyW * 0.52f, bodyH * 0.15f),
        cornerRadius = CornerRadius(bodyW * 0.08f),
    )
    // glass body
    drawRoundRect(
        color = p.glass,
        topLeft = Offset(left, top),
        size = Size(bodyW, bodyH),
        cornerRadius = radius,
    )
    // herb liquid, filling a little over half the jar
    drawRoundRect(
        color = p.liquid.copy(alpha = 0.72f),
        topLeft = Offset(left + stroke, top + bodyH * 0.42f),
        size = Size(bodyW - stroke * 2f, bodyH * 0.58f - stroke),
        cornerRadius = CornerRadius(bodyW * 0.18f),
    )
    // glass shine
    drawLine(
        color = Color.White.copy(alpha = 0.45f),
        start = Offset(left + bodyW * 0.22f, top + bodyH * 0.20f),
        end = Offset(left + bodyW * 0.22f, top + bodyH * 0.52f),
        strokeWidth = stroke * 0.9f,
        cap = StrokeCap.Round,
    )
    // paper label
    drawRoundRect(
        color = p.cup,
        topLeft = Offset(cx - bodyW * 0.29f, top + bodyH * 0.60f),
        size = Size(bodyW * 0.58f, bodyH * 0.20f),
        cornerRadius = CornerRadius(bodyW * 0.07f),
    )
    drawLine(
        color = p.tea,
        start = Offset(cx - bodyW * 0.18f, top + bodyH * 0.68f),
        end = Offset(cx + bodyW * 0.18f, top + bodyH * 0.68f),
        strokeWidth = stroke * 0.8f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = p.tea.copy(alpha = 0.6f),
        start = Offset(cx - bodyW * 0.11f, top + bodyH * 0.73f),
        end = Offset(cx + bodyW * 0.11f, top + bodyH * 0.73f),
        strokeWidth = stroke * 0.7f,
        cap = StrokeCap.Round,
    )
    // outline
    drawRoundRect(
        color = p.line,
        topLeft = Offset(left, top),
        size = Size(bodyW, bodyH),
        cornerRadius = radius,
        style = Stroke(width = stroke * 1.25f),
    )
    // neck rim
    drawLine(
        color = p.line,
        start = Offset(cx - bodyW * 0.30f, top + bodyH * 0.02f),
        end = Offset(cx + bodyW * 0.30f, top + bodyH * 0.02f),
        strokeWidth = stroke * 1.4f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawPottedHerb(
    cx: Float,
    potW: Float,
    potH: Float,
    plantH: Float,
    shelfY: Float,
    stroke: Float,
    p: FooterScenePalette,
) {
    val potTop = shelfY - potH
    val potLeft = cx - potW / 2f

    // pot body and rim
    drawRoundRect(
        color = p.tea,
        topLeft = Offset(potLeft, potTop),
        size = Size(potW, potH),
        cornerRadius = CornerRadius(potW * 0.16f),
    )
    drawRoundRect(
        color = p.wood,
        topLeft = Offset(cx - potW * 0.58f, potTop - potH * 0.10f),
        size = Size(potW * 1.16f, potH * 0.22f),
        cornerRadius = CornerRadius(potH * 0.10f),
    )

    // stems and leaves
    val baseY = potTop - potH * 0.06f
    val leftTop = Offset(cx - potW * 0.16f, baseY - plantH * 0.78f)
    val rightTop = Offset(cx + potW * 0.20f, baseY - plantH)
    drawLine(p.leaf, Offset(cx, baseY), leftTop, stroke * 1.3f, StrokeCap.Round)
    drawLine(p.leaf, Offset(cx, baseY), rightTop, stroke * 1.3f, StrokeCap.Round)

    drawLeaf(Offset(cx - potW * 0.34f, baseY - plantH * 0.36f), potW * 0.46f, -34f, p.leaf)
    drawLeaf(Offset(cx + potW * 0.30f, baseY - plantH * 0.44f), potW * 0.44f, 32f, p.leafLight)
    drawLeaf(Offset(cx - potW * 0.12f, baseY - plantH * 0.68f), potW * 0.40f, -58f, p.leafLight)
    drawLeaf(Offset(cx + potW * 0.26f, baseY - plantH * 0.78f), potW * 0.40f, 52f, p.leaf)

    // a small blossom at the tip
    val petal = potW * 0.13f
    drawCircle(p.flower, petal, Offset(rightTop.x, rightTop.y - petal * 0.4f))
    drawCircle(p.flower, petal, Offset(rightTop.x - petal * 1.3f, rightTop.y - petal * 0.1f))
    drawCircle(p.flower, petal, Offset(rightTop.x + petal * 1.3f, rightTop.y - petal * 0.1f))
    drawCircle(p.flower, petal, Offset(rightTop.x, rightTop.y + petal * 1.2f))
    drawCircle(p.lantern, petal * 0.85f, Offset(rightTop.x, rightTop.y + petal * 0.35f))
}

private fun DrawScope.drawLeaf(center: Offset, length: Float, angle: Float, color: Color) {
    rotate(degrees = angle, pivot = center) {
        drawOval(
            color = color,
            topLeft = Offset(center.x - length / 2f, center.y - length * 0.20f),
            size = Size(length, length * 0.40f),
        )
    }
}

private fun DrawScope.drawTeacup(
    cx: Float,
    cupW: Float,
    cupH: Float,
    shelfY: Float,
    stroke: Float,
    p: FooterScenePalette,
) {
    val saucerH = cupH * 0.14f
    // saucer
    drawRoundRect(
        color = p.wood,
        topLeft = Offset(cx - cupW * 0.80f, shelfY - saucerH),
        size = Size(cupW * 1.60f, saucerH),
        cornerRadius = CornerRadius(saucerH * 0.5f),
    )

    val top = shelfY - saucerH - cupH
    val left = cx - cupW / 2f

    // handle
    drawArc(
        color = p.line,
        startAngle = -65f,
        sweepAngle = 230f,
        useCenter = false,
        topLeft = Offset(cx + cupW * 0.24f, top + cupH * 0.22f),
        size = Size(cupW * 0.42f, cupH * 0.44f),
        style = Stroke(width = stroke * 1.5f, cap = StrokeCap.Round),
    )
    // cup
    drawRoundRect(
        color = p.cup,
        topLeft = Offset(left, top),
        size = Size(cupW, cupH),
        cornerRadius = CornerRadius(cupW * 0.26f),
    )
    // tea
    drawOval(
        color = p.tea,
        topLeft = Offset(left + cupW * 0.13f, top + cupH * 0.11f),
        size = Size(cupW * 0.74f, cupH * 0.20f),
    )
    drawRoundRect(
        color = p.line,
        topLeft = Offset(left, top),
        size = Size(cupW, cupH),
        cornerRadius = CornerRadius(cupW * 0.26f),
        style = Stroke(width = stroke * 1.25f),
    )

    // steam, two soft ribbons
    val steamColor = p.steam
    val path = Path().apply {
        moveTo(cx - cupW * 0.16f, top - cupH * 0.06f)
        cubicTo(
            cx - cupW * 0.42f, top - cupH * 0.24f,
            cx + cupW * 0.06f, top - cupH * 0.36f,
            cx - cupW * 0.10f, top - cupH * 0.60f,
        )
    }
    drawPath(path, steamColor, style = Stroke(width = stroke * 1.25f, cap = StrokeCap.Round))
    val path2 = Path().apply {
        moveTo(cx + cupW * 0.22f, top - cupH * 0.12f)
        cubicTo(
            cx + cupW * 0.42f, top - cupH * 0.26f,
            cx + cupW * 0.08f, top - cupH * 0.40f,
            cx + cupW * 0.20f, top - cupH * 0.56f,
        )
    }
    drawPath(path2, steamColor.copy(alpha = 0.65f), style = Stroke(width = stroke, cap = StrokeCap.Round))
}

private fun DrawScope.drawLantern(
    cx: Float,
    bodyW: Float,
    bodyH: Float,
    shelfY: Float,
    stroke: Float,
    p: FooterScenePalette,
) {
    val capH = bodyH * 0.14f
    val bottom = shelfY - capH * 0.55f
    val top = bottom - bodyH
    val left = cx - bodyW / 2f
    val radius = CornerRadius(bodyW * 0.40f)

    // inner warm glow
    drawCircle(
        color = p.lantern.copy(alpha = 0.30f),
        radius = bodyW * 0.78f,
        center = Offset(cx, top + bodyH * 0.52f),
    )
    // paper body
    drawRoundRect(
        color = p.lantern,
        topLeft = Offset(left, top),
        size = Size(bodyW, bodyH),
        cornerRadius = radius,
    )
    // ribs
    val rib = p.woodDark.copy(alpha = 0.45f)
    val ribLeft = Path().apply {
        moveTo(cx - bodyW * 0.10f, top + bodyH * 0.10f)
        cubicTo(
            cx - bodyW * 0.42f, top + bodyH * 0.34f,
            cx - bodyW * 0.42f, top + bodyH * 0.66f,
            cx - bodyW * 0.10f, top + bodyH * 0.90f,
        )
    }
    val ribRight = Path().apply {
        moveTo(cx + bodyW * 0.10f, top + bodyH * 0.10f)
        cubicTo(
            cx + bodyW * 0.42f, top + bodyH * 0.34f,
            cx + bodyW * 0.42f, top + bodyH * 0.66f,
            cx + bodyW * 0.10f, top + bodyH * 0.90f,
        )
    }
    drawPath(ribLeft, rib, style = Stroke(width = stroke * 0.9f, cap = StrokeCap.Round))
    drawPath(ribRight, rib, style = Stroke(width = stroke * 0.9f, cap = StrokeCap.Round))
    // little flame
    drawCircle(
        color = Color(0xFFFFF3D6),
        radius = bodyW * 0.13f,
        center = Offset(cx, top + bodyH * 0.52f),
    )
    // outline
    drawRoundRect(
        color = p.woodDark,
        topLeft = Offset(left, top),
        size = Size(bodyW, bodyH),
        cornerRadius = radius,
        style = Stroke(width = stroke * 1.3f),
    )
    // caps
    drawRoundRect(
        color = p.woodDark,
        topLeft = Offset(cx - bodyW * 0.32f, top - capH * 0.45f),
        size = Size(bodyW * 0.64f, capH),
        cornerRadius = CornerRadius(capH * 0.35f),
    )
    drawRoundRect(
        color = p.woodDark,
        topLeft = Offset(cx - bodyW * 0.32f, bottom - capH * 0.55f),
        size = Size(bodyW * 0.64f, capH),
        cornerRadius = CornerRadius(capH * 0.35f),
    )
    // hook loop on top
    drawArc(
        color = p.woodDark,
        startAngle = 190f,
        sweepAngle = 160f,
        useCenter = false,
        topLeft = Offset(cx - bodyW * 0.16f, top - capH * 1.35f),
        size = Size(bodyW * 0.32f, capH * 1.1f),
        style = Stroke(width = stroke * 1.1f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawBottle(
    cx: Float,
    bodyW: Float,
    bodyH: Float,
    shelfY: Float,
    stroke: Float,
    p: FooterScenePalette,
) {
    val top = shelfY - bodyH
    val left = cx - bodyW / 2f
    val radius = CornerRadius(bodyW * 0.22f)

    // cork
    drawRoundRect(
        color = p.wood,
        topLeft = Offset(cx - bodyW * 0.20f, top - bodyH * 0.10f),
        size = Size(bodyW * 0.40f, bodyH * 0.14f),
        cornerRadius = CornerRadius(bodyW * 0.06f),
    )
    // glass
    drawRoundRect(
        color = p.bottle.copy(alpha = 0.78f),
        topLeft = Offset(left, top),
        size = Size(bodyW, bodyH),
        cornerRadius = radius,
    )
    drawLine(
        color = Color.White.copy(alpha = 0.35f),
        start = Offset(left + bodyW * 0.26f, top + bodyH * 0.24f),
        end = Offset(left + bodyW * 0.26f, top + bodyH * 0.62f),
        strokeWidth = stroke * 0.8f,
        cap = StrokeCap.Round,
    )
    drawRoundRect(
        color = p.line,
        topLeft = Offset(left, top),
        size = Size(bodyW, bodyH),
        cornerRadius = radius,
        style = Stroke(width = stroke * 1.2f),
    )
    // tiny label line
    drawLine(
        color = p.cup,
        start = Offset(cx - bodyW * 0.22f, top + bodyH * 0.62f),
        end = Offset(cx + bodyW * 0.22f, top + bodyH * 0.62f),
        strokeWidth = stroke * 0.9f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawSparkle(center: Offset, r: Float, color: Color) {
    drawLine(
        color = color,
        start = Offset(center.x, center.y - r),
        end = Offset(center.x, center.y + r),
        strokeWidth = r * 0.34f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = color,
        start = Offset(center.x - r, center.y),
        end = Offset(center.x + r, center.y),
        strokeWidth = r * 0.34f,
        cap = StrokeCap.Round,
    )
    drawCircle(color, r * 0.26f, center)
}
