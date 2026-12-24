package com.example.data

import android.net.Uri
import androidx.room.Entity
import androidx.room.PrimaryKey

const val NEW_TAB_URL = "qibroo://newtab"

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val faviconUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val faviconUrl: String = "",
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val url: String,
    val mimeType: String = "application/octet-stream",
    val contentLength: Long = -1L,
    val status: String = "Completed",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_tabs")
data class SavedTabEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val isDesktopSite: Boolean = false,
    val position: Int = 0
)

data class BrowserTab(
    val id: String,
    val title: String = "New Tab",
    val url: String = NEW_TAB_URL,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopSite: Boolean = false,
    val isSecure: Boolean = false,
    val faviconUrl: String = "",
    val topBarColor: Int? = null
) {
    val isNewTab: Boolean get() = url.isBlank() || url == NEW_TAB_URL
    val displayDomain: String get() = if (isNewTab) "New Tab" else UrlUtils.extractDomain(url)
}

data class ShortcutTile(
    val id: String,
    val title: String,
    val url: String,
    val domain: String,
    val fallbackTint: Long,
    val localIconRes: Int? = null,
    val darkIconSurface: Boolean = false
)

enum class SearchEngineOption(
    val id: String,
    val label: String,
    val searchTemplate: String
) {
    GOOGLE("google", "Google", "https://www.google.com/search?q=%s"),
    DUCKDUCKGO("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    BING("bing", "Bing", "https://www.bing.com/search?q=%s"),
    BRAVE("brave", "Brave", "https://search.brave.com/search?q=%s");

    fun buildSearchUrl(query: String): String =
        searchTemplate.replace("%s", Uri.encode(query.trim()))

    companion object {
        fun fromId(id: String): SearchEngineOption =
            entries.firstOrNull { it.id == id } ?: GOOGLE
    }
}

enum class QibrooUiStyle(
    val id: String,
    val displayName: String,
    val tagline: String
) {
    PRISM("prism", "Prism", "Optical aurora, bento Start Page & hourglass glass dock"),
    AURELIA("aurelia", "Aurelia", "Champagne ceramic, editorial serif & gilded hourglass dock"),
    HORIZON("horizon", "Horizon", "Alpine titanium glass, spatial clock & floating app orbs"),
    CLASSIC("classic", "Classic", "Clean monochrome browser & single glass pill");

    companion object {
        fun fromId(id: String?): QibrooUiStyle =
            entries.firstOrNull { it.id == id } ?: PRISM
    }
}

data class BrowserSettings(
    val glassEnabled: Boolean = true,
    val darkMode: Boolean = false,
    val searchEngineId: String = SearchEngineOption.GOOGLE.id,
    val uiStyleId: String = QibrooUiStyle.PRISM.id
) {
    val searchEngine: SearchEngineOption get() = SearchEngineOption.fromId(searchEngineId)
    val uiStyle: QibrooUiStyle get() = QibrooUiStyle.fromId(uiStyleId)
}

enum class BrowserSheet {
    NONE, MENU, BOOKMARKS, HISTORY, DOWNLOADS, SETTINGS, ASK_AI
}

data class AiMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val openedUrl: String? = null,
    val openedDomain: String? = null
)
