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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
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
import androidx.compose.ui.text.font.FontStyle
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
import com.example.ui.theme.PlayfairDisplayFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Aurelia luxury editorial palette:
 * Warm museum ivory & champagne bronze in Light mode; smoked obsidian & brushed gold in Dark mode.
 */
object AureliaPalette {
    val LightBase = Color(0xFFFAF6F0)
    val DarkBase = Color(0xFF0C0A08)

    val LightDockBg = Color(0xFFF6F0E6)
    val DarkDockBg = Color(0xFF100D0A)

    val LightSurface = Color(0xE0FFFDF9)
    val DarkSurface = Color(0xD419140F)

    val LightInk = Color(0xFF1F1A14)
    val DarkInk = Color(0xFFF7F1E5)

    val LightMuted = Color(0xFF756756)
    val DarkMuted = Color(0xFFA99B86)

    val GoldLight = Color(0xFF9C7233)
    val GoldDark = Color(0xFFE3C283)

    fun accent(isDark: Boolean): Color = if (isDark) GoldDark else GoldLight
    fun ink(isDark: Boolean): Color = if (isDark) DarkInk else LightInk
    fun muted(isDark: Boolean): Color = if (isDark) DarkMuted else LightMuted
    fun surface(isDark: Boolean): Color = if (isDark) DarkSurface else LightSurface
    fun dockColor(isDark: Boolean): Color = if (isDark) DarkDockBg else LightDockBg
    fun glassTint(isDark: Boolean): Color = if (isDark) Color(0x1AE3C283) else Color(0x14C8A05E)
    fun glassBase(isDark: Boolean): Color = if (isDark) Color(0xFF17130E) else Color(0xFFFFFCF7)

    fun goldGradient(isDark: Boolean): Brush = Brush.linearGradient(
        if (isDark) listOf(Color(0xFFF1D8A5), Color(0xFFD1A45B), Color(0xFF9C7336))
        else listOf(Color(0xFFB88B44), Color(0xFF8C6226), Color(0xFFC79D5A))
    )

    fun rimBrush(isDark: Boolean): Brush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(Color(0x8CE8CB92), Color(0x33D1A45B), Color(0x18FFFFFF), Color(0x52E8CB92))
        } else {
            listOf(Color(0xFAFFFFFF), Color(0x99DFC496), Color(0x2E8C6226), Color(0xE8FFF9EE))
        },
        start = Offset.Zero,
        end = Offset(420f, 320f)
    )
}

@Composable
fun AureliaAtmosphericBackground(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val base = if (isDark) AureliaPalette.DarkBase else AureliaPalette.LightBase
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(base)
    ) {
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) listOf(Color(0x33E3C283), Color(0x129C7336), Color.Transparent)
                else listOf(Color(0x4DEFD6AE), Color(0x1AE6C99C), Color.Transparent),
                center = Offset(w * 0.85f, h * 0.08f),
                radius = w * 0.90f
            ),
            radius = w * 0.90f,
            center = Offset(w * 0.85f, h * 0.08f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) listOf(Color(0x248C5E2A), Color(0x0B5C3B1A), Color.Transparent)
                else listOf(Color(0x3DF5E1CE), Color(0x12E8D1BC), Color.Transparent),
                center = Offset(w * 0.10f, h * 0.36f),
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = Offset(w * 0.10f, h * 0.36f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) listOf(Color(0x28D1A45B), Color(0x0A9C7336), Color.Transparent)
                else listOf(Color(0x38EBD3AD), Color(0x10DFC496), Color.Transparent),
                center = Offset(w * 0.50f, h * 0.92f),
                radius = w * 0.88f
            ),
            radius = w * 0.88f,
            center = Offset(w * 0.50f, h * 0.92f)
        )
    }
}

/**
 * Aurelia Editorial Magazine UI — structurally distinct from every other Qibroo theme:
 * - Oversized issue-date masthead numeral (e.g. "21") paired with editorial meta column
 * - Tall horizontal portrait Cover Carousel (swipeable editorial cards)
 * - Ruled inline Search Ribbon with bronze action seal
 * - Numbered 01..08 Table of Contents Index (instead of a 4x2 icon grid)
 */
