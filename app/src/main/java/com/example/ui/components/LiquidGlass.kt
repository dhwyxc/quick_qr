package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LiquidGlassTheme

enum class LiquidGlassVariant {
    Standard,
    Elevated,
    PopupCrystal,
    PopupFallback,
    HeroGraphite,
    NavCapsule
}

/**
 * Architectural Graphite & Cool Silver atmospheric backdrop with sculpted light orbs and
 * soft diagonal ribbons so Soft Glass surfaces refract depth and form cleanly.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LiquidGlassTheme.palette
    val onBackground = MaterialTheme.colorScheme.onBackground

    CompositionLocalProvider(LocalContentColor provides onBackground) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .drawWithCache {
                    val baseBrush = Brush.verticalGradient(
                        colors = listOf(
                            palette.backdropBase,
                            palette.backdropOrbSecondary.copy(alpha = if (palette.isDark) 0.58f else 0.50f),
                            palette.backdropBase
                        )
                    )
                    val topLeftOrb = Brush.radialGradient(
                        colors = listOf(
                            palette.backdropOrbPrimary.copy(alpha = if (palette.isDark) 0.85f else 0.96f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.14f, size.height * 0.10f),
                        radius = size.maxDimension * 0.52f
                    )
                    val rightPrismOrb = Brush.radialGradient(
                        colors = listOf(
                            palette.backdropOrbTertiary.copy(alpha = if (palette.isDark) 0.78f else 0.82f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.90f, size.height * 0.28f),
                        radius = size.maxDimension * 0.48f
                    )
                    val bottomOrb = Brush.radialGradient(
                        colors = listOf(
                            palette.backdropOrbPrimary.copy(alpha = if (palette.isDark) 0.60f else 0.88f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.42f, size.height * 0.86f),
                        radius = size.maxDimension * 0.58f
                    )
                    val diagonalRibbon = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette.backdropRibbonColor.copy(alpha = if (palette.isDark) 0.20f else 0.16f),
                            Color.Transparent
                        ),
                        start = Offset(0f, size.height * 0.35f),
                        end = Offset(size.width, size.height * 0.68f)
                    )

                    onDrawBehind {
                        drawRect(brush = baseBrush)
                        drawRect(brush = topLeftOrb)
                        drawRect(brush = rightPrismOrb)
                        drawRect(brush = bottomOrb)
                        drawRect(brush = diagonalRibbon)
                    }
                },
            content = content
        )
    }
}

/**
 * Soft Glass Card powered by AGSL smoked/frosted translucency and a whisper-thin tilt-reactive
 * diagonal specular hairline on Android 13+ (with smooth Canvas fallback on Android 7–12).
 * Always provides high-contrast LocalContentColor so text remains crisp and readable.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    variant: LiquidGlassVariant = LiquidGlassVariant.Standard,
    highlightedBorder: Boolean = false,
    shadowElevation: Dp = 6.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LiquidGlassTheme.palette
    val tiltLight = LocalTiltLightVector.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val cardContentColor = if (variant == LiquidGlassVariant.HeroGraphite) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val shape = RoundedCornerShape(cornerRadius)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_card_press_scale"
    )

    val (fillTop, fillBottom) = when (variant) {
        LiquidGlassVariant.Standard -> palette.cardFillTop to palette.cardFillBottom
        LiquidGlassVariant.Elevated -> palette.cardElevatedTop to palette.cardElevatedBottom
        LiquidGlassVariant.PopupCrystal -> palette.popupCrystalFillTop to palette.popupCrystalFillBottom
        LiquidGlassVariant.PopupFallback -> palette.popupFallbackFillTop to palette.popupFallbackFillBottom
        LiquidGlassVariant.HeroGraphite -> palette.heroGraphiteTop to palette.heroGraphiteBottom
        LiquidGlassVariant.NavCapsule -> palette.navFallbackTop to palette.navFallbackBottom
    }

    val isDarkSurface = palette.isDark || variant == LiquidGlassVariant.HeroGraphite
    val rimBase = if (variant == LiquidGlassVariant.HeroGraphite) Color(0xD9E8F0FA) else palette.rimLight
    val bezelDp = when (variant) {
        LiquidGlassVariant.PopupCrystal, LiquidGlassVariant.PopupFallback -> 18.dp
        else -> 14.dp
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = palette.shadowAmbient,
                spotColor = palette.shadowAmbient
            )
            .clip(shape)
            .drawBehind {
                val rPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) * 0.5f)
                val bezelPx = bezelDp.toPx().coerceAtMost(minOf(size.width, size.height) * 0.36f)
                val rimWidthPx = (if (highlightedBorder) 1.5.dp else 1.2.dp).toPx()

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val shader = LiquidGlassShaders.createSurfaceOpticsShader(
                        widthPx = size.width,
                        heightPx = size.height,
                        cornerRadiusPx = rPx,
                        bezelWidthPx = bezelPx,
                        rimWidthPx = rimWidthPx,
                        lightDir = tiltLight,
                        fillTop = fillTop,
                        fillBottom = fillBottom,
                        rimColor = rimBase,
                        accentRim = primaryColor,
                        highlightBoost = if (highlightedBorder) 0.50f else 0f,
                        isDark = isDarkSurface
                    )
                    if (shader != null) {
                        drawRect(brush = ShaderBrush(shader))
                        return@drawBehind
                    }
                }

                // Graceful Canvas Soft Glass fallback (API 24–32)
                val outline = shape.createOutline(size, layoutDirection, this)
                drawOutline(
                    outline = outline,
                    brush = Brush.verticalGradient(colors = listOf(fillTop, fillBottom))
                )
                val lightStart = Offset(
                    x = size.width * (0.5f + tiltLight.x * 0.5f),
                    y = size.height * (0.5f + tiltLight.y * 0.5f)
                )
                val lightEnd = Offset(
                    x = size.width * (0.5f - tiltLight.x * 0.5f),
                    y = size.height * (0.5f - tiltLight.y * 0.5f)
                )
                drawOutline(
                    outline = outline,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            if (highlightedBorder) primaryColor.copy(alpha = 0.78f) else palette.specularRimStart,
                            palette.specularRimMid,
                            palette.specularRimEnd
                        ),
                        start = lightStart,
                        end = lightEnd
                    ),
                    style = Stroke(width = if (highlightedBorder) 1.4.dp.toPx() else 1.dp.toPx())
                )
            }
            .then(clickModifier)
    ) {
        CompositionLocalProvider(LocalContentColor provides cardContentColor) {
            content()
        }
    }
}

/**
 * Tactile Soft Glass pill/chip with quiet smoked translucency, razor-thin diagonal specular
 * hairline rim, spring press feedback, guaranteed LocalContentColor, and >= 48.dp touch target.
 */
