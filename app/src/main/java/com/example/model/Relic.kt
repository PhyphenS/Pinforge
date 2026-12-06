package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.ArcaneViolet
import com.example.ui.theme.MoltenCoral
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.RarityCommon
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.RarityRare

enum class RelicRarity(val label: String, val accent: Color, val weight: Int) {
    COMMON("COMMON", RarityCommon, 45),
    RARE("RARE", RarityRare, 32),
    EPIC("EPIC", RarityEpic, 16),
    LEGENDARY("LEGENDARY", RarityLegendary, 7),
}

enum class RelicTag(val label: String) {
    OFFENSE("OFFENSE"),
    DEFENSE("DEFENSE"),
    MULTIBALL("MULTIBALL"),
    COMBO("COMBO"),
    PHYSICS("PHYSICS"),
    BOSS("BOSS"),
}

enum class RelicId {
    TWIN_PRISM,
    TITAN_FLIPPERS,
    AEGIS_POST,
    PLASMA_ARC,
    PHOENIX_CORE,
    CRITICAL_EDGE,
    BUMPER_NOVA,
    COMBO_CAPACITOR,
    EXTRA_BALL,
    OVERDRIVE_LAUNCH,
    GRAVITY_DAMPENER,
    RICOCHET_FURY,
    GOLDEN_ORB,
    VAMPIRIC_BANKS,
    MAGNETIC_SAVE,
    BOSS_BREAKER,
}

data class RelicDefinition(
    val id: RelicId,
    val name: String,
    val rarity: RelicRarity,
    val tag: RelicTag,
    val shortSummary: String,
    val description: String,
    val maxStacks: Int = 3,
    val accent: Color = rarity.accent,
)

object RelicCatalog {
    val all: List<RelicDefinition> = listOf(
        RelicDefinition(
            id = RelicId.TWIN_PRISM,
            name = "Twin Prism",
            rarity = RelicRarity.EPIC,
            tag = RelicTag.MULTIBALL,
            shortSummary = "Multiball every 9 bumper hits",
            description = "Every 9 bumper hits spawns an extra energized ball (reduced by 2 per stack).",
            maxStacks = 3,
            accent = PlasmaCyan,
        ),
        RelicDefinition(
            id = RelicId.TITAN_FLIPPERS,
            name = "Titan Flippers",
            rarity = RelicRarity.RARE,
            tag = RelicTag.PHYSICS,
            shortSummary = "+14% flipper reach & power",
            description = "Extends both flippers by 14% and increases snap impulse for devastating upper-table shots.",
            maxStacks = 3,
            accent = AntiqueBrass,
        ),
        RelicDefinition(
            id = RelicId.AEGIS_POST,
            name = "Aegis Center Post",
            rarity = RelicRarity.RARE,
            tag = RelicTag.DEFENSE,
            shortSummary = "Energy post blocks 3 drains/floor",
            description = "Deploys a glowing energy post between the flippers that rebounds 3 center drains each floor (+2 per stack).",
            maxStacks = 3,
            accent = AcidEmerald,
        ),
        RelicDefinition(
            id = RelicId.PLASMA_ARC,
            name = "Plasma Arc",
            rarity = RelicRarity.EPIC,
            tag = RelicTag.OFFENSE,
            shortSummary = "Bumper hits chain lightning",
            description = "Striking any bumper arcs plasma lightning to a nearby bumper, scoring 60% bonus points (+40% per stack).",
            maxStacks = 3,
            accent = PlasmaCyan,
        ),
        RelicDefinition(
            id = RelicId.PHOENIX_CORE,
            name = "Phoenix Core",
            rarity = RelicRarity.LEGENDARY,
            tag = RelicTag.DEFENSE,
            shortSummary = "Revive 1st lost ball each floor",
            description = "When your last ball drains, revive it in a fiery explosion and ignite Fireball mode for 6 seconds.",
            maxStacks = 2,
            accent = MoltenCoral,
        ),
        RelicDefinition(
            id = RelicId.CRITICAL_EDGE,
            name = "Critical Edge",
            rarity = RelicRarity.COMMON,
            tag = RelicTag.OFFENSE,
            shortSummary = "+22% chance for 3x CRIT hits",
            description = "Every collision gains +22% chance to strike a Critical Hit for 3x points and 2x Boss damage.",
            maxStacks = 3,
            accent = MoltenCoral,
        ),
        RelicDefinition(
            id = RelicId.BUMPER_NOVA,
            name = "Bumper Nova",
            rarity = RelicRarity.LEGENDARY,
            tag = RelicTag.OFFENSE,
            shortSummary = "Every 6th hit pulses entire table",
            description = "Every 6th bumper hit unleashes a shockwave that scores all bumpers and damages Boss shields.",
            maxStacks = 2,
            accent = NeonMagenta,
        ),
        RelicDefinition(
            id = RelicId.COMBO_CAPACITOR,
            name = "Combo Capacitor",
            rarity = RelicRarity.COMMON,
            tag = RelicTag.COMBO,
            shortSummary = "+50% combo window & +2x cap",
            description = "Extends combo decay timer by 50% and raises your maximum combo multiplier cap by +2x.",
            maxStacks = 3,
            accent = ArcaneViolet,
        ),
        RelicDefinition(
            id = RelicId.EXTRA_BALL,
            name = "Chrome Reserve",
            rarity = RelicRarity.RARE,
            tag = RelicTag.DEFENSE,
            shortSummary = "+1 Ball immediately",
            description = "Forges +1 extra Reserve Ball immediately and raises your maximum ball reserve by +1.",
            maxStacks = 4,
            accent = AntiqueBrass,
        ),
        RelicDefinition(
            id = RelicId.OVERDRIVE_LAUNCH,
            name = "Overdrive Plunger",
            rarity = RelicRarity.COMMON,
            tag = RelicTag.COMBO,
            shortSummary = "Launch grants 8s of 2x Overdrive",
            description = "Every plunger launch triggers 8 seconds of 2x Overdrive Frenzy (+4s per stack).",
            maxStacks = 3,
            accent = NeonMagenta,
        ),
        RelicDefinition(
            id = RelicId.GRAVITY_DAMPENER,
            name = "Gravity Dampener",
            rarity = RelicRarity.COMMON,
            tag = RelicTag.PHYSICS,
            shortSummary = "-12% ball gravity for control",
            description = "Reduces downward table gravity by 12% per stack for cleaner flipper catches and precision aiming.",
            maxStacks = 3,
            accent = PlasmaCyan,
        ),
        RelicDefinition(
            id = RelicId.RICOCHET_FURY,
            name = "Ricochet Fury",
            rarity = RelicRarity.COMMON,
            tag = RelicTag.COMBO,
            shortSummary = "Slingshots +160 pts & +1x combo",
            description = "Turns lower slingshots into high-voltage score engines granting +160 base points and bonus combo.",
            maxStacks = 3,
            accent = AntiqueBrass,
        ),
        RelicDefinition(
            id = RelicId.GOLDEN_ORB,
            name = "Gilded Spawner",
            rarity = RelicRarity.RARE,
            tag = RelicTag.MULTIBALL,
            shortSummary = "Power orbs spawn 45% faster",
            description = "Playfield power-up orbs appear 45% faster and award +450 bonus points when collected.",
            maxStacks = 3,
            accent = RarityLegendary,
        ),
        RelicDefinition(
            id = RelicId.VAMPIRIC_BANKS,
            name = "Target Surge",
            rarity = RelicRarity.RARE,
            tag = RelicTag.OFFENSE,
            shortSummary = "Target banks +600 pts & +1 shield",
            description = "Clearing a drop-target bank bursts for +600 bonus points and restores 1 Aegis Post charge.",
            maxStacks = 3,
            accent = AcidEmerald,
        ),
        RelicDefinition(
            id = RelicId.MAGNETIC_SAVE,
            name = "Pulse Updraft",
            rarity = RelicRarity.EPIC,
            tag = RelicTag.DEFENSE,
            shortSummary = "Subtle updraft slows drain dives",
            description = "Creates a gentle electromagnetic cushion near the drain zone, giving you extra reaction time.",
            maxStacks = 2,
            accent = ArcaneViolet,
        ),
        RelicDefinition(
            id = RelicId.BOSS_BREAKER,
            name = "Core Breaker",
            rarity = RelicRarity.EPIC,
            tag = RelicTag.BOSS,
            shortSummary = "+75% damage to Boss Cores",
            description = "All strikes against Boss Cores and Shields deal +75% damage and score double points.",
            maxStacks = 3,
            accent = MoltenCoral,
        ),
    )

