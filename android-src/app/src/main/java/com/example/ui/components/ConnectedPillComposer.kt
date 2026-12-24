package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalQibrooGlass
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.runtimeShaderEffect
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.acos
import kotlin.math.max
import kotlin.math.sqrt

// Exact mathematical geometry shared by the Compose Path and the API 33+ AGSL refraction shader
private data class ConnectedPillMetrics(
    val valid: Boolean,
    val radius: Float,
    val c1x: Float,
    val c2x: Float,
    val xMid: Float,
    val dx: Float,
    val dy: Float,
    val rNeck: Float,
    val thetaDeg: Float
)

private fun computeConnectedPillMetrics(
    width: Float,
    height: Float,
    neckGapPx: Float,
    neckRadiusPx: Float
): ConnectedPillMetrics {
    val r = height * 0.5f
    val maxGap = (width - height * 2.2f).coerceAtLeast(0f)
    val gap = neckGapPx.coerceAtMost(maxGap)
    val dx = r + gap * 0.5f
    val rNeck = neckRadiusPx.coerceAtLeast(gap * 0.5f + 2f)
    val dySq = (r + rNeck) * (r + rNeck) - dx * dx
    val dy = sqrt(max(dySq, 1f))
    val c2x = width - r
    val c1x = c2x - 2f * dx
    val xMid = (c1x + c2x) * 0.5f
    val cosTheta = (dx / (r + rNeck)).coerceIn(-1f, 1f)
    val thetaDeg = Math.toDegrees(acos(cosTheta.toDouble())).toFloat()
    val valid = width > height * 2.15f && c1x > r + 4f && gap > 1f && dy > 2f
    return ConnectedPillMetrics(
        valid = valid,
        radius = r,
        c1x = c1x,
        c2x = c2x,
        xMid = xMid,
        dx = dx,
        dy = dy,
        rNeck = rNeck,
        thetaDeg = thetaDeg
    )
}

private fun buildConnectedPillPath(
    size: Size,
    neckGapPx: Float,
    neckRadiusPx: Float
): Path {
    val path = Path()
    val w = size.width
    val h = size.height
    val m = computeConnectedPillMetrics(w, h, neckGapPx, neckRadiusPx)

    if (!m.valid) {
        val r = h * 0.5f
        path.addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = 0f,
                top = 0f,
                right = w,
                bottom = h,
                radiusX = r,
                radiusY = r
            )
        )
        return path
    }

    val r = m.radius
    val c1x = m.c1x
    val c2x = m.c2x
    val xMid = m.xMid
    val dy = m.dy
    val rNeck = m.rNeck
    val theta = m.thetaDeg
    val sweepCapEdge = 90f - theta
    val sweepNeck = 180f - 2f * theta
    val sweepRightCircle = 360f - 2f * theta

    val leftRightCapRect = Rect(c1x - r, 0f, c1x + r, h)
    val topBridgeRect = Rect(xMid - rNeck, r - dy - rNeck, xMid + rNeck, r - dy + rNeck)
    val rightCircleRect = Rect(c2x - r, 0f, c2x + r, h)
    val botBridgeRect = Rect(xMid - rNeck, r + dy - rNeck, xMid + rNeck, r + dy + rNeck)
    val leftCapRect = Rect(0f, 0f, h, h)

    // Trace clockwise with exact G1 tangent continuity across both concave hourglass fillets
    path.moveTo(r, 0f)
    path.lineTo(c1x, 0f)
    path.arcTo(leftRightCapRect, startAngleDegrees = 270f, sweepAngleDegrees = sweepCapEdge, forceMoveTo = false)
    path.arcTo(topBridgeRect, startAngleDegrees = 180f - theta, sweepAngleDegrees = -sweepNeck, forceMoveTo = false)
    path.arcTo(rightCircleRect, startAngleDegrees = 180f + theta, sweepAngleDegrees = sweepRightCircle, forceMoveTo = false)
    path.arcTo(botBridgeRect, startAngleDegrees = -theta, sweepAngleDegrees = -sweepNeck, forceMoveTo = false)
    path.arcTo(leftRightCapRect, startAngleDegrees = theta, sweepAngleDegrees = sweepCapEdge, forceMoveTo = false)
    path.lineTo(r, h)
    path.arcTo(leftCapRect, startAngleDegrees = 90f, sweepAngleDegrees = 180f, forceMoveTo = false)
    path.close()
    return path
}

