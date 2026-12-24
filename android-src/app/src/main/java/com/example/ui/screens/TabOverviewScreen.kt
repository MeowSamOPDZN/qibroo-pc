package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BrowserTab
import com.example.data.QibrooUiStyle
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.components.FaviconBadge
import com.example.ui.components.GlassContainer
import com.example.ui.components.LocalIsFastScrolling
import com.example.ui.components.LocalQibrooBackdrop
import com.example.ui.components.QibrooMonochromeBackground
import com.example.ui.components.verticalScrollEdgeFades
import com.example.ui.theme.LocalQibrooGlass
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

@Composable
fun TabOverviewScreen(
    tabs: List<BrowserTab>,
    activeTabId: String,
    tabPreviews: Map<String, Bitmap>,
    searchQuery: String,
    isDark: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onCloseAllTabs: () -> Unit,
    onDone: () -> Unit,
    uiStyle: QibrooUiStyle = QibrooUiStyle.PRISM,
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current
    val isStyled = uiStyle != QibrooUiStyle.CLASSIC
    val accent = uiStyleAccent(uiStyle, isDark)
    val onAccent = if (isDark && (uiStyle == QibrooUiStyle.AURELIA || uiStyle == QibrooUiStyle.HORIZON)) Color(0xFF101318) else if (isStyled) Color.White else glass.onPillAccent
    var showCloseAllDialog by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()

    val filteredTabs = remember(tabs, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) tabs
        else tabs.filter {
            it.title.lowercase().contains(q) || it.url.lowercase().contains(q) || it.displayDomain.lowercase().contains(q)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        val overviewBackdrop = rememberLayerBackdrop()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(overviewBackdrop)
        ) {
            when (uiStyle) {
                QibrooUiStyle.PRISM -> PrismAtmosphericBackground(isDark = isDark)
                QibrooUiStyle.AURELIA -> AureliaAtmosphericBackground(isDark = isDark)
                QibrooUiStyle.HORIZON -> HorizonAtmosphericBackground(isDark = isDark)
                QibrooUiStyle.CLASSIC -> {
                    QibrooMonochromeBackground(isDark = isDark)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (isDark) Color(0x99000000) else Color.White.copy(alpha = 0.25f))
                    )
                }
            }
        }

        CompositionLocalProvider(
            LocalQibrooBackdrop provides overviewBackdrop,
            LocalIsFastScrolling provides gridState.isScrollInProgress
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${tabs.size} ${if (tabs.size == 1) "Tab" else "Tabs"}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = glass.textPrimary
                    )
                    TextButton(
                        onClick = { showCloseAllDialog = true },
                        modifier = Modifier.testTag("close_all_tabs_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = glass.textMuted
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Close All", color = glass.textMuted)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                GlassContainer(
                    shape = RoundedCornerShape(24.dp),
                    cornerRadiusHint = 24.dp,
                    useLiveBlur = false,
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = glass.textMuted,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = glass.textPrimary),
                            cursorBrush = SolidColor(glass.pillAccent),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("search_tabs_input"),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search open tabs…",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = glass.textMuted
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp),
                                    tint = glass.textMuted
                                )
                            }
                        }
                    }
                }
            }

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = 158.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = 110.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScrollEdgeFades(
                        showTopFade = gridState.canScrollBackward,
                        showBottomFade = gridState.canScrollForward,
                        fadeLength = 28.dp
                    )
            ) {
                items(filteredTabs, key = { it.id }) { tab ->
                    TabPreviewCard(
                        tab = tab,
                        isActive = tab.id == activeTabId,
                        previewBitmap = tabPreviews[tab.id],
                        isDark = isDark,
                        uiStyle = uiStyle,
                        onSelect = { onSelectTab(tab.id) },
                        onClose = { onCloseTab(tab.id) }
                    )
                }
            }
        }

        // Bottom floating liquid glass overview bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassContainer(
                shape = CircleShape,
                cornerRadiusHint = 32.dp,
                useLiveBlur = true,
                shadowElevation = 14.dp,
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onNewTab,
                        modifier = Modifier.testTag("overview_new_tab_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "New tab",
                                tint = onAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Text(
                        text = if (isStyled) "Tabs" else "Qibroo Overview",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.textMuted
                    )

                    TextButton(
                        onClick = onDone,
                        modifier = Modifier.testTag("overview_done_button")
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isStyled) accent else glass.textPrimary
                        )
                    }
                }
            }
        }
        }
    }

    if (showCloseAllDialog) {
        AlertDialog(
            onDismissRequest = { showCloseAllDialog = false },
            title = { Text("Close all tabs?") },
            text = { Text("This closes all ${tabs.size} open tabs and opens a fresh New Tab.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCloseAllDialog = false
                        onCloseAllTabs()
                    }
                ) {
                    Text("Close All", color = glass.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloseAllDialog = false }) {
                    Text("Cancel", color = glass.textMuted)
                }
            }
        )
    }
}

@Composable
private fun TabPreviewCard(
    tab: BrowserTab,
    isActive: Boolean,
    previewBitmap: Bitmap?,
    isDark: Boolean,
    uiStyle: QibrooUiStyle = QibrooUiStyle.PRISM,
    onSelect: () -> Unit,
    onClose: () -> Unit
) {
    val glass = LocalQibrooGlass.current
    val corner = if (uiStyle != QibrooUiStyle.CLASSIC) 26.dp else 22.dp
    val shape = RoundedCornerShape(corner)
    val previewImageBitmap = remember(previewBitmap) { previewBitmap?.asImageBitmap() }
    val activeBorderColor = uiStyleAccent(uiStyle, isDark)

    GlassContainer(
        shape = shape,
        cornerRadiusHint = corner,
        useLiveBlur = false,
        shadowElevation = if (isActive) 16.dp else 9.dp,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.76f)
            .then(
                if (isActive) {
                    Modifier.border(
                        width = 2.dp,
                        color = activeBorderColor,
                        shape = shape
                    )
                } else Modifier
            )
            .clickable(onClick = onSelect)
            .testTag("tab_card_${tab.id}")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (tab.isNewTab) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_qibroo_logo_nobg),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    FaviconBadge(
                        faviconUrl = tab.faviconUrl,
                        label = tab.title,
                        size = 20.dp,
                        monochrome = false
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tab.title.ifBlank { tab.displayDomain },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    color = glass.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_tab_${tab.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close tab",
                        modifier = Modifier.size(16.dp),
                        tint = glass.textMuted
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 6.dp, end = 6.dp, bottom = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isDark) Color(0xFF0E0E10) else Color.White)
            ) {
                if (tab.isNewTab) {
                    QibrooMonochromeBackground(isDark = isDark)
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_qibroo_logo_nobg),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Start Page",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textPrimary.copy(alpha = 0.85f)
                        )
                    }
                } else if (previewImageBitmap != null) {
                    Image(
                        bitmap = previewImageBitmap,
                        contentDescription = "${tab.title} preview",
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    if (isDark) listOf(Color(0xFF18181B), Color(0xFF27272A))
                                    else listOf(Color(0xFFEEEEF1), Color(0xFFDCDCE2))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FaviconBadge(
                                faviconUrl = tab.faviconUrl,
                                label = tab.displayDomain,
                                size = 40.dp,
                                shape = RoundedCornerShape(12.dp),
                                monochrome = false
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = tab.displayDomain,
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
