package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.PlayfieldSnapshot
import com.example.model.BoardBackground
import com.example.model.GamePhase
import com.example.model.GameUiState
import com.example.model.RelicCatalog
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.ArcaneViolet
import com.example.ui.theme.BrightBrass
import com.example.ui.theme.DeepBrass
import com.example.ui.theme.MoltenCoral
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    uiState: GameUiState,
    snapshot: PlayfieldSnapshot,
    onTickFrame: (Float) -> Unit,
    onLeftFlipperChanged: (Boolean) -> Unit,
    onRightFlipperChanged: (Boolean) -> Unit,
    onStartPlunger: () -> Unit,
    onReleasePlunger: () -> Unit,
    onQuickLaunch: () -> Unit,
    onNudge: () -> Unit,
    onTogglePause: () -> Unit,
    onSetRelicDrawer: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleHaptics: () -> Unit,
    onSelectBoardBackground: (BoardBackground) -> Unit,
    onRestartRun: () -> Unit,
    onReturnHangar: () -> Unit,
) {
    // Frame-synchronized 60+ FPS physics loop while active
    LaunchedEffect(uiState.phase) {
        if (uiState.phase == GamePhase.PLAYING) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { frameTimeNanos ->
                    if (lastNanos != 0L) {
                        val dt = (frameTimeNanos - lastNanos) / 1_000_000_000f
                        onTickFrame(dt)
                    }
                    lastNanos = frameTimeNanos
                }
            }
        }
    }

    BackHandler {
        if (uiState.showRelicDrawer) {
            onSetRelicDrawer(false)
        } else {
            onTogglePause()
        }
    }

    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.Center),
        ) {
            // Compact Top Arcade Telemetry HUD
            GameHudHeader(
                uiState = uiState,
                snapshot = snapshot,
                numFmt = numFmt,
                onOpenRelics = { onSetRelicDrawer(true) },
                onTogglePause = onTogglePause,
            )

            // Main Live Pinball Playfield
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
            ) {
                PlayfieldCanvas(
                    snapshot = snapshot,
                    boardBackground = uiState.records.boardBackground,
                    onLeftFlipperChanged = onLeftFlipperChanged,
                    onRightFlipperChanged = onRightFlipperChanged,
                    onQuickLaunch = onQuickLaunch,
                    modifier = Modifier.testTag("pinball_playfield_canvas"),
                )

                // Active Buffs floating pill strip at top of playfield
                ActiveBuffStrip(
                    snapshot = snapshot,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp),
                )

                // Floor Cleared / Boss Shattered dramatic transition banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.phase == GamePhase.FLOOR_TRANSITION,
                    enter = fadeIn() + scaleIn(initialScale = 0.85f),
                    exit = fadeOut() + scaleOut(),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ObsidianDeck.copy(alpha = 0.94f),
                        border = BorderStroke(
                            2.dp,
                            if (uiState.lastClearedWasBoss) BrightBrass else AcidEmerald,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = if (uiState.lastClearedWasBoss) {
                                    stringResource(R.string.label_boss_defeated)
                                } else {
                                    stringResource(R.string.label_floor_cleared)
                                },
                                style = MaterialTheme.typography.headlineLarge,
                                color = if (uiState.lastClearedWasBoss) BrightBrass else AcidEmerald,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "OPENING RELIC FORGE...",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            // Bottom Tactile Arcade Flipper & Plunger Deck
            ArcadeControlDeck(
                ballWaitingInShooter = snapshot.ballWaitingInShooter,
                plungerCharge = snapshot.plungerCharge,
                tiltMeter = snapshot.tiltMeter,
                tiltLocked = snapshot.tiltLockout > 0f,
                onLeftFlipperChanged = onLeftFlipperChanged,
                onRightFlipperChanged = onRightFlipperChanged,
                onStartPlunger = onStartPlunger,
                onReleasePlunger = onReleasePlunger,
                onNudge = onNudge,
            )
        }

        // Pause Overlay
        if (uiState.phase == GamePhase.PAUSED && !uiState.showRelicDrawer) {
            PauseOverlay(
                uiState = uiState,
                onResume = onTogglePause,
                onToggleSound = onToggleSound,
                onToggleMusic = onToggleMusic,
                onToggleHaptics = onToggleHaptics,
                onSelectBoardBackground = onSelectBoardBackground,
                onRestartRun = onRestartRun,
                onReturnHangar = onReturnHangar,
            )
        }
    }

    // Active Run Relics Bottom Sheet
    if (uiState.showRelicDrawer) {
        ModalBottomSheet(
            onDismissRequest = { onSetRelicDrawer(false) },
            containerColor = ObsidianDeck,
        ) {
            ActiveRelicsSheetContent(
                activeRelics = uiState.activeRelics,
                runSeedHex = uiState.runSeedHex,
                onClose = { onSetRelicDrawer(false) },
            )
        }
    }
}

