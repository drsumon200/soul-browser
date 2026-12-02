package com.soulbrowser.app

import android.content.Context
import org.json.JSONArray
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

object AdblockFilterEngine {
    private const val PREFS = "soul_adblock_engine"
    private const val KEY_CUSTOM_RULES = "custom_rules"
    private const val KEY_ALLOWED_SITES = "allowed_sites"
    private val DOMAIN_REGEX = Regex("[a-z0-9.-]+")

    private val BUILT_IN_DOMAINS = setOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adservice.google.com", "pagead2.googlesyndication.com",
        "ads.facebook.com", "an.facebook.com", "connect.facebook.net",
        "analytics.google.com", "google-analytics.com", "googletagmanager.com",
        "adnxs.com", "taboola.com", "outbrain.com", "criteo.com",
        "pubmatic.com", "rubiconproject.com", "openx.net",
        "amazon-adsystem.com", "scorecardresearch.com", "quantserve.com",
        "hotjar.com", "mixpanel.com", "segment.io", "appsflyer.com",
        "adjust.com", "branch.io", "moatads.com",
        "ads.yahoo.com", "ads.twitter.com", "ads-twitter.com",
        "analytics.tiktok.com", "adroll.com", "casalemedia.com",
        "doubleverify.com", "demdex.net", "krxd.net", "omtrdc.net",
        "adcolony.com", "applovin.com", "unityads.unity3d.com",
        "vungle.com", "chartboost.com", "ironsrc.com",
        "smartadserver.com", "yieldmo.com", "sharethrough.com",
        "mgid.com", "revcontent.com", "popads.net", "propellerads.com"
    )

    private val customRules = ConcurrentHashMap.newKeySet<String>()
    private val blocked = ConcurrentHashMap.newKeySet<String>().apply {
        addAll(BUILT_IN_DOMAINS)
    }
    private val allowed = ConcurrentHashMap.newKeySet<String>()
    private val count = AtomicInteger()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var initialized = false

    @Synchronized
    fun init(context: Context) {
        val ctx = context.applicationContext ?: context
        if (initialized && appContext === ctx) return
        appContext = ctx
        runCatching {
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.getString(KEY_CUSTOM_RULES, null)?.let { raw ->
                val array = JSONArray(raw)
                for (i in 0 until array.length()) {
                    normalizeRuleDomain(array.optString(i))?.let { d ->
                        customRules.add(d)
                        blocked.add(d)
                    }
                }
            }
            prefs.getString(KEY_ALLOWED_SITES, null)?.let { raw ->
                val array = JSONArray(raw)
                for (i in 0 until array.length()) {
                    val host = array.optString(i).trim().lowercase().trim('.').removePrefix("www.")
                    if (host.isNotBlank()) allowed.add(host)
                }
            }
        }
        initialized = true
        persistCustomRules()
        persistAllowedSites()
    }

    fun isBlocked(requestUrl: String, pageHost: String? = null): Boolean {
        val page = pageHost?.lowercase()?.trim('.')?.removePrefix("www.")
        if (!page.isNullOrBlank() && allowed.any { page == it || page.endsWith(".$it") }) {
            return false
        }
        var host = runCatching { URI(requestUrl).host?.lowercase()?.trimEnd('.') }.getOrNull() ?: return false
        while (host.isNotEmpty()) {
            if (host in blocked) {
                count.incrementAndGet()
                return true
            }
            val i = host.indexOf('.')
            if (i < 0) break
            host = host.substring(i + 1)
        }
        return false
    }

    fun addCustomRule(domain: String) {
        val d = normalizeRuleDomain(domain) ?: return
        val addedCustom = customRules.add(d)
        val addedBlocked = blocked.add(d)
        if (addedCustom || addedBlocked) persistCustomRules()
    }

    fun removeCustomRule(domain: String) {
        val d = normalizeRuleDomain(domain) ?: return
        val removed = customRules.remove(d)
        if (d !in BUILT_IN_DOMAINS) {
            blocked.remove(d)
        }
        if (removed) persistCustomRules()
    }

    fun getCustomRules(): List<String> = customRules.sorted()

    fun clearCustomRules() {
        val hadAny = customRules.isNotEmpty()
        customRules.forEach { d ->
            if (d !in BUILT_IN_DOMAINS) blocked.remove(d)
        }
        customRules.clear()
        if (hadAny) persistCustomRules()
    }

    fun setSiteAllowlisted(host: String, allowlisted: Boolean) {
        val h = host.trim().lowercase().trim('.').removePrefix("www.")
        if (h.isNotBlank()) {
            val changed = if (allowlisted) allowed.add(h) else allowed.remove(h)
            if (changed) persistAllowedSites()
        }
    }

    fun isSiteAllowlisted(host: String): Boolean =
        host.trim().lowercase().trim('.').removePrefix("www.") in allowed

    fun totalBlocked(): Int = count.get()

    fun ruleCount(): Int = blocked.size

    fun importHostsList(rawText: String): Int {
        var added = 0
        rawText.lineSequence().forEach { line ->
            val cleaned = line.substringBefore('#').substringBefore('!').trim()
            if (cleaned.isEmpty()) return@forEach
            val h = cleaned.split(Regex("""\s+""")).lastOrNull().orEmpty()
            val d = normalizeRuleDomain(h) ?: return@forEach
            if (d !in BUILT_IN_DOMAINS && blocked.add(d)) {
                customRules.add(d)
                added++
            }
        }
        if (added > 0) persistCustomRules()
        return added
    }

    internal fun normalizeRuleDomain(raw: String): String? {
        var d = raw.trim().lowercase()
        if (d.isEmpty() || d.startsWith("#") || d.startsWith("!")) return null
        if ("://" in d) {
            d = runCatching { URI(d).host?.lowercase() }.getOrNull().orEmpty()
        } else {
            d = d.removePrefix("||")
                .substringBefore('^')
                .substringBefore('/')
                .substringBefore('?')
                .substringBefore('#')
                .substringBefore(':')
        }
        d = d.trim('.')
        if (d.isEmpty() || d == "localhost" || d.startsWith("127.") ||
            d == "0.0.0.0" || d == "255.255.255.255" || d == "broadcasthost"
        ) return null
        return if (
            d.contains('.') &&
            DOMAIN_REGEX.matches(d) &&
            !d.startsWith('.') &&
            !d.endsWith('.') &&
            !d.contains("..")
        ) d else null
    }

    private fun persistCustomRules() {
        val ctx = appContext ?: return
        runCatching {
            val array = JSONArray()
            customRules.sorted().forEach { array.put(it) }
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CUSTOM_RULES, array.toString())
                .apply()
        }
    }

    private fun persistAllowedSites() {
        val ctx = appContext ?: return
        runCatching {
            val array = JSONArray()
            allowed.sorted().forEach { array.put(it) }
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ALLOWED_SITES, array.toString())
                .apply()
        }
    }
}
