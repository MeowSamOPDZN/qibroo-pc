package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HistoryEntity
import com.example.data.ShortcutTile
import com.example.data.UrlUtils
import com.example.ui.components.FaviconBadge
import com.example.ui.components.horizontalScrollEdgeFades
import com.example.ui.components.verticalScrollEdgeFades
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Horizon spatial alpine palette:
 * Crisp glacier sky & brushed titanium in Light mode; deep polar night & emerald-teal aurora in Dark mode.
 */
object HorizonPalette {
    val LightBase = Color(0xFFEEF4F7)
    val DarkBase = Color(0xFF040A0D)

    val LightDockBg = Color(0xFFECF3F6)
    val DarkDockBg = Color(0xFF071015)

    val LightSurface = Color(0xD8F9FCFD)
    val DarkSurface = Color(0xCC0D181E)

    val LightInk = Color(0xFF0B1C22)
    val DarkInk = Color(0xFFEEF8F9)

    val LightMuted = Color(0xFF4D6B75)
    val DarkMuted = Color(0xFF83A4AE)

    val TealLight = Color(0xFF0D9488)
    val TealDark = Color(0xFF2DD4BF)
    val CyanLight = Color(0xFF0284C7)
    val CyanDark = Color(0xFF38BDF8)

    fun accent(isDark: Boolean): Color = if (isDark) TealDark else TealLight
    fun ink(isDark: Boolean): Color = if (isDark) DarkInk else LightInk
    fun muted(isDark: Boolean): Color = if (isDark) DarkMuted else LightMuted
    fun surface(isDark: Boolean): Color = if (isDark) DarkSurface else LightSurface
    fun dockColor(isDark: Boolean): Color = if (isDark) DarkDockBg else LightDockBg
    fun glassTint(isDark: Boolean): Color = if (isDark) Color(0x1A2DD4BF) else Color(0x140D9488)
    fun glassBase(isDark: Boolean): Color = if (isDark) Color(0xFF0B171D) else Color(0xFFF6FBFC)

    fun auroraGradient(isDark: Boolean): Brush = Brush.linearGradient(
        if (isDark) listOf(TealDark, CyanDark, Color(0xFF818CF8))
        else listOf(TealLight, CyanLight, Color(0xFF0EA5A4))
    )

    fun rimBrush(isDark: Boolean): Brush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(Color(0x885EEAD4), Color(0x3338BDF8), Color(0x18FFFFFF), Color(0x4C2DD4BF))
        } else {
            listOf(Color(0xFCFFFFFF), Color(0x8C99F6E4), Color(0x1E0D9488), Color(0xE6FFFFFF))
        },
        start = Offset.Zero,
        end = Offset(420f, 320f)
    )
}

@Composable
fun HorizonAtmosphericBackground(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val base = if (isDark) HorizonPalette.DarkBase else HorizonPalette.LightBase
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(base)
    ) {
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) listOf(Color(0x382DD4BF), Color(0x140D9488), Color.Transparent)
                else listOf(Color(0x3A5EEAD4), Color(0x140D9488), Color.Transparent),
                center = Offset(w * 0.20f, h * 0.14f),
                radius = w * 0.96f
            ),
            radius = w * 0.96f,
            center = Offset(w * 0.20f, h * 0.14f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) listOf(Color(0x2E38BDF8), Color(0x0E0284C7), Color.Transparent)
                else listOf(Color(0x387DD3FC), Color(0x120284C7), Color.Transparent),
                center = Offset(w * 0.90f, h * 0.24f),
                radius = w * 0.84f
            ),
            radius = w * 0.84f,
            center = Offset(w * 0.90f, h * 0.24f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) listOf(Color(0x262DD4BF), Color(0x0E38BDF8), Color.Transparent)
                else listOf(Color(0x2E5EEAD4), Color(0x107DD3FC), Color.Transparent),
                center = Offset(w * 0.50f, h * 0.90f),
                radius = w * 0.92f
            ),
            radius = w * 0.92f,
            center = Offset(w * 0.50f, h * 0.90f)
        )
    }
}

