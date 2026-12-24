package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HistoryEntity
import com.example.data.ShortcutTile
import com.example.data.UrlUtils
import com.example.ui.components.FaviconBadge
import com.example.ui.components.GlassContainer
import com.example.ui.components.LiquidGlassAskAiButton
import com.example.ui.components.horizontalScrollEdgeFades
import com.example.ui.components.verticalScrollEdgeFades
import com.example.ui.theme.LocalQibrooGlass
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun NewTabScreen(
    isDark: Boolean,
    recentHistory: List<HistoryEntity>,
    onSearchTap: () -> Unit,
    onAskAiTap: () -> Unit,
    onShortcutTap: (String) -> Unit,
    onScrollingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current
    val scrollState = rememberScrollState()
    val recentsListState = rememberLazyListState()

    LaunchedEffect(scrollState.isScrollInProgress) {
        onScrollingChanged(scrollState.isScrollInProgress)
    }

    val distinctRecents = remember(recentHistory) {
        recentHistory.distinctBy { it.url }.take(6)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF))
    ) {
        Column(
            modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .verticalScrollEdgeFades(
                        showTopFade = scrollState.canScrollBackward,
                        showBottomFade = scrollState.canScrollForward,
                        fadeLength = 36.dp
                    )
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
                    .padding(top = 28.dp, bottom = 124.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Transparent-background Qibroo brand logo directly on New Tab
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_qibroo_logo_nobg),
                            contentDescription = "Qibroo logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Qibroo",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.2.sp
                            ),
                            color = glass.textPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    // Greeting + Clock (isolated state scope so ticks only recompose these 3 Texts)
                    ClockHeader()

                    Spacer(modifier = Modifier.height(28.dp))

                    // Unified Liquid Glass Search Box
                    GlassContainer(
                        shape = RoundedCornerShape(30.dp),
                        cornerRadiusHint = 30.dp,
                        useLiveBlur = false,
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSearchTap)
                            .testTag("new_tab_search_box")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = glass.textPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Search with Qibroo or enter URL",
                                style = MaterialTheme.typography.bodyLarge,
                                color = glass.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    LiquidGlassAskAiButton(
                        onClick = onAskAiTap,
                        modifier = Modifier
                            .width(260.dp)
                            .height(68.dp)
                    )

                    Spacer(modifier = Modifier.height(30.dp))

                    // Shortcut Grid (4 x 2) with colorful favicons + real MNAI/Meowqara logos
                    val rows = remember { UrlUtils.defaultShortcuts.chunked(4) }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { tile ->
                                    ShortcutTileCard(
                                        tile = tile,
                                        onClick = { onShortcutTap(tile.url) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    if (distinctRecents.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(28.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Continue browsing",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = glass.textPrimary.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            state = recentsListState,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScrollEdgeFades(
                                    showLeftFade = recentsListState.canScrollBackward,
                                    showRightFade = recentsListState.canScrollForward,
                                    fadeLength = 28.dp
                                )
                        ) {
                            items(distinctRecents, key = { it.id }) { item ->
                                GlassContainer(
                                    shape = RoundedCornerShape(18.dp),
                                    cornerRadiusHint = 18.dp,
                                    useLiveBlur = false,
                                    shadowElevation = 8.dp,
                                    modifier = Modifier
                                        .widthIn(min = 140.dp, max = 190.dp)
                                        .clickable { onShortcutTap(item.url) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FaviconBadge(
                                            faviconUrl = item.faviconUrl,
                                            label = item.title,
                                            size = 24.dp,
                                            fallbackTint = Color(0xFFE4E4EC),
                                            monochrome = false
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = glass.textPrimary,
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
        }
    }

@Composable
private fun ClockHeader() {
    val glass = LocalQibrooGlass.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val locale = remember { Locale.getDefault() }
    val clockFormat = remember(locale) { SimpleDateFormat("HH:mm", locale) }
    val dateFormat = remember(locale) { SimpleDateFormat("EEEE, MMMM d", locale) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val clockText = remember(nowMillis, clockFormat) { clockFormat.format(Date(nowMillis)) }
    val dateText = remember(nowMillis, dateFormat) { dateFormat.format(Date(nowMillis)) }
    val greeting = remember(nowMillis) {
        val hour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Quiet night browsing"
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = clockText,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 64.sp,
                lineHeight = 68.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = glass.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
            color = glass.textPrimary.copy(alpha = 0.88f)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = dateText,
            style = MaterialTheme.typography.bodyMedium,
            color = glass.textMuted
        )
    }
}

@Composable
private fun ShortcutTileCard(
    tile: ShortcutTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag("shortcut_${tile.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassContainer(
            shape = RoundedCornerShape(22.dp),
            cornerRadiusHint = 22.dp,
            useLiveBlur = false,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                FaviconBadge(
                    faviconUrl = UrlUtils.faviconUrlFor(tile.domain),
                    label = tile.title,
                    size = 40.dp,
                    fallbackTint = Color(tile.fallbackTint),
                    shape = RoundedCornerShape(12.dp),
                    monochrome = false,
                    localIconRes = tile.localIconRes,
                    darkBadge = tile.darkIconSurface
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = tile.title,
            style = MaterialTheme.typography.labelMedium,
            color = glass.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
