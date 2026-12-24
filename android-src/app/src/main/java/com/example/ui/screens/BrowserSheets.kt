package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiMessage
import com.example.data.BookmarkEntity
import com.example.data.BrowserSettings
import com.example.data.BrowserSheet
import com.example.data.BrowserTab
import com.example.data.DownloadEntity
import com.example.data.GlassDisableReason
import com.example.data.HistoryEntity
import com.example.data.QibrooUiStyle
import com.example.data.SearchEngineOption
import com.example.data.UrlUtils
import com.example.ui.components.ConnectedAskAiComposer
import com.example.ui.components.FaviconBadge
import com.example.ui.components.GlassContainer
import com.example.ui.components.QibrooGlassMaterial
import com.example.ui.components.horizontalScrollEdgeFades
import com.example.ui.components.verticalScrollEdgeFades
import com.example.ui.theme.LocalQibrooGlass
import com.example.ui.theme.QibrooError
import androidx.compose.material.icons.outlined.OpenInNew
import kotlin.math.roundToInt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BrowserSheetsHost(
    activeSheet: BrowserSheet,
    activeTab: BrowserTab,
    isBookmarked: Boolean,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    downloads: List<DownloadEntity>,
    settings: BrowserSettings,
    aiMessages: List<AiMessage>,
    isAiGenerating: Boolean,
    onDismiss: () -> Unit,
    onOpenSheet: (BrowserSheet) -> Unit,
    onNewTab: () -> Unit,
    onNavigate: (String) -> Unit,
    onCopyLink: () -> Unit,
    onShare: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleDesktop: () -> Unit,
    onOpenExternal: () -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onDeleteDownload: (Long) -> Unit,
    onClearDownloads: () -> Unit,
    onOpenDownloadsApp: () -> Unit,
    onSetGlassEnabled: (Boolean) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetSearchEngine: (String) -> Unit,
    onSetUiStyle: (String) -> Unit,
    onSendAiPrompt: (String, Boolean) -> Unit,
    onClearAiChat: () -> Unit,
    onCopyText: (String) -> Unit
) {
    val glass = LocalQibrooGlass.current
    var dragOffsetY by remember(activeSheet) { mutableFloatStateOf(0f) }
    var showAppearancePage by remember(activeSheet) { mutableStateOf(false) }
    var isSettingsFullPage by remember(activeSheet) { mutableStateOf(false) }

    val isCompactAppearance = activeSheet == BrowserSheet.SETTINGS && showAppearancePage && !isSettingsFullPage
    val isFullPageAppearance = activeSheet == BrowserSheet.SETTINGS && showAppearancePage && isSettingsFullPage

    val sheetCornerRadius by animateDpAsState(
        targetValue = if (isFullPageAppearance) 0.dp else 32.dp,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "sheet_corner_radius"
    )

    // Back from either Appearance mode returns directly to the draggable Settings pop-up
    val returnToSettingsPopup: () -> Unit = {
        isSettingsFullPage = false
        showAppearancePage = false
        dragOffsetY = 0f
    }

    BackHandler(enabled = activeSheet == BrowserSheet.SETTINGS && showAppearancePage) {
        returnToSettingsPopup()
    }

    AnimatedVisibility(
        visible = activeSheet != BrowserSheet.NONE,
        enter = fadeIn(animationSpec = tween(180)),
        exit = fadeOut(animationSpec = tween(160)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (glass.isDark) 0.52f else 0.28f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !isFullPageAppearance,
                    onClick = onDismiss
                )
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            val dragModifier = if (!isCompactAppearance && !isFullPageAppearance) {
                Modifier.pointerInput(activeSheet) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragOffsetY > 140f) {
                                onDismiss()
                            }
                            dragOffsetY = 0f
                        },
                        onDragCancel = { dragOffsetY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            val next = dragOffsetY + dragAmount
                            if (next >= 0f) dragOffsetY = next
                        }
                    )
                }
            } else {
                Modifier
            }

            val sizeModifier = when {
                isFullPageAppearance -> Modifier.fillMaxSize()
                isCompactAppearance -> Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.70f)
                else -> Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
            }

            GlassContainer(
                shape = RoundedCornerShape(
                    topStart = sheetCornerRadius,
                    topEnd = sheetCornerRadius
                ),
                cornerRadiusHint = sheetCornerRadius,
                useLiveBlur = true,
                blurRadius = QibrooGlassMaterial.BLUR_RADIUS,
                shadowElevation = if (isFullPageAppearance) 0.dp else 20.dp,
                modifier = Modifier
                    .animateEnterExit(
                        enter = slideInVertically(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            initialOffsetY = { it / 2 }
                        ) + fadeIn(tween(180)),
                        exit = slideOutVertically(
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                            targetOffsetY = { it / 2 }
                        ) + fadeOut(tween(150))
                    )
                    .then(sizeModifier)
                    .offset {
                        IntOffset(
                            0,
                            if (isFullPageAppearance) 0 else dragOffsetY.roundToInt()
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .then(dragModifier)
            ) {
                    val bottomSafeInsets = WindowInsets.navigationBars.exclude(WindowInsets.ime)
                    val containerModifier = if (isFullPageAppearance) {
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(bottomSafeInsets)
                    } else if (isCompactAppearance) {
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(bottomSafeInsets)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(bottomSafeInsets)
                    }

                    Column(modifier = containerModifier) {
                        // Pill drag handle (hidden in full-page Appearance mode)
                        if (!isFullPageAppearance) {
                            val handleGestureModifier = if (isCompactAppearance) {
                                Modifier.pointerInput(activeSheet, showAppearancePage, isSettingsFullPage) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            when {
                                                dragOffsetY < -55f -> isSettingsFullPage = true
                                                dragOffsetY > 140f -> onDismiss()
                                            }
                                            dragOffsetY = 0f
                                        },
                                        onDragCancel = { dragOffsetY = 0f },
                                        onVerticalDrag = { _, dragAmount ->
                                            dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(-160f)
                                        }
                                    )
                                }
                            } else {
                                Modifier
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .then(handleGestureModifier)
                                    .padding(top = 12.dp, bottom = 10.dp)
                                    .testTag("sheet_drag_handle"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(42.dp)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(glass.textMuted.copy(alpha = 0.45f))
                                )
                            }
                        }

                        when (activeSheet) {
                            BrowserSheet.MENU -> MenuSheetContent(
                                activeTab = activeTab,
                                isBookmarked = isBookmarked,
                                bookmarksCount = bookmarks.size,
                                historyCount = history.size,
                                downloadsCount = downloads.size,
                                onNewTab = {
                                    onDismiss()
                                    onNewTab()
                                },
                                onToggleBookmark = {
                                    onToggleBookmark()
                                    onDismiss()
                                },
                                onCopyLink = {
                                    onCopyLink()
                                    onDismiss()
                                },
                                onShare = {
                                    onShare()
                                    onDismiss()
                                },
                                onToggleDesktop = {
                                    onToggleDesktop()
                                    onDismiss()
                                },
                                onOpenExternal = {
                                    onOpenExternal()
                                    onDismiss()
                                },
                                onOpenSheet = onOpenSheet
                            )

                            BrowserSheet.BOOKMARKS -> BookmarksSheetContent(
                                bookmarks = bookmarks,
                                onOpenUrl = {
                                    onDismiss()
                                    onNavigate(it)
                                },
                                onDelete = onDeleteBookmark
                            )

                            BrowserSheet.HISTORY -> HistorySheetContent(
                                history = history,
                                onOpenUrl = {
                                    onDismiss()
                                    onNavigate(it)
                                },
                                onDelete = onDeleteHistoryItem,
                                onClearAll = onClearHistory
                            )

                            BrowserSheet.DOWNLOADS -> DownloadsSheetContent(
                                downloads = downloads,
                                onOpenDownloadsApp = onOpenDownloadsApp,
                                onDelete = onDeleteDownload,
                                onClearAll = onClearDownloads
                            )

                            BrowserSheet.SETTINGS -> SettingsSheetContent(
                                settings = settings,
                                showAppearancePage = showAppearancePage,
                                isAppearanceFullPage = isSettingsFullPage,
                                onOpenAppearance = {
                                    dragOffsetY = 0f
                                    isSettingsFullPage = false
                                    showAppearancePage = true
                                },
                                onBackFromAppearance = returnToSettingsPopup,
                                onSetGlassEnabled = onSetGlassEnabled,
                                onSetDarkMode = onSetDarkMode,
                                onSetSearchEngine = onSetSearchEngine,
                                onSetUiStyle = onSetUiStyle,
                                modifier = if (showAppearancePage) Modifier.weight(1f) else Modifier
                            )

                            BrowserSheet.ASK_AI -> AskAiSheetContent(
                                activeTab = activeTab,
                                messages = aiMessages,
                                isGenerating = isAiGenerating,
                                onSendPrompt = onSendAiPrompt,
                                onClearChat = onClearAiChat,
                                onCopyText = onCopyText,
                                onOpenSite = { url ->
                                    onDismiss()
                                    onNavigate(url)
                                }
                            )

                            BrowserSheet.NONE -> Unit
                        }
                    }
                }
            }
        }
    }

