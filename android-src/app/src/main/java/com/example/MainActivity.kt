package com.example

import android.app.Activity
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.CookieManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BrowserSheet
import com.example.data.BrowserTab
import com.example.data.QibrooUiStyle
import com.example.data.rememberEffectiveGlassState
import com.example.ui.components.AddressEditingOverlay
import com.example.ui.components.AureliaFloatingAddressBar
import com.example.ui.components.FloatingAddressBar
import com.example.ui.components.HorizonFloatingAddressBar
import com.example.ui.components.LocalIsFastScrolling
import com.example.ui.components.LocalQibrooBackdrop
import com.example.ui.components.PrismFloatingAddressBar
import com.example.ui.components.QibrooWebViewPool
import com.example.ui.screens.AureliaNewTabScreen
import com.example.ui.screens.AureliaPalette
import com.example.ui.screens.BrowserSheetsHost
import com.example.ui.screens.HorizonNewTabScreen
import com.example.ui.screens.HorizonPalette
import com.example.ui.screens.NewTabScreen
import com.example.ui.screens.PrismNewTabScreen
import com.example.ui.screens.PrismPalette
import com.example.ui.screens.TabOverviewScreen
import com.example.ui.theme.QibrooTheme
import com.example.viewmodel.BrowserViewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val browserViewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val settings by browserViewModel.settings.collectAsStateWithLifecycle()
            val effectiveGlass = rememberEffectiveGlassState(settings.glassEnabled)
            QibrooTheme(
                darkTheme = settings.darkMode,
                glassEnabled = effectiveGlass.enabled,
                glassDisableReason = effectiveGlass.reason
            ) {
                QibrooApp(viewModel = browserViewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // Persist cookies for all signed-in accounts (Google, YouTube, Instagram, etc.)
        try {
            CookieManager.getInstance().flush()
        } catch (_: Exception) {
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            try {
                coil.Coil.imageLoader(this).memoryCache?.clear()
            } catch (_: Exception) {
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.dataString?.let { url ->
                browserViewModel.openExternalUrl(url)
            }
        }
    }
}

@Composable
private fun QibrooApp(viewModel: BrowserViewModel) {
    val context = LocalContext.current
    val view = LocalView.current
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val tabPreviews by viewModel.tabPreviews.collectAsStateWithLifecycle()
    val isOverviewOpen by viewModel.isOverviewOpen.collectAsStateWithLifecycle()
    val isEditingAddress by viewModel.isEditingAddress.collectAsStateWithLifecycle()
    val addressInput by viewModel.addressInput.collectAsStateWithLifecycle()
    val tabSearchQuery by viewModel.tabSearchQuery.collectAsStateWithLifecycle()
    val activeSheet by viewModel.activeSheet.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val isAiGenerating by viewModel.isAiGenerating.collectAsStateWithLifecycle()
    val isWebFastScrolling by viewModel.isFastScrolling.collectAsStateWithLifecycle()
    var isNewTabScrolling by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(500L)
        showSplash = false
    }

    LaunchedEffect(viewModel.snackMessages) {
        viewModel.snackMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val activeTab = remember(tabs, activeTabId) {
        tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull() ?: BrowserTab(id = "default")
    }
    val isBookmarked = remember(bookmarks, activeTab.url) {
        !activeTab.isNewTab && bookmarks.any { it.url == activeTab.url }
    }

    // Every opened website sits from top status bar straight down to the blank pill dock area
    // (or flush to the top of the software keyboard when typing inside a webpage)
    val isWebsiteVisible = !activeTab.isNewTab
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val uiStyle = settings.uiStyle

    // Match top status bar color to the active website and flip system icons black/white automatically
    val fallbackBarColor = if (settings.darkMode) Color.Black else Color.White
    val styledDockFallback = when (uiStyle) {
        QibrooUiStyle.PRISM -> PrismPalette.dockColor(settings.darkMode)
        QibrooUiStyle.AURELIA -> AureliaPalette.dockColor(settings.darkMode)
        QibrooUiStyle.HORIZON -> HorizonPalette.dockColor(settings.darkMode)
        QibrooUiStyle.CLASSIC -> fallbackBarColor
    }
    val targetStatusBarColor = if (showSplash || isOverviewOpen || activeTab.isNewTab) {
        if (!showSplash) styledDockFallback else fallbackBarColor
    } else {
        activeTab.topBarColor?.let { Color(it) } ?: fallbackBarColor
    }
    val targetBottomBarColor = if (!showSplash) styledDockFallback else fallbackBarColor
    val animatedStatusBarColor by animateColorAsState(
        targetValue = targetStatusBarColor,
        animationSpec = tween(durationMillis = 180),
        label = "status_bar_theme_color"
    )
    val animatedBottomBarColor by animateColorAsState(
        targetValue = targetBottomBarColor,
        animationSpec = tween(durationMillis = 180),
        label = "bottom_bar_theme_color"
    )
    val useDarkStatusIcons = ColorUtils.calculateLuminance(animatedStatusBarColor.toArgb()) > 0.5
    val useDarkNavIcons = if (isWebsiteVisible && !isOverviewOpen && !showSplash) {
        ColorUtils.calculateLuminance(animatedBottomBarColor.toArgb()) > 0.5
    } else {
        !settings.darkMode
    }

    SideEffect {
        val window = (context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = useDarkStatusIcons
        controller.isAppearanceLightNavigationBars = useDarkNavIcons
    }

    // Back gesture priority stack
    BackHandler(enabled = activeSheet != BrowserSheet.NONE) {
        viewModel.closeSheet()
    }
    BackHandler(enabled = activeSheet == BrowserSheet.NONE && isEditingAddress) {
        viewModel.stopEditingAddress()
    }
    BackHandler(enabled = activeSheet == BrowserSheet.NONE && !isEditingAddress && isOverviewOpen) {
        viewModel.closeOverview()
    }
    BackHandler(
        enabled = activeSheet == BrowserSheet.NONE &&
            !isEditingAddress &&
            !isOverviewOpen &&
            !activeTab.isNewTab &&
            activeTab.canGoBack
    ) {
        viewModel.goBack()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    .padding(bottom = if (isWebsiteVisible && isImeVisible) 12.dp else 86.dp)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val newTabStageBackdrop = rememberLayerBackdrop()
            val overlayBackdrop = if (activeTab.isNewTab && !isOverviewOpen && !showSplash) newTabStageBackdrop else null
            val isAnyFastScrolling = if (activeTab.isNewTab) isNewTabScrolling else isWebFastScrolling

            // Live browser stage: record visible New Tab into one shared layerBackdrop,
            // skip NewTabScreen when Overview is open, and keep hardware WebView outside layerBackdrop
            Box(modifier = Modifier.fillMaxSize()) {
                if (activeTab.isNewTab) {
                    if (!isOverviewOpen) {
                        Crossfade(
                            targetState = uiStyle,
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            label = "start_page_ui_style",
                            modifier = Modifier.layerBackdrop(newTabStageBackdrop)
                        ) { activeStyle ->
                            when (activeStyle) {
                                QibrooUiStyle.PRISM -> PrismNewTabScreen(
                                    isDark = settings.darkMode,
                                    recentHistory = history,
                                    onSearchTap = viewModel::startEditingAddress,
                                    onAskAiTap = { viewModel.openSheet(BrowserSheet.ASK_AI) },
                                    onShortcutTap = { url -> viewModel.navigateInActiveTab(url) },
                                    onOpenSettings = { viewModel.openSheet(BrowserSheet.SETTINGS) },
                                    onScrollingChanged = { isNewTabScrolling = it }
                                )

                                QibrooUiStyle.AURELIA -> AureliaNewTabScreen(
                                    isDark = settings.darkMode,
                                    recentHistory = history,
                                    onSearchTap = viewModel::startEditingAddress,
                                    onAskAiTap = { viewModel.openSheet(BrowserSheet.ASK_AI) },
                                    onShortcutTap = { url -> viewModel.navigateInActiveTab(url) },
                                    onOpenSettings = { viewModel.openSheet(BrowserSheet.SETTINGS) },
                                    onScrollingChanged = { isNewTabScrolling = it }
                                )

                                QibrooUiStyle.HORIZON -> HorizonNewTabScreen(
                                    isDark = settings.darkMode,
                                    recentHistory = history,
                                    onSearchTap = viewModel::startEditingAddress,
                                    onAskAiTap = { viewModel.openSheet(BrowserSheet.ASK_AI) },
                                    onShortcutTap = { url -> viewModel.navigateInActiveTab(url) },
                                    onOpenSettings = { viewModel.openSheet(BrowserSheet.SETTINGS) },
                                    onScrollingChanged = { isNewTabScrolling = it }
                                )

                                QibrooUiStyle.CLASSIC -> NewTabScreen(
                                    isDark = settings.darkMode,
                                    recentHistory = history,
                                    onSearchTap = viewModel::startEditingAddress,
                                    onAskAiTap = { viewModel.openSheet(BrowserSheet.ASK_AI) },
                                    onShortcutTap = { url -> viewModel.navigateInActiveTab(url) },
                                    onScrollingChanged = { isNewTabScrolling = it }
                                )
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top status bar painted with the active website's theme/header color
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsTopHeight(WindowInsets.statusBars)
                                .background(animatedStatusBarColor)
                        )
                        // Website viewport: fills top-to-bottom normally, or stops cleanly above the pill dock when the site has bottom UI
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            QibrooWebViewPool(
                                activeTab = activeTab,
                                isDarkTheme = settings.darkMode,
                                webActions = viewModel.webActions,
                                onPageStarted = viewModel::onWebPageStarted,
                                onProgressChanged = viewModel::onWebProgressChanged,
                                onTitleChanged = viewModel::onWebTitleChanged,
                                onPageFinished = viewModel::onWebPageFinished,
                                onThemeColorChanged = viewModel::onWebThemeColorChanged,
                                onHistoryStateChanged = viewModel::onWebHistoryStateChanged,
                                onScrollDelta = viewModel::onWebScrolled,
                                onSnapshotCaptured = viewModel::onTabSnapshotCaptured,
                                onDownloadStarted = viewModel::recordDownload,
                                onExternalIntentFailed = viewModel::emitSnack,
                                onOpenNewTabRequested = { url -> viewModel.createNewTab(url, true) },
                                onCopyUrl = { url ->
                                    copyToClipboard(context, url)
                                    viewModel.emitSnack("Link copied to clipboard")
                                },
                                onShareUrl = { url -> shareUrl(context, url, url) }
                            )
                        }
                        if (isImeVisible) {
                            // Keep the active webpage input right above the keyboard with zero pill overlap
                            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.ime))
                        } else {
                            // Clean blank pill area below every opened website (Safari-style: webpage runs top till pill)
                            val hairlineColor = if (useDarkNavIcons) {
                                Color.Black.copy(alpha = 0.07f)
                            } else {
                                Color.White.copy(alpha = 0.10f)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(animatedBottomBarColor)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(0.75.dp)
                                        .background(hairlineColor)
                                )
                                Spacer(modifier = Modifier.height(76.dp))
                                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                            }
                        }
                    }
                }
            }

            // Full-size Safari-style Liquid Glass Address Bar (hides only while actively typing in a webpage or omnibox)
            val showFullPill = !isOverviewOpen && !isEditingAddress && !(isWebsiteVisible && isImeVisible)
            AnimatedVisibility(
                visible = showFullPill,
                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.96f, animationSpec = tween(150)),
                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.96f, animationSpec = tween(120)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                CompositionLocalProvider(
                    LocalQibrooBackdrop provides overlayBackdrop,
                    LocalIsFastScrolling provides isAnyFastScrolling
                ) {
                    when (uiStyle) {
                        QibrooUiStyle.PRISM -> PrismFloatingAddressBar(
                            activeTab = activeTab,
                            tabCount = tabs.size,
                            isBookmarked = isBookmarked,
                            onBack = viewModel::goBack,
                            onReloadOrStop = viewModel::reloadOrStop,
                            onOpenTabs = viewModel::openOverview,
                            onOpenMenu = { viewModel.openSheet(BrowserSheet.MENU) },
                            onAskAi = { viewModel.openSheet(BrowserSheet.ASK_AI) },
                            onStartEditing = viewModel::startEditingAddress,
                            onSwipePreviousTab = { viewModel.switchTabRelative(-1) },
                            onSwipeNextTab = { viewModel.switchTabRelative(1) },
                            onCopyLink = {
                                copyToClipboard(context, activeTab.url)
                                viewModel.emitSnack("Link copied to clipboard")
                            },
                            onShare = { shareUrl(context, activeTab.title, activeTab.url) },
                            onToggleBookmark = viewModel::toggleCurrentBookmark,
                            onToggleDesktopSite = viewModel::toggleDesktopSite,
                            onOpenExternal = { openExternally(context, activeTab.url) }
                        )

                        QibrooUiStyle.AURELIA -> AureliaFloatingAddressBar(
                            isDark = settings.darkMode,
                            activeTab = activeTab,
                            tabCount = tabs.size,
                            isBookmarked = isBookmarked,
                            onBack = viewModel::goBack,
                            onReloadOrStop = viewModel::reloadOrStop,
                            onOpenTabs = viewModel::openOverview,
                            onOpenMenu = { viewModel.openSheet(BrowserSheet.MENU) },
                            onAskAi = { viewModel.openSheet(BrowserSheet.ASK_AI) },
                            onStartEditing = viewModel::startEditingAddress,
                            onSwipePreviousTab = { viewModel.switchTabRelative(-1) },
                            onSwipeNextTab = { viewModel.switchTabRelative(1) },
                            onCopyLink = {
                                copyToClipboard(context, activeTab.url)
                                viewModel.emitSnack("Link copied to clipboard")
                            },
                            onShare = { shareUrl(context, activeTab.title, activeTab.url) },
                            onToggleBookmark = viewModel::toggleCurrentBookmark,
                            onToggleDesktopSite = viewModel::toggleDesktopSite,
                            onOpenExternal = { openExternally(context, activeTab.url) }
                        )

                        QibrooUiStyle.HORIZON -> HorizonFloatingAddressBar(
                            isDark = settings.darkMode,
                            activeTab = activeTab,
                            tabCount = tabs.size,
                            isBookmarked = isBookmarked,
                            onBack = viewModel::goBack,
                            onReloadOrStop = viewModel::reloadOrStop,
                            onOpenTabs = viewModel::openOverview,
                            onOpenMenu = { viewModel.openSheet(BrowserSheet.MENU) },
                            onAskAi = { viewModel.openSheet(BrowserSheet.ASK_AI) },
                            onStartEditing = viewModel::startEditingAddress,
                            onSwipePreviousTab = { viewModel.switchTabRelative(-1) },
                            onSwipeNextTab = { viewModel.switchTabRelative(1) },
                            onCopyLink = {
                                copyToClipboard(context, activeTab.url)
                                viewModel.emitSnack("Link copied to clipboard")
                            },
                            onShare = { shareUrl(context, activeTab.title, activeTab.url) },
                            onToggleBookmark = viewModel::toggleCurrentBookmark,
                            onToggleDesktopSite = viewModel::toggleDesktopSite,
                            onOpenExternal = { openExternally(context, activeTab.url) }
                        )

                        QibrooUiStyle.CLASSIC -> FloatingAddressBar(
                            activeTab = activeTab,
                            tabCount = tabs.size,
                            isBookmarked = isBookmarked,
                            onBack = viewModel::goBack,
                            onForward = viewModel::goForward,
                            onReloadOrStop = viewModel::reloadOrStop,
                            onOpenTabs = viewModel::openOverview,
                            onOpenMenu = { viewModel.openSheet(BrowserSheet.MENU) },
                            onStartEditing = viewModel::startEditingAddress,
                            onSwipePreviousTab = { viewModel.switchTabRelative(-1) },
                            onSwipeNextTab = { viewModel.switchTabRelative(1) },
                            onCopyLink = {
                                copyToClipboard(context, activeTab.url)
                                viewModel.emitSnack("Link copied to clipboard")
                            },
                            onShare = { shareUrl(context, activeTab.title, activeTab.url) },
                            onToggleBookmark = viewModel::toggleCurrentBookmark,
                            onToggleDesktopSite = viewModel::toggleDesktopSite,
                            onOpenExternal = { openExternally(context, activeTab.url) }
                        )
                    }
                }
            }

            // Omnibox Editing Overlay
            AnimatedVisibility(
                visible = isEditingAddress && !isOverviewOpen,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(130)),
                modifier = Modifier.fillMaxSize()
            ) {
                CompositionLocalProvider(
                    LocalQibrooBackdrop provides overlayBackdrop,
                    LocalIsFastScrolling provides isAnyFastScrolling
                ) {
                    AddressEditingOverlay(
                        value = addressInput,
                        bookmarks = bookmarks,
                        history = history,
                        onValueChange = viewModel::updateAddressInput,
                        onSubmit = viewModel::submitAddress,
                        onAskAi = viewModel::openAskAiFromSearch,
                        onDismiss = viewModel::stopEditingAddress,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Zoomed Tab Grid Overview (short smooth fade+scale, no bounce)
            AnimatedVisibility(
                visible = isOverviewOpen,
                enter = fadeIn(tween(160)) + scaleIn(
                    initialScale = 0.95f,
                    animationSpec = tween(180, easing = FastOutSlowInEasing)
                ),
                exit = fadeOut(tween(130)) + scaleOut(
                    targetScale = 0.95f,
                    animationSpec = tween(140, easing = FastOutSlowInEasing)
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                TabOverviewScreen(
                    tabs = tabs,
                    activeTabId = activeTab.id,
                    tabPreviews = tabPreviews,
                    searchQuery = tabSearchQuery,
                    isDark = settings.darkMode,
                    onSearchQueryChange = viewModel::updateTabSearchQuery,
                    onSelectTab = viewModel::selectTab,
                    onCloseTab = viewModel::closeTab,
                    onNewTab = { viewModel.createNewTab() },
                    onCloseAllTabs = viewModel::closeAllTabs,
                    onDone = viewModel::closeOverview,
                    uiStyle = uiStyle
                )
            }

            // Modal Bottom Sheets
            CompositionLocalProvider(
                LocalQibrooBackdrop provides overlayBackdrop,
                LocalIsFastScrolling provides isAnyFastScrolling
            ) {
                BrowserSheetsHost(
                    activeSheet = activeSheet,
                    activeTab = activeTab,
                    isBookmarked = isBookmarked,
                    bookmarks = bookmarks,
                    history = history,
                    downloads = downloads,
                    settings = settings,
                    aiMessages = aiMessages,
                    isAiGenerating = isAiGenerating,
                    onDismiss = viewModel::closeSheet,
                    onOpenSheet = viewModel::openSheet,
                    onNewTab = { viewModel.createNewTab() },
                    onNavigate = viewModel::navigateInActiveTab,
                    onCopyLink = {
                        copyToClipboard(context, activeTab.url)
                        viewModel.emitSnack("Link copied to clipboard")
                    },
                    onShare = { shareUrl(context, activeTab.title, activeTab.url) },
                    onToggleBookmark = viewModel::toggleCurrentBookmark,
                    onToggleDesktop = viewModel::toggleDesktopSite,
                    onOpenExternal = { openExternally(context, activeTab.url) },
                    onDeleteBookmark = viewModel::deleteBookmark,
                    onDeleteHistoryItem = viewModel::deleteHistoryItem,
                    onClearHistory = viewModel::clearHistory,
                    onDeleteDownload = viewModel::deleteDownload,
                    onClearDownloads = viewModel::clearDownloads,
                    onOpenDownloadsApp = { openSystemDownloads(context) },
                    onSetGlassEnabled = viewModel::setGlassEnabled,
                    onSetDarkMode = viewModel::setDarkMode,
                    onSetSearchEngine = viewModel::setSearchEngine,
                    onSetUiStyle = viewModel::setUiStyle,
                    onSendAiPrompt = viewModel::sendAiPrompt,
                    onClearAiChat = viewModel::clearAiChat,
                    onCopyText = { text ->
                        copyToClipboard(context, text)
                        viewModel.emitSnack("Copied reply")
                    }
                )
            }

            // Cold-start Splash Screen displaying the transparent Qibroo logo with zero background box
            AnimatedVisibility(
                visible = showSplash,
                enter = fadeIn(tween(0)),
                exit = fadeOut(tween(260)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (settings.darkMode) Color.Black else Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_qibroo_logo_nobg),
                        contentDescription = "Qibroo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(132.dp)
                    )
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Qibroo", text))
}

private fun shareUrl(context: Context, title: String, url: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, url)
    }
    context.startActivity(Intent.createChooser(intent, "Share link"))
}

private fun openExternally(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}

private fun openSystemDownloads(context: Context) {
    try {
        val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}
