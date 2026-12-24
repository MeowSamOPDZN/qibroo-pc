package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BrowserSettings
import com.example.data.GlassDisableReason
import com.example.data.QibrooUiStyle
import com.example.ui.components.ConnectedPillHourglassShape
import com.example.ui.components.GlassContainer
import com.example.ui.components.verticalScrollEdgeFades
import com.example.ui.theme.LocalQibrooGlass

fun uiStyleAccent(style: QibrooUiStyle, isDark: Boolean): Color = when (style) {
    QibrooUiStyle.PRISM -> PrismPalette.accent(isDark)
    QibrooUiStyle.AURELIA -> AureliaPalette.accent(isDark)
    QibrooUiStyle.HORIZON -> HorizonPalette.accent(isDark)
    QibrooUiStyle.CLASSIC -> if (isDark) Color.White else Color(0xFF111318)
}

fun uiStyleGradient(style: QibrooUiStyle, isDark: Boolean): Brush = when (style) {
    QibrooUiStyle.PRISM -> PrismPalette.aiGradient(isDark)
    QibrooUiStyle.AURELIA -> AureliaPalette.goldGradient(isDark)
    QibrooUiStyle.HORIZON -> HorizonPalette.auroraGradient(isDark)
    QibrooUiStyle.CLASSIC -> Brush.linearGradient(
        if (isDark) listOf(Color(0xFF3A3F4B), Color(0xFF20242C))
        else listOf(Color(0xFFE7EBF2), Color(0xFFD2D8E4))
    )
}

/**
 * Appearance sub-screen with a live 2x2 miniature phone-frame gallery for all 4 interfaces:
 * Prism (default), Aurelia (champagne luxury), Horizon (alpine spatial), and Classic (minimal).
 */
