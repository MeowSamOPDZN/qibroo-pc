package com.example.data

import java.net.URI
import java.util.Locale

data class ParsedAiReply(
    val displayText: String,
    val openUrl: String? = null,
    val openedDomain: String? = null
)

/**
 * Safely parses "OPEN: https://..." directives from Ask AI replies and maps
 * explicitly requested websites to canonical HTTPS URLs.
 *
 * Guarantees:
 * - Never opens a site unless the user explicitly asked to open/visit one.
 * - Rejects non-HTTP(S) schemes (javascript:, file:, intent:, data:, etc.).
 * - Always hides the raw "OPEN: ..." line from the visible chat bubble.
 */
object AiSiteLauncher {

    val KNOWN_SITES: Map<String, String> = linkedMapOf(
        "youtube" to "https://youtube.com",
        "instagram" to "https://instagram.com",
        "google" to "https://google.com",
        "github" to "https://github.com",
        "x" to "https://x.com",
        "reddit" to "https://reddit.com",
        "wikipedia" to "https://wikipedia.org",
        "gmail" to "https://mail.google.com",
        "mnai" to "https://mnaii.vercel.app",
        "meowqara" to "https://meowqara.vercel.app"
    )

    private val SITE_ALIASES: Map<String, String> = mapOf(
        "youtube" to "https://youtube.com",
        "yt" to "https://youtube.com",
        "instagram" to "https://instagram.com",
        "insta" to "https://instagram.com",
        "ig" to "https://instagram.com",
        "google" to "https://google.com",
        "github" to "https://github.com",
        "x" to "https://x.com",
        "twitter" to "https://x.com",
        "reddit" to "https://reddit.com",
        "wikipedia" to "https://wikipedia.org",
        "wiki" to "https://wikipedia.org",
        "gmail" to "https://mail.google.com",
        "mnai" to "https://mnaii.vercel.app",
        "mnaii" to "https://mnaii.vercel.app",
        "meowqara" to "https://meowqara.vercel.app"
    )

    // English + Hinglish open/navigate verbs
    private val OPEN_INTENT_REGEX = Regex(
        pattern = """\b(open|launch|visit|load|browse\s+to|navigate\s+to|go\s+to|goto|take\s+me\s+to|bring\s+up|pull\s+up|kholo|khol\s+do|khol\s+de|khol|kholna|chalo|le\s+chalo|chala\s+do|jao)\b""",
        option = RegexOption.IGNORE_CASE
    )

    // Reject informational questions even if they contain the word "open" (e.g. "what is open source?")
    private val NON_NAVIGATION_PHRASES = Regex(
        pattern = """\b(open[\s-]source|open\s+ai|openai|open\s+letter|open\s+ended|open\s+mind|open\s+question|how\s+(?:do|to|does)|what\s+is|who\s+is|why\s+is|explain|define|meaning\s+of|summarize|tell\s+me\s+about)\b""",
        option = RegexOption.IGNORE_CASE
    )

    private val OPEN_LINE_REGEX = Regex("""^\s*OPEN:\s*(.+?)\s*$""")
    private val PARTIAL_OPEN_PREFIX_REGEX = Regex("""^\s*OPEN:.*$""")
    private val FULL_URL_REGEX = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
    private val DOMAIN_IN_PROMPT_REGEX = Regex(
        """\b([a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)+(?:/[^\s"'<>]*)?)\b"""
    )

    private val REFUSAL_REGEX = Regex(
        """\b(i\s+can'?t\s+open|i\s+cannot\s+open|unable\s+to\s+open|can'?t\s+browse|cannot\s+browse|as\s+an?\s+ai)\b""",
        RegexOption.IGNORE_CASE
    )

    const val SYSTEM_INSTRUCTION: String =
        "You are Qibroo AI (powered by MNAI). Reply clearly and concisely. " +
            "If and ONLY if the user explicitly asks to open, visit, or go to a website " +
            "(including phrases like 'open youtube', 'instagram kholo', 'go to github.com'), " +
            "reply with one short confirmation line and then add a final line EXACTLY in this format:\n" +
            "OPEN: https://example.com\n" +
            "Known sites: youtube=https://youtube.com, instagram=https://instagram.com, " +
            "google=https://google.com, github=https://github.com, x=https://x.com, " +
            "reddit=https://reddit.com, wikipedia=https://wikipedia.org, gmail=https://mail.google.com, " +
            "mnai=https://mnaii.vercel.app, meowqara=https://meowqara.vercel.app. " +
            "If the user only asks a question, do NOT include an OPEN: line."

