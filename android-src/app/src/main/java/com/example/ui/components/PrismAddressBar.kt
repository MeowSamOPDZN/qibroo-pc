package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BrowserTab
import com.example.ui.screens.PrismPalette
import com.example.ui.theme.LocalQibrooGlass
import kotlin.math.roundToInt

/**
 * Apple-inspired Prism floating dock with a single sculpted hourglass-bend silhouette:
 * the main address capsule flows through a G1 tangent-continuous concave waist directly
 * into the circular Menu chamber, sharing real AGSL refraction, 13% blur, and 10% blue tint.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PrismFloatingAddressBar(
    activeTab: BrowserTab,
    tabCount: Int,
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onReloadOrStop: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMenu: () -> Unit,
    onAskAi: () -> Unit,
    onStartEditing: () -> Unit,
    onSwipePreviousTab: () -> Unit,
    onSwipeNextTab: () -> Unit,
    onCopyLink: () -> Unit,
    onShare: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleDesktopSite: () -> Unit,
    onOpenExternal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current
    val haptics = LocalHapticFeedback.current
    val accent = PrismPalette.accent(glass.isDark)
    var showLongPressMenu by remember { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    val animatedOffsetX by animateFloatAsState(
        targetValue = dragX,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "prism_bar_drag_x"
    )
    val animatedOffsetY by animateFloatAsState(
        targetValue = dragY,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "prism_bar_drag_y"
    )

    val barHeight = 56.dp
    val neckGap = 11.dp
    val neckRadius = 16.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .offset { IntOffset(animatedOffsetX.roundToInt(), animatedOffsetY.roundToInt()) }
                .pointerInput(tabCount) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragX > 90f) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSwipePreviousTab()
                            } else if (dragX < -90f) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSwipeNextTab()
                            }
                            dragX = 0f
                        },
                        onDragCancel = { dragX = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            if (tabCount > 1) {
                                dragX = (dragX + dragAmount * 0.65f).coerceIn(-140f, 140f)
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragY < -75f) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenTabs()
                            }
                            dragY = 0f
                        },
                        onDragCancel = { dragY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            if (dragAmount < 0 || dragY < 0) {
                                dragY = (dragY + dragAmount * 0.6f).coerceIn(-120f, 0f)
                            }
                        }
                    )
                }
        ) {
            ConnectedHourglassGlassSurface(
                useLiveBlur = true,
                barHeight = barHeight,
                neckGap = neckGap,
                neckRadius = neckRadius,
                shadowElevation = 16.dp,
                modifier = Modifier.testTag("floating_address_bar")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left main capsule chamber
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!activeTab.isNewTab) {
                                IconButton(
                                    onClick = onBack,
                                    enabled = activeTab.canGoBack,
                                    modifier = Modifier.testTag("nav_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "Back",
                                        modifier = Modifier.size(24.dp),
                                        tint = if (activeTab.canGoBack) glass.textPrimary
                                        else glass.textMuted.copy(alpha = 0.36f)
                                    )
                                }
                            }

                            // Centered URL / Search trigger pill
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .padding(start = if (activeTab.isNewTab) 10.dp else 0.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .combinedClickable(
                                        onClick = onStartEditing,
                                        onLongClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            showLongPressMenu = true
                                        }
                                    )
                                    .padding(horizontal = 8.dp)
                                    .testTag("address_field_pill"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = if (activeTab.isNewTab) Arrangement.Start else Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        activeTab.isNewTab -> Icons.Rounded.Search
                                        activeTab.isSecure -> Icons.Outlined.Lock
                                        else -> Icons.Rounded.Language
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(if (activeTab.isNewTab) 18.dp else 13.dp),
                                    tint = when {
                                        activeTab.isSecure && !activeTab.isNewTab -> accent
                                        else -> glass.textMuted
                                    }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (activeTab.isNewTab) "Search or enter URL" else activeTab.displayDomain,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (activeTab.isNewTab) FontWeight.Normal else FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        letterSpacing = (-0.1).sp
                                    ),
                                    color = if (activeTab.isNewTab) glass.textMuted else glass.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (activeTab.isNewTab) {
                                IconButton(
                                    onClick = onAskAi,
                                    modifier = Modifier.testTag("prism_dock_ai_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = if (glass.isDark) 0.22f else 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "Ask AI",
                                            modifier = Modifier.size(16.dp),
                                            tint = accent
                                        )
                                    }
                                }
                            } else {
                                IconButton(
                                    onClick = onReloadOrStop,
                                    modifier = Modifier.testTag("reload_stop_button")
                                ) {
                                    Icon(
                                        imageVector = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                        contentDescription = if (activeTab.isLoading) "Stop" else "Reload",
                                        modifier = Modifier.size(18.dp),
                                        tint = glass.textPrimary
                                    )
                                }
                            }

                            IconButton(
                                onClick = onOpenTabs,
                                modifier = Modifier.testTag("tabs_overview_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(21.dp)
                                        .border(
                                            width = 1.6.dp,
                                            color = glass.textPrimary,
                                            shape = RoundedCornerShape(7.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (tabCount > 99) "∞" else tabCount.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = glass.textPrimary
                                    )
                                }
                            }
                        }

                        // Optical sapphire progress filament tucked strictly inside the left capsule
                        if (activeTab.isLoading && !activeTab.isNewTab) {
                            val clamped = (activeTab.progress / 100f).coerceIn(0.04f, 1f)
                            val progressBrush = remember(glass.isDark) {
                                Brush.horizontalGradient(
                                    if (glass.isDark) {
                                        listOf(PrismPalette.AccentDark, PrismPalette.CyanDark)
                                    } else {
                                        listOf(PrismPalette.AccentLight, PrismPalette.IrisLight)
                                    }
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.14f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(clamped)
                                        .height(2.5.dp)
                                        .clip(CircleShape)
                                        .background(progressBrush)
                                )
                            }
                        }
                    }

                    // Concave waist / hourglass bridge spacer
                    Spacer(modifier = Modifier.width(neckGap))

                    // Right circular Menu chamber fused seamlessly into the same glass silhouette
                    Box(
                        modifier = Modifier.size(barHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = onOpenMenu,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("browser_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Menu",
                                modifier = Modifier.size(24.dp),
                                tint = glass.textPrimary
                            )
                        }
                    }
                }
            }

            // Long-press quick actions menu
            DropdownMenu(
                expanded = showLongPressMenu,
                onDismissRequest = { showLongPressMenu = false },
                modifier = Modifier.background(glass.barFill)
            ) {
                DropdownMenuItem(
                    text = { Text("Copy Link") },
                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                    enabled = !activeTab.isNewTab,
                    onClick = {
                        showLongPressMenu = false
                        onCopyLink()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Share") },
                    leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                    enabled = !activeTab.isNewTab,
                    onClick = {
                        showLongPressMenu = false
                        onShare()
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (isBookmarked) "Remove Bookmark" else "Bookmark Page") },
                    leadingIcon = {
                        Icon(
                            if (isBookmarked) Icons.Rounded.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                            contentDescription = null
                        )
                    },
                    enabled = !activeTab.isNewTab,
                    onClick = {
                        showLongPressMenu = false
                        onToggleBookmark()
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (activeTab.isDesktopSite) "Request Mobile Site" else "Request Desktop Site") },
                    leadingIcon = {
                        Icon(
                            if (activeTab.isDesktopSite) Icons.Outlined.PhoneAndroid else Icons.Outlined.DesktopWindows,
                            contentDescription = null
                        )
                    },
                    enabled = !activeTab.isNewTab,
                    onClick = {
                        showLongPressMenu = false
                        onToggleDesktopSite()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Open in External Browser") },
                    leadingIcon = { Icon(Icons.Outlined.OpenInBrowser, contentDescription = null) },
                    enabled = !activeTab.isNewTab,
                    onClick = {
                        showLongPressMenu = false
                        onOpenExternal()
                    }
                )
            }
        }
    }
}
