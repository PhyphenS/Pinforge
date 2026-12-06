package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GameUiState
import com.example.model.RelicDefinition
import com.example.model.RelicTag
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.BrightBrass
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RelicDraftScreen(
    uiState: GameUiState,
    onPickRelic: (RelicDefinition) -> Unit,
    onReroll: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        uiState.biome.surfaceTint,
                        ObsidianVoid,
                        ObsidianVoid,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 580.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Cleared Floor Badge
            Surface(
                shape = RoundedCornerShape(50),
                color = (if (uiState.lastClearedWasBoss) AntiqueBrass else AcidEmerald).copy(alpha = 0.16f),
                border = BorderStroke(
                    1.dp,
                    if (uiState.lastClearedWasBoss) AntiqueBrass else AcidEmerald,
                ),
            ) {
                Text(
                    text = if (uiState.lastClearedWasBoss) {
                        "FLOOR ${uiState.floorNumber} BOSS SHATTERED  •  +1 REROLL"
                    } else {
                        "FLOOR ${uiState.floorNumber} CLEARED  •  ${uiState.biome.displayName}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (uiState.lastClearedWasBoss) BrightBrass else AcidEmerald,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.label_draft_title),
                style = MaterialTheme.typography.displayMedium,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.label_draft_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 3 Roguelike Relic Choice Cards
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                uiState.draftOptions.forEachIndexed { index, relic ->
                    val currentStack = uiState.activeRelics[relic.id] ?: 0
                    RelicDraftCard(
                        relic = relic,
                        currentStacks = currentStack,
                        onClick = { onPickRelic(relic) },
                        modifier = Modifier.testTag("draft_relic_card_$index"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Reroll Action
            OutlinedButton(
                onClick = onReroll,
                enabled = uiState.rerollsRemaining > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("draft_reroll_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (uiState.rerollsRemaining > 0) PlasmaCyan.copy(alpha = 0.7f) else ObsidianBorder,
                ),
            ) {
                Icon(
                    imageVector = Icons.Default.Casino,
                    contentDescription = null,
                    tint = if (uiState.rerollsRemaining > 0) PlasmaCyan else TextMuted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.action_reroll)} (${uiState.rerollsRemaining} LEFT)",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (uiState.rerollsRemaining > 0) PlasmaCyan else TextMuted,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Next Floor Teaser Footer
            val nextFloor = uiState.floorNumber + 1
            val nextIsBoss = nextFloor % 3 == 0
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianDeck,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (nextIsBoss) "NEXT: FLOOR $nextFloor • BOSS SANCTUM" else "NEXT: FLOOR $nextFloor PROCEDURAL TABLE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (nextIsBoss) BrightBrass else TextSecondary,
                    )
                    Text(
                        text = "RELICS: ${uiState.activeRelics.values.sum()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PlasmaCyan,
                    )
                }
            }
        }
    }
}

@Composable
private fun RelicDraftCard(
    relic: RelicDefinition,
    currentStacks: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val icon = when (relic.tag) {
        RelicTag.OFFENSE -> Icons.Default.LocalFireDepartment
        RelicTag.DEFENSE -> Icons.Default.Shield
        RelicTag.MULTIBALL -> Icons.Default.AutoAwesome
        RelicTag.COMBO -> Icons.Default.Bolt
        RelicTag.PHYSICS -> Icons.Default.Speed
        RelicTag.BOSS -> Icons.Default.Stars
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(1.5.dp, relic.rarity.accent.copy(alpha = 0.72f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(relic.rarity.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = relic.rarity.accent,
                    modifier = Modifier.size(28.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = relic.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = relic.rarity.accent.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = relic.rarity.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = relic.rarity.accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = relic.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianDeck,
                    ) {
                        Text(
                            text = relic.tag.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = PlasmaCyan,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    if (currentStacks > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AntiqueBrass.copy(alpha = 0.2f),
                        ) {
                            Text(
                                text = "UPGRADE LV $currentStacks -> LV ${currentStacks + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightBrass,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    } else {
                        Text(
                            text = "TAP TO FORGE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                }
            }
        }
    }
}