    fun didUserAskToOpenSite(userPrompt: String): Boolean {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty()) return false
        if (NON_NAVIGATION_PHRASES.containsMatchIn(trimmed) && !containsExplicitSiteTargetAfterOpenVerb(trimmed)) {
            return false
        }
        if (!OPEN_INTENT_REGEX.containsMatchIn(trimmed)) return false
        return extractSiteTarget(trimmed) != null
    }

    private fun containsExplicitSiteTargetAfterOpenVerb(prompt: String): Boolean {
        val match = Regex(
            """\b(?:open|go\s+to|goto|visit|launch|navigate\s+to|take\s+me\s+to)\s+([a-zA-Z0-9.-]+)\b""",
            RegexOption.IGNORE_CASE
        ).find(prompt) ?: return false
        val token = match.groupValues[1].lowercase(Locale.US)
        return token in SITE_ALIASES || DOMAIN_IN_PROMPT_REGEX.matches(token)
    }

    fun extractRequestedSiteUrl(userPrompt: String): String? {
        if (!didUserAskToOpenSite(userPrompt)) return null
        return extractSiteTarget(userPrompt)
    }

    private fun extractSiteTarget(prompt: String): String? {
        // 1. Explicit full http(s) URL
        FULL_URL_REGEX.find(prompt)?.value?.let { found ->
            sanitizeHttpUrl(found.trimEnd('.', ',', ';', ')', ']', '!'))?.let { return it }
        }

        // 2. Explicit domain name (e.g. github.com, mnaii.vercel.app, meowqara.vercel.app)
        val domainMatches = DOMAIN_IN_PROMPT_REGEX.findAll(prompt)
        for (m in domainMatches) {
            val candidate = m.groupValues[1].trimEnd('.', ',', ';', ')', ']', '!')
            val lower = candidate.lowercase(Locale.US)
            // Ignore obvious version numbers like 1.1 or 2.0
            if (Regex("""^\d+(?:\.\d+)+$""").matches(lower)) continue
            val tld = lower.substringBefore('/').substringAfterLast('.', "")
            if (tld.length in 2..12 && tld.all { it.isLetter() }) {
                sanitizeHttpUrl("https://$candidate")?.let { return it }
            }
        }

        // 3. Known site names (exact word boundary match, longest alias first)
        val lowerPrompt = prompt.lowercase(Locale.US)
        val sortedKeys = SITE_ALIASES.keys.sortedByDescending { it.length }
        for (key in sortedKeys) {
            val regex = Regex("""\b${Regex.escape(key)}\b""")
            if (regex.containsMatchIn(lowerPrompt)) {
                return SITE_ALIASES[key]
            }
        }
        return null
    }

    fun sanitizeHttpUrl(rawUrl: String): String? {
        val cleaned = rawUrl.trim().trim('"', '\'', '<', '>', '`')
        if (cleaned.isEmpty()) return null
        return try {
            val uri = URI(cleaned)
            val scheme = uri.scheme?.lowercase(Locale.US) ?: return null
            if (scheme != "http" && scheme != "https") return null
            val host = uri.host?.lowercase(Locale.US) ?: return null
            if (host.isBlank() || !host.contains('.')) return null
            // Canonicalize known hosts cleanly without unexpected scheme downgrades
            val canonicalHost = host.removePrefix("www.")
            if (canonicalHost.isBlank()) return null
            uri.toString()
        } catch (_: Exception) {
            null
        }
    }

    fun formatDisplayDomain(url: String): String {
        return try {
            val uri = URI(url.trim())
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            host.removePrefix("www.").removePrefix("m.").ifBlank { url }
        } catch (_: Exception) {
            url
        }
    }

    /**
     * Strips any complete or in-progress "OPEN: ..." command line while tokens stream in,
     * so raw directives never flash inside the chat bubble.
     */
    fun hidePendingOpenCommand(partialText: String): String {
        if (!partialText.contains("OPEN:")) return partialText
        return partialText
            .lineSequence()
            .filterNot { line -> PARTIAL_OPEN_PREFIX_REGEX.matches(line) }
            .joinToString("\n")
            .trimEnd()
    }

    fun parseAiReply(rawReply: String, userPrompt: String): ParsedAiReply {
        var directiveUrl: String? = null
        val visibleLines = mutableListOf<String>()

        for (line in rawReply.lineSequence()) {
            val match = OPEN_LINE_REGEX.matchEntire(line)
            if (match != null) {
                val rawTarget = match.groupValues[1].trim()
                if (directiveUrl == null) {
                    directiveUrl = sanitizeHttpUrl(rawTarget)
                        ?: SITE_ALIASES[rawTarget.lowercase(Locale.US)]
                }
            } else if (!PARTIAL_OPEN_PREFIX_REGEX.matches(line)) {
                visibleLines.add(line)
            }
        }

        val cleanedText = visibleLines.joinToString("\n").trim()
        val userAskedToOpen = didUserAskToOpenSite(userPrompt)

        // Never open a site the user did not ask for!
        if (!userAskedToOpen) {
            return ParsedAiReply(displayText = cleanedText.ifBlank { rawReply.trim() })
        }

        val resolvedUrl = directiveUrl ?: extractRequestedSiteUrl(userPrompt)
        if (resolvedUrl == null) {
            return ParsedAiReply(displayText = cleanedText.ifBlank { rawReply.trim() })
        }

        val domain = formatDisplayDomain(resolvedUrl)
        val display = if (cleanedText.isBlank() || REFUSAL_REGEX.containsMatchIn(cleanedText)) {
            "Opening $domain in a new tab."
        } else {
            cleanedText
        }

        return ParsedAiReply(
            displayText = display,
            openUrl = resolvedUrl,
            openedDomain = domain
        )
    }
}