@Composable
fun LiquidGlassPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    cornerRadius: Dp = 16.dp,
    isCircle: Boolean = false,
    minHeight: Dp = 48.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LiquidGlassTheme.palette
    val tiltLight = LocalTiltLightVector.current
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val shape: Shape = if (isCircle) CircleShape else RoundedCornerShape(cornerRadius)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_pill_scale"
    )

    val contentColor by animateColorAsState(
        targetValue = if (selected) onPrimary else onSurface,
        label = "glass_pill_content"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = minHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .drawBehind {
                val rPx = if (isCircle) {
                    minOf(size.width, size.height) * 0.5f
                } else {
                    cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) * 0.5f)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val fillTop = if (selected) primary else palette.pillFillTop
                    val fillBottom = if (selected) primary.copy(alpha = 0.90f) else palette.pillFillBottom
                    val shader = LiquidGlassShaders.createSurfaceOpticsShader(
                        widthPx = size.width,
                        heightPx = size.height,
                        cornerRadiusPx = rPx,
                        bezelWidthPx = 10.dp.toPx(),
                        rimWidthPx = 1.1.dp.toPx(),
                        lightDir = tiltLight,
                        fillTop = fillTop,
                        fillBottom = fillBottom,
                        rimColor = if (selected) Color.White.copy(alpha = 0.55f) else palette.rimLight,
                        accentRim = primary,
                        highlightBoost = 0f,
                        isDark = palette.isDark || (selected && !palette.isDark)
                    )
                    if (shader != null) {
                        drawRect(brush = ShaderBrush(shader))
                        return@drawBehind
                    }
                }

                val outline = shape.createOutline(size, layoutDirection, this)
                val bgBrush = if (selected) {
                    Brush.verticalGradient(colors = listOf(primary, primary.copy(alpha = 0.90f)))
                } else {
                    Brush.verticalGradient(colors = listOf(palette.pillFillTop, palette.pillFillBottom))
                }
                drawOutline(outline = outline, brush = bgBrush)
                drawOutline(
                    outline = outline,
                    brush = Brush.linearGradient(
                        colors = listOf(palette.specularRimStart, palette.specularRimMid, palette.specularRimEnd)
                    ),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * Refined Soft Glass numeric keypad key with quiet smoked translucency, whisper-thin diagonal
 * specular hairline, crisp LocalContentColor, and spring press rebound.
 */
@Composable
fun LiquidGlassKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LiquidGlassTheme.palette
    val tiltLight = LocalTiltLightVector.current
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(18.dp)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_key_scale"
    )

    val topFill = if (emphasized) palette.keyEmphasizedTop else palette.keyFillTop
    val bottomFill = if (emphasized) palette.keyEmphasizedBottom else palette.keyFillBottom

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .drawBehind {
                val rPx = 18.dp.toPx().coerceAtMost(minOf(size.width, size.height) * 0.5f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val shader = LiquidGlassShaders.createSurfaceOpticsShader(
                        widthPx = size.width,
                        heightPx = size.height,
                        cornerRadiusPx = rPx,
                        bezelWidthPx = 10.dp.toPx(),
                        rimWidthPx = 1.1.dp.toPx(),
                        lightDir = tiltLight,
                        fillTop = topFill,
                        fillBottom = bottomFill,
                        rimColor = palette.rimLight,
                        accentRim = primary,
                        highlightBoost = 0f,
                        isDark = palette.isDark
                    )
                    if (shader != null) {
                        drawRect(brush = ShaderBrush(shader))
                        return@drawBehind
                    }
                }

                val outline = shape.createOutline(size, layoutDirection, this)
                drawOutline(outline = outline, brush = Brush.verticalGradient(colors = listOf(topFill, bottomFill)))
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.topGlossHighlight.copy(alpha = if (palette.isDark) 0.14f else 0.65f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = (size.height * 0.42f).coerceAtLeast(1f)
                    ),
                    topLeft = Offset(2f, 1.5f),
                    size = Size((size.width - 4f).coerceAtLeast(0f), (size.height * 0.42f).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                )
                drawOutline(
                    outline = outline,
                    brush = Brush.linearGradient(
                        colors = listOf(palette.specularRimStart, palette.specularRimMid, palette.specularRimEnd)
                    ),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides onSurface) {
            content()
        }
    }
}

