package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.VideoSettings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.clickable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.configureAppCheck
import com.example.model.AppDestination
import com.example.ui.StudioViewModel
import com.example.presentation.PresentationStudioScreen
import com.example.creative.CreativeAssetLibraryScreen
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.rounded.Science
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.screens.CreateStudioScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.EducationDomainsDialog
import com.example.ui.screens.ProjectKnowledgeSheet
import com.example.ui.screens.SketchesScreen
import com.example.ui.screens.StudioProjectsScreen
import com.example.ui.screens.MediaLibraryScreen
import com.example.ui.screens.labs.LabsHubScreen
import com.example.ui.theme.QalamScribeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val vm: StudioViewModel = viewModel()
            val darkMode by vm.darkMode.collectAsStateWithLifecycle()
            val appLang by vm.appLanguage.collectAsStateWithLifecycle()

            QalamScribeTheme(darkTheme = darkMode) {
                val dir = if (appLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                    AcademiyatStudioApp(vm = vm)
                }
            }
        }
    }
}

private data class NavTab(
    val destination: AppDestination,
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val primaryNavTabs = listOf(
    NavTab(AppDestination.CREATE, "الإنشاء", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavTab(AppDestination.STUDIO, "المحرر", Icons.Rounded.VideoSettings, Icons.Outlined.VideoSettings),
    NavTab(AppDestination.MEDIA_LIBRARY, "الوسائط", Icons.Rounded.VideoLibrary, Icons.Outlined.VideoLibrary),
    NavTab(AppDestination.PROJECTS, "مشاريعي", Icons.Rounded.Folder, Icons.Outlined.Folder),
)

private val moreNavTabs = listOf(
    NavTab(AppDestination.LABS, "المختبرات", Icons.Rounded.Science, Icons.Outlined.Science),
    NavTab(AppDestination.SKETCHES, "الرسومات", Icons.Rounded.Palette, Icons.Outlined.Palette),
    NavTab(AppDestination.PRESENTATIONS, "العروض التقديمية", Icons.Rounded.Slideshow, Icons.Outlined.Slideshow),
    NavTab(AppDestination.CREATIVE_LIBRARY, "المكتبة الإبداعية", Icons.Rounded.Palette, Icons.Outlined.Palette),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AcademiyatStudioApp(vm: StudioViewModel) {
    val destination by vm.destination.collectAsStateWithLifecycle()
    val scriptInput by vm.scriptInput.collectAsStateWithLifecycle()
    val targetScenes by vm.targetScenes.collectAsStateWithLifecycle()
    val appLanguage by vm.appLanguage.collectAsStateWithLifecycle()
    val selectedAspect by vm.selectedAspect.collectAsStateWithLifecycle()
    val selectedTheme by vm.selectedTheme.collectAsStateWithLifecycle()
    val selectedFont by vm.selectedFont.collectAsStateWithLifecycle()
    val selectedHand by vm.selectedHand.collectAsStateWithLifecycle()
    val enableVoice by vm.enableVoice.collectAsStateWithLifecycle()
    val darkMode by vm.darkMode.collectAsStateWithLifecycle()
    val generationState by vm.generationState.collectAsStateWithLifecycle()

    val activeProject by vm.activeProject.collectAsStateWithLifecycle()
    val activeSceneIndex by vm.activeSceneIndex.collectAsStateWithLifecycle()
    val selectedElementId by vm.selectedElementId.collectAsStateWithLifecycle()
    val currentTimeSec by vm.currentTimeSec.collectAsStateWithLifecycle()
    val isPlaying by vm.isPlaying.collectAsStateWithLifecycle()
    val playbackSpeed by vm.playbackSpeed.collectAsStateWithLifecycle()
    val isFullscreen by vm.isFullscreen.collectAsStateWithLifecycle()
    val canUndo by vm.canUndo.collectAsStateWithLifecycle()
    val canRedo by vm.canRedo.collectAsStateWithLifecycle()
    val isRecordingAudio by vm.isRecordingAudio.collectAsStateWithLifecycle()
    val recordingElapsedSec by vm.recordingElapsedSec.collectAsStateWithLifecycle()
    val exportState by vm.exportState.collectAsStateWithLifecycle()
    val exportResolution by vm.exportResolution.collectAsStateWithLifecycle()
    val exportFps by vm.exportFps.collectAsStateWithLifecycle()
    val preferHevc by vm.preferHevc.collectAsStateWithLifecycle()
    val canPaste by vm.canPaste.collectAsStateWithLifecycle()
    val savedProjects by vm.savedProjects.collectAsStateWithLifecycle()
    val mediaAssets by vm.mediaAssets.collectAsStateWithLifecycle()
    val creativeAssets by vm.creativeAssets.collectAsStateWithLifecycle()
    val creativeAssetsLoading by vm.creativeAssetsLoading.collectAsStateWithLifecycle()
    val downloadingCreativeAssetId by vm.downloadingCreativeAssetId.collectAsStateWithLifecycle()
    val downloadedCreativeAssetIds by vm.downloadedCreativeAssetIds.collectAsStateWithLifecycle()
    val creativeAssetsMessage by vm.creativeAssetsMessage.collectAsStateWithLifecycle()
    val specialtyDrawingLibraryState by vm.specialtyDrawingLibraryState.collectAsStateWithLifecycle()
    val aiVisualGenerationState by vm.aiVisualGenerationState.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val selectedDomain by vm.selectedDomain.collectAsStateWithLifecycle()
    val contentProfile by vm.contentProfile.collectAsStateWithLifecycle()
    val activeLabId by vm.activeLabId.collectAsStateWithLifecycle()
    val explainAnswer by vm.explainAnswer.collectAsStateWithLifecycle()
    val isExplaining by vm.isExplaining.collectAsStateWithLifecycle()
    val selectedGeminiVoice by vm.selectedGeminiVoice.collectAsStateWithLifecycle()
    val isGeneratingVoice by vm.isGeneratingVoice.collectAsStateWithLifecycle()
    val voiceStatusText by vm.voiceStatusText.collectAsStateWithLifecycle()
    val voiceErrorText by vm.voiceErrorText.collectAsStateWithLifecycle()
    var showKnowledgeSheet by remember { mutableStateOf(false) }
    var showMoreDestinations by remember { mutableStateOf(false) }
    var showEducationDomains by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    if (destination != AppDestination.CREATE && !isFullscreen) {
        BackHandler { vm.navigateTo(AppDestination.CREATE) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                if (!isFullscreen) {
                    FloatingActionButton(onClick = { showEducationDomains = true }) {
                        Icon(Icons.Outlined.MenuBook, contentDescription = "مكتبة المجالات التعليمية")
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        primaryNavTabs.forEach { tab ->
                            val selected = destination == tab.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    showMoreDestinations = false
                                    vm.navigateTo(tab.destination)
                                },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.labelAr) },
                                label = { Text(tab.labelAr) },
                                modifier = Modifier.testTag("nav_${tab.destination.route}"),
                            )
                        }
                        val moreSelected = moreNavTabs.any { it.destination == destination }
                        NavigationBarItem(
                            selected = moreSelected,
                            onClick = { showMoreDestinations = true },
                            icon = { Icon(Icons.Rounded.MoreVert, contentDescription = "المزيد من الأقسام") },
                            label = { Text("المزيد") },
                            modifier = Modifier.testTag("nav_more"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxHeight()) {
                        Text(
                            "العمل",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                        primaryNavTabs.forEach { tab ->
                            val selected = destination == tab.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.navigateTo(tab.destination) },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.labelAr) },
                                label = { Text(tab.labelAr) },
                                modifier = Modifier.testTag("rail_${tab.destination.route}"),
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        Text(
                            "الموارد",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                        moreNavTabs.forEach { tab ->
                            val selected = destination == tab.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.navigateTo(tab.destination) },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.labelAr) },
                                label = { Text(tab.labelAr) },
                                modifier = Modifier.testTag("rail_${tab.destination.route}"),
                            )
                        }
                    }
                }

                Crossfade(targetState = destination, label = "academiyat_crossfade", modifier = Modifier.weight(1f)) { screen ->
                    when (screen) {
                        AppDestination.CREATE -> CreateStudioScreen(
                            scriptInput = scriptInput,
                            targetScenes = targetScenes,
                            selectedDomain = selectedDomain,
                            contentProfile = contentProfile,
                            language = appLanguage,
                            aspectRatio = selectedAspect,
                            selectedTheme = selectedTheme,
                            selectedFont = selectedFont,
                            handStyle = selectedHand,
                            enableVoice = enableVoice,
                            darkMode = darkMode,
                            generationState = generationState,
                            onScriptChange = vm::setScriptInput,
                            onTargetScenesChange = vm::setTargetScenes,
                            onDomainChange = vm::setSelectedDomain,
                            onContentProfileChange = vm::setContentProfile,
                            onOpenDomainLab = vm::openLab,
                            onLanguageChange = vm::setAppLanguage,
                            onAspectChange = vm::setSelectedAspect,
                            onThemeChange = vm::setSelectedTheme,
                            onFontChange = vm::setSelectedFont,
                            onHandChange = vm::setSelectedHand,
                            onEnableVoiceChange = vm::setEnableVoice,
                            onToggleDarkMode = vm::toggleDarkMode,
                            onGenerateAi = vm::generateWithAi,
                            onCancelGeneration = vm::cancelGeneration,
                            onSplitManual = vm::createFromVerbatimText,
                            onCreateBlank = vm::createBlankProject,
                            onOpenTemplate = { tpl -> vm.openProject(tpl, autoPlay = false) },
                            selectedGeminiVoice = selectedGeminiVoice,
                            onSelectGeminiVoice = vm::setGeminiVoice,
                        )
                        AppDestination.STUDIO -> EditorScreen(
                            project = activeProject,
                            activeSceneIndex = activeSceneIndex,
                            selectedElementId = selectedElementId,
                            currentTimeSec = currentTimeSec,
                            isPlaying = isPlaying,
                            playbackSpeed = playbackSpeed,
                            isFullscreen = isFullscreen,
                            canUndo = canUndo,
                            canRedo = canRedo,
                            isRecordingAudio = isRecordingAudio,
                            recordingElapsedSec = recordingElapsedSec,
                            exportState = exportState,
                            exportResolution = exportResolution,
                            onUndo = vm::undo,
                            onRedo = vm::redo,
                            onTogglePlayPause = vm::togglePlayPause,
                            onRestart = vm::restartPlayback,
                            onSelectScene = vm::selectScene,
                            onSeek = vm::seekToTime,
                            onCycleSpeed = vm::cycleSpeed,
                            onToggleFullscreen = vm::setFullscreen,
                            onSelectElement = vm::selectElement,
                            onMoveElementDelta = vm::moveElementDelta,
                            onUpdateElement = vm::updateElement,
                            onDuplicateElement = vm::duplicateElement,
                            onDeleteElement = vm::deleteElement,
                            onReorderElementZ = vm::reorderElementZ,
                            onAddText = { vm.addTextElement() },
                            onOpenSketches = { vm.navigateTo(AppDestination.SKETCHES) },
                            onAddShape = vm::addShapeElement,
                            onImportImage = vm::addImageElementFromUri,
                            onImportBackgroundImage = vm::setSceneBackgroundImageFromUri,
                            onClearBackgroundImage = vm::clearSceneBackgroundImage,
                            onRemoveImageBackground = vm::removeImageBackground,
                            onAddFreehand = vm::addFreehandElement,
                            onAddScene = vm::addScene,
                            onDeleteScene = vm::deleteActiveScene,
                            onMoveScene = vm::moveScene,
                            onUpdateSceneMeta = vm::updateActiveSceneMeta,
                            onChangeAspect = vm::setSelectedAspect,
                            onChangeTheme = vm::setSelectedTheme,
                            onChangeHand = vm::setSelectedHand,
                            onToggleVoice = vm::setEnableVoice,
                            onStartRecord = vm::startMicRecording,
                            onStopRecord = vm::stopMicRecordingAndAttach,
                            onPreviewClip = vm::previewAudioClip,
                            onDeleteClip = vm::deleteAudioClip,
                            onUpdateAudioClip = { clip -> vm.updateAudioClip(clip) },
                            onUpdateVideoClip = vm::updateVideoClip,
                            onDeleteVideoClip = vm::deleteVideoClip,
                            onCleanAudioClip = vm::cleanAudioClip,
                            aiVisualGenerationState = aiVisualGenerationState,
                            onGenerateAiVisual = vm::generateAiVisual,
                            onAddAiVisualPreview = vm::addAiVisualPreviewToActiveScene,
                            onClearAiVisualPreview = vm::clearAiVisualPreview,
                            onReviseAiVisual = vm::reviseAiVisual,
                            onUndoAiVisualRevision = vm::undoAiVisualRevision,
                            onImportMusic = vm::attachMusicUri,
                            onImportAudioClip = vm::importAudioClip,
                            onMusicVolumeChange = vm::setMusicVolume,
                            onRemoveMusic = vm::removeMusic,
                            onSetMusicDuckingEnabled = vm::setMusicDuckingEnabled,
                            onSetMusicDuckingLevel = vm::setMusicDuckingLevel,
                            onSetMusicDuckingAttack = vm::setMusicDuckingAttackMs,
                            onSetMusicDuckingRelease = vm::setMusicDuckingReleaseMs,
                            onExportJson = vm::exportProjectJsonToUri,
                            onSetExportResolution = vm::setExportResolution,
                            onExportMp4 = vm::exportActiveProject,
                            onCopyAiVideoPromptPack = vm::copyAiVideoPromptPack,
                            onCancelExport = vm::cancelExport,
                            onDismissExport = vm::dismissExportBanner,
                            onPermissionDenied = { vm.showToast("يرجى السماح بصلاحية الميكروفون لتسجيل التعليق الصوتي") },
                            onCreateBlank = vm::createBlankProject,
                            onGoToCreate = { vm.navigateTo(AppDestination.CREATE) },
                            onOpenKnowledge = { showKnowledgeSheet = true },
                            onOpenDomainLab = vm::openLab,
                            selectedGeminiVoice = selectedGeminiVoice,
                            isGeneratingVoice = isGeneratingVoice,
                            voiceStatusText = voiceStatusText,
                            voiceErrorText = voiceErrorText,
                            onSelectGeminiVoice = vm::setGeminiVoice,
                            onGenerateGeminiVoiceScene = vm::generateGeminiVoiceForActiveScene,
                            onGenerateGeminiVoiceAll = vm::generateGeminiVoiceForAllScenes,
                            exportFps = exportFps,
                            preferHevc = preferHevc,
                            supportsHevc = vm.exportCapabilities.supportsHevc,
                            supports1080p = vm.exportCapabilities.supports1080p,
                            freeStorageMb = vm.exportCapabilities.freeStorageMb,
                            canPaste = canPaste,
                            onSetExportFps = vm::setExportFps,
                            onSetPreferHevc = vm::setPreferHevc,
                            onCopyElement = vm::copyElementToClipboard,
                            onPasteElement = vm::pasteElementFromClipboard,
                            onSplitElement = vm::splitElementAtTime,
                            onToggleElementVisibility = vm::toggleElementVisibility,
                            onToggleElementLock = vm::toggleElementLock,
                        )
                        AppDestination.PRESENTATIONS -> PresentationStudioScreen(
                            modifier = Modifier.fillMaxSize(),
                        )
                        AppDestination.LABS -> LabsHubScreen(
                            initialLabId = activeLabId,
                            onInsertSnapshotToBoard = vm::insertLabSnapshotToBoard,
                            onNotify = vm::showToast,
                        )
                        AppDestination.SKETCHES -> SketchesScreen(
                            hasActiveProject = activeProject != null,
                            onUseSketch = vm::addSketchElement,
                            specialtyLibraryState = specialtyDrawingLibraryState,
                            onLoadSpecialtyLibrary = vm::loadSpecialtyDrawingLibrary,
                            onRetryLoadSpecialtyLibrary = vm::retryLoadSpecialtyDrawingLibrary,
                            onInstallSpecialtyPack = vm::installSpecialtyDrawingPack,
                            onCloseSpecialtyPack = vm::clearSelectedSpecialtyDrawingPack,
                            onInsertSpecialtyDrawing = vm::addEducationalDrawingFromPng,
                        )
                        AppDestination.CREATIVE_LIBRARY -> CreativeAssetLibraryScreen(
                            assets = creativeAssets,
                            loading = creativeAssetsLoading,
                            downloadingAssetId = downloadingCreativeAssetId,
                            downloadedIds = downloadedCreativeAssetIds,
                            canApplyAnimation = selectedElementId != null,
                            message = creativeAssetsMessage,
                            onRefresh = vm::refreshCreativeAssets,
                            onDownloadAndUse = vm::downloadAndUseCreativeAsset,
                        )
                        AppDestination.MEDIA_LIBRARY -> MediaLibraryScreen(
                            assets = mediaAssets,
                            hasActiveProject = activeProject != null,
                            onImport = vm::importMediaAssets,
                            onInsert = vm::addMediaAssetToActiveProject,
                            onUpdateMetadata = vm::updateMediaAssetMetadata,
                            onDelete = vm::deleteMediaAsset,
                        )
                        AppDestination.PROJECTS -> StudioProjectsScreen(
                            projects = savedProjects,
                            onOpenProject = { vm.openProject(it, autoPlay = false) },
                            onDuplicateProject = vm::duplicateProject,
                            onDeleteProject = vm::deleteProject,
                            onImportJson = vm::importProjectJsonFromUri,
                            onCreateNew = vm::createBlankProject,
                        )
                    }
                }
            }
        }
        if (showMoreDestinations) {
            ModalBottomSheet(onDismissRequest = { showMoreDestinations = false }) {
                Column {
                    Text(
                        "الأقسام الأخرى",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    moreNavTabs.forEach { tab ->
                        val selected = destination == tab.destination
                        ListItem(
                            headlineContent = { Text(tab.labelAr) },
                            leadingContent = {
                                Icon(
                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            supportingContent = if (selected) ({ Text("القسم المفتوح حالياً") }) else null,
                            modifier = Modifier
                                .testTag("nav_${tab.destination.route}")
                                .clickable {
                                    showMoreDestinations = false
                                    vm.navigateTo(tab.destination)
                                },
                        )
                    }
                }
            }
        }

        val currentProj = activeProject
        if (showKnowledgeSheet && currentProj != null) {
            ProjectKnowledgeSheet(
                project = currentProj,
                explainAnswer = explainAnswer,
                isExplaining = isExplaining,
                onAskExplain = vm::askExplainAnything,
                onDismiss = { showKnowledgeSheet = false },
            )
        }

        if (showEducationDomains) {
            EducationDomainsDialog(
                onDismiss = { showEducationDomains = false },
                onInsertUniverseTrack = { lessonBrief ->
                    vm.setScriptInput(lessonBrief)
                    vm.navigateTo(AppDestination.CREATE)
                    showEducationDomains = false
                    vm.showToast("تم إدراج المسار من الموسوعة في نص الدرس. راجعه قبل إنشاء المشاهد.")
                },
                onInsertUniverseDrawing = { trackTitle, variant, pngBytes ->
                    val drawingType = when (variant) {
                        1 -> "خريطة المفاهيم"
                        2 -> "مخطط التدفق"
                        3 -> "المخطط التخصصي"
                        else -> "رسم تعليمي"
                    }
                    vm.addEducationalDrawingFromPng(pngBytes, "$trackTitle — $drawingType")
                    vm.navigateTo(AppDestination.STUDIO)
                    showEducationDomains = false
                },
                onUseTrack = { track ->
                    val lessonBrief = buildString {
                        appendLine(track.titleAr)
                        appendLine(track.titleEn)
                        appendLine()
                        appendLine("المجال: " + track.familyTitleAr + " — " + track.subjectAreaAr)
                        appendLine("محور الكفاية: " + track.competencyFocusAr)
                        appendLine("سياق التعلم: " + track.learningContextAr)
                        appendLine()
                        appendLine("الأهداف التعليمية:")
                        track.learningObjectivesAr.forEachIndexed { index, objective ->
                            appendLine((index + 1).toString() + ". " + objective)
                        }
                        appendLine()
                        appendLine("المواصفات الرسومية المطلوبة:")
                        track.drawingSpecs.forEachIndexed { index, spec ->
                            appendLine((index + 1).toString() + ". " + spec.optString("titleAr") + ": " + spec.optString("briefAr"))
                        }
                        appendLine()
                        appendLine("المجسمات ثلاثية الأبعاد:")
                        track.threeDSpecs.forEachIndexed { index, spec ->
                            appendLine((index + 1).toString() + ". " + spec.optString("purposeAr"))
                        }
                        appendLine()
                        appendLine("خطط الأنيميشن:")
                        track.animationSpecs.forEachIndexed { index, spec ->
                            appendLine((index + 1).toString() + ". " + spec.optString("type") + " — " + spec.optInt("durationSeconds") + " ثانية")
                        }
                        appendLine()
                        appendLine("سيناريوهات المحاكاة:")
                        track.simulationSpecs.forEachIndexed { index, spec ->
                            appendLine((index + 1).toString() + ". " + spec.optString("purposeAr"))
                        }
                        appendLine()
                        appendLine("أنواع التقييم:")
                        track.assessmentBlueprint.optJSONArray("questionTypes")?.let { questions ->
                            for (index in 0 until questions.length()) appendLine("• " + questions.optString(index))
                        }
                        appendLine()
                        appendLine("ملاحظة السلامة: يجب مراجعة المحتوى من مختص مؤهل قبل استخدامه كتوجيه عملي.")
                    }
                    vm.setScriptInput(lessonBrief)
                    vm.navigateTo(AppDestination.CREATE)
                    showEducationDomains = false
                    vm.showToast("تم إدراج المسار التعليمي في نص الدرس. راجعه قبل إنشاء المشاهد.")
                },
            )
        }
    }
}
