package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.GamePhase
import com.example.ui.GameScreen
import com.example.ui.RelicDraftScreen
import com.example.ui.RunSummaryScreen
import com.example.ui.TitleHangarScreen
import com.example.ui.theme.PinForgeTheme
import com.example.viewmodel.PinballViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            PinForgeTheme {
                PinForgeApp()
            }
        }
    }
}

@Composable
fun PinForgeApp(
    viewModel: PinballViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snapshot by viewModel.playfieldSnapshot
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.setAppInForeground(true)
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.setAppInForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.setAppInForeground(false)
        }
    }

    when (uiState.phase) {
        GamePhase.TITLE -> {
            TitleHangarScreen(
                uiState = uiState,
                onSelectFrame = viewModel::selectFrame,
                onSelectBoardBackground = viewModel::selectBoardBackground,
                onLaunchRun = viewModel::startNewRun,
                onToggleSound = viewModel::toggleSound,
                onToggleMusic = viewModel::toggleMusic,
                onToggleHaptics = viewModel::toggleHaptics,
            )
        }

        GamePhase.PLAYING, GamePhase.PAUSED, GamePhase.FLOOR_TRANSITION -> {
            GameScreen(
                uiState = uiState,
                snapshot = snapshot,
                onTickFrame = viewModel::tickFrame,
                onLeftFlipperChanged = viewModel::setLeftFlipper,
                onRightFlipperChanged = viewModel::setRightFlipper,
                onStartPlunger = viewModel::startPlungerCharge,
                onReleasePlunger = viewModel::releasePlunger,
                onQuickLaunch = viewModel::quickLaunchBall,
                onNudge = { viewModel.nudgeTable() },
                onTogglePause = viewModel::togglePause,
                onSetRelicDrawer = viewModel::setRelicDrawerVisible,
                onToggleSound = viewModel::toggleSound,
                onToggleMusic = viewModel::toggleMusic,
                onToggleHaptics = viewModel::toggleHaptics,
                onSelectBoardBackground = viewModel::selectBoardBackground,
                onRestartRun = viewModel::startNewRun,
                onReturnHangar = viewModel::returnToHangar,
            )
        }

        GamePhase.RELIC_DRAFT -> {
            RelicDraftScreen(
                uiState = uiState,
                onPickRelic = viewModel::pickRelicAndAdvance,
                onReroll = viewModel::rerollDraft,
            )
        }

        GamePhase.GAME_OVER -> {
            val summary = uiState.runSummary
            if (summary != null) {
                RunSummaryScreen(
                    summary = summary,
                    onPlayAgain = viewModel::startNewRun,
                    onReturnHangar = viewModel::returnToHangar,
                )
            } else {
                TitleHangarScreen(
                    uiState = uiState,
                    onSelectFrame = viewModel::selectFrame,
                    onSelectBoardBackground = viewModel::selectBoardBackground,
                    onLaunchRun = viewModel::startNewRun,
                    onToggleSound = viewModel::toggleSound,
                    onToggleMusic = viewModel::toggleMusic,
                    onToggleHaptics = viewModel::toggleHaptics,
                )
            }
        }
    }
}