@Composable
fun AureliaNewTabScreen(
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
    val coverListState = rememberLazyListState()
    val ink = AureliaPalette.ink(isDark)
    val muted = AureliaPalette.muted(isDark)
    val gold = AureliaPalette.accent(isDark)
    val hairline = if (isDark) Color(0x2CE3C283) else Color(0x2E9C7233)

    LaunchedEffect(scrollState.isScrollInProgress) {
        onScrollingChanged(scrollState.isScrollInProgress)
    }

    val distinctRecents = remember(recentHistory) {
        recentHistory.distinctBy { it.url }.take(6)
    }
    val heroRecent = distinctRecents.firstOrNull()
    val shortcuts = remember { UrlUtils.defaultShortcuts }

    Box(modifier = modifier.fillMaxSize()) {
        AureliaAtmosphericBackground(isDark = isDark)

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
                // Magazine Cover Issue Header: giant date numeral left, metadata stacked, Tune orb right
                AureliaCoverMasthead(
                    isDark = isDark,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.padding(horizontal = 22.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .height(0.9.dp)
                        .background(hairline)
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Editorial Ruled Search Ribbon (directly accessible, magazine bar aesthetic)
                AureliaSearchRibbon(
                    isDark = isDark,
                    onSearchTap = onSearchTap,
                    onAskAiTap = onAskAiTap,
                    modifier = Modifier.padding(horizontal = 22.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Section label for horizontal cover gallery
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FEATURED EDITIONS",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.8.sp,
                        color = muted
                    )
                    Text(
                        text = "Swipe →",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 13.sp,
                        color = gold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tall Portrait Magazine Cover Carousel
                LazyRow(
                    state = coverListState,
                    contentPadding = PaddingValues(horizontal = 22.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScrollEdgeFades(
                            showLeftFade = coverListState.canScrollBackward,
                            showRightFade = coverListState.canScrollForward,
                            fadeLength = 24.dp
                        )
                ) {
                    // Cover 01: Ask MNAI Studio
                    item(key = "cover_ai") {
                        AureliaPortraitCoverCard(
                            issueNumber = "01",
                            kicker = "INTELLIGENCE",
                            title = "Ask\nanything.",
                            subtitle = "Powered by MNAI",
                            ctaLabel = "OPEN STUDIO",
                            isFeaturedDark = true,
                            isDark = isDark,
                            onClick = onAskAiTap
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(AureliaPalette.goldGradient(isDark)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isDark) Color(0xFF1A140C) else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Cover 02: Resume latest visited site (or MNAI portal)
                    item(key = "cover_recent") {
                        val title = heroRecent?.title ?: "MNAI\nPortal"
                        val sub = heroRecent?.let { UrlUtils.extractDomain(it.url) } ?: "mnaii.vercel.app"
                        val url = heroRecent?.url ?: "https://mnaii.vercel.app"
                        AureliaPortraitCoverCard(
                            issueNumber = "02",
                            kicker = if (heroRecent != null) "CONTINUE READING" else "FLAGSHIP",
                            title = title,
                            subtitle = sub,
                            ctaLabel = if (heroRecent != null) "RESUME" else "EXPLORE",
                            isFeaturedDark = false,
                            isDark = isDark,
                            onClick = { onShortcutTap(url) }
                        ) {
                            FaviconBadge(
                                faviconUrl = heroRecent?.faviconUrl ?: UrlUtils.faviconUrlFor("mnaii.vercel.app"),
                                label = title,
                                size = 42.dp,
                                shape = RoundedCornerShape(12.dp),
                                monochrome = false,
                                localIconRes = if (heroRecent == null) R.drawable.ic_mnai_logo else null
                            )
                        }
                    }

                    // Cover 03: Meowqara Studio
                    item(key = "cover_meowqara") {
                        AureliaPortraitCoverCard(
                            issueNumber = "03",
                            kicker = "CREATOR HOUSE",
                            title = "Meowqara\nStudio",
                            subtitle = "meowqara.vercel.app",
                            ctaLabel = "VISIT",
                            isFeaturedDark = false,
                            isDark = isDark,
                            onClick = { onShortcutTap("https://meowqara.vercel.app") }
                        ) {
                            FaviconBadge(
                                faviconUrl = UrlUtils.faviconUrlFor("meowqara.vercel.app"),
                                label = "Meowqara",
                                size = 42.dp,
                                shape = RoundedCornerShape(12.dp),
                                monochrome = false,
                                localIconRes = R.drawable.ic_meowqara_logo,
                                darkBadge = true
                            )
                        }
                    }

                    // Cover 04: YouTube
                    item(key = "cover_youtube") {
                        AureliaPortraitCoverCard(
                            issueNumber = "04",
                            kicker = "MEDIA",
                            title = "YouTube\nCinema",
                            subtitle = "youtube.com",
                            ctaLabel = "WATCH",
                            isFeaturedDark = false,
                            isDark = isDark,
                            onClick = { onShortcutTap("https://www.youtube.com") }
                        ) {
                            FaviconBadge(
                                faviconUrl = UrlUtils.faviconUrlFor("youtube.com"),
                                label = "YouTube",
                                size = 42.dp,
                                shape = RoundedCornerShape(12.dp),
                                monochrome = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))

                // Numbered Editorial Table of Contents Index (instead of icon grid!)
                Column(modifier = Modifier.padding(horizontal = 22.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "INDEX",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            letterSpacing = 2.sp,
                            color = muted
                        )
                        Text(
                            text = "${shortcuts.size} Destinations",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontStyle = FontStyle.Italic,
                            fontSize = 13.sp,
                            color = gold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.9.dp)
                            .background(hairline)
                    )

                    shortcuts.forEachIndexed { index, tile ->
                        AureliaIndexRow(
                            number = "%02d".format(index + 1),
                            tile = tile,
                            isDark = isDark,
                            onClick = { onShortcutTap(tile.url) }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.75.dp)
                                .background(hairline)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AureliaCoverMasthead(
    isDark: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val locale = remember { Locale.getDefault() }
    val dayNumFmt = remember(locale) { SimpleDateFormat("dd", locale) }
    val monthDayFmt = remember(locale) { SimpleDateFormat("MMMM · EEEE", locale) }
    val timeFmt = remember(locale) { SimpleDateFormat("HH:mm", locale) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val dayNum = remember(nowMillis, dayNumFmt) { dayNumFmt.format(Date(nowMillis)) }
    val monthDay = remember(nowMillis, monthDayFmt) { monthDayFmt.format(Date(nowMillis)).uppercase(locale) }
    val timeStr = remember(nowMillis, timeFmt) { timeFmt.format(Date(nowMillis)) }

    val ink = AureliaPalette.ink(isDark)
    val muted = AureliaPalette.muted(isDark)
    val gold = AureliaPalette.accent(isDark)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = dayNum,
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 62.sp,
            lineHeight = 62.sp,
            letterSpacing = (-2).sp,
            color = ink
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(44.dp)
                .background(gold.copy(alpha = 0.55f))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_qibroo_logo_nobg),
                    contentDescription = "Qibroo logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Qibroo Atelier",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 16.sp,
                    color = ink
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = monthDay,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
                color = gold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = timeStr,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = muted
            )
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(AureliaPalette.surface(isDark))
                .border(0.8.dp, AureliaPalette.rimBrush(isDark), CircleShape)
        ) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("aurelia_open_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Appearance and Settings",
                    tint = gold,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AureliaSearchRibbon(
    isDark: Boolean,
    onSearchTap: () -> Unit,
    onAskAiTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gold = AureliaPalette.accent(isDark)
    val muted = AureliaPalette.muted(isDark)
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(AureliaPalette.surface(isDark))
            .border(0.9.dp, AureliaPalette.rimBrush(isDark), shape)
            .padding(start = 14.dp, end = 6.dp)
            .testTag("new_tab_search_box"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clickable(onClick = onSearchTap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = gold,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Search the web or enter URL…",
                fontFamily = PlayfairDisplayFontFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 15.sp,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AureliaPalette.goldGradient(isDark))
                .clickable(onClick = onAskAiTap)
                .testTag("new_tab_ask_ai_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "Ask AI",
                tint = if (isDark) Color(0xFF1A140C) else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AureliaPortraitCoverCard(
    issueNumber: String,
    kicker: String,
    title: String,
    subtitle: String,
    ctaLabel: String,
    isFeaturedDark: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    badgeContent: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(120, easing = FastOutSlowInEasing),
        label = "aurelia_cover_scale"
    )

    val cardBg = if (isFeaturedDark) {
        if (isDark) Color(0xFF221A11) else Color(0xFF1C1712)
    } else {
        AureliaPalette.surface(isDark)
    }
    val primaryInk = if (isFeaturedDark) Color(0xFFF7F1E5) else AureliaPalette.ink(isDark)
    val secondaryInk = if (isFeaturedDark) Color(0xFFCBBBA2) else AureliaPalette.muted(isDark)
    val gold = if (isFeaturedDark) Color(0xFFE5C588) else AureliaPalette.accent(isDark)

    Column(
        modifier = Modifier
            .width(196.dp)
            .height(236.dp)
            .scale(scale)
            .shadow(
                elevation = if (isDark) 12.dp else 10.dp,
                shape = shape,
                ambientColor = if (isDark) Color(0x99000000) else Color(0x286B5129),
                spotColor = if (isDark) Color(0x99000000) else Color(0x286B5129)
            )
            .clip(shape)
            .background(cardBg)
            .border(1.dp, AureliaPalette.rimBrush(isDark), shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            badgeContent()
            Text(
                text = issueNumber,
                fontFamily = PlayfairDisplayFontFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 18.sp,
                color = gold
            )
        }

        Column {
            Text(
                text = kicker,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                letterSpacing = 1.4.sp,
                color = gold
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = title,
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                lineHeight = 27.sp,
                color = primaryInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ctaLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.2.sp,
                    color = gold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = gold,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun AureliaIndexRow(
    number: String,
    tile: ShortcutTile,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val ink = AureliaPalette.ink(isDark)
    val muted = AureliaPalette.muted(isDark)
    val gold = AureliaPalette.accent(isDark)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp)
            .testTag("shortcut_${tile.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = number,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            color = gold,
            modifier = Modifier.width(28.dp)
        )
        FaviconBadge(
            faviconUrl = UrlUtils.faviconUrlFor(tile.domain),
            label = tile.title,
            size = 28.dp,
            fallbackTint = Color(tile.fallbackTint),
            shape = RoundedCornerShape(8.dp),
            monochrome = false,
            localIconRes = tile.localIconRes,
            darkBadge = tile.darkIconSurface
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = tile.title,
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 19.sp,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = tile.domain,
            style = MaterialTheme.typography.bodySmall,
            color = muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 8.dp)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = gold.copy(alpha = 0.8f),
            modifier = Modifier.size(16.dp)
        )
    }
}
