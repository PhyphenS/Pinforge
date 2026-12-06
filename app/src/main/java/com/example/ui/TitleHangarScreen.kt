package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BoardBackground
import com.example.model.GameUiState
import com.example.model.PinballFrame
import com.example.model.PinballFrameCatalog
import com.example.model.PinballFrameId
import com.example.model.RelicCatalog
import com.example.model.RelicDefinition
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.BrightBrass
import com.example.ui.theme.MonoFontFamily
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
fun TitleHangarScreen(
    uiState: GameUiState,
    onSelectFrame: (PinballFrameId) -> Unit,
    onSelectBoardBackground: (BoardBackground) -> Unit,
    onLaunchRun: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleHaptics: () -> Unit,
) {
    var showCodexSheet by remember { mutableStateOf(false) }
    var showControlsSheet by remember { mutableStateOf(false) }
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        // Generated hero artwork backdrop
        Image(
            painter = painterResource(id = R.drawable.img_title_hero_1796511256751),
            contentDescription = stringResource(R.string.cd_title_hero),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Rich dark vignette for crystal-clear foreground contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to ObsidianVoid.copy(alpha = 0.88f),
                            0.28f to ObsidianVoid.copy(alpha = 0.56f),
                            0.55f to ObsidianVoid.copy(alpha = 0.78f),
                            0.82f to ObsidianVoid.copy(alpha = 0.96f),
                            1.0f to ObsidianVoid,
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 580.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Utility Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianCard.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, AntiqueBrass.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = AntiqueBrass,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "PROCEDURAL PINBALL",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrightBrass,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianCard.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, ObsidianBorder),
                    ) {
                        IconButton(
                            onClick = onToggleMusic,
                            modifier = Modifier.testTag("title_music_toggle"),
                        ) {
                            Icon(
                                imageVector = if (uiState.records.musicEnabled) {
                                    Icons.Default.MusicNote
                                } else {
                                    Icons.Default.MusicOff
                                },
                                contentDescription = stringResource(R.string.cd_music_toggle),
                                tint = if (uiState.records.musicEnabled) BrightBrass else TextMuted,
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = ObsidianCard.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, ObsidianBorder),
                    ) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("title_sound_toggle"),
                        ) {
                            Icon(
                                imageVector = if (uiState.records.soundEnabled) {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = stringResource(R.string.cd_sound_toggle),
                                tint = if (uiState.records.soundEnabled) PlasmaCyan else TextMuted,
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = ObsidianCard.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, ObsidianBorder),
                    ) {
                        IconButton(
                            onClick = onToggleHaptics,
                            modifier = Modifier.testTag("title_haptics_toggle"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = stringResource(R.string.cd_haptics_toggle),
                                tint = if (uiState.records.hapticsEnabled) AntiqueBrass else TextMuted,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Brand Emblem & Title
            Text(
                text = "PINFORGE",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 50.sp,
                    letterSpacing = 5.sp,
                ),
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .width(92.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(PlasmaCyan, AntiqueBrass, PlasmaCyan),
                        ),
                    ),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.4.sp),
                color = BrightBrass,
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Personal Records Telemetry Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RecordStatPill(
                    label = stringResource(R.string.label_best_score),
                    value = numFmt.format(uiState.records.bestScore),
                    accent = BrightBrass,
                    icon = Icons.Default.EmojiEvents,
                    modifier = Modifier.weight(1.3f),
                )
                RecordStatPill(
                    label = stringResource(R.string.label_deepest_floor),
                    value = if (uiState.records.deepestFloor > 0) "FL ${uiState.records.deepestFloor}" else "--",
                    accent = PlasmaCyan,
                    icon = Icons.Default.Layers,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Starting Pinball Frame Selection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.label_select_frame),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
                Text(
                    text = "${uiState.records.totalRuns} RUNS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PinballFrameCatalog.all.forEach { frame ->
                    FrameSelectCard(
                        frame = frame,
                        selected = uiState.selectedFrameId == frame.id,
                        onClick = { onSelectFrame(frame.id) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Futuristic Board Backdrop Selection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "BOARD BACKDROP",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
                Text(
                    text = uiState.records.boardBackground.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = uiState.records.boardBackground.accent,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            BoardBackgroundPicker(
                selected = uiState.records.boardBackground,
                onSelect = onSelectBoardBackground,
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Primary Launch CTA
            Button(
                onClick = onLaunchRun,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("launch_run_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AntiqueBrass,
                    contentColor = ObsidianVoid,
                ),
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_launch_run),
                    style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 1.6.sp),
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Secondary utility row: Relic Codex + Controls Guide
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { showCodexSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("relic_codex_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = PlasmaCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_codex),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }

                OutlinedButton(
                    onClick = { showControlsSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("controls_guide_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Icon(
                        imageVector = Icons.Default.Gamepad,
                        contentDescription = null,
                        tint = AntiqueBrass,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_how_to_play),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showCodexSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCodexSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ObsidianDeck,
        ) {
            RelicCodexContent(onClose = { showCodexSheet = false })
        }
    }

    if (showControlsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showControlsSheet = false },
            containerColor = ObsidianDeck,
        ) {
            ControlsGuideContent(onClose = { showControlsSheet = false })
        }
    }
}

@Composable
private fun RecordStatPill(
    label: String,
    value: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FrameSelectCard(
    frame: PinballFrame,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val icon = when (frame.id) {
        PinballFrameId.STRIKER -> Icons.Default.Bolt
        PinballFrameId.AEGIS -> Icons.Default.Shield
        PinballFrameId.CHAOS -> Icons.Default.AutoAwesome
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("frame_card_${frame.id.name.lowercase()}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) ObsidianCard else ObsidianDeck.copy(alpha = 0.85f),
        ),
        border = BorderStroke(
            width = if (selected) 1.75.dp else 1.dp,
            color = if (selected) frame.accent else ObsidianBorder,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(frame.accent.copy(alpha = if (selected) 0.22f else 0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = frame.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = frame.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) frame.accent else TextPrimary,
                    )
                    Text(
                        text = "• ${frame.subtitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = frame.perkText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun RelicCodexContent(onClose: () -> Unit) {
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
                    text = "RELIC CODEX",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrightBrass,
                )
                Text(
                    text = "${RelicCatalog.all.size} stackable roguelike power-ups",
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
        LazyColumn(
            modifier = Modifier.height(420.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            items(RelicCatalog.all, key = { it.id }) { relic ->
                CodexRelicRow(relic)
            }
        }
    }
}

@Composable
private fun CodexRelicRow(relic: RelicDefinition) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, relic.rarity.accent.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = relic.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = relic.rarity.accent.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = relic.rarity.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = relic.rarity.accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianBorder.copy(alpha = 0.5f),
                    ) {
                        Text(
                            text = relic.tag.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = relic.description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun ControlsGuideContent(onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "HOW TO PLAY",
                style = MaterialTheme.typography.headlineMedium,
                color = BrightBrass,
            )
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = TextSecondary,
                )
            }
        }
        GuideRow("FLIPPERS", "Hold or tap the Left & Right paddles (or either half of the playfield) simultaneously with multi-touch.")
        GuideRow("PLUNGER LAUNCH", "Hold LAUNCH to pull the spring plunger back and release for precision power, or quick-tap to fire.")
        GuideRow("PROCEDURAL FLOORS", "Hit the floor score target—or shatter the Boss Core every 3rd floor—to forge a new stackable Relic power-up.")
        GuideRow("POWER ORBS & NUDGE", "Strike floating playfield orbs for instant Multiball, Fireball 2x, Aegis Post, Overdrive, or Slow-Mo. Use NUDGE sparingly to avoid TILT!")
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun GuideRow(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = PlasmaCyan,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }
    }
}
