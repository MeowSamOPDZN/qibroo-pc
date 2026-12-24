package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Soft alpha fade along the top and/or bottom edge of a vertically scrollable container.
 * Uses cached gradient brushes and enables an offscreen GPU layer only when at least one fade is active.
 */
fun Modifier.verticalScrollEdgeFades(
    showTopFade: Boolean,
    showBottomFade: Boolean,
    fadeLength: Dp = 32.dp
): Modifier = composed {
    val topAlpha by animateFloatAsState(
        targetValue = if (showTopFade) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "v_fade_top"
    )
    val bottomAlpha by animateFloatAsState(
        targetValue = if (showBottomFade) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "v_fade_bottom"
    )

    if (topAlpha <= 0.001f && bottomAlpha <= 0.001f) {
        this
    } else {
        val topColors = remember((topAlpha * 100).toInt()) {
            listOf(Color.Black.copy(alpha = 1f - topAlpha), Color.Black)
        }
        val bottomColors = remember((bottomAlpha * 100).toInt()) {
            listOf(Color.Black, Color.Black.copy(alpha = 1f - bottomAlpha))
        }
        this
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val fadePx = fadeLength.toPx().coerceAtMost(size.height * 0.4f)
                if (topAlpha > 0.001f && fadePx > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = topColors,
                            startY = 0f,
                            endY = fadePx
                        ),
                        topLeft = Offset.Zero,
                        size = Size(size.width, fadePx),
                        blendMode = BlendMode.DstIn
                    )
                }
                if (bottomAlpha > 0.001f && fadePx > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = bottomColors,
                            startY = size.height - fadePx,
                            endY = size.height
                        ),
                        topLeft = Offset(0f, size.height - fadePx),
                        size = Size(size.width, fadePx),
                        blendMode = BlendMode.DstIn
                    )
                }
            }
    }
}

/**
 * Soft alpha fade along the left and/or right edge of a horizontally scrollable container.
 */
fun Modifier.horizontalScrollEdgeFades(
    showLeftFade: Boolean,
    showRightFade: Boolean,
    fadeLength: Dp = 28.dp
): Modifier = composed {
    val leftAlpha by animateFloatAsState(
        targetValue = if (showLeftFade) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "h_fade_left"
    )
    val rightAlpha by animateFloatAsState(
        targetValue = if (showRightFade) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "h_fade_right"
    )

    if (leftAlpha <= 0.001f && rightAlpha <= 0.001f) {
        this
    } else {
        val leftColors = remember((leftAlpha * 100).toInt()) {
            listOf(Color.Black.copy(alpha = 1f - leftAlpha), Color.Black)
        }
        val rightColors = remember((rightAlpha * 100).toInt()) {
            listOf(Color.Black, Color.Black.copy(alpha = 1f - rightAlpha))
        }
        this
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val fadePx = fadeLength.toPx().coerceAtMost(size.width * 0.35f)
                if (leftAlpha > 0.001f && fadePx > 0f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = leftColors,
                            startX = 0f,
                            endX = fadePx
                        ),
                        topLeft = Offset.Zero,
                        size = Size(fadePx, size.height),
                        blendMode = BlendMode.DstIn
                    )
                }
                if (rightAlpha > 0.001f && fadePx > 0f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = rightColors,
                            startX = size.width - fadePx,
                            endX = size.width
                        ),
                        topLeft = Offset(size.width - fadePx, 0f),
                        size = Size(fadePx, size.height),
                        blendMode = BlendMode.DstIn
                    )
                }
            }
    }
}
