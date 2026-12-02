package com.soulbrowser.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserUrlTest {
    @Test fun blankInputStaysBlank() = assertEquals("", normalizeAddress("   "))

    @Test fun plainWordsUseSelectedSearchEngine() {
        assertEquals("https://duckduckgo.com/?q=sylhet+weather", normalizeAddress("sylhet weather"))
        assertEquals(
            "https://www.google.com/search?q=sylhet+weather",
            normalizeAddress("sylhet weather", SearchEngine.GOOGLE)
        )
    }

    @Test fun bareDomainsAndPathsGetHttps() {
        assertEquals("https://example.com", normalizeAddress("example.com"))
        assertEquals("https://example.com/path", normalizeAddress("example.com/path"))
        assertEquals("https://example.com?x=1", normalizeAddress("example.com?x=1"))
    }

    @Test fun explicitSchemesArePreserved() {
        assertEquals("http://example.com", normalizeAddress("http://example.com"))
        assertEquals("https://example.com", normalizeAddress("https://example.com"))
        assertEquals("about:blank", normalizeAddress("about:blank"))
    }

    @Test fun localhostAndIpv4AreHandled() {
        assertEquals("https://duckduckgo.com/?q=localhost", normalizeAddress("localhost"))
        assertEquals("http://localhost:3000", normalizeAddress("localhost:3000"))
        assertEquals("http://192.168.1.1", normalizeAddress("192.168.1.1"))
        assertEquals("http://192.168.1.1:8080/admin", normalizeAddress("192.168.1.1:8080/admin"))
        assertEquals("https://duckduckgo.com/?q=999.1.1.1", normalizeAddress("999.1.1.1"))
    }

    @Test fun displayHostIsCleaned() {
        assertEquals("github.com", extractDisplayHost("https://www.github.com/drsumon200/soul-browser"))
        assertEquals("", extractDisplayHost("about:blank"))
    }

    @Test fun httpSchemesAreMatchedExactly() {
        assertTrue(isHttpUrl("http://example.com"))
        assertTrue(isHttpUrl("https://example.com/path"))
        assertFalse(isHttpUrl("httpx://example.com"))
        assertFalse(isHttpUrl("mailto:test@example.com"))
        assertFalse(isHttpUrl("http:example.com"))
        assertTrue(isHttpsUrl("https://example.com"))
        assertFalse(isHttpsUrl("http://example.com"))
    }

    @Test fun externalSchemesAreDetected() {
        assertTrue(isExternalAppUri("mailto:test@example.com"))
        assertTrue(isExternalAppUri("tel:+8801700000000"))
        assertTrue(isExternalAppUri("intent://open#Intent;end"))
        assertFalse(isExternalAppUri("https://example.com"))
    }

    @Test fun httpsOnlyUpgradesExternalHttpUrlsOnlyWhenEnabled() {
        assertEquals("https://example.com/news", upgradeToHttpsIfEnabled("http://example.com/news", httpsOnly = true))
        assertEquals("http://example.com/news", upgradeToHttpsIfEnabled("http://example.com/news", httpsOnly = false))
        assertEquals("http://localhost:3000/test", upgradeToHttpsIfEnabled("http://localhost:3000/test", httpsOnly = true))
        assertEquals("http://192.168.1.10/admin", upgradeToHttpsIfEnabled("http://192.168.1.10/admin", httpsOnly = true))
        assertEquals("http://127.0.0.1:5173/dev", upgradeToHttpsIfEnabled("http://127.0.0.1:5173/dev", httpsOnly = true))
        assertEquals("https://Example.com:8080/api", upgradeToHttpsIfEnabled("HTTP://Example.com:8080/api", httpsOnly = true))
        assertEquals("about:blank", upgradeToHttpsIfEnabled("about:blank", httpsOnly = true))
    }

    @Test fun sessionNavigationGuardUpgradesAndPreventsRedirectLoops() {
        val recentUpgrades = mutableMapOf<String, Long>()
        val hostCooldowns = mutableMapOf<String, Long>()

        assertNull(
            SessionNavigationGuard.resolveHttpsUpgrade(
                requestUri = "http://example.com/news",
                httpsOnlyMode = false,
                recentUpgrades = recentUpgrades,
                hostCooldowns = hostCooldowns,
                nowMs = 10_000L
            )
        )
        assertNull(
            SessionNavigationGuard.resolveHttpsUpgrade(
                requestUri = "http://localhost:3000/test",
                httpsOnlyMode = true,
                recentUpgrades = recentUpgrades,
                hostCooldowns = hostCooldowns,
                nowMs = 10_000L
            )
        )
        assertNull(
            SessionNavigationGuard.resolveHttpsUpgrade(
                requestUri = "http://[::1]:8080/test",
                httpsOnlyMode = true,
                recentUpgrades = recentUpgrades,
                hostCooldowns = hostCooldowns,
                nowMs = 10_000L
            )
        )

        val upgraded = SessionNavigationGuard.resolveHttpsUpgrade(
            requestUri = "http://example.com/news?a=1",
            httpsOnlyMode = true,
            recentUpgrades = recentUpgrades,
            hostCooldowns = hostCooldowns,
            nowMs = 10_000L
        )
        assertEquals("https://example.com/news?a=1", upgraded)

        // Immediate bounce to the same HTTP URL must not re-upgrade
        assertNull(
            SessionNavigationGuard.resolveHttpsUpgrade(
                requestUri = "http://example.com/news?a=1",
                httpsOnlyMode = true,
                recentUpgrades = recentUpgrades,
                pendingUpgradeUrl = upgraded,
                hostCooldowns = hostCooldowns,
                nowMs = 10_500L
            )
        )

        // Host cooldown also prevents a path-changing downgrade redirect loop
        assertNull(
            SessionNavigationGuard.resolveHttpsUpgrade(
                requestUri = "http://example.com/login",
                httpsOnlyMode = true,
                recentUpgrades = recentUpgrades,
                pendingUpgradeUrl = null,
                hostCooldowns = hostCooldowns,
                nowMs = 12_000L
            )
        )

        // After the loop window expires, upgrades work again
        val afterExpiry = 10_500L + SessionNavigationGuard.HTTPS_LOOP_WINDOW_MS + 1L
        assertEquals(
            "https://example.com/other",
            SessionNavigationGuard.resolveHttpsUpgrade(
                requestUri = "http://example.com/other",
                httpsOnlyMode = true,
                recentUpgrades = recentUpgrades,
                pendingUpgradeUrl = null,
                hostCooldowns = hostCooldowns,
                nowMs = afterExpiry
            )
        )
    }

    @Test fun sessionNavigationGuardRespectsReferrerSanitizationToggle() {
        val fromUrl = "https://mail.example.com/inbox/123?secret=1"
        val toUrl = "https://external.example.org/tracker"

        assertEquals(
            "https://mail.example.com/",
            SessionNavigationGuard.computeReferrer(fromUrl, toUrl, sanitizationEnabled = true)
        )
        assertEquals(
            fromUrl,
            SessionNavigationGuard.computeReferrer(fromUrl, toUrl, sanitizationEnabled = false)
        )
        assertNull(
            SessionNavigationGuard.computeReferrer(fromUrl, "http://plain.example.org", sanitizationEnabled = true)
        )
        assertNull(
            SessionNavigationGuard.computeReferrer(null, toUrl, sanitizationEnabled = true)
        )
    }

    @Test fun urlLikelihoodHelperHandlesCommonInputs() {
        assertTrue(isLikelyUrl("github.com"))
        assertTrue(isLikelyUrl("www.mozilla.org"))
        assertFalse(isLikelyUrl("!g kotlin"))
        assertFalse(isLikelyUrl("hello world"))
    }
}
