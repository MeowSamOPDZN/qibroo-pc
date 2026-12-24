package com.example.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import com.example.R
import com.example.data.HistoryEntity
import com.example.data.ShortcutTile
import com.example.data.UrlUtils
import com.example.ui.components.FaviconBadge
import com.example.ui.components.GlassContainer
import com.example.ui.components.horizontalScrollEdgeFades
import com.example.ui.components.verticalScrollEdgeFades
import com.example.ui.theme.LocalQibrooGlass
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Shared optical palette for the Apple-inspired Prism interface.
 * Restrained System Blue / Sapphire accents floating over calm Daylight Optical or Midnight Titanium meshes.
 */
object PrismPalette {
    val AccentLight = Color(0xFF007AFF)
    val AccentDark = Color(0xFF0A84FF)
    val IrisLight = Color(0xFF5E5CE6)
    val IrisDark = Color(0xFF7D7AFF)
    val CyanLight = Color(0xFF32ADE6)
    val CyanDark = Color(0xFF64D2FF)

    val LightBase = Color(0xFFF6F8FC)
    val DarkBase = Color(0xFF05070D)

    val LightDockBg = Color(0xFFF5F7FB)
    val DarkDockBg = Color(0xFF080B12)

    fun accent(isDark: Boolean): Color = if (isDark) AccentDark else AccentLight
    fun dockColor(isDark: Boolean): Color = if (isDark) DarkDockBg else LightDockBg

    fun aiGradient(isDark: Boolean): Brush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(AccentDark, IrisDark, CyanDark)
        } else {
            listOf(AccentLight, IrisLight, CyanLight)
        }
    )

    fun subtleTileRim(isDark: Boolean): Brush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = 0.24f),
                AccentDark.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.05f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.96f),
                Color(0xFFD5E4FF).copy(alpha = 0.55f),
                Color(0xFF0A1B36).copy(alpha = 0.07f)
            )
        },
        start = Offset.Zero,
        end = Offset(260f, 260f)
    )
}

/**
 * Lightweight, painterly radial aurora canvas drawn once in a single GPU pass.
 * Provides subtle optical color so Liquid Glass pills refract real light without hurting FPS.
 */
@Composable
fun PrismAtmosphericBackground(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val base = if (isDark) PrismPalette.DarkBase else PrismPalette.LightBase
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(base)
    ) {
        val w = size.width
        val h = size.height

        // Top-left cool sky bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) {
                    listOf(Color(0x380A84FF), Color(0x140A84FF), Color.Transparent)
                } else {
                    listOf(Color(0x2E5AC8FA), Color(0x14007AFF), Color.Transparent)
                },
                center = Offset(w * 0.14f, h * 0.10f),
                radius = w * 0.92f
            ),
            radius = w * 0.92f,
            center = Offset(w * 0.14f, h * 0.10f)
        )

        // Top-right soft iris / pearl bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) {
                    listOf(Color(0x2E5E5CE6), Color(0x0E5E5CE6), Color.Transparent)
                } else {
                    listOf(Color(0x227D7AFF), Color(0x0A5E5CE6), Color.Transparent)
                },
                center = Offset(w * 0.88f, h * 0.16f),
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = Offset(w * 0.88f, h * 0.16f)
        )

        // Lower-center gentle horizon glow behind the floating dock
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) {
                    listOf(Color(0x240A84FF), Color(0x0D64D2FF), Color.Transparent)
                } else {
                    listOf(Color(0x22007AFF), Color(0x0E32ADE6), Color.Transparent)
                },
                center = Offset(w * 0.50f, h * 0.88f),
                radius = w * 0.86f
            ),
            radius = w * 0.86f,
            center = Offset(w * 0.50f, h * 0.88f)
        )

        // Delicate alabaster / obsidian depth veil at bottom
        drawRect(
            brush = Brush.verticalGradient(
                colors = if (isDark) {
                    listOf(Color.Transparent, Color(0x2E000000))
                } else {
                    listOf(Color(0x24FFFFFF), Color(0x4DFFFFFF))
                }
            )
        )
    }
}