@Composable
fun AppearanceSettingsContent(
    settings: BrowserSettings,
    onBack: () -> Unit,
    onSetUiStyle: (String) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetGlassEnabled: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isFullPage: Boolean = false
) {
    val glass = LocalQibrooGlass.current
    val scrollState = rememberScrollState()
    val accent = uiStyleAccent(settings.uiStyle, settings.darkMode)
    val accentIsBrightDarkInk = settings.darkMode &&
        (settings.uiStyle == QibrooUiStyle.AURELIA || settings.uiStyle == QibrooUiStyle.HORIZON || settings.uiStyle == QibrooUiStyle.CLASSIC)
    val onAccent = if (accentIsBrightDarkInk) Color(0xFF0C0F12) else Color.White

    Column(modifier = modifier.fillMaxWidth()) {
        // Pinned sub-page navigation header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = if (isFullPage) 10.dp else 0.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("appearance_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Settings",
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = glass.textPrimary
                )
                Text(
                    text = if (isFullPage) {
                        "4 handcrafted browser interfaces"
                    } else {
                        "Pull up handle for full page"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textMuted
                )
            }
        }

        // Scrollable gallery & controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScrollEdgeFades(
                    showTopFade = scrollState.canScrollBackward,
                    showBottomFade = scrollState.canScrollForward,
                    fadeLength = 22.dp
                )
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 28.dp)
        ) {

        Text(
            text = "BROWSER INTERFACE",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.1.sp
            ),
            color = glass.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Row 1: Prism (Default) & Aurelia (Luxury)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UiStylePreviewCard(
                style = QibrooUiStyle.PRISM,
                badgeText = "Default",
                badgeColor = PrismPalette.accent(settings.darkMode),
                isSelected = settings.uiStyle == QibrooUiStyle.PRISM,
                isDark = settings.darkMode,
                onClick = { onSetUiStyle(QibrooUiStyle.PRISM.id) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ui_style_option_prism")
            ) {
                PrismMiniPreview(isDark = settings.darkMode)
            }

            UiStylePreviewCard(
                style = QibrooUiStyle.AURELIA,
                badgeText = "Luxury",
                badgeColor = AureliaPalette.accent(settings.darkMode),
                isSelected = settings.uiStyle == QibrooUiStyle.AURELIA,
                isDark = settings.darkMode,
                onClick = { onSetUiStyle(QibrooUiStyle.AURELIA.id) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ui_style_option_aurelia")
            ) {
                AureliaMiniPreview(isDark = settings.darkMode)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Row 2: Horizon (Spatial) & Classic (Minimal)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UiStylePreviewCard(
                style = QibrooUiStyle.HORIZON,
                badgeText = "Spatial",
                badgeColor = HorizonPalette.accent(settings.darkMode),
                isSelected = settings.uiStyle == QibrooUiStyle.HORIZON,
                isDark = settings.darkMode,
                onClick = { onSetUiStyle(QibrooUiStyle.HORIZON.id) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ui_style_option_horizon")
            ) {
                HorizonMiniPreview(isDark = settings.darkMode)
            }

            UiStylePreviewCard(
                style = QibrooUiStyle.CLASSIC,
                badgeText = "Minimal",
                badgeColor = if (settings.darkMode) Color(0xFF3A3F4A) else Color(0xFF1F232A),
                isSelected = settings.uiStyle == QibrooUiStyle.CLASSIC,
                isDark = settings.darkMode,
                onClick = { onSetUiStyle(QibrooUiStyle.CLASSIC.id) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ui_style_option_classic")
            ) {
                ClassicMiniPreview(isDark = settings.darkMode)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Active interface banner
        GlassContainer(
            shape = RoundedCornerShape(18.dp),
            cornerRadiusHint = 18.dp,
            useLiveBlur = false,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(uiStyleGradient(settings.uiStyle, settings.darkMode)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (settings.uiStyle == QibrooUiStyle.CLASSIC) {
                            Icons.Outlined.Layers
                        } else {
                            Icons.Rounded.AutoAwesome
                        },
                        contentDescription = null,
                        tint = if (settings.uiStyle == QibrooUiStyle.CLASSIC && !settings.darkMode) {
                            Color(0xFF181C24)
                        } else {
                            onAccent
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = settings.uiStyle.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.textPrimary
                    )
                    Text(
                        text = settings.uiStyle.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Theme Mode Segmented Control
        Text(
            text = "THEME",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.1.sp
            ),
            color = glass.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))

        GlassContainer(
            shape = RoundedCornerShape(16.dp),
            cornerRadiusHint = 16.dp,
            useLiveBlur = false,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ThemeSegmentButton(
                    label = "Light",
                    icon = Icons.Outlined.LightMode,
                    selected = !settings.darkMode,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = { onSetDarkMode(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("appearance_theme_light")
                )
                ThemeSegmentButton(
                    label = "Dark",
                    icon = Icons.Outlined.DarkMode,
                    selected = settings.darkMode,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = { onSetDarkMode(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("appearance_theme_dark")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Synced Liquid Glass Toggle
        GlassContainer(
            shape = RoundedCornerShape(20.dp),
            cornerRadiusHint = 20.dp,
            useLiveBlur = false,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val glassSubtitle = when {
                    !settings.glassEnabled -> "Off — flat translucent surfaces"
                    glass.disableReason == GlassDisableReason.BATTERY_SAVER -> "Paused for Battery Saver"
                    glass.disableReason == GlassDisableReason.LOW_END_DEVICE -> "Flat mode for speed on this device"
                    glass.disableReason == GlassDisableReason.OLD_ANDROID -> "Flat mode on this Android version"
                    else -> "13% blur, optical tint & specular edge"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Layers, contentDescription = null, tint = glass.textPrimary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Liquid Glass", style = MaterialTheme.typography.bodyLarge, color = glass.textPrimary)
                        Text(glassSubtitle, style = MaterialTheme.typography.bodySmall, color = glass.textMuted)
                    }
                    Switch(
                        checked = settings.glassEnabled,
                        onCheckedChange = onSetGlassEnabled,
                        modifier = Modifier.testTag("appearance_glass_toggle")
                    )
                }
                if (settings.uiStyle != QibrooUiStyle.CLASSIC) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                    Text(
                        text = "${settings.uiStyle.displayName} uses the connected hourglass-bend dock and keeps every webpage docked cleanly above the pill area.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textMuted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun ThemeSegmentButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current
    val bg by animateColorAsState(
        targetValue = if (selected) accent else Color.Transparent,
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "theme_segment_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) onAccent else glass.textPrimary,
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "theme_segment_fg"
    )

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(17.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp), color = contentColor)
        }
    }
}

@Composable
private fun UiStylePreviewCard(
    style: QibrooUiStyle,
    badgeText: String,
    badgeColor: Color,
    isSelected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    previewContent: @Composable () -> Unit
) {
    val glass = LocalQibrooGlass.current
    val accent = uiStyleAccent(style, isDark)
    val badgeTextColor = if (isDark && (style == QibrooUiStyle.AURELIA || style == QibrooUiStyle.HORIZON)) {
        Color(0xFF12100C)
    } else {
        Color.White
    }
    val checkTint = if (isDark && (style == QibrooUiStyle.AURELIA || style == QibrooUiStyle.HORIZON || style == QibrooUiStyle.CLASSIC)) {
        Color(0xFF101318)
    } else {
        Color.White
    }
    val borderWidth by animateDpAsState(targetValue = if (isSelected) 2.5.dp else 1.dp, animationSpec = tween(150), label = "sw")
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) accent else glass.textMuted.copy(alpha = 0.22f),
        animationSpec = tween(150),
        label = "sc"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.76f)
                .clip(RoundedCornerShape(20.dp))
                .border(borderWidth, borderColor, RoundedCornerShape(20.dp))
        ) {
            previewContent()

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                    color = badgeTextColor
                )
            }
        }

        Spacer(modifier = Modifier.height(7.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = style.displayName,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.5.sp
                ),
                color = if (isSelected) accent else glass.textPrimary
            )
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) accent else Color.Transparent)
                    .border(
                        width = 1.4.dp,
                        color = if (isSelected) accent else glass.textMuted.copy(alpha = 0.45f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(imageVector = Icons.Rounded.Check, contentDescription = "Selected", tint = checkTint, modifier = Modifier.size(11.dp))
                }
            }
        }
    }
}

@Composable
private fun PrismMiniPreview(isDark: Boolean) {
    val base = if (isDark) PrismPalette.DarkBase else PrismPalette.LightBase
    val ink = if (isDark) Color.White else Color(0xFF101318)
    val accent = PrismPalette.accent(isDark)
    val card = if (isDark) Color(0xBF161B26) else Color(0xCCFFFFFF)
    val miniHourglass = remember { ConnectedPillHourglassShape(neckGap = 3.5.dp, neckRadius = 5.dp) }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize().background(base)) {
            drawCircle(
                brush = Brush.radialGradient(
                    if (isDark) listOf(Color(0x550A84FF), Color.Transparent)
                    else listOf(Color(0x4A5AC8FA), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.14f),
                    radius = size.width * 0.9f
                ),
                center = Offset(size.width * 0.2f, size.height * 0.14f),
                radius = size.width * 0.9f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    if (isDark) listOf(Color(0x3E5E5CE6), Color.Transparent)
                    else listOf(Color(0x337D7AFF), Color.Transparent),
                    center = Offset(size.width * 0.9f, size.height * 0.30f),
                    radius = size.width * 0.8f
                ),
                center = Offset(size.width * 0.9f, size.height * 0.30f),
                radius = size.width * 0.8f
            )
        }
        Column(modifier = Modifier.fillMaxSize().padding(10.dp).padding(bottom = 24.dp)) {
            Box(modifier = Modifier.width(34.dp).height(4.dp).clip(CircleShape).background(accent.copy(alpha = 0.85f)))
            Spacer(modifier = Modifier.height(5.dp))
            Box(modifier = Modifier.width(66.dp).height(11.dp).clip(RoundedCornerShape(3.dp)).background(ink.copy(alpha = 0.86f)))
            Spacer(modifier = Modifier.height(10.dp))
            Box(modifier = Modifier.fillMaxWidth().height(15.dp).clip(CircleShape).background(card))
            Spacer(modifier = Modifier.height(7.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(modifier = Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(8.dp)).background(accent.copy(alpha = 0.25f)))
                Box(modifier = Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(8.dp)).background(card))
            }
            Spacer(modifier = Modifier.height(7.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(Color(0xFFFF453A), Color(0xFFBF5AF2), Color(0xFF0A84FF), Color(0xFF34C759)).forEach { c ->
                    Box(modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(6.dp)).background(card), contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(c))
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(10.dp)
                .height(15.dp)
                .clip(miniHourglass)
                .background(card)
                .border(0.6.dp, Color.White.copy(alpha = if (isDark) 0.35f else 0.95f), miniHourglass)
        )
    }
}

