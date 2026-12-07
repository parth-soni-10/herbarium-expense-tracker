package com.herbarium.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Design tokens for the Apothecary design system, mapped from the shadcn/ui token set
 * onto an imperial-palace herb-apothecary palette.
 */
@Immutable
data class ApothecaryColors(
    val background: Color,
    val foreground: Color,
    val card: Color,
    val cardForeground: Color,
    val popover: Color,
    val popoverForeground: Color,
    val primary: Color,
    val primaryForeground: Color,
    val secondary: Color,
    val secondaryForeground: Color,
    val muted: Color,
    val mutedForeground: Color,
    val accent: Color,
    val accentForeground: Color,
    val destructive: Color,
    val destructiveForeground: Color,
    val border: Color,
    val input: Color,
    val ring: Color,
    // Decorative sticker palette
    val pink: Color,
    val jade: Color,
    val orange: Color,
    val lavender: Color,
    val yellow: Color,
    val teal: Color,
    val ink: Color,
    val paper: Color,
    val glow: Color,
    val success: Color,
    val warning: Color,
    val isDark: Boolean,
) {
    /** Rotating palette for category drawers, charts and confetti. */
    val stickerPalette: List<Color>
        get() = listOf(pink, jade, orange, lavender, yellow, teal, primary, accent)
}

val LightApothecary = ApothecaryColors(
    background = Color(0xFFFBF4E6),
    foreground = Color(0xFF3A2A33),
    card = Color(0xFFFFFDF8),
    cardForeground = Color(0xFF3A2A33),
    popover = Color(0xFFFFFDF8),
    popoverForeground = Color(0xFF3A2A33),
    primary = Color(0xFF3E8E78),
    primaryForeground = Color(0xFFFFFDF8),
    secondary = Color(0xFFF6DEE4),
    secondaryForeground = Color(0xFF6B3D4A),
    muted = Color(0xFFF1E7D7),
    mutedForeground = Color(0xFF8C7A6E),
    accent = Color(0xFFF2A06B),
    accentForeground = Color(0xFF4A2414),
    destructive = Color(0xFFD65B5B),
    destructiveForeground = Color(0xFFFFFDF8),
    border = Color(0xFFE7DBC8),
    input = Color(0xFFF7EFE1),
    ring = Color(0xFF3E8E78),
    pink = Color(0xFFEF9DB2),
    jade = Color(0xFF3E8E78),
    orange = Color(0xFFF2A06B),
    lavender = Color(0xFFB9A6E0),
    yellow = Color(0xFFF5C96B),
    teal = Color(0xFF4FB3B0),
    ink = Color(0xFF3A2A33),
    paper = Color(0xFFFFFDF8),
    glow = Color(0xFFFFE0B0),
    success = Color(0xFF4C9A6A),
    warning = Color(0xFFE9A23B),
    isDark = false,
)

val NightApothecary = ApothecaryColors(
    background = Color(0xFF17131A),
    foreground = Color(0xFFF6EBDD),
    card = Color(0xFF241E26),
    cardForeground = Color(0xFFF6EBDD),
    popover = Color(0xFF2A232C),
    popoverForeground = Color(0xFFF6EBDD),
    primary = Color(0xFF6FC3AA),
    primaryForeground = Color(0xFF10231D),
    secondary = Color(0xFF3B2C35),
    secondaryForeground = Color(0xFFF3D9E0),
    muted = Color(0xFF2C2530),
    mutedForeground = Color(0xFFB6A79B),
    accent = Color(0xFFF2A06B),
    accentForeground = Color(0xFF2A1509),
    destructive = Color(0xFFE07272),
    destructiveForeground = Color(0xFF1E0F0F),
    border = Color(0xFF3B323C),
    input = Color(0xFF2A232C),
    ring = Color(0xFF6FC3AA),
    pink = Color(0xFFE79AAF),
    jade = Color(0xFF6FC3AA),
    orange = Color(0xFFF2A06B),
    lavender = Color(0xFFC4B2EA),
    yellow = Color(0xFFF3CD7A),
    teal = Color(0xFF67C2BF),
    ink = Color(0xFFF6EBDD),
    paper = Color(0xFF241E26),
    glow = Color(0xFF56402A),
    success = Color(0xFF7CC796),
    warning = Color(0xFFF0BC64),
    isDark = true,
)

object HerbSpacing {
    val xs = 4
    val sm = 8
    val md = 12
    val lg = 16
    val xl = 24
    val xxl = 32
}

object HerbRadius {
    val sm = 8
    val md = 14
    val lg = 20
    val xl = 26
    val pill = 999
}
