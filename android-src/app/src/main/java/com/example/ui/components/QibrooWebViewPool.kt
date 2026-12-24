package com.example.ui.components

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.Message
import kotlin.math.abs
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.BrowserTab
import com.example.data.UrlUtils
import com.example.viewmodel.WebAction
import kotlinx.coroutines.flow.Flow

private const val MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
private const val DESKTOP_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

private const val THEME_COLOR_PROBE_JS = """
(function() {
  function isOpaque(c) {
    if (!c) return false;
    c = c.trim().toLowerCase();
    if (!c || c === 'transparent' || c === 'inherit' || c === 'initial' || c === 'unset') return false;
    var m = c.match(/rgba\(([^)]+)\)/);
    if (m) {
      var parts = m[1].split(',');
      if (parts.length === 4 && parseFloat(parts[3]) < 0.85) return false;
    }
    return true;
  }
  var metas = document.querySelectorAll('meta[name="theme-color"]');
  for (var i = 0; i < metas.length; i++) {
    var content = metas[i].getAttribute('content');
    var media = metas[i].getAttribute('media');
    if (content && isOpaque(content)) {
      if (!media || (window.matchMedia && window.matchMedia(media).matches)) {
        return content.trim();
      }
    }
  }
  var msTile = document.querySelector('meta[name="msapplication-TileColor"]');
  if (msTile && isOpaque(msTile.getAttribute('content'))) {
    return msTile.getAttribute('content').trim();
  }
  var topEl = document.querySelector('ytm-mobile-topbar-renderer, #masthead, header, nav, [role="banner"]');
  if (topEl) {
    var topBg = window.getComputedStyle(topEl).backgroundColor;
    if (isOpaque(topBg)) return topBg;
  }
  var bodyBg = document.body ? window.getComputedStyle(document.body).backgroundColor : '';
  if (isOpaque(bodyBg)) return bodyBg;
  var htmlBg = document.documentElement ? window.getComputedStyle(document.documentElement).backgroundColor : '';
  if (isOpaque(htmlBg)) return htmlBg;
  return '';
})();
"""

private const val MAX_LIVE_WEBVIEWS = 6

