package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BookmarkEntity
import com.example.data.BrowserTab
import com.example.data.HistoryEntity
import com.example.ui.theme.LocalQibrooGlass
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingAddressBar(
    activeTab: BrowserTab,
    tabCount: Int,
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMenu: () -> Unit,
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
    var showLongPressMenu by remember { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    val animatedOffsetX by animateFloatAsState(
        targetValue = dragX,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "bar_drag_x"
    )
    val animatedOffsetY by animateFloatAsState(
        targetValue = dragY,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "bar_drag_y"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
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
                },
            contentAlignment = Alignment.Center
        ) {
            // Full-size liquid glass pill (stays steady and readable, never shrinks on scroll)
            GlassContainer(
                shape = CircleShape,
                cornerRadiusHint = 28.dp,
                useLiveBlur = true,
                interactive = true,
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("floating_address_bar")
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left controls (Back, Forward)
                        IconButton(
                            onClick = onBack,
                            enabled = !activeTab.isNewTab && activeTab.canGoBack,
                            modifier = Modifier.testTag("nav_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier.size(20.dp),
                                tint = if (!activeTab.isNewTab && activeTab.canGoBack) {
                                    glass.textPrimary
                                } else {
                                    glass.textMuted.copy(alpha = 0.4f)
                                }
                            )
                        }

                        IconButton(
                            onClick = onForward,
                            enabled = !activeTab.isNewTab && activeTab.canGoForward,
                            modifier = Modifier.testTag("nav_forward_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Forward",
                                modifier = Modifier.size(20.dp),
                                tint = if (!activeTab.isNewTab && activeTab.canGoForward) {
                                    glass.textPrimary
                                } else {
                                    glass.textMuted.copy(alpha = 0.4f)
                                }
                            )
                        }

                        // Centered URL pill
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    if (glass.isDark) Color.White.copy(alpha = 0.08f)
                                    else Color.Black.copy(alpha = 0.05f)
                                )
                                .combinedClickable(
                                    onClick = onStartEditing,
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showLongPressMenu = true
                                    }
                                )
                                .padding(horizontal = 12.dp)
                                .testTag("address_field_pill"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    activeTab.isNewTab -> Icons.Rounded.Search
                                    activeTab.isSecure -> Icons.Outlined.Lock
                                    else -> Icons.Rounded.Language
                                },
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (activeTab.isSecure && !activeTab.isNewTab) {
                                    glass.pillAccent
                                } else {
                                    glass.textMuted
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (activeTab.isNewTab) "Search or URL" else activeTab.displayDomain,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.5.sp
                                ),
                                color = if (activeTab.isNewTab) glass.textMuted else glass.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Right controls (Reload, Tabs, Menu)
                        if (!activeTab.isNewTab) {
                            IconButton(
                                onClick = onReloadOrStop,
                                modifier = Modifier.testTag("reload_stop_button")
                            ) {
                                Icon(
                                    imageVector = if (activeTab.isLoading) {
                                        Icons.Rounded.Close
                                    } else {
                                        Icons.Rounded.Refresh
                                    },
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
                                    .size(22.dp)
                                    .border(
                                        width = 1.7.dp,
                                        color = glass.textPrimary,
                                        shape = RoundedCornerShape(7.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (tabCount > 99) "∞" else tabCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = glass.textPrimary
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenMenu,
                            modifier = Modifier.testTag("browser_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Menu",
                                modifier = Modifier.size(22.dp),
                                tint = glass.textPrimary
                            )
                        }
                    }

                    // Slim progress line anchored at bottom of pill
                    if (activeTab.isLoading && !activeTab.isNewTab) {
                        QibrooProgressLine(
                            progress = activeTab.progress,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 22.dp)
                        )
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

@Composable
fun AddressEditingOverlay(
    value: String,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    onValueChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onAskAi: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val suggestions = remember(value, bookmarks, history) {
        val q = value.trim().lowercase()
        val combined = buildList {
            bookmarks.forEach { add(Triple(it.title, it.url, it.faviconUrl)) }
            history.forEach { add(Triple(it.title, it.url, it.faviconUrl)) }
        }.distinctBy { it.second }
        if (q.isEmpty()) combined.take(6)
        else combined.filter {
            it.first.lowercase().contains(q) || it.second.lowercase().contains(q)
        }.take(6)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = if (glass.isDark) 0.56f else 0.28f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {}
        ) {
            if (suggestions.isNotEmpty() || value.isNotBlank()) {
                GlassContainer(
                    shape = RoundedCornerShape(24.dp),
                    cornerRadiusHint = 24.dp,
                    useLiveBlur = false,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(bottom = 10.dp)
                ) {
                    val listState = rememberLazyListState()
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScrollEdgeFades(
                                showTopFade = listState.canScrollBackward,
                                showBottomFade = listState.canScrollForward,
                                fadeLength = 20.dp
                            )
                            .padding(vertical = 6.dp)
                    ) {
                        if (value.isNotBlank()) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onAskAi(value) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                        .testTag("omnibox_ask_ai_chip"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(glass.pillAccent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = glass.onPillAccent
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Ask Qibroo AI",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = glass.textPrimary
                                        )
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = glass.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        items(suggestions, key = { it.second }) { (title, url, fav) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSubmit(url) }
                                    .padding(horizontal = 16.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FaviconBadge(
                                    faviconUrl = fav,
                                    label = title,
                                    size = 28.dp,
                                    monochrome = false
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                                        color = glass.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = glass.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            GlassContainer(
                shape = RoundedCornerShape(30.dp),
                cornerRadiusHint = 30.dp,
                useLiveBlur = true,
                interactive = true,
                shadowElevation = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = glass.pillAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = glass.textPrimary),
                        cursorBrush = SolidColor(glass.pillAccent),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(
                            onGo = { onSubmit(value) }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .testTag("omnibox_input"),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (value.isEmpty()) {
                                    Text(
                                        text = "Search with Qibroo or enter URL",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = glass.textMuted
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                    if (value.isNotEmpty()) {
                        IconButton(onClick = { onValueChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                modifier = Modifier.size(18.dp),
                                tint = glass.textMuted
                            )
                        }
                    }
                    Surface(
                        onClick = { if (value.isNotBlank()) onSubmit(value) else onDismiss() },
                        shape = CircleShape,
                        color = glass.pillAccent,
                        modifier = Modifier.padding(end = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (value.isNotBlank()) {
                                    Icons.AutoMirrored.Rounded.ArrowForward
                                } else {
                                    Icons.Rounded.Close
                                },
                                contentDescription = if (value.isNotBlank()) "Go" else "Cancel",
                                tint = glass.onPillAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
