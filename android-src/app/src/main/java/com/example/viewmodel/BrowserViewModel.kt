package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiAssistantRepository
import com.example.data.AiMessage
import com.example.data.AiSiteLauncher
import com.example.data.BookmarkEntity
import com.example.data.BrowserRepository
import com.example.data.BrowserSettings
import com.example.data.BrowserSheet
import com.example.data.BrowserTab
import com.example.data.DownloadEntity
import com.example.data.HistoryEntity
import com.example.data.NEW_TAB_URL
import com.example.data.QibrooDatabase
import com.example.data.SettingsStore
import com.example.data.UrlUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs

private const val TAG = "BrowserViewModel"

sealed interface WebAction {
    data class LoadUrl(val tabId: String, val url: String) : WebAction
    data class Reload(val tabId: String) : WebAction
    data class Stop(val tabId: String) : WebAction
    data class GoBack(val tabId: String) : WebAction
    data class GoForward(val tabId: String) : WebAction
    data class ToggleDesktop(val tabId: String, val isDesktop: Boolean) : WebAction
    data class CloseTab(val tabId: String) : WebAction
    data class RequestSnapshot(val tabId: String) : WebAction
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val database = QibrooDatabase.getInstance(application)
    private val repository = BrowserRepository(database)
    private val settingsStore = SettingsStore(application)
    private val aiRepository = AiAssistantRepository()

    private val initialTabId = UUID.randomUUID().toString()

    private val _tabs = MutableStateFlow(listOf(BrowserTab(id = initialTabId)))
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(initialTabId)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _tabPreviews = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val tabPreviews: StateFlow<Map<String, Bitmap>> = _tabPreviews.asStateFlow()

    private val _isOverviewOpen = MutableStateFlow(false)
    val isOverviewOpen: StateFlow<Boolean> = _isOverviewOpen.asStateFlow()

    private val _isEditingAddress = MutableStateFlow(false)
    val isEditingAddress: StateFlow<Boolean> = _isEditingAddress.asStateFlow()

    private val _addressInput = MutableStateFlow("")
    val addressInput: StateFlow<String> = _addressInput.asStateFlow()

    private val _tabSearchQuery = MutableStateFlow("")
    val tabSearchQuery: StateFlow<String> = _tabSearchQuery.asStateFlow()

    private val _activeSheet = MutableStateFlow(BrowserSheet.NONE)
    val activeSheet: StateFlow<BrowserSheet> = _activeSheet.asStateFlow()

    private val _aiMessages = MutableStateFlow<List<AiMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiMessage>> = _aiMessages.asStateFlow()

    private val _isAiGenerating = MutableStateFlow(false)
    val isAiGenerating: StateFlow<Boolean> = _isAiGenerating.asStateFlow()

    private val _isFastScrolling = MutableStateFlow(false)
    val isFastScrolling: StateFlow<Boolean> = _isFastScrolling.asStateFlow()

    private var fastScrollResetJob: Job? = null
    private var lastFastScrollPulseMs: Long = 0L
    private val openedMessageIds = mutableSetOf<String>()

