package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Liquid Glass — Graphite & Cool Silver High-Contrast Palette
val GraphitePrimary = Color(0xFF0F172A)
val GraphiteOnPrimary = Color(0xFFFFFFFF)
val GraphitePrimaryContainer = Color(0xFFD8E1EE)
val GraphiteOnPrimaryContainer = Color(0xFF0B1220)

val SlateSecondary = Color(0xFF334155)
val SlateOnSecondary = Color(0xFFFFFFFF)
val SlateSecondaryContainer = Color(0xFFE2E8F0)
val SlateOnSecondaryContainer = Color(0xFF0F172A)

val CoolSlateTertiary = Color(0xFF1E293B)
val CoolSlateOnTertiary = Color(0xFFFFFFFF)
val CoolSlateTertiaryContainer = Color(0xFFD4DFEC)
val CoolSlateOnTertiaryContainer = Color(0xFF0B1220)

// Light Surfaces — Crisp Crystal Silver with High-Contrast Obsidian Ink
val CoolAlabasterBackground = Color(0xFFE7EDF5)
val PureCardSurface = Color(0xFFF8FAFC)
val SoftNeutralSurfaceVariant = Color(0xFFE3EAF3)
val SurfaceContainerLowLight = Color(0xFFEDF2F8)
val SurfaceContainerHighLight = Color(0xFFDCE4EF)
val InkOnSurface = Color(0xFF0B1220)
val MutedInkOnSurfaceVariant = Color(0xFF3B4963)
val CrispOutline = Color(0xFF94A3B8)
val SubtleOutlineVariant = Color(0xFFCBD5E1)

// Dark Surfaces — Deep Obsidian & Smoked Graphite with Crisp Luminous White Ink
val GraphiteDarkPrimary = Color(0xFFF8FAFC)
val GraphiteDarkOnPrimary = Color(0xFF0B1220)
val GraphiteDarkPrimaryContainer = Color(0xFF28354B)
val GraphiteDarkOnPrimaryContainer = Color(0xFFF8FAFC)

val SlateDarkSecondary = Color(0xFFCBD5E1)
val SlateDarkOnSecondary = Color(0xFF0B1220)
val SlateDarkSecondaryContainer = Color(0xFF1E293B)
val SlateDarkOnSecondaryContainer = Color(0xFFF1F5F9)

val ObsidianBackground = Color(0xFF090D15)
val ObsidianSurface = Color(0xFF131A26)
val ObsidianSurfaceVariant = Color(0xFF1B2435)
val ObsidianSurfaceContainerLow = Color(0xFF161E2C)
val ObsidianSurfaceContainerHigh = Color(0xFF212B3D)
val OffWhiteOnDark = Color(0xFFF8FAFC)
val MutedSlateOnDark = Color(0xFFCBD5E1)
val DarkOutline = Color(0xFF475569)
val DarkOutlineVariant = Color(0xFF334155)

// Semantic QR & Status Colors (QR canvas and bank logo containers stay strictly opaque pure white)
val QrCanvasPureWhite = Color(0xFFFFFFFF)
val QrModulePureBlack = Color(0xFF000000)
val ErrorRed = Color(0xFFB42318)
val ErrorContainerLight = Color(0xFFFEE4E2)
val ErrorDark = Color(0xFFFDA29B)
val ErrorContainerDark = Color(0xFF7A271A)

/**
 * Optical Liquid Glass tokens tuned for crystal clarity (minimal gray tint),
 * luminous droplet keys/pills, live SDF edge refraction, and guaranteed text legibility.
 */
@Immutable
data class LiquidGlassPalette(
    val isDark: Boolean,
    val backdropBase: Color,
    val backdropOrbPrimary: Color,
    val backdropOrbSecondary: Color,
    val backdropOrbTertiary: Color,
    val backdropRibbonColor: Color,
    val cardFillTop: Color,
    val cardFillBottom: Color,
    val cardElevatedTop: Color,
    val cardElevatedBottom: Color,
    val popupCrystalFillTop: Color,
    val popupCrystalFillBottom: Color,
    val popupFallbackFillTop: Color,
    val popupFallbackFillBottom: Color,
    val heroGraphiteTop: Color,
    val heroGraphiteBottom: Color,
    val keyFillTop: Color,
    val keyFillBottom: Color,
    val keyEmphasizedTop: Color,
    val keyEmphasizedBottom: Color,
    val pillFillTop: Color,
    val pillFillBottom: Color,
    val navRefractionTint: Color,
    val navFallbackTop: Color,
    val navFallbackBottom: Color,
    val navIndicatorFill: Color,
    val navIndicatorContent: Color,
    val rimLight: Color,
    val specularRimStart: Color,
    val specularRimMid: Color,
    val specularRimEnd: Color,
    val topGlossHighlight: Color,
    val dividerColor: Color,
    val shadowAmbient: Color
)

