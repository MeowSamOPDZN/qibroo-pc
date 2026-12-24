package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.GLASS_BLUE_TINT_ALPHA
import com.example.ui.theme.GlassBlueTint
import com.example.ui.theme.LocalQibrooGlass
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow

// Provides the current non-ancestor Backdrop source recorded via Modifier.layerBackdrop(...)
val LocalQibrooBackdrop = compositionLocalOf<Backdrop?> { null }

// True while the user is actively fast-scrolling so glass temporarily lightens blur for 60fps smoothness
val LocalIsFastScrolling = compositionLocalOf { false }

/**
 * Single shared Liquid Glass material definition used identically across every surface in Qibroo:
 * - 13% frosted optical blur (13.dp)
 * - Exact 10% cool blue-ish tint
 * - Frosted opacity calibrated for crisp foreground text over busy pages & photos
 * - Thin bright Fresnel edge highlight and soft elevation shadow in both light and dark modes
 */
object QibrooGlassMaterial {
    val BLUR_RADIUS: Dp = 13.dp
    val REFRACTION_HEIGHT: Dp = 18.dp
    val REFRACTION_AMOUNT: Dp = 30.dp
    val RIM_WIDTH: Dp = 1.dp

    val BLUE_TINT: Color = GlassBlueTint.copy(alpha = GLASS_BLUE_TINT_ALPHA)

    // Live drawBackdrop frost base alphas (clearly frosted, never fighting foreground text)
    const val LIGHT_FROST_ALPHA: Float = 0.56f
    const val DARK_FROST_ALPHA: Float = 0.60f

    // Shared translucent glass surface alphas (WebView overlay, tiles/rows without extra blur pass, API < 31)
    const val LIGHT_SURFACE_ALPHA: Float = 0.80f
    const val DARK_SURFACE_ALPHA: Float = 0.80f

    val LIGHT_FROST_BASE: Color = Color(0xFFF7F9FD)
    val DARK_FROST_BASE: Color = Color(0xFF12161E)

    fun edgeRimBrush(isDark: Boolean, pressBoost: Float = 0f, glassEnabled: Boolean = true): Brush {
        if (!glassEnabled) {
            val flat = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
            return Brush.linearGradient(listOf(flat, flat))
        }
        return Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = (0.56f + pressBoost * 0.12f).coerceAtMost(0.78f)),
                    GlassBlueTint.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.34f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.98f),
                    Color(0xFFBFD7FA).copy(alpha = 0.55f),
                    Color(0xFF0D1B2A).copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.88f)
                )
            },
            start = Offset.Zero,
            end = Offset(420f, 360f)
        )
    }

    fun sheenBrush(isDark: Boolean, pressBoost: Float = 0f): Brush {
        return Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.15f + pressBoost * 0.05f),
                    Color.White.copy(alpha = 0.02f),
                    Color.White.copy(alpha = 0.06f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.44f + pressBoost * 0.06f),
                    Color.White.copy(alpha = 0.05f),
                    Color(0xFF0D1B2A).copy(alpha = 0.03f)
                )
            }
        )
    }
}

@Composable
fun QibrooMonochromeBackground(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF))
    )
}

