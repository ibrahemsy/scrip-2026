package com.example.ui

import android.app.Application
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.media.MediaMetadataRetriever
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.StudioAiGenerator
import com.example.ai.AiVisualKind
import com.example.ai.AiVisualPreview
import com.example.ai.AiVisualGenerationState
import com.example.ai.calculateAiVisualInSampleSize
import com.example.audio.AudioStudioController
import com.example.audio.AudioPlaybackTiming
import com.example.data.StudioRepository
import com.example.data.MediaAsset
import com.example.data.MediaAssetType
import com.example.data.MediaLibraryRepository
import com.example.export.StudioVideoExporter
import com.example.export.AiVideoPromptPackBuilder
import com.example.export.AudioNoiseReducer
import com.example.export.EXPORT_AUDIO_SAMPLE_RATE
import com.example.export.StudioAudioMixer
import com.example.model.AppDestination
import com.example.model.AppLanguage
import com.example.model.AspectRatioPreset
import com.example.model.AudioClip
import com.example.model.VideoClip
import com.example.model.AudioKind
import com.example.model.BoardFontStyle
import com.example.model.BoardTheme
import com.example.model.CameraKeyframe
import com.example.model.CanvasElement
import com.example.model.CustomStroke
import com.example.model.ContentWorkflowProfile
import com.example.model.AiAssistanceMode
import com.example.model.ElementAnimation
import com.example.model.ElementType
import com.example.model.ExportResolution
import com.example.model.ExportState
import com.example.model.GenerationState
import com.example.model.HandStyle
import com.example.model.ShapeKind
import com.example.model.SketchAccent
import com.example.model.StudioJsonCodec
import com.example.model.StudioProject
import com.example.model.StudioScene
import com.example.model.TransitionType
import com.example.model.SceneVisualFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

import com.example.audio.GeminiVoicePreset
import com.example.audio.GeminiVoiceSynthesizer
import com.example.model.StudioLayoutReflow
import com.example.drawing.EducationDrawingRasterizer
import com.example.drawing.SpecialtyDrawingLibraryRepository
import com.example.drawing.SpecialtyDrawingLibraryUiState
import com.example.drawing.SpecialtyDrawingPackInfo
import com.example.drawing.ImageToPenDrawing
import com.example.drawing.ImageBackgroundRemover
import com.example.creative.CreativeAssetRepository
import com.example.creative.CreativeAssetType
import com.example.creative.CreativeRemoteAsset

