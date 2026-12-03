package com.soulbrowser.app

import android.content.Context

enum class DohProvider(val label: String, val endpoint: String) {
    SYSTEM("System DNS (Default)", ""),
    CLOUDFLARE("Cloudflare 1.1.1.1", "https://mozilla.cloudflare-dns.com/dns-query"),
    QUAD9("Quad9 Security", "https://dns.quad9.net/dns-query"),
    ADGUARD("AdGuard DNS (Ad-blocking)", "https://dns.adguard-dns.com/dns-query"),
    MULLVAD("Mullvad Privacy DNS", "https://dns.mullvad.net/dns-query");

    val isEncrypted: Boolean
        get() = endpoint.isNotBlank()

    val summary: String
        get() = when (this) {
            SYSTEM -> "Uses your network or Android Private DNS resolver"
            CLOUDFLARE -> "Fast encrypted DNS with minimal logging"
            QUAD9 -> "Blocks known malicious and phishing domains"
            ADGUARD -> "Blocks ads and trackers at the DNS layer"
            MULLVAD -> "Zero-logging privacy-focused encrypted DNS"
        }

    companion object {
        fun fromName(raw: String?): DohProvider =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

object DohStore {
    private const val PREFS = "soul_doh_prefs"
    private const val KEY = "provider"

    fun load(c: Context): DohProvider =
        DohProvider.fromName(runCatching { c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) }.getOrNull())

    fun save(c: Context, p: DohProvider) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, p.name).apply()
    }
}
