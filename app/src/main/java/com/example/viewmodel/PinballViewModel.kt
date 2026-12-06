package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GamePreferencesRepository
import com.example.engine.ArcadeAudioEngine
import com.example.engine.ChiptuneMusicEngine
import com.example.engine.MusicTrack
import com.example.engine.PinballPhysicsEngine
import com.example.engine.PlayfieldSnapshot
import com.example.engine.ProceduralTableGenerator
import com.example.engine.ReactiveMusicState
import com.example.engine.SoundCue
import com.example.model.BoardBackground
import com.example.model.GamePhase
import com.example.model.GameUiState
import com.example.model.PinballFrameCatalog
import com.example.model.PinballFrameId
import com.example.model.RelicCatalog
import com.example.model.RelicDefinition
import com.example.model.RelicId
import com.example.model.RelicRarity
import com.example.model.RunSummary
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class PinballViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = GamePreferencesRepository(application.applicationContext)
    private val audioEngine = ArcadeAudioEngine(application.applicationContext)
    private val musicEngine = ChiptuneMusicEngine()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var runSeed: Long = System.currentTimeMillis()
    private var draftRng: Random = Random(runSeed)
    private var physicsEngine: PinballPhysicsEngine

    private val _playfieldSnapshot = mutableStateOf(
        ProceduralTableGenerator.generateFloor(1, runSeed).let { table ->
            physicsEngine = PinballPhysicsEngine(table, emptyMap())
            physicsEngine.currentSnapshot()
        },
    )
    val playfieldSnapshot: State<PlayfieldSnapshot> = _playfieldSnapshot

    private var highestComboInRun = 0
    private var totalBumpersHitInRun = 0
    private var bossesDefeatedInRun = 0
    private var floorTransitionInProgress = false

    init {
        viewModelScope.launch {
            prefsRepo.recordsFlow.collect { records ->
                audioEngine.soundEnabled = records.soundEnabled
                audioEngine.hapticsEnabled = records.hapticsEnabled
                musicEngine.setEnabled(records.musicEnabled)
                _uiState.update { it.copy(records = records) }
            }
        }
        syncMusicForCurrentState()
    }

    fun setAppInForeground(inForeground: Boolean) {
        musicEngine.setForeground(inForeground)
    }

    fun selectFrame(frameId: PinballFrameId) {
        _uiState.update { it.copy(selectedFrameId = frameId) }
    }

    fun toggleSound() {
        val next = !_uiState.value.records.soundEnabled
        audioEngine.soundEnabled = next
        viewModelScope.launch { prefsRepo.setSoundEnabled(next) }
    }

    fun toggleMusic() {
        val next = !_uiState.value.records.musicEnabled
        musicEngine.setEnabled(next)
        viewModelScope.launch { prefsRepo.setMusicEnabled(next) }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.records.hapticsEnabled
        audioEngine.hapticsEnabled = next
        viewModelScope.launch { prefsRepo.setHapticsEnabled(next) }
    }

    fun selectBoardBackground(background: BoardBackground) {
        _uiState.update { state ->
            state.copy(records = state.records.copy(boardBackground = background))
        }
        viewModelScope.launch { prefsRepo.setBoardBackground(background) }
    }

    fun startNewRun() {
        val frame = PinballFrameCatalog.get(_uiState.value.selectedFrameId)
        runSeed = Random.nextLong()
        draftRng = Random(runSeed xor 0x517CC1B727220A95L)
        val seedHex = (runSeed.and(0xFFFFL)).toString(16).uppercase().padStart(4, '0')

        val startingRelics = mapOf(frame.startingRelic to 1)
        val floor1Table = ProceduralTableGenerator.generateFloor(1, runSeed)
        physicsEngine = PinballPhysicsEngine(
            initialTable = floor1Table,
            relicStacks = startingRelics,
            baseMultiplierBonus = frame.baseMultiplierBonus,
            rng = Random(runSeed xor 0x1234L),
        )
        _playfieldSnapshot.value = physicsEngine.currentSnapshot()

        highestComboInRun = 0
        totalBumpersHitInRun = 0
        bossesDefeatedInRun = 0
        floorTransitionInProgress = false

        _uiState.update { state ->
            state.copy(
                phase = GamePhase.PLAYING,
                runSeedHex = seedHex,
                floorNumber = 1,
                biome = floor1Table.biome,
                layoutName = floor1Table.layoutName,
                isBossFloor = floor1Table.isBossFloor,
                totalScore = 0L,
                floorScore = 0L,
                floorTargetScore = floor1Table.targetScore,
                bossHp = floor1Table.bossCore?.hp ?: 0,
                bossMaxHp = floor1Table.bossCore?.maxHp ?: 0,
                ballsRemaining = frame.startingBalls,
                maxBalls = frame.startingBalls,
                comboCount = 0,
                comboTimerRatio = 0f,
                tableMultiplier = 1 + frame.baseMultiplierBonus,
                activeRelics = startingRelics,
                draftOptions = emptyList(),
                rerollsRemaining = 2,
                lastClearedWasBoss = false,
                runSummary = null,
                showRelicDrawer = false,
            )
        }
        audioEngine.play(SoundCue.RELIC_PICK)
        syncMusicForCurrentState()
    }

    fun returnToHangar() {
        floorTransitionInProgress = false
        _uiState.update { it.copy(phase = GamePhase.TITLE, showRelicDrawer = false) }
        syncMusicForCurrentState()
    }

    fun togglePause() {
        _uiState.update { state ->
            when (state.phase) {
                GamePhase.PLAYING -> state.copy(phase = GamePhase.PAUSED)
                GamePhase.PAUSED -> state.copy(phase = GamePhase.PLAYING)
                else -> state
            }
        }
        syncMusicForCurrentState()
    }

    fun setRelicDrawerVisible(visible: Boolean) {
        _uiState.update { state ->
            if (visible && state.phase == GamePhase.PLAYING) {
                state.copy(showRelicDrawer = true, phase = GamePhase.PAUSED)
            } else if (!visible && state.showRelicDrawer) {
                state.copy(showRelicDrawer = false, phase = GamePhase.PLAYING)
            } else {
                state.copy(showRelicDrawer = visible)
            }
        }
        syncMusicForCurrentState()
    }

    fun setLeftFlipper(pressed: Boolean) {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        if (physicsEngine.setLeftFlipperPressed(pressed)) {
            audioEngine.play(SoundCue.FLIPPER)
            musicEngine.onPinballCue(SoundCue.FLIPPER, _uiState.value.comboCount)
            audioEngine.vibrateLight()
        }
    }

    fun setRightFlipper(pressed: Boolean) {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        if (physicsEngine.setRightFlipperPressed(pressed)) {
            audioEngine.play(SoundCue.FLIPPER)
            musicEngine.onPinballCue(SoundCue.FLIPPER, _uiState.value.comboCount)
            audioEngine.vibrateLight()
        }
    }

    fun startPlungerCharge() {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        physicsEngine.startPlungerCharge()
    }

    fun releasePlunger() {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        if (physicsEngine.releasePlunger(minCharge = 0.65f)) {
            audioEngine.play(SoundCue.PLUNGER)
            musicEngine.onPinballCue(SoundCue.PLUNGER, _uiState.value.comboCount)
            audioEngine.vibrateHeavy()
        }
    }

    fun quickLaunchBall() {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        if (physicsEngine.releasePlunger(minCharge = 0.88f)) {
            audioEngine.play(SoundCue.PLUNGER)
            musicEngine.onPinballCue(SoundCue.PLUNGER, _uiState.value.comboCount)
            audioEngine.vibrateHeavy()
        }
    }

    fun nudgeTable(dirX: Float = 0f) {
        if (_uiState.value.phase != GamePhase.PLAYING) return
        val cue = physicsEngine.nudgeTable(dirX)
        if (cue != null) {
            audioEngine.play(cue)
            musicEngine.onPinballCue(cue, _uiState.value.comboCount)
            if (cue == SoundCue.TILT) audioEngine.vibrateHeavy() else audioEngine.vibrateLight()
        }
    }

    fun tickFrame(dtSeconds: Float) {
        val current = _uiState.value
        if (current.phase != GamePhase.PLAYING) return

        val result = physicsEngine.step(dtSeconds)
        _playfieldSnapshot.value = result.snapshot

        // Feed real-time playfield telemetry & hit events into the reactive YM2612 FM soundtrack
        val snap = result.snapshot
        musicEngine.updateReactiveState(
            ReactiveMusicState(
                comboCount = result.comboCount,
                activeBallCount = snap.balls.size,
                overdriveActive = snap.overdriveTimer > 0f,
                fireballActive = snap.fireballTimer > 0f,
                chronoActive = snap.chronoTimer > 0f,
                ballWaitingInShooter = snap.ballWaitingInShooter,
                bossHpRatio = if (result.bossMaxHp > 0) {
                    result.bossHp.toFloat() / result.bossMaxHp.toFloat()
                } else {
                    1f
                },
            ),
        )
        result.soundCues.forEach { cue ->
            audioEngine.play(cue)
            musicEngine.onPinballCue(cue, result.comboCount)
        }
        if (result.hapticHeavy) {
            audioEngine.vibrateHeavy()
        } else if (result.hapticLight) {
            audioEngine.vibrateLight()
        }

        if (result.comboCount > highestComboInRun) {
            highestComboInRun = result.comboCount
        }
        totalBumpersHitInRun += result.totalBumpersHitDelta

        val newTotalScore = current.totalScore + result.scoreDelta
        val newFloorScore = current.floorScore + result.scoreDelta

        if (result.floorCleared && !floorTransitionInProgress) {
            floorTransitionInProgress = true
            if (current.isBossFloor) bossesDefeatedInRun++
            _uiState.update {
                it.copy(
                    phase = GamePhase.FLOOR_TRANSITION,
                    totalScore = newTotalScore,
                    floorScore = newFloorScore,
                    bossHp = result.bossHp,
                    bossMaxHp = result.bossMaxHp,
                    comboCount = result.comboCount,
                    comboTimerRatio = result.comboTimerRatio,
                    tableMultiplier = result.tableMultiplier,
                    lastClearedWasBoss = current.isBossFloor,
                )
            }
            viewModelScope.launch {
                delay(950L)
                openRelicDraft(guaranteedRareOrBetter = current.isBossFloor)
            }
            return
        }

        if (result.ballLost) {
            val remaining = current.ballsRemaining - 1
            if (remaining <= 0) {
                triggerGameOver(newTotalScore, current.floorNumber)
                return
            } else {
                physicsEngine.spawnNewBallInShooter()
                _playfieldSnapshot.value = physicsEngine.currentSnapshot()
                _uiState.update {
                    it.copy(
                        totalScore = newTotalScore,
                        floorScore = newFloorScore,
                        ballsRemaining = remaining,
                        comboCount = 0,
                        comboTimerRatio = 0f,
                        tableMultiplier = result.tableMultiplier,
                        bossHp = result.bossHp,
                        bossMaxHp = result.bossMaxHp,
                    )
                }
                return
            }
        }

        // Only push UI state updates when visible HUD values actually changed
        if (result.scoreDelta != 0L ||
            result.comboCount != current.comboCount ||
            result.tableMultiplier != current.tableMultiplier ||
            result.bossHp != current.bossHp ||
            kotlin.math.abs(result.comboTimerRatio - current.comboTimerRatio) > 0.04f
        ) {
            _uiState.update {
                it.copy(
                    totalScore = newTotalScore,
                    floorScore = newFloorScore,
                    comboCount = result.comboCount,
                    comboTimerRatio = result.comboTimerRatio,
                    tableMultiplier = result.tableMultiplier,
                    bossHp = result.bossHp,
                    bossMaxHp = result.bossMaxHp,
                )
            }
        }
    }

    private fun openRelicDraft(guaranteedRareOrBetter: Boolean) {
        val options = rollRelicDraftOptions(guaranteedRareOrBetter)
        _uiState.update {
            it.copy(
                phase = GamePhase.RELIC_DRAFT,
                draftOptions = options,
            )
        }
        syncMusicForCurrentState()
    }

    fun rerollDraft() {
        val state = _uiState.value
        if (state.phase != GamePhase.RELIC_DRAFT || state.rerollsRemaining <= 0) return
        val options = rollRelicDraftOptions(guaranteedRareOrBetter = state.lastClearedWasBoss)
        audioEngine.play(SoundCue.ROLLOVER)
        audioEngine.vibrateLight()
        _uiState.update {
            it.copy(
                draftOptions = options,
                rerollsRemaining = it.rerollsRemaining - 1,
            )
        }
    }

    fun pickRelicAndAdvance(relic: RelicDefinition) {
        val state = _uiState.value
        if (state.phase != GamePhase.RELIC_DRAFT) return

        val updatedRelics = state.activeRelics.toMutableMap()
        val nextCount = ((updatedRelics[relic.id] ?: 0) + 1).coerceAtMost(relic.maxStacks)
        updatedRelics[relic.id] = nextCount

        var nextBalls = state.ballsRemaining
        var nextMaxBalls = state.maxBalls
        if (relic.id == RelicId.EXTRA_BALL) {
            nextMaxBalls++
            nextBalls++
        } else if (state.lastClearedWasBoss && nextBalls < nextMaxBalls) {
            // Defeating a Boss restores 1 lost ball!
            nextBalls++
        }

        val nextFloor = state.floorNumber + 1
        val nextTable = ProceduralTableGenerator.generateFloor(nextFloor, runSeed)
        val frame = PinballFrameCatalog.get(state.selectedFrameId)

        val nextSnapshot = physicsEngine.loadFloor(
            newTable = nextTable,
            updatedRelics = updatedRelics,
            baseMultBonus = frame.baseMultiplierBonus,
        )
        _playfieldSnapshot.value = nextSnapshot
        floorTransitionInProgress = false

        audioEngine.play(SoundCue.RELIC_PICK)
        musicEngine.onPinballCue(SoundCue.RELIC_PICK, 0)
        audioEngine.vibrateHeavy()

        _uiState.update {
            it.copy(
                phase = GamePhase.PLAYING,
                floorNumber = nextFloor,
                biome = nextTable.biome,
                layoutName = nextTable.layoutName,
                isBossFloor = nextTable.isBossFloor,
                floorScore = 0L,
                floorTargetScore = nextTable.targetScore,
                bossHp = nextTable.bossCore?.hp ?: 0,
                bossMaxHp = nextTable.bossCore?.maxHp ?: 0,
                ballsRemaining = nextBalls,
                maxBalls = nextMaxBalls,
                comboCount = 0,
                comboTimerRatio = 0f,
                tableMultiplier = 1 + frame.baseMultiplierBonus,
                activeRelics = updatedRelics,
                draftOptions = emptyList(),
                rerollsRemaining = if (state.lastClearedWasBoss) it.rerollsRemaining + 1 else it.rerollsRemaining,
            )
        }
        syncMusicForCurrentState()
    }

    private fun rollRelicDraftOptions(guaranteedRareOrBetter: Boolean): List<RelicDefinition> {
        val currentStacks = _uiState.value.activeRelics
        val eligible = RelicCatalog.all.filter { def ->
            (currentStacks[def.id] ?: 0) < def.maxStacks
        }.ifEmpty { RelicCatalog.all }

        val picked = mutableListOf<RelicDefinition>()
        val pool = eligible.toMutableList()

        for (slot in 0 until 3) {
            if (pool.isEmpty()) break
            val filtered = if (slot == 0 && guaranteedRareOrBetter) {
                pool.filter { it.rarity != RelicRarity.COMMON }.ifEmpty { pool }
            } else {
                pool
            }
            val totalWeight = filtered.sumOf { it.rarity.weight }.coerceAtLeast(1)
            var roll = draftRng.nextInt(totalWeight)
            var chosen = filtered.first()
            for (candidate in filtered) {
                roll -= candidate.rarity.weight
                if (roll < 0) {
                    chosen = candidate
                    break
                }
            }
            picked += chosen
            pool.removeAll { it.id == chosen.id }
        }
        return picked
    }

    private fun triggerGameOver(finalScore: Long, floorReached: Int) {
        val current = _uiState.value
        val frame = PinballFrameCatalog.get(current.selectedFrameId)
        val isNewBestScore = finalScore > current.records.bestScore
        val isNewDeepest = floorReached > current.records.deepestFloor

        val summary = RunSummary(
            finalScore = finalScore,
            floorReached = floorReached,
            highestCombo = highestComboInRun,
            totalBumpersHit = totalBumpersHitInRun,
            bossesDefeated = bossesDefeatedInRun,
            runSeedHex = current.runSeedHex,
            frame = frame,
            relics = current.activeRelics,
            isNewHighScore = isNewBestScore,
            isNewDeepestFloor = isNewDeepest,
        )

        _uiState.update {
            it.copy(
                phase = GamePhase.GAME_OVER,
                totalScore = finalScore,
                ballsRemaining = 0,
                runSummary = summary,
                showRelicDrawer = false,
            )
        }

        viewModelScope.launch {
            prefsRepo.recordRunResult(finalScore, floorReached)
        }
        syncMusicForCurrentState()
    }

    private fun syncMusicForCurrentState() {
        val state = _uiState.value
        val track = when (state.phase) {
            GamePhase.PLAYING, GamePhase.PAUSED, GamePhase.FLOOR_TRANSITION ->
                if (state.isBossFloor) MusicTrack.BOSS else MusicTrack.PLAYFIELD
            GamePhase.TITLE, GamePhase.RELIC_DRAFT, GamePhase.GAME_OVER -> {
                musicEngine.updateReactiveState(ReactiveMusicState())
                MusicTrack.HANGAR
            }
        }
        musicEngine.setDucked(state.phase == GamePhase.PAUSED)
        musicEngine.setTrack(track)
    }

    override fun onCleared() {
        super.onCleared()
        musicEngine.release()
        audioEngine.release()
    }
}