/**
 * Unified capsule-to-circle silhouette joined by a smooth G1 tangent-continuous
 * concave waist (hourglass neck).
 */
class ConnectedPillHourglassShape(
    private val neckGap: Dp = 10.dp,
    private val neckRadius: Dp = 16.dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val gapPx = with(density) { neckGap.toPx() }
        val rNeckPx = with(density) { neckRadius.toPx() }
        return Outline.Generic(buildConnectedPillPath(size, gapPx, rNeckPx))
    }
}

// Custom AGSL refraction shader for the pill-to-circle hourglass SDF.
// Needed because kyant0:backdrop's built-in lens() only supports Outline.Rounded.
private const val HOURGLASS_REFRACTION_AGSL = """
uniform shader content;
uniform float2 offset;
uniform float radius;
uniform float c1x;
uniform float c2x;
uniform float xMid;
uniform float dx;
uniform float dy;
uniform float rNeck;
uniform float refractionHeight;
uniform float refractionAmount;

float3 sdPillToCircle(float2 p) {
    float2 cL = float2(clamp(p.x, radius, c1x), radius);
    float2 vL = p - cL;
    float dL = length(vL) - radius;

    float2 vR = p - float2(c2x, radius);
    float dR = length(vR) - radius;

    float dMain = dL;
    float2 vMain = vL;
    if (dR < dL) {
        dMain = dR;
        vMain = vR;
    }

    float2 s = p - float2(xMid, radius);
    float2 u = abs(s);
    if ((u.x * dy < (dy - u.y) * dx) && (u.x <= dx) && (u.y <= dy)) {
        float2 w = u - float2(0.0, dy);
        float lenW = max(length(w), 0.0001);
        float dFillet = rNeck - lenW;
        float2 nLocal = -w / lenW;
        float sx = s.x < 0.0 ? -1.0 : 1.0;
        float sy = s.y < 0.0 ? -1.0 : 1.0;
        return float3(dFillet, nLocal.x * sx, nLocal.y * sy);
    }

    float lenM = max(length(vMain), 0.0001);
    return float3(dMain, vMain.x / lenM, vMain.y / lenM);
}

float circleMap(float x) {
    float t = clamp(x, 0.0, 1.0);
    return 1.0 - sqrt(max(1.0 - t * t, 0.0));
}

half4 main(float2 coord) {
    float2 p = coord + offset;
    float3 res = sdPillToCircle(p);
    float sd = res.x;
    if (-sd >= refractionHeight) {
        return content.eval(coord);
    }
    float2 grad = res.yz;
    float d = circleMap(1.0 - clamp(-sd, 0.0, refractionHeight) / max(refractionHeight, 0.0001)) * refractionAmount;
    float2 shift = -d * grad;
    half4 cR = content.eval(coord + shift * 1.06);
    half4 cG = content.eval(coord + shift);
    half4 cB = content.eval(coord + shift * 0.94);
    return half4(cR.r, cG.g, cB.b, cG.a);
}
"""

/**
 * Reusable unified capsule-to-circle Liquid Glass surface joined by a smooth G1 tangent-continuous
 * concave waist (hourglass bend), complete with API 33+ AGSL refraction, 13% blur, 10% blue tint,
 * specular Fresnel rim, and automatic flat translucent fallback.
 */
