package com.example.engine

import com.example.model.BiomeTheme
import com.example.model.BossCore
import com.example.model.Bumper
import com.example.model.BumperKind
import com.example.model.DropTarget
import com.example.model.ProceduralTable
import com.example.model.RolloverLane
import com.example.model.Slingshot
import com.example.model.Vec2
import com.example.model.VortexWell
import com.example.model.WallSegment
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates guaranteed-playable procedural pinball tables for every roguelike floor.
 * World coordinate system: width = 100f, height = 166f.
 * Playfield active X: 4f..89f, Shooter lane X: 89f..96f.
 */
object ProceduralTableGenerator {

    const val WORLD_WIDTH = 100f
    const val WORLD_HEIGHT = 166f
    const val SHOOTER_LANE_X = 92.5f
    const val SHOOTER_LANE_REST_Y = 148f
    const val LEFT_FLIPPER_PIVOT_X = 23.5f
    const val RIGHT_FLIPPER_PIVOT_X = 69.5f
    const val FLIPPER_PIVOT_Y = 145.5f
    const val CENTER_POST_X = 46.5f
    const val CENTER_POST_Y = 155.0f
    const val DRAIN_Y = 164.5f

    private enum class LayoutArchetype(val label: String) {
        TRIAD_CITADEL("TRIAD CITADEL"),
        DIAMOND_PRISM("DIAMOND PRISM"),
        TWIN_ORBIT("TWIN ORBIT"),
        ARCANE_GAUNTLET("ARCANE GAUNTLET"),
        BOSS_SANCTUM("BOSS SANCTUM"),
    }