    val settings: StateFlow<BrowserSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrowserSettings())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _webActions = MutableSharedFlow<WebAction>(extraBufferCapacity = 32)
    val webActions = _webActions.asSharedFlow()

    private val _snackMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val snackMessages = _snackMessages.asSharedFlow()

    private var lastRecordedUrlByTab = mutableMapOf<String, String>()

    init {
        restoreSavedTabs()
    }

    private fun restoreSavedTabs() {
        viewModelScope.launch {
            val saved = repository.loadSavedTabs()
            if (saved.isNotEmpty()) {
                val restored = saved.map { entity ->
                    BrowserTab(
                        id = entity.id,
                        title = entity.title,
                        url = entity.url,
                        isDesktopSite = entity.isDesktopSite,
                        isSecure = UrlUtils.isSecureUrl(entity.url),
                        faviconUrl = UrlUtils.faviconUrlFor(entity.url)
                    )
                }
                _tabs.value = restored
                _activeTabId.value = restored.first().id
            }
        }
    }

    private fun persistTabs() {
        val snapshot = _tabs.value
        viewModelScope.launch {
            repository.saveTabs(snapshot)
        }
    }

    fun getActiveTab(): BrowserTab? =
        _tabs.value.firstOrNull { it.id == _activeTabId.value } ?: _tabs.value.firstOrNull()

    fun openExternalUrl(url: String) {
        val cleaned = url.trim()
        if (cleaned.isEmpty()) return
        val current = getActiveTab()
        if (current != null && current.isNewTab) {
            navigateInActiveTab(cleaned)
        } else {
            createNewTab(cleaned, openImmediately = true)
        }
    }

    fun createNewTab(initialUrl: String = NEW_TAB_URL, openImmediately: Boolean = true) {
        val resolved = if (initialUrl == NEW_TAB_URL) {
            NEW_TAB_URL
        } else {
            UrlUtils.resolveInput(initialUrl, settings.value.searchEngine)
        }
        val newTab = BrowserTab(
            id = UUID.randomUUID().toString(),
            title = if (resolved == NEW_TAB_URL) "New Tab" else UrlUtils.extractDomain(resolved),
            url = resolved,
            isSecure = UrlUtils.isSecureUrl(resolved),
            faviconUrl = if (resolved == NEW_TAB_URL) "" else UrlUtils.faviconUrlFor(resolved)
        )
        _tabs.update { it + newTab }
        if (openImmediately) {
            _activeTabId.value = newTab.id
            _isOverviewOpen.value = false
            _isEditingAddress.value = false
            _activeSheet.value = BrowserSheet.NONE
        }
        persistTabs()
    }

    fun selectTab(tabId: String) {
        if (_tabs.value.none { it.id == tabId }) return
        val previousId = _activeTabId.value
        if (previousId != tabId) {
            _webActions.tryEmit(WebAction.RequestSnapshot(previousId))
        }
        _activeTabId.value = tabId
        _isOverviewOpen.value = false
        _isEditingAddress.value = false
        _tabSearchQuery.value = ""
    }

    fun switchTabRelative(delta: Int) {
        val list = _tabs.value
        if (list.size <= 1) return
        val index = list.indexOfFirst { it.id == _activeTabId.value }.takeIf { it >= 0 } ?: 0
        val nextIndex = (index + delta + list.size) % list.size
        selectTab(list[nextIndex].id)
    }

    fun closeTab(tabId: String) {
        val currentList = _tabs.value
        val index = currentList.indexOfFirst { it.id == tabId }
        if (index == -1) return

        _webActions.tryEmit(WebAction.CloseTab(tabId))
        _tabPreviews.update { it - tabId }
        lastRecordedUrlByTab.remove(tabId)

        if (currentList.size == 1) {
            val replacement = BrowserTab(id = UUID.randomUUID().toString())
            _tabs.value = listOf(replacement)
            _activeTabId.value = replacement.id
            persistTabs()
            return
        }

        val updated = currentList.filterNot { it.id == tabId }
        _tabs.value = updated
        if (_activeTabId.value == tabId) {
            val newIndex = (index - 1).coerceAtLeast(0).coerceAtMost(updated.lastIndex)
            _activeTabId.value = updated[newIndex].id
        }
        persistTabs()
    }

    fun closeAllTabs() {
        _tabs.value.forEach { _webActions.tryEmit(WebAction.CloseTab(it.id)) }
        _tabPreviews.value = emptyMap()
        lastRecordedUrlByTab.clear()
        val fresh = BrowserTab(id = UUID.randomUUID().toString())
        _tabs.value = listOf(fresh)
        _activeTabId.value = fresh.id
        _isOverviewOpen.value = false
        _tabSearchQuery.value = ""
        persistTabs()
    }

    fun openOverview() {
        getActiveTab()?.let { tab ->
            if (!tab.isNewTab) {
                _webActions.tryEmit(WebAction.RequestSnapshot(tab.id))
            }
        }
        _isEditingAddress.value = false
        _isOverviewOpen.value = true
    }

    fun closeOverview() {
        _isOverviewOpen.value = false
        _tabSearchQuery.value = ""
    }

    fun updateTabSearchQuery(query: String) {
        _tabSearchQuery.value = query
    }

    fun startEditingAddress() {
        val active = getActiveTab()
        _addressInput.value = if (active == null || active.isNewTab) "" else active.url
        _isEditingAddress.value = true
    }

    fun updateAddressInput(value: String) {
        _addressInput.value = value
    }

    fun stopEditingAddress() {
        _isEditingAddress.value = false
    }

    fun submitAddress(rawInput: String = _addressInput.value) {
        val trimmed = rawInput.trim()
        _isEditingAddress.value = false
        if (trimmed.isEmpty()) return
        navigateInActiveTab(trimmed)
    }

    fun navigateInActiveTab(rawInput: String) {
        val active = getActiveTab() ?: return
        val resolved = UrlUtils.resolveInput(rawInput, settings.value.searchEngine)
        _isEditingAddress.value = false
        _isOverviewOpen.value = false
        _activeSheet.value = BrowserSheet.NONE

        _tabs.update { list ->
            list.map { tab ->
                if (tab.id == active.id) {
                    tab.copy(
                        url = resolved,
                        title = if (resolved == NEW_TAB_URL) "New Tab" else UrlUtils.extractDomain(resolved),
                        isLoading = resolved != NEW_TAB_URL,
                        progress = if (resolved != NEW_TAB_URL) 12 else 0,
                        isSecure = UrlUtils.isSecureUrl(resolved),
                        faviconUrl = if (resolved == NEW_TAB_URL) "" else UrlUtils.faviconUrlFor(resolved),
                        topBarColor = null
                    )
                } else {
                    tab
                }
            }
        }
        if (resolved != NEW_TAB_URL) {
            _webActions.tryEmit(WebAction.LoadUrl(active.id, resolved))
        }
        persistTabs()
    }

    fun onWebPageStarted(tabId: String, url: String) {
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id == tabId) {
                    val sameDomain = UrlUtils.extractDomain(tab.url) == UrlUtils.extractDomain(url)
                    tab.copy(
                        url = url,
                        isLoading = true,
                        isSecure = UrlUtils.isSecureUrl(url),
                        faviconUrl = UrlUtils.faviconUrlFor(url),
                        topBarColor = if (sameDomain) tab.topBarColor else null
                    )
                } else tab
            }
        }
    }

    fun onWebThemeColorChanged(tabId: String, colorInt: Int?) {
        val current = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (current.topBarColor == colorInt) return
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id == tabId) tab.copy(topBarColor = colorInt) else tab
            }
        }
    }

    fun onWebProgressChanged(tabId: String, progress: Int) {
        val current = _tabs.value.firstOrNull { it.id == tabId } ?: return
        val nextLoading = progress in 1..99
        // Avoid emitting 100 Compose recompositions per page load: update on 5% steps or start/finish
        val delta = abs(progress - current.progress)
        if (progress != 0 && progress != 100 && current.isLoading == nextLoading && delta < 5) {
            return
        }
        if (current.progress == progress && current.isLoading == nextLoading) return
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(progress = progress, isLoading = nextLoading)
                } else tab
            }
        }
    }

    fun onWebTitleChanged(tabId: String, title: String) {
        if (title.isBlank()) return
        val current = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (current.isNewTab || current.title == title) return
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id == tabId && !tab.isNewTab) tab.copy(title = title) else tab
            }
        }
    }

    fun onWebPageFinished(tabId: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) {
        val cleanTitle = title.ifBlank { UrlUtils.extractDomain(url) }
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(
                        url = url,
                        title = cleanTitle,
                        isLoading = false,
                        progress = 100,
                        canGoBack = canGoBack,
                        canGoForward = canGoForward,
                        isSecure = UrlUtils.isSecureUrl(url),
                        faviconUrl = UrlUtils.faviconUrlFor(url)
                    )
                } else tab
            }
        }
        if (url.isNotBlank() && url != NEW_TAB_URL && lastRecordedUrlByTab[tabId] != url) {
            lastRecordedUrlByTab[tabId] = url
            viewModelScope.launch {
                repository.recordVisit(cleanTitle, url)
            }
        }
        persistTabs()
    }

    fun onWebHistoryStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {
        val current = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (current.canGoBack == canGoBack && current.canGoForward == canGoForward) return
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id == tabId) tab.copy(canGoBack = canGoBack, canGoForward = canGoForward) else tab
            }
        }
    }

    fun onTabSnapshotCaptured(tabId: String, bitmap: Bitmap) {
        if (_tabs.value.none { it.id == tabId }) return
        _tabPreviews.update { it + (tabId to bitmap) }
    }

    fun onWebScrolled(deltaY: Int, scrollY: Int) {
        if (_isEditingAddress.value || _isOverviewOpen.value) return
        if (abs(deltaY) > 26) {
            setFastScrollingPulse()
        }
    }

    private fun setFastScrollingPulse() {
        val now = System.currentTimeMillis()
        if (_isFastScrolling.value && now - lastFastScrollPulseMs < 90L) return
        lastFastScrollPulseMs = now
        _isFastScrolling.value = true
        fastScrollResetJob?.cancel()
        fastScrollResetJob = viewModelScope.launch {
            delay(220L)
            _isFastScrolling.value = false
        }
    }

    fun goBack() {
        val active = getActiveTab() ?: return
        if (!active.isNewTab && active.canGoBack) {
            _webActions.tryEmit(WebAction.GoBack(active.id))
        }
    }

    fun goForward() {
        val active = getActiveTab() ?: return
        if (!active.isNewTab && active.canGoForward) {
            _webActions.tryEmit(WebAction.GoForward(active.id))
        }
    }

    fun reloadOrStop() {
        val active = getActiveTab() ?: return
        if (active.isNewTab) return
        if (active.isLoading) {
            _webActions.tryEmit(WebAction.Stop(active.id))
        } else {
            _webActions.tryEmit(WebAction.Reload(active.id))
        }
    }

    fun toggleDesktopSite() {
        val active = getActiveTab() ?: return
        val next = !active.isDesktopSite
        _tabs.update { list ->
            list.map { tab ->
                if (tab.id == active.id) tab.copy(isDesktopSite = next) else tab
            }
        }
        _webActions.tryEmit(WebAction.ToggleDesktop(active.id, next))
        persistTabs()
        emitSnack(if (next) "Desktop site enabled" else "Mobile site enabled")
    }

    fun openSheet(sheet: BrowserSheet) {
        _isEditingAddress.value = false
        _activeSheet.value = sheet
    }

    fun closeSheet() {
        _activeSheet.value = BrowserSheet.NONE
    }

    fun toggleCurrentBookmark() {
        val active = getActiveTab() ?: return
        if (active.isNewTab) {
            emitSnack("Open a website to bookmark it")
            return
        }
        viewModelScope.launch {
            val added = repository.toggleBookmark(active.title, active.url)
            emitSnack(if (added) "Added to bookmarks" else "Removed from bookmarks")
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            emitSnack("History cleared")
        }
    }

    fun recordDownload(fileName: String, url: String, mimeType: String, contentLength: Long) {
        viewModelScope.launch {
            repository.recordDownload(fileName, url, mimeType, contentLength, "Downloaded")
            emitSnack("Downloading $fileName")
        }
    }

    fun deleteDownload(id: Long) {
        viewModelScope.launch { repository.deleteDownload(id) }
    }

    fun clearDownloads() {
        viewModelScope.launch {
            repository.clearDownloads()
            emitSnack("Downloads list cleared")
        }
    }

    fun setGlassEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setGlassEnabled(enabled) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDarkMode(enabled) }
    }

    fun setSearchEngine(engineId: String) {
        viewModelScope.launch { settingsStore.setSearchEngine(engineId) }
    }

    fun setUiStyle(styleId: String) {
        viewModelScope.launch { settingsStore.setUiStyle(styleId) }
    }

    fun emitSnack(message: String) {
        _snackMessages.tryEmit(message)
    }

    // ---- Ask AI (MNAI Proxy + SSE Streaming) ----

    fun sendAiPrompt(rawPrompt: String, includeCurrentPageContext: Boolean = false) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _isAiGenerating.value) return

        val active = getActiveTab()
        val finalPrompt = if (includeCurrentPageContext && active != null && !active.isNewTab) {
            "Context: The user is currently viewing '${active.title}' at ${active.url}.\n\nUser request: $prompt"
        } else {
            prompt
        }

        val userMsg = AiMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = prompt
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderMsg = AiMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        val priorHistory = _aiMessages.value
        _aiMessages.value = priorHistory + userMsg + placeholderMsg
        _isAiGenerating.value = true

        viewModelScope.launch {
            try {
                val fullReply = aiRepository.streamReply(
                    history = priorHistory,
                    userPrompt = finalPrompt,
                    onChunk = { partialText ->
                        val visiblePartial = AiSiteLauncher.hidePendingOpenCommand(partialText)
                        _aiMessages.update { msgs ->
                            msgs.map { m ->
                                if (m.id == assistantMsgId) {
                                    m.copy(text = visiblePartial, isStreaming = true)
                                } else m
                            }
                        }
                    }
                )
                if (fullReply.isBlank()) {
                    val requestedFallback = AiSiteLauncher.extractRequestedSiteUrl(prompt)
                    if (requestedFallback != null) {
                        val domain = AiSiteLauncher.formatDisplayDomain(requestedFallback)
                        replaceAiMessage(
                            assistantMsgId,
                            text = "Opening $domain in a new tab.",
                            isError = false,
                            openedUrl = requestedFallback,
                            openedDomain = domain
                        )
                        if (openedMessageIds.add(assistantMsgId)) {
                            createNewTab(requestedFallback, openImmediately = true)
                            emitSnack("Opened $domain")
                        }
                    } else {
                        replaceAiMessage(
                            assistantMsgId,
                            text = "MNAI returned an empty response. Please try again.",
                            isError = true
                        )
                    }
                } else {
                    val parsed = AiSiteLauncher.parseAiReply(fullReply, prompt)
                    replaceAiMessage(
                        assistantMsgId,
                        text = parsed.displayText,
                        isError = false,
                        openedUrl = parsed.openUrl,
                        openedDomain = parsed.openedDomain
                    )
                    if (parsed.openUrl != null && parsed.openedDomain != null && openedMessageIds.add(assistantMsgId)) {
                        createNewTab(parsed.openUrl, openImmediately = true)
                        emitSnack("Opened ${parsed.openedDomain}")
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                replaceAiMessage(
                    assistantMsgId,
                    text = "That took a bit too long. Please check your connection and try again.",
                    isError = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                val requestedFallback = AiSiteLauncher.extractRequestedSiteUrl(prompt)
                if (requestedFallback != null) {
                    val domain = AiSiteLauncher.formatDisplayDomain(requestedFallback)
                    replaceAiMessage(
                        assistantMsgId,
                        text = "Opening $domain in a new tab.",
                        isError = false,
                        openedUrl = requestedFallback,
                        openedDomain = domain
                    )
                    if (openedMessageIds.add(assistantMsgId)) {
                        createNewTab(requestedFallback, openImmediately = true)
                        emitSnack("Opened $domain")
                    }
                } else {
                    replaceAiMessage(
                        assistantMsgId,
                        text = "Couldn't reach MNAI right now. Please check your connection and try again.",
                        isError = true
                    )
                }
            } finally {
                _isAiGenerating.value = false
            }
        }
    }

    private fun replaceAiMessage(
        id: String,
        text: String,
        isError: Boolean,
        openedUrl: String? = null,
        openedDomain: String? = null
    ) {
        _aiMessages.update { msgs ->
            msgs.map { m ->
                if (m.id == id) {
                    m.copy(
                        text = text,
                        isStreaming = false,
                        isError = isError,
                        openedUrl = openedUrl,
                        openedDomain = openedDomain
                    )
                } else m
            }
        }
    }

    fun clearAiChat() {
        if (!_isAiGenerating.value) {
            _aiMessages.value = emptyList()
        }
    }

    fun openAskAiFromSearch(query: String) {
        _isEditingAddress.value = false
        _activeSheet.value = BrowserSheet.ASK_AI
        if (query.isNotBlank()) {
            sendAiPrompt(query)
        }
    }
}