@Composable
fun ConnectedHourglassGlassSurface(
    modifier: Modifier = Modifier,
    useLiveBlur: Boolean = true,
    barHeight: Dp = 56.dp,
    neckGap: Dp = 10.dp,
    neckRadius: Dp = 16.dp,
    shadowElevation: Dp = 12.dp,
    tintOverride: Color? = null,
    baseOverride: Color? = null,
    rimBrushOverride: Brush? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalQibrooGlass.current
    val backdrop = LocalQibrooBackdrop.current
    val isFastScrolling = LocalIsFastScrolling.current
    val density = LocalDensity.current

    val shape = remember(neckGap, neckRadius) {
        ConnectedPillHourglassShape(neckGap = neckGap, neckRadius = neckRadius)
    }

    val useRealBackdrop = glass.glassEnabled &&
        useLiveBlur &&
        !isFastScrolling &&
        backdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val gapPx = with(density) { neckGap.toPx() }
    val rNeckPx = with(density) { neckRadius.toPx() }
    val blurPx = with(density) { QibrooGlassMaterial.BLUR_RADIUS.toPx() }
    val refractionHeightPx = with(density) { QibrooGlassMaterial.REFRACTION_HEIGHT.toPx() }
    val refractionAmountPx = with(density) { QibrooGlassMaterial.REFRACTION_AMOUNT.toPx() }
    val defaultRimBrush = remember(glass.isDark, glass.glassEnabled) {
        QibrooGlassMaterial.edgeRimBrush(glass.isDark, 0f, glass.glassEnabled)
    }
    val rimBrush = rimBrushOverride ?: defaultRimBrush
    val effectiveTint = tintOverride ?: QibrooGlassMaterial.BLUE_TINT
    val sheenBrush = remember(glass.isDark) {
        QibrooGlassMaterial.sheenBrush(glass.isDark)
    }

    val glassModifier = if (useRealBackdrop && backdrop != null) {
        Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(blurPx)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val metrics = computeConnectedPillMetrics(
                            width = size.width,
                            height = size.height,
                            neckGapPx = gapPx,
                            neckRadiusPx = rNeckPx
                        )
                        if (metrics.valid) {
                            runtimeShaderEffect(
                                key = "QibrooHourglassRefraction",
                                shaderString = HOURGLASS_REFRACTION_AGSL,
                                uniformShaderName = "content"
                            ) {
                                setFloatUniform("offset", -padding, -padding)
                                setFloatUniform("radius", metrics.radius)
                                setFloatUniform("c1x", metrics.c1x)
                                setFloatUniform("c2x", metrics.c2x)
                                setFloatUniform("xMid", metrics.xMid)
                                setFloatUniform("dx", metrics.dx)
                                setFloatUniform("dy", metrics.dy)
                                setFloatUniform("rNeck", metrics.rNeck)
                                setFloatUniform("refractionHeight", refractionHeightPx)
                                setFloatUniform("refractionAmount", refractionAmountPx)
                            }
                        }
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
                    val base = baseOverride ?: if (glass.isDark) QibrooGlassMaterial.DARK_FROST_BASE else QibrooGlassMaterial.LIGHT_FROST_BASE
                    val alpha = if (glass.isDark) QibrooGlassMaterial.DARK_FROST_ALPHA else QibrooGlassMaterial.LIGHT_FROST_ALPHA
                    drawRect(base.copy(alpha = alpha))
                    drawRect(effectiveTint)
                    drawRect(brush = sheenBrush)
                }
            )
            .drawWithCache {
                val borderPath = buildConnectedPillPath(size, gapPx, rNeckPx)
                val strokeWidth = QibrooGlassMaterial.RIM_WIDTH.toPx()
                onDrawWithContent {
                    drawContent()
                    drawPath(
                        path = borderPath,
                        brush = rimBrush,
                        style = Stroke(width = strokeWidth)
                    )
                }
            }
    } else if (glass.glassEnabled) {
        val base = baseOverride ?: if (glass.isDark) QibrooGlassMaterial.DARK_FROST_BASE else QibrooGlassMaterial.LIGHT_FROST_BASE
        val alpha = if (glass.isDark) QibrooGlassMaterial.DARK_SURFACE_ALPHA else QibrooGlassMaterial.LIGHT_SURFACE_ALPHA
        val effectiveElevation = if (isFastScrolling) (shadowElevation * 0.6f) else shadowElevation
        Modifier
            .shadow(
                elevation = effectiveElevation,
                shape = shape,
                ambientColor = glass.shadowColor,
                spotColor = glass.shadowColor
            )
            .clip(shape)
            .background(base.copy(alpha = alpha))
            .background(effectiveTint)
            .background(brush = sheenBrush)
            .drawWithCache {
                val borderPath = buildConnectedPillPath(size, gapPx, rNeckPx)
                val strokeWidth = QibrooGlassMaterial.RIM_WIDTH.toPx()
                onDrawWithContent {
                    drawContent()
                    drawPath(
                        path = borderPath,
                        brush = rimBrush,
                        style = Stroke(width = strokeWidth)
                    )
                }
            }
    } else {
        Modifier
            .shadow(
                elevation = 2.dp,
                shape = shape,
                ambientColor = glass.shadowColor,
                spotColor = glass.shadowColor
            )
            .clip(shape)
            .background(glass.barFill)
            .drawWithCache {
                val borderPath = buildConnectedPillPath(size, gapPx, rNeckPx)
                val strokeWidth = QibrooGlassMaterial.RIM_WIDTH.toPx()
                onDrawWithContent {
                    drawContent()
                    drawPath(
                        path = borderPath,
                        brush = rimBrush,
                        style = Stroke(width = strokeWidth)
                    )
                }
            }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .then(glassModifier),
        content = content
    )
}

