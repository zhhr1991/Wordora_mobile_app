package com.example

import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.repository.ROLE_PRIMARY_LEARNING
import com.example.data.repository.ROLE_SECONDARY_TRANSLATION
import com.example.navigation.BottomNavTab
import com.example.navigation.WordoraRoutes
import com.example.state.WordoraViewModel
import com.example.ui.components.OcrReviewSheet
import com.example.ui.components.VocabEditorSheet
import com.example.ui.components.WordoraBottomNavBar
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.theme.CardBackground
import com.example.ui.theme.MainBackground
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.WordoraTheme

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
            WordoraTheme {
                WordoraApp()
            }
        }
    }
}

@Composable
private fun WordoraApp() {
    val context = LocalContext.current
    val app = context.applicationContext as WordoraApplication
    val viewModel: WordoraViewModel = viewModel(factory = WordoraViewModel.factory(app.container))

    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val view = LocalView.current

    var pendingRelinkVideoId by remember { mutableStateOf<String?>(null) }
    var pendingSubtitleTarget by remember { mutableStateOf<Pair<String, String?>?>(null) }

    // SAF OpenDocument picker for importing local videos (zero broad storage permissions)
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importVideoUri(uri)
        }
    }

    // SAF OpenDocument picker for re-linking a missing/moved video
    val relinkVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        val targetId = pendingRelinkVideoId
        pendingRelinkVideoId = null
        if (uri != null && targetId != null) {
            viewModel.relinkVideoUri(targetId, uri)
        }
    }

    // SAF OpenDocument picker for importing .srt / .vtt subtitles
    val subtitlePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        val target = pendingSubtitleTarget
        pendingSubtitleTarget = null
        if (uri != null && target != null) {
            viewModel.importSubtitleUri(target.first, uri, target.second)
        }
    }

    val launchVideoImport: () -> Unit = {
        videoPickerLauncher.launch(arrayOf("video/*"))
    }
    val launchRelinkVideo: (String) -> Unit = { videoId ->
        pendingRelinkVideoId = videoId
        relinkVideoLauncher.launch(arrayOf("video/*"))
    }
    val launchSubtitleImport: (String, String?) -> Unit = { videoId, role ->
        pendingSubtitleTarget = videoId to role
        subtitlePickerLauncher.launch(arrayOf("*/*"))
    }

    val showBottomBar = BottomNavTab.entries.any { it.route == currentRoute }

    // Ensure normal app screens always keep visible system bars with dark icons on light surfaces.
    LaunchedEffect(currentRoute, view) {
        if (currentRoute != WordoraRoutes.PLAYER && !view.isInEditMode) {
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
        navController.navigate(WordoraRoutes.PLAYER) {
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
                WordoraBottomNavBar(
                    currentRoute = currentRoute,
                    onTabSelected = { tab -> navigateToTab(tab.route) },
                )
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = WordoraRoutes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(WordoraRoutes.HOME) {
                HomeScreen(
                    state = state,
                    onOpenSettings = {
                        navController.navigate(WordoraRoutes.SETTINGS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenVideo = openPlayer,
                    onSeeAllVideos = { navigateToTab(WordoraRoutes.VIDEOS) },
                    onOpenVocabulary = { navigateToTab(WordoraRoutes.WORDS) },
                    onAddNewVideo = launchVideoImport,
                )
            }

            composable(WordoraRoutes.VIDEOS) {
                VideosScreen(
                    state = state,
                    onSelectFilter = viewModel::setVideoFilter,
                    onSearchChange = viewModel::setVideoSearchQuery,
                    onOpenVideo = openPlayer,
                    onImportSubtitleClick = { videoId -> launchSubtitleImport(videoId, null) },
                    onStartOcrClick = viewModel::startOcrExtraction,
                    onRelinkVideoClick = launchRelinkVideo,
                    onRenameVideo = viewModel::renameVideo,
                    onRemoveVideo = viewModel::removeVideo,
                    onAddVideoClick = launchVideoImport,
                )
            }

            composable(WordoraRoutes.WORDS) {
                VocabularyScreen(
                    state = state,
                    onSelectCategory = viewModel::setVocabFilter,
                    onSearchChange = viewModel::setVocabSearchQuery,
                    onSelectSource = viewModel::setVocabSourceFilter,
                    onToggleSort = viewModel::toggleVocabSortMode,
                    onAddManualItem = viewModel::openNewVocabEditor,
                    onEditItem = viewModel::openEditVocabEditor,
                    onSpeakItem = viewModel::speakWord,
                    onToggleLearned = viewModel::toggleVocabLearned,
                    onToggleBookmark = viewModel::toggleVocabBookmark,
                    onDeleteItem = viewModel::deleteVocabItem,
                    onGoToVideos = { navigateToTab(WordoraRoutes.VIDEOS) },
                )
            }

            composable(WordoraRoutes.REVIEW) {
                ReviewScreen(
                    state = state,
                    onStartReview = viewModel::openPracticeSession,
                    onCloseSession = viewModel::closePracticeSession,
                    onRevealAnswer = viewModel::revealFlashcardAnswer,
                    onSubmitOutcome = viewModel::submitReviewOutcome,
                    onSubmitQuizOption = viewModel::submitQuizOption,
                    onGoToVideos = { navigateToTab(WordoraRoutes.VIDEOS) },
                )
            }

            composable(WordoraRoutes.SETTINGS) {
                SettingsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onUpdateSettings = viewModel::updateSettings,
                    onClearCache = viewModel::clearThumbnailCache,
                    onShowNotice = viewModel::showNotice,
                )
            }

            composable(WordoraRoutes.PLAYER) {
                VideoPlayerScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = {
                        navController.navigate(WordoraRoutes.SETTINGS) {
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
                    onQuickSaveWord = viewModel::quickSaveSelectedWord,
                    onEditWord = viewModel::openEditorForSelectedWord,
                    onQuickSaveSentence = viewModel::quickSaveSelectedSentence,
                    onEditSentence = viewModel::openEditorForSelectedSentence,
                    onPronounceWord = viewModel::speakWord,
                    onClearPronounceWord = viewModel::clearPronounceWordPreview,
                    onPronounceSentence = viewModel::speakSentence,
                    onClearPronounceSentence = viewModel::clearPronounceSentencePreview,
                    onToggleEnglishSubtitles = {
                        viewModel.updateSettings {
                            it.copy(showEnglishSubtitles = !it.showEnglishSubtitles)
                        }
                    },
                    onTogglePersianTranslation = {
                        viewModel.updateSettings {
                            val next = !it.showPersianTranslation
                            it.copy(showPersianTranslation = next, showPersianSubtitles = next)
                        }
                    },
                    onTogglePauseOnWord = {
                        viewModel.updateSettings {
                            it.copy(pauseOnWordSelection = !it.pauseOnWordSelection)
                        }
                    },
                    onProgress = viewModel::onPlayerProgress,
                    onSeekConsumed = viewModel::consumePendingSeek,
                    onPersistPosition = viewModel::persistCurrentPlaybackPosition,
                    onPlayerError = viewModel::onPlayerError,
                    onEmbeddedTracksChanged = viewModel::onEmbeddedTracksChanged,
                    onSelectEmbeddedTrack = viewModel::selectEmbeddedTrack,
                    onEmbeddedCueText = viewModel::onEmbeddedCueText,
                    onAdjustTimingOffset = viewModel::adjustSubtitleTimingOffset,
                    onImportPrimarySubtitle = { id -> launchSubtitleImport(id, ROLE_PRIMARY_LEARNING) },
                    onImportTranslationSubtitle = { id -> launchSubtitleImport(id, ROLE_SECONDARY_TRANSLATION) },
                    onStartOcr = viewModel::startOcrExtraction,
                    onRelinkVideo = launchRelinkVideo,
                    onShowNotice = viewModel::showNotice,
                )
            }
        }
    }

    // Global OCR Review Sheet (accessible from Videos or Player)
    OcrReviewSheet(
        session = state.ocrSession,
        onUpdateDraft = viewModel::updateOcrDraft,
        onRemoveDraft = viewModel::removeOcrDraft,
        onConfirmSave = viewModel::confirmSaveOcrSubtitles,
        onDismiss = viewModel::closeOcrSession,
    )

    // Global Vocabulary Manual Editor Sheet (accessible from Vocabulary or Player)
    VocabEditorSheet(
        initialDraft = state.vocabEditorDraft,
        translationLanguageName = state.settings.translationLanguageDisplay,
        onSave = viewModel::saveVocabDraft,
        onDismiss = viewModel::dismissVocabEditor,
    )
}