private const val TAG = "StudioViewModel"

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StudioRepository(application)
    private val mediaLibrary = MediaLibraryRepository(application)
    private val creativeAssetRepository = CreativeAssetRepository(application)
    private val specialtyDrawingRepository = SpecialtyDrawingLibraryRepository(application)
    private val aiGenerator = StudioAiGenerator()
    private val exporter = StudioVideoExporter(application)
    private val audio = AudioStudioController(application)
    private val geminiVoice = GeminiVoiceSynthesizer(application)

    val savedProjects: StateFlow<List<StudioProject>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val mediaAssets: StateFlow<List<MediaAsset>> = mediaLibrary.assets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _creativeAssets = MutableStateFlow(creativeAssetRepository.loadCachedCatalog())
    val creativeAssets: StateFlow<List<CreativeRemoteAsset>> = _creativeAssets.asStateFlow()
    private val _creativeAssetsLoading = MutableStateFlow(false)
    val creativeAssetsLoading: StateFlow<Boolean> = _creativeAssetsLoading.asStateFlow()
    private val _downloadingCreativeAssetId = MutableStateFlow<String?>(null)
    val downloadingCreativeAssetId: StateFlow<String?> = _downloadingCreativeAssetId.asStateFlow()
    private val _downloadedCreativeAssetIds = MutableStateFlow(_creativeAssets.value.filter(creativeAssetRepository::isDownloaded).map{it.id}.toSet())
    val downloadedCreativeAssetIds: StateFlow<Set<String>> = _downloadedCreativeAssetIds.asStateFlow()
    private val _creativeAssetsMessage = MutableStateFlow<String?>(null)
    val creativeAssetsMessage: StateFlow<String?> = _creativeAssetsMessage.asStateFlow()

    private val _specialtyDrawingLibraryState = MutableStateFlow(SpecialtyDrawingLibraryUiState())
    val specialtyDrawingLibraryState: StateFlow<SpecialtyDrawingLibraryUiState> =
        _specialtyDrawingLibraryState.asStateFlow()
    private var specialtyDrawingLibraryJob: Job? = null

    private val _aiVisualGenerationState = MutableStateFlow(AiVisualGenerationState())
    val aiVisualGenerationState: StateFlow<AiVisualGenerationState> = _aiVisualGenerationState.asStateFlow()
    private var aiVisualGenerationJob: Job? = null

    private val _destination = MutableStateFlow(AppDestination.CREATE)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _darkMode = MutableStateFlow(false)
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    private val _appLanguage = MutableStateFlow(AppLanguage.AR)
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    // Create / AI Studio state
    private val _selectedDomain = MutableStateFlow(com.example.model.StudioDomain.GENERAL)
    val selectedDomain: StateFlow<com.example.model.StudioDomain> = _selectedDomain.asStateFlow()

    private val _contentProfile = MutableStateFlow(ContentWorkflowProfile())
    val contentProfile: StateFlow<ContentWorkflowProfile> = _contentProfile.asStateFlow()

    private val _activeLabId = MutableStateFlow("studio3d")
    val activeLabId: StateFlow<String> = _activeLabId.asStateFlow()

    private val _explainAnswer = MutableStateFlow("")
    val explainAnswer: StateFlow<String> = _explainAnswer.asStateFlow()

    private val _isExplaining = MutableStateFlow(false)
    val isExplaining: StateFlow<Boolean> = _isExplaining.asStateFlow()

    private val _scriptInput = MutableStateFlow("")
    val scriptInput: StateFlow<String> = _scriptInput.asStateFlow()

    private val _targetScenes = MutableStateFlow(4)
    val targetScenes: StateFlow<Int> = _targetScenes.asStateFlow()

    private val _selectedTheme = MutableStateFlow(BoardTheme.WHITEBOARD)
    val selectedTheme: StateFlow<BoardTheme> = _selectedTheme.asStateFlow()

    private val _selectedAspect = MutableStateFlow(AspectRatioPreset.LANDSCAPE_16_9)
    val selectedAspect: StateFlow<AspectRatioPreset> = _selectedAspect.asStateFlow()

    private val _selectedFont = MutableStateFlow(BoardFontStyle.CAIRO)
    val selectedFont: StateFlow<BoardFontStyle> = _selectedFont.asStateFlow()

    private val _selectedHand = MutableStateFlow(HandStyle.MARKER)
    val selectedHand: StateFlow<HandStyle> = _selectedHand.asStateFlow()

    private val _enableVoice = MutableStateFlow(true)
    val enableVoice: StateFlow<Boolean> = _enableVoice.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    // Active Editor state
    private val _activeProject = MutableStateFlow<StudioProject?>(null)
    val activeProject: StateFlow<StudioProject?> = _activeProject.asStateFlow()

    private val _activeSceneIndex = MutableStateFlow(0)
    val activeSceneIndex: StateFlow<Int> = _activeSceneIndex.asStateFlow()

    private val _selectedElementId = MutableStateFlow<String?>(null)
    val selectedElementId: StateFlow<String?> = _selectedElementId.asStateFlow()

    private val _currentTimeSec = MutableStateFlow(0f)
    val currentTimeSec: StateFlow<Float> = _currentTimeSec.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    private val _isRecordingAudio = MutableStateFlow(false)
    val isRecordingAudio: StateFlow<Boolean> = _isRecordingAudio.asStateFlow()

    private val _selectedGeminiVoice = MutableStateFlow(GeminiVoicePreset.KORE)
    val selectedGeminiVoice: StateFlow<GeminiVoicePreset> = _selectedGeminiVoice.asStateFlow()

    private val _isGeneratingVoice = MutableStateFlow(false)
    val isGeneratingVoice: StateFlow<Boolean> = _isGeneratingVoice.asStateFlow()

    private val _voiceStatusText = MutableStateFlow<String?>(null)
    val voiceStatusText: StateFlow<String?> = _voiceStatusText.asStateFlow()

    private val _voiceErrorText = MutableStateFlow<String?>(null)
    val voiceErrorText: StateFlow<String?> = _voiceErrorText.asStateFlow()

    private val _recordingElapsedSec = MutableStateFlow(0f)
    val recordingElapsedSec: StateFlow<Float> = _recordingElapsedSec.asStateFlow()

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _exportResolution = MutableStateFlow(ExportResolution.HD_720P)
    val exportResolution: StateFlow<ExportResolution> = _exportResolution.asStateFlow()

    private val _exportFps = MutableStateFlow(24)
    val exportFps: StateFlow<Int> = _exportFps.asStateFlow()

    private val _preferHevc = MutableStateFlow(false)
    val preferHevc: StateFlow<Boolean> = _preferHevc.asStateFlow()

    val exportCapabilities = exporter.inspectCapabilities()

    private val _clipboardElement = MutableStateFlow<CanvasElement?>(null)
    private val _canPaste = MutableStateFlow(false)
    val canPaste: StateFlow<Boolean> = _canPaste.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Undo / Redo stacks (capped at 25 snapshots)
    private val undoStack = ArrayDeque<StudioProject>()
    private val redoStack = ArrayDeque<StudioProject>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private var playbackJob: Job? = null
    private var recordTimerJob: Job? = null
    private var generationJob: Job? = null
    private var exportJob: Job? = null

    fun navigateTo(dest: AppDestination) {
        if (dest != AppDestination.STUDIO) {
            pausePlayback()
            _isFullscreen.value = false
        }
        _destination.value = dest
    }

    fun toggleDarkMode() { _darkMode.value = !_darkMode.value }

    fun setAppLanguage(lang: AppLanguage) {
        _appLanguage.value = lang
        _activeProject.value?.let { proj ->
            mutateProject(pushUndo = true) { it.copy(language = lang) }
        }
    }

    fun setScriptInput(text: String) {
        _scriptInput.value = text
        if (_generationState.value is GenerationState.Error) _generationState.value = GenerationState.Idle
    }

    fun setTargetScenes(count: Int) { _targetScenes.value = count.coerceIn(2, 8) }
    fun setContentProfile(profile: ContentWorkflowProfile) {
        _contentProfile.value = profile
        _activeProject.value?.let { mutateProject(pushUndo = true) { current -> current.copy(contentProfile = profile) } }
    }
    fun setExportResolution(res: ExportResolution) { _exportResolution.value = res }

    fun setSelectedDomain(domain: com.example.model.StudioDomain) {
        _selectedDomain.value = domain
        _selectedTheme.value = domain.defaultTheme
        _activeLabId.value = domain.suggestedLabId
        _activeProject.value?.let { mutateProject(pushUndo = true) { p -> p.copy(domain = domain) } }
    }

    fun openLab(labId: String) {
        pausePlayback()
        _activeLabId.value = labId
        _destination.value = AppDestination.LABS
    }

    fun insertLabSnapshotToBoard(uri: Uri, title: String) {
        if (_activeProject.value == null) createBlankProject()
        addImageElementFromUri(uri)
        _destination.value = AppDestination.STUDIO
        _toastMessage.value = "تم إدراج لقطة «$title» داخل مشهد السبورة"
    }

    fun askExplainAnything(topic: String, levelAr: String) {
        if (_contentProfile.value.aiAssistanceMode == AiAssistanceMode.OFF) {
            _toastMessage.value = "المساعدة بالذكاء الاصطناعي متوقفة لهذا المشروع."
            return
        }
        val domain = _activeProject.value?.domain ?: _selectedDomain.value
        val lang = _activeProject.value?.language ?: _appLanguage.value
        viewModelScope.launch {
            _isExplaining.value = true
            _explainAnswer.value = ""
            try {
                _explainAnswer.value = aiGenerator.explainConcept(topic, domain, levelAr, lang)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _explainAnswer.value = "تعذر الحصول على الشرح الآن: ${e.localizedMessage ?: "تحقق من الشبكة"}"
            } finally {
                _isExplaining.value = false
            }
        }
    }

    fun setSelectedTheme(theme: BoardTheme) {
        _selectedTheme.value = theme
        _activeProject.value?.let { mutateProject(pushUndo = true) { p -> p.copy(boardTheme = theme) } }
    }

    fun setSelectedAspect(aspect: AspectRatioPreset) {
        val prev = _selectedAspect.value
        _selectedAspect.value = aspect
        _activeProject.value?.let { proj ->
            if (proj.aspectRatio != aspect) {
                val reflowed = proj.scenes.map { StudioLayoutReflow.reflowSceneForAspect(it, aspect) }
                mutateProject(pushUndo = true) { p -> p.copy(aspectRatio = aspect, scenes = reflowed) }
                if (prev != aspect) {
                    _toastMessage.value = "تم تحويل الفيديو إلى ${aspect.orientationLabelAr} وإعادة ترتيب العناصر"
                }
            }
        }
    }

    fun setGeminiVoice(voice: GeminiVoicePreset) {
        _selectedGeminiVoice.value = voice
        _voiceErrorText.value = null
        _activeProject.value?.let {
            mutateProject(pushUndo = false) { p -> p.copy(geminiVoiceName = voice.id) }
        }
    }

    fun clearVoiceError() { _voiceErrorText.value = null }

    fun generateGeminiVoiceForActiveScene() {
        if (_contentProfile.value.aiAssistanceMode == AiAssistanceMode.OFF) {
            _voiceErrorText.value = "فعّل المساعدة بالذكاء الاصطناعي لهذا المشروع أولاً."
            return
        }
        val scene = activeSceneOrNull() ?: return
        val proj = _activeProject.value ?: return
        val text = scene.narration.ifBlank { scene.title }.trim()
        if (text.isBlank()) {
            _voiceErrorText.value = "أضف نص تعليق صوتي للمشهد أولاً من إعدادات المشهد."
            return
        }
        val voice = _selectedGeminiVoice.value
        viewModelScope.launch {
            pausePlayback()
            _isGeneratingVoice.value = true
            _voiceErrorText.value = null
            _voiceStatusText.value = "جاري توليد صوت جميني الصافي (${voice.labelAr})..."
            try {
                val result = geminiVoice.synthesizeToFile(text, voice, proj.language)
                val clip = AudioClip(
                    label = "صوت جميني: ${voice.labelAr} (${String.format("%.1f", result.durationSec)}ث)",
                    kind = AudioKind.VOICEOVER,
                    filePath = result.filePath,
                    startTimeSec = 0f,
                    durationSec = result.durationSec,
                    volume = 1f,
                )
                mutateActiveScene(pushUndo = true) { s ->
                    val otherClips = s.audioClips.filterNot { it.kind == AudioKind.VOICEOVER && it.label.startsWith("صوت جميني:") }
                    val newDur = maxOf(s.durationSec, result.durationSec + 0.6f).coerceAtMost(30f)
                    s.copy(audioClips = otherClips + clip, durationSec = newDur)
                }
                audio.playVoiceFile(result.filePath, 1f)
                _toastMessage.value = "تم توليد صوت جميني الصافي وإرفاقه بالمشهد"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini voice synthesis failed", e)
                _voiceErrorText.value = e.localizedMessage ?: "تعذر توليد صوت جميني الصافي الآن."
            } finally {
                _isGeneratingVoice.value = false
                _voiceStatusText.value = null
            }
        }
    }

    fun generateGeminiVoiceForAllScenes() {
        if (_contentProfile.value.aiAssistanceMode == AiAssistanceMode.OFF) {
            _voiceErrorText.value = "فعّل المساعدة بالذكاء الاصطناعي لهذا المشروع أولاً."
            return
        }
        val proj = _activeProject.value ?: return
        if (proj.scenes.isEmpty()) return
        val voice = _selectedGeminiVoice.value
        viewModelScope.launch {
            pausePlayback()
            _isGeneratingVoice.value = true
            _voiceErrorText.value = null
            var okCount = 0
            try {
                val updatedScenes = proj.scenes.toMutableList()
                for (i in updatedScenes.indices) {
                    val s = updatedScenes[i]
                    val text = s.narration.ifBlank { s.title }.trim()
                    if (text.isBlank()) continue
                    _voiceStatusText.value = "توليد صوت المشهد ${i + 1} من ${updatedScenes.size}..."
                    val res = geminiVoice.synthesizeToFile(text, voice, proj.language)
                    val clip = AudioClip(
                        label = "صوت جميني: ${voice.labelAr} (${String.format("%.1f", res.durationSec)}ث)",
                        kind = AudioKind.VOICEOVER,
                        filePath = res.filePath,
                        startTimeSec = 0f,
                        durationSec = res.durationSec,
                        volume = 1f,
                    )
                    val otherClips = s.audioClips.filterNot { it.kind == AudioKind.VOICEOVER && it.label.startsWith("صوت جميني:") }
                    updatedScenes[i] = s.copy(
                        audioClips = otherClips + clip,
                        durationSec = maxOf(s.durationSec, res.durationSec + 0.6f).coerceAtMost(30f),
                    )
                    okCount++
                }
                mutateProject(pushUndo = true) { it.copy(scenes = updatedScenes, geminiVoiceName = voice.id) }
                _toastMessage.value = "تم توليد صوت جميني الصافي لـ $okCount مشاهد"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Batch Gemini voice failed", e)
                _voiceErrorText.value = e.localizedMessage ?: "توقف توليد الصوت: تحقق من الاتصال."
            } finally {
                _isGeneratingVoice.value = false
                _voiceStatusText.value = null
            }
        }
    }

    fun setSelectedFont(font: BoardFontStyle) {
        _selectedFont.value = font
        _activeProject.value?.let { mutateProject(pushUndo = true) { p -> p.copy(fontStyle = font) } }
    }

    fun setSelectedHand(hand: HandStyle) {
        _selectedHand.value = hand
        _activeProject.value?.let { mutateProject(pushUndo = true) { p -> p.copy(handStyle = hand) } }
    }

    fun setEnableVoice(enabled: Boolean) {
        _enableVoice.value = enabled
        if (!enabled) audio.stopAllPlayback()
        _activeProject.value?.let { mutateProject(pushUndo = false) { p -> p.copy(enableVoice = enabled) } }
    }

    fun clearToast() { _toastMessage.value = null }
    fun showToast(msg: String) { _toastMessage.value = msg }

    private fun pushHistory(prev: StudioProject) {
        undoStack.addLast(prev)
        if (undoStack.size > 25) undoStack.removeFirst()
        redoStack.clear()
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = false
    }

    private fun mutateProject(pushUndo: Boolean, transform: (StudioProject) -> StudioProject) {
        val current = _activeProject.value ?: return
        val next = transform(current)
        if (next == current) return
        if (pushUndo) pushHistory(current)
        _activeProject.value = next
        saveSilently(next)
    }

    private fun mutateActiveScene(pushUndo: Boolean, transform: (StudioScene) -> StudioScene) {
        mutateProject(pushUndo) { proj ->
            val idx = _activeSceneIndex.value.coerceIn(0, proj.scenes.lastIndex)
            val updatedScenes = proj.scenes.toMutableList()
            updatedScenes[idx] = transform(updatedScenes[idx])
            proj.copy(scenes = updatedScenes)
        }
    }

    fun undo() {
        val current = _activeProject.value ?: return
        if (undoStack.isEmpty()) return
        redoStack.addLast(current)
        val restored = undoStack.removeLast()
        _activeProject.value = restored
        _activeSceneIndex.value = _activeSceneIndex.value.coerceIn(0, (restored.scenes.lastIndex).coerceAtLeast(0))
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
        saveSilently(restored)
    }

    fun redo() {
        val current = _activeProject.value ?: return
        if (redoStack.isEmpty()) return
        undoStack.addLast(current)
        val restored = redoStack.removeLast()
        _activeProject.value = restored
        _activeSceneIndex.value = _activeSceneIndex.value.coerceIn(0, (restored.scenes.lastIndex).coerceAtLeast(0))
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
        saveSilently(restored)
    }

    // --- AI Generation & Manual Split ---

    fun generateWithAi() {
        val text = _scriptInput.value.trim()
        if (_contentProfile.value.aiAssistanceMode == AiAssistanceMode.OFF) {
            _generationState.value = GenerationState.Error("المساعدة بالذكاء الاصطناعي متوقفة. غيّر وضع المساعدة إلى عند الطلب أو الإرشاد.")
            return
        }
        if (text.length < 4) {
            _generationState.value = GenerationState.Error("يرجى كتابة موضوع الدرس أو النص أولاً (4 أحرف على الأقل).")
            return
        }
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _generationState.value = GenerationState.Generating("جاري تحليل النص وتجهيز المشاهد...")
            try {
                val project = aiGenerator.generateStudioProject(
                    sourceText = text,
                    targetScenes = _targetScenes.value,
                    domain = _selectedDomain.value,
                    language = _appLanguage.value,
                    aspectRatio = _selectedAspect.value,
                    boardTheme = _selectedTheme.value,
                    fontStyle = _selectedFont.value,
                    handStyle = _selectedHand.value,
                    enableVoice = _enableVoice.value,
                    contentProfile = _contentProfile.value,
                    onStatus = { status, preview ->
                        _generationState.value = GenerationState.Generating(status, preview)
                    }
                ).copy(
                    geminiVoiceName = _selectedGeminiVoice.value.id,
                    contentProfile = _contentProfile.value,
                )
                repository.save(project)
                _generationState.value = GenerationState.Idle
                openProject(project, autoPlay = true)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timeout", e)
                _generationState.value = GenerationState.Error("انتهت مهلة الاتصال بالذكاء الاصطناعي. تحقق من الشبكة أو قلل عدد المشاهد.")
            } catch (e: CancellationException) {
                _generationState.value = GenerationState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _generationState.value = GenerationState.Error(e.localizedMessage ?: "تعذر إنشاء المشروع بالذكاء الاصطناعي.")
            }
        }
    }

    fun cancelGeneration() {
        generationJob?.cancel()
        _generationState.value = GenerationState.Idle
    }

    fun createFromVerbatimText() {
        val text = _scriptInput.value.trim()
        if (text.length < 4) {
            _generationState.value = GenerationState.Error("يرجى كتابة النص أولاً لتقسيمه.")
            return
        }
        val project = StudioAiGenerator.splitLocally(
            sourceText = text,
            language = _appLanguage.value,
            aspectRatio = _selectedAspect.value,
            boardTheme = _selectedTheme.value,
            fontStyle = _selectedFont.value,
            handStyle = _selectedHand.value,
            enableVoice = _enableVoice.value,
        ).copy(contentProfile = _contentProfile.value)
        saveSilently(project)
        _generationState.value = GenerationState.Idle
        openProject(project, autoPlay = true)
    }

    fun createBlankProject() {
        val project = StudioProject(
            title = "مشروع ${_selectedDomain.value.labelAr}",
            domain = _selectedDomain.value,
            language = _appLanguage.value,
            aspectRatio = _selectedAspect.value,
            boardTheme = _selectedTheme.value,
            fontStyle = _selectedFont.value,
            handStyle = _selectedHand.value,
            enableVoice = _enableVoice.value,
            geminiVoiceName = _selectedGeminiVoice.value.id,
            contentProfile = _contentProfile.value,
            scenes = listOf(
                StudioScene(
                    title = "المشهد 1",
                    durationSec = 8f,
                    elements = listOf(
                        CanvasElement(
                            type = ElementType.TEXT,
                            x = 0.5f,
                            y = 0.35f,
                            startTimeSec = 0.2f,
                            durationSec = 1.8f,
                            animation = ElementAnimation.TYPEWRITER,
                            colorHex = 0xFF14213D,
                            text = "عنوان الدرس الجديد",
                            fontSizeSp = 44f,
                            isBold = true,
                            widthNorm = 0.72f,
                            zIndex = 1,
                        ),
                        CanvasElement(
                            type = ElementType.SKETCH,
                            x = 0.5f,
                            y = 0.65f,
                            scale = 0.9f,
                            startTimeSec = 1.2f,
                            durationSec = 2.4f,
                            animation = ElementAnimation.DRAW_HAND,
                            colorHex = 0xFFD97706,
                            sketchId = "lightbulb",
                            zIndex = 2,
                        ),
                    ),
                )
            ),
        )
        saveSilently(project)
        openProject(project, autoPlay = false)
    }

    fun openProject(project: StudioProject, autoPlay: Boolean = false) {
        pausePlayback()
        undoStack.clear()
        redoStack.clear()
        _canUndo.value = false
        _canRedo.value = false
        _activeProject.value = project
        _selectedDomain.value = project.domain
        _appLanguage.value = project.language
        _selectedAspect.value = project.aspectRatio
        _selectedTheme.value = project.boardTheme
        _selectedFont.value = project.fontStyle
        _selectedHand.value = project.handStyle
        _enableVoice.value = project.enableVoice
        _contentProfile.value = project.contentProfile
        _selectedGeminiVoice.value = GeminiVoicePreset.fromId(project.geminiVoiceName)
        _activeSceneIndex.value = 0
        _selectedElementId.value = null
        _currentTimeSec.value = 0f
        _exportState.value = ExportState.Idle
        _destination.value = AppDestination.STUDIO
        if (autoPlay && project.scenes.isNotEmpty()) startPlayback()
    }

    fun renameActiveProject(newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isBlank()) return
        mutateProject(pushUndo = true) { it.copy(title = clean) }
    }

    fun duplicateProject(project: StudioProject) {
        val copy = project.copy(
            id = java.util.UUID.randomUUID().toString(),
            title = "${project.title} (نسخة)",
            updatedAtMillis = System.currentTimeMillis(),
        )
        saveSilently(copy)
        _toastMessage.value = "تم نسخ المشروع"
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repository.delete(id)
            if (_activeProject.value?.id == id) {
                pausePlayback()
                _activeProject.value = null
            }
            _toastMessage.value = "تم حذف المشروع"
        }
    }

    // --- Element Editing & Direct Canvas Manipulation ---

    fun selectElement(id: String?) { _selectedElementId.value = id }

    fun loadSpecialtyDrawingLibrary() {
        if (_specialtyDrawingLibraryState.value.loadingCatalog ||
            _specialtyDrawingLibraryState.value.packs.isNotEmpty()
        ) return
        specialtyDrawingLibraryJob?.cancel()
        _specialtyDrawingLibraryState.value = _specialtyDrawingLibraryState.value.copy(
            loadingCatalog = true,
            downloadedBytes = 0L,
            totalBytes = 0L,
            errorMessage = null,
        )
        specialtyDrawingLibraryJob = viewModelScope.launch {
            try {
                val packs = specialtyDrawingRepository.loadCatalog { downloaded, total ->
                    _specialtyDrawingLibraryState.value =
                        _specialtyDrawingLibraryState.value.copy(
                            downloadedBytes = downloaded,
                            totalBytes = total,
                        )
                }
                val installedIds = withContext(Dispatchers.IO) {
                    specialtyDrawingRepository.installedSpecialtyIds()
                }
                val installedArchive = withContext(Dispatchers.IO) {
                    specialtyDrawingRepository.isArchiveInstalled()
                }
                _specialtyDrawingLibraryState.value =
                    _specialtyDrawingLibraryState.value.copy(
                        loadingCatalog = false,
                        packs = packs,
                        installedSpecialtyIds = installedIds,
                        archiveInstalled = installedArchive,
                        downloadedBytes = 0L,
                        totalBytes = 0L,
                        errorMessage = null,
                    )
                _toastMessage.value =
                    "تم تحميل فهرس مكتبة الرسومات: ${packs.size} تخصصاً، ويمكن تثبيت 100 رسمة لكل تخصص عند الطلب."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.e(TAG, "Specialty drawing library load failed", failure)
                _specialtyDrawingLibraryState.value =
                    _specialtyDrawingLibraryState.value.copy(
                        loadingCatalog = false,
                        errorMessage = failure.localizedMessage ?: "تعذر تحميل مكتبة الرسومات.",
                    )
            } finally {
                specialtyDrawingLibraryJob = null
            }
        }
    }

    fun retryLoadSpecialtyDrawingLibrary() {
        _specialtyDrawingLibraryState.value = _specialtyDrawingLibraryState.value.copy(
            packs = emptyList(),
            selectedPack = null,
            errorMessage = null,
        )
        loadSpecialtyDrawingLibrary()
    }

    fun installSpecialtyDrawingPack(specialty: SpecialtyDrawingPackInfo) {
        if (_specialtyDrawingLibraryState.value.installingSpecialtyId != null) return
        viewModelScope.launch {
            _specialtyDrawingLibraryState.value =
                _specialtyDrawingLibraryState.value.copy(
                    installingSpecialtyId = specialty.specialtyId,
                    installedDrawings = 0,
                    totalDrawings = specialty.drawingCount,
                    selectedPack = null,
                    errorMessage = null,
                )
            try {
                val existing = withContext(Dispatchers.IO) {
                    specialtyDrawingRepository.loadInstalledPack(specialty)
                }
                val pack = existing ?: specialtyDrawingRepository.installSpecialtyPack(specialty) { count, total ->
                    _specialtyDrawingLibraryState.value =
                        _specialtyDrawingLibraryState.value.copy(
                            installedDrawings = count,
                            totalDrawings = total,
                        )
                }
                _specialtyDrawingLibraryState.value =
                    _specialtyDrawingLibraryState.value.copy(
                        installingSpecialtyId = null,
                        installedDrawings = pack.drawings.size,
                        totalDrawings = pack.drawings.size,
                        selectedPack = pack,
                        installedSpecialtyIds = _specialtyDrawingLibraryState.value.installedSpecialtyIds +
                            specialty.specialtyId,
                        errorMessage = null,
                    )
                _toastMessage.value = if (existing == null) {
                    "تم تثبيت 100 رسمة محلياً لتخصص «${specialty.titleAr}»."
                } else {
                    "حزمة «${specialty.titleAr}» مثبتة مسبقاً؛ فُتحت دون إعادة تنزيل."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.e(TAG, "Specialty pack installation failed: ${specialty.specialtyId}", failure)
                _specialtyDrawingLibraryState.value =
                    _specialtyDrawingLibraryState.value.copy(
                        installingSpecialtyId = null,
                        errorMessage = failure.localizedMessage ?: "تعذر تثبيت حزمة التخصص.",
                    )
            }
        }
    }

    fun clearSelectedSpecialtyDrawingPack() {
        _specialtyDrawingLibraryState.value =
            _specialtyDrawingLibraryState.value.copy(selectedPack = null, errorMessage = null)
    }

    fun addSketchElement(sketchId: String, labelAr: String) {
        if (_activeProject.value == null) {
            createBlankProject()
        }
        val scene = activeSceneOrNull() ?: return
        val maxZ = scene.elements.maxOfOrNull { it.zIndex } ?: 0
        val el = CanvasElement(
            type = ElementType.SKETCH,
            x = 0.5f,
            y = 0.5f,
            scale = 0.95f,
            startTimeSec = _currentTimeSec.value.coerceIn(0f, (scene.durationSec - 1f).coerceAtLeast(0f)),
            durationSec = 2.4f,
            animation = ElementAnimation.DRAW_HAND,
            colorHex = SketchAccent.AMBER.colorHex,
            sketchId = sketchId,
            zIndex = maxZ + 1,
        )
        mutateActiveScene(pushUndo = true) { it.copy(elements = it.elements + el) }
        _selectedElementId.value = el.id
        _destination.value = AppDestination.STUDIO
        _toastMessage.value = "تمت إضافة رسمة «$labelAr»"
    }

    fun addTextElement(initialText: String = "نص جديد") {
        val scene = activeSceneOrNull() ?: return
        val maxZ = scene.elements.maxOfOrNull { it.zIndex } ?: 0
        val el = CanvasElement(
            type = ElementType.TEXT,
            x = 0.5f,
            y = 0.42f,
            startTimeSec = _currentTimeSec.value.coerceIn(0f, (scene.durationSec - 1f).coerceAtLeast(0f)),
            durationSec = 2.0f,
            animation = ElementAnimation.TYPEWRITER,
            colorHex = 0xFF14213D,
            text = initialText,
            fontSizeSp = 34f,
            isBold = true,
            widthNorm = 0.58f,
            zIndex = maxZ + 1,
        )
        mutateActiveScene(pushUndo = true) { it.copy(elements = it.elements + el) }
        _selectedElementId.value = el.id
    }

    fun addShapeElement(kind: ShapeKind = ShapeKind.ARROW_RIGHT) {
        val scene = activeSceneOrNull() ?: return
        val maxZ = scene.elements.maxOfOrNull { it.zIndex } ?: 0
        val el = CanvasElement(
            type = ElementType.SHAPE,
            x = 0.5f,
            y = 0.5f,
            scale = 0.85f,
            startTimeSec = _currentTimeSec.value.coerceIn(0f, (scene.durationSec - 1f).coerceAtLeast(0f)),
            durationSec = 1.6f,
            animation = ElementAnimation.DRAW_HAND,
            colorHex = 0xFF0F766E,
            shapeKind = kind,
            zIndex = maxZ + 1,
        )
        mutateActiveScene(pushUndo = true) { it.copy(elements = it.elements + el) }
        _selectedElementId.value = el.id
    }

    /**
     * Imports a rasterized education-library SVG as a normal editable scene IMAGE.
     * The PNG is copied into app-private project media so it remains available offline.
     */
    fun addEducationalDrawingFromPng(pngBytes: ByteArray, drawingLabel: String) {
        val imageInfo = try {
            EducationDrawingRasterizer.validatePng(pngBytes)
        } catch (failure: IllegalArgumentException) {
            _toastMessage.value = failure.localizedMessage ?: "ملف PNG الناتج غير صالح."
            return
        }
        if (_activeProject.value == null) createBlankProject()
        val initialProject = _activeProject.value ?: return
        if (initialProject.scenes.isEmpty()) {
            _toastMessage.value = "أضف مشهداً إلى المشروع قبل إدراج الرسم."
            return
        }
        val requestedSceneIndex = _activeSceneIndex.value.coerceIn(0, initialProject.scenes.lastIndex)

        viewModelScope.launch {
            try {
                val localPath = withContext(Dispatchers.IO) {
                    val imageDir = File(getApplication<Application>().filesDir, "images").apply { mkdirs() }
                    val token = UUID.randomUUID().toString()
                    val temporaryFile = File(imageDir, "education-$token.tmp")
                    val imageFile = File(imageDir, "education-$token.png")
                    try {
                        FileOutputStream(temporaryFile).use { output ->
                            output.write(pngBytes)
                            output.fd.sync()
                        }
                        require(temporaryFile.length() == pngBytes.size.toLong() &&
                            imageInfo.byteCount == pngBytes.size
                        ) {
                            "لم تُحفظ كل بايتات صورة الرسم."
                        }
                        require(temporaryFile.renameTo(imageFile)) {
                            "تعذر حفظ صورة الرسم داخل مساحة التطبيق."
                        }
                        Uri.fromFile(imageFile).toString()
                    } catch (failure: Exception) {
                        temporaryFile.delete()
                        imageFile.delete()
                        throw failure
                    }
                }

                val currentProject = _activeProject.value
                if (currentProject?.id != initialProject.id ||
                    currentProject.scenes.getOrNull(requestedSceneIndex) == null
                ) {
                    Uri.parse(localPath).path?.let { File(it).delete() }
                    throw IllegalStateException("تغير المشروع النشط قبل إدراج الرسم. أعد المحاولة داخل المشروع المطلوب.")
                }
                val scene = currentProject.scenes[requestedSceneIndex]
                val maxZ = scene.elements.maxOfOrNull { it.zIndex } ?: 0
                val start = _currentTimeSec.value.coerceIn(
                    0f,
                    (scene.durationSec - 0.5f).coerceAtLeast(0f),
                )
                val element = CanvasElement(
                    type = ElementType.IMAGE,
                    x = 0.5f,
                    y = 0.5f,
                    scale = 0.95f,
                    startTimeSec = start,
                    durationSec = (scene.durationSec - start).coerceIn(0.5f, 3f),
                    animation = ElementAnimation.ZOOM_IN,
                    text = drawingLabel,
                    imageUri = localPath,
                    zIndex = maxZ + 1,
                )
                mutateProject(pushUndo = true) { project ->
                    if (project.id != initialProject.id ||
                        project.scenes.getOrNull(requestedSceneIndex) == null
                    ) return@mutateProject project
                    val updatedScenes = project.scenes.toMutableList()
                    updatedScenes[requestedSceneIndex] = updatedScenes[requestedSceneIndex].copy(
                        elements = updatedScenes[requestedSceneIndex].elements + element,
                    )
                    project.copy(scenes = updatedScenes)
                }
                _activeSceneIndex.value = requestedSceneIndex
                _selectedElementId.value = element.id
                _toastMessage.value = "تم إدراج «$drawingLabel» كصورة قابلة للتحريك والتكبير داخل المشهد."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.e(TAG, "Failed importing education drawing", failure)
                _toastMessage.value = failure.localizedMessage ?: "تعذر إدراج الرسم في المشهد."
            }
        }
    }

    fun removeImageBackground(elementId: String, tolerance: Float = 42f) {
        val scene = activeSceneOrNull() ?: return
        val element = scene.elements.firstOrNull { it.id == elementId && it.type == ElementType.IMAGE } ?: return
        val targetSceneId = scene.id
        viewModelScope.launch {
            try {
                val sourceBitmap = withContext(Dispatchers.IO) {
                    val app = getApplication<Application>()
                    val uri = Uri.parse(element.imageUri)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    app.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    } ?: throw IllegalArgumentException("تعذر فتح الصورة الأصلية.")
                    val maxDimension = 1800
                    var sample = 1
                    while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
                        sample *= 2
                    }
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                    }
                    app.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, options)
                    } ?: throw IllegalArgumentException("تعذر فك ترميز الصورة.")
                }
                val resultBitmap = try {
                    withContext(Dispatchers.Default) {
                        ImageBackgroundRemover.removeSolidBackground(sourceBitmap, tolerance)
                    }
                } finally {
                    sourceBitmap.recycle()
                }
                val processedPath = try {
                    withContext(Dispatchers.IO) {
                        val imageDirectory = File(getApplication<Application>().filesDir, "images").apply { mkdirs() }
                        val destination = File(imageDirectory, "cutout_${UUID.randomUUID()}.png")
                        destination.outputStream().use { output ->
                            check(resultBitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)) {
                                "تعذر حفظ الصورة بعد إزالة الخلفية."
                            }
                        }
                        Uri.fromFile(destination).toString()
                    }
                } finally {
                    resultBitmap.recycle()
                }
                mutateProject(pushUndo = true) { project ->
                    project.copy(
                        scenes = project.scenes.map { current ->
                            if (current.id != targetSceneId) current
                            else current.copy(
                                elements = current.elements.map { item ->
                                    if (item.id == elementId) item.copy(
                                        imageUri = processedPath,
                                        customStrokes = emptyList(),
                                        animation = ElementAnimation.ZOOM_IN,
                                    ) else item
                                },
                            )
                        },
                    )
                }
                _toastMessage.value = "تم قص الخلفية المتجانسة وحفظ صورة شفافة جديدة"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.e(TAG, "Image background removal failed", failure)
                _toastMessage.value = "تعذر قص الخلفية: ${failure.localizedMessage ?: "جرّب صورة بخلفية موحدة"}"
            }
        }
    }

    fun setSceneBackgroundImageFromUri(uri: Uri) {
        val targetSceneId = activeSceneOrNull()?.id ?: return
        viewModelScope.launch {
            try {
                val localPath = withContext(Dispatchers.IO) {
                    val app = getApplication<Application>()
                    val mime = app.contentResolver.getType(uri).orEmpty()
                    val extension = when (mime.lowercase()) {
                        "image/png" -> "png"
                        "image/webp" -> "webp"
                        "image/gif" -> "gif"
                        else -> "jpg"
                    }
                    val imageDirectory = File(app.filesDir, "images").apply { mkdirs() }
                    val destination = File(
                        imageDirectory,
                        "scene_background_${UUID.randomUUID()}.$extension",
                    )
                    val input = app.contentResolver.openInputStream(uri)
                        ?: throw IllegalArgumentException("تعذر فتح صورة الخلفية.")
                    input.use { source ->
                        FileOutputStream(destination).use { output -> source.copyTo(output) }
                    }
                    Uri.fromFile(destination).toString()
                }
                mutateProject(pushUndo = true) { project ->
                    project.copy(
                        scenes = project.scenes.map { scene ->
                            if (scene.id == targetSceneId) scene.copy(backgroundImageUri = localPath) else scene
                        },
                    )
                }
                _toastMessage.value = "تم استبدال خلفية المشهد بالصورة الجديدة"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.e(TAG, "Failed setting scene background image", failure)
                _toastMessage.value = "تعذر تعيين الخلفية: ${failure.localizedMessage ?: "تحقق من الصورة"}"
            }
        }
    }

    fun clearSceneBackgroundImage() {
        mutateActiveScene(pushUndo = true) { scene ->
            scene.copy(backgroundImageUri = "")
        }
        _toastMessage.value = "تمت إزالة صورة الخلفية"
    }

    fun addImageElementFromUri(uri: Uri) {
        val scene = activeSceneOrNull() ?: return
        viewModelScope.launch {
            // Persist a copy in app-private storage so the project stays valid offline & across restarts.
            val localPath = withContext(Dispatchers.IO) {
                try {
                    val imgDir = File(getApplication<Application>().filesDir, "images").apply { mkdirs() }
                    val outFile = File(imgDir, "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg")
                    val input = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?: throw IllegalArgumentException("تعذر فتح ملف الصورة.")
                    input.use { source ->
                        FileOutputStream(outFile).use { destination -> source.copyTo(destination) }
                    }
                    Uri.fromFile(outFile).toString()
                } catch (e: Exception) {
                    Log.e(TAG, "Failed copying imported image; retaining the original URI", e)
                    try {
                        getApplication<Application>().contentResolver.takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: Exception) {}
                    uri.toString()
                }
            }

            // Convert the raster image to editable vector paths off the UI thread. Keep a
            // decode/permission error separate from a valid image that simply has no traceable
            // visual contrast, so support diagnostics are actionable instead of misleading.
            val traceResult = withContext(Dispatchers.Default) {
                try {
                    ImageToPenDrawing.extract(getApplication(), Uri.parse(localPath)) to null
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    Log.w(TAG, "Automatic image tracing was unavailable; keeping the source image", failure)
                    emptyList<CustomStroke>() to (failure.localizedMessage ?: failure.javaClass.simpleName)
                }
            }
            val penStrokes = traceResult.first
            val traceFailure = traceResult.second

            val startTime = _currentTimeSec.value.coerceIn(0f, (scene.durationSec - 0.5f).coerceAtLeast(0f))
            val preferredDuration = if (penStrokes.isNotEmpty()) {
                (2.4f + penStrokes.size * 0.0035f).coerceIn(2.4f, 6.5f)
            } else {
                2.0f
            }
            val availableDuration = (scene.durationSec - startTime).coerceAtLeast(0.5f)
            val drawingDuration = minOf(preferredDuration, availableDuration).coerceAtLeast(0.5f)
            val maxZ = scene.elements.maxOfOrNull { it.zIndex } ?: 0
            val el = CanvasElement(
                type = ElementType.IMAGE,
                x = 0.5f,
                y = 0.5f,
                scale = 0.9f,
                startTimeSec = startTime,
                durationSec = drawingDuration,
                animation = if (penStrokes.isNotEmpty()) ElementAnimation.DRAW_HAND else ElementAnimation.ZOOM_IN,
                colorHex = 0xFF14213D,
                imageUri = localPath,
                customStrokes = penStrokes,
                zIndex = maxZ + 1,
            )
            mutateActiveScene(pushUndo = true) { it.copy(elements = it.elements + el) }
            _selectedElementId.value = el.id
            _toastMessage.value = if (penStrokes.isNotEmpty()) {
                "نجح تحليل الصورة واستخراج ${penStrokes.size} مسار قلم. اضغط زر التشغيل ▶ لمشاهدة اليد وهي ترسمها تدريجياً."
            } else if (traceFailure != null) {
                "تعذر تحليل ملف الصورة: ${traceFailure.take(120)}. أُدرجت الصورة كما هي؛ جرّب حفظها بصيغة PNG أو JPEG ثم أعد المحاولة."
            } else {
                "لم نعثر على تفاصيل مرئية كافية لتحويلها إلى مسارات قلم؛ أُبقيت الصورة كما هي. جرّب صورة غير فارغة وبها اختلاف واضح بين العنصر والخلفية."
            }
        }
    }

    fun addFreehandElement(strokes: List<CustomStroke>, colorHex: Long) {
        if (strokes.isEmpty()) return
        val scene = activeSceneOrNull() ?: return
        val maxZ = scene.elements.maxOfOrNull { it.zIndex } ?: 0
        val el = CanvasElement(
            type = ElementType.FREEHAND,
            x = 0.5f,
            y = 0.5f,
            scale = 1.0f,
            startTimeSec = _currentTimeSec.value.coerceIn(0f, (scene.durationSec - 1f).coerceAtLeast(0f)),
            durationSec = 2.6f,
            animation = ElementAnimation.DRAW_HAND,
            colorHex = colorHex,
            customStrokes = strokes,
            zIndex = maxZ + 1,
        )
        mutateActiveScene(pushUndo = true) { it.copy(elements = it.elements + el) }
        _selectedElementId.value = el.id
        _toastMessage.value = "تمت إضافة رسمك اليدوي"
    }

    fun updateElement(updated: CanvasElement, pushUndo: Boolean = true) {
        mutateActiveScene(pushUndo = pushUndo) { scene ->
            scene.copy(elements = scene.elements.map { if (it.id == updated.id) updated else it })
        }
    }

    fun moveElementDelta(id: String, dxNorm: Float, dyNorm: Float) {
        val scene = activeSceneOrNull() ?: return
        val target = scene.elements.firstOrNull { it.id == id } ?: return
        if (target.isLocked) return
        val moved = target.copy(
            x = (target.x + dxNorm).coerceIn(0.06f, 0.94f),
            y = (target.y + dyNorm).coerceIn(0.06f, 0.94f),
        )
        mutateActiveScene(pushUndo = false) { s ->
            s.copy(elements = s.elements.map { if (it.id == id) moved else it })
        }
    }

    fun duplicateElement(id: String) {
        val scene = activeSceneOrNull() ?: return
        val target = scene.elements.firstOrNull { it.id == id } ?: return
        val maxZ = scene.elements.maxOfOrNull { it.zIndex } ?: 0
        val copy = target.copy(
            id = java.util.UUID.randomUUID().toString(),
            x = (target.x + 0.05f).coerceAtMost(0.92f),
            y = (target.y + 0.05f).coerceAtMost(0.92f),
            zIndex = maxZ + 1,
        )
        mutateActiveScene(pushUndo = true) { it.copy(elements = it.elements + copy) }
        _selectedElementId.value = copy.id
    }

    fun deleteElement(id: String) {
        mutateActiveScene(pushUndo = true) { scene ->
            scene.copy(elements = scene.elements.filterNot { it.id == id })
        }
        if (_selectedElementId.value == id) _selectedElementId.value = null
    }

    fun toggleElementVisibility(id: String) {
        mutateActiveScene(pushUndo = true) { scene ->
            scene.copy(elements = scene.elements.map { el -> if (el.id == id) el.copy(isVisible = !el.isVisible) else el })
        }
    }

    fun toggleElementLock(id: String) {
        mutateActiveScene(pushUndo = true) { scene ->
            scene.copy(elements = scene.elements.map { el -> if (el.id == id) el.copy(isLocked = !el.isLocked) else el })
        }
    }

    fun copyElementToClipboard(id: String) {
        val el = activeSceneOrNull()?.elements?.firstOrNull { it.id == id } ?: return
        _clipboardElement.value = el
        _canPaste.value = true
        _toastMessage.value = "تم نسخ العنصر"
    }

    fun pasteElementFromClipboard() {
        val copied = _clipboardElement.value ?: return
        val maxZ = (activeSceneOrNull()?.elements?.maxOfOrNull { it.zIndex } ?: 0) + 1
        val clone = copied.copy(
            id = java.util.UUID.randomUUID().toString(),
            x = (copied.x + 0.05f).coerceIn(0.1f, 0.9f),
            y = (copied.y + 0.05f).coerceIn(0.1f, 0.9f),
            startTimeSec = _currentTimeSec.value,
            zIndex = maxZ,
        )
        mutateActiveScene(pushUndo = true) { scene ->
            scene.copy(elements = scene.elements + clone)
        }
        _selectedElementId.value = clone.id
        _toastMessage.value = "تم لصق العنصر عند المؤشر الزمني"
    }

    fun splitElementAtTime(id: String, splitTimeSec: Float) {
        val scene = activeSceneOrNull() ?: return
        val el = scene.elements.firstOrNull { it.id == id } ?: return
        val elEnd = el.startTimeSec + el.durationSec
        if (splitTimeSec <= el.startTimeSec + 0.35f || splitTimeSec >= elEnd - 0.35f) {
            _toastMessage.value = "ضع المؤشر داخل مدة العنصر لتقسيمه"
            return
        }
        val firstDur = splitTimeSec - el.startTimeSec
        val secondDur = elEnd - splitTimeSec
        val maxZ = (scene.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
        val second = el.copy(
            id = java.util.UUID.randomUUID().toString(),
            startTimeSec = splitTimeSec,
            durationSec = secondDur,
            zIndex = maxZ,
        )
        mutateActiveScene(pushUndo = true) { sc ->
            sc.copy(
                elements = sc.elements.map { if (it.id == id) it.copy(durationSec = firstDur) else it } + second
            )
        }
        _selectedElementId.value = second.id
        _toastMessage.value = "تم تقسيم العنصر إلى مقطعين"
    }

    fun setExportFps(fps: Int) {
        _exportFps.value = if (fps in listOf(24, 25, 30)) fps else 24
    }

    fun setPreferHevc(enabled: Boolean) {
        _preferHevc.value = enabled && exportCapabilities.supportsHevc
    }

    fun reorderElementZ(id: String, bringForward: Boolean) {
        mutateActiveScene(pushUndo = true) { scene ->
            val sorted = scene.elements.sortedBy { it.zIndex }.toMutableList()
            val idx = sorted.indexOfFirst { it.id == id }
            if (idx == -1) return@mutateActiveScene scene
            val targetIdx = if (bringForward) (idx + 1).coerceAtMost(sorted.lastIndex) else (idx - 1).coerceAtLeast(0)
            if (targetIdx == idx) return@mutateActiveScene scene
            val item = sorted.removeAt(idx)
            sorted.add(targetIdx, item)
            scene.copy(elements = sorted.mapIndexed { i, e -> e.copy(zIndex = i) })
        }
    }

    // --- Scene & Camera Editing ---

    fun addScene() {
        val proj = _activeProject.value ?: return
        val newScene = StudioScene(
            title = "مشهد ${proj.scenes.size + 1}",
            durationSec = 7f,
            elements = listOf(
                CanvasElement(
                    type = ElementType.TEXT,
                    x = 0.5f,
                    y = 0.45f,
                    startTimeSec = 0.2f,
                    durationSec = 1.8f,
                    animation = ElementAnimation.TYPEWRITER,
                    text = "مشهد ${proj.scenes.size + 1}",
                    fontSizeSp = 40f,
                    widthNorm = 0.65f,
                    colorHex = SketchAccent.NAVY.colorHex,
                    zIndex = 1,
                )
            ),
        )
        mutateProject(pushUndo = true) { it.copy(scenes = it.scenes + newScene) }
        _activeSceneIndex.value = proj.scenes.size
        _currentTimeSec.value = 0f
        _selectedElementId.value = null
    }

    fun duplicateActiveScene() {
        val proj = _activeProject.value ?: return
        val idx = _activeSceneIndex.value.coerceIn(0, proj.scenes.lastIndex)
        val s = proj.scenes[idx]
        val clone = s.copy(
            id = java.util.UUID.randomUUID().toString(),
            title = "${s.title} (نسخة)",
            elements = s.elements.map { it.copy(id = java.util.UUID.randomUUID().toString()) },
        )
        val list = proj.scenes.toMutableList()
        list.add(idx + 1, clone)
        mutateProject(pushUndo = true) { it.copy(scenes = list) }
        _activeSceneIndex.value = idx + 1
        _currentTimeSec.value = 0f
    }

    fun deleteActiveScene() {
        val proj = _activeProject.value ?: return
        if (proj.scenes.size <= 1) {
            _toastMessage.value = "يجب إبقاء مشهد واحد على الأقل"
            return
        }
        pausePlayback()
        val idx = _activeSceneIndex.value.coerceIn(0, proj.scenes.lastIndex)
        val list = proj.scenes.toMutableList().apply { removeAt(idx) }
        mutateProject(pushUndo = true) { it.copy(scenes = list) }
        _activeSceneIndex.value = idx.coerceIn(0, list.lastIndex)
        _currentTimeSec.value = 0f
        _selectedElementId.value = null
    }

    fun moveScene(index: Int, delta: Int) {
        val proj = _activeProject.value ?: return
        val target = index + delta
        if (target !in proj.scenes.indices) return
        val list = proj.scenes.toMutableList()
        val moved = list.removeAt(index)
        list.add(target, moved)
        mutateProject(pushUndo = true) { it.copy(scenes = list) }
        _activeSceneIndex.value = target
    }

    fun updateActiveSceneMeta(
        title: String,
        narration: String,
        subtitleText: String,
        showSubtitle: Boolean,
        visualPrompt: String,
        videoGenerationPrompt: String,
        audioDirection: String,
        durationSec: Float,
        cameraStart: CameraKeyframe,
        cameraEnd: CameraKeyframe,
        transition: TransitionType,
        visualFilter: SceneVisualFilter,
    ) {
        mutateActiveScene(pushUndo = true) {
            it.copy(
                title = title.trim().ifBlank { it.title },
                narration = narration.trim(),
                subtitleText = subtitleText.trim(),
                showSubtitle = showSubtitle && subtitleText.isNotBlank(),
                visualPrompt = visualPrompt.trim(),
                videoGenerationPrompt = videoGenerationPrompt.trim(),
                audioDirection = audioDirection.trim(),
                durationSec = durationSec.coerceIn(3f, 30f),
                cameraStart = cameraStart,
                cameraEnd = cameraEnd,
                transition = transition,
                visualFilter = visualFilter,
            )
        }
    }

    // --- Audio Studio (Mic Recording & Music) ---

    fun startMicRecording() {
        pausePlayback()
        try {
            audio.startRecording()
            _isRecordingAudio.value = true
            _recordingElapsedSec.value = 0f
            recordTimerJob?.cancel()
            recordTimerJob = viewModelScope.launch {
                while (_isRecordingAudio.value) {
                    delay(100L)
                    _recordingElapsedSec.value += 0.1f
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Mic recording failed to start", e)
            _isRecordingAudio.value = false
            _toastMessage.value = "تعذر تشغيل الميكروفون: ${e.localizedMessage ?: ""}"
        }
    }

    fun stopMicRecordingAndAttach() {
        recordTimerJob?.cancel()
        _isRecordingAudio.value = false
        val result = audio.stopRecording() ?: return
        val (path, dur) = result
        val clip = AudioClip(
            label = "تعليق صوتي (${String.format("%.1f", dur)}ث)",
            kind = AudioKind.VOICEOVER,
            filePath = path,
            startTimeSec = 0f,
            durationSec = dur,
            volume = 1f,
        )
        mutateActiveScene(pushUndo = true) { scene ->
            val newDur = maxOf(scene.durationSec, dur + 0.6f).coerceAtMost(30f)
            scene.copy(audioClips = scene.audioClips + clip, durationSec = newDur)
        }
        _toastMessage.value = "تم تسجيل التعليق الصوتي وإرفاقه بالمشهد"
    }

    fun deleteAudioClip(clipId: String) {
        mutateActiveScene(pushUndo = true) { scene ->
            scene.copy(audioClips = scene.audioClips.filterNot { it.id == clipId })
        }
    }
    fun importMediaAssets(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var imported = 0
            val failures = mutableListOf<String>()
            uris.distinct().forEach { uri ->
                try {
                    mediaLibrary.import(uri)
                    imported++
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    Log.e(TAG, "Media library import failed for $uri", failure)
                    failures += failure.localizedMessage ?: "تعذر استيراد ملف"
                }
            }
            _toastMessage.value = when {
                imported > 0 && failures.isEmpty() -> "تم استيراد $imported ملف إلى مكتبة الوسائط"
                imported > 0 -> "تم استيراد $imported ملف، وتعذر استيراد ${failures.size} ملف"
                else -> failures.firstOrNull()?.let { "تعذر الاستيراد: $it" } ?: "لم يتم استيراد أي ملف"
            }
        }
    }

    fun updateMediaAssetMetadata(
        id: String,
        displayName: String,
        tags: String,
        collectionName: String,
        licenseNote: String,
    ) {
        viewModelScope.launch {
            try {
                mediaLibrary.updateMetadata(id, displayName, tags, collectionName, licenseNote)
                _toastMessage.value = "تم حفظ بيانات الوسيط"
            } catch (failure: Exception) {
                Log.e(TAG, "Media metadata update failed", failure)
                _toastMessage.value = "تعذر حفظ بيانات الوسيط: ${failure.localizedMessage ?: "خطأ غير معروف"}"
            }
        }
    }


    fun generateAiVisual(prompt: String, kind: AiVisualKind) {
        val brief = prompt.trim()
        if (_contentProfile.value.aiAssistanceMode == AiAssistanceMode.OFF) {
            _aiVisualGenerationState.value = _aiVisualGenerationState.value.copy(
                errorText = "المساعدة بالذكاء الاصطناعي متوقفة لهذا المشروع. فعّلها أولاً من إعدادات المحتوى."
            )
            return
        }
        if (brief.length < 4) {
            _aiVisualGenerationState.value = _aiVisualGenerationState.value.copy(errorText = "اكتب وصفاً لا يقل عن أربعة أحرف.")
            return
        }
        if (_aiVisualGenerationState.value.isGenerating) return

        aiVisualGenerationJob = viewModelScope.launch {
            val oldState = _aiVisualGenerationState.value
            val oldPreview = oldState.preview
            val oldHistory = oldState.previousPreviews
            _aiVisualGenerationState.value = AiVisualGenerationState(
                isGenerating = true,
                statusText = if (kind == AiVisualKind.IMAGE) "جاري توليد الصورة..." else "جاري تصميم المسارات المتجهية..."
            )
            try {
                val preview = when (kind) {
                    AiVisualKind.IMAGE -> {
                        val bitmap = aiGenerator.generateRasterImage(brief)
                        val file = withContext(Dispatchers.IO) {
                            val directory = File(getApplication<Application>().cacheDir, "ai-visual-previews").apply { mkdirs() }
                            val output = File(directory, "ai_visual_${UUID.randomUUID()}.jpg")
                            FileOutputStream(output).use { stream ->
                                require(bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 94, stream)) {
                                    "تعذر حفظ الصورة التي ولّدها الذكاء الاصطناعي."
                                }
                                stream.flush()
                            }
                            require(output.isFile && output.length() > 0L) { "ملف الصورة المولّدة فارغ." }
                            output
                        }
                        AiVisualPreview(
                            id = UUID.randomUUID().toString(),
                            kind = kind,
                            title = "صورة مولّدة بالذكاء الاصطناعي",
                            prompt = brief,
                            imagePath = file.absolutePath,
                        )
                    }
                    AiVisualKind.SHAPE, AiVisualKind.DRAWING -> {
                        val artwork = aiGenerator.generateVectorArtwork(brief, kind)
                        AiVisualPreview(
                            id = UUID.randomUUID().toString(),
                            kind = kind,
                            title = artwork.title,
                            prompt = brief,
                            strokes = artwork.strokes,
                        )
                    }
                }
                val obsoletePaths = (oldHistory.mapNotNull { it.imagePath } + listOfNotNull(oldPreview?.imagePath)).distinct()
                obsoletePaths.forEach { path -> withContext(Dispatchers.IO) { File(path).delete() } }
                _aiVisualGenerationState.value = AiVisualGenerationState(
                    statusText = "اكتمل التوليد. راجع المعاينة ثم أضف العنصر إلى الفيديو.",
                    preview = preview,
                )
            } catch (timeout: TimeoutCancellationException) {
                Log.e(TAG, "AI visual generation timed out", timeout)
                _aiVisualGenerationState.value = AiVisualGenerationState(errorText = "انتهت مهلة توليد الأصل. حاول بوصف أقصر أو أعد المحاولة.")
            } catch (cancelled: CancellationException) {
                _aiVisualGenerationState.value = AiVisualGenerationState()
                throw cancelled
            } catch (failure: Exception) {
                Log.e(TAG, "AI visual generation failed", failure)
                val imageBillingHint = if (kind == AiVisualKind.IMAGE) {
                    " قد يتطلب توليد الصور تفعيل خطة Firebase Blaze وخدمة Firebase AI Logic."
                } else ""
                _aiVisualGenerationState.value = AiVisualGenerationState(
                    errorText = "تعذر توليد الأصل: ${failure.localizedMessage.orEmpty().take(260)}.$imageBillingHint"
                )
            }
        }
    }


    fun clearAiVisualPreview() {
        aiVisualGenerationJob?.cancel()
        aiVisualGenerationJob = null
        val state = _aiVisualGenerationState.value
        val paths = (state.previousPreviews.mapNotNull { it.imagePath } + listOfNotNull(state.preview?.imagePath)).distinct()
        _aiVisualGenerationState.value = AiVisualGenerationState()
        if (paths.isNotEmpty()) viewModelScope.launch(Dispatchers.IO) { paths.forEach { File(it).delete() } }
    }


    fun reviseAiVisual(instructions: String) {
        val brief = instructions.trim()
        val initialState = _aiVisualGenerationState.value
        val currentPreview = initialState.preview ?: return
        if (_contentProfile.value.aiAssistanceMode == AiAssistanceMode.OFF) {
            _aiVisualGenerationState.value = initialState.copy(errorText = "المساعدة بالذكاء الاصطناعي متوقفة لهذا المشروع. فعّلها أولاً.")
            return
        }
        if (brief.length < 3) {
            _aiVisualGenerationState.value = initialState.copy(errorText = "اكتب التعديل المطلوب بوضوح.")
            return
        }
        if (initialState.isGenerating) return
        aiVisualGenerationJob = viewModelScope.launch {
            _aiVisualGenerationState.value = initialState.copy(isGenerating = true, statusText = "جاري تنفيذ التعديل مع الحفاظ على التصميم الحالي...", errorText = null)
            try {
                val revisedPreview = when (currentPreview.kind) {
                    AiVisualKind.IMAGE -> {
                        val path = currentPreview.imagePath ?: throw IllegalStateException("ملف الصورة الحالية غير موجود.")
                        val source = withContext(Dispatchers.IO) {
                            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeFile(path, bounds)
                            require(bounds.outWidth > 0 && bounds.outHeight > 0) { "تعذر قراءة الصورة الحالية." }
                            val sample = calculateAiVisualInSampleSize(bounds.outWidth, bounds.outHeight, 2048, 2048)
                            val opts = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888 }
                            BitmapFactory.decodeFile(path, opts) ?: throw IllegalStateException("تعذر فتح الصورة الحالية للتعديل.")
                        }
                        val revisedBitmap = try { aiGenerator.editRasterImage(source, brief) } finally { source.recycle() }
                        val output = try { saveAiVisualBitmap(revisedBitmap) } finally { revisedBitmap.recycle() }
                        currentPreview.copy(
                            id = UUID.randomUUID().toString(),
                            prompt = currentPreview.prompt + "\n\nالتعديل: " + brief,
                            imagePath = output.absolutePath,
                        )
                    }
                    AiVisualKind.SHAPE, AiVisualKind.DRAWING -> {
                        val revised = aiGenerator.reviseVectorArtwork(
                            com.example.ai.AiVectorArtwork(currentPreview.title, currentPreview.strokes),
                            currentPreview.kind,
                            brief,
                        )
                        currentPreview.copy(
                            id = UUID.randomUUID().toString(),
                            title = revised.title,
                            prompt = currentPreview.prompt + "\n\nالتعديل: " + brief,
                            strokes = revised.strokes,
                        )
                    }
                }
                val latest = _aiVisualGenerationState.value
                val combined = latest.previousPreviews + currentPreview
                val expired = combined.dropLast(10)
                _aiVisualGenerationState.value = latest.copy(
                    isGenerating = false,
                    statusText = "اكتمل التعديل. النسخة السابقة محفوظة ويمكنك التراجع.",
                    errorText = null,
                    preview = revisedPreview,
                    previousPreviews = combined.takeLast(10),
                )
                expired.mapNotNull { it.imagePath }.distinct().forEach { oldPath ->
                    withContext(Dispatchers.IO) { File(oldPath).delete() }
                }
            } catch (timeout: TimeoutCancellationException) {
                Log.e(TAG, "AI visual revision timed out", timeout)
                _aiVisualGenerationState.value = _aiVisualGenerationState.value.copy(
                    isGenerating = false,
                    statusText = "لم يتغير التصميم.",
                    errorText = "انتهت مهلة التعديل. احتُفظ بالنسخة السابقة؛ اختصر الوصف أو أعد المحاولة."
                )
            } catch (cancelled: CancellationException) {
                if (_aiVisualGenerationState.value.isGenerating) _aiVisualGenerationState.value = initialState
                throw cancelled
            } catch (failure: Exception) {
                Log.e(TAG, "AI visual revision failed", failure)
                _aiVisualGenerationState.value = _aiVisualGenerationState.value.copy(
                    isGenerating = false,
                    statusText = "لم يتغير التصميم.",
                    errorText = "تعذر تنفيذ التعديل: ${failure.localizedMessage ?: "خطأ غير معروف"}. احتُفظ بالنسخة السابقة."
                )
            }
        }
    }

    fun undoAiVisualRevision() {
        val state = _aiVisualGenerationState.value
        if (state.isGenerating) return
        val previous = state.previousPreviews.lastOrNull() ?: return
        val discardedPath = state.preview?.imagePath
        _aiVisualGenerationState.value = state.copy(
            statusText = "تم الرجوع إلى النسخة السابقة.",
            errorText = null,
            preview = previous,
            previousPreviews = state.previousPreviews.dropLast(1),
        )
        if (!discardedPath.isNullOrBlank() && discardedPath != previous.imagePath) {
            viewModelScope.launch(Dispatchers.IO) { File(discardedPath).delete() }
        }
    }

    private suspend fun saveAiVisualBitmap(bitmap: android.graphics.Bitmap): File = withContext(Dispatchers.IO) {
        val directory = File(getApplication<Application>().cacheDir, "ai-visual-previews").apply { mkdirs() }
        val output = File(directory, "ai_visual_${UUID.randomUUID()}.jpg")
        try {
            FileOutputStream(output).use { stream ->
                require(bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 94, stream)) { "تعذر حفظ الصورة المعدّلة." }
                stream.flush()
            }
            require(output.isFile && output.length() > 0L) { "ملف الصورة المعدّلة فارغ." }
            output
        } catch (failure: Exception) {
            output.delete()
            throw failure
        }
    }

    fun addAiVisualPreviewToActiveScene() {
        val preview = _aiVisualGenerationState.value.preview ?: return
        if (_activeProject.value == null) createBlankProject()
        val scene = activeSceneOrNull() ?: run {
            _aiVisualGenerationState.value = _aiVisualGenerationState.value.copy(errorText = "أنشئ مشهداً في الفيديو قبل إضافة التصميم.")
            return
        }
        if (preview.kind == AiVisualKind.IMAGE) {
            viewModelScope.launch {
                try {
                    val path = preview.imagePath ?: throw IllegalStateException("ملف الصورة المولّدة غير موجود.")
                    val file = File(path)
                    require(file.isFile && file.length() > 0L) { "انتهت صلاحية ملف المعاينة؛ أعد توليد الصورة." }
                    val mediaAsset = mediaLibrary.importGeneratedImage(file, preview.title)
                    addImageElementFromUri(mediaAsset.localUri)
                    _destination.value = AppDestination.STUDIO
                    _toastMessage.value = "تم حفظ الصورة في مكتبة الوسائط وإضافتها إلى الفيديو."
                    val obsoletePaths = (_aiVisualGenerationState.value.previousPreviews.mapNotNull { it.imagePath } + listOfNotNull(_aiVisualGenerationState.value.preview?.imagePath)).distinct()
                    _aiVisualGenerationState.value = AiVisualGenerationState(statusText = "أضيفت الصورة إلى مكتبة الوسائط وحُفظت في الفيديو.")
                    withContext(Dispatchers.IO) { obsoletePaths.forEach { File(it).delete() } }
                    withContext(Dispatchers.IO) { file.delete() }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    Log.e(TAG, "Unable to insert AI image into video", failure)
                    _toastMessage.value = "تم التوليد لكن تعذرت الإضافة: ${failure.localizedMessage ?: "خطأ غير معروف"}"
                    _aiVisualGenerationState.value = _aiVisualGenerationState.value.copy(
                        errorText = "تم التوليد لكن تعذرت الإضافة: ${failure.localizedMessage ?: "خطأ غير معروف"}"
                    )
                }
            }
            return
        }
        val maxZ = scene.elements.maxOfOrNull { it.zIndex } ?: 0
        val start = _currentTimeSec.value.coerceIn(0f, (scene.durationSec - 0.5f).coerceAtLeast(0f))
        val element = CanvasElement(
            type = ElementType.FREEHAND,
            x = 0.5f,
            y = 0.5f,
            scale = 0.9f,
            startTimeSec = start,
            durationSec = (scene.durationSec - start).coerceIn(0.5f, 5f),
            animation = ElementAnimation.DRAW_HAND,
            colorHex = 0xFF14213D,
            text = preview.title,
            customStrokes = preview.strokes,
            zIndex = maxZ + 1,
        )
        mutateActiveScene(pushUndo = true) { it.copy(elements = it.elements + element) }
        _selectedElementId.value = element.id
        _destination.value = AppDestination.STUDIO
        _toastMessage.value = "تم إدراج «${preview.title}» كعنصر متجهي قابل للتحرير في الفيديو."
        _aiVisualGenerationState.value.previousPreviews.mapNotNull { it.imagePath }.forEach { path ->
            viewModelScope.launch(Dispatchers.IO) { File(path).delete() }
        }
        _aiVisualGenerationState.value = AiVisualGenerationState(statusText = "أُضيف التصميم المتجهي إلى الفيديو.")
    }

    fun refreshCreativeAssets() {
        if (_creativeAssetsLoading.value) return
        viewModelScope.launch {
            _creativeAssetsLoading.value = true
            _creativeAssetsMessage.value = null
            try {
                val catalog = creativeAssetRepository.refreshCatalog()
                _creativeAssets.value = catalog
                _downloadedCreativeAssetIds.value = catalog.filter(creativeAssetRepository::isDownloaded).map { it.id }.toSet()
                _creativeAssetsMessage.value = "تم تحديث الفهرس مباشرة من مستودع GitHub: ${catalog.size} عنصراً."
            } catch (failure: Exception) {
                Log.e(TAG, "Creative asset catalog refresh failed", failure)
                _creativeAssetsMessage.value = "تعذر تحديث الفهرس؛ ستبقى العناصر المحفوظة متاحة. ${failure.localizedMessage ?: "تحقق من الاتصال."}"
            } finally { _creativeAssetsLoading.value = false }
        }
    }

    fun downloadAndUseCreativeAsset(asset: CreativeRemoteAsset) {
        if (_downloadingCreativeAssetId.value != null) return
        viewModelScope.launch {
            _downloadingCreativeAssetId.value = asset.id
            _creativeAssetsMessage.value = null
            try {
                val localFile = creativeAssetRepository.downloadAsset(asset)
                _downloadedCreativeAssetIds.value = _downloadedCreativeAssetIds.value + asset.id
                when (asset.type) {
                    CreativeAssetType.DRAWING, CreativeAssetType.SHAPE -> {
                        val strokes = withContext(Dispatchers.IO) { creativeAssetRepository.readDrawingStrokes(localFile) }
                        if (_activeProject.value == null) createBlankProject()
                        val scene = activeSceneOrNull() ?: throw IllegalStateException("أنشئ مشهداً قبل إضافة الرسم.")
                        val maxZ = scene.elements.maxOfOrNull { it.zIndex } ?: 0
                        val start = _currentTimeSec.value.coerceIn(0f, (scene.durationSec - 0.5f).coerceAtLeast(0f))
                        val element = CanvasElement(
                            type = ElementType.FREEHAND, x = 0.5f, y = 0.5f, scale = 0.9f,
                            startTimeSec = start, durationSec = (scene.durationSec - start).coerceIn(0.5f, 3f),
                            animation = ElementAnimation.DRAW_HAND, colorHex = 0xFF14213D,
                            text = asset.titleAr, customStrokes = strokes, zIndex = maxZ + 1
                        )
                        mutateActiveScene(pushUndo = true) { it.copy(elements = it.elements + element) }
                        _selectedElementId.value = element.id
                        _destination.value = AppDestination.STUDIO
                        _toastMessage.value = "تم تنزيل «${asset.titleAr}» وإضافته للمشروع."
                        _creativeAssetsMessage.value = "تمت إضافة الأصل من المستودع إلى المشهد."
                    }
                    CreativeAssetType.ANIMATION -> {
                        val preset = withContext(Dispatchers.IO) { creativeAssetRepository.readAnimationPreset(localFile) }
                        val scene = activeSceneOrNull() ?: throw IllegalStateException("افتح مشروعاً ومشهداً وحدد العنصر.")
                        val targetId = _selectedElementId.value ?: throw IllegalStateException("حدد عنصراً في المحرر أولاً.")
                        val target = scene.elements.firstOrNull { it.id == targetId } ?: throw IllegalStateException("العنصر المحدد لم يعد موجوداً.")
                        updateElement(target.copy(animation = preset.animation, animationSpeed = preset.speed), pushUndo = true)
                        _destination.value = AppDestination.STUDIO
                        _toastMessage.value = "تم تطبيق الحركة «${asset.titleAr}»."
                        _creativeAssetsMessage.value = "تم تنزيل الحركة وتطبيقها على العنصر المحدد."
                    }
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) {
                Log.e(TAG, "Creative asset download/use failed: ${asset.id}", failure)
                _creativeAssetsMessage.value = "تعذر استخدام «${asset.titleAr}»: ${failure.localizedMessage ?: "خطأ غير معروف"}"
            } finally { _downloadingCreativeAssetId.value = null }
        }
    }

    fun deleteMediaAsset(id: String) {
        viewModelScope.launch {
            try {
                mediaLibrary.delete(id)
                _toastMessage.value = "تم حذف الوسيط من المكتبة والتخزين المحلي"
            } catch (failure: Exception) {
                Log.e(TAG, "Media delete failed", failure)
                _toastMessage.value = "تعذر حذف الوسيط: ${failure.localizedMessage ?: "خطأ غير معروف"}"
            }
        }
    }

    fun addMediaAssetToActiveProject(asset: MediaAsset) {
        when (asset.type) {
            MediaAssetType.IMAGE -> addImageElementFromUri(asset.localUri)
            MediaAssetType.AUDIO -> importAudioClip(asset.localUri, AudioKind.MUSIC)
            MediaAssetType.VIDEO -> addVideoAssetToActiveScene(asset)
            MediaAssetType.OTHER -> _toastMessage.value =
                "تم حفظ الملف في مكتبة المحتوى، لكن نوعه لا يمكن إدراجه مباشرة في مشهد الفيديو."
        }
    }

    private fun addVideoAssetToActiveScene(asset: MediaAsset) {
        val scene = activeSceneOrNull() ?: return
        val targetProjectId = _activeProject.value?.id ?: return
        val sourceFile = File(asset.localPath)
        if (!sourceFile.isFile || sourceFile.length() <= 0L) {
            _toastMessage.value = "ملف الفيديو غير متاح في التخزين المحلي. أعد استيراده إلى المكتبة."
            return
        }
        val targetSceneId = scene.id
        val startTime = _currentTimeSec.value.coerceIn(0f, 59.5f)
        val sourceDuration = (asset.durationMs?.toFloat()?.div(1000f) ?: scene.durationSec)
            .coerceIn(0.5f, 3600f)
        val duration = sourceDuration.coerceAtMost((60f - startTime).coerceAtLeast(0.5f))
        val displayLabel = asset.displayName.substringBeforeLast('.').ifBlank { "مقطع فيديو" }

        viewModelScope.launch {
            var projectVideoFile: File? = null
            try {
                projectVideoFile = withContext(Dispatchers.IO) {
                    val extension = sourceFile.extension
                        .filter(Char::isLetterOrDigit)
                        .take(8)
                        .ifBlank { "mp4" }
                    val directory = File(getApplication<Application>().filesDir, "project_videos")
                        .apply { if (!exists() && !mkdirs()) error("تعذر إنشاء مجلد فيديوهات المشروع.") }
                    val destination = File(directory, "video_${UUID.randomUUID()}.$extension")
                    try {
                        sourceFile.inputStream().use { input ->
                            destination.outputStream().use { output -> input.copyTo(output) }
                        }
                        require(destination.length() == sourceFile.length() && destination.length() > 0L) {
                            "لم يكتمل نسخ ملف الفيديو إلى مساحة المشروع."
                        }
                        destination
                    } catch (failure: Exception) {
                        destination.delete()
                        throw failure
                    }
                }

                val clip = VideoClip(
                    label = displayLabel,
                    filePath = projectVideoFile.absolutePath,
                    startTimeSec = startTime,
                    durationSec = duration,
                    sourceStartSec = 0f,
                    sourceDurationSec = sourceDuration,
                )
                var inserted = false
                mutateProject(pushUndo = true) { project ->
                    if (project.id != targetProjectId) {
                        project
                    } else {
                        var targetFound = false
                        val updatedScenes = project.scenes.map { active ->
                            if (active.id == targetSceneId) {
                                targetFound = true
                                active.copy(
                                    videoClips = active.videoClips + clip,
                                    durationSec = maxOf(active.durationSec, startTime + duration).coerceAtMost(60f),
                                )
                            } else {
                                active
                            }
                        }
                        if (targetFound) {
                            inserted = true
                            project.copy(scenes = updatedScenes)
                        } else {
                            project
                        }
                    }
                }
                if (inserted) {
                    projectVideoFile = null
                    _toastMessage.value = "تم نسخ «$displayLabel» إلى ملفات المشروع وإضافته إلى مسار الفيديو."
                } else {
                    _toastMessage.value = "تغير المشروع أو المشهد قبل اكتمال الاستيراد؛ لم تتم إضافة المقطع."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.e(TAG, "Failed to copy video into project storage", failure)
                _toastMessage.value = "تعذر إضافة الفيديو: ${failure.localizedMessage ?: "تحقق من مساحة التخزين والملف"}"
            } finally {
                projectVideoFile?.delete()
            }
        }
    }

    fun updateVideoClip(updated: VideoClip, pushUndo: Boolean = true) {
        val scene = activeSceneOrNull() ?: return
        if (scene.videoClips.none { it.id == updated.id }) return
        val minimumDuration = 0.5f
        val sourceDuration = updated.sourceDurationSec.coerceIn(minimumDuration, 3600f)
        val sourceStart = updated.sourceStartSec.coerceIn(
            0f,
            (sourceDuration - minimumDuration).coerceAtLeast(0f),
        )
        val safeStart = updated.startTimeSec.coerceIn(0f, 60f - minimumDuration)
        val maxDuration = minOf(
            (sourceDuration - sourceStart).coerceAtLeast(minimumDuration),
            (60f - safeStart).coerceAtLeast(minimumDuration),
        )
        val safeDuration = updated.durationSec.coerceIn(minimumDuration, maxDuration)
        val safeClip = updated.copy(
            startTimeSec = safeStart,
            durationSec = safeDuration,
            sourceStartSec = sourceStart,
            sourceDurationSec = sourceDuration,
            audioVolume = updated.audioVolume.coerceIn(0f, 1f),
            isAudioMuted = updated.isAudioMuted,
            trackIndex = updated.trackIndex.coerceIn(0, 3),
            centerX = updated.centerX.coerceIn(0f, 1f),
            centerY = updated.centerY.coerceIn(0f, 1f),
            widthNorm = updated.widthNorm.coerceIn(0.1f, 1f),
            heightNorm = updated.heightNorm.coerceIn(0.1f, 1f),
            opacity = updated.opacity.coerceIn(0f, 1f),
            fadeInSec = updated.fadeInSec.coerceIn(0f, safeDuration),
            fadeOutSec = updated.fadeOutSec.coerceIn(0f, safeDuration),
            rotationDeg = updated.rotationDeg.coerceIn(-180f, 180f),
            cropFocusX = updated.cropFocusX.coerceIn(0f, 1f),
            cropFocusY = updated.cropFocusY.coerceIn(0f, 1f),
        )
        mutateActiveScene(pushUndo = pushUndo) { active ->
            active.copy(
                videoClips = active.videoClips.map { if (it.id == safeClip.id) safeClip else it },
                durationSec = maxOf(active.durationSec, safeStart + safeDuration).coerceAtMost(60f),
            )
        }
    }

    fun deleteVideoClip(clipId: String) {
        mutateActiveScene(pushUndo = true) { scene ->
            scene.copy(videoClips = scene.videoClips.filterNot { it.id == clipId })
        }
    }

    fun importAudioClip(uri: Uri, kind: AudioKind) {
        val targetSceneId = activeSceneOrNull()?.id ?: return
        viewModelScope.launch {
            var copiedFile: File? = null
            try {
                val imported = withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    val displayName = resolver.query(
                        uri,
                        arrayOf(OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null,
                    )?.use { cursor ->
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
                    }?.takeIf { it.isNotBlank() } ?: "مقطع صوتي"

                    val directory = File(getApplication<Application>().filesDir, "audio").apply { mkdirs() }
                    val target = File(directory, "scene_${UUID.randomUUID()}.media")
                    try {
                        val input = resolver.openInputStream(uri)
                            ?: throw IllegalStateException("تعذر فتح ملف الصوت المحدد")
                        input.use { source ->
                            FileOutputStream(target).use { output -> source.copyTo(output) }
                        }
                        if (!target.exists() || target.length() <= 0L) {
                            throw IllegalStateException("ملف الصوت فارغ")
                        }

                        val retriever = MediaMetadataRetriever()
                        val durationSec = try {
                            retriever.setDataSource(target.absolutePath)
                            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                                ?.toLongOrNull()
                                ?.div(1000f)
                        } finally {
                            try { retriever.release() } catch (_: Exception) {}
                        } ?: throw IllegalStateException("تعذر قراءة مدة ملف الصوت")

                        Triple(target, displayName, durationSec.coerceAtLeast(0.5f))
                    } catch (e: Exception) {
                        target.delete()
                        throw e
                    }
                }
                copiedFile = imported.first

                val active = activeSceneOrNull()
                if (active?.id != targetSceneId) {
                    imported.first.delete()
                    return@launch
                }

                val startTime = _currentTimeSec.value.coerceIn(0f, 29.5f)
                val sourceDuration = imported.third.coerceAtLeast(0.5f)
                val clipDuration = sourceDuration.coerceAtMost((30f - startTime).coerceAtLeast(0.5f))
                val cleanName = imported.second.substringAfterLast('/').substringBeforeLast('.')
                    .ifBlank { "مقطع صوتي" }
                val clip = AudioClip(
                    label = cleanName,
                    kind = kind,
                    filePath = imported.first.absolutePath,
                    startTimeSec = startTime,
                    durationSec = clipDuration,
                    volume = 1f,
                    sourceStartSec = 0f,
                    sourceDurationSec = sourceDuration,
                )
                mutateActiveScene(pushUndo = true) { scene ->
                    if (scene.id != targetSceneId) scene else {
                        val newSceneDuration = maxOf(
                            scene.durationSec,
                            startTime + clipDuration + 0.3f,
                        ).coerceAtMost(30f)
                        scene.copy(
                            audioClips = scene.audioClips + clip,
                            durationSec = newSceneDuration,
                        )
                    }
                }
                copiedFile = null
                val kindPrefix = when (kind) {
                    AudioKind.VOICEOVER -> "تعليق"
                    AudioKind.MUSIC -> "موسيقى"
                    AudioKind.SFX -> "مؤثر"
                }
                _toastMessage.value = "تم استيراد $kindPrefix «$cleanName» وإضافته إلى المشهد"
            } catch (e: Exception) {
                copiedFile?.delete()
                Log.e(TAG, "Scene audio import failed", e)
                _toastMessage.value = "تعذر استيراد ملف الصوت: ${e.localizedMessage ?: "تحقق من صيغة الملف"}"
            }
        }
    }


    /**
     * Creates a cleaned copy of an audio clip, leaving the source recording untouched.
     * Decoding and noise reduction run off the main thread; the scene then points to the new WAV.
     */
    fun cleanAudioClip(clip: AudioClip, strength: Float = 0.72f) {
        val sourceScene = activeSceneOrNull() ?: return
        if (sourceScene.audioClips.none { it.id == clip.id }) return
        viewModelScope.launch {
            try {
                val cleaned = withContext(Dispatchers.IO) {
                    val sourceFile = File(clip.filePath)
                    require(sourceFile.exists() && sourceFile.length() > 0L) {
                        "ملف الصوت الأصلي غير موجود."
                    }
                    val samples = StudioAudioMixer.decodeFileToMonoFloat(sourceFile)
                        ?: throw IllegalStateException("صيغة الصوت غير مدعومة أو تعذر فك ترميزها.")
                    require(samples.isNotEmpty()) { "ملف الصوت لا يحتوي على عينات قابلة للمعالجة." }
                    val processed = AudioNoiseReducer.reduceNoise(
                        input = samples,
                        sampleRateHz = EXPORT_AUDIO_SAMPLE_RATE,
                        strength = strength,
                    )
                    val directory = File(getApplication<Application>().filesDir, "audio").apply { mkdirs() }
                    val target = File(directory, "clean_" + clip.id + "_" + System.currentTimeMillis() + ".wav")
                    AudioNoiseReducer.writeMonoWav(target, processed, EXPORT_AUDIO_SAMPLE_RATE)
                    target
                }
                val cleanedDuration = (cleaned.length() - 44L).coerceAtLeast(0L) / (EXPORT_AUDIO_SAMPLE_RATE * 2f)
                val safeDuration = cleanedDuration.coerceAtLeast(0.5f)
                val cleanedClip = clip.copy(
                    label = if (clip.label.contains("منقّى")) clip.label else clip.label + " • منقّى",
                    filePath = cleaned.absolutePath,
                    sourceStartSec = 0f,
                    sourceDurationSec = safeDuration,
                    durationSec = minOf(clip.durationSec, safeDuration).coerceAtLeast(0.5f),
                )
                updateAudioClip(cleanedClip, pushUndo = true)
                _toastMessage.value = "تم إنشاء نسخة صوتية منقّاة. احتفظنا بالتسجيل الأصلي دون تغيير."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.e(TAG, "Audio noise reduction failed for clip " + clip.id, failure)
                _toastMessage.value = "تعذرت تنقية الصوت: " + (failure.localizedMessage ?: "تحقق من الملف")
            }
        }
    }

    fun updateAudioClip(updated: AudioClip, pushUndo: Boolean = true) {
        val scene = activeSceneOrNull() ?: return
        val minimumDuration = 0.5f
        val safeStart = updated.startTimeSec.coerceIn(
            0f,
            (scene.durationSec - minimumDuration).coerceAtLeast(0f),
        )
        val sourceDuration = updated.sourceDurationSec.coerceAtLeast(minimumDuration)
        val sourceStart = updated.sourceStartSec.coerceIn(
            0f,
            (sourceDuration - minimumDuration).coerceAtLeast(0f),
        )
        val maxDuration = minOf(
            (scene.durationSec - safeStart).coerceAtLeast(minimumDuration),
            (sourceDuration - sourceStart).coerceAtLeast(minimumDuration),
        )
        val safeDuration = updated.durationSec.coerceIn(minimumDuration, maxDuration)
        val safeFades = AudioPlaybackTiming.normalizeFades(safeDuration, updated.fadeInSec, updated.fadeOutSec)
        val safeClip = updated.copy(
            startTimeSec = safeStart,
            durationSec = safeDuration,
            sourceStartSec = sourceStart,
            sourceDurationSec = sourceDuration,
            volume = updated.volume.coerceIn(0f, 1f),
            fadeInSec = safeFades.fadeInSec,
            fadeOutSec = safeFades.fadeOutSec,
            volumeAutomation = AudioPlaybackTiming.normalizeVolumeAutomation(updated.volumeAutomation),
        )
        if (scene.audioClips.none { it.id == safeClip.id }) return
        mutateActiveScene(pushUndo = pushUndo) { active ->
            active.copy(audioClips = active.audioClips.map { clip ->
                if (clip.id == safeClip.id) safeClip else clip
            })
        }
    }

    fun attachMusicUri(uri: Uri) {
        viewModelScope.launch {
            val localPath = withContext(Dispatchers.IO) {
                try {
                    val dir = File(getApplication<Application>().filesDir, "audio").apply { mkdirs() }
                    val outFile = File(dir, "music_${System.currentTimeMillis()}.m4a")
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(outFile).use { out -> input.copyTo(out) }
                    }
                    outFile.absolutePath
                } catch (e: Exception) {
                    Log.e(TAG, "Music import failed", e)
                    ""
                }
            }
            if (localPath.isNotBlank()) {
                mutateProject(pushUndo = true) { it.copy(musicPath = localPath) }
                _toastMessage.value = "تم إرفاق الموسيقى الخلفية"
            } else {
                _toastMessage.value = "تعذر قراءة ملف الصوت"
            }
        }
    }

    fun setMusicVolume(volume: Float) {
        mutateProject(pushUndo = false) { it.copy(musicVolume = volume.coerceIn(0f, 1f)) }
    }

    fun setMusicDuckingEnabled(enabled: Boolean) {
        mutateProject(pushUndo = false) { it.copy(musicDuckingEnabled = enabled) }
    }

    fun setMusicDuckingLevel(level: Float) {
        mutateProject(pushUndo = false) { it.copy(musicDuckingLevel = level.coerceIn(0f, 1f)) }
    }

    fun setMusicDuckingAttackMs(durationMs: Int) {
        mutateProject(pushUndo = false) { it.copy(musicDuckingAttackMs = durationMs.coerceIn(20, 2000)) }
    }

    fun setMusicDuckingReleaseMs(durationMs: Int) {
        mutateProject(pushUndo = false) { it.copy(musicDuckingReleaseMs = durationMs.coerceIn(20, 4000)) }
    }

    fun removeMusic() {
        audio.stopMusic()
        mutateProject(pushUndo = true) { it.copy(musicPath = "") }
    }

    fun previewAudioClip(clip: AudioClip) {
        audio.playVoiceFile(clip.filePath, clip.volume, clip.sourceStartSec)
    }

    // --- Playback ---

    fun togglePlayPause() {
        if (_isPlaying.value) pausePlayback() else startPlayback()
    }

    fun startPlayback() {
        val project = _activeProject.value ?: return
        if (project.scenes.isEmpty()) return
        val active = project.scenes[_activeSceneIndex.value.coerceIn(0, project.scenes.lastIndex)]
        if (_activeSceneIndex.value >= project.scenes.lastIndex && _currentTimeSec.value >= active.durationSec - 0.05f) {
            _activeSceneIndex.value = 0
            _currentTimeSec.value = 0f
        }
        _selectedElementId.value = null
        _isPlaying.value = true
        audio.stopVoiceFile()
        audio.stopScheduledVoiceClips()
        val initialPlaybackSpeed = AudioPlaybackTiming.normalizeSpeed(_playbackSpeed.value)
        if (project.musicPath.isNotBlank()) {
            audio.playMusicFile(project.musicPath, project.musicVolume, initialPlaybackSpeed)
        }
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            var lastPlaybackSceneId: String? = null
            var lastTimelineTimeSec: Float? = null
            var lastPlaybackSpeed = initialPlaybackSpeed
            var musicDuckGain = 1f
            val activeClipIds = mutableSetOf<String>()
            val tickMs = 33L
            while (_isPlaying.value) {
                val proj = _activeProject.value ?: break
                val idx = _activeSceneIndex.value.coerceIn(0, proj.scenes.lastIndex)
                val scene = proj.scenes[idx]

                if (lastPlaybackSceneId != scene.id) {
                    audio.stopScheduledVoiceClips()
                    activeClipIds.clear()
                    lastTimelineTimeSec = null
                    lastPlaybackSceneId = scene.id
                    val hasVoiceover = scene.audioClips.any {
                        it.kind == AudioKind.VOICEOVER && !it.isMuted && it.filePath.isNotBlank()
                    }
                    if (!hasVoiceover && proj.enableVoice && scene.narration.isNotBlank()) {
                        audio.speak(scene.narration, proj.language)
                    }
                }

                val timelineNowSec = _currentTimeSec.value.coerceIn(0f, scene.durationSec)
                val currentPlaybackSpeed = AudioPlaybackTiming.normalizeSpeed(_playbackSpeed.value)
                if (currentPlaybackSpeed != lastPlaybackSpeed) {
                    audio.setScheduledVoiceClipsPlaybackSpeed(currentPlaybackSpeed)
                    audio.setMusicPlaybackSpeed(currentPlaybackSpeed)
                    lastPlaybackSpeed = currentPlaybackSpeed
                }
                val expectedStepSec = (tickMs / 1000f) * currentPlaybackSpeed
                val previousTimelineTime = lastTimelineTimeSec
                if (previousTimelineTime != null) {
                    val actualStepSec = timelineNowSec - previousTimelineTime
                    if (actualStepSec < -0.02f || actualStepSec > expectedStepSec + 0.08f) {
                        audio.stopScheduledVoiceClips()
                        activeClipIds.clear()
                    }
                }
                lastTimelineTimeSec = timelineNowSec

                val activeClips = scene.audioClips.filter { clip ->
                    !clip.isMuted &&
                        clip.filePath.isNotBlank() &&
                        timelineNowSec >= clip.startTimeSec &&
                        timelineNowSec < clip.startTimeSec + clip.durationSec
                }
                val activeVideoAudioClips = scene.videoClips.filter { clip ->
                    !clip.isAudioMuted &&
                        clip.audioVolume > 0.01f &&
                        clip.filePath.isNotBlank() &&
                        timelineNowSec >= clip.startTimeSec &&
                        timelineNowSec < clip.startTimeSec + clip.durationSec
                }
                val hasVoiceoverClip = activeClips.any { it.kind == AudioKind.VOICEOVER }
                val hasFallbackNarration = proj.enableVoice &&
                    scene.narration.isNotBlank() &&
                    scene.audioClips.none { it.kind == AudioKind.VOICEOVER && !it.isMuted && it.filePath.isNotBlank() }
                val speechActive = hasVoiceoverClip || hasFallbackNarration || activeVideoAudioClips.isNotEmpty()
                musicDuckGain = if (proj.musicDuckingEnabled) {
                    AudioPlaybackTiming.nextDuckingGain(
                        currentGain = musicDuckGain,
                        voiceActive = speechActive,
                        duckingLevel = proj.musicDuckingLevel,
                        deltaSec = tickMs / 1000f,
                        attackMs = proj.musicDuckingAttackMs,
                        releaseMs = proj.musicDuckingReleaseMs,
                    )
                } else 1f
                audio.setMusicVolume(proj.musicVolume * musicDuckGain)

                val videoAudioClipIds = activeVideoAudioClips.map { "video:${it.id}" }
                val timelineActiveIds = activeClips.mapTo(mutableSetOf()) { it.id }.apply {
                    addAll(videoAudioClipIds)
                }
                (activeClipIds - timelineActiveIds).forEach(audio::stopScheduledVoiceClip)
                activeClipIds.retainAll(timelineActiveIds)
                activeClips.forEach { clip ->
                    val elapsedInClip = (timelineNowSec - clip.startTimeSec).coerceAtLeast(0f)
                    val envelopeVolume = AudioPlaybackTiming.volumeAt(
                        baseVolume = clip.volume,
                        elapsedSec = elapsedInClip,
                        durationSec = clip.durationSec,
                        fadeInSec = clip.fadeInSec,
                        fadeOutSec = clip.fadeOutSec,
                        automation = clip.volumeAutomation,
                    )
                    if (activeClipIds.add(clip.id)) {
                        audio.playScheduledVoiceClip(
                            clipId = clip.id,
                            path = clip.filePath,
                            volume = envelopeVolume,
                            sourceStartSec = AudioPlaybackTiming.sourcePosition(
                                sourceStartSec = clip.sourceStartSec,
                                elapsedTimelineSec = elapsedInClip,
                                sourceDurationSec = clip.sourceDurationSec,
                                playbackSpeed = currentPlaybackSpeed,
                            ),
                            playbackSpeed = currentPlaybackSpeed,
                        )
                    } else {
                        audio.setScheduledVoiceClipVolume(clip.id, envelopeVolume)
                    }
                }
                activeVideoAudioClips.forEach { clip ->
                    val audioClipId = "video:${clip.id}"
                    val elapsedInClip = (timelineNowSec - clip.startTimeSec).coerceAtLeast(0f)
                    if (activeClipIds.add(audioClipId)) {
                        audio.playScheduledVoiceClip(
                            clipId = audioClipId,
                            path = clip.filePath,
                            volume = clip.audioVolume.coerceIn(0f, 1f),
                            sourceStartSec = AudioPlaybackTiming.sourcePosition(
                                sourceStartSec = clip.sourceStartSec,
                                elapsedTimelineSec = elapsedInClip,
                                sourceDurationSec = clip.sourceDurationSec,
                                playbackSpeed = currentPlaybackSpeed,
                            ),
                            playbackSpeed = currentPlaybackSpeed,
                        )
                    } else {
                        audio.setScheduledVoiceClipVolume(audioClipId, clip.audioVolume)
                    }
                }

                val nextT = _currentTimeSec.value + (tickMs / 1000f) * currentPlaybackSpeed
                if (nextT >= scene.durationSec) {
                    if (idx < proj.scenes.lastIndex) {
                        _activeSceneIndex.value = idx + 1
                        _currentTimeSec.value = 0f
                    } else {
                        _currentTimeSec.value = scene.durationSec
                        pausePlayback()
                        break
                    }
                } else {
                    _currentTimeSec.value = nextT
                }
                delay(tickMs)
            }
        }
    }

    fun pausePlayback() {
        _isPlaying.value = false
        playbackJob?.cancel()
        playbackJob = null
        audio.stopAllPlayback()
    }

    fun restartPlayback() {
        pausePlayback()
        _activeSceneIndex.value = 0
        _currentTimeSec.value = 0f
        startPlayback()
    }

    fun selectScene(index: Int) {
        val proj = _activeProject.value ?: return
        if (proj.scenes.isEmpty()) return
        val wasPlaying = _isPlaying.value
        pausePlayback()
        _activeSceneIndex.value = index.coerceIn(0, proj.scenes.lastIndex)
        _currentTimeSec.value = 0f
        _selectedElementId.value = null
        if (wasPlaying) startPlayback()
    }

    fun seekToTime(timeSec: Float) {
        val scene = activeSceneOrNull() ?: return
        _currentTimeSec.value = timeSec.coerceIn(0f, scene.durationSec)
    }

    fun cycleSpeed() {
        _playbackSpeed.value = when (_playbackSpeed.value) {
            0.75f -> 1f
            1f -> 1.5f
            1.5f -> 2f
            else -> 0.75f
        }
    }

    fun setFullscreen(enabled: Boolean) { _isFullscreen.value = enabled }

    fun copyAiVideoPromptPack() {
        val project = _activeProject.value
        if (project == null || project.scenes.isEmpty()) {
            _toastMessage.value = "افتح مشروعاً يحتوي على مشاهد أولاً."
            return
        }
        try {
            val promptPack = AiVideoPromptPackBuilder.build(project)
            val clipboard = getApplication<Application>()
                .getSystemService(ClipboardManager::class.java)
                ?: throw IllegalStateException("خدمة الحافظة غير متاحة.")
            clipboard.setPrimaryClip(
                ClipData.newPlainText("Academiyat Studio — AI Video Prompts", promptPack)
            )
            _toastMessage.value =
                "تم نسخ حزمة مطالب الفيديو لـ${project.scenes.size} مشاهد. ألصقها في مزوّد توليد الفيديو ثم استورد المقاطع الناتجة."
        } catch (failure: Exception) {
            Log.e(TAG, "AI video prompt pack creation failed", failure)
            _toastMessage.value = "تعذر إنشاء حزمة مطالب الفيديو: ${failure.localizedMessage ?: "تحقق من المشروع"}"
        }
    }

    // --- JSON Export / Import (SAF) ---

    fun exportProjectJsonToUri(uri: Uri) {
        val proj = _activeProject.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = StudioJsonCodec.encodeProject(proj)
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                _toastMessage.value = "تم حفظ ملف المشروع JSON بنجاح"
            } catch (e: Exception) {
                Log.e(TAG, "JSON export failed", e)
                _toastMessage.value = "تعذر تصدير ملف JSON"
            }
        }
    }

    fun importProjectJsonFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                } ?: throw IllegalStateException("الملف فارغ")
                val decoded = StudioJsonCodec.decodeProject(json)
                if (decoded.scenes.isEmpty()) throw IllegalStateException("لا توجد مشاهد في ملف المشروع")
                repository.save(decoded)
                withContext(Dispatchers.Main) {
                    openProject(decoded, autoPlay = false)
                    _toastMessage.value = "تم استيراد مشروع «${decoded.title}»"
                }
            } catch (e: Exception) {
                Log.e(TAG, "JSON import failed", e)
                _toastMessage.value = "تعذر استيراد ملف المشروع: ${e.localizedMessage ?: ""}"
            }
        }
    }

    // --- MP4 Export ---

    fun exportActiveProject() {
        val project = _activeProject.value ?: return
        pausePlayback()
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            _exportState.value = ExportState.Exporting(0f, 0, project.scenes.size, "جاري تجهيز المشاهد...")
            try {
                val result = exporter.exportProject(
                    project = project,
                    resolution = _exportResolution.value,
                    fps = _exportFps.value,
                    preferHevc = _preferHevc.value,
                ) { p, sIdx, total ->
                    val status = when {
                        p >= 0.96f -> "جاري التحقق من سلامة الملف..."
                        p >= 0.87f -> "جاري دمج المسارات الصوتية (AAC)..."
                        else -> "جاري ترميز الفيديو (${sIdx + 1}/$total)..."
                    }
                    _exportState.value = ExportState.Exporting(p, sIdx, total, status)
                }
                _exportState.value = ExportState.Success(
                    uriString = result.uri.toString(),
                    displayName = result.displayName,
                    hasAudio = result.hasAudio,
                    fileSizeBytes = result.fileSizeBytes,
                    durationMs = result.durationMs,
                    codecLabel = result.codecLabel,
                )
            } catch (e: CancellationException) {
                _exportState.value = ExportState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "MP4 export failed", e)
                _exportState.value = ExportState.Error(e.localizedMessage ?: "تعذر تصدير الفيديو.")
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        _exportState.value = ExportState.Idle
    }

    fun dismissExportBanner() { _exportState.value = ExportState.Idle }

    private fun activeSceneOrNull(): StudioScene? {
        val p = _activeProject.value ?: return null
        if (p.scenes.isEmpty()) return null
        return p.scenes[_activeSceneIndex.value.coerceIn(0, p.scenes.lastIndex)]
    }

    private fun saveSilently(project: StudioProject) {
        viewModelScope.launch {
            try {
                repository.save(project)
            } catch (e: Exception) {
                Log.e(TAG, "Failed persisting project safely", e)
                _toastMessage.value = "تعذر حفظ التعديل في قاعدة البيانات: ${e.localizedMessage ?: ""}"
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pausePlayback()
        audio.release()
    }
}
