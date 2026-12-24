package com.example.data

import android.graphics.Color as AndroidColor
import android.net.Uri
import android.webkit.URLUtil
import com.example.R
import java.util.Locale

object UrlUtils {

    val defaultShortcuts: List<ShortcutTile> = listOf(
        ShortcutTile(
            id = "mnai",
            title = "MNAI",
            url = "https://huggingface.co/MNAII",
            domain = "huggingface.co",
            fallbackTint = 0xFF111114,
            localIconRes = R.drawable.ic_mnai_logo,
            darkIconSurface = false
        ),
        ShortcutTile(
            id = "meowqara",
            title = "Meowqara",
            url = "https://meowqara.vercel.app",
            domain = "meowqara.vercel.app",
            fallbackTint = 0xFF111116,
            localIconRes = R.drawable.ic_meowqara_logo,
            darkIconSurface = true
        ),
        ShortcutTile("youtube", "YouTube", "https://m.youtube.com", "youtube.com", 0xFFFFE5E5),
        ShortcutTile("github", "GitHub", "https://github.com", "github.com", 0xFFE6EDF3),
        ShortcutTile("wikipedia", "Wikipedia", "https://en.m.wikipedia.org", "wikipedia.org", 0xFFEAECEF),
        ShortcutTile("gmail", "Gmail", "https://mail.google.com", "mail.google.com", 0xFFFFE8E6),
        ShortcutTile("x", "X", "https://x.com", "x.com", 0xFFE4E4E8),
        ShortcutTile("reddit", "Reddit", "https://www.reddit.com", "reddit.com", 0xFFFFE8DF)
    )

    private val SOCIAL_DOMAINS = listOf(
        "youtube.com",
        "youtu.be",
        "instagram.com",
        "tiktok.com",
        "twitter.com",
        "x.com",
        "reddit.com",
        "facebook.com",
        "fb.com",
        "threads.net",
        "snapchat.com",
        "pinterest.com",
        "linkedin.com",
        "twitch.tv",
        "discord.com",
        "web.telegram.org",
        "t.me",
        "web.whatsapp.com",
        "bsky.app"
    )

    private val DOMAIN_REGEX = Regex("^[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+(:\\d+)?(/.*)?$")
    private val RGB_REGEX = Regex("rgba?\\(\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})(?:\\s*,\\s*([0-9.]+))?\\s*\\)")

    fun resolveInput(raw: String, searchEngine: SearchEngineOption): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return NEW_TAB_URL
        if (trimmed == NEW_TAB_URL) return NEW_TAB_URL

        if (URLUtil.isNetworkUrl(trimmed)) {
            return trimmed
        }
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        val looksLikeDomain = !trimmed.contains(" ") && (
            DOMAIN_REGEX.matches(trimmed) ||
                trimmed.startsWith("localhost", ignoreCase = true)
            )
        return if (looksLikeDomain) {
            "https://$trimmed"
        } else {
            searchEngine.buildSearchUrl(trimmed)
        }
    }

    fun extractDomain(url: String): String {
        if (url.isBlank() || url == NEW_TAB_URL) return "New Tab"
        return try {
            val host = Uri.parse(url).host.orEmpty()
            host.removePrefix("www.").removePrefix("m.").ifBlank { url }
        } catch (_: Exception) {
            url
        }
    }

    fun isSocialMediaUrl(url: String): Boolean {
        val host = extractDomain(url).lowercase(Locale.US)
        if (host.isBlank() || host == "new tab") return false
        return SOCIAL_DOMAINS.any { domain ->
            host == domain || host.endsWith(".$domain")
        }
    }

    fun faviconUrlFor(urlOrDomain: String): String {
        val domain = if (urlOrDomain.contains("://")) extractDomain(urlOrDomain) else urlOrDomain
        if (domain.isBlank() || domain == "New Tab") return ""
        return "https://www.google.com/s2/favicons?sz=128&domain=${Uri.encode(domain)}"
    }

    fun isSecureUrl(url: String): Boolean = url.startsWith("https://", ignoreCase = true)

    fun parseWebColor(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().trim('"', '\'')
        if (cleaned.isEmpty() || cleaned.equals("null", true) || cleaned.equals("transparent", true)) {
            return null
        }

        val rgbMatch = RGB_REGEX.matchEntire(cleaned)
        if (rgbMatch != null) {
            val r = rgbMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 255) ?: return null
            val g = rgbMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 255) ?: return null
            val b = rgbMatch.groupValues[3].toIntOrNull()?.coerceIn(0, 255) ?: return null
            val a = rgbMatch.groupValues.getOrNull(4)?.toFloatOrNull() ?: 1f
            if (a < 0.85f) return null
            return AndroidColor.rgb(r, g, b)
        }

        return try {
            val hex = if (cleaned.startsWith("#")) {
                when (cleaned.length) {
                    4 -> "#${cleaned[1]}${cleaned[1]}${cleaned[2]}${cleaned[2]}${cleaned[3]}${cleaned[3]}"
                    5 -> "#${cleaned[4]}${cleaned[4]}${cleaned[1]}${cleaned[1]}${cleaned[2]}${cleaned[2]}${cleaned[3]}${cleaned[3]}"
                    9 -> "#${cleaned.substring(7, 9)}${cleaned.substring(1, 7)}"
                    else -> cleaned
                }
            } else cleaned
            val color = AndroidColor.parseColor(hex)
            if (AndroidColor.alpha(color) < 216) null else color
        } catch (_: Exception) {
            null
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "Unknown size"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}