    private val byId = all.associateBy { it.id }

    fun get(id: RelicId): RelicDefinition = byId.getValue(id)
}

enum class PinballFrameId {
    STRIKER,
    AEGIS,
    CHAOS,
}

data class PinballFrame(
    val id: PinballFrameId,
    val name: String,
    val subtitle: String,
    val perkText: String,
    val startingBalls: Int,
    val startingRelic: RelicId,
    val baseMultiplierBonus: Int,
    val accent: Color,
)

object PinballFrameCatalog {
    val all: List<PinballFrame> = listOf(
        PinballFrame(
            id = PinballFrameId.STRIKER,
            name = "STRIKER MK-I",
            subtitle = "Precision Scorer",
            perkText = "Starts with Critical Edge & 2x Base Multiplier",
            startingBalls = 3,
            startingRelic = RelicId.CRITICAL_EDGE,
            baseMultiplierBonus = 1,
            accent = AntiqueBrass,
        ),
        PinballFrame(
            id = PinballFrameId.AEGIS,
            name = "AEGIS BASTION",
            subtitle = "Fortress Rig",
            perkText = "Starts with Aegis Center Post & 4 Reserve Balls",
            startingBalls = 4,
            startingRelic = RelicId.AEGIS_POST,
            baseMultiplierBonus = 0,
            accent = AcidEmerald,
        ),
        PinballFrame(
            id = PinballFrameId.CHAOS,
            name = "PRISM CHAOS",
            subtitle = "Multiball Reactor",
            perkText = "Starts with Twin Prism Multiball & 3 Balls",
            startingBalls = 3,
            startingRelic = RelicId.TWIN_PRISM,
            baseMultiplierBonus = 0,
            accent = PlasmaCyan,
        ),
    )

    fun get(id: PinballFrameId): PinballFrame = all.first { it.id == id }
}