/**
 * Small frosted Soft Glass icon badge for section headers & empty states.
 */
@Composable
fun LiquidGlassIconBadge(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    shape: Shape = CircleShape,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LiquidGlassTheme.palette
    val onSurface = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .drawWithCache {
                val outline = shape.createOutline(size = this.size, layoutDirection = layoutDirection, density = this)
                val fillBrush = Brush.verticalGradient(colors = listOf(palette.pillFillTop, palette.pillFillBottom))
                val rimBrush = Brush.linearGradient(
                    colors = listOf(palette.specularRimStart, palette.specularRimMid, palette.specularRimEnd),
                    start = Offset.Zero,
                    end = Offset(this.size.width, this.size.height)
                )
                val strokePx = 1.dp.toPx()
                onDrawWithContent {
                    drawOutline(outline = outline, brush = fillBrush)
                    drawContent()
                    drawOutline(outline = outline, brush = rimBrush, style = Stroke(width = strokePx))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides onSurface) {
            content()
        }
    }
}

data class FloatingNavItem(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Soft Glass Floating Capsule Navigation Bar modeled after modern iOS smoked liquid glass:
 *  - Smooth 11dp optical Gaussian diffusion + gentle SDF convex edge refraction (ZERO RGB rainbow)
 *  - Silky smoked dark translucency letting scrolling colors glow softly through the glass
 *  - Whisper-thin diagonal specular hairline + smoked active pill with Ice Blue (#67D4FF) accent
 */
@Composable
fun FloatingLiquidNavBar(
    items: List<FloatingNavItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    backdropLayer: GraphicsLayer?,
    modifier: Modifier = Modifier
) {
    val palette = LiquidGlassTheme.palette
    val tiltLight = LocalTiltLightVector.current
    val density = LocalDensity.current
    val capsuleShape = RoundedCornerShape(32.dp)

    var capsulePosInRoot by remember { mutableStateOf(Offset.Zero) }
    var capsuleSize by remember { mutableStateOf(IntSize.Zero) }

    val cornerPx = with(density) { 32.dp.toPx() }
    val bezelPx = with(density) { 22.dp.toPx() }
    val refractionPx = with(density) { 16.dp.toPx() }
    val rimWidthPx = with(density) { 1.25.dp.toPx() }
    val blurPx = with(density) { 11.dp.toPx() }

    val canUseLiveRefraction = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        backdropLayer != null &&
        capsuleSize.width > 0 &&
        capsuleSize.height > 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = capsuleShape,
                    ambientColor = palette.shadowAmbient,
                    spotColor = palette.shadowAmbient
                )
                .clip(capsuleShape)
                .onGloballyPositioned { coords ->
                    capsulePosInRoot = coords.positionInRoot()
                }
                .onSizeChanged { newSize ->
                    capsuleSize = newSize
                }
        ) {
            // Layer 1: Live Soft Glass GPU backdrop diffusion + gentle SDF edge refraction (API 33+)
            if (canUseLiveRefraction && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val effect = remember(
                    capsuleSize,
                    tiltLight,
                    palette.isDark,
                    palette.navRefractionTint,
                    palette.rimLight
                ) {
                    LiquidGlassShaders.createBackdropRefractionRenderEffect(
                        widthPx = capsuleSize.width.toFloat(),
                        heightPx = capsuleSize.height.toFloat(),
                        cornerRadiusPx = cornerPx,
                        bezelWidthPx = bezelPx,
                        refractionStrengthPx = refractionPx,
                        rimWidthPx = rimWidthPx,
                        blurRadiusPx = blurPx,
                        lightDir = tiltLight,
                        tintColor = palette.navRefractionTint,
                        rimColor = palette.rimLight,
                        isDark = palette.isDark
                    )
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            renderEffect = effect
                            clip = true
                            shape = capsuleShape
                        }
                        .drawBehind {
                            translate(left = -capsulePosInRoot.x, top = -capsulePosInRoot.y) {
                                drawLayer(backdropLayer!!)
                            }
                        }
                )
            } else {
                LiquidGlassCard(
                    modifier = Modifier.matchParentSize(),
                    cornerRadius = 32.dp,
                    variant = LiquidGlassVariant.NavCapsule,
                    shadowElevation = 0.dp
                ) {}
            }

            // Layer 2: Navigation items with delicate smoked-glass active pill & Ice Blue accent
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = item.id == selectedId
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (isPressed) 0.94f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "nav_item_scale_${item.id}"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) {
                            palette.navIndicatorContent
                        } else if (palette.isDark) {
                            Color(0xE6F1F5F9)
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                        },
                        label = "nav_item_tint_${item.id}"
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) palette.navIndicatorFill else Color.Transparent,
                        label = "nav_item_pill_${item.id}"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(RoundedCornerShape(26.dp))
                            .drawWithCache {
                                val corner = 26.dp.toPx()
                                val strokePx = 1.dp.toPx()
                                val rimBrush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (palette.isDark) 0.42f else 0.85f),
                                        Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.24f),
                                        Color.White.copy(alpha = if (palette.isDark) 0.24f else 0.48f)
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                )
                                onDrawBehind {
                                    if (pillColor.alpha > 0.01f) {
                                        drawRoundRect(
                                            color = pillColor,
                                            cornerRadius = CornerRadius(corner, corner)
                                        )
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.34f),
                                                    Color.Transparent
                                                ),
                                                startY = 0f,
                                                endY = size.height * 0.48f
                                            ),
                                            cornerRadius = CornerRadius(corner, corner)
                                        )
                                        drawRoundRect(
                                            brush = rimBrush,
                                            cornerRadius = CornerRadius(corner, corner),
                                            style = Stroke(width = strokePx)
                                        )
                                    }
                                }
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(),
                                onClick = { onSelect(item.id) }
                            )
                            .padding(vertical = 6.dp, horizontal = 8.dp)
                            .testTag(item.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