@Composable
fun QibrooWebViewPool(
    activeTab: BrowserTab,
    isDarkTheme: Boolean,
    webActions: Flow<WebAction>,
    onPageStarted: (String, String) -> Unit,
    onProgressChanged: (String, Int) -> Unit,
    onTitleChanged: (String, String) -> Unit,
    onPageFinished: (String, String, String, Boolean, Boolean) -> Unit,
    onThemeColorChanged: (String, Int?) -> Unit,
    onHistoryStateChanged: (String, Boolean, Boolean) -> Unit,
    onScrollDelta: (Int, Int) -> Unit,
    onSnapshotCaptured: (String, Bitmap) -> Unit,
    onDownloadStarted: (String, String, String, Long) -> Unit,
    onExternalIntentFailed: (String) -> Unit,
    onOpenNewTabRequested: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onShareUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // LRU-ordered pool (access order): oldest inactive WebViews are saved & evicted above MAX_LIVE_WEBVIEWS
    val webViews = remember { LinkedHashMap<String, WebView>(8, 0.75f, true) }
    val savedStates = remember { mutableMapOf<String, Bundle>() }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    val latestOnPageStarted by rememberUpdatedState(onPageStarted)
    val latestOnProgressChanged by rememberUpdatedState(onProgressChanged)
    val latestOnTitleChanged by rememberUpdatedState(onTitleChanged)
    val latestOnPageFinished by rememberUpdatedState(onPageFinished)
    val latestOnThemeColorChanged by rememberUpdatedState(onThemeColorChanged)
    val latestOnHistoryStateChanged by rememberUpdatedState(onHistoryStateChanged)
    val latestOnScrollDelta by rememberUpdatedState(onScrollDelta)
    val latestOnDownloadStarted by rememberUpdatedState(onDownloadStarted)
    val latestOnExternalIntentFailed by rememberUpdatedState(onExternalIntentFailed)
    val latestOnOpenNewTabRequested by rememberUpdatedState(onOpenNewTabRequested)
    val latestOnCopyUrl by rememberUpdatedState(onCopyUrl)
    val latestOnShareUrl by rememberUpdatedState(onShareUrl)

    fun evictOverflowWebViews(keepTabId: String) {
        while (webViews.size > MAX_LIVE_WEBVIEWS) {
            val oldest = webViews.entries.firstOrNull { it.key != keepTabId } ?: break
            val evictId = oldest.key
            val evictView = oldest.value
            try {
                val bundle = Bundle()
                evictView.saveState(bundle)
                savedStates[evictId] = bundle
            } catch (_: Exception) {
            }
            webViews.remove(evictId)
            (evictView.parent as? ViewGroup)?.removeView(evictView)
            evictView.stopLoading()
            evictView.onPause()
            evictView.destroy()
        }
    }

    fun captureSnapshot(tabId: String, view: WebView) {
        if (view.width <= 0 || view.height <= 0) return
        try {
            val scale = 0.25f
            val bmpW = (view.width * scale).toInt().coerceIn(108, 360)
            val bmpH = (view.height * scale).toInt().coerceIn(144, 540)
            // RGB_565 uses 50% less RAM than ARGB_8888 with crisp preview quality
            val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.RGB_565)
            val canvas = Canvas(bitmap)
            canvas.scale(bmpW.toFloat() / view.width, bmpH.toFloat() / view.height)
            view.draw(canvas)
            onSnapshotCaptured(tabId, bitmap)
        } catch (_: Exception) {
            // Skip snapshot if view isn't ready to draw yet
        }
    }

    LaunchedEffect(webActions) {
        webActions.collect { action ->
            when (action) {
                is WebAction.LoadUrl -> {
                    webViews[action.tabId]?.loadUrl(action.url)
                }
                is WebAction.Reload -> {
                    webViews[action.tabId]?.reload()
                }
                is WebAction.Stop -> {
                    webViews[action.tabId]?.stopLoading()
                }
                is WebAction.GoBack -> {
                    webViews[action.tabId]?.let { wv ->
                        if (wv.canGoBack()) wv.goBack()
                    }
                }
                is WebAction.GoForward -> {
                    webViews[action.tabId]?.let { wv ->
                        if (wv.canGoForward()) wv.goForward()
                    }
                }
                is WebAction.ToggleDesktop -> {
                    webViews[action.tabId]?.let { wv ->
                        applyDesktopMode(wv, action.isDesktop)
                        wv.reload()
                    }
                }
                is WebAction.RequestSnapshot -> {
                    webViews[action.tabId]?.let { wv ->
                        captureSnapshot(action.tabId, wv)
                    }
                }
                is WebAction.CloseTab -> {
                    savedStates.remove(action.tabId)
                    webViews.remove(action.tabId)?.let { wv ->
                        (wv.parent as? ViewGroup)?.removeView(wv)
                        wv.stopLoading()
                        wv.onPause()
                        wv.destroy()
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                CookieManager.getInstance().flush()
            } catch (_: Exception) {
            }
            webViews.values.forEach { wv ->
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.stopLoading()
                wv.onPause()
                wv.destroy()
            }
            webViews.clear()
            savedStates.clear()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (!activeTab.isNewTab) {
            val activeWebView = remember(activeTab.id) {
                webViews.getOrPut(activeTab.id) {
                    createTabWebView(
                        context = context,
                        tab = activeTab,
                        isDarkTheme = isDarkTheme,
                        onPageStarted = { id, url -> latestOnPageStarted(id, url) },
                        onProgressChanged = { id, p -> latestOnProgressChanged(id, p) },
                        onTitleChanged = { id, t -> latestOnTitleChanged(id, t) },
                        onPageFinished = { tabId, url, title, canBack, canFwd, view ->
                            try {
                                CookieManager.getInstance().flush()
                            } catch (_: Exception) {
                            }
                            latestOnPageFinished(tabId, url, title, canBack, canFwd)
                            probeWebThemeColor(view, tabId) { id, color ->
                                latestOnThemeColorChanged(id, color)
                            }
                            // Re-probe shortly after SPAs paint their top header
                            view.postDelayed({
                                probeWebThemeColor(view, tabId) { id, color ->
                                    latestOnThemeColorChanged(id, color)
                                }
                            }, 450L)
                            view.postDelayed({
                                captureSnapshot(tabId, view)
                            }, 280L)
                        },
                        onThemeColorChanged = { id, color -> latestOnThemeColorChanged(id, color) },
                        onHistoryStateChanged = { id, back, fwd -> latestOnHistoryStateChanged(id, back, fwd) },
                        onScrollDelta = { dy, y -> latestOnScrollDelta(dy, y) },
                        onDownloadStarted = { fn, url, mime, len -> latestOnDownloadStarted(fn, url, mime, len) },
                        onExternalIntentFailed = { msg -> latestOnExternalIntentFailed(msg) },
                        onOpenNewTabRequested = { url -> latestOnOpenNewTabRequested(url) },
                        onCopyUrl = { url -> latestOnCopyUrl(url) },
                        onShareUrl = { url -> latestOnShareUrl(url) },
                        onShowCustomView = { view, callback ->
                            customFullscreenView = view
                            customViewCallback = callback
                        },
                        onHideCustomView = {
                            customFullscreenView = null
                            customViewCallback?.onCustomViewHidden()
                            customViewCallback = null
                        },
                        savedState = savedStates.remove(activeTab.id)
                    )
                }.also {
                    evictOverflowWebViews(activeTab.id)
                }
            }

            // Pause inactive background WebViews to slash CPU, RAM, and battery drain
            LaunchedEffect(activeTab.id) {
                webViews.forEach { (id, wv) ->
                    if (id == activeTab.id) wv.onResume() else wv.onPause()
                }
                if (!activeWebView.url.isNullOrBlank()) {
                    probeWebThemeColor(activeWebView, activeTab.id) { id, color ->
                        latestOnThemeColorChanged(id, color)
                    }
                }
            }

            LaunchedEffect(activeTab.id, activeTab.isDesktopSite) {
                applyDesktopMode(activeWebView, activeTab.isDesktopSite)
            }

            LaunchedEffect(activeTab.id, activeTab.url) {
                if (activeWebView.url.isNullOrBlank() && !activeTab.isNewTab) {
                    activeWebView.loadUrl(activeTab.url)
                }
            }

            LaunchedEffect(isDarkTheme, activeTab.id) {
                activeWebView.setBackgroundColor(if (isDarkTheme) Color.BLACK else Color.WHITE)
            }

            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isDarkTheme) androidx.compose.ui.graphics.Color.Black
                        else androidx.compose.ui.graphics.Color.White
                    ),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { container ->
                    if (container.getChildAt(0) !== activeWebView) {
                        container.removeAllViews()
                        (activeWebView.parent as? ViewGroup)?.removeView(activeWebView)
                        container.addView(
                            activeWebView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                }
            )
        }

        // Fullscreen HTML5 video container
        customFullscreenView?.let { fsView ->
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color.Black),
                factory = {
                    (fsView.parent as? ViewGroup)?.removeView(fsView)
                    fsView
                }
            )
        }
    }
}

