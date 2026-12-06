package com.example.model

enum class GamePhase {
    TITLE,
    PLAYING,
    PAUSED,
    FLOOR_TRANSITION,
    RELIC_DRAFT,
    GAME_OVER,
}

data class UserRecords(
    val bestScore: Long = 0L,
    val deepestFloor: Int = 0,
    val totalRuns: Int = 0,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val boardBackground: BoardBackground = BoardBackground.AUTO,
)

data class RunSummary(
    val finalScore: Long,
    val floorReached: Int,
    val highestCombo: Int,
    val totalBumpersHit: Int,
    val bossesDefeated: Int,
    val runSeedHex: String,
    val frame: PinballFrame,
    val relics: Map<RelicId, Int>,
    val isNewHighScore: Boolean,
    val isNewDeepestFloor: Boolean,
)

data class GameUiState(
    val phase: GamePhase = GamePhase.TITLE,
    val selectedFrameId: PinballFrameId = PinballFrameId.STRIKER,
    val records: UserRecords = UserRecords(),
    val runSeedHex: String = "A7F2",
    val floorNumber: Int = 1,
    val biome: BiomeTheme = BiomeTheme.NEON_FORGE,
    val layoutName: String = "TRIAD CITADEL",
    val isBossFloor: Boolean = false,
    val totalScore: Long = 0L,
    val floorScore: Long = 0L,
    val floorTargetScore: Long = 2800L,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val ballsRemaining: Int = 3,
    val maxBalls: Int = 3,
    val comboCount: Int = 0,
    val comboTimerRatio: Float = 0f,
    val tableMultiplier: Int = 1,
    val activeRelics: Map<RelicId, Int> = emptyMap(),
    val draftOptions: List<RelicDefinition> = emptyList(),
    val rerollsRemaining: Int = 1,
    val lastClearedWasBoss: Boolean = false,
    val runSummary: RunSummary? = null,
    val showRelicDrawer: Boolean = false,
) {
    val floorProgress: Float
        get() = if (isBossFloor && bossMaxHp > 0) {
            1f - (bossHp.toFloat() / bossMaxHp.toFloat()).coerceIn(0f, 1f)
        } else {
            (floorScore.toFloat() / floorTargetScore.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
        }
}