@Composable
fun LiquidGlassContainer(
    modifier: Modifier = Modifier,
    spacing: Dp = 12.dp,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * Unified Liquid Glass surface across all Qibroo components.
 *
 * Set [useLiveBlur] = true only for screen-level floating chrome (at most one shared blur per screen).
 * Repeating tiles, cards, and settings rows keep [useLiveBlur] = false so they share the exact same
 * cool blue-tinted frosted material, edge highlight, and soft shadow with zero per-tile GPU lag.
 */
@Composable
fun GlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    backdrop: Backdrop? = LocalQibrooBackdrop.current,
    useLiveBlur: Boolean = true,
    strong: Boolean = true,
    clearEffect: Boolean = false,
    interactive: Boolean = false,
    pressed: Boolean = false,
    shadowElevation: Dp = 12.dp,
    borderWidth: Dp = QibrooGlassMaterial.RIM_WIDTH,
    cornerRadiusHint: Dp = 28.dp,
    blurRadius: Dp = QibrooGlassMaterial.BLUR_RADIUS,
    refractionHeight: Dp = QibrooGlassMaterial.REFRACTION_HEIGHT,
    refractionAmount: Dp = QibrooGlassMaterial.REFRACTION_AMOUNT,
    chromaticAberration: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalQibrooGlass.current
    val isFastScrolling = LocalIsFastScrolling.current
    val pressBoost = if (interactive) {
        val animated by animateFloatAsState(
            targetValue = if (pressed) 1f else 0f,
            animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
            label = "glass_press_boost"
        )
        animated
    } else {
        0f
    }

    val useRealBackdrop = glass.glassEnabled &&
        useLiveBlur &&
        !isFastScrolling &&
        backdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val rimBrush = remember(glass.isDark, pressBoost, glass.glassEnabled) {
        QibrooGlassMaterial.edgeRimBrush(glass.isDark, pressBoost, glass.glassEnabled)
    }
    val sheenBrush = remember(glass.isDark, pressBoost) {
        QibrooGlassMaterial.sheenBrush(glass.isDark, pressBoost)
    }

    val surfaceModifier = if (useRealBackdrop && backdrop != null) {
        modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    // Shared Liquid Glass pipeline: vibrancy -> 13% blur -> lens refraction
                    vibrancy()
                    blur(blurRadius.toPx())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lens(
                            refractionHeight = refractionHeight.toPx(),
                            refractionAmount = refractionAmount.toPx(),
                            chromaticAberration = chromaticAberration
                        )
                    }
                },
                highlight = { Highlight.Default },
                shadow = {
                    Shadow(
                        radius = shadowElevation,
                        color = glass.shadowColor
                    )
                },
                innerShadow = {
                    InnerShadow(
                        radius = 4.dp,
                        color = glass.innerBevelDark
                    )
                },
                onDrawSurface = {
                    val baseColor = if (glass.isDark) QibrooGlassMaterial.DARK_FROST_BASE else QibrooGlassMaterial.LIGHT_FROST_BASE
                    val frostAlpha = if (glass.isDark) QibrooGlassMaterial.DARK_FROST_ALPHA else QibrooGlassMaterial.LIGHT_FROST_ALPHA
                    drawRect(baseColor.copy(alpha = (frostAlpha + pressBoost * 0.06f).coerceIn(0.45f, 0.86f)))
                    // Exact 10% cool blue-ish optical tint
                    drawRect(QibrooGlassMaterial.BLUE_TINT)
                    // Subtle optical curved-glass sheen
                    drawRect(brush = sheenBrush)
                }
            )
            .border(width = borderWidth, brush = rimBrush, shape = shape)
    } else if (glass.glassEnabled) {
        // Unified frosted 10% blue-tinted glass surface (used for WebView overlay, tiles/cards, fast-scroll pause, API < 31)
        val baseColor = if (glass.isDark) QibrooGlassMaterial.DARK_FROST_BASE else QibrooGlassMaterial.LIGHT_FROST_BASE
        val surfaceAlpha = if (glass.isDark) QibrooGlassMaterial.DARK_SURFACE_ALPHA else QibrooGlassMaterial.LIGHT_SURFACE_ALPHA
        val effectiveElevation = if (isFastScrolling) (shadowElevation * 0.6f) else shadowElevation
        modifier
            .shadow(
                elevation = effectiveElevation,
                shape = shape,
                ambientColor = glass.shadowColor,
                spotColor = glass.shadowColor
            )
            .clip(shape)
            .background(baseColor.copy(alpha = (surfaceAlpha + pressBoost * 0.05f).coerceIn(0.60f, 0.92f)))
            .background(QibrooGlassMaterial.BLUE_TINT)
            .background(brush = sheenBrush)
            .border(width = borderWidth, brush = rimBrush, shape = shape)
    } else {
        // Liquid Glass OFF (or low-end device / battery saver): clean flat translucent surface, no blur
        modifier
            .shadow(
                elevation = 2.dp,
                shape = shape,
                ambientColor = glass.shadowColor,
                spotColor = glass.shadowColor
            )
            .clip(shape)
            .background(glass.barFill)
            .border(width = borderWidth, brush = rimBrush, shape = shape)
    }

    // Foreground text and icons sit above drawBackdrop so they stay razor sharp
    Box(
        modifier = surfaceModifier,
        content = content
    )
}

@Composable
fun LiquidGlassAskAiButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Ask AI"
) {
    val glass = LocalQibrooGlass.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "ask_ai_scale"
    )

    GlassContainer(
        shape = RoundedCornerShape(38.dp),
        cornerRadiusHint = 38.dp,
        useLiveBlur = false,
        interactive = true,
        pressed = isPressed,
        shadowElevation = if (isPressed) 6.dp else 14.dp,
        modifier = modifier
            .scale(scale)
            .height(62.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("new_tab_ask_ai_button")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.3.sp
                ),
                color = glass.textPrimary
            )
        }
    }
}

@Composable
fun FaviconBadge(
    faviconUrl: String,
    label: String,
    size: Dp = 28.dp,
    fallbackTint: Color = Color(0xFFDCDCE0),
    shape: Shape = CircleShape,
    monochrome: Boolean = false,
    localIconRes: Int? = null,
    darkBadge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalQibrooGlass.current
    val initial = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "Q"
    val colorFilter = remember(monochrome) {
        if (monochrome) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else null
    }
    val badgeBg = when {
        darkBadge -> Color(0xFF111116)
        localIconRes != null -> Color.White
        glass.isDark -> Color.White.copy(alpha = 0.14f)
        else -> fallbackTint.copy(alpha = 0.85f)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(badgeBg),
        contentAlignment = Alignment.Center
    ) {
        if (localIconRes != null) {
            Image(
                painter = painterResource(id = localIconRes),
                contentDescription = "$label logo",
                contentScale = if (darkBadge) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (darkBadge) Modifier.padding(4.dp) else Modifier)
            )
        } else if (faviconUrl.isNotBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(faviconUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "$label icon",
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    MonogramText(initial = initial, isDark = glass.isDark)
                },
                error = {
                    MonogramText(initial = initial, isDark = glass.isDark)
                }
            )
        } else {
            MonogramText(initial = initial, isDark = glass.isDark)
        }
    }
}

@Composable
private fun MonogramText(initial: String, isDark: Boolean) {
    Text(
        text = initial,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = if (isDark) Color.White else Color(0xFF18181B)
    )
}

@Composable
fun QibrooProgressLine(
    progress: Int,
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current
    val clamped = (progress / 100f).coerceIn(0f, 1f)
    val trackColor = if (glass.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    val barBrush = remember(glass.isDark) {
        Brush.horizontalGradient(
            colors = if (glass.isDark) {
                listOf(Color(0xFF7B93B8), Color(0xFFFFFFFF), Color(0xFFA0B4D0))
            } else {
                listOf(Color(0xFF47638E), Color(0xFF0E1726), Color(0xFF395070))
            }
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(2.5.dp)
                .background(barBrush)
        )
    }
}