@Composable
private fun AureliaMiniPreview(isDark: Boolean) {
    val base = if (isDark) AureliaPalette.DarkBase else AureliaPalette.LightBase
    val gold = AureliaPalette.accent(isDark)
    val ink = AureliaPalette.ink(isDark)
    val muted = AureliaPalette.muted(isDark)
    val card = AureliaPalette.surface(isDark)
    val miniHourglass = remember { ConnectedPillHourglassShape(neckGap = 3.5.dp, neckRadius = 5.dp) }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize().background(base)) {
            drawCircle(
                brush = Brush.radialGradient(
                    if (isDark) listOf(Color(0x4DE3C283), Color.Transparent)
                    else listOf(Color(0x66EFD6AE), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.12f),
                    radius = size.width * 0.9f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.12f),
                radius = size.width * 0.9f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    if (isDark) listOf(Color(0x2E8C5E2A), Color.Transparent)
                    else listOf(Color(0x40F5E1CE), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.85f),
                    radius = size.width * 0.85f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.85f),
                radius = size.width * 0.85f
            )
        }
        // Editorial Magazine Cover layout
        Column(modifier = Modifier.fillMaxSize().padding(10.dp).padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Oversized serif date numeral silhouette
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Box(modifier = Modifier.width(12.dp).height(20.dp).clip(RoundedCornerShape(2.dp)).background(ink.copy(alpha = 0.86f)))
                    Box(modifier = Modifier.width(10.dp).height(20.dp).clip(RoundedCornerShape(2.dp)).background(ink.copy(alpha = 0.72f)))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Box(modifier = Modifier.width(34.dp).height(3.dp).clip(CircleShape).background(gold))
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(modifier = Modifier.width(26.dp).height(3.dp).clip(CircleShape).background(muted.copy(alpha = 0.5f)))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(gold.copy(alpha = 0.45f)))
            Spacer(modifier = Modifier.height(5.dp))
            // Ruled inline search ribbon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(modifier = Modifier.width(44.dp).height(3.dp).clip(CircleShape).background(muted.copy(alpha = 0.55f)))
            }
            Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(gold.copy(alpha = 0.3f)))
            Spacer(modifier = Modifier.height(7.dp))
            // Tall portrait cover carousel cards
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1.25f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(gold.copy(alpha = 0.24f))
                        .border(0.6.dp, gold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(5.dp)
                            .width(26.dp)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(ink.copy(alpha = 0.8f))
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(card)
                        .border(0.5.dp, gold.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(5.dp)
                            .width(18.dp)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(muted.copy(alpha = 0.5f))
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            // Numbered Table of Contents Index list (01, 02, 03)
            listOf(0.58f, 0.44f, 0.52f).forEachIndexed { idx, w ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(modifier = Modifier.width(8.dp).height(3.dp).clip(CircleShape).background(gold))
                    Box(modifier = Modifier.fillMaxWidth(w).height(3.5.dp).clip(CircleShape).background(ink.copy(alpha = 0.72f)))
                }
                if (idx < 2) {
                    Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(gold.copy(alpha = 0.22f)))
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(10.dp)
                .height(15.dp)
                .clip(miniHourglass)
                .background(card)
                .border(0.7.dp, gold.copy(alpha = 0.65f), miniHourglass)
        )
    }
}

