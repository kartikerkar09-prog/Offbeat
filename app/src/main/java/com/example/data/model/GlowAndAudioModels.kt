package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class GlowMode(val label: String, val subtitle: String) {
    RAINBOW_RGB("Flowing Rainbow RGB", "Multi-color rotating spectrum aura"),
    MATCH_COVER("Match Song Cover Art", "Adapts smoothly to the active track's artwork"),
    CUSTOM_COLOR("Custom Glow", "Choose any custom color or dual-tone gradient"),
    OFF("Off", "Clean dark-mode edges without glowing borders"),
}

@Serializable
data class GlowConfig(
    val mode: GlowMode = GlowMode.RAINBOW_RGB,
    val primaryColorArgb: Int = 0xFF1DB954.toInt(),
    val secondaryColorArgb: Int = 0xFF00F0FF.toInt(),
    val dualTone: Boolean = true,
)

@Serializable
data class AudioEffectsConfig(
    val effectsEnabled: Boolean = false,
    val selectedPresetIndex: Int = 0,
    val bandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val crossfadeSeconds: Int = 0,
)

data class AudioEffectsUiState(
    val equalizerSupported: Boolean = true,
    val effectsEnabled: Boolean = false,
    val selectedPresetIndex: Int = 0,
    val bandCenterFreqsHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val bandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val minBandLevelMb: Int = -1500,
    val maxBandLevelMb: Int = 1500,
    val bassBoostStrength: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val crossfadeSeconds: Int = 0,
    val sleepTimerLabel: String = "Off",
    val sleepTimerRemainingSec: Int = 0,
    val sleepTimerEndOfTrack: Boolean = false,
    val visualizerBands: List<Float> = List(24) { 0.08f },
    val visualizerPeak: Float = 0.08f,
    val hasHardwareVisualizer: Boolean = false,
)

@Serializable
data class ArtistProfileInfo(
    val name: String,
    val bio: String,
    val imageUrl: String? = null,
    val genre: String = "Independent",
    val origin: String = "Worldwide",
    val activeYears: String = "Active",
    val followersCount: Int = 0,
    val sourceLabel: String = "Offbeat Catalog",
    val isFollowed: Boolean = false,
)

data class GlowPresetSwatch(
    val name: String,
    val argb: Int,
)

object GlowColorHelpers {
    val PRESET_SWATCHES: List<GlowPresetSwatch> = listOf(
        GlowPresetSwatch("Spotify Green", 0xFF1DB954.toInt()),
        GlowPresetSwatch("Neon Cyan", 0xFF00F0FF.toInt()),
        GlowPresetSwatch("Electric Violet", 0xFF9D4EDD.toInt()),
        GlowPresetSwatch("Crimson Red", 0xFFFF2A55.toInt()),
        GlowPresetSwatch("Solar Gold", 0xFFFFB703.toInt()),
        GlowPresetSwatch("Ice White", 0xFFF8F9FA.toInt()),
    )

    fun parseHexRgb(raw: String): Int? {
        val cleaned = raw.trim().removePrefix("#")
        if (cleaned.length != 6) return null
        if (!cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        val rgb = cleaned.toIntOrNull(16) ?: return null
        return (0xFF shl 24) or (rgb and 0x00FFFFFF)
    }

    fun formatHexRgb(argb: Int): String {
        val rgb = argb and 0x00FFFFFF
        return "#%06X".format(rgb)
    }
}
