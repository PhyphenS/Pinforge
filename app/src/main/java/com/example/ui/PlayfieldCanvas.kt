package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.engine.PlayfieldSnapshot
import com.example.engine.ProceduralTableGenerator
import com.example.model.BoardBackground
import com.example.model.BumperKind
import com.example.model.Flipper
import com.example.model.PowerOrbType
import com.example.model.Vec2
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.ArcaneViolet
import com.example.ui.theme.BrightBrass
import com.example.ui.theme.DeepBrass
import com.example.ui.theme.MoltenCoral
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun PlayfieldCanvas(
    snapshot: PlayfieldSnapshot,
    boardBackground: BoardBackground,
    onLeftFlipperChanged: (Boolean) -> Unit,
    onRightFlipperChanged: (Boolean) -> Unit,
    onQuickLaunch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bgDrawableRes = boardBackground.resolveDrawableForBiome(snapshot.table.biome)
    val bgBitmap: ImageBitmap? = remember(bgDrawableRes) {
        bgDrawableRes?.let { resId ->
            runCatching { ImageBitmap.imageResource(context.resources, resId) }.getOrNull()
        }
    }

    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var prevLeft = false
                    var prevRight = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val widthPx = size.width.toFloat().coerceAtLeast(1f)
                        val heightPx = size.height.toFloat().coerceAtLeast(1f)
                        var leftActive = false
                        var rightActive = false

                        for (change in event.changes) {
                            if (change.pressed) {
                                val nx = change.position.x / widthPx
                                val ny = change.position.y / heightPx
                                // Tapping bottom-right shooter area launches waiting ball
                                if (nx > 0.84f && ny > 0.55f && change.previousPressed.not()) {
                                    onQuickLaunch()
                                } else if (nx < 0.5f) {
                                    leftActive = true
                                } else {
                                    rightActive = true
                                }
                            }
                        }

                        if (leftActive != prevLeft) {
                            prevLeft = leftActive
                            onLeftFlipperChanged(leftActive)
                        }
                        if (rightActive != prevRight) {
                            prevRight = rightActive
                            onRightFlipperChanged(rightActive)
                        }
                    }
                }
            },
    ) {
        val worldW = ProceduralTableGenerator.WORLD_WIDTH
        val worldH = ProceduralTableGenerator.WORLD_HEIGHT
        val scale = min(size.width / worldW, size.height / worldH)
        val tablePixelW = worldW * scale
        val tablePixelH = worldH * scale

        val shakeX = if (snapshot.screenShake > 0.05f) {
            sin(snapshot.tableTime * 95f) * snapshot.screenShake * scale * 0.5f
        } else {
            0f
        }
        val shakeY = if (snapshot.screenShake > 0.05f) {
            cos(snapshot.tableTime * 112f) * snapshot.screenShake * scale * 0.5f
        } else {
            0f
        }

        val originX = (size.width - tablePixelW) * 0.5f + shakeX
        val originY = (size.height - tablePixelH) * 0.5f + shakeY

        fun toScreen(v: Vec2): Offset = Offset(originX + v.x * scale, originY + v.y * scale)
        fun toScreen(x: Float, y: Float): Offset = Offset(originX + x * scale, originY + y * scale)

        val biome = snapshot.table.biome

        // 1. Cabinet Playfield Deck Backdrop
        val deckRectTopLeft = Offset(originX + 2f * scale, originY + 2f * scale)
        val deckRectSize = Size(96f * scale, 162f * scale)
        val deckCorner = CornerRadius(14f * scale, 14f * scale)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    biome.surfaceTint,
                    ObsidianVoid,
                    biome.surfaceTint.copy(alpha = 0.85f),
                ),
                startY = deckRectTopLeft.y,
                endY = deckRectTopLeft.y + deckRectSize.height,
            ),
            topLeft = deckRectTopLeft,
            size = deckRectSize,
            cornerRadius = deckCorner,
        )

        if (bgBitmap != null) {
            val clipDeckPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(deckRectTopLeft, deckRectSize),
                        cornerRadius = deckCorner,
                    ),
                )
            }
            clipPath(clipDeckPath) {
                drawImage(
                    image = bgBitmap,
                    dstOffset = IntOffset(deckRectTopLeft.x.toInt(), deckRectTopLeft.y.toInt()),
                    dstSize = IntSize(deckRectSize.width.toInt().coerceAtLeast(1), deckRectSize.height.toInt().coerceAtLeast(1)),
                    alpha = 0.56f,
                )
                // Dark radial/vertical contrast scrim so balls, bumpers & brass rails stay razor-sharp
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.42f),
                            biome.surfaceTint.copy(alpha = 0.24f),
                            ObsidianVoid.copy(alpha = 0.52f),
                        ),
                        startY = deckRectTopLeft.y,
                        endY = deckRectTopLeft.y + deckRectSize.height,
                    ),
                    topLeft = deckRectTopLeft,
                    size = deckRectSize,
                )
            }
        } else {
            // Subtle geometric arcane inlay grid for Clean Grid mode
            val gridColor = biome.primaryColor.copy(alpha = 0.08f)
            for (gx in 12..84 step 12) {
                drawLine(
                    color = gridColor,
                    start = toScreen(gx.toFloat(), 16f),
                    end = toScreen(gx.toFloat(), 154f),
                    strokeWidth = 0.25f * scale,
                )
            }
            for (gy in 24..148 step 14) {
                drawLine(
                    color = gridColor,
                    start = toScreen(6f, gy.toFloat()),
                    end = toScreen(87f, gy.toFloat()),
                    strokeWidth = 0.25f * scale,
                )
            }

            // Center decorative filigree compass circle
            drawCircle(
                color = AntiqueBrass.copy(alpha = 0.1f),
                radius = 22f * scale,
                center = toScreen(46.5f, 76f),
                style = Stroke(width = 0.5f * scale),
            )
            drawCircle(
                color = biome.primaryColor.copy(alpha = 0.09f),
                radius = 14f * scale,
                center = toScreen(46.5f, 76f),
                style = Stroke(width = 0.35f * scale),
            )
        }

        // Active global aura glow for Overdrive / Fireball / Chrono
        if (snapshot.overdriveTimer > 0f || snapshot.fireballTimer > 0f || snapshot.chronoTimer > 0f) {
            val auraColor = when {
                snapshot.fireballTimer > 0f -> MoltenCoral
                snapshot.overdriveTimer > 0f -> NeonMagenta
                else -> ArcaneViolet
            }
            val pulse = 0.14f + 0.08f * sin(snapshot.tableTime * 8f)
            drawRoundRect(
                color = auraColor.copy(alpha = pulse),
                topLeft = deckRectTopLeft,
                size = deckRectSize,
                cornerRadius = CornerRadius(14f * scale, 14f * scale),
                style = Stroke(width = 1.6f * scale),
            )
        }

        // 2. Vortex Gravity Well
        snapshot.vortexWell?.let { vortex ->
            val vc = toScreen(vortex.pos)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ArcaneViolet.copy(alpha = 0.45f),
                        NeonMagenta.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = vc,
                    radius = vortex.radius * scale,
                ),
                radius = vortex.radius * scale,
                center = vc,
            )
            for (ring in 0..2) {
                val r = (4f + ring * 3.4f) * scale
                val startDeg = ((vortex.spinPhase * 57.3f) + ring * 120f) % 360f
                drawArc(
                    color = if (ring % 2 == 0) ArcaneViolet else NeonMagenta,
                    startAngle = startDeg,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(vc.x - r, vc.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 0.7f * scale, cap = StrokeCap.Round),
                )
            }
        }

        // 3. Top Rollover Lanes (F - R - G)
        for (lane in snapshot.rolloverLanes) {
            val lc = toScreen(lane.pos)
            val laneColor = if (lane.isLit) BrightBrass else biome.primaryColor.copy(alpha = 0.35f)
            if (lane.isLit || lane.flash > 0f) {
                drawCircle(
                    color = BrightBrass.copy(alpha = 0.25f + lane.flash * 0.35f),
                    radius = lane.radius * 1.45f * scale,
                    center = lc,
                )
            }
            drawCircle(
                color = laneColor,
                radius = lane.radius * 0.9f * scale,
                center = lc,
                style = Stroke(width = 0.75f * scale),
            )
            drawIntoCanvas { canvas ->
                labelPaint.color = if (lane.isLit) BrightBrass.toArgb() else Color(0xFF93A5C9).toArgb()
                labelPaint.textSize = 3.5f * scale
                canvas.nativeCanvas.drawText(lane.label, lc.x, lc.y + 1.25f * scale, labelPaint)
            }
        }

        // 4. Cabinet Walls & Brushed Brass Rails
        for (wall in snapshot.table.walls) {
            val p1 = toScreen(wall.a)
            val p2 = toScreen(wall.b)
            if (wall.isOneWayGate) {
                drawLine(
                    color = PlasmaCyan.copy(alpha = 0.45f),
                    start = p1,
                    end = p2,
                    strokeWidth = 0.9f * scale,
                    cap = StrokeCap.Round,
                )
            } else {
                drawLine(
                    color = DeepBrass,
                    start = p1,
                    end = p2,
                    strokeWidth = 2.0f * scale,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = AntiqueBrass,
                    start = p1,
                    end = p2,
                    strokeWidth = 1.0f * scale,
                    cap = StrokeCap.Round,
                )
            }
        }

        // 5. Plunger Spring in Shooter Lane
        val plungerTopY = 151.5f + snapshot.plungerCharge * 4.8f
        val plungerBottomY = 157.8f
        val shooterX = ProceduralTableGenerator.SHOOTER_LANE_X
        drawLine(
            color = AntiqueBrass,
            start = toScreen(shooterX, plungerTopY),
            end = toScreen(shooterX, plungerBottomY),
            strokeWidth = 2.4f * scale,
            cap = StrokeCap.Butt,
        )
        drawLine(
            color = if (snapshot.plungerCharge > 0.05f) MoltenCoral else BrightBrass,
            start = toScreen(shooterX - 2.4f, plungerTopY),
            end = toScreen(shooterX + 2.4f, plungerTopY),
            strokeWidth = 1.4f * scale,
            cap = StrokeCap.Round,
        )
        // Shooter launch cue chevrons when ball waits
        if (snapshot.ballWaitingInShooter) {
            val blink = 0.35f + 0.55f * (0.5f + 0.5f * sin(snapshot.tableTime * 7f))
            for (k in 0..2) {
                val cy = 128f - k * 8f
                val path = Path().apply {
                    moveTo(originX + (shooterX - 1.8f) * scale, originY + (cy + 2f) * scale)
                    lineTo(originX + shooterX * scale, originY + cy * scale)
                    lineTo(originX + (shooterX + 1.8f) * scale, originY + (cy + 2f) * scale)
                }
                drawPath(
                    path = path,
                    color = PlasmaCyan.copy(alpha = blink),
                    style = Stroke(width = 0.7f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }

        // 6. Slingshots
        for (sling in snapshot.slingshots) {
            val path = Path().apply {
                val pa = toScreen(sling.a)
                val pb = toScreen(sling.b)
                val pc = toScreen(sling.c)
                moveTo(pa.x, pa.y)
                lineTo(pb.x, pb.y)
                lineTo(pc.x, pc.y)
                close()
            }
            val glowAlpha = 0.2f + sling.flash * 0.55f
            drawPath(path = path, color = biome.secondaryColor.copy(alpha = glowAlpha))
            drawPath(
                path = path,
                color = if (sling.flash > 0.2f) Color.White else AntiqueBrass,
                style = Stroke(width = 1.0f * scale, join = StrokeJoin.Round),
            )
            // Illuminated kick edge
            drawLine(
                color = if (sling.flash > 0.1f) Color.White else PlasmaCyan,
                start = toScreen(sling.kickEdgeStart),
                end = toScreen(sling.kickEdgeEnd),
                strokeWidth = (1.3f + sling.flash * 0.9f) * scale,
                cap = StrokeCap.Round,
            )
        }

        // 7. Drop Targets
        for (target in snapshot.dropTargets) {
            val p1 = toScreen(target.a)
            val p2 = toScreen(target.b)
            if (target.isDown) {
                drawLine(
                    color = target.color.copy(alpha = 0.2f),
                    start = p1,
                    end = p2,
                    strokeWidth = 1.1f * scale,
                    cap = StrokeCap.Round,
                )
            } else {
                drawLine(
                    color = target.color.copy(alpha = 0.4f),
                    start = p1,
                    end = p2,
                    strokeWidth = 3.2f * scale,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = if (target.flash > 0.2f) Color.White else target.color,
                    start = p1,
                    end = p2,
                    strokeWidth = 1.5f * scale,
                    cap = StrokeCap.Round,
                )
            }
        }

        // 8. Bumpers
        for (bumper in snapshot.bumpers) {
            val bc = toScreen(bumper.pos)
            val popScale = 1f + bumper.flash * 0.16f
            val r = bumper.radius * scale * popScale

            // Patrol rail hint for moving bumpers
            if (bumper.patrolAmplitudeX > 0f) {
                drawLine(
                    color = bumper.color.copy(alpha = 0.22f),
                    start = toScreen(bumper.basePos.x - bumper.patrolAmplitudeX, bumper.basePos.y),
                    end = toScreen(bumper.basePos.x + bumper.patrolAmplitudeX, bumper.basePos.y),
                    strokeWidth = 0.55f * scale,
                    cap = StrokeCap.Round,
                )
            }

            // Outer glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        bumper.color.copy(alpha = 0.42f + bumper.flash * 0.45f),
                        Color.Transparent,
                    ),
                    center = bc,
                    radius = r * 1.75f,
                ),
                radius = r * 1.75f,
                center = bc,
            )

            if (bumper.kind == BumperKind.HEX_HIGH_VALUE) {
                drawHexagon(
                    center = bc,
                    radius = r,
                    fillColor = ObsidianVoid.copy(alpha = 0.88f),
                    strokeColor = if (bumper.flash > 0.3f) Color.White else bumper.color,
                    strokeWidth = 1.25f * scale,
                )
                drawHexagon(
                    center = bc,
                    radius = r * 0.56f,
                    fillColor = bumper.color.copy(alpha = 0.3f + bumper.flash * 0.6f),
                    strokeColor = BrightBrass,
                    strokeWidth = 0.65f * scale,
                )
            } else {
                drawCircle(
                    color = ObsidianVoid.copy(alpha = 0.9f),
                    radius = r,
                    center = bc,
                )
                drawCircle(
                    color = if (bumper.flash > 0.3f) Color.White else bumper.color,
                    radius = r,
                    center = bc,
                    style = Stroke(width = 1.2f * scale),
                )
                drawCircle(
                    color = bumper.color.copy(alpha = 0.35f + bumper.flash * 0.55f),
                    radius = r * 0.58f,
                    center = bc,
                )
                drawCircle(
                    color = BrightBrass,
                    radius = r * 0.22f,
                    center = bc,
                )
            }
        }

        // 9. Boss Core Guardian & Orbiting Shields
        snapshot.bossCore?.let { boss ->
            if (!boss.defeated) {
                val bc = toScreen(boss.center)
                val br = boss.radius * scale * (1f + boss.flash * 0.14f)

                // Orbit ring
                drawCircle(
                    color = MoltenCoral.copy(alpha = 0.22f),
                    radius = boss.shieldOrbitRadius * scale,
                    center = bc,
                    style = Stroke(width = 0.45f * scale),
                )

                // Boss core glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MoltenCoral.copy(alpha = 0.65f + boss.flash * 0.35f),
                            NeonMagenta.copy(alpha = 0.2f),
                            Color.Transparent,
                        ),
                        center = bc,
                        radius = br * 1.9f,
                    ),
                    radius = br * 1.9f,
                    center = bc,
                )

                // Armored core body
                drawHexagon(
                    center = bc,
                    radius = br,
                    fillColor = Color(0xFF230E16),
                    strokeColor = if (boss.flash > 0.25f) Color.White else MoltenCoral,
                    strokeWidth = 1.5f * scale,
                )

                // HP arc right around core
                val hpRatio = (boss.hp.toFloat() / boss.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                val hpRingR = br * 0.72f
                drawArc(
                    color = BrightBrass,
                    startAngle = -90f,
                    sweepAngle = 360f * hpRatio,
                    useCenter = false,
                    topLeft = Offset(bc.x - hpRingR, bc.y - hpRingR),
                    size = Size(hpRingR * 2f, hpRingR * 2f),
                    style = Stroke(width = 1.2f * scale, cap = StrokeCap.Round),
                )

                drawIntoCanvas { canvas ->
                    labelPaint.color = Color.White.toArgb()
                    labelPaint.textSize = 3.8f * scale
                    canvas.nativeCanvas.drawText("${boss.hp}", bc.x, bc.y + 1.35f * scale, labelPaint)
                }

                // Orbiting Shield Nodes
                for (sIdx in 0 until boss.shieldCount) {
                    val angle = boss.shieldAngle + (2f * PI.toFloat() * sIdx / boss.shieldCount)
                    val sx = boss.center.x + cos(angle) * boss.shieldOrbitRadius
                    val sy = boss.center.y + sin(angle) * boss.shieldOrbitRadius
                    val sc = toScreen(sx, sy)
                    drawCircle(
                        color = AntiqueBrass.copy(alpha = 0.35f),
                        radius = 4.2f * scale,
                        center = sc,
                    )
                    drawCircle(
                        color = BrightBrass,
                        radius = 2.9f * scale,
                        center = sc,
                    )
                    drawCircle(
                        color = ObsidianVoid,
                        radius = 1.2f * scale,
                        center = sc,
                    )
                }
            }
        }

        // 10. Collectible Power-Up Orbs
        for (orb in snapshot.powerOrbs) {
            val oc = toScreen(orb.pos)
            val pulse = 1f + 0.14f * sin(orb.pulsePhase)
            val orad = orb.radius * scale * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orb.type.color.copy(alpha = 0.55f), Color.Transparent),
                    center = oc,
                    radius = orad * 1.9f,
                ),
                radius = orad * 1.9f,
                center = oc,
            )
            drawCircle(
                color = ObsidianVoid.copy(alpha = 0.9f),
                radius = orad,
                center = oc,
            )
            drawCircle(
                color = orb.type.color,
                radius = orad,
                center = oc,
                style = Stroke(width = 1.1f * scale),
            )
            val badge = when (orb.type) {
                PowerOrbType.MULTIBALL -> "MB"
                PowerOrbType.FIREBALL -> "FB"
                PowerOrbType.AEGIS_SHIELD -> "AG"
                PowerOrbType.OVERDRIVE -> "2X"
                PowerOrbType.CHRONO -> "SL"
            }
            drawIntoCanvas { canvas ->
                labelPaint.color = orb.type.color.toArgb()
                labelPaint.textSize = 3.0f * scale
                canvas.nativeCanvas.drawText(badge, oc.x, oc.y + 1.05f * scale, labelPaint)
            }
        }

        // 11. Aegis Center Save Post
        if (snapshot.aegisCharges > 0) {
            val postPos = toScreen(ProceduralTableGenerator.CENTER_POST_X, ProceduralTableGenerator.CENTER_POST_Y)
            val pr = 3.5f * scale * (1f + snapshot.aegisFlash * 0.25f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AcidEmerald.copy(alpha = 0.6f), Color.Transparent),
                    center = postPos,
                    radius = pr * 2.1f,
                ),
                radius = pr * 2.1f,
                center = postPos,
            )
            drawCircle(
                color = ObsidianVoid,
                radius = pr,
                center = postPos,
            )
            drawCircle(
                color = if (snapshot.aegisFlash > 0.25f) Color.White else AcidEmerald,
                radius = pr,
                center = postPos,
                style = Stroke(width = 1.1f * scale),
            )
            drawIntoCanvas { canvas ->
                labelPaint.color = AcidEmerald.toArgb()
                labelPaint.textSize = 2.9f * scale
                canvas.nativeCanvas.drawText("${snapshot.aegisCharges}", postPos.x, postPos.y + 1.0f * scale, labelPaint)
            }
        }

        // 12. Twin Brass Flippers
        drawFlipper(snapshot.leftFlipper, scale, originX, originY)
        drawFlipper(snapshot.rightFlipper, scale, originX, originY)

        // 13. Shockwaves
        for (sw in snapshot.shockwaves) {
            val alpha = (sw.life / sw.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = sw.color.copy(alpha = alpha * 0.7f),
                radius = sw.currentRadius * scale,
                center = toScreen(sw.pos),
                style = Stroke(width = (1.1f * alpha + 0.3f) * scale),
            )
        }

        // 14. Plasma Lightning Arcs
        for (arc in snapshot.lightningArcs) {
            val alpha = (arc.life / arc.maxLife).coerceIn(0f, 1f)
            val p1 = toScreen(arc.from)
            val p2 = toScreen(arc.to)
            val mid = Offset(
                (p1.x + p2.x) * 0.5f + sin(snapshot.tableTime * 80f) * 3.5f * scale,
                (p1.y + p2.y) * 0.5f + cos(snapshot.tableTime * 70f) * 3.5f * scale,
            )
            val path = Path().apply {
                moveTo(p1.x, p1.y)
                lineTo(mid.x, mid.y)
                lineTo(p2.x, p2.y)
            }
            drawPath(
                path = path,
                color = arc.color.copy(alpha = alpha),
                style = Stroke(width = 1.4f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                path = path,
                color = Color.White.copy(alpha = alpha * 0.9f),
                style = Stroke(width = 0.55f * scale, cap = StrokeCap.Round),
            )
        }

        // 15. Particles
        for (p in snapshot.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = p.size * scale * alpha,
                center = toScreen(p.pos),
            )
        }

        // 16. Pinballs & Comet Trails
        for (ball in snapshot.balls) {
            val trailColor = when {
                ball.isFireball -> MoltenCoral
                snapshot.overdriveTimer > 0f -> NeonMagenta
                snapshot.balls.size > 1 -> PlasmaCyan
                else -> biome.primaryColor
            }
            // Comet trail
            val trailSize = ball.trail.size
            for (idx in 0 until trailSize) {
                val frac = (idx + 1).toFloat() / (trailSize + 1)
                drawCircle(
                    color = trailColor.copy(alpha = frac * 0.42f),
                    radius = ball.radius * scale * (0.35f + 0.55f * frac),
                    center = toScreen(ball.trail[idx]),
                )
            }
            val bc = toScreen(ball.pos)
            val br = ball.radius * scale

            // Ball energy halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(trailColor.copy(alpha = 0.55f), Color.Transparent),
                    center = bc,
                    radius = br * 2.1f,
                ),
                radius = br * 2.1f,
                center = bc,
            )
            // Metallic liquid-chrome sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (ball.isFireball) {
                        listOf(Color(0xFFFFF4CC), Color(0xFFFF8C3A), MoltenCoral)
                    } else {
                        listOf(Color.White, Color(0xFFD6E5FF), Color(0xFF5D7294))
                    },
                    center = Offset(bc.x - br * 0.3f, bc.y - br * 0.3f),
                    radius = br * 1.35f,
                ),
                radius = br,
                center = bc,
            )
            // Specular gleam
            drawCircle(
                color = Color.White,
                radius = br * 0.28f,
                center = Offset(bc.x - br * 0.32f, bc.y - br * 0.32f),
            )
        }

        // 17. Floating Score Popups
        drawIntoCanvas { canvas ->
            for (f in snapshot.floatingScores) {
                val alpha = ((f.life / f.maxLife) * 255f).toInt().coerceIn(0, 255)
                val pt = toScreen(f.pos)
                labelPaint.textSize = (if (f.isCritical) 4.1f else 3.2f) * scale
                // Crisp dark shadow for contrast
                labelPaint.color = android.graphics.Color.argb(alpha, 9, 11, 18)
                canvas.nativeCanvas.drawText(f.text, pt.x + 1.5f, pt.y + 1.5f, labelPaint)
                labelPaint.color = f.color.copy(alpha = alpha / 255f).toArgb()
                canvas.nativeCanvas.drawText(f.text, pt.x, pt.y, labelPaint)
            }
        }
    }
}

