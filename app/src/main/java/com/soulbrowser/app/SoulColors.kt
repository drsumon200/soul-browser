package com.soulbrowser.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

object SoulColors {
    // Live Compose-observable theme mode so switching themes recomposes all UI immediately
    var isDark by mutableStateOf(false)

    // Dark Cosmic Purple Palette
    val DarkInk = Color(0xFF140D26)
    val DarkPanel = Color(0xFF1F1538)
    val DarkPanel2 = Color(0xFF2C1E4D)
    val DarkBorder = Color(0xFF3B2A66)
    val DarkText = Color(0xFFF1F5F9)
    val DarkTextSub = Color(0xFFCBD5E1)
    val DarkMuted = Color(0xFF94A3B8)
    val DarkNavBarBg = Color(0xE61F1538)

    // Light Zen Palette
    val LightInk = Color(0xFFF8FAFC)
    val LightPanel = Color(0xFFFFFFFF)
    val LightPanel2 = Color(0xFFF1F5F9)
    val LightBorder = Color(0xFFE2E8F0)
    val LightText = Color(0xFF0F172A)
    val LightTextSub = Color(0xFF475569)
    val LightMuted = Color(0xFF64748B)
    val LightNavBarBg = Color(0xF0FFFFFF)

    // Dynamic Getters responding to active theme
    val Ink: Color get() = if (isDark) DarkInk else LightInk
    val Panel: Color get() = if (isDark) DarkPanel else LightPanel
    val Panel2: Color get() = if (isDark) DarkPanel2 else LightPanel2
    val Panel3: Color get() = if (isDark) DarkBorder else LightBorder
    val Border: Color get() = if (isDark) DarkBorder else LightBorder
    val Text: Color get() = if (isDark) DarkText else LightText
    val TextSub: Color get() = if (isDark) DarkTextSub else LightTextSub
    val Muted: Color get() = if (isDark) DarkMuted else LightMuted
    val NavBarBg: Color get() = if (isDark) DarkNavBarBg else LightNavBarBg

    // Adaptive Signature Accents for crisp contrast in both themes
    val Lavender: Color get() = if (isDark) Color(0xFFA855F7) else Color(0xFF6D28D9)
    val LavenderLight: Color get() = if (isDark) Color(0xFF2C1E4D) else Color(0xFFEDE9FE)
    val NeonPurple: Color get() = if (isDark) Color(0xFFC084FC) else Color(0xFF7C3AED)
    val Mint: Color get() = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    val Rose: Color get() = if (isDark) Color(0xFFF43F5E) else Color(0xFFE11D48)
    val Amber: Color get() = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
}
