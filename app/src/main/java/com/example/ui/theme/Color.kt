package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.model.ActivityCategory

// True AMOLED Obsidian Dark Palette
val AmoledBlack = Color(0xFF000000)
val ObsidianSurface = Color(0xFF0A0C10)
val CarbonContainerLow = Color(0xFF0F1218)
val CarbonContainer = Color(0xFF141820)
val CarbonContainerHigh = Color(0xFF1C212C)
val CarbonContainerHighest = Color(0xFF252B38)
val HairlineOutline = Color(0xFF262D3B)
val SubtleOutline = Color(0xFF394356)

val MintPrimary = Color(0xFF00E5B0)
val MintOnPrimary = Color(0xFF002117)
val MintContainer = Color(0xFF003B2C)
val MintOnContainer = Color(0xFF7FFFD9)

val SkySecondary = Color(0xFF38BDF8)
val SkyOnSecondary = Color(0xFF002336)
val SkyContainer = Color(0xFF0C3047)
val SkyOnContainer = Color(0xFFB8E6FE)

val AmberTertiary = Color(0xFFFBBF24)
val AmberOnTertiary = Color(0xFF2B1C00)
val AmberContainer = Color(0xFF3D2A00)
val AmberOnContainer = Color(0xFFFFE59E)

val CoralError = Color(0xFFFF5A65)
val CoralOnError = Color(0xFF3B0007)
val CoralContainer = Color(0xFF471219)
val CoralOnContainer = Color(0xFFFFD6D9)

val InkHigh = Color(0xFFF5F7FA)
val InkMuted = Color(0xFF9AA4B2)

// Crisp Alabaster Light Palette
val LightBackground = Color(0xFFF5F7FA)
val LightSurface = Color(0xFFFFFFFF)
val LightContainerLow = Color(0xFFF0F3F8)
val LightContainer = Color(0xFFFFFFFF)
val LightContainerHigh = Color(0xFFE9EEF5)
val LightContainerHighest = Color(0xFFDDE4EE)
val LightOutline = Color(0xFFD0D7E2)
val LightInk = Color(0xFF0F172A)
val LightInkMuted = Color(0xFF526071)
val LightPrimary = Color(0xFF008060)
val LightPrimaryContainer = Color(0xFFD1FAE5)
val LightOnPrimaryContainer = Color(0xFF003828)
val LightSecondary = Color(0xFF0284C7)
val LightSecondaryContainer = Color(0xFFE0F2FE)
val LightTertiary = Color(0xFFB45309)
val LightTertiaryContainer = Color(0xFFFEF3C7)
val LightError = Color(0xFFDC2626)
val LightErrorContainer = Color(0xFFFEE2E2)

fun categoryColor(category: ActivityCategory): Color = Color(category.colorHex)
