package com.herbarium.app.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.herbarium.app.domain.CollectibleKind
import com.herbarium.app.ui.theme.herb
import kotlin.math.min

/**
 * Sticker-style collectible art, drawn per kind and tier. Locked items render as soft
 * silhouettes instead of bitmap placeholders, so the gallery needs zero drawable assets.
 */
@Composable
fun CollectibleArtwork(
    kind: CollectibleKind,
    tier: Int,
    unlocked: Boolean,
    modifier: Modifier = Modifier,
    artSize: Dp = 76.dp,
) {    val colors = herb
    val palette = remember(colors) { colors.stickerPalette }
    val tint = palette[tier.mod(palette.size)]
    val silhouette = colors.mutedForeground.copy(alpha = 0.45f)
    val main = if (unlocked) tint else silhouette
    val accent = if (unlocked) colors.yellow else silhouette
    val paper = if (unlocked) colors.card else colors.muted
    val outline = if (unlocked) colors.ink.copy(alpha = 0.75f) else silhouette
    Canvas(modifier.size(artSize)) {
        when (kind) {
            CollectibleKind.HERB -> drawHerbArt(main, accent, paper, outline)
            CollectibleKind.TEA -> drawTeaArt(main, accent, paper, outline)
            CollectibleKind.HAIRPIN -> drawHairpinArt(main, accent, outline)
            CollectibleKind.LANTERN -> drawLanternArt(main, accent, outline)
            CollectibleKind.OUTFIT -> drawOutfitArt(main, accent, paper, outline)
        }
        if (!unlocked) {
            // soft lock badge
            val w = size.width
            val h = size.height
            drawCircle(paper.copy(alpha = 0.9f), w * 0.15f, Offset(w * 0.82f, h * 0.82f))
            drawRoundRect(
                color = outline,
                topLeft = Offset(w * 0.755f, h * 0.79f),
                size = Size(w * 0.13f, h * 0.10f),
                cornerRadius = CornerRadius(w * 0.02f),
            )
            drawArc(
                color = outline,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.775f, h * 0.735f),
                size = Size(w * 0.09f, h * 0.10f),
                style = Stroke(w * 0.018f, cap = StrokeCap.Round),
            )
        }
    }
}

/** Short alias used by the rewards gallery. */
@Composable
fun CollectibleArt(
    kind: CollectibleKind,
    tier: Int,
    unlocked: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
) = CollectibleArtwork(
    kind = kind,
    tier = tier,
    unlocked = unlocked,
    modifier = modifier,
    artSize = size,
)

private fun DrawScope.drawHerbArt(main: Color, accent: Color, paper: Color, outline: Color) {
    val w = size.width
    val h = size.height
    val s = min(w, h)
    // pot
    drawRoundRect(
        color = Color(0xFFC97B5A),
        topLeft = Offset(w * 0.28f, h * 0.66f),
        size = Size(w * 0.44f, h * 0.22f),
        cornerRadius = CornerRadius(s * 0.05f),
    )
    drawLine(Color(0xFF8E5B36).copy(alpha = 0.5f), Offset(w * 0.31f, h * 0.71f), Offset(w * 0.69f, h * 0.71f), s * 0.018f)
    // stem
    drawLine(outline, Offset(w * 0.5f, h * 0.7f), Offset(w * 0.5f, h * 0.28f), s * 0.025f, StrokeCap.Round)
    // leaves
    drawOval(main, topLeft = Offset(w * 0.22f, h * 0.44f), size = Size(w * 0.30f, h * 0.14f))
    drawOval(main.copy(alpha = 0.8f), topLeft = Offset(w * 0.50f, h * 0.34f), size = Size(w * 0.28f, h * 0.13f))
    drawOval(main.copy(alpha = 0.9f), topLeft = Offset(w * 0.30f, h * 0.24f), size = Size(w * 0.24f, h * 0.12f))
    // flower
    drawCircle(accent, s * 0.075f, Offset(w * 0.5f, h * 0.20f))
    drawCircle(paper, s * 0.028f, Offset(w * 0.5f, h * 0.20f))
}

private fun DrawScope.drawTeaArt(main: Color, accent: Color, paper: Color, outline: Color) {
    val w = size.width
    val h = size.height
    val s = min(w, h)
    // saucer
    drawOval(main.copy(alpha = 0.35f), topLeft = Offset(w * 0.14f, h * 0.76f), size = Size(w * 0.72f, h * 0.12f))
    // body
    drawRoundRect(
        color = main,
        topLeft = Offset(w * 0.24f, h * 0.46f),
        size = Size(w * 0.48f, h * 0.34f),
        cornerRadius = CornerRadius(s * 0.14f),
    )
    // lid
    drawRoundRect(
        color = main.copy(alpha = 0.9f),
        topLeft = Offset(w * 0.33f, h * 0.40f),
        size = Size(w * 0.30f, h * 0.07f),
        cornerRadius = CornerRadius(s * 0.03f),
    )
    drawCircle(accent, s * 0.035f, Offset(w * 0.48f, h * 0.375f))
    // spout
    drawLine(main, Offset(w * 0.68f, h * 0.56f), Offset(w * 0.82f, h * 0.47f), s * 0.055f, StrokeCap.Round)
    // handle
    drawArc(
        color = main,
        startAngle = -70f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(w * 0.10f, h * 0.50f),
        size = Size(w * 0.30f, h * 0.24f),
        style = Stroke(s * 0.045f, cap = StrokeCap.Round),
    )
    // steam
    drawCircle(Color.White.copy(alpha = 0.55f), s * 0.035f, Offset(w * 0.42f, h * 0.28f))
    drawCircle(Color.White.copy(alpha = 0.4f), s * 0.05f, Offset(w * 0.50f, h * 0.20f))
    drawCircle(Color.White.copy(alpha = 0.28f), s * 0.04f, Offset(w * 0.58f, h * 0.12f))
    // label dot
    drawCircle(paper.copy(alpha = 0.8f), s * 0.06f, Offset(w * 0.48f, h * 0.63f))
    drawCircle(accent, s * 0.025f, Offset(w * 0.48f, h * 0.63f))
}