@Composable
fun ConnectedAskAiComposer(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    isGenerating: Boolean,
    modifier: Modifier = Modifier,
    useLiveBlur: Boolean = false,
    placeholder: String = "Ask anything…",
    barHeight: Dp = 58.dp,
    neckGap: Dp = 10.dp,
    neckRadius: Dp = 16.dp
) {
    val glass = LocalQibrooGlass.current

    val canSend = value.isNotBlank() && !isGenerating
    val sendInteraction = remember { MutableInteractionSource() }
    val isSendPressed by sendInteraction.collectIsPressedAsState()
    val sendScale by animateFloatAsState(
        targetValue = if (isSendPressed && canSend) 0.93f else 1f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "send_orb_scale"
    )
    val sendBgColor by animateColorAsState(
        targetValue = if (canSend) {
            glass.pillAccent
        } else {
            if (glass.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.09f)
        },
        animationSpec = tween(150),
        label = "send_orb_color"
    )
    val sendIconTint by animateColorAsState(
        targetValue = if (canSend) glass.onPillAccent else glass.textMuted,
        animationSpec = tween(150),
        label = "send_icon_tint"
    )

    ConnectedHourglassGlassSurface(
        modifier = modifier,
        useLiveBlur = useLiveBlur,
        barHeight = barHeight,
        neckGap = neckGap,
        neckRadius = neckRadius,
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left capsule text input sharing the unified liquid glass body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = 22.dp, end = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = glass.textPrimary,
                        fontSize = 15.5.sp
                    ),
                    cursorBrush = SolidColor(glass.textPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = { if (canSend) onSend() }
                    ),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.5.sp
                                    ),
                                    color = glass.textMuted,
                                    maxLines = 1
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ask_ai_input")
                )
            }

            // Hourglass concave waist bridge spacer
            Spacer(modifier = Modifier.width(neckGap))

            // Right circular send chamber fused into the same pill silhouette
            Box(
                modifier = Modifier
                    .size(barHeight)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = sendInteraction,
                        indication = null,
                        enabled = canSend,
                        onClick = onSend
                    )
                    .testTag("ask_ai_send_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .scale(sendScale)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(sendBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = glass.textPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send prompt",
                            tint = sendIconTint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