@Composable
private fun MenuSheetContent(
    activeTab: BrowserTab,
    isBookmarked: Boolean,
    bookmarksCount: Int,
    historyCount: Int,
    downloadsCount: Int,
    onNewTab: () -> Unit,
    onToggleBookmark: () -> Unit,
    onCopyLink: () -> Unit,
    onShare: () -> Unit,
    onToggleDesktop: () -> Unit,
    onOpenExternal: () -> Unit,
    onOpenSheet: (BrowserSheet) -> Unit
) {
    val glass = LocalQibrooGlass.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        // Header pill with current page info
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!activeTab.isNewTab) {
                FaviconBadge(
                    faviconUrl = activeTab.faviconUrl,
                    label = activeTab.title,
                    size = 38.dp,
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeTab.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeTab.displayDomain,
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textMuted
                    )
                }
            } else {
                Text(
                    text = "Qibroo Menu",
                    style = MaterialTheme.typography.headlineSmall,
                    color = glass.textPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Quick Action Tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickMenuTile(
                icon = Icons.Rounded.Add,
                label = "New Tab",
                enabled = true,
                onClick = onNewTab,
                modifier = Modifier.weight(1f)
            )
            QuickMenuTile(
                icon = if (isBookmarked) Icons.Rounded.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                label = if (isBookmarked) "Saved" else "Bookmark",
                enabled = !activeTab.isNewTab,
                onClick = onToggleBookmark,
                modifier = Modifier.weight(1f)
            )
            QuickMenuTile(
                icon = Icons.Rounded.ContentCopy,
                label = "Copy",
                enabled = !activeTab.isNewTab,
                onClick = onCopyLink,
                modifier = Modifier.weight(1f)
            )
            QuickMenuTile(
                icon = Icons.Outlined.Share,
                label = "Share",
                enabled = !activeTab.isNewTab,
                onClick = onShare,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Primary Destination Rows using the same unified liquid glass style (no extra blur pass)
        GlassContainer(
            shape = RoundedCornerShape(22.dp),
            cornerRadiusHint = 22.dp,
            useLiveBlur = false,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                MenuRowItem(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Ask Qibroo AI",
                    subtitle = "Instant answers & page summary",
                    accent = glass.textPrimary,
                    onClick = { onOpenSheet(BrowserSheet.ASK_AI) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                MenuRowItem(
                    icon = Icons.Outlined.Bookmarks,
                    title = "Bookmarks",
                    trailing = "$bookmarksCount",
                    onClick = { onOpenSheet(BrowserSheet.BOOKMARKS) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                MenuRowItem(
                    icon = Icons.Outlined.History,
                    title = "History",
                    trailing = "$historyCount",
                    onClick = { onOpenSheet(BrowserSheet.HISTORY) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                MenuRowItem(
                    icon = Icons.Outlined.Download,
                    title = "Downloads",
                    trailing = "$downloadsCount",
                    onClick = { onOpenSheet(BrowserSheet.DOWNLOADS) }
                )
                if (!activeTab.isNewTab) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    MenuRowItem(
                        icon = if (activeTab.isDesktopSite) Icons.Outlined.PhoneAndroid else Icons.Outlined.DesktopWindows,
                        title = if (activeTab.isDesktopSite) "Request Mobile Site" else "Request Desktop Site",
                        onClick = onToggleDesktop
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    MenuRowItem(
                        icon = Icons.Outlined.OpenInBrowser,
                        title = "Open in External Browser",
                        onClick = onOpenExternal
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                MenuRowItem(
                    icon = Icons.Outlined.Settings,
                    title = "Settings",
                    subtitle = "Appearance, theme & search",
                    onClick = { onOpenSheet(BrowserSheet.SETTINGS) }
                )
            }
        }
    }
}

@Composable
private fun QuickMenuTile(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current
    GlassContainer(
        shape = RoundedCornerShape(18.dp),
        cornerRadiusHint = 18.dp,
        useLiveBlur = false,
        shadowElevation = 6.dp,
        modifier = modifier.clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) glass.textPrimary else glass.textMuted.copy(alpha = 0.4f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = if (enabled) glass.textPrimary else glass.textMuted.copy(alpha = 0.4f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MenuRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: String? = null,
    accent: Color? = null,
    onClick: () -> Unit
) {
    val glass = LocalQibrooGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent ?: glass.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = glass.textPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textMuted
                )
            }
        }
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = glass.textMuted
            )
        }
    }
}

@Composable
private fun BookmarksSheetContent(
    bookmarks: List<BookmarkEntity>,
    onOpenUrl: (String) -> Unit,
    onDelete: (Long) -> Unit
) {
    val glass = LocalQibrooGlass.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 520.dp)
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Text(
            text = "Bookmarks",
            style = MaterialTheme.typography.headlineSmall,
            color = glass.textPrimary
        )
        Spacer(modifier = Modifier.height(14.dp))
        if (bookmarks.isEmpty()) {
            EmptySheetMessage(
                icon = Icons.Outlined.Bookmarks,
                message = "No bookmarks yet. Long-press the address bar to save your favorite sites."
            )
        } else {
            val bmListState = rememberLazyListState()
            LazyColumn(
                state = bmListState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScrollEdgeFades(
                    showTopFade = bmListState.canScrollBackward,
                    showBottomFade = bmListState.canScrollForward,
                    fadeLength = 24.dp
                )
            ) {
                items(bookmarks, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(glass.softFill)
                            .clickable { onOpenUrl(item.url) }
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FaviconBadge(item.faviconUrl, item.title, size = 32.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = glass.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = UrlUtils.extractDomain(item.url),
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textMuted,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove bookmark",
                                tint = glass.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySheetContent(
    history: List<HistoryEntity>,
    onOpenUrl: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    val glass = LocalQibrooGlass.current
    val timeFormatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 540.dp)
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "History",
                style = MaterialTheme.typography.headlineSmall,
                color = glass.textPrimary
            )
            if (history.isNotEmpty()) {
                TextButton(onClick = onClearAll) {
                    Text("Clear All", color = glass.textPrimary)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (history.isEmpty()) {
            EmptySheetMessage(
                icon = Icons.Outlined.History,
                message = "Pages you visit in Qibroo will appear here."
            )
        } else {
            val histListState = rememberLazyListState()
            LazyColumn(
                state = histListState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScrollEdgeFades(
                    showTopFade = histListState.canScrollBackward,
                    showBottomFade = histListState.canScrollForward,
                    fadeLength = 24.dp
                )
            ) {
                items(history, key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(glass.softFill)
                            .clickable { onOpenUrl(entry.url) }
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FaviconBadge(entry.faviconUrl, entry.title, size = 30.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = glass.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${UrlUtils.extractDomain(entry.url)} · ${timeFormatter.format(Date(entry.visitedAt))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textMuted,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { onDelete(entry.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete history item",
                                tint = glass.textMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadsSheetContent(
    downloads: List<DownloadEntity>,
    onOpenDownloadsApp: () -> Unit,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    val glass = LocalQibrooGlass.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 520.dp)
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Downloads",
                style = MaterialTheme.typography.headlineSmall,
                color = glass.textPrimary
            )
            if (downloads.isNotEmpty()) {
                TextButton(onClick = onClearAll) {
                    Text("Clear List", color = glass.textPrimary)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (downloads.isEmpty()) {
            EmptySheetMessage(
                icon = Icons.Outlined.Download,
                message = "No downloads recorded yet. Files you download in tabs will show up here."
            )
        } else {
            val dlListState = rememberLazyListState()
            LazyColumn(
                state = dlListState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScrollEdgeFades(
                    showTopFade = dlListState.canScrollBackward,
                    showBottomFade = dlListState.canScrollForward,
                    fadeLength = 24.dp
                )
            ) {
                items(downloads, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(glass.softFill)
                            .clickable(onClick = onOpenDownloadsApp)
                            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(glass.barFill),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.InsertDriveFile,
                                contentDescription = null,
                                tint = glass.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.fileName,
                                style = MaterialTheme.typography.titleSmall,
                                color = glass.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${UrlUtils.formatBytes(item.contentLength)} · ${item.status}",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textMuted
                            )
                        }
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Remove download entry",
                                tint = glass.textMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSheetContent(
    settings: BrowserSettings,
    showAppearancePage: Boolean,
    isAppearanceFullPage: Boolean,
    onOpenAppearance: () -> Unit,
    onBackFromAppearance: () -> Unit,
    onSetGlassEnabled: (Boolean) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetSearchEngine: (String) -> Unit,
    onSetUiStyle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current

    AnimatedContent(
        targetState = showAppearancePage,
        modifier = modifier.fillMaxWidth(),
        transitionSpec = {
            if (targetState) {
                (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(180)))
                    .togetherWith(slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -it / 4 } + fadeOut(tween(130)))
            } else {
                (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(180)))
                    .togetherWith(slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(130)))
            }
        },
        label = "settings_subpage_transition"
    ) { inAppearance ->
        if (inAppearance) {
            AppearanceSettingsContent(
                settings = settings,
                isFullPage = isAppearanceFullPage,
                onBack = onBackFromAppearance,
                onSetUiStyle = onSetUiStyle,
                onSetDarkMode = onSetDarkMode,
                onSetGlassEnabled = onSetGlassEnabled,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = glass.textPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))

                // New Appearance sub-setting card
                GlassContainer(
                    shape = RoundedCornerShape(22.dp),
                    cornerRadiusHint = 22.dp,
                    useLiveBlur = false,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAppearance() }
                        .testTag("settings_appearance_row")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(uiStyleGradient(settings.uiStyle, settings.darkMode)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = if (settings.darkMode && (settings.uiStyle == QibrooUiStyle.AURELIA || settings.uiStyle == QibrooUiStyle.HORIZON)) {
                                    Color(0xFF101318)
                                } else if (!settings.darkMode && settings.uiStyle == QibrooUiStyle.CLASSIC) {
                                    Color(0xFF101318)
                                } else {
                                    Color.White
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Appearance",
                                style = MaterialTheme.typography.bodyLarge,
                                color = glass.textPrimary
                            )
                            Text(
                                text = "${settings.uiStyle.displayName} UI · 4 styles available",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (settings.uiStyle != QibrooUiStyle.CLASSIC) {
                                        uiStyleAccent(settings.uiStyle, settings.darkMode).copy(alpha = 0.14f)
                                    } else {
                                        glass.softFill
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = settings.uiStyle.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = if (settings.uiStyle != QibrooUiStyle.CLASSIC) {
                                    uiStyleAccent(settings.uiStyle, settings.darkMode)
                                } else {
                                    glass.textMuted
                                }
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open Appearance",
                            tint = glass.textMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                GlassContainer(
                    shape = RoundedCornerShape(22.dp),
                    cornerRadiusHint = 22.dp,
                    useLiveBlur = false,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        val glassSubtitle = when {
                            !settings.glassEnabled -> "Off — clean flat translucent surfaces"
                            glass.disableReason == GlassDisableReason.BATTERY_SAVER -> "Paused automatically for Battery Saver"
                            glass.disableReason == GlassDisableReason.LOW_END_DEVICE -> "Using flat mode for smooth speed on this device"
                            glass.disableReason == GlassDisableReason.OLD_ANDROID -> "Using flat mode on this Android version"
                            else -> "13% frosted blur, 10% blue tint & edge light"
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
                                Text("Liquid Glass Effects", style = MaterialTheme.typography.bodyLarge, color = glass.textPrimary)
                                Text(glassSubtitle, style = MaterialTheme.typography.bodySmall, color = glass.textMuted)
                            }
                            Switch(
                                checked = settings.glassEnabled,
                                onCheckedChange = onSetGlassEnabled,
                                modifier = Modifier.testTag("setting_glass_toggle")
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = glass.textPrimary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Dark Mode", style = MaterialTheme.typography.bodyLarge, color = glass.textPrimary)
                                Text("Switch between light and dark theme", style = MaterialTheme.typography.bodySmall, color = glass.textMuted)
                            }
                            Switch(
                                checked = settings.darkMode,
                                onCheckedChange = onSetDarkMode,
                                modifier = Modifier.testTag("setting_dark_toggle")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Search Engine",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                val engineRowState = rememberLazyListState()
                LazyRow(
                    state = engineRowState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScrollEdgeFades(
                        showLeftFade = engineRowState.canScrollBackward,
                        showRightFade = engineRowState.canScrollForward,
                        fadeLength = 24.dp
                    )
                ) {
                    items(SearchEngineOption.entries, key = { it.id }) { engine ->
                        val selected = settings.searchEngineId == engine.id
                        Surface(
                            onClick = { onSetSearchEngine(engine.id) },
                            shape = CircleShape,
                            color = if (selected) glass.pillAccent else glass.softFill
                        ) {
                            Text(
                                text = engine.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = if (selected) glass.onPillAccent else glass.textPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AskAiSheetContent(
    activeTab: BrowserTab,
    messages: List<AiMessage>,
    isGenerating: Boolean,
    onSendPrompt: (String, Boolean) -> Unit,
    onClearChat: () -> Unit,
    onCopyText: (String) -> Unit,
    onOpenSite: (String) -> Unit
) {
    val glass = LocalQibrooGlass.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var promptText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(if (isImeVisible) 0.92f else 0.76f)
            .heightIn(max = 640.dp)
            .padding(horizontal = 18.dp)
            .padding(bottom = if (isImeVisible) 10.dp else 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(glass.pillAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = glass.onPillAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Ask Qibroo AI",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                    Text(
                        text = "Powered by MNAI",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textMuted
                    )
                }
            }
            if (messages.isNotEmpty() && !isGenerating) {
                TextButton(onClick = onClearChat) {
                    Text("Clear", color = glass.textMuted)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Flexible middle region keeps the connected Ask anything + Send composer anchored at the bottom from the start
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "How can I help you browse?",
                        style = MaterialTheme.typography.titleLarge,
                        color = glass.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val suggestionsRowState = rememberLazyListState()
                    LazyRow(
                        state = suggestionsRowState,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        modifier = Modifier.horizontalScrollEdgeFades(
                            showLeftFade = suggestionsRowState.canScrollBackward,
                            showRightFade = suggestionsRowState.canScrollForward,
                            fadeLength = 26.dp
                        )
                    ) {
                        val suggestions = buildList {
                            if (!activeTab.isNewTab) {
                                add("Summarize ${activeTab.displayDomain}" to true)
                            }
                            add("Explain quantum computing simply" to false)
                            add("Quick dinner ideas in 15 mins" to false)
                            add("Write a crisp bio" to false)
                        }
                        items(suggestions) { (label, includePage) ->
                            Surface(
                                onClick = { onSendPrompt(label, includePage) },
                                shape = CircleShape,
                                color = glass.softFill
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = glass.textPrimary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScrollEdgeFades(
                            showTopFade = listState.canScrollBackward,
                            showBottomFade = listState.canScrollForward,
                            fadeLength = 28.dp
                        ),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Column(
                                modifier = Modifier
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 20.dp,
                                            topEnd = 20.dp,
                                            bottomStart = if (msg.isUser) 20.dp else 6.dp,
                                            bottomEnd = if (msg.isUser) 6.dp else 20.dp
                                        )
                                    )
                                    .background(
                                        when {
                                            msg.isError -> QibrooError.copy(alpha = 0.14f)
                                            msg.isUser -> glass.pillAccent
                                            else -> glass.softFill
                                        }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .widthIn(max = 290.dp)
                            ) {
                                if (msg.isStreaming && msg.text.isEmpty()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = glass.pillAccent
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Thinking…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = glass.textMuted
                                        )
                                    }
                                } else {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                                        color = when {
                                            msg.isError -> glass.textPrimary
                                            msg.isUser -> glass.onPillAccent
                                            else -> glass.textPrimary
                                        }
                                    )
                                    if (!msg.openedDomain.isNullOrBlank() && !msg.openedUrl.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            onClick = { onOpenSite(msg.openedUrl) },
                                            shape = CircleShape,
                                            color = glass.blueTint.copy(alpha = 0.20f),
                                            modifier = Modifier.testTag("ai_opened_site_chip")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.OpenInNew,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp),
                                                    tint = glass.textPrimary
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Opened ${msg.openedDomain}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = glass.textPrimary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    if (!msg.isUser && !msg.isStreaming && !msg.isError) {
                                        Row(
                                            modifier = Modifier.align(Alignment.End),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(onClick = { onCopyText(msg.text) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = "Copy reply",
                                                    modifier = Modifier.size(15.dp),
                                                    tint = glass.textMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        ConnectedAskAiComposer(
            value = promptText,
            onValueChange = { promptText = it },
            onSend = {
                if (promptText.isNotBlank() && !isGenerating) {
                    val toSend = promptText
                    promptText = ""
                    onSendPrompt(toSend, !activeTab.isNewTab)
                }
            },
            isGenerating = isGenerating,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun EmptySheetMessage(
    icon: ImageVector,
    message: String
) {
    val glass = LocalQibrooGlass.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = glass.textMuted.copy(alpha = 0.55f),
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = glass.textMuted,
            textAlign = TextAlign.Center
        )
    }
}