private fun probeWebThemeColor(
    webView: WebView,
    tabId: String,
    onResult: (String, Int?) -> Unit
) {
    try {
        webView.evaluateJavascript(THEME_COLOR_PROBE_JS) { raw ->
            val parsed = UrlUtils.parseWebColor(raw)
            if (parsed != null) {
                onResult(tabId, parsed)
            }
        }
    } catch (_: Exception) {
        // View may be destroyed
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createTabWebView(
    context: Context,
    tab: BrowserTab,
    isDarkTheme: Boolean,
    onPageStarted: (String, String) -> Unit,
    onProgressChanged: (String, Int) -> Unit,
    onTitleChanged: (String, String) -> Unit,
    onPageFinished: (String, String, String, Boolean, Boolean, WebView) -> Unit,
    onThemeColorChanged: (String, Int?) -> Unit,
    onHistoryStateChanged: (String, Boolean, Boolean) -> Unit,
    onScrollDelta: (Int, Int) -> Unit,
    onDownloadStarted: (String, String, String, Long) -> Unit,
    onExternalIntentFailed: (String) -> Unit,
    onOpenNewTabRequested: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onShareUrl: (String) -> Unit,
    onShowCustomView: (View, WebChromeClient.CustomViewCallback?) -> Unit,
    onHideCustomView: () -> Unit,
    savedState: Bundle? = null
): WebView {
    val tabId = tab.id
    return WebView(context).apply {
        setBackgroundColor(if (isDarkTheme) Color.BLACK else Color.WHITE)
        isVerticalScrollBarEnabled = true
        overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS

        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadsImagesAutomatically = true
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = false
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = if (tab.isDesktopSite) DESKTOP_UA else MOBILE_UA
        }

        val webViewInstance = this
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webViewInstance, true)
        }

        // Only forward fast-scroll deltas to avoid hundreds of Kotlin calls per drag gesture
        setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
            val dy = scrollY - oldScrollY
            if (abs(dy) > 26) {
                onScrollDelta(dy, scrollY)
            }
        }

        // Long-press links and images to open in new tab, copy, or share
        setOnLongClickListener {
            val hit = hitTestResult
            val type = hit.type
            val isLinkOrImage =
                type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                    type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE ||
                    type == WebView.HitTestResult.IMAGE_TYPE

            if (!isLinkOrImage) return@setOnLongClickListener false

            val extra = hit.extra
            if (!extra.isNullOrBlank() &&
                (extra.startsWith("http://", true) || extra.startsWith("https://", true))
            ) {
                showLinkContextDialog(context, extra, onOpenNewTabRequested, onCopyUrl, onShareUrl)
                return@setOnLongClickListener true
            }

            val handler = Handler(Looper.getMainLooper()) { msg ->
                val url = msg.data.getString("url").orEmpty()
                if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                    showLinkContextDialog(context, url, onOpenNewTabRequested, onCopyUrl, onShareUrl)
                }
                true
            }
            requestFocusNodeHref(handler.obtainMessage())
            true
        }

        setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            onDownloadStarted(fileName, url, mimeType ?: "application/octet-stream", contentLength)
            try {
                val request = DownloadManager.Request(Uri.parse(url)).apply {
                    setMimeType(mimeType)
                    addRequestHeader("User-Agent", userAgent)
                    setDescription("Downloading with Qibroo")
                    setTitle(fileName)
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                }
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
            } catch (_: Exception) {
                onExternalIntentFailed("Saved entry to Downloads list (file couldn't be queued directly).")
            }
        }

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase().orEmpty()
                if (scheme == "http" || scheme == "https") {
                    return false
                }
                return try {
                    val intent = if (scheme == "intent") {
                        Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
                    } else {
                        Intent(Intent.ACTION_VIEW, uri)
                    }
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    true
                } catch (_: Exception) {
                    onExternalIntentFailed("No app available to open this link.")
                    true
                }
            }

            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                showSslErrorDialog(context, error, handler)
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (!url.isNullOrBlank()) {
                    onPageStarted(tabId, url)
                    onHistoryStateChanged(tabId, view?.canGoBack() == true, view?.canGoForward() == true)
                }
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                if (view != null) {
                    probeWebThemeColor(view, tabId, onThemeColorChanged)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (!url.isNullOrBlank() && view != null) {
                    onPageFinished(
                        tabId,
                        url,
                        view.title.orEmpty(),
                        view.canGoBack(),
                        view.canGoForward(),
                        view
                    )
                }
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgressChanged(tabId, newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    onTitleChanged(tabId, title)
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val tempWebView = WebView(context)
                var opened = false
                var destroyed = false

                fun dispatchAndDestroy(targetUrl: String?) {
                    if (!opened && !targetUrl.isNullOrBlank() &&
                        (targetUrl.startsWith("http://", true) || targetUrl.startsWith("https://", true))
                    ) {
                        opened = true
                        onOpenNewTabRequested(targetUrl)
                    }
                    if (!destroyed) {
                        destroyed = true
                        tempWebView.stopLoading()
                        tempWebView.post { tempWebView.destroy() }
                    }
                }

                tempWebView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        popupView: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        dispatchAndDestroy(request?.url?.toString())
                        return true
                    }

                    override fun onPageStarted(popupView: WebView?, url: String?, favicon: Bitmap?) {
                        dispatchAndDestroy(url)
                    }
                }
                transport.webView = tempWebView
                resultMsg.sendToTarget()
                return true
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view != null) {
                    onShowCustomView(view, callback)
                }
            }

            override fun onHideCustomView() {
                onHideCustomView()
            }
        }

        if (savedState != null) {
            try {
                restoreState(savedState)
            } catch (_: Exception) {
                if (!tab.isNewTab) loadUrl(tab.url)
            }
        } else if (!tab.isNewTab) {
            loadUrl(tab.url)
        }
    }
}