private fun DrawScope.drawHairpinArt(main: Color, accent: Color, outline: Color) {
    val w = size.width
    val h = size.height
    val s = min(w, h)
    drawLine(accent, Offset(w * 0.28f, h * 0.82f), Offset(w * 0.64f, h * 0.36f), s * 0.05f, StrokeCap.Round)
    drawCircle(accent, s * 0.035f, Offset(w * 0.28f, h * 0.82f))
    val cx = w * 0.68f
    val cy = h * 0.30f
    val petal = s * 0.10f
    drawCircle(main, petal, Offset(cx, cy - petal * 1.5f))
    drawCircle(main, petal, Offset(cx + petal * 1.4f, cy - petal * 0.4f))
    drawCircle(main, petal, Offset(cx + petal * 0.9f, cy + petal * 1.2f))
    drawCircle(main, petal, Offset(cx - petal * 0.9f, cy + petal * 1.2f))
    drawCircle(main, petal, Offset(cx - petal * 1.4f, cy - petal * 0.4f))
    drawCircle(accent, petal * 0.7f, Offset(cx, cy))
    drawCircle(outline.copy(alpha = 0.25f), petal * 0.24f, Offset(cx - petal * 0.2f, cy - petal * 0.2f))
}

private fun DrawScope.drawLanternArt(main: Color, accent: Color, outline: Color) {
    val w = size.width
    val h = size.height
    val s = min(w, h)
    // hanging string
    drawLine(outline, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h * 0.18f), s * 0.018f, StrokeCap.Round)
    // caps
    drawRoundRect(accent, topLeft = Offset(w * 0.33f, h * 0.16f), size = Size(w * 0.34f, h * 0.07f), cornerRadius = CornerRadius(s * 0.025f))
    drawRoundRect(accent, topLeft = Offset(w * 0.33f, h * 0.74f), size = Size(w * 0.34f, h * 0.07f), cornerRadius = CornerRadius(s * 0.025f))
    // body
    drawOval(main, topLeft = Offset(w * 0.20f, h * 0.20f), size = Size(w * 0.60f, h * 0.58f))
    drawOval(main.copy(alpha = 0.55f), topLeft = Offset(w * 0.28f, h * 0.26f), size = Size(w * 0.20f, h * 0.44f))
    // ribs
    drawLine(outline.copy(alpha = 0.4f), Offset(w * 0.5f, h * 0.21f), Offset(w * 0.5f, h * 0.77f), s * 0.014f)
    drawLine(outline.copy(alpha = 0.25f), Offset(w * 0.33f, h * 0.29f), Offset(w * 0.33f, h * 0.70f), s * 0.012f)
    drawLine(outline.copy(alpha = 0.25f), Offset(w * 0.67f, h * 0.29f), Offset(w * 0.67f, h * 0.70f), s * 0.012f)
    // tassel
    drawLine(accent, Offset(w * 0.5f, h * 0.81f), Offset(w * 0.5f, h * 0.90f), s * 0.02f, StrokeCap.Round)
    drawLine(accent, Offset(w * 0.44f, h * 0.90f), Offset(w * 0.56f, h * 0.90f), s * 0.02f, StrokeCap.Round)
    // glow
    drawCircle(accent.copy(alpha = 0.16f), s * 0.10f, Offset(w * 0.5f, h * 0.5f))
}

private fun DrawScope.drawOutfitArt(main: Color, accent: Color, paper: Color, outline: Color) {
    val w = size.width
    val h = size.height
    val s = min(w, h)
    // sleeves
    drawOval(main.copy(alpha = 0.9f), topLeft = Offset(w * 0.12f, h * 0.32f), size = Size(w * 0.24f, h * 0.34f))
    drawOval(main.copy(alpha = 0.9f), topLeft = Offset(w * 0.64f, h * 0.32f), size = Size(w * 0.24f, h * 0.34f))
    // robe
    drawRoundRect(
        color = main,
        topLeft = Offset(w * 0.30f, h * 0.28f),
        size = Size(w * 0.40f, h * 0.58f),
        cornerRadius = CornerRadius(s * 0.08f),
    )
    // collar
    drawLine(paper.copy(alpha = 0.9f), Offset(w * 0.42f, h * 0.30f), Offset(w * 0.5f, h * 0.40f), s * 0.035f, StrokeCap.Round)
    drawLine(paper.copy(alpha = 0.9f), Offset(w * 0.58f, h * 0.30f), Offset(w * 0.5f, h * 0.40f), s * 0.035f, StrokeCap.Round)
    // sash
    drawRoundRect(
        color = accent,
        topLeft = Offset(w * 0.30f, h * 0.53f),
        size = Size(w * 0.40f, h * 0.08f),
        cornerRadius = CornerRadius(s * 0.02f),
    )
    // hem
    drawLine(accent.copy(alpha = 0.8f), Offset(w * 0.33f, h * 0.82f), Offset(w * 0.67f, h * 0.82f), s * 0.025f, StrokeCap.Round)
    // tiny satchel
    drawCircle(paper.copy(alpha = 0.9f), s * 0.045f, Offset(w * 0.64f, h * 0.65f))
}