@Composable
private fun GameHudHeader(
    uiState: GameUiState,
    snapshot: PlayfieldSnapshot,
    numFmt: NumberFormat,
    onOpenRelics: () -> Unit,
    onTogglePause: () -> Unit,
) {
    Surface(
        color = ObsidianDeck,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            // Top bar: Floor/Biome badge, Reserve Balls, Relics button, Pause button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = (if (uiState.isBossFloor) MoltenCoral else uiState.biome.primaryColor).copy(alpha = 0.18f),
                        border = BorderStroke(
                            1.dp,
                            if (uiState.isBossFloor) MoltenCoral else uiState.biome.primaryColor.copy(alpha = 0.6f),
                        ),
                    ) {
                        Text(
                            text = if (uiState.isBossFloor) {
                                "BOSS FL ${uiState.floorNumber}"
                            } else {
                                "FL ${uiState.floorNumber} • ${uiState.biome.displayName}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.isBossFloor) MoltenCoral else uiState.biome.primaryColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }

                    // Metallic Reserve Ball Indicators
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (i in 0 until uiState.maxBalls.coerceAtMost(6)) {
                            val active = i < uiState.ballsRemaining
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (active) BrightBrass else ObsidianBorder),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, AntiqueBrass.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .testTag("hud_relics_button")
                            .clickable(onClick = onOpenRelics),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = stringResource(R.string.cd_relics),
                                tint = AntiqueBrass,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${uiState.activeRelics.values.sum()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrightBrass,
                            )
                        }
                    }

                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("hud_pause_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = stringResource(R.string.cd_pause),
                            tint = TextPrimary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Second bar: Score + Multiplier/Combo + Floor Goal / Boss HP Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = numFmt.format(uiState.totalScore),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontSize = 24.sp,
                        ),
                        color = TextPrimary,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (uiState.comboCount >= 2) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NeonMagenta.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f)),
                        ) {
                            Text(
                                text = "COMBO ${uiState.comboCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = NeonMagenta,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AntiqueBrass.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = "${uiState.tableMultiplier}X",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrightBrass,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Objective Progress Bar (Floor Score Goal or Boss Core HP)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LinearProgressIndicator(
                    progress = { uiState.floorProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (uiState.isBossFloor) MoltenCoral else uiState.biome.primaryColor,
                    trackColor = ObsidianCard,
                )
                Text(
                    text = if (uiState.isBossFloor) {
                        "BOSS ${uiState.bossHp}/${uiState.bossMaxHp}"
                    } else {
                        "${numFmt.format(uiState.floorScore)}/${numFmt.format(uiState.floorTargetScore)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uiState.isBossFloor) MoltenCoral else TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun ActiveBuffStrip(
    snapshot: PlayfieldSnapshot,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (snapshot.balls.size > 1) {
            BuffChip("MULTIBALL x${snapshot.balls.size}", PlasmaCyan)
        }
        if (snapshot.fireballTimer > 0f) {
            BuffChip("FIREBALL ${snapshot.fireballTimer.toInt() + 1}s", MoltenCoral)
        }
        if (snapshot.overdriveTimer > 0f) {
            BuffChip("OVERDRIVE ${snapshot.overdriveTimer.toInt() + 1}s", NeonMagenta)
        }
        if (snapshot.chronoTimer > 0f) {
            BuffChip("SLOW-MO ${snapshot.chronoTimer.toInt() + 1}s", ArcaneViolet)
        }
    }
}

@Composable
private fun BuffChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = ObsidianVoid.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, color),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun ArcadeControlDeck(
    ballWaitingInShooter: Boolean,
    plungerCharge: Float,
    tiltMeter: Float,
    tiltLocked: Boolean,
    onLeftFlipperChanged: (Boolean) -> Unit,
    onRightFlipperChanged: (Boolean) -> Unit,
    onStartPlunger: () -> Unit,
    onReleasePlunger: () -> Unit,
    onNudge: () -> Unit,
) {
    var leftVisualPressed by remember { mutableStateOf(false) }
    var rightVisualPressed by remember { mutableStateOf(false) }

    val leftDesc = stringResource(R.string.cd_left_flipper)
    val rightDesc = stringResource(R.string.cd_right_flipper)
    val plungerDesc = stringResource(R.string.cd_plunger)
    val nudgeDesc = stringResource(R.string.cd_nudge)

    Surface(
        color = ObsidianDeck,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Flipper Zero-Latency Tactile Paddle
            Box(
                modifier = Modifier
                    .weight(1.25f)
                    .height(62.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            if (leftVisualPressed) {
                                listOf(PlasmaCyan.copy(alpha = 0.4f), DeepBrass)
                            } else {
                                listOf(ObsidianCard, ObsidianVoid)
                            },
                        ),
                    )
                    .semantics { contentDescription = leftDesc }
                    .testTag("left_flipper_button")
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            leftVisualPressed = true
                            onLeftFlipperChanged(true)
                            waitForUpOrCancellation()
                            leftVisualPressed = false
                            onLeftFlipperChanged(false)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = if (leftVisualPressed) 2.dp else 1.2.dp,
                        color = if (leftVisualPressed) PlasmaCyan else AntiqueBrass.copy(alpha = 0.65f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = if (leftVisualPressed) PlasmaCyan else BrightBrass,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = "LEFT",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (leftVisualPressed) PlasmaCyan else TextPrimary,
                        )
                    }
                }
            }

            // Center Context Action: LAUNCH (Plunger Hold-Release) OR NUDGE
            if (ballWaitingInShooter) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(62.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(AntiqueBrass)
                        .semantics { contentDescription = plungerDesc }
                        .testTag("plunger_launch_button")
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                onStartPlunger()
                                waitForUpOrCancellation()
                                onReleasePlunger()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // Charge fill bar rising from bottom
                    if (plungerCharge > 0.02f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(plungerCharge)
                                .background(MoltenCoral.copy(alpha = 0.65f)),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.RocketLaunch,
                            contentDescription = null,
                            tint = ObsidianVoid,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (plungerCharge > 0.05f) "RELEASE!" else stringResource(R.string.action_launch),
                            style = MaterialTheme.typography.labelLarge,
                            color = ObsidianVoid,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (tiltLocked) MoltenCoral.copy(alpha = 0.2f) else ObsidianCard,
                    border = BorderStroke(
                        1.2.dp,
                        if (tiltLocked) MoltenCoral else ObsidianBorder,
                    ),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(62.dp)
                        .semantics { contentDescription = nudgeDesc }
                        .testTag("nudge_table_button")
                        .clickable(enabled = !tiltLocked, onClick = onNudge),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = if (tiltLocked) MoltenCoral else AntiqueBrass,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (tiltLocked) "TILT!" else stringResource(R.string.action_nudge),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (tiltLocked) MoltenCoral else TextPrimary,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { tiltMeter.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (tiltMeter > 0.7f) MoltenCoral else AntiqueBrass,
                            trackColor = ObsidianVoid,
                        )
                    }
                }
            }

            // Right Flipper Zero-Latency Tactile Paddle
            Box(
                modifier = Modifier
                    .weight(1.25f)
                    .height(62.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            if (rightVisualPressed) {
                                listOf(PlasmaCyan.copy(alpha = 0.4f), DeepBrass)
                            } else {
                                listOf(ObsidianCard, ObsidianVoid)
                            },
                        ),
                    )
                    .semantics { contentDescription = rightDesc }
                    .testTag("right_flipper_button")
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            rightVisualPressed = true
                            onRightFlipperChanged(true)
                            waitForUpOrCancellation()
                            rightVisualPressed = false
                            onRightFlipperChanged(false)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = if (rightVisualPressed) 2.dp else 1.2.dp,
                        color = if (rightVisualPressed) PlasmaCyan else AntiqueBrass.copy(alpha = 0.65f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "RIGHT",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (rightVisualPressed) PlasmaCyan else TextPrimary,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = if (rightVisualPressed) PlasmaCyan else BrightBrass,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PauseOverlay(
    uiState: GameUiState,
    onResume: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleHaptics: () -> Unit,
    onSelectBoardBackground: (BoardBackground) -> Unit,
    onRestartRun: () -> Unit,
    onReturnHangar: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.84f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(24.dp),
            color = ObsidianDeck,
            border = BorderStroke(1.5.dp, AntiqueBrass.copy(alpha = 0.6f)),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.label_paused),
                    style = MaterialTheme.typography.headlineLarge,
                    color = BrightBrass,
                )
                Text(
                    text = "SEED #${uiState.runSeedHex}  •  ${uiState.layoutName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Quick toggles for BGM, SFX & haptics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onToggleMusic,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_music_toggle"),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (uiState.records.musicEnabled) BrightBrass else ObsidianBorder,
                        ),
                    ) {
                        Icon(
                            imageVector = if (uiState.records.musicEnabled) {
                                Icons.Default.MusicNote
                            } else {
                                Icons.Default.MusicOff
                            },
                            contentDescription = stringResource(R.string.cd_music_toggle),
                            tint = if (uiState.records.musicEnabled) BrightBrass else TextMuted,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (uiState.records.musicEnabled) "BGM" else "OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_sound_toggle"),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (uiState.records.soundEnabled) PlasmaCyan else ObsidianBorder,
                        ),
                    ) {
                        Icon(
                            imageVector = if (uiState.records.soundEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            tint = if (uiState.records.soundEnabled) PlasmaCyan else TextMuted,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (uiState.records.soundEnabled) "SFX" else "OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleHaptics,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("pause_haptics_toggle"),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (uiState.records.hapticsEnabled) AntiqueBrass else ObsidianBorder,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = stringResource(R.string.cd_haptics_toggle),
                            tint = if (uiState.records.hapticsEnabled) AntiqueBrass else TextMuted,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (uiState.records.hapticsEnabled) "VIB" else "OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "BOARD BACKDROP",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    BoardBackgroundPicker(
                        selected = uiState.records.boardBackground,
                        onSelect = onSelectBoardBackground,
                        compact = true,
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pause_resume_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AntiqueBrass,
                        contentColor = ObsidianVoid,
                    ),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onRestartRun,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_restart_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = PlasmaCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_restart_run), style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                }

                OutlinedButton(
                    onClick = onReturnHangar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_hangar_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_return_hangar), style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun ActiveRelicsSheetContent(
    activeRelics: Map<com.example.model.RelicId, Int>,
    runSeedHex: String,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "ACTIVE RELIC BUILD",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrightBrass,
                )
                Text(
                    text = "Run Seed #$runSeedHex  •  ${activeRelics.values.sum()} Total Stacks",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = TextSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val entries = activeRelics.entries.toList()
        LazyColumn(
            modifier = Modifier.height(340.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            items(entries, key = { it.key }) { (id, count) ->
                val def = RelicCatalog.get(id)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, def.rarity.accent.copy(alpha = 0.5f)),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = def.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = def.rarity.accent.copy(alpha = 0.18f),
                            ) {
                                Text(
                                    text = "LV $count",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = def.rarity.accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = def.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }
    }
}
