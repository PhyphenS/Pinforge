package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.ArcaneViolet
import com.example.ui.theme.MoltenCoral
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PlasmaCyan
import kotlin.math.hypot

data class Vec2(val x: Float, val y: Float) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
    operator fun times(s: Float) = Vec2(x * s, y * s)
    fun dot(other: Vec2) = x * other.x + y * other.y
    fun length(): Float = hypot(x, y)
    fun normalized(): Vec2 {
        val len = length()
        return if (len > 1e-5f) Vec2(x / len, y / len) else Vec2(0f, 0f)
    }
}

enum class BiomeTheme(
    val displayName: String,
    val tagline: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val surfaceTint: Color,
    val gravityMultiplier: Float,
    val bumperBounceMultiplier: Float,
) {
    NEON_FORGE(
        displayName = "NEON FORGE",
        tagline = "Balanced Brass & Plasma",
        primaryColor = PlasmaCyan,
        secondaryColor = AntiqueBrass,
        surfaceTint = Color(0xFF101726),
        gravityMultiplier = 1.0f,
        bumperBounceMultiplier = 1.0f,
    ),
    CRYO_VAULT(
        displayName = "CRYO VAULT",
        tagline = "Slick Prism Velocity",
        primaryColor = Color(0xFF56D8FF),
        secondaryColor = AcidEmerald,
        surfaceTint = Color(0xFF0D1B2A),
        gravityMultiplier = 0.94f,
        bumperBounceMultiplier = 1.12f,
    ),
    MAGMA_CORE(
        displayName = "MAGMA CORE",
        tagline = "High-Voltage Explosions",
        primaryColor = MoltenCoral,
        secondaryColor = Color(0xFFFFC145),
        surfaceTint = Color(0xFF1E1115),
        gravityMultiplier = 1.06f,
        bumperBounceMultiplier = 1.18f,
    ),
    VOID_SPIRE(
        displayName = "VOID SPIRE",
        tagline = "Arcane Gravity Wells",
        primaryColor = ArcaneViolet,
        secondaryColor = NeonMagenta,
        surfaceTint = Color(0xFF161028),
        gravityMultiplier = 0.96f,
        bumperBounceMultiplier = 1.08f,
    ),
}

enum class BumperKind {
    STANDARD,
    HEX_HIGH_VALUE,
    MOVING_PATROL,
    HAZARD_SPIKE,
}

data class Bumper(
    val id: Int,
    val basePos: Vec2,
    val pos: Vec2 = basePos,
    val radius: Float,
    val points: Int,
    val kickSpeed: Float = 86f,
    val kind: BumperKind = BumperKind.STANDARD,
    val patrolAmplitudeX: Float = 0f,
    val patrolSpeed: Float = 0f,
    val patrolPhase: Float = 0f,
    val flash: Float = 0f,
    val color: Color = PlasmaCyan,
)

data class DropTarget(
    val id: Int,
    val bankId: Int,
    val a: Vec2,
    val b: Vec2,
    val isDown: Boolean = false,
    val points: Int = 220,
    val flash: Float = 0f,
    val color: Color = AntiqueBrass,
)

data class RolloverLane(
    val id: Int,
    val label: String,
    val pos: Vec2,
    val radius: Float = 4.2f,
    val isLit: Boolean = false,
    val flash: Float = 0f,
)

data class WallSegment(
    val a: Vec2,
    val b: Vec2,
    val restitution: Float = 0.65f,
    val isBrassRail: Boolean = true,
    val isOneWayGate: Boolean = false,
)

data class Slingshot(
    val id: Int,
    val a: Vec2,
    val b: Vec2,
    val c: Vec2,
    val kickEdgeStart: Vec2,
    val kickEdgeEnd: Vec2,
    val kickNormal: Vec2,
    val flash: Float = 0f,
)

data class BossCore(
    val center: Vec2,
    val radius: Float,
    val maxHp: Int,
    val hp: Int,
    val shieldCount: Int,
    val shieldOrbitRadius: Float,
    val shieldAngle: Float = 0f,
    val flash: Float = 0f,
    val defeated: Boolean = false,
)

data class VortexWell(
    val pos: Vec2,
    val radius: Float = 13f,
    val spinPhase: Float = 0f,
    val cooldown: Float = 0f,
)

enum class PowerOrbType(
    val label: String,
    val color: Color,
) {
    MULTIBALL("MULTIBALL!", PlasmaCyan),
    FIREBALL("FIREBALL 2X!", MoltenCoral),
    AEGIS_SHIELD("AEGIS POST!", AcidEmerald),
    OVERDRIVE("OVERDRIVE 2X!", NeonMagenta),
    CHRONO("SLOW-MO!", ArcaneViolet),
}

data class TablePowerOrb(
    val id: Int,
    val pos: Vec2,
    val radius: Float = 4.5f,
    val type: PowerOrbType,
    val ttl: Float = 12f,
    val pulsePhase: Float = 0f,
)

data class Ball(
    val id: Int,
    val pos: Vec2,
    val vel: Vec2,
    val radius: Float = 2.65f,
    val inShooterLane: Boolean = true,
    val trail: List<Vec2> = emptyList(),
    val stuckTimer: Float = 0f,
    val isFireball: Boolean = false,
)

data class Flipper(
    val isLeft: Boolean,
    val pivot: Vec2,
    val length: Float,
    val baseThickness: Float = 2.5f,
    val tipThickness: Float = 1.55f,
    val restAngleRad: Float,
    val activeAngleRad: Float,
    val currentAngleRad: Float = restAngleRad,
    val angularVelocity: Float = 0f,
    val isPressed: Boolean = false,
) {
    fun tip(): Vec2 = Vec2(
        pivot.x + kotlin.math.cos(currentAngleRad) * length,
        pivot.y + kotlin.math.sin(currentAngleRad) * length,
    )
}

data class Particle(
    val pos: Vec2,
    val vel: Vec2,
    val color: Color,
    val size: Float,
    val life: Float,
    val maxLife: Float,
)

data class Shockwave(
    val pos: Vec2,
    val currentRadius: Float,
    val maxRadius: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float,
)

data class FloatingScore(
    val text: String,
    val pos: Vec2,
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val isCritical: Boolean = false,
)

data class LightningArc(
    val from: Vec2,
    val to: Vec2,
    val color: Color,
    val life: Float,
    val maxLife: Float = 0.22f,
)

data class ProceduralTable(
    val floorNumber: Int,
    val seed: Long,
    val biome: BiomeTheme,
    val layoutName: String,
    val isBossFloor: Boolean,
    val targetScore: Long,
    val walls: List<WallSegment>,
    val slingshots: List<Slingshot>,
    val bumpers: List<Bumper>,
    val dropTargets: List<DropTarget>,
    val rolloverLanes: List<RolloverLane>,
    val bossCore: BossCore?,
    val vortexWell: VortexWell?,
)
