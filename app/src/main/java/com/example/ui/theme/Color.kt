package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Midnight Navy Surfaces
val MidnightBg = Color(0xFF131926)
val MidnightDeep = Color(0xFF0E1320)
val MidnightSurface = Color(0xFF1B2336)
val MidnightElevated = Color(0xFF232D44)

// Soft Glass Surfaces & Specular Borders
val GlassFillTop = Color(0xD42A354E)
val GlassFillBottom = Color(0xAE1B2336)
val GlassFillStrongTop = Color(0xEB2F3B58)
val GlassFillStrongBottom = Color(0xC9202A40)
val GlassBorderBright = Color(0x3DFFFFFF)
val GlassBorderMid = Color(0x1EFFFFFF)
val GlassBorderSubtle = Color(0x0DFFFFFF)

// Electric Cyan-to-Blue-to-Indigo Accents (inspired by attached dark glass UI reference)
val AccentCyan = Color(0xFF34C8E8)
val AccentSky = Color(0xFF38BDF8)
val AccentBlue = Color(0xFF3A82F6)
val AccentIndigo = Color(0xFF4E4AF2)
val AccentDeepGlow = Color(0xFF234B9E)

// Semantic Study Status Colors
val SuccessMint = Color(0xFF2DD4BF)
val SuccessMintContainer = Color(0x262DD4BF)
val WarningAmber = Color(0xFFFBBF24)
val WarningAmberContainer = Color(0x26FBBF24)
val MissedCoral = Color(0xFFFB7185)
val MissedCoralContainer = Color(0x26FB7185)

// Text Hierarchy
val TextPrimary = Color(0xFFF4F7FB)
val TextSecondary = Color(0xFF9FB0C8)
val TextTertiary = Color(0xFF6B7E9A)

// Reusable Brushes
val PrimaryButtonGradient = Brush.linearGradient(
    colors = listOf(AccentCyan, AccentBlue, AccentIndigo)
)

val ActivePillGradient = Brush.linearGradient(
    colors = listOf(AccentCyan, AccentIndigo)
)

val GlassCardBrush = Brush.verticalGradient(
    colors = listOf(GlassFillTop, GlassFillBottom)
)

val GlassCardStrongBrush = Brush.verticalGradient(
    colors = listOf(GlassFillStrongTop, GlassFillStrongBottom)
)

val GlassBorderBrush = Brush.linearGradient(
    colors = listOf(GlassBorderBright, GlassBorderMid, GlassBorderSubtle)
)

val HighlightCardGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF1E3A6D),
        Color(0xFF1E2B4E),
        Color(0xFF262A5C)
    )
)

val CardBackGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF16324F),
        Color(0xFF1B2744),
        Color(0xFF24244F)
    )
)

// Deck accent swatches (stored by index 0..4 in Room)
val DeckGradients = listOf(
    listOf(Color(0xFF34C8E8), Color(0xFF4E4AF2)),
    listOf(Color(0xFF38BDF8), Color(0xFF2563EB)),
    listOf(Color(0xFF2DD4BF), Color(0xFF0284C7)),
    listOf(Color(0xFF60A5FA), Color(0xFF6366F1)),
    listOf(Color(0xFF22D3EE), Color(0xFF3B82F6))
)
