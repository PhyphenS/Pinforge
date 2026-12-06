package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.model.Ball
import com.example.model.BossCore
import com.example.model.Bumper
import com.example.model.DropTarget
import com.example.model.Flipper
import com.example.model.FloatingScore
import com.example.model.LightningArc
import com.example.model.Particle
import com.example.model.PowerOrbType
import com.example.model.ProceduralTable
import com.example.model.RelicId
import com.example.model.RolloverLane
import com.example.model.Shockwave
import com.example.model.Slingshot
import com.example.model.TablePowerOrb
import com.example.model.Vec2
import com.example.model.VortexWell
import com.example.model.WallSegment
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.ArcaneViolet
import com.example.ui.theme.MoltenCoral
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PlasmaCyan
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class SoundCue {
    FLIPPER,
    PLUNGER,
    BUMPER,
    SLINGSHOT,
    TARGET,
    BANK_CLEAR,
    ROLLOVER,
    POWER_ORB,
    BOSS_HIT,
    BOSS_DEFEAT,
    CRIT,
    MULTIBALL,
    AEGIS_SAVE,
    DRAIN,
    FLOOR_CLEAR,
    RELIC_PICK,
    NUDGE,
    TILT,
}

data class PlayfieldSnapshot(
    val table: ProceduralTable,
    val balls: List<Ball>,
    val leftFlipper: Flipper,
    val rightFlipper: Flipper,
    val bumpers: List<Bumper>,
    val dropTargets: List<DropTarget>,
    val rolloverLanes: List<RolloverLane>,
    val slingshots: List<Slingshot>,
    val bossCore: BossCore?,
    val vortexWell: VortexWell?,
    val powerOrbs: List<TablePowerOrb>,
    val particles: List<Particle>,
    val shockwaves: List<Shockwave>,
    val floatingScores: List<FloatingScore>,
    val lightningArcs: List<LightningArc>,
    val aegisCharges: Int,
    val aegisFlash: Float,
    val plungerCharge: Float,
    val screenShake: Float,
    val overdriveTimer: Float,
    val fireballTimer: Float,
    val chronoTimer: Float,
    val tiltMeter: Float,
    val tiltLockout: Float,
    val tableTime: Float,
    val ballWaitingInShooter: Boolean,
)

data class StepResult(
    val snapshot: PlayfieldSnapshot,
    val scoreDelta: Long,
    val comboCount: Int,
    val comboTimerRatio: Float,
    val tableMultiplier: Int,
    val floorCleared: Boolean,
    val ballLost: Boolean,
    val soundCues: List<SoundCue>,
    val hapticHeavy: Boolean,
    val hapticLight: Boolean,
    val bossHp: Int,
    val bossMaxHp: Int,
    val totalBumpersHitDelta: Int,
)

/**
 * 2D sub-stepped pinball physics simulation with roguelike relic hooks, boss cores,
 * multiball, vortex wells, and rich visual effects.
 */
