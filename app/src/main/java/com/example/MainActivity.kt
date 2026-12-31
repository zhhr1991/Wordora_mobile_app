package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.navigation.BottomNavTab
import com.example.navigation.LingoRoutes
import com.example.state.LingoClipViewModel
import com.example.ui.components.LingoBottomNavBar
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.theme.CardBackground
import com.example.ui.theme.LingoClipTheme
import com.example.ui.theme.MainBackground
import com.example.ui.theme.PrimaryText

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT,
            ),
        )
        setContent {
            LingoClipTheme {
                LingoClipApp()
            }
        }
    }
}

@Composable
private fun LingoClipApp(
    viewModel: LingoClipViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val view = LocalView.current

    val showBottomBar = BottomNavTab.entries.any { it.route == currentRoute }

    // Ensure normal app screens always keep visible system bars with dark icons on light surfaces.
    LaunchedEffect(currentRoute, view) {
        if (currentRoute != LingoRoutes.PLAYER && !view.isInEditMode) {
            val window = (view.context as? ComponentActivity)?.window ?: return@LaunchedEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.show(WindowInsetsCompat.Type.systemBars())
            controller.isAppearanceLightStatusBars = true
            controller.isAppearanceLightNavigationBars = true
        }
    }

    LaunchedEffect(state.noticeMessage) {
        val message = state.noticeMessage
        if (message != null) {
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
            viewModel.clearNotice()
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openPlayer: (String) -> Unit = { videoId ->
        viewModel.openVideoPlayer(videoId)
        navController.navigate(LingoRoutes.PLAYER) {
            launchSingleTop = true
        }
    }

    Scaffold(
        containerColor = MainBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = PrimaryText,
                    contentColor = CardBackground,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                LingoBottomNavBar(
                    currentRoute = currentRoute,
                    onTabSelected = { tab -> navigateToTab(tab.route) },
                )
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = LingoRoutes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(LingoRoutes.HOME) {
                HomeScreen(
                    state = state,
                    onOpenSettings = {
                        navController.navigate(LingoRoutes.SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenVideo = openPlayer,
                    onSeeAllVideos = { navigateToTab(LingoRoutes.VIDEOS) },
                    onOpenVocabulary = { navigateToTab(LingoRoutes.WORDS) },
                    onAddNewVideo = {
                        viewModel.showNotice("Demo mode: Local video picker will be connected next.")
                    },
                )
            }

            composable(LingoRoutes.VIDEOS) {
                VideosScreen(
                    state = state,
                    onSelectFilter = viewModel::setVideoFilter,
                    onSearchChange = viewModel::setVideoSearchQuery,
                    onOpenVideo = openPlayer,
                    onAttachSubtitle = viewModel::markSubtitleReady,
                    onRenameVideo = viewModel::renameVideo,
                    onRemoveVideo = viewModel::removeVideo,
                    onAddVideoClick = {
                        viewModel.showNotice("Demo mode: Local video picker will be connected next.")
                    },
                    onShowNotice = viewModel::showNotice,
                )
            }

            composable(LingoRoutes.WORDS) {
                VocabularyScreen(
                    state = state,
                    onSelectCategory = viewModel::setVocabFilter,
                    onSearchChange = viewModel::setVocabSearchQuery,
                    onSelectSource = viewModel::setVocabSourceFilter,
                    onToggleSort = viewModel::toggleVocabSortMode,
                    onToggleLearned = viewModel::toggleVocabLearned,
                    onToggleBookmark = viewModel::toggleVocabBookmark,
                    onDeleteItem = viewModel::deleteVocabItem,
                    onGoToVideos = { navigateToTab(LingoRoutes.VIDEOS) },
                    onShowNotice = viewModel::showNotice,
                )
            }

            composable(LingoRoutes.REVIEW) {
                ReviewScreen(
                    state = state,
                    onStartReview = viewModel::openPracticeSession,
                    onCloseSession = viewModel::closePracticeSession,
                    onRevealAnswer = viewModel::revealFlashcardAnswer,
                    onAdvanceStep = viewModel::advancePracticeStep,
                    onGoToVideos = { navigateToTab(LingoRoutes.VIDEOS) },
                )
            }

            composable(LingoRoutes.SETTINGS) {
                SettingsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onUpdateSettings = viewModel::updateSettings,
                    onClearCache = viewModel::clearTranslationCache,
                    onShowNotice = viewModel::showNotice,
                )
            }

            composable(LingoRoutes.PLAYER) {
                VideoPlayerScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = {
                        navController.navigate(LingoRoutes.SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    onSetPlayerState = viewModel::setPlayerUiState,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSeekBySeconds = viewModel::seekBySeconds,
                    onSeekToPercent = viewModel::seekToPercent,
                    onCycleSpeed = viewModel::cyclePlaybackSpeed,
                    onToggleSubtitles = viewModel::toggleSubtitles,
                    onToggleFullscreenControls = viewModel::toggleFullscreenControls,
                    onSelectCue = viewModel::selectSubtitleCue,
                    onSelectWord = viewModel::selectSubtitleWord,
                    onSelectCurrentSentence = viewModel::selectCurrentSentence,
                    onCloseDetailPanel = viewModel::closeDetailPanel,
                    onToggleSaveWord = viewModel::toggleSaveSelectedWord,
                    onToggleSaveSentence = viewModel::toggleSaveCurrentSentence,
                    onPronounceWord = viewModel::triggerPronounceWordPreview,
                    onClearPronounceWord = viewModel::clearPronounceWordPreview,
                    onPronounceSentence = viewModel::triggerPronounceSentencePreview,
                    onClearPronounceSentence = viewModel::clearPronounceSentencePreview,
                    onToggleEnglishSubtitles = {
                        viewModel.updateSettings {
                            it.copy(showEnglishSubtitles = !it.showEnglishSubtitles)
                        }
                    },
                    onTogglePersianTranslation = {
                        viewModel.updateSettings {
                            it.copy(showPersianTranslation = !it.showPersianTranslation)
                        }
                    },
                    onTogglePauseOnWord = {
                        viewModel.updateSettings {
                            it.copy(pauseOnWordSelection = !it.pauseOnWordSelection)
                        }
                    },
                    onShowNotice = viewModel::showNotice,
                )
            }
        }
    }
}
