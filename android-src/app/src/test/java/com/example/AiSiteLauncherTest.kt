package com.example

import com.example.data.AiSiteLauncher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiSiteLauncherTest {

    @Test
    fun knownSitesMapToCanonicalUrls() {
        val cases = mapOf(
            "open youtube" to "https://youtube.com",
            "instagram kholo" to "https://instagram.com",
            "open google" to "https://google.com",
            "go to github" to "https://github.com",
            "open x" to "https://x.com",
            "visit reddit" to "https://reddit.com",
            "open wikipedia" to "https://wikipedia.org",
            "gmail kholo" to "https://mail.google.com",
            "open mnai" to "https://mnaii.vercel.app",
            "meowqara khol do" to "https://meowqara.vercel.app"
        )
        for ((prompt, expectedUrl) in cases) {
            assertTrue("Expected open intent for '$prompt'", AiSiteLauncher.didUserAskToOpenSite(prompt))
            assertEquals("Wrong URL for '$prompt'", expectedUrl, AiSiteLauncher.extractRequestedSiteUrl(prompt))
        }
    }

    @Test
    fun detectsAndHidesExactOpenDirective() {
        val raw = "Opening YouTube for you!\nOPEN: https://youtube.com"
        val parsed = AiSiteLauncher.parseAiReply(raw, "open youtube")
        assertEquals("Opening YouTube for you!", parsed.displayText)
        assertEquals("https://youtube.com", parsed.openUrl)
        assertEquals("youtube.com", parsed.openedDomain)
    }

    @Test
    fun hidesPendingOpenLineDuringStreaming() {
        val partial = "Sure thing!\nOPEN: https://instagr"
        assertEquals("Sure thing!", AiSiteLauncher.hidePendingOpenCommand(partial))
    }

    @Test
    fun explicitDomainWorksForGoToPrompt() {
        val parsed = AiSiteLauncher.parseAiReply("Taking you there.\nOPEN: https://github.com", "go to github.com")
        assertEquals("Taking you there.", parsed.displayText)
        assertEquals("https://github.com", parsed.openUrl)
        assertEquals("github.com", parsed.openedDomain)
    }

    @Test
    fun normalQuestionsNeverOpenSitesEvenIfDirectiveAppears() {
        val prompts = listOf(
            "What is YouTube Premium?",
            "How does GitHub work?",
            "Explain open source software",
            "Who founded Instagram?",
            "Write a short poem about reddit"
        )
        for (prompt in prompts) {
            assertFalse("Should not trigger open for '$prompt'", AiSiteLauncher.didUserAskToOpenSite(prompt))
            val parsed = AiSiteLauncher.parseAiReply("Here is the answer.\nOPEN: https://youtube.com", prompt)
            assertEquals("Here is the answer.", parsed.displayText)
            assertNull("Must never open URL for '$prompt'", parsed.openUrl)
            assertNull("Must never set openedDomain for '$prompt'", parsed.openedDomain)
        }
    }

    @Test
    fun rejectsUnsafeSchemes() {
        assertNull(AiSiteLauncher.sanitizeHttpUrl("javascript:alert(1)"))
        assertNull(AiSiteLauncher.sanitizeHttpUrl("file:///etc/passwd"))
        assertNull(AiSiteLauncher.sanitizeHttpUrl("intent://youtube.com"))
        assertNull(AiSiteLauncher.sanitizeHttpUrl("data:text/html,hi"))
        assertEquals("https://mnaii.vercel.app", AiSiteLauncher.sanitizeHttpUrl("https://mnaii.vercel.app"))
    }

    @Test
    fun handlesProxyRefusalGracefullyForExplicitSiteOpen() {
        val refusal = "I can't open pages directly here, but you can go to [YouTube](https://www.youtube.com)"
        val parsed = AiSiteLauncher.parseAiReply(refusal, "open youtube")
        assertEquals("Opening youtube.com in a new tab.", parsed.displayText)
        assertEquals("https://youtube.com", parsed.openUrl)
        assertEquals("youtube.com", parsed.openedDomain)
    }

    @Test
    fun formatsDisplayDomainsCleanly() {
        assertEquals("youtube.com", AiSiteLauncher.formatDisplayDomain("https://www.youtube.com/watch?v=123"))
        assertEquals("mnaii.vercel.app", AiSiteLauncher.formatDisplayDomain("https://mnaii.vercel.app"))
        assertEquals("meowqara.vercel.app", AiSiteLauncher.formatDisplayDomain("https://meowqara.vercel.app"))
        assertEquals("mail.google.com", AiSiteLauncher.formatDisplayDomain("https://mail.google.com"))
    }
}