@Composable
private fun HorizonMiniPreview(isDark: Boolean) {
    val base = if (isDark) HorizonPalette.DarkBase else HorizonPalette.LightBase
    val teal = HorizonPalette.accent(isDark)
    val ink = HorizonPalette.ink(isDark)
    val card = HorizonPalette.surface(isDark)
    val miniHourglass = remember { ConnectedPillHourglassShape(neckGap = 3.5.dp, neckRadius = 5.dp) }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize().background(base)) {
            drawCircle(
                brush = Brush.radialGradient(
                    if (isDark) listOf(Color(0x552DD4BF), Color.Transparent)
                    else listOf(Color(0x525EEAD4), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.16f),
                    radius = size.width * 0.9f
                ),
                center = Offset(size.width * 0.22f, size.height * 0.16f),
                radius = size.width * 0.9f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    if (isDark) listOf(Color(0x4038BDF8), Color.Transparent)
                    else listOf(Color(0x427DD3FC), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.30f),
                    radius = size.width * 0.8f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.30f),
                radius = size.width * 0.8f
            )
        }
        // Spatial Command Deck layout
        Column(
            modifier = Modifier.fillMaxSize().padding(9.dp).padding(bottom = 24.dp)
        ) {
            // Split Cockpit Hero Card (clock left + 2x2 micro-orb matrix right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(card)
                    .border(0.6.dp, teal.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(modifier = Modifier.width(26.dp).height(7.dp).clip(RoundedCornerShape(2.dp)).background(ink.copy(alpha = 0.88f)))
                    Box(modifier = Modifier.width(18.dp).height(2.5.dp).clip(CircleShape).background(teal))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF0EA5A4)))
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF38BDF8)))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFF43F5E)))
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF6366F1)))
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            // Spotlight command bar with GO keycap
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(13.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(card)
                    .border(0.6.dp, teal.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.width(34.dp).height(3.dp).clip(CircleShape).background(ink.copy(alpha = 0.35f)))
                Box(modifier = Modifier.width(12.dp).height(7.dp).clip(RoundedCornerShape(2.5.dp)).background(teal.copy(alpha = 0.8f)))
            }
            Spacer(modifier = Modifier.height(6.dp))
            // Asymmetric 2-column masonry bento dashboard
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Tall launchpad list card left
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(card)
                        .border(0.5.dp, teal.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(5.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    repeat(3) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(teal))
                            Box(modifier = Modifier.fillMaxWidth(0.75f).height(3.dp).clip(CircleShape).background(ink.copy(alpha = 0.65f)))
                        }
                    }
                }
                // Stacked AI Pulse + Resume right
                Column(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(teal.copy(alpha = 0.25f))
                            .border(0.5.dp, teal.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(card)
                            .border(0.5.dp, teal.copy(alpha = 0.3f), RoundedCornerShape(7.dp))
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            // Workspace chip rail
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(28.dp, 22.dp, 20.dp).forEach { w ->
                    Box(
                        modifier = Modifier
                            .width(w)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(card)
                            .border(0.5.dp, teal.copy(alpha = 0.35f), CircleShape)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(10.dp)
                .height(15.dp)
                .clip(miniHourglass)
                .background(card)
                .border(0.7.dp, teal.copy(alpha = 0.65f), miniHourglass)
        )
    }
}

@Composable
private fun ClassicMiniPreview(isDark: Boolean) {
    val bg = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val ink = if (isDark) Color.White else Color(0xFF111318)
    val tile = if (isDark) Color(0xFF1A1D24) else Color(0xFFF0F2F6)
    val bar = if (isDark) Color(0xFF1E222B) else Color(0xFFEAECEF)

    Box(modifier = Modifier.fillMaxSize().background(bg).padding(10.dp)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = 12.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.width(42.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).background(ink.copy(alpha = 0.85f)))
            Spacer(modifier = Modifier.height(4.dp))
            Box(modifier = Modifier.width(54.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(ink.copy(alpha = 0.25f)))
            Spacer(modifier = Modifier.height(10.dp))
            Box(modifier = Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(bar))
            Spacer(modifier = Modifier.height(5.dp))
            Box(modifier = Modifier.width(52.dp).height(13.dp).clip(CircleShape).background(bar))
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(Color(0xFFFF453A), Color(0xFFBF5AF2), Color(0xFF34C759), Color(0xFF5E5CE6)).forEach { tint ->
                    Box(modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(6.dp)).background(tile), contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(tint.copy(alpha = 0.8f)))
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(15.dp)
                .clip(CircleShape)
                .background(bar)
                .border(0.6.dp, ink.copy(alpha = 0.14f), CircleShape)
        )
    }
}
