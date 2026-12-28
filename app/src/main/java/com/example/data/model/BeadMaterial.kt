package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class BeadMaterial(
    val storageKey: String,
    val displayName: String,
    val description: String,
    val baseColor: Color,
    val highlightColor: Color,
    val shadowColor: Color,
    val activeGlow: Color,
    val threadColor: Color,
    val meruColor: Color,
    val tasselColor: Color,
) {
    RUDRAKSHA(
        storageKey = "rudraksha",
        displayName = "Rudraksha",
        description = "Sacred Shiva seed",
        baseColor = Color(0xFF6E4126),
        highlightColor = Color(0xFFA9744F),
        shadowColor = Color(0xFF3E2212),
        activeGlow = Color(0xFFE06D1F),
        threadColor = Color(0xFFB54A28),
        meruColor = Color(0xFF8C5328),
        tasselColor = Color(0xFFA62639),
    ),
    SANDALWOOD(
        storageKey = "sandalwood",
        displayName = "Sandalwood",
        description = "Warm Chandan wood",
        baseColor = Color(0xFFC49A6C),
        highlightColor = Color(0xFFEBCEA8),
        shadowColor = Color(0xFF8B623C),
        activeGlow = Color(0xFFD4882A),
        threadColor = Color(0xFFC85A17),
        meruColor = Color(0xFFB07D4B),
        tasselColor = Color(0xFFC85A17),
    ),
    TULSI(
        storageKey = "tulsi",
        displayName = "Tulsi",
        description = "Devotional holy basil",
        baseColor = Color(0xFFA38866),
        highlightColor = Color(0xFFD9C3A3),
        shadowColor = Color(0xFF6B543B),
        activeGlow = Color(0xFFC87D28),
        threadColor = Color(0xFFB8862B),
        meruColor = Color(0xFF8F724F),
        tasselColor = Color(0xFFB8862B),
    ),
    SPHATIK(
        storageKey = "sphatik",
        displayName = "Sphatik",
        description = "Cooling quartz crystal",
        baseColor = Color(0xFFC9D6DB),
        highlightColor = Color(0xFFF6FBFC),
        shadowColor = Color(0xFF8A9DA6),
        activeGlow = Color(0xFFC85A17),
        threadColor = Color(0xFFC59B43),
        meruColor = Color(0xFFDFEBEE),
        tasselColor = Color(0xFFA62639),
    );

    companion object {
        fun fromKey(key: String?): BeadMaterial =
            entries.firstOrNull { it.storageKey == key } ?: RUDRAKSHA
    }
}

enum class MantraCategory(val label: String) {
    ALL("All"),
    SHIVA("Shiva"),
    VISHNU("Vishnu"),
    DEVI("Devi"),
    GANESHA("Ganesha"),
    HANUMAN("Hanuman"),
    PEACE("Peace"),
    CUSTOM("Custom");

    companion object {
        val selectableForEditor = listOf(SHIVA, VISHNU, DEVI, GANESHA, HANUMAN, PEACE)
    }
}