/**
 * Horizon Spatial Command Deck UI — structurally distinct from Classic, Prism, and Aurelia:
 * - Split Telemetry Cockpit Hero Card (left architectural clock + status, right embedded 2x2 quick-orb matrix)
 * - Raycast-inspired Spotlight Command Bar with mono "⌘ K" keycap badge
 * - Asymmetric 2-Column Masonry Bento Dashboard (tall Launchpad list left, stacked AI Orb + Resume right)
 * - Horizontal Pinned Workspaces chip rail
 * - Vertical History Timeline feed when browsing history exists
 */
@Composable
fun HorizonNewTabScreen(
    isDark: Boolean,
    recentHistory: List<HistoryEntity>,
    onSearchTap: () -> Unit,
    onAskAiTap: () -> Unit,
    onShortcutTap: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onScrollingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val workspaceListState = rememberLazyListState()
    val ink = HorizonPalette.ink(isDark)
    val muted = HorizonPalette.muted(isDark)
    val teal = HorizonPalette.accent(isDark)

    LaunchedEffect(scrollState.isScrollInProgress) {
        onScrollingChanged(scrollState.isScrollInProgress)
    }

    val distinctRecents = remember(recentHistory) {
        recentHistory.distinctBy { it.url }.take(6)
    }
    val heroRecent = distinctRecents.firstOrNull()
    val shortcuts = remember { UrlUtils.defaultShortcuts }
    val matrixTiles = remember(shortcuts) { shortcuts.take(4) }
    val stackTiles = remember(shortcuts) { shortcuts.drop(4).take(4) }

    Box(modifier = modifier.fillMaxSize()) {
        HorizonAtmosphericBackground(isDark = isDark)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScrollEdgeFades(
                    showTopFade = scrollState.canScrollBackward,
                    showBottomFade = scrollState.canScrollForward,
                    fadeLength = 34.dp
                )
                .verticalScroll(scrollState)
                .padding(top = 12.dp, bottom = 128.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 520.dp)) {
                // Minimal Cockpit Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_qibroo_logo_nobg),
                            contentDescription = "Qibroo logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "HORIZON",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            letterSpacing = 2.2.sp,
                            color = ink
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(teal)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(HorizonPalette.surface(isDark))
                            .border(0.8.dp, HorizonPalette.rimBrush(isDark), CircleShape)
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("horizon_open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Appearance and Settings",
                                tint = teal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 1. Split Cockpit Hero Widget (Clock left + Embedded 2x2 micro-orbs right)
                HorizonCockpitCard(
                    matrixTiles = matrixTiles,
                    isDark = isDark,
                    onShortcutTap = onShortcutTap,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Raycast-style Spotlight Command Bar with mono keycap
                HorizonCommandPaletteBar(
                    isDark = isDark,
                    onSearchTap = onSearchTap,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Asymmetric 2-Column Masonry Bento Dashboard
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left Tall Column: Launchpad Vertical Stack
                    HorizonLaunchpadStackCard(
                        tiles = stackTiles,
                        isDark = isDark,
                        onShortcutTap = onShortcutTap,
                        modifier = Modifier.weight(1.12f)
                    )

                    // Right Split Column: AI Pulse Orb + Jump Back
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizonAiPulseCard(
                            isDark = isDark,
                            onClick = onAskAiTap
                        )
                        HorizonResumeTile(
                            recent = heroRecent,
                            isDark = isDark,
                            onClick = { onShortcutTap(heroRecent?.url ?: "https://en.wikipedia.org") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // 4. Horizontal Pinned Workspaces Rail
                Text(
                    text = "PINNED WORKSPACES",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 1.6.sp,
                    color = muted,
                    modifier = Modifier.padding(horizontal = 22.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    state = workspaceListState,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScrollEdgeFades(
                            showLeftFade = workspaceListState.canScrollBackward,
                            showRightFade = workspaceListState.canScrollForward,
                            fadeLength = 22.dp
                        )
                ) {
                    items(shortcuts, key = { "ws_${it.id}" }) { tile ->
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(HorizonPalette.surface(isDark))
                                .border(0.8.dp, HorizonPalette.rimBrush(isDark), CircleShape)
                                .clickable { onShortcutTap(tile.url) }
                                .padding(start = 7.dp, end = 13.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FaviconBadge(
                                faviconUrl = UrlUtils.faviconUrlFor(tile.domain),
                                label = tile.title,
                                size = 24.dp,
                                fallbackTint = Color(tile.fallbackTint),
                                shape = CircleShape,
                                monochrome = false,
                                localIconRes = tile.localIconRes,
                                darkBadge = tile.darkIconSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                                color = ink,
                                maxLines = 1
                            )
                        }
                    }
                }

                // 5. Compact Timeline Activity Feed when history exists
                if (distinctRecents.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(22.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Text(
                            text = "RECENT TIMELINE",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            letterSpacing = 1.6.sp,
                            color = muted,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val panelShape = RoundedCornerShape(22.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(panelShape)
                                .background(HorizonPalette.surface(isDark))
                                .border(0.8.dp, HorizonPalette.rimBrush(isDark), panelShape)
                        ) {
                            distinctRecents.take(4).forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onShortcutTap(item.url) }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (idx == 0) teal else muted.copy(alpha = 0.45f))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    FaviconBadge(
                                        faviconUrl = item.faviconUrl,
                                        label = item.title,
                                        size = 24.dp,
                                        shape = RoundedCornerShape(7.dp),
                                        monochrome = false
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = UrlUtils.extractDomain(item.url),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (idx < distinctRecents.take(4).lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 52.dp)
                                            .height(0.6.dp)
                                            .background(muted.copy(alpha = 0.16f))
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
private fun HorizonCockpitCard(
    matrixTiles: List<ShortcutTile>,
    isDark: Boolean,
    onShortcutTap: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val locale = remember { Locale.getDefault() }
    val timeFmt = remember(locale) { SimpleDateFormat("HH:mm", locale) }
    val dateFmt = remember(locale) { SimpleDateFormat("EEE, MMM d", locale) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val clockText = remember(nowMillis, timeFmt) { timeFmt.format(Date(nowMillis)) }
    val dateText = remember(nowMillis, dateFmt) { dateFmt.format(Date(nowMillis)).uppercase(locale) }
    val shape = RoundedCornerShape(28.dp)
    val ink = HorizonPalette.ink(isDark)
    val muted = HorizonPalette.muted(isDark)
    val teal = HorizonPalette.accent(isDark)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDark) 14.dp else 10.dp,
                shape = shape,
                ambientColor = if (isDark) Color(0x99000000) else Color(0x200D4A52),
                spotColor = if (isDark) Color(0x99000000) else Color(0x200D4A52)
            )
            .clip(shape)
            .background(HorizonPalette.surface(isDark))
            .background(
                Brush.linearGradient(
                    if (isDark) listOf(Color(0x262DD4BF), Color(0x1038BDF8), Color.Transparent)
                    else listOf(Color(0x265EEAD4), Color(0x147DD3FC), Color.Transparent)
                )
            )
            .border(1.dp, HorizonPalette.rimBrush(isDark), shape)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Telemetry Clock
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = dateText,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp,
                color = teal
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = clockText,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 48.sp,
                lineHeight = 52.sp,
                letterSpacing = (-2).sp,
                color = ink,
                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Clear sky · Ready",
                style = MaterialTheme.typography.bodySmall,
                color = muted
            )
        }

        Box(
            modifier = Modifier
                .width(0.8.dp)
                .height(92.dp)
                .background(teal.copy(alpha = 0.24f))
        )
        Spacer(modifier = Modifier.width(14.dp))

        // Right Embedded 2x2 Micro-Launcher Matrix
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            matrixTiles.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { tile ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.85f))
                                .border(0.75.dp, HorizonPalette.rimBrush(isDark), CircleShape)
                                .clickable { onShortcutTap(tile.url) }
                                .testTag("shortcut_${tile.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            FaviconBadge(
                                faviconUrl = UrlUtils.faviconUrlFor(tile.domain),
                                label = tile.title,
                                size = 28.dp,
                                fallbackTint = Color(tile.fallbackTint),
                                shape = CircleShape,
                                monochrome = false,
                                localIconRes = tile.localIconRes,
                                darkBadge = tile.darkIconSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizonCommandPaletteBar(
    isDark: Boolean,
    onSearchTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val teal = HorizonPalette.accent(isDark)
    val muted = HorizonPalette.muted(isDark)
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(HorizonPalette.surface(isDark))
            .border(1.dp, HorizonPalette.rimBrush(isDark), shape)
            .clickable(onClick = onSearchTap)
            .padding(horizontal = 14.dp)
            .testTag("new_tab_search_box"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = teal,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Jump to URL or search…",
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
            color = muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(teal.copy(alpha = if (isDark) 0.18f else 0.12f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = "GO",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.8.sp,
                color = teal
            )
        }
    }
}

@Composable
private fun HorizonLaunchpadStackCard(
    tiles: List<ShortcutTile>,
    isDark: Boolean,
    onShortcutTap: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(26.dp)
    val ink = HorizonPalette.ink(isDark)
    val muted = HorizonPalette.muted(isDark)

    Column(
        modifier = modifier
            .height(244.dp)
            .clip(shape)
            .background(HorizonPalette.surface(isDark))
            .border(0.9.dp, HorizonPalette.rimBrush(isDark), shape)
            .padding(14.dp)
    ) {
        Text(
            text = "LAUNCHPAD",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.5.sp,
            letterSpacing = 1.4.sp,
            color = muted
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            tiles.forEach { tile ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onShortcutTap(tile.url) }
                        .padding(vertical = 5.dp, horizontal = 2.dp)
                        .testTag("shortcut_${tile.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FaviconBadge(
                        faviconUrl = UrlUtils.faviconUrlFor(tile.domain),
                        label = tile.title,
                        size = 30.dp,
                        fallbackTint = Color(tile.fallbackTint),
                        shape = RoundedCornerShape(10.dp),
                        monochrome = false,
                        localIconRes = tile.localIconRes,
                        darkBadge = tile.darkIconSurface
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = tile.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        ),
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = muted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizonAiPulseCard(
    isDark: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    val ink = HorizonPalette.ink(isDark)
    val muted = HorizonPalette.muted(isDark)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(120, easing = FastOutSlowInEasing),
        label = "horizon_ai_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
            .scale(scale)
            .clip(shape)
            .background(HorizonPalette.surface(isDark))
            .background(
                Brush.linearGradient(
                    if (isDark) listOf(Color(0x302DD4BF), Color(0x1838BDF8), Color.Transparent)
                    else listOf(Color(0x285EEAD4), Color(0x187DD3FC), Color.Transparent)
                )
            )
            .border(1.dp, HorizonPalette.rimBrush(isDark), shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(14.dp)
            .testTag("new_tab_ask_ai_button"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(HorizonPalette.auroraGradient(isDark)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (isDark) Color(0xFF041418) else Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
        Column {
            Text(
                text = "Ask MNAI",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = ink,
                maxLines = 1
            )
            Text(
                text = "Instant AI & sites",
                style = MaterialTheme.typography.bodySmall,
                color = muted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HorizonResumeTile(
    recent: HistoryEntity?,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    val teal = HorizonPalette.accent(isDark)
    val ink = HorizonPalette.ink(isDark)
    val muted = HorizonPalette.muted(isDark)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(106.dp)
            .clip(shape)
            .background(HorizonPalette.surface(isDark))
            .border(0.9.dp, HorizonPalette.rimBrush(isDark), shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FaviconBadge(
                faviconUrl = recent?.faviconUrl ?: UrlUtils.faviconUrlFor("wikipedia.org"),
                label = recent?.title ?: "Wikipedia",
                size = 28.dp,
                shape = CircleShape,
                monochrome = false
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = teal,
                modifier = Modifier.size(15.dp)
            )
        }
        Column {
            Text(
                text = recent?.title ?: "Wikipedia",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp
                ),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (recent != null) "Resume" else "Discover",
                style = MaterialTheme.typography.bodySmall,
                color = muted,
                maxLines = 1
            )
        }
    }
}
