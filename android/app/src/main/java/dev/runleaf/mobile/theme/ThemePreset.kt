package dev.runleaf.mobile.theme

import kotlinx.serialization.Serializable

@Serializable
data class ThemePreset(
    val id: String,
    val name: String,
    val blurb: String = "",
)
