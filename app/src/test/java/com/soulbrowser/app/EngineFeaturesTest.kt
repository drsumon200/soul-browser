package com.soulbrowser.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineFeaturesTest {

    @Test
    fun omniboxCalculatorEvaluatesExpressionsCorrectly() {
        assertEquals("4", OmniboxCalculator.evaluate("2 + 2"))
        assertEquals("120", OmniboxCalculator.evaluate("15 * 8"))
        assertEquals("25", OmniboxCalculator.evaluate("100 / 4"))
        assertEquals("35", OmniboxCalculator.evaluate("50 - 15"))
        assertEquals("20", OmniboxCalculator.evaluate("200 % 10"))
        assertNull(OmniboxCalculator.evaluate("10 / 0"))
        assertNull(OmniboxCalculator.evaluate("not a math expression"))
        assertNull(OmniboxCalculator.evaluate(""))
    }

    @Test
    fun bangRegistryResolvesBuiltInEngines() {
        assertEquals(
            "https://www.google.com/search?q=kotlin+compose",
            BangRegistry.resolve("!g kotlin compose")
        )
        assertEquals(
            "https://m.youtube.com/results?search_query=lofi+beats",
            BangRegistry.resolve("!yt lofi beats")
        )
        assertEquals(
            "https://github.com/search?q=soul-browser",
            BangRegistry.resolve("!gh soul-browser")
        )
        assertEquals(
            "https://en.wikipedia.org/w/index.php?search=Quantum+computing",
            BangRegistry.resolve("!w Quantum computing")
        )
        assertNull(BangRegistry.resolve("plain search query"))
        assertNull(BangRegistry.resolve("!g"))
    }

    @Test
    fun phishingGuardDetectsThreats() {
        val credThreat = PhishingUrlGuard.inspect("https://admin:secret@bank.com/login")
        assertTrue(credThreat.isSuspicious)

        val punyThreat = PhishingUrlGuard.inspect("https://xn--pple-43d.com")
        assertTrue(punyThreat.isSuspicious)

        val safeReport = PhishingUrlGuard.inspect("https://github.com/drsumon200/soul-browser")
        assertFalse(safeReport.isSuspicious)
    }

    @Test
    fun bookmarkHtmlPortImportsAndExportsCorrectly() {
        val original = listOf(
            BrowserBookmark(url = "https://github.com", title = "GitHub"),
            BrowserBookmark(url = "https://mozilla.org", title = "Mozilla")
        )
        val exportedHtml = BookmarkHtmlPort.exportNetscapeHtml(original)
        assertTrue(exportedHtml.contains("<!DOCTYPE NETSCAPE-Bookmark-file-1>"))
        assertTrue(exportedHtml.contains("https://github.com"))

        val imported = BookmarkHtmlPort.importNetscapeHtml(exportedHtml)
        assertEquals(2, imported.size)
        assertEquals("https://github.com", imported[0].url)
        assertEquals("GitHub", imported[0].title)
    }

    @Test
    fun adblockEngineBlocksKnownTrackersAndAllowsLegitSites() {
        assertTrue(AdblockFilterEngine.isBlocked("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js"))
        assertTrue(AdblockFilterEngine.isBlocked("https://google-analytics.com/analytics.js"))
        assertFalse(AdblockFilterEngine.isBlocked("https://wikipedia.org/wiki/Kotlin"))
    }

    @Test
    fun adblockEngineManagesCustomRulesAllowlistAndHostsImport() {
        AdblockFilterEngine.clearCustomRules()
        AdblockFilterEngine.setSiteAllowlisted("trusted.example", false)
        try {
            val baseRuleCount = AdblockFilterEngine.ruleCount()

            AdblockFilterEngine.addCustomRule("ads.customtest.org")
            AdblockFilterEngine.addCustomRule("||beacon.customtest.net^")
            AdblockFilterEngine.addCustomRule("https://pixel.customtest.io/collect.js")
            // Invalid or local rules should be ignored
            AdblockFilterEngine.addCustomRule("localhost")
            AdblockFilterEngine.addCustomRule("127.0.0.1")
            AdblockFilterEngine.addCustomRule("0.0.0.0")
            AdblockFilterEngine.addCustomRule("notadomain")
            AdblockFilterEngine.addCustomRule("")

            assertEquals(
                listOf("ads.customtest.org", "beacon.customtest.net", "pixel.customtest.io"),
                AdblockFilterEngine.getCustomRules()
            )
            assertEquals(baseRuleCount + 3, AdblockFilterEngine.ruleCount())
            assertTrue(AdblockFilterEngine.isBlocked("https://sub.ads.customtest.org/banner.js"))
            assertTrue(AdblockFilterEngine.isBlocked("https://beacon.customtest.net/ping"))
            assertTrue(AdblockFilterEngine.isBlocked("https://pixel.customtest.io/collect.js"))

            // Allowlisting a site disables blocking for that host and its subdomains
            AdblockFilterEngine.setSiteAllowlisted("www.trusted.example", true)
            assertTrue(AdblockFilterEngine.isSiteAllowlisted("trusted.example"))
            assertFalse(AdblockFilterEngine.isBlocked("https://ads.customtest.org/ad.js", "sub.trusted.example"))

            AdblockFilterEngine.setSiteAllowlisted("trusted.example", false)
            assertFalse(AdblockFilterEngine.isSiteAllowlisted("trusted.example"))
            assertTrue(AdblockFilterEngine.isBlocked("https://ads.customtest.org/ad.js", "sub.trusted.example"))

            // Removing a custom rule unblocks it, while built-in rules stay intact
            AdblockFilterEngine.removeCustomRule("ads.customtest.org")
            assertFalse(AdblockFilterEngine.isBlocked("https://sub.ads.customtest.org/banner.js"))
            AdblockFilterEngine.removeCustomRule("doubleclick.net")
            assertTrue(AdblockFilterEngine.isBlocked("https://doubleclick.net/ad.js"))

            val hostsPayload = """
                # Hosts header comment
                ! Adblock header comment
                127.0.0.1 localhost
                0.0.0.0 0.0.0.0
                0.0.0.0 host1.customimport.test
                127.0.0.1 host2.customimport.test # inline comment
                host3.customimport.test
                0.0.0.0 host1.customimport.test
                0.0.0.0 doubleclick.net
            """.trimIndent()
            val added = AdblockFilterEngine.importHostsList(hostsPayload)
            assertEquals(3, added)
            assertTrue(AdblockFilterEngine.isBlocked("https://host1.customimport.test/a.js"))
            assertTrue(AdblockFilterEngine.isBlocked("https://host2.customimport.test/b.js"))
            assertTrue(AdblockFilterEngine.isBlocked("https://host3.customimport.test/c.js"))
        } finally {
            AdblockFilterEngine.clearCustomRules()
            AdblockFilterEngine.setSiteAllowlisted("trusted.example", false)
        }
    }

    @Test
    fun referrerSanitizerAppliesOriginAndDowngradeRules() {
        assertNull(ReferrerSanitizer.computeSafeReferrer(null, "https://example.com"))
        assertNull(ReferrerSanitizer.computeSafeReferrer("   ", "https://example.com"))
        assertNull(
            ReferrerSanitizer.computeSafeReferrer(
                "https://secure.example.com/secret?token=123",
                "http://insecure.example.org/landing"
            )
        )
        assertEquals(
            "https://example.com/articles/123?page=2",
            ReferrerSanitizer.computeSafeReferrer(
                "https://example.com/articles/123?page=2",
                "https://example.com/comments"
            )
        )
        assertEquals(
            "https://news.example.com/",
            ReferrerSanitizer.computeSafeReferrer(
                "https://news.example.com/private/path?auth=xyz",
                "https://other.example.org/home"
            )
        )
        assertEquals(
            "http://legacy.local/",
            ReferrerSanitizer.computeSafeReferrer(
                "http://legacy.local/app/view",
                "https://external.example.com/"
            )
        )
    }

    @Test
    fun tabAutoArchiverArchivesOnlyStaleUnpinnedInactiveTabs() {
        val now = System.currentTimeMillis()
        val staleTime = now - (30L * 3_600_000L)
        val freshTime = now - (2L * 3_600_000L)

        val activeStale = SoulTab(
            id = "t1", title = "Active", url = "https://a.com",
            session = null, workspaceId = "w1", containerId = "c1",
            isPinned = false, lastAccessedAt = staleTime
        )
        val pinnedStale = SoulTab(
            id = "t2", title = "Pinned", url = "https://b.com",
            session = null, workspaceId = "w1", containerId = "c1",
            isPinned = true, lastAccessedAt = staleTime
        )
        val recentNormal = SoulTab(
            id = "t3", title = "Recent", url = "https://c.com",
            session = null, workspaceId = "w1", containerId = "c1",
            isPinned = false, lastAccessedAt = freshTime
        )
        val staleNormal = SoulTab(
            id = "t4", title = "Stale", url = "https://d.com",
            session = null, workspaceId = "w1", containerId = "c1",
            isPinned = false, lastAccessedAt = staleTime
        )

        val (kept, archived) = TabAutoArchiver.archiveStaleTabs(
            tabs = listOf(activeStale, pinnedStale, recentNormal, staleNormal),
            activeTabId = "t1",
            maxIdleHours = 24
        )
        assertEquals(listOf("t1", "t2", "t3"), kept.map { it.id })
        assertEquals(listOf("t4"), archived.map { it.id })
        assertTrue(archived.first().isHibernated)
        assertNull(archived.first().session)
    }

    @Test
    fun appLockPinStoreValidatesHashesAndVerifiesInPureKotlin() {
        assertTrue(AppLockPinStore.isValidPinFormat("1234"))
        assertTrue(AppLockPinStore.isValidPinFormat("12345678"))
        assertFalse(AppLockPinStore.isValidPinFormat("123"))
        assertFalse(AppLockPinStore.isValidPinFormat("123456789"))
        assertFalse(AppLockPinStore.isValidPinFormat("12ab"))

        val savedHash = AppLockPinStore.hashPin("2580")
        assertEquals(64, savedHash.length)
        assertTrue(AppLockPinStore.verifyPinHash(savedHash, "2580"))
        assertFalse(AppLockPinStore.verifyPinHash(savedHash, "0000"))
        assertFalse(AppLockPinStore.verifyPinHash(null, "2580"))
    }

    @Test
    fun splitViewReducerManagesSplitStateCleanly() {
        val opened = SplitViewReducer.openSplit("tab-2")
        assertTrue(opened.isEnabled)
        assertEquals("tab-2", opened.secondaryTabId)

        val adjusted = SplitViewReducer.adjustRatio(opened, 0.5f)
        assertEquals(0.75f, adjusted.splitRatio)

        val (newPrimary, swapped) = SplitViewReducer.swapPanes("tab-1", opened)
        assertEquals("tab-2", newPrimary)
        assertEquals("tab-1", swapped.secondaryTabId)

        val closed = SplitViewReducer.closeSplit()
        assertFalse(closed.isEnabled)
        assertNull(closed.secondaryTabId)
    }
}