class PinballPhysicsEngine(
    initialTable: ProceduralTable,
    private var relicStacks: Map<RelicId, Int>,
    private var baseMultiplierBonus: Int = 0,
    private val rng: Random = Random(System.currentTimeMillis()),
) {
    private var table: ProceduralTable = initialTable
    private var bumpers: MutableList<Bumper> = initialTable.bumpers.toMutableList()
    private var dropTargets: MutableList<DropTarget> = initialTable.dropTargets.toMutableList()
    private var rolloverLanes: MutableList<RolloverLane> = initialTable.rolloverLanes.toMutableList()
    private var slingshots: MutableList<Slingshot> = initialTable.slingshots.toMutableList()
    private var bossCore: BossCore? = initialTable.bossCore
    private var vortexWell: VortexWell? = initialTable.vortexWell

    private val balls = mutableListOf<Ball>()
    private val powerOrbs = mutableListOf<TablePowerOrb>()
    private val particles = mutableListOf<Particle>()
    private val shockwaves = mutableListOf<Shockwave>()
    private val floatingScores = mutableListOf<FloatingScore>()
    private val lightningArcs = mutableListOf<LightningArc>()

    private var leftFlipper: Flipper = buildLeftFlipper()
    private var rightFlipper: Flipper = buildRightFlipper()

    private var nextBallId = 1
    private var nextOrbId = 1
    private var tableTime = 0f
    private var floorScore = 0L
    private var floorCleared = false

    private var comboCount = 0
    private var comboTimer = 0f
    private var tableMultiplier = 1 + baseMultiplierBonus

    private var bumperHitCounter = 0
    private var aegisCharges = 0
    private var aegisFlash = 0f
    private var phoenixCharges = 0

    private var plungerCharge = 0f
    private var isPlungerCharging = false
    private var screenShake = 0f
    private var overdriveTimer = 0f
    private var fireballTimer = 0f
    private var chronoTimer = 0f
    private var orbSpawnTimer = 6.5f
    private var tiltMeter = 0f
    private var tiltLockout = 0f

    private val bankResetTimers = mutableMapOf<Int, Float>()
    private val rolloverCooldowns = mutableMapOf<Int, Float>()

    init {
        resetPerFloorState()
        spawnShooterBall()
    }

    fun loadFloor(
        newTable: ProceduralTable,
        updatedRelics: Map<RelicId, Int>,
        baseMultBonus: Int,
    ): PlayfieldSnapshot {
        table = newTable
        relicStacks = updatedRelics
        baseMultiplierBonus = baseMultBonus
        bumpers = newTable.bumpers.toMutableList()
        dropTargets = newTable.dropTargets.toMutableList()
        rolloverLanes = newTable.rolloverLanes.toMutableList()
        slingshots = newTable.slingshots.toMutableList()
        bossCore = newTable.bossCore
        vortexWell = newTable.vortexWell
        balls.clear()
        powerOrbs.clear()
        particles.clear()
        shockwaves.clear()
        floatingScores.clear()
        lightningArcs.clear()
        bankResetTimers.clear()
        rolloverCooldowns.clear()

        leftFlipper = buildLeftFlipper()
        rightFlipper = buildRightFlipper()
        floorScore = 0L
        floorCleared = false
        comboCount = 0
        comboTimer = 0f
        tableMultiplier = 1 + baseMultiplierBonus
        tableTime = 0f
        overdriveTimer = 0f
        fireballTimer = 0f
        chronoTimer = 0f
        tiltMeter = 0f
        tiltLockout = 0f
        screenShake = 0f
        resetPerFloorState()
        spawnShooterBall()
        return buildSnapshot()
    }

    fun updateRelics(updatedRelics: Map<RelicId, Int>) {
        relicStacks = updatedRelics
        val leftPressed = leftFlipper.isPressed
        val rightPressed = rightFlipper.isPressed
        leftFlipper = buildLeftFlipper().copy(
            currentAngleRad = leftFlipper.currentAngleRad,
            isPressed = leftPressed,
        )
        rightFlipper = buildRightFlipper().copy(
            currentAngleRad = rightFlipper.currentAngleRad,
            isPressed = rightPressed,
        )
    }

    fun spawnNewBallInShooter() {
        if (balls.none { it.inShooterLane }) {
            spawnShooterBall()
        }
    }

    fun setLeftFlipperPressed(pressed: Boolean): Boolean {
        val newlyPressed = pressed && !leftFlipper.isPressed
        leftFlipper = leftFlipper.copy(isPressed = pressed)
        return newlyPressed
    }

    fun setRightFlipperPressed(pressed: Boolean): Boolean {
        val newlyPressed = pressed && !rightFlipper.isPressed
        rightFlipper = rightFlipper.copy(isPressed = pressed)
        return newlyPressed
    }

    fun startPlungerCharge() {
        if (balls.any { it.inShooterLane }) {
            isPlungerCharging = true
        }
    }

    fun releasePlunger(minCharge: Float = 0.55f): Boolean {
        val waitingIndex = balls.indexOfFirst { it.inShooterLane }
        if (waitingIndex < 0) {
            isPlungerCharging = false
            plungerCharge = 0f
            return false
        }
        val effectiveCharge = max(plungerCharge, minCharge).coerceIn(0.35f, 1f)
        val launchSpeed = 152f + effectiveCharge * 74f
        val ball = balls[waitingIndex]
        balls[waitingIndex] = ball.copy(
            vel = Vec2((rng.nextFloat() - 0.5f) * 3f, -launchSpeed),
            stuckTimer = 0f,
        )
        isPlungerCharging = false
        plungerCharge = 0f

        val overdriveStacks = stacks(RelicId.OVERDRIVE_LAUNCH)
        if (overdriveStacks > 0) {
            overdriveTimer = max(overdriveTimer, 8f + (overdriveStacks - 1) * 4f)
            spawnFloatingText("OVERDRIVE!", Vec2(46.5f, 95f), NeonMagenta, isCrit = true)
        }
        spawnParticles(ball.pos, AntiqueBrass, 14, 48f)
        return true
    }

    fun nudgeTable(directionX: Float = 0f): SoundCue? {
        if (tiltLockout > 0f) return null
        val activeBalls = balls.count { !it.inShooterLane }
        if (activeBalls == 0) return null

        tiltMeter += 0.44f
        screenShake = max(screenShake, 2.2f)
        if (tiltMeter >= 1.0f) {
            tiltLockout = 3.0f
            tiltMeter = 1.0f
            spawnFloatingText("TILT!", Vec2(46.5f, 118f), MoltenCoral, isCrit = true)
            return SoundCue.TILT
        }
        val nudgeX = if (abs(directionX) > 0.1f) directionX * 22f else (rng.nextFloat() - 0.5f) * 28f
        for (i in balls.indices) {
            val b = balls[i]
            if (!b.inShooterLane) {
                balls[i] = b.copy(vel = Vec2(b.vel.x + nudgeX, b.vel.y - 26f))
            }
        }
        spawnFloatingText("NUDGE", Vec2(46.5f, 130f), AntiqueBrass)
        return SoundCue.NUDGE
    }

    fun currentSnapshot(): PlayfieldSnapshot = buildSnapshot()

    fun step(rawDt: Float): StepResult {
        val dt = rawDt.coerceIn(0.001f, 0.033f)
        val timeScale = if (chronoTimer > 0f) 0.68f else 1.0f
        val simDt = dt * timeScale
        tableTime += simDt

        val cues = mutableListOf<SoundCue>()
        var scoreDelta = 0L
        var hapticHeavy = false
        var hapticLight = false
        var ballLost = false
        var bumpersHitThisFrame = 0

        // Plunger charge accumulation
        if (isPlungerCharging && balls.any { it.inShooterLane }) {
            plungerCharge = (plungerCharge + dt * 1.15f).coerceAtMost(1f)
        } else if (!isPlungerCharging && plungerCharge > 0f) {
            plungerCharge = (plungerCharge - dt * 4f).coerceAtLeast(0f)
        }

        // Decay timers
        if (screenShake > 0f) screenShake = (screenShake - dt * 9f).coerceAtLeast(0f)
        if (aegisFlash > 0f) aegisFlash = (aegisFlash - dt * 3.5f).coerceAtLeast(0f)
        if (overdriveTimer > 0f) overdriveTimer = (overdriveTimer - dt).coerceAtLeast(0f)
        if (fireballTimer > 0f) fireballTimer = (fireballTimer - dt).coerceAtLeast(0f)
        if (chronoTimer > 0f) chronoTimer = (chronoTimer - dt).coerceAtLeast(0f)
        if (tiltLockout > 0f) {
            tiltLockout = (tiltLockout - dt).coerceAtLeast(0f)
        } else if (tiltMeter > 0f) {
            tiltMeter = (tiltMeter - dt * 0.28f).coerceAtLeast(0f)
        }

        val maxComboWindow = 3.2f * (1f + 0.5f * stacks(RelicId.COMBO_CAPACITOR))
        if (comboTimer > 0f) {
            comboTimer = (comboTimer - dt).coerceAtLeast(0f)
            if (comboTimer <= 0f) {
                comboCount = 0
            }
        }

        // Rollover cooldowns
        val expiredRollovers = mutableListOf<Int>()
        rolloverCooldowns.forEach { (id, t) ->
            val next = t - dt
            if (next <= 0f) expiredRollovers += id else rolloverCooldowns[id] = next
        }
        expiredRollovers.forEach { rolloverCooldowns.remove(it) }

        // Bank reset timers
        val resetBanks = mutableListOf<Int>()
        bankResetTimers.forEach { (bankId, t) ->
            val next = t - dt
            if (next <= 0f) resetBanks += bankId else bankResetTimers[bankId] = next
        }
        resetBanks.forEach { bankId ->
            bankResetTimers.remove(bankId)
            for (i in dropTargets.indices) {
                if (dropTargets[i].bankId == bankId) {
                    dropTargets[i] = dropTargets[i].copy(isDown = false, flash = 0.7f)
                }
            }
        }

        // Update moving bumpers, boss shields, vortex spin, visual flashes
        for (i in bumpers.indices) {
            val b = bumpers[i]
            val nx = if (b.patrolAmplitudeX > 0f) {
                b.basePos.x + sin(tableTime * b.patrolSpeed + b.patrolPhase) * b.patrolAmplitudeX
            } else {
                b.basePos.x
            }
            bumpers[i] = b.copy(
                pos = Vec2(nx, b.basePos.y),
                flash = (b.flash - dt * 3.8f).coerceAtLeast(0f),
            )
        }
        for (i in dropTargets.indices) {
            if (dropTargets[i].flash > 0f) {
                dropTargets[i] = dropTargets[i].copy(flash = (dropTargets[i].flash - dt * 3.5f).coerceAtLeast(0f))
            }
        }
        for (i in rolloverLanes.indices) {
            if (rolloverLanes[i].flash > 0f) {
                rolloverLanes[i] = rolloverLanes[i].copy(flash = (rolloverLanes[i].flash - dt * 2.8f).coerceAtLeast(0f))
            }
        }
        for (i in slingshots.indices) {
            if (slingshots[i].flash > 0f) {
                slingshots[i] = slingshots[i].copy(flash = (slingshots[i].flash - dt * 4.5f).coerceAtLeast(0f))
            }
        }
        bossCore?.let { boss ->
            if (!boss.defeated) {
                bossCore = boss.copy(
                    shieldAngle = boss.shieldAngle + simDt * 1.45f,
                    flash = (boss.flash - dt * 4f).coerceAtLeast(0f),
                )
            }
        }
        vortexWell?.let { v ->
            vortexWell = v.copy(
                spinPhase = v.spinPhase + simDt * 3.8f,
                cooldown = (v.cooldown - dt).coerceAtLeast(0f),
            )
        }

        // Spawn collectible power-up orbs periodically during active play
        val hasLivePlayfieldBall = balls.any { !it.inShooterLane }
        if (hasLivePlayfieldBall && !floorCleared) {
            val orbRateMult = 1f + 0.45f * stacks(RelicId.GOLDEN_ORB)
            orbSpawnTimer -= dt * orbRateMult
            if (orbSpawnTimer <= 0f && powerOrbs.size < 2) {
                spawnTablePowerOrb()
                orbSpawnTimer = 13.5f
            }
        }
        for (i in powerOrbs.lastIndex downTo 0) {
            val orb = powerOrbs[i]
            val nextTtl = orb.ttl - dt
            if (nextTtl <= 0f) {
                powerOrbs.removeAt(i)
            } else {
                powerOrbs[i] = orb.copy(ttl = nextTtl, pulsePhase = orb.pulsePhase + dt * 5f)
            }
        }

        // Fixed physics sub-stepping (8 substeps prevent tunneling!)
        val subSteps = 8
        val subDt = simDt / subSteps
        val gravityDamp = (1f - 0.12f * stacks(RelicId.GRAVITY_DAMPENER)).coerceAtLeast(0.58f)
        val gravity = 94f * table.biome.gravityMultiplier * gravityDamp
        val magnetStacks = stacks(RelicId.MAGNETIC_SAVE)

        for (stepIdx in 0 until subSteps) {
            // Update flippers smoothly
            leftFlipper = stepFlipper(leftFlipper, subDt)
            rightFlipper = stepFlipper(rightFlipper, subDt)

            for (bi in balls.indices) {
                var ball = balls[bi]
                var vx = ball.vel.x
                var vy = ball.vel.y + gravity * subDt

                // Subtle magnetic updraft near drain if Magnetic Save relic owned
                if (magnetStacks > 0 && !ball.inShooterLane && ball.pos.y > 128f && vy > 18f) {
                    vy -= (18f + 12f * magnetStacks) * subDt
                }

                // Vortex gravity well pull & spiral slingshot
                vortexWell?.let { v ->
                    if (!ball.inShooterLane && v.cooldown <= 0f) {
                        val delta = v.pos - ball.pos
                        val dist = delta.length()
                        if (dist < v.radius && dist > 1.2f) {
                            val dir = delta.normalized()
                            vx += dir.x * 165f * subDt
                            vy += dir.y * 165f * subDt
                            if (dist < 4.5f) {
                                // Warp slingshot launch!
                                val launchAngle = (-PI * 0.25 - rng.nextDouble() * PI * 0.5).toFloat()
                                val speed = 115f
                                vx = cos(launchAngle) * speed
                                vy = sin(launchAngle) * speed
                                vortexWell = v.copy(cooldown = 1.6f)
                                val pts = awardScore(280, v.pos, ArcaneViolet, isBossTarget = false)
                                scoreDelta += pts
                                cues += SoundCue.POWER_ORB
                                hapticLight = true
                                spawnShockwave(v.pos, 18f, ArcaneViolet)
                                spawnParticles(v.pos, ArcaneViolet, 16, 65f)
                            }
                        }
                    }
                }

                // Air drag + max velocity clamp
                val drag = 1f - 0.06f * subDt
                vx *= drag
                vy *= drag
                val speed = hypot(vx, vy)
                val maxSpeed = 245f
                if (speed > maxSpeed) {
                    val s = maxSpeed / speed
                    vx *= s
                    vy *= s
                }

                var px = ball.pos.x + vx * subDt
                var py = ball.pos.y + vy * subDt
                var inShooter = ball.inShooterLane

                // Detect exit from shooter lane into main playfield
                if (inShooter && px < 87.2f && py < 35f) {
                    inShooter = false
                }

                // 1. Cabinet & rail wall collisions
                for (wall in table.walls) {
                    if (wall.isOneWayGate && inShooter) continue
                    val hit = resolveCircleSegment(px, py, vx, vy, ball.radius, wall.a, wall.b, wall.restitution)
                    if (hit != null) {
                        px = hit.px
                        py = hit.py
                        vx = hit.vx
                        vy = hit.vy
                    }
                }

                // 2. Slingshot triangles
                for (si in slingshots.indices) {
                    val sling = slingshots[si]
                    // Kick edge (hypotenuse facing playfield)
                    val kickHit = resolveCircleSegment(px, py, vx, vy, ball.radius, sling.kickEdgeStart, sling.kickEdgeEnd, 0.85f)
                    if (kickHit != null) {
                        px = kickHit.px
                        py = kickHit.py
                        val kickSpeed = 96f + 10f * stacks(RelicId.RICOCHET_FURY)
                        vx = sling.kickNormal.x * kickSpeed + (rng.nextFloat() - 0.5f) * 14f
                        vy = sling.kickNormal.y * kickSpeed - 12f
                        slingshots[si] = sling.copy(flash = 1.0f)

                        val furyStacks = stacks(RelicId.RICOCHET_FURY)
                        val basePts = 85 + furyStacks * 160
                        if (furyStacks > 0) comboCount += furyStacks
                        scoreDelta += awardScore(basePts, Vec2(px, py), AntiqueBrass)
                        cues += SoundCue.SLINGSHOT
                        hapticLight = true
                        screenShake = max(screenShake, 0.9f)
                        spawnParticles(Vec2(px, py), AntiqueBrass, 10, 52f)
                    }
                    // Back & bottom edges of slingshot
                    resolveCircleSegment(px, py, vx, vy, ball.radius, sling.a, sling.b, 0.65f)?.let {
                        px = it.px; py = it.py; vx = it.vx; vy = it.vy
                    }
                    resolveCircleSegment(px, py, vx, vy, ball.radius, sling.b, sling.c, 0.65f)?.let {
                        px = it.px; py = it.py; vx = it.vx; vy = it.vy
                    }
                }

                // 3. Bumpers
                for (idx in bumpers.indices) {
                    val bumper = bumpers[idx]
                    val dx = px - bumper.pos.x
                    val dy = py - bumper.pos.y
                    val dist = hypot(dx, dy)
                    val minDist = ball.radius + bumper.radius
                    if (dist < minDist && dist > 1e-4f) {
                        val nx = dx / dist
                        val ny = dy / dist
                        px = bumper.pos.x + nx * (minDist + 0.08f)
                        py = bumper.pos.y + ny * (minDist + 0.08f)
                        val outgoingSpeed = max(hypot(vx, vy) * 1.05f, bumper.kickSpeed)
                        vx = nx * outgoingSpeed
                        vy = ny * outgoingSpeed

                        bumpers[idx] = bumper.copy(flash = 1.0f)
                        bumpersHitThisFrame++
                        bumperHitCounter++

                        val pts = awardScore(bumper.points, bumper.pos, bumper.color)
                        scoreDelta += pts
                        cues += SoundCue.BUMPER
                        hapticLight = true
                        screenShake = max(screenShake, 1.35f)
                        spawnShockwave(bumper.pos, bumper.radius * 2.5f, bumper.color)
                        spawnParticles(Vec2(px, py), bumper.color, 12, 65f)

                        // Relic: Plasma Arc (chain lightning to nearest bumper)
                        val arcStacks = stacks(RelicId.PLASMA_ARC)
                        if (arcStacks > 0 && bumpers.size > 1) {
                            val nearest = bumpers
                                .withIndex()
                                .filter { it.index != idx }
                                .minByOrNull { (it.value.pos - bumper.pos).length() }
                            if (nearest != null) {
                                val targetB = nearest.value
                                bumpers[nearest.index] = targetB.copy(flash = 0.85f)
                                lightningArcs += LightningArc(bumper.pos, targetB.pos, PlasmaCyan, life = 0.22f)
                                val arcPoints = (targetB.points * (0.6f + (arcStacks - 1) * 0.4f)).toInt()
                                scoreDelta += awardScore(arcPoints, targetB.pos, PlasmaCyan, bumpCombo = false)
                                spawnParticles(targetB.pos, PlasmaCyan, 6, 42f)
                            }
                        }

                        // Relic: Bumper Nova (every 6th hit shocks entire table)
                        val novaStacks = stacks(RelicId.BUMPER_NOVA)
                        val novaPeriod = if (novaStacks >= 2) 4 else 6
                        if (novaStacks > 0 && bumperHitCounter % novaPeriod == 0) {
                            spawnShockwave(bumper.pos, 42f, NeonMagenta)
                            spawnFloatingText("BUMPER NOVA!", bumper.pos + Vec2(0f, -6f), NeonMagenta, isCrit = true)
                            screenShake = max(screenShake, 2.5f)
                            hapticHeavy = true
                            cues += SoundCue.CRIT
                            for (j in bumpers.indices) {
                                bumpers[j] = bumpers[j].copy(flash = 1.0f)
                                scoreDelta += awardScore(bumpers[j].points / 2, bumpers[j].pos, NeonMagenta, bumpCombo = false)
                            }
                            bossCore?.let { boss ->
                                if (!boss.defeated) {
                                    scoreDelta += damageBoss(boss, 1 + novaStacks, cues)
                                }
                            }
                        }

                        // Relic: Twin Prism (multiball every N bumper hits)
                        val prismStacks = stacks(RelicId.TWIN_PRISM)
                        if (prismStacks > 0) {
                            val threshold = (11 - prismStacks * 2).coerceAtLeast(5)
                            if (bumperHitCounter % threshold == 0 && balls.size < 4) {
                                spawnMultiballFromArch(cues)
                                hapticHeavy = true
                            }
                        }
                    }
                }

                // 4. Drop targets
                for (ti in dropTargets.indices) {
                    val target = dropTargets[ti]
                    if (target.isDown) continue
                    val hit = resolveCircleSegment(px, py, vx, vy, ball.radius, target.a, target.b, 0.82f)
                    if (hit != null) {
                        px = hit.px
                        py = hit.py
                        vx = hit.vx
                        vy = hit.vy
                        dropTargets[ti] = target.copy(isDown = true, flash = 1.0f)
                        val mid = Vec2((target.a.x + target.b.x) * 0.5f, (target.a.y + target.b.y) * 0.5f)
                        scoreDelta += awardScore(target.points, mid, target.color)
                        cues += SoundCue.TARGET
                        hapticLight = true
                        spawnParticles(mid, target.color, 10, 54f)

                        // Check if bank is completely cleared
                        val bankId = target.bankId
                        val bankComplete = dropTargets.filter { it.bankId == bankId }.all { it.isDown }
                        if (bankComplete) {
                            bankResetTimers[bankId] = 1.8f
                            val vampStacks = stacks(RelicId.VAMPIRIC_BANKS)
                            val bankBonus = 450 + vampStacks * 600
                            scoreDelta += awardScore(bankBonus, Vec2(46.5f, 82f), AcidEmerald)
                            if (vampStacks > 0 || stacks(RelicId.AEGIS_POST) > 0) {
                                aegisCharges = (aegisCharges + 1).coerceAtMost(9)
                                aegisFlash = 1.0f
                            }
                            spawnFloatingText("BANK CLEAR!", Vec2(46.5f, 75f), AcidEmerald, isCrit = true)
                            spawnShockwave(mid, 24f, AcidEmerald)
                            cues += SoundCue.BANK_CLEAR
                            hapticHeavy = true
                        }
                    }
                }

                // 5. Boss Core & Orbiting Shields
                bossCore?.let { boss ->
                    if (!boss.defeated) {
                        // Orbiting shield nodes
                        val shieldRadius = 3.0f
                        for (sIdx in 0 until boss.shieldCount) {
                            val angle = boss.shieldAngle + (2f * PI.toFloat() * sIdx / boss.shieldCount)
                            val sx = boss.center.x + cos(angle) * boss.shieldOrbitRadius
                            val sy = boss.center.y + sin(angle) * boss.shieldOrbitRadius
                            val dx = px - sx
                            val dy = py - sy
                            val dist = hypot(dx, dy)
                            val minD = ball.radius + shieldRadius
                            if (dist < minD && dist > 1e-4f) {
                                val nx = dx / dist
                                val ny = dy / dist
                                px = sx + nx * (minD + 0.08f)
                                py = sy + ny * (minD + 0.08f)
                                val outSpd = max(hypot(vx, vy), 92f)
                                vx = nx * outSpd
                                vy = ny * outSpd
                                scoreDelta += awardScore(120, Vec2(sx, sy), AntiqueBrass)
                                cues += SoundCue.BUMPER
                                hapticLight = true
                                spawnParticles(Vec2(sx, sy), AntiqueBrass, 8, 52f)
                            }
                        }

                        // Boss Core direct impact
                        val dx = px - boss.center.x
                        val dy = py - boss.center.y
                        val dist = hypot(dx, dy)
                        val minD = ball.radius + boss.radius
                        if (dist < minD && dist > 1e-4f) {
                            val nx = dx / dist
                            val ny = dy / dist
                            px = boss.center.x + nx * (minD + 0.1f)
                            py = boss.center.y + ny * (minD + 0.1f)
                            val outSpd = max(hypot(vx, vy) * 1.1f, 108f)
                            vx = nx * outSpd
                            vy = ny * outSpd

                            var dmg = 1
                            if (fireballTimer > 0f) dmg += 1
                            val breakerStacks = stacks(RelicId.BOSS_BREAKER)
                            if (breakerStacks > 0) dmg += breakerStacks
                            val critChance = 0.22f * stacks(RelicId.CRITICAL_EDGE)
                            if (critChance > 0f && rng.nextFloat() < critChance) dmg *= 2

                            scoreDelta += damageBoss(boss, dmg, cues)
                            screenShake = max(screenShake, 2.4f)
                            hapticHeavy = true
                            spawnParticles(Vec2(px, py), MoltenCoral, 18, 78f)
                        }
                    }
                }

                // 6. Aegis Center Post
                if (aegisCharges > 0 && !inShooter) {
                    val postPos = Vec2(ProceduralTableGenerator.CENTER_POST_X, ProceduralTableGenerator.CENTER_POST_Y)
                    val postRadius = 3.5f
                    val dx = px - postPos.x
                    val dy = py - postPos.y
                    val dist = hypot(dx, dy)
                    val minD = ball.radius + postRadius
                    if (dist < minD && dist > 1e-4f) {
                        val nx = dx / dist
                        val ny = dy / dist
                        px = postPos.x + nx * (minD + 0.1f)
                        py = postPos.y + ny * (minD + 0.1f)
                        vx = nx * 45f + (rng.nextFloat() - 0.5f) * 26f
                        vy = -96f
                        aegisCharges--
                        aegisFlash = 1.0f
                        cues += SoundCue.AEGIS_SAVE
                        hapticHeavy = true
                        spawnFloatingText("AEGIS SAVE!", postPos + Vec2(0f, -8f), AcidEmerald, isCrit = true)
                        spawnShockwave(postPos, 15f, AcidEmerald)
                        spawnParticles(postPos, AcidEmerald, 14, 60f)
                    }
                }

                // 7. Flippers (left and right rotating capsules)
                resolveFlipperCollision(px, py, vx, vy, ball.radius, leftFlipper)?.let {
                    px = it.px; py = it.py; vx = it.vx; vy = it.vy
                    if (abs(leftFlipper.angularVelocity) > 2f) {
                        hapticLight = true
                        spawnParticles(Vec2(px, py), AntiqueBrass, 6, 40f)
                    }
                }
                resolveFlipperCollision(px, py, vx, vy, ball.radius, rightFlipper)?.let {
                    px = it.px; py = it.py; vx = it.vx; vy = it.vy
                    if (abs(rightFlipper.angularVelocity) > 2f) {
                        hapticLight = true
                        spawnParticles(Vec2(px, py), AntiqueBrass, 6, 40f)
                    }
                }

                // 8. Top Rollover Lanes
                for (ri in rolloverLanes.indices) {
                    val lane = rolloverLanes[ri]
                    if ((Vec2(px, py) - lane.pos).length() < lane.radius + ball.radius * 0.5f &&
                        !rolloverCooldowns.containsKey(lane.id)
                    ) {
                        rolloverCooldowns[lane.id] = 0.85f
                        rolloverLanes[ri] = lane.copy(isLit = true, flash = 1.0f)
                        scoreDelta += awardScore(150, lane.pos, PlasmaCyan)
                        cues += SoundCue.ROLLOVER
                        if (rolloverLanes.all { it.isLit }) {
                            tableMultiplier = (tableMultiplier + 1).coerceAtMost(12)
                            rolloverLanes.indices.forEach { k ->
                                rolloverLanes[k] = rolloverLanes[k].copy(isLit = false, flash = 1.0f)
                            }
                            spawnFloatingText("TABLE ${tableMultiplier}X!", Vec2(46.5f, 34f), AntiqueBrass, isCrit = true)
                            spawnShockwave(Vec2(46.5f, 22f), 26f, AntiqueBrass)
                            cues += SoundCue.BANK_CLEAR
                            hapticHeavy = true
                        }
                    }
                }

                // 9. Collectible In-Table Power-Up Orbs
                for (oi in powerOrbs.lastIndex downTo 0) {
                    val orb = powerOrbs[oi]
                    if ((Vec2(px, py) - orb.pos).length() < orb.radius + ball.radius) {
                        powerOrbs.removeAt(oi)
                        val goldenBonus = 250 + stacks(RelicId.GOLDEN_ORB) * 450
                        scoreDelta += awardScore(goldenBonus, orb.pos, orb.type.color)
                        cues += SoundCue.POWER_ORB
                        hapticHeavy = true
                        spawnShockwave(orb.pos, 22f, orb.type.color)
                        spawnParticles(orb.pos, orb.type.color, 18, 72f)
                        spawnFloatingText(orb.type.label, orb.pos + Vec2(0f, -5f), orb.type.color, isCrit = true)
                        when (orb.type) {
                            PowerOrbType.MULTIBALL -> if (balls.size < 4) spawnMultiballFromArch(cues)
                            PowerOrbType.FIREBALL -> fireballTimer = max(fireballTimer, 10f)
                            PowerOrbType.AEGIS_SHIELD -> {
                                aegisCharges = (aegisCharges + 2).coerceAtMost(9)
                                aegisFlash = 1.0f
                            }
                            PowerOrbType.OVERDRIVE -> overdriveTimer = max(overdriveTimer, 9f)
                            PowerOrbType.CHRONO -> chronoTimer = max(chronoTimer, 8f)
                        }
                    }
                }

                // Clamp within outer bounds defensively
                px = px.coerceIn(4f + ball.radius, 96f - ball.radius)
                py = py.coerceAtLeast(4f + ball.radius)

                // Anti-stuck safeguard for playfield balls
                val nextStuck = if (!inShooter && hypot(vx, vy) < 6f) {
                    ball.stuckTimer + subDt
                } else {
                    0f
                }
                if (nextStuck > 1.6f) {
                    vx += (rng.nextFloat() - 0.5f) * 35f
                    vy -= 48f
                }

                balls[bi] = ball.copy(
                    pos = Vec2(px, py),
                    vel = Vec2(vx, vy),
                    inShooterLane = inShooter,
                    stuckTimer = if (nextStuck > 1.6f) 0f else nextStuck,
                    isFireball = fireballTimer > 0f,
                )
            }

            // 10. Ball-vs-Ball elastic collisions during Multiball
            for (i in 0 until balls.size) {
                for (j in i + 1 until balls.size) {
                    val b1 = balls[i]
                    val b2 = balls[j]
                    val dx = b2.pos.x - b1.pos.x
                    val dy = b2.pos.y - b1.pos.y
                    val dist = hypot(dx, dy)
                    val minDist = b1.radius + b2.radius
                    if (dist < minDist && dist > 1e-4f) {
                        val nx = dx / dist
                        val ny = dy / dist
                        val overlap = (minDist - dist) * 0.52f
                        val p1 = Vec2(b1.pos.x - nx * overlap, b1.pos.y - ny * overlap)
                        val p2 = Vec2(b2.pos.x + nx * overlap, b2.pos.y + ny * overlap)
                        val rvx = b2.vel.x - b1.vel.x
                        val rvy = b2.vel.y - b1.vel.y
                        val velAlongNormal = rvx * nx + rvy * ny
                        if (velAlongNormal < 0f) {
                            val impulse = -1.85f * velAlongNormal * 0.5f
                            balls[i] = b1.copy(pos = p1, vel = Vec2(b1.vel.x - impulse * nx, b1.vel.y - impulse * ny))
                            balls[j] = b2.copy(pos = p2, vel = Vec2(b2.vel.x + impulse * nx, b2.vel.y + impulse * ny))
                        } else {
                            balls[i] = b1.copy(pos = p1)
                            balls[j] = b2.copy(pos = p2)
                        }
                    }
                }
            }
        }

        // Update ball trails & check drains
        for (i in balls.lastIndex downTo 0) {
            val b = balls[i]
            val nextTrail = (b.trail + b.pos).takeLast(11)
            if (b.pos.y > ProceduralTableGenerator.DRAIN_Y) {
                balls.removeAt(i)
                if (balls.isEmpty()) {
                    if (phoenixCharges > 0) {
                        phoenixCharges--
                        fireballTimer = max(fireballTimer, 7f)
                        balls += Ball(
                            id = nextBallId++,
                            pos = Vec2(46.5f, 128f),
                            vel = Vec2((rng.nextFloat() - 0.5f) * 32f, -135f),
                            inShooterLane = false,
                            isFireball = true,
                        )
                        spawnFloatingText("PHOENIX REVIVE!", Vec2(46.5f, 118f), MoltenCoral, isCrit = true)
                        spawnShockwave(Vec2(46.5f, 130f), 32f, MoltenCoral)
                        spawnParticles(Vec2(46.5f, 130f), MoltenCoral, 26, 88f)
                        cues += SoundCue.MULTIBALL
                        hapticHeavy = true
                        screenShake = max(screenShake, 2.8f)
                    } else {
                        ballLost = true
                        comboCount = 0
                        comboTimer = 0f
                        cues += SoundCue.DRAIN
                        hapticHeavy = true
                    }
                }
            } else {
                balls[i] = b.copy(trail = nextTrail)
            }
        }

        // Update VFX (particles, shockwaves, floating scores, lightning arcs)
        updateVfx(dt)

        // Floor clear check (Target Score reached OR Boss Core defeated!)
        floorScore += scoreDelta
        val bossDone = bossCore?.defeated == true
        val scoreReached = !table.isBossFloor && floorScore >= table.targetScore
        if (!floorCleared && (bossDone || scoreReached)) {
            floorCleared = true
            cues += SoundCue.FLOOR_CLEAR
            hapticHeavy = true
            spawnShockwave(Vec2(46.5f, 75f), 58f, AntiqueBrass)
            spawnParticles(Vec2(46.5f, 75f), AntiqueBrass, 34, 95f)
        }

        val comboRatio = if (maxComboWindow > 0f) (comboTimer / maxComboWindow).coerceIn(0f, 1f) else 0f

        return StepResult(
            snapshot = buildSnapshot(),
            scoreDelta = scoreDelta,
            comboCount = comboCount,
            comboTimerRatio = comboRatio,
            tableMultiplier = tableMultiplier,
            floorCleared = floorCleared,
            ballLost = ballLost,
            soundCues = cues.distinct(),
            hapticHeavy = hapticHeavy,
            hapticLight = hapticLight,
            bossHp = bossCore?.hp ?: 0,
            bossMaxHp = bossCore?.maxHp ?: 0,
            totalBumpersHitDelta = bumpersHitThisFrame,
        )
    }

    private fun damageBoss(boss: BossCore, damage: Int, cues: MutableList<SoundCue>): Long {
        val nextHp = (boss.hp - damage).coerceAtLeast(0)
        val defeated = nextHp == 0
        bossCore = boss.copy(hp = nextHp, flash = 1.0f, defeated = defeated)
        return if (defeated) {
            cues += SoundCue.BOSS_DEFEAT
            spawnFloatingText("CORE SHATTERED!", boss.center, AntiqueBrass, isCrit = true)
            spawnShockwave(boss.center, 52f, MoltenCoral)
            spawnParticles(boss.center, MoltenCoral, 36, 110f)
            awardScore(1500 + table.floorNumber * 350, boss.center, AntiqueBrass, isBossTarget = true)
        } else {
            cues += SoundCue.BOSS_HIT
            spawnFloatingText("-$damage HP", boss.center + Vec2(0f, -10f), MoltenCoral, isCrit = damage >= 2)
            spawnShockwave(boss.center, 20f, MoltenCoral)
            val breakerBonus = if (stacks(RelicId.BOSS_BREAKER) > 0) 2 else 1
            awardScore(240 * breakerBonus, boss.center, MoltenCoral, isBossTarget = true)
        }
    }

    private fun spawnMultiballFromArch(cues: MutableList<SoundCue>) {
        balls += Ball(
            id = nextBallId++,
            pos = Vec2(46.5f + (rng.nextFloat() - 0.5f) * 14f, 18f),
            vel = Vec2((rng.nextFloat() - 0.5f) * 58f, 35f),
            inShooterLane = false,
            isFireball = fireballTimer > 0f,
        )
        cues += SoundCue.MULTIBALL
        spawnFloatingText("MULTIBALL!", Vec2(46.5f, 30f), PlasmaCyan, isCrit = true)
        spawnShockwave(Vec2(46.5f, 22f), 26f, PlasmaCyan)
        spawnParticles(Vec2(46.5f, 22f), PlasmaCyan, 20, 74f)
    }

    private fun spawnTablePowerOrb() {
        val candidateSpots = listOf(
            Vec2(24f, 94f),
            Vec2(69f, 94f),
            Vec2(46.5f, 102f),
            Vec2(32f, 38f),
            Vec2(61f, 38f),
        )
        val spot = candidateSpots
            .filter { cand ->
                powerOrbs.none { (it.pos - cand).length() < 12f } &&
                    bumpers.none { (it.pos - cand).length() < it.radius + 7f }
            }
            .randomOrNull(rng) ?: Vec2(46.5f, 102f)

        val orbType = PowerOrbType.entries[rng.nextInt(PowerOrbType.entries.size)]
        powerOrbs += TablePowerOrb(
            id = nextOrbId++,
            pos = spot,
            type = orbType,
            ttl = 14f,
        )
        spawnShockwave(spot, 14f, orbType.color)
    }

    private fun awardScore(
        basePoints: Int,
        pos: Vec2,
        color: Color,
        bumpCombo: Boolean = true,
        isBossTarget: Boolean = false,
    ): Long {
        if (bumpCombo) {
            comboCount++
            comboTimer = 3.2f * (1f + 0.5f * stacks(RelicId.COMBO_CAPACITOR))
        }
        val maxComboMult = 4 + 2 * stacks(RelicId.COMBO_CAPACITOR)
        val comboMult = (1 + comboCount / 4).coerceAtMost(maxComboMult)
        var totalMult = tableMultiplier * comboMult
        if (overdriveTimer > 0f) totalMult *= 2
        if (fireballTimer > 0f) totalMult *= 2

        val critChance = 0.22f * stacks(RelicId.CRITICAL_EDGE)
        val isCrit = !isBossTarget && critChance > 0f && rng.nextFloat() < critChance
        if (isCrit) totalMult *= 3

        val finalPoints = (basePoints.toLong() * totalMult).coerceAtLeast(10L)
        if (floatingScores.size < 20) {
            val label = if (isCrit) "CRIT +$finalPoints" else "+$finalPoints"
            floatingScores += FloatingScore(
                text = label,
                pos = pos + Vec2((rng.nextFloat() - 0.5f) * 4f, -3f),
                color = if (isCrit) MoltenCoral else color,
                life = if (isCrit) 0.95f else 0.72f,
                maxLife = if (isCrit) 0.95f else 0.72f,
                isCritical = isCrit,
            )
        }
        return finalPoints
    }

    private fun resetPerFloorState() {
        val aegisStacks = stacks(RelicId.AEGIS_POST)
        aegisCharges = if (aegisStacks > 0) 3 + (aegisStacks - 1) * 2 else 0
        phoenixCharges = stacks(RelicId.PHOENIX_CORE)
        bumperHitCounter = 0
        orbSpawnTimer = 5.5f
    }

    private fun spawnShooterBall() {
        balls += Ball(
            id = nextBallId++,
            pos = Vec2(ProceduralTableGenerator.SHOOTER_LANE_X, ProceduralTableGenerator.SHOOTER_LANE_REST_Y),
            vel = Vec2(0f, 0f),
            inShooterLane = true,
        )
    }

    private fun buildLeftFlipper(): Flipper {
        val titanStacks = stacks(RelicId.TITAN_FLIPPERS)
        val length = (18.6f * (1f + 0.09f * titanStacks)).coerceAtMost(22.0f)
        return Flipper(
            isLeft = true,
            pivot = Vec2(ProceduralTableGenerator.LEFT_FLIPPER_PIVOT_X, ProceduralTableGenerator.FLIPPER_PIVOT_Y),
            length = length,
            restAngleRad = (27.0 * PI / 180.0).toFloat(),
            activeAngleRad = (-31.0 * PI / 180.0).toFloat(),
        )
    }

    private fun buildRightFlipper(): Flipper {
        val titanStacks = stacks(RelicId.TITAN_FLIPPERS)
        val length = (18.6f * (1f + 0.09f * titanStacks)).coerceAtMost(22.0f)
        return Flipper(
            isLeft = false,
            pivot = Vec2(ProceduralTableGenerator.RIGHT_FLIPPER_PIVOT_X, ProceduralTableGenerator.FLIPPER_PIVOT_Y),
            length = length,
            restAngleRad = (153.0 * PI / 180.0).toFloat(),
            activeAngleRad = (211.0 * PI / 180.0).toFloat(),
        )
    }

    private fun stepFlipper(f: Flipper, dt: Float): Flipper {
        val target = if (f.isPressed) f.activeAngleRad else f.restAngleRad
        val titanBoost = 1f + 0.14f * stacks(RelicId.TITAN_FLIPPERS)
        val speed = if (f.isPressed) 20f * titanBoost else 13f
        val diff = target - f.currentAngleRad
        val maxStep = speed * dt
        val nextAngle = if (abs(diff) <= maxStep) {
            target
        } else {
            f.currentAngleRad + if (diff > 0f) maxStep else -maxStep
        }
        val omega = if (dt > 1e-5f) (nextAngle - f.currentAngleRad) / dt else 0f
        return f.copy(currentAngleRad = nextAngle, angularVelocity = omega)
    }

    private data class CollisionFix(val px: Float, val py: Float, val vx: Float, val vy: Float)

    private fun resolveCircleSegment(
        px: Float,
        py: Float,
        vx: Float,
        vy: Float,
        radius: Float,
        a: Vec2,
        b: Vec2,
        restitution: Float,
    ): CollisionFix? {
        val abx = b.x - a.x
        val aby = b.y - a.y
        val lenSq = abx * abx + aby * aby
        if (lenSq < 1e-6f) return null
        val t = (((px - a.x) * abx + (py - a.y) * aby) / lenSq).coerceIn(0f, 1f)
        val closestX = a.x + abx * t
        val closestY = a.y + aby * t
        val dx = px - closestX
        val dy = py - closestY
        val dist = hypot(dx, dy)
        if (dist >= radius || dist < 1e-5f) return null

        val nx = dx / dist
        val ny = dy / dist
        val nPx = closestX + nx * (radius + 0.04f)
        val nPy = closestY + ny * (radius + 0.04f)

        val vn = vx * nx + vy * ny
        if (vn >= 0f) return CollisionFix(nPx, nPy, vx, vy)

        val j = -(1f + restitution) * vn
        val nVx = vx + j * nx
        val nVy = vy + j * ny
        return CollisionFix(nPx, nPy, nVx, nVy)
    }

    private fun resolveFlipperCollision(
        px: Float,
        py: Float,
        vx: Float,
        vy: Float,
        ballRadius: Float,
        f: Flipper,
    ): CollisionFix? {
        val tip = f.tip()
        val abx = tip.x - f.pivot.x
        val aby = tip.y - f.pivot.y
        val lenSq = abx * abx + aby * aby
        if (lenSq < 1e-5f) return null

        val t = (((px - f.pivot.x) * abx + (py - f.pivot.y) * aby) / lenSq).coerceIn(0f, 1f)
        val closestX = f.pivot.x + abx * t
        val closestY = f.pivot.y + aby * t
        val thickness = f.baseThickness + (f.tipThickness - f.baseThickness) * t
        val minDist = ballRadius + thickness

        val dx = px - closestX
        val dy = py - closestY
        val dist = hypot(dx, dy)
        if (dist >= minDist || dist < 1e-5f) return null

        val nx = dx / dist
        val ny = dy / dist
        val nPx = closestX + nx * (minDist + 0.08f)
        val nPy = closestY + ny * (minDist + 0.08f)

        // Surface velocity from flipper angular rotation at contact radius r
        val rx = closestX - f.pivot.x
        val ry = closestY - f.pivot.y
        val surfVx = -f.angularVelocity * ry
        val surfVy = f.angularVelocity * rx

        val relVx = vx - surfVx
        val relVy = vy - surfVy
        val relVn = relVx * nx + relVy * ny

        if (relVn >= 0f) {
            return CollisionFix(nPx, nPy, vx, vy)
        }

        val restitution = 0.58f
        val impulse = -(1f + restitution) * relVn
        var nVx = vx + impulse * nx
        var nVy = vy + impulse * ny

        // Crisp upward snap boost when flipper is actively swinging upward
        val swingingUp = (f.isLeft && f.angularVelocity < -1.5f) || (!f.isLeft && f.angularVelocity > 1.5f)
        if (swingingUp) {
            val leverage = 0.55f + 0.65f * t
            val titanBoost = 1f + 0.14f * stacks(RelicId.TITAN_FLIPPERS)
            val snapSpeed = (118f + 56f * leverage) * titanBoost
            nVx += nx * snapSpeed * 0.42f + (if (f.isLeft) (t - 0.45f) * 32f else (0.45f - t) * 32f)
            nVy = min(nVy - snapSpeed * 0.48f, -snapSpeed * 0.72f)
        }

        return CollisionFix(nPx, nPy, nVx, nVy)
    }

    private fun spawnParticles(origin: Vec2, color: Color, count: Int, speed: Float) {
        if (particles.size > 110) return
        repeat(count) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val spd = speed * (0.35f + rng.nextFloat() * 0.85f)
            val life = 0.25f + rng.nextFloat() * 0.35f
            particles += Particle(
                pos = origin,
                vel = Vec2(cos(angle) * spd, sin(angle) * spd),
                color = color,
                size = 1.0f + rng.nextFloat() * 1.4f,
                life = life,
                maxLife = life,
            )
        }
    }

    private fun spawnShockwave(origin: Vec2, maxRadius: Float, color: Color) {
        if (shockwaves.size > 14) return
        shockwaves += Shockwave(
            pos = origin,
            currentRadius = 2.5f,
            maxRadius = maxRadius,
            color = color,
            life = 0.36f,
            maxLife = 0.36f,
        )
    }

    private fun spawnFloatingText(text: String, pos: Vec2, color: Color, isCrit: Boolean = false) {
        floatingScores += FloatingScore(
            text = text,
            pos = pos,
            color = color,
            life = if (isCrit) 1.05f else 0.75f,
            maxLife = if (isCrit) 1.05f else 0.75f,
            isCritical = isCrit,
        )
    }

    private fun updateVfx(dt: Float) {
        for (i in particles.lastIndex downTo 0) {
            val p = particles[i]
            val nextLife = p.life - dt
            if (nextLife <= 0f) {
                particles.removeAt(i)
            } else {
                particles[i] = p.copy(
                    pos = p.pos + p.vel * dt,
                    vel = p.vel * (1f - 2.6f * dt),
                    life = nextLife,
                )
            }
        }
        for (i in shockwaves.lastIndex downTo 0) {
            val s = shockwaves[i]
            val nextLife = s.life - dt
            if (nextLife <= 0f) {
                shockwaves.removeAt(i)
            } else {
                val progress = 1f - (nextLife / s.maxLife)
                shockwaves[i] = s.copy(
                    currentRadius = 2.5f + (s.maxRadius - 2.5f) * progress,
                    life = nextLife,
                )
            }
        }
        for (i in floatingScores.lastIndex downTo 0) {
            val f = floatingScores[i]
            val nextLife = f.life - dt
            if (nextLife <= 0f) {
                floatingScores.removeAt(i)
            } else {
                floatingScores[i] = f.copy(
                    pos = f.pos + Vec2(0f, -15f * dt),
                    life = nextLife,
                )
            }
        }
        for (i in lightningArcs.lastIndex downTo 0) {
            val a = lightningArcs[i]
            val nextLife = a.life - dt
            if (nextLife <= 0f) {
                lightningArcs.removeAt(i)
            } else {
                lightningArcs[i] = a.copy(life = nextLife)
            }
        }
    }

    private fun stacks(id: RelicId): Int = relicStacks[id] ?: 0

    private fun buildSnapshot(): PlayfieldSnapshot = PlayfieldSnapshot(
        table = table,
        balls = balls.toList(),
        leftFlipper = leftFlipper,
        rightFlipper = rightFlipper,
        bumpers = bumpers.toList(),
        dropTargets = dropTargets.toList(),
        rolloverLanes = rolloverLanes.toList(),
        slingshots = slingshots.toList(),
        bossCore = bossCore,
        vortexWell = vortexWell,
        powerOrbs = powerOrbs.toList(),
        particles = particles.toList(),
        shockwaves = shockwaves.toList(),
        floatingScores = floatingScores.toList(),
        lightningArcs = lightningArcs.toList(),
        aegisCharges = aegisCharges,
        aegisFlash = aegisFlash,
        plungerCharge = plungerCharge,
        screenShake = screenShake,
        overdriveTimer = overdriveTimer,
        fireballTimer = fireballTimer,
        chronoTimer = chronoTimer,
        tiltMeter = tiltMeter,
        tiltLockout = tiltLockout,
        tableTime = tableTime,
        ballWaitingInShooter = balls.any { it.inShooterLane },
    )
}