val LightLiquidGlassPalette = LiquidGlassPalette(
    isDark = false,
    backdropBase = Color(0xFFE4ECF5),
    backdropOrbPrimary = Color(0xFFFFFFFF),
    backdropOrbSecondary = Color(0xFFBFCDE0),
    backdropOrbTertiary = Color(0xFFD0DDEC),
    backdropRibbonColor = Color(0xFF94A3B8),
    cardFillTop = Color.Transparent,
    cardFillBottom = Color.Transparent,
    cardElevatedTop = Color.Transparent,
    cardElevatedBottom = Color.Transparent,
    // Soft clear frosted glass over Android 12+ localized window blur
    popupCrystalFillTop = Color(0x66F8FBFF),
    popupCrystalFillBottom = Color(0x52EBF2FA),
    // Clean frosted fallback when Battery Saver / API < 31 disables blur
    popupFallbackFillTop = Color(0xDBF5F9FF),
    popupFallbackFillBottom = Color(0xCCE8F0FA),
    heroGraphiteTop = Color(0xD8141C2B),
    heroGraphiteBottom = Color(0xC8212D42),
    // Subtle soft glass keys & pills with delicate edge separation
    keyFillTop = Color(0x6BFFFFFF),
    keyFillBottom = Color(0x4AF2F7FF),
    keyEmphasizedTop = Color(0x80E4EEFA),
    keyEmphasizedBottom = Color(0x5CD6E4F5),
    pillFillTop = Color(0x28FFFFFF),
    pillFillBottom = Color(0x14FFFFFF),
    // Silky clear Soft Glass tint for bottom bar over diffused colors
    navRefractionTint = Color(0x54F8FBFF),
    navFallbackTop = Color(0xB8FFFFFF),
    navFallbackBottom = Color(0x9CECF3FB),
    navIndicatorFill = Color(0x6BFFFFFF),
    navIndicatorContent = Color(0xFF0284C7),
    rimLight = Color(0xF5FFFFFF),
    specularRimStart = Color(0xE6FFFFFF),
    specularRimMid = Color(0x70CBD5E1),
    specularRimEnd = Color(0x5264748B),
    topGlossHighlight = Color(0x99FFFFFF),
    dividerColor = Color(0x26334155),
    shadowAmbient = Color(0x240B1220)
)

val DarkLiquidGlassPalette = LiquidGlassPalette(
    isDark = true,
    backdropBase = Color(0xFF080C14),
    backdropOrbPrimary = Color(0xFF23324B),
    backdropOrbSecondary = Color(0xFF152033),
    backdropOrbTertiary = Color(0xFF304361),
    backdropRibbonColor = Color(0xFF64748B),
    cardFillTop = Color.Transparent,
    cardFillBottom = Color.Transparent,
    cardElevatedTop = Color.Transparent,
    cardElevatedBottom = Color.Transparent,
    // Silky smoked Soft Glass over Android 12+ localized window blur (zero milky white wash!)
    popupCrystalFillTop = Color(0x6E0B1018),
    popupCrystalFillBottom = Color(0x7D090D14),
    // Sleek smoked glass fallback when Battery Saver / API < 31 disables hardware blur
    popupFallbackFillTop = Color(0xCC0D131D),
    popupFallbackFillBottom = Color(0xD6090E17),
    heroGraphiteTop = Color.Transparent,
    heroGraphiteBottom = Color.Transparent,
    // Quiet smoked Soft Glass keys & pills matching the reference search circle & active pill
    keyFillTop = Color(0x14FFFFFF),
    keyFillBottom = Color(0x08FFFFFF),
    keyEmphasizedTop = Color(0x20FFFFFF),
    keyEmphasizedBottom = Color(0x0DFFFFFF),
    pillFillTop = Color(0x12FFFFFF),
    pillFillBottom = Color(0x06FFFFFF),
    // Silky smoked obsidian Soft Glass tint for bottom bar (lets diffused colors glow richly!)
    navRefractionTint = Color(0x660B1018),
    navFallbackTop = Color(0xB8111824),
    navFallbackBottom = Color(0xC40B101A),
    navIndicatorFill = Color(0x24FFFFFF),
    navIndicatorContent = Color(0xFF67D4FF),
    rimLight = Color(0xD9FFFFFF),
    specularRimStart = Color(0x8AFFFFFF),
    specularRimMid = Color(0x29CBD5E1),
    specularRimEnd = Color(0x4A94A3B8),
    topGlossHighlight = Color(0x2BFFFFFF),
    dividerColor = Color(0x26FFFFFF),
    shadowAmbient = Color(0x73000000)
)
