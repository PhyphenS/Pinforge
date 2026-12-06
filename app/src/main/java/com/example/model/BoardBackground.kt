package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.ArcaneViolet
import com.example.ui.theme.MoltenCoral
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.TextSecondary

enum class BoardBackground(
    val displayName: String,
    val subtitle: String,
    @DrawableRes val previewRes: Int?,
    val accent: Color,
) {
    AUTO(
        displayName = "AUTO BIOME",
        subtitle = "Matches Floor",
        previewRes = R.drawable.img_bg_light_cycles_1796516417552,
        accent = AntiqueBrass,
    ),
    LIGHT_CYCLES(
        displayName = "LIGHT CYCLES",
        subtitle = "Neon Horizon",
        previewRes = R.drawable.img_bg_light_cycles_1796516417552,
        accent = PlasmaCyan,
    ),
    CRYO_PLANET(
        displayName = "CRYO PLANET",
        subtitle = "Aurora World",
        previewRes = R.drawable.img_bg_cryo_planet_1796516419046,
        accent = AcidEmerald,
    ),
    STARSHIP_FLEET(
        displayName = "STARSHIPS",
        subtitle = "Solar Armada",
        previewRes = R.drawable.img_bg_starship_fleet_1796516418610,
        accent = MoltenCoral,
    ),
    QUANTUM_NEBULA(
        displayName = "SINGULARITY",
        subtitle = "Void Rings",
        previewRes = R.drawable.img_bg_quantum_nebula_1796516419543,
        accent = ArcaneViolet,
    ),
    OBSIDIAN_GRID(
        displayName = "CLEAN GRID",
        subtitle = "Minimal Dark",
        previewRes = null,
        accent = TextSecondary,
    );

    @DrawableRes
    fun resolveDrawableForBiome(biome: BiomeTheme): Int? = when (this) {
        AUTO -> when (biome) {
            BiomeTheme.NEON_FORGE -> R.drawable.img_bg_light_cycles_1796516417552
            BiomeTheme.CRYO_VAULT -> R.drawable.img_bg_cryo_planet_1796516419046
            BiomeTheme.MAGMA_CORE -> R.drawable.img_bg_starship_fleet_1796516418610
            BiomeTheme.VOID_SPIRE -> R.drawable.img_bg_quantum_nebula_1796516419543
        }

        LIGHT_CYCLES -> R.drawable.img_bg_light_cycles_1796516417552
        CRYO_PLANET -> R.drawable.img_bg_cryo_planet_1796516419046
        STARSHIP_FLEET -> R.drawable.img_bg_starship_fleet_1796516418610
        QUANTUM_NEBULA -> R.drawable.img_bg_quantum_nebula_1796516419543
        OBSIDIAN_GRID -> null
    }

    companion object {
        fun fromStoredName(name: String?): BoardBackground = when (name) {
            "CYBER_FORGE" -> LIGHT_CYCLES
            "CRYO_VAULT" -> CRYO_PLANET
            "ARCADE_PRIME" -> STARSHIP_FLEET
            "VOID_REACTOR" -> QUANTUM_NEBULA
            else -> entries.firstOrNull { it.name == name } ?: AUTO
        }
    }
}
