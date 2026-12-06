package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.game.GameViewModel
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelMapScreen
import com.example.ui.theme.SugarPopTheme

private object Routes {
  const val HOME = "home"
  const val LEVEL_MAP = "level_map"
  const val GAME = "game"
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      SugarPopTheme {
        val navController = rememberNavController()
        val gameViewModel: GameViewModel = viewModel()
        val progress by gameViewModel.progress.collectAsStateWithLifecycle()
        val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()

        NavHost(
          navController = navController,
          startDestination = Routes.HOME,
        ) {
          composable(Routes.HOME) {
            HomeScreen(
              progress = progress,
              onPlayCurrentLevel = { level ->
                gameViewModel.startLevel(level)
                navController.navigate(Routes.GAME)
              },
              onPlayInfinity = {
                gameViewModel.startInfinityMarathon()
                navController.navigate(Routes.GAME)
              },
              onOpenLevelMap = {
                navController.navigate(Routes.LEVEL_MAP)
              },
              onToggleSound = gameViewModel::toggleSound,
              onToggleHaptics = gameViewModel::toggleHaptics,
            )
          }

          composable(Routes.LEVEL_MAP) {
            LevelMapScreen(
              progress = progress,
              onSelectLevel = { level ->
                gameViewModel.startLevel(level)
                navController.navigate(Routes.GAME) {
                  popUpTo(Routes.HOME)
                }
              },
              onBack = { navController.popBackStack() },
            )
          }

          composable(Routes.GAME) {
            GameScreen(
              uiState = uiState,
              progress = progress,
              visualCues = gameViewModel.visualCues,
              feedbackCues = gameViewModel.feedbackCues,
              onCellTap = gameViewModel::onCellTap,
              onSwipeSwap = gameViewModel::onSwipeSwap,
              onActivateBooster = gameViewModel::activateBooster,
              onCancelBooster = gameViewModel::cancelBooster,
              onRequestHint = gameViewModel::requestHint,
              onPause = gameViewModel::pauseGame,
              onResume = gameViewModel::resumeGame,
              onRestart = gameViewModel::restartCurrentGame,
              onNextLevel = gameViewModel::nextLevel,
              onToggleSound = gameViewModel::toggleSound,
              onToggleHaptics = gameViewModel::toggleHaptics,
              onNavigateToMap = {
                navController.navigate(Routes.LEVEL_MAP) {
                  popUpTo(Routes.HOME)
                }
              },
              onNavigateHome = {
                navController.popBackStack(Routes.HOME, inclusive = false)
              },
            )
          }
        }
      }
    }
  }
}