    fun generateFloor(
        floorNumber: Int,
        runSeed: Long,
    ): ProceduralTable {
        val floorSeed = runSeed xor (floorNumber.toLong() * 0x517CC1B727220A95L)
        val rng = Random(floorSeed)

        val biomes = BiomeTheme.entries
        val biomeIndex = ((floorNumber - 1) + (runSeed.toInt().and(3))) % biomes.size
        val biome = biomes[biomeIndex]

        val isBossFloor = floorNumber % 3 == 0
        val archetype = if (isBossFloor) {
            LayoutArchetype.BOSS_SANCTUM
        } else {
            val nonBoss = LayoutArchetype.entries.filter { it != LayoutArchetype.BOSS_SANCTUM }
            nonBoss[rng.nextInt(nonBoss.size)]
        }

        val targetScore = calculateFloorTarget(floorNumber, isBossFloor)
        val walls = buildCabinetWalls()
        val slingshots = buildSlingshots()
        val rollovers = buildRolloverLanes()

        val bumpers = mutableListOf<Bumper>()
        val dropTargets = mutableListOf<DropTarget>()
        var bossCore: BossCore? = null
        var vortexWell: VortexWell? = null

        var nextBumperId = 1
        var nextTargetId = 1

        val scoreScale = 1f + (floorNumber - 1) * 0.22f

        when (archetype) {
            LayoutArchetype.TRIAD_CITADEL -> {
                val jitterX = (rng.nextFloat() - 0.5f) * 4f
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(46.5f + jitterX, 46f),
                    radius = 6.2f,
                    points = (180 * scoreScale).toInt(),
                    kickSpeed = 92f * biome.bumperBounceMultiplier,
                    kind = BumperKind.HEX_HIGH_VALUE,
                    color = biome.secondaryColor,
                )
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(28f, 62f),
                    radius = 5.4f,
                    points = (130 * scoreScale).toInt(),
                    kickSpeed = 86f * biome.bumperBounceMultiplier,
                    color = biome.primaryColor,
                )
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(65f, 62f),
                    radius = 5.4f,
                    points = (130 * scoreScale).toInt(),
                    kickSpeed = 86f * biome.bumperBounceMultiplier,
                    color = biome.primaryColor,
                )
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(46.5f, 78f),
                    radius = 4.6f,
                    points = (160 * scoreScale).toInt(),
                    kickSpeed = 88f * biome.bumperBounceMultiplier,
                    kind = if (floorNumber >= 2) BumperKind.MOVING_PATROL else BumperKind.STANDARD,
                    patrolAmplitudeX = if (floorNumber >= 2) 13f else 0f,
                    patrolSpeed = 1.6f + floorNumber * 0.12f,
                    patrolPhase = rng.nextFloat() * 6.28f,
                    color = biome.secondaryColor,
                )
                dropTargets += buildSideDropBank(
                    startId = nextTargetId,
                    bankId = 1,
                    isLeft = true,
                    count = 3,
                    topY = 66f,
                    points = (240 * scoreScale).toInt(),
                    color = biome.secondaryColor,
                )
                nextTargetId += 3
                dropTargets += buildSideDropBank(
                    startId = nextTargetId,
                    bankId = 2,
                    isLeft = false,
                    count = 3,
                    topY = 66f,
                    points = (240 * scoreScale).toInt(),
                    color = biome.primaryColor,
                )
            }

            LayoutArchetype.DIAMOND_PRISM -> {
                val centerX = 46.5f
                val centerY = 61f
                val coords = listOf(
                    Vec2(centerX, centerY - 17f) to 5.6f,
                    Vec2(centerX - 18f, centerY) to 5.4f,
                    Vec2(centerX + 18f, centerY) to 5.4f,
                    Vec2(centerX, centerY + 17f) to 5.2f,
                )
                coords.forEachIndexed { idx, (pos, rad) ->
                    bumpers += Bumper(
                        id = nextBumperId++,
                        basePos = pos,
                        radius = rad,
                        points = ((if (idx == 0 || idx == 3) 170 else 135) * scoreScale).toInt(),
                        kickSpeed = 90f * biome.bumperBounceMultiplier,
                        kind = if (idx == 0) BumperKind.HEX_HIGH_VALUE else BumperKind.STANDARD,
                        color = if (idx % 2 == 0) biome.primaryColor else biome.secondaryColor,
                    )
                }
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(centerX, centerY),
                    radius = 4.2f,
                    points = (260 * scoreScale).toInt(),
                    kickSpeed = 98f * biome.bumperBounceMultiplier,
                    kind = BumperKind.HEX_HIGH_VALUE,
                    color = biome.secondaryColor,
                )
                dropTargets += buildSideDropBank(
                    startId = nextTargetId,
                    bankId = 1,
                    isLeft = true,
                    count = 4,
                    topY = 58f,
                    points = (220 * scoreScale).toInt(),
                    color = biome.primaryColor,
                )
            }

            LayoutArchetype.TWIN_ORBIT -> {
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(28f, 48f),
                    radius = 5.6f,
                    points = (150 * scoreScale).toInt(),
                    kickSpeed = 88f * biome.bumperBounceMultiplier,
                    color = biome.primaryColor,
                )
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(65f, 48f),
                    radius = 5.6f,
                    points = (150 * scoreScale).toInt(),
                    kickSpeed = 88f * biome.bumperBounceMultiplier,
                    color = biome.primaryColor,
                )
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(46.5f, 64f),
                    radius = 5.0f,
                    points = (200 * scoreScale).toInt(),
                    kickSpeed = 94f * biome.bumperBounceMultiplier,
                    kind = BumperKind.MOVING_PATROL,
                    patrolAmplitudeX = 16f,
                    patrolSpeed = 1.9f + floorNumber * 0.1f,
                    patrolPhase = rng.nextFloat() * 6.28f,
                    color = biome.secondaryColor,
                )
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(32f, 84f),
                    radius = 4.4f,
                    points = (140 * scoreScale).toInt(),
                    kickSpeed = 84f * biome.bumperBounceMultiplier,
                    color = biome.secondaryColor,
                )
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(61f, 84f),
                    radius = 4.4f,
                    points = (140 * scoreScale).toInt(),
                    kickSpeed = 84f * biome.bumperBounceMultiplier,
                    color = biome.secondaryColor,
                )
                dropTargets += buildSideDropBank(
                    startId = nextTargetId,
                    bankId = 1,
                    isLeft = false,
                    count = 4,
                    topY = 60f,
                    points = (230 * scoreScale).toInt(),
                    color = biome.secondaryColor,
                )
            }

            LayoutArchetype.ARCANE_GAUNTLET -> {
                val arcPositions = listOf(
                    Vec2(24f, 52f),
                    Vec2(46.5f, 44f),
                    Vec2(69f, 52f),
                )
                arcPositions.forEachIndexed { idx, pos ->
                    bumpers += Bumper(
                        id = nextBumperId++,
                        basePos = pos,
                        radius = 5.5f,
                        points = (165 * scoreScale).toInt(),
                        kickSpeed = 90f * biome.bumperBounceMultiplier,
                        kind = if (idx == 1) BumperKind.HEX_HIGH_VALUE else BumperKind.STANDARD,
                        color = if (idx == 1) biome.secondaryColor else biome.primaryColor,
                    )
                }
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(46.5f, 82f),
                    radius = 4.8f,
                    points = (180 * scoreScale).toInt(),
                    kickSpeed = 90f * biome.bumperBounceMultiplier,
                    kind = BumperKind.MOVING_PATROL,
                    patrolAmplitudeX = 18f,
                    patrolSpeed = 2.1f,
                    patrolPhase = rng.nextFloat() * 6.28f,
                    color = biome.primaryColor,
                )
                dropTargets += buildSideDropBank(
                    startId = nextTargetId,
                    bankId = 1,
                    isLeft = true,
                    count = 3,
                    topY = 68f,
                    points = (240 * scoreScale).toInt(),
                    color = biome.primaryColor,
                )
                nextTargetId += 3
                dropTargets += buildSideDropBank(
                    startId = nextTargetId,
                    bankId = 2,
                    isLeft = false,
                    count = 3,
                    topY = 68f,
                    points = (240 * scoreScale).toInt(),
                    color = biome.secondaryColor,
                )
            }

            LayoutArchetype.BOSS_SANCTUM -> {
                val bossTier = (floorNumber / 3).coerceAtLeast(1)
                bossCore = BossCore(
                    center = Vec2(46.5f, 58f),
                    radius = 9.2f,
                    maxHp = 8 + bossTier * 6,
                    hp = 8 + bossTier * 6,
                    shieldCount = (2 + bossTier).coerceAtMost(4),
                    shieldOrbitRadius = 17.5f,
                )
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(21f, 46f),
                    radius = 4.8f,
                    points = (175 * scoreScale).toInt(),
                    kickSpeed = 92f * biome.bumperBounceMultiplier,
                    color = biome.primaryColor,
                )
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(72f, 46f),
                    radius = 4.8f,
                    points = (175 * scoreScale).toInt(),
                    kickSpeed = 92f * biome.bumperBounceMultiplier,
                    color = biome.primaryColor,
                )
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(25f, 88f),
                    radius = 4.3f,
                    points = (150 * scoreScale).toInt(),
                    kickSpeed = 86f * biome.bumperBounceMultiplier,
                    color = biome.secondaryColor,
                )
                bumpers += Bumper(
                    id = nextBumperId++,
                    basePos = Vec2(68f, 88f),
                    radius = 4.3f,
                    points = (150 * scoreScale).toInt(),
                    kickSpeed = 86f * biome.bumperBounceMultiplier,
                    color = biome.secondaryColor,
                )
                dropTargets += buildSideDropBank(
                    startId = nextTargetId,
                    bankId = 1,
                    isLeft = true,
                    count = 3,
                    topY = 64f,
                    points = (260 * scoreScale).toInt(),
                    color = biome.secondaryColor,
                )
                nextTargetId += 3
                dropTargets += buildSideDropBank(
                    startId = nextTargetId,
                    bankId = 2,
                    isLeft = false,
                    count = 3,
                    topY = 64f,
                    points = (260 * scoreScale).toInt(),
                    color = biome.secondaryColor,
                )
            }
        }

        // Add Vortex gravity well on Void Spire or higher procedural floors
        if (!isBossFloor && (biome == BiomeTheme.VOID_SPIRE || (floorNumber >= 4 && rng.nextFloat() < 0.45f))) {
            val vortexY = if (archetype == LayoutArchetype.DIAMOND_PRISM) 96f else 66f
            val vortexX = if (archetype == LayoutArchetype.DIAMOND_PRISM) 46.5f else if (rng.nextBoolean()) 23f else 70f
            vortexWell = VortexWell(
                pos = Vec2(vortexX, vortexY),
                radius = 12.5f,
            )
        }

        return ProceduralTable(
            floorNumber = floorNumber,
            seed = floorSeed,
            biome = biome,
            layoutName = archetype.label,
            isBossFloor = isBossFloor,
            targetScore = targetScore,
            walls = walls,
            slingshots = slingshots,
            bumpers = bumpers,
            dropTargets = dropTargets,
            rolloverLanes = rollovers,
            bossCore = bossCore,
            vortexWell = vortexWell,
        )
    }

    private fun calculateFloorTarget(floorNumber: Int, isBossFloor: Boolean): Long {
        val base = 2800L + (floorNumber - 1) * 1950L + (floorNumber - 1) * (floorNumber - 1) * 420L
        return if (isBossFloor) (base * 1.15f).toLong() else base
    }

    private fun buildCabinetWalls(): List<WallSegment> {
        val segments = mutableListOf<WallSegment>()

        // Smooth top semicircular arch from (4, 34) over (50, 4) to (96, 34)
        val archSteps = 18
        val cx = 50f
        val cy = 34f
        val rx = 46f
        val ry = 30f
        var prev = Vec2(cx - rx, cy)
        for (i in 1..archSteps) {
            val theta = PI + (PI * i / archSteps)
            val next = Vec2(
                cx + (cos(theta) * rx).toFloat(),
                cy + (sin(theta) * ry).toFloat(),
            )
            segments += WallSegment(prev, next, restitution = 0.72f)
            prev = next
        }

        // Left outer cabinet wall down to lower funnel
        segments += WallSegment(Vec2(4f, 34f), Vec2(4f, 126f), restitution = 0.65f)
        // Left lower angled rail funneling smoothly onto Left Flipper pivot
        segments += WallSegment(Vec2(4f, 126f), Vec2(LEFT_FLIPPER_PIVOT_X - 1.5f, FLIPPER_PIVOT_Y - 1.2f), restitution = 0.45f)

        // Outer right wall of shooter lane
        segments += WallSegment(Vec2(96f, 34f), Vec2(96f, 158f), restitution = 0.6f)
        // Bottom floor of shooter lane
        segments += WallSegment(Vec2(89f, 158f), Vec2(96f, 158f), restitution = 0.25f)

        // Divider wall between playfield and shooter lane (starts below arch opening)
        segments += WallSegment(Vec2(89f, 32f), Vec2(89f, 126f), restitution = 0.65f)
        // Right lower angled rail funneling smoothly onto Right Flipper pivot
        segments += WallSegment(Vec2(89f, 126f), Vec2(RIGHT_FLIPPER_PIVOT_X + 1.5f, FLIPPER_PIVOT_Y - 1.2f), restitution = 0.45f)
        // Lower divider sealing shooter lane left side
        segments += WallSegment(Vec2(89f, 126f), Vec2(89f, 158f), restitution = 0.5f)

        // One-way gate closing off shooter lane entry after ball launches out
        segments += WallSegment(
            a = Vec2(89f, 32f),
            b = Vec2(93.8f, 22f),
            restitution = 0.7f,
            isBrassRail = false,
            isOneWayGate = true,
        )

        // Top rollover lane dividers (creating 3 crisp lanes at y=16..27)
        segments += WallSegment(Vec2(37.5f, 16.5f), Vec2(37.5f, 27.5f), restitution = 0.75f)
        segments += WallSegment(Vec2(55.5f, 16.5f), Vec2(55.5f, 27.5f), restitution = 0.75f)

        return segments
    }

    private fun buildSlingshots(): List<Slingshot> {
        // Left triangular slingshot just above left inlane
        val leftA = Vec2(12.5f, 108f)
        val leftB = Vec2(12.5f, 125f)
        val leftC = Vec2(24.5f, 132f)
        val leftKickNormal = Vec2(leftC.y - leftA.y, -(leftC.x - leftA.x)).normalized()

        // Right triangular slingshot just above right inlane
        val rightA = Vec2(80.5f, 108f)
        val rightB = Vec2(80.5f, 125f)
        val rightC = Vec2(68.5f, 132f)
        val rightKickNormal = Vec2(-(rightC.y - rightA.y), rightC.x - rightA.x).normalized()

        return listOf(
            Slingshot(
                id = 1,
                a = leftA,
                b = leftB,
                c = leftC,
                kickEdgeStart = leftA,
                kickEdgeEnd = leftC,
                kickNormal = leftKickNormal,
            ),
            Slingshot(
                id = 2,
                a = rightA,
                b = rightB,
                c = rightC,
                kickEdgeStart = rightA,
                kickEdgeEnd = rightC,
                kickNormal = rightKickNormal,
            ),
        )
    }

    private fun buildRolloverLanes(): List<RolloverLane> = listOf(
        RolloverLane(id = 1, label = "F", pos = Vec2(28.5f, 22f)),
        RolloverLane(id = 2, label = "R", pos = Vec2(46.5f, 20.5f)),
        RolloverLane(id = 3, label = "G", pos = Vec2(64.5f, 22f)),
    )

    private fun buildSideDropBank(
        startId: Int,
        bankId: Int,
        isLeft: Boolean,
        count: Int,
        topY: Float,
        points: Int,
        color: androidx.compose.ui.graphics.Color,
    ): List<DropTarget> {
        val x = if (isLeft) 7.6f else 85.4f
        val targetLen = 6.2f
        val gap = 2.0f
        return List(count) { idx ->
            val y0 = topY + idx * (targetLen + gap)
            DropTarget(
                id = startId + idx,
                bankId = bankId,
                a = Vec2(x, y0),
                b = Vec2(x, y0 + targetLen),
                points = points,
                color = color,
            )
        }
    }
}