@Composable
fun PrismNewTabScreen(
    isDark: Boolean,
    recentHistory: List<HistoryEntity>,
    onSearchTap: () -> Unit,
    onAskAiTap: () -> Unit,
    onShortcutTap: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onScrollingChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current
    val scrollState = rememberScrollState()
    val recentsListState = rememberLazyListState()
    val accent = PrismPalette.accent(isDark)

    LaunchedEffect(scrollState.isScrollInProgress) {
        onScrollingChanged(scrollState.isScrollInProgress)
    }

    val distinctRecents = remember(recentHistory) {
        recentHistory.distinctBy { it.url }.take(8)
    }
    val heroRecent = distinctRecents.firstOrNull()
    val shortcuts = remember { UrlUtils.defaultShortcuts }
    val shortcutRows = remember(shortcuts) { shortcuts.chunked(4) }

    Box(modifier = modifier.fillMaxSize()) {
        PrismAtmosphericBackground(isDark = isDark)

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
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 126.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 520.dp)) {
                // Minimal Apple-style Top Bar: brand left, live clock pill + appearance button right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_qibroo_logo_nobg),
                            contentDescription = "Qibroo logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Qibroo",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.3).sp
                            ),
                            color = glass.textPrimary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrismClockPill(isDark = isDark)
                        GlassContainer(
                            shape = CircleShape,
                            cornerRadiusHint = 24.dp,
                            useLiveBlur = false,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                        ) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("prism_open_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Appearance and Settings",
                                    tint = glass.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(34.dp))

                // Editorial Greeting + Date Kicker (isolated recomposition scope)
                PrismHeroGreeting(isDark = isDark)

                Spacer(modifier = Modifier.height(24.dp))

                // Spotlight Search Capsule with Integrated Ask AI Orb
                PrismSpotlightBar(
                    isDark = isDark,
                    onSearchTap = onSearchTap,
                    onAskAiTap = onAskAiTap
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Apple-style Bento Spotlight Row (2 sculpted cards side by side)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PrismBentoAiCard(
                        isDark = isDark,
                        onClick = onAskAiTap,
                        modifier = Modifier.weight(1f)
                    )
                    if (heroRecent != null) {
                        PrismBentoResumeCard(
                            item = heroRecent,
                            isDark = isDark,
                            onClick = { onShortcutTap(heroRecent.url) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        PrismBentoFeaturedCard(
                            isDark = isDark,
                            onClick = { onShortcutTap("https://meowqara.vercel.app") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Safari-inspired Favorites Shelf
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Favorites",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp
                        ),
                        color = glass.textPrimary
                    )
                    Text(
                        text = "${shortcuts.size}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = glass.textMuted
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    shortcutRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { tile ->
                                PrismFavoriteTile(
                                    tile = tile,
                                    isDark = isDark,
                                    onClick = { onShortcutTap(tile.url) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(4 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Recently Visited strip when history exists
                if (distinctRecents.size > 1) {
                    Spacer(modifier = Modifier.height(28.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Recently Visited",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.2).sp
                            ),
                            color = glass.textPrimary
                        )
                        Text(
                            text = "Continue",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        state = recentsListState,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScrollEdgeFades(
                                showLeftFade = recentsListState.canScrollBackward,
                                showRightFade = recentsListState.canScrollForward,
                                fadeLength = 26.dp
                            )
                    ) {
                        items(distinctRecents.drop(1), key = { it.id }) { item ->
                            GlassContainer(
                                shape = RoundedCornerShape(20.dp),
                                cornerRadiusHint = 20.dp,
                                useLiveBlur = false,
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .widthIn(min = 160.dp, max = 220.dp)
                                    .clickable { onShortcutTap(item.url) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FaviconBadge(
                                        faviconUrl = item.faviconUrl,
                                        label = item.title,
                                        size = 30.dp,
                                        shape = RoundedCornerShape(9.dp),
                                        monochrome = false
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = glass.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = UrlUtils.extractDomain(item.url),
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
            }
        }
    }
}

@Composable
private fun PrismClockPill(isDark: Boolean) {
    val glass = LocalQibrooGlass.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val locale = remember { Locale.getDefault() }
    val formatter = remember(locale) { SimpleDateFormat("HH:mm", locale) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val clockText = remember(nowMillis, formatter) { formatter.format(Date(nowMillis)) }

    GlassContainer(
        shape = CircleShape,
        cornerRadiusHint = 20.dp,
        useLiveBlur = false,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(PrismPalette.accent(isDark))
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = clockText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = glass.textPrimary
            )
        }
    }
}

@Composable
private fun PrismHeroGreeting(isDark: Boolean) {
    val glass = LocalQibrooGlass.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val locale = remember { Locale.getDefault() }
    val dateFormat = remember(locale) { SimpleDateFormat("EEEE · MMM d", locale) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val dateKicker = remember(nowMillis, dateFormat) {
        dateFormat.format(Date(nowMillis)).uppercase(locale)
    }
    val greeting = remember(nowMillis) {
        val hour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Good night"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
    ) {
        Text(
            text = dateKicker,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.4.sp
            ),
            color = PrismPalette.accent(isDark).copy(alpha = 0.90f)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = greeting,
            style = MaterialTheme.typography.displayMedium.copy(
                fontSize = 38.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1.1).sp
            ),
            color = glass.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Where are we going today?",
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                letterSpacing = (-0.1).sp
            ),
            color = glass.textMuted
        )
    }
}

@Composable
private fun PrismSpotlightBar(
    isDark: Boolean,
    onSearchTap: () -> Unit,
    onAskAiTap: () -> Unit
) {
    val glass = LocalQibrooGlass.current
    val aiBrush = remember(isDark) { PrismPalette.aiGradient(isDark) }

    GlassContainer(
        shape = RoundedCornerShape(30.dp),
        cornerRadiusHint = 30.dp,
        useLiveBlur = false,
        shadowElevation = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("new_tab_search_box")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onSearchTap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = glass.textMuted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Search or enter website",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        letterSpacing = (-0.1).sp
                    ),
                    color = glass.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Sculpted Apple Intelligence-style Ask AI pill inside Spotlight bar
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDark) PrismPalette.AccentDark.copy(alpha = 0.22f)
                        else PrismPalette.AccentLight.copy(alpha = 0.12f)
                    )
                    .border(
                        width = 1.dp,
                        brush = aiBrush,
                        shape = CircleShape
                    )
                    .clickable(onClick = onAskAiTap)
                    .padding(horizontal = 14.dp)
                    .testTag("new_tab_ask_ai_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = PrismPalette.accent(isDark),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Ask AI",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.1).sp
                        ),
                        color = glass.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun PrismBentoAiCard(
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(120, easing = FastOutSlowInEasing),
        label = "prism_bento_ai_scale"
    )
    val aiBrush = remember(isDark) { PrismPalette.aiGradient(isDark) }

    GlassContainer(
        shape = RoundedCornerShape(24.dp),
        cornerRadiusHint = 24.dp,
        useLiveBlur = false,
        shadowElevation = 10.dp,
        modifier = modifier
            .scale(scale)
            .height(126.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        if (isDark) {
                            listOf(Color(0x280A84FF), Color(0x185E5CE6), Color.Transparent)
                        } else {
                            listOf(Color(0x1A007AFF), Color(0x105E5CE6), Color.Transparent)
                        }
                    )
                )
                .padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(aiBrush)
                    .align(Alignment.TopStart),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(
                    text = "Ask MNAI",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp
                    ),
                    color = glass.textPrimary,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Answers & open sites",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PrismBentoResumeCard(
    item: HistoryEntity,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(120, easing = FastOutSlowInEasing),
        label = "prism_bento_resume_scale"
    )

    GlassContainer(
        shape = RoundedCornerShape(24.dp),
        cornerRadiusHint = 24.dp,
        useLiveBlur = false,
        shadowElevation = 10.dp,
        modifier = modifier
            .scale(scale)
            .height(126.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FaviconBadge(
                    faviconUrl = item.faviconUrl,
                    label = item.title,
                    size = 34.dp,
                    shape = RoundedCornerShape(11.dp),
                    monochrome = false
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = PrismPalette.accent(isDark),
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(
                    text = "Resume",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    ),
                    color = PrismPalette.accent(isDark)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    color = glass.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = UrlUtils.extractDomain(item.url),
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PrismBentoFeaturedCard(
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(120, easing = FastOutSlowInEasing),
        label = "prism_bento_featured_scale"
    )

    GlassContainer(
        shape = RoundedCornerShape(24.dp),
        cornerRadiusHint = 24.dp,
        useLiveBlur = false,
        shadowElevation = 10.dp,
        modifier = modifier
            .scale(scale)
            .height(126.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FaviconBadge(
                    faviconUrl = UrlUtils.faviconUrlFor("meowqara.vercel.app"),
                    label = "Meowqara",
                    size = 34.dp,
                    shape = RoundedCornerShape(11.dp),
                    monochrome = false,
                    localIconRes = R.drawable.ic_meowqara_logo,
                    darkBadge = true
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = PrismPalette.accent(isDark),
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(
                    text = "Meowqara",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp
                    ),
                    color = glass.textPrimary,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Explore creator hub",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PrismFavoriteTile(
    tile: ShortcutTile,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalQibrooGlass.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = tween(110, easing = FastOutSlowInEasing),
        label = "prism_tile_scale"
    )
    val shape = RoundedCornerShape(20.dp)
    val rim = remember(isDark) { PrismPalette.subtleTileRim(isDark) }

    Column(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 2.dp)
            .testTag("shortcut_${tile.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassContainer(
            shape = shape,
            cornerRadiusHint = 20.dp,
            useLiveBlur = false,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .border(width = 0.75.dp, brush = rim, shape = shape)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                FaviconBadge(
                    faviconUrl = UrlUtils.faviconUrlFor(tile.domain),
                    label = tile.title,
                    size = 42.dp,
                    fallbackTint = Color(tile.fallbackTint),
                    shape = RoundedCornerShape(13.dp),
                    monochrome = false,
                    localIconRes = tile.localIconRes,
                    darkBadge = tile.darkIconSurface
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = tile.title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.1).sp
            ),
            color = glass.textPrimary.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