private fun DrawScope.drawFlipper(
    flipper: Flipper,
    scale: Float,
    originX: Float,
    originY: Float,
) {
    val pivot = Offset(originX + flipper.pivot.x * scale, originY + flipper.pivot.y * scale)
    val tipVec = flipper.tip()
    val tip = Offset(originX + tipVec.x * scale, originY + tipVec.y * scale)

    val glowColor = if (flipper.isPressed) PlasmaCyan else AntiqueBrass
    // Glow outer stroke
    drawLine(
        color = glowColor.copy(alpha = if (flipper.isPressed) 0.45f else 0.22f),
        start = pivot,
        end = tip,
        strokeWidth = 6.2f * scale,
        cap = StrokeCap.Round,
    )
    // Main brass body
    drawLine(
        color = DeepBrass,
        start = pivot,
        end = tip,
        strokeWidth = 4.6f * scale,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = if (flipper.isPressed) BrightBrass else AntiqueBrass,
        start = pivot,
        end = tip,
        strokeWidth = 2.8f * scale,
        cap = StrokeCap.Round,
    )
    // Pivot bolt cap
    drawCircle(
        color = ObsidianVoid,
        radius = 2.1f * scale,
        center = pivot,
    )
    drawCircle(
        color = if (flipper.isPressed) PlasmaCyan else BrightBrass,
        radius = 1.1f * scale,
        center = pivot,
    )
}

private fun DrawScope.drawHexagon(
    center: Offset,
    radius: Float,
    fillColor: Color,
    strokeColor: Color,
    strokeWidth: Float,
) {
    val path = Path()
    for (i in 0 until 6) {
        val angle = (PI / 3.0) * i - (PI / 6.0)
        val x = center.x + (cos(angle) * radius).toFloat()
        val y = center.y + (sin(angle) * radius).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = fillColor)
    drawPath(
        path = path,
        color = strokeColor,
        style = Stroke(width = strokeWidth, join = StrokeJoin.Round),
    )
}