private fun showLinkContextDialog(
    context: Context,
    url: String,
    onOpenNewTab: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onShareUrl: (String) -> Unit
) {
    val actions = arrayOf("Open in new tab", "Copy link", "Share link")
    try {
        AlertDialog.Builder(context)
            .setTitle(url)
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> onOpenNewTab(url)
                    1 -> onCopyUrl(url)
                    2 -> onShareUrl(url)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    } catch (_: Exception) {
    }
}

private fun showSslErrorDialog(
    context: Context,
    error: SslError?,
    handler: SslErrorHandler?
) {
    val reason = when (error?.primaryError) {
        SslError.SSL_EXPIRED -> "The site's security certificate has expired."
        SslError.SSL_IDMISMATCH -> "The certificate hostname doesn't match this site."
        SslError.SSL_NOTYETVALID -> "The site's security certificate isn't valid yet."
        SslError.SSL_UNTRUSTED -> "The certificate authority isn't trusted."
        SslError.SSL_DATE_INVALID -> "The certificate date is invalid."
        else -> "The site's security certificate couldn't be verified."
    }
    try {
        AlertDialog.Builder(context)
            .setTitle("Security Warning")
            .setMessage("$reason\n\nFor your safety, Qibroo recommends going back.")
            .setCancelable(false)
            .setPositiveButton("Go Back") { _, _ -> handler?.cancel() }
            .setNegativeButton("Continue Anyway") { _, _ -> handler?.proceed() }
            .show()
    } catch (_: Exception) {
        handler?.cancel()
    }
}

private fun applyDesktopMode(webView: WebView, isDesktop: Boolean) {
    val targetUa = if (isDesktop) DESKTOP_UA else MOBILE_UA
    if (webView.settings.userAgentString != targetUa) {
        webView.settings.userAgentString = targetUa
        webView.settings.useWideViewPort = true
        webView.settings.loadWithOverviewMode = true
    }
}
