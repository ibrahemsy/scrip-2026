package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.StudioAiGenerator
import com.example.audio.AudioStudioController
import com.example.data.StudioRepository
import com.example.export.StudioVideoExporter
import com.example.model.AppDestination
import com.example.model.AppLanguage
import com.example.model.AspectRatioPreset
import com.example.model.AudioClip
import com.example.model.AudioKind
import com.example.model.BoardFontStyle
import com.example.model.BoardTheme
import com.example.model.CameraKeyframe
import com.example.model.CanvasElement
import com.example.model.CustomStroke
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

private const val TAG = "StudioViewModel"

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StudioRepository(application)
    private val aiGenerator = StudioAiGenerator()
    private val exporter = StudioVideoExporter(application)
    private val audio = AudioStudioController(application)

    val savedProjects: StateFlow<List<StudioProject>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _destination = MutableStateFlow(AppDestination.CREATE)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _darkMode = MutableStateFlow(false)
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    private val _appLanguage = MutableStateFlow(AppLanguage.AR)
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    // Create / AI Studio state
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

    private val _recordingElapsedSec = MutableStateFlow(0f)
    val recordingElapsedSec: StateFlow<Float> = _recordingElapsedSec.asStateFlow()

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _exportResolution = MutableStateFlow(ExportResolution.HD_720P)
    val exportResolution: StateFlow<ExportResolution> = _exportResolution.asStateFlow()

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
    fun setExportResolution(res: ExportResolution) { _exportResolution.value = res }

    fun setSelectedTheme(theme: BoardTheme) {
        _selectedTheme.value = theme
        _activeProject.value?.let { mutateProject(pushUndo = true) { p -> p.copy(boardTheme = theme) } }
    }

    fun setSelectedAspect(aspect: AspectRatioPreset) {
        _selectedAspect.value = aspect
        _activeProject.value?.let { mutateProject(pushUndo = true) { p -> p.copy(aspectRatio = aspect) } }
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
                    language = _appLanguage.value,
                    aspectRatio = _selectedAspect.value,
                    boardTheme = _selectedTheme.value,
                    fontStyle = _selectedFont.value,
                    handStyle = _selectedHand.value,
                    enableVoice = _enableVoice.value,
                    onStatus = { status, preview ->
                        _generationState.value = GenerationState.Generating(status, preview)
                    }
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
        )
        saveSilently(project)
        _generationState.value = GenerationState.Idle
        openProject(project, autoPlay = true)
    }

    fun createBlankProject() {
        val project = StudioProject(
            title = "مشروع سبورة جديد",
            language = _appLanguage.value,
            aspectRatio = _selectedAspect.value,
            boardTheme = _selectedTheme.value,
            fontStyle = _selectedFont.value,
            handStyle = _selectedHand.value,
            enableVoice = _enableVoice.value,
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
        _appLanguage.value = project.language
        _selectedAspect.value = project.aspectRatio
        _selectedTheme.value = project.boardTheme
        _selectedFont.value = project.fontStyle
        _selectedHand.value = project.handStyle
        _enableVoice.value = project.enableVoice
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

    fun addImageElementFromUri(uri: Uri) {
        val scene = activeSceneOrNull() ?: return
        viewModelScope.launch {
            // Persist a copy in app-private storage so the project stays valid offline & across restarts
            val localPath = withContext(Dispatchers.IO) {
                try {
                    val imgDir = File(getApplication<Application>().filesDir, "images").apply { mkdirs() }
                    val outFile = File(imgDir, "img_${System.currentTimeMillis()}.jpg")
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(outFile).use { out -> input.copyTo(out) }
                    }
                    Uri.fromFile(outFile).toString()
                } catch (e: Exception) {
                    Log.e(TAG, "Failed importing image", e)
                    try {
                        getApplication<Application>().contentResolver.takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: Exception) {}
                    uri.toString()
                }
            }
            val maxZ = scene.elements.maxOfOrNull { it.zIndex } ?: 0
            val el = CanvasElement(
                type = ElementType.IMAGE,
                x = 0.5f,
                y = 0.5f,
                scale = 0.9f,
                startTimeSec = _currentTimeSec.value.coerceIn(0f, (scene.durationSec - 1f).coerceAtLeast(0f)),
                durationSec = 2.0f,
                animation = ElementAnimation.ZOOM_IN,
                imageUri = localPath,
                zIndex = maxZ + 1,
            )
            mutateActiveScene(pushUndo = true) { it.copy(elements = it.elements + el) }
            _selectedElementId.value = el.id
            _toastMessage.value = "تم استيراد الصورة إلى المشهد"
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
        durationSec: Float,
        cameraStart: CameraKeyframe,
        cameraEnd: CameraKeyframe,
    ) {
        mutateActiveScene(pushUndo = true) {
            it.copy(
                title = title.trim().ifBlank { it.title },
                narration = narration.trim(),
                durationSec = durationSec.coerceIn(3f, 30f),
                cameraStart = cameraStart,
                cameraEnd = cameraEnd,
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

    fun removeMusic() {
        audio.stopMusic()
        mutateProject(pushUndo = true) { it.copy(musicPath = "") }
    }

    fun previewAudioClip(clip: AudioClip) {
        audio.playVoiceFile(clip.filePath, clip.volume)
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
        if (project.musicPath.isNotBlank()) {
            audio.playMusicFile(project.musicPath, project.musicVolume)
        }
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            var lastVoicedScene = -1
            val tickMs = 33L
            while (_isPlaying.value) {
                val proj = _activeProject.value ?: break
                val idx = _activeSceneIndex.value.coerceIn(0, proj.scenes.lastIndex)
                val scene = proj.scenes[idx]

                if (lastVoicedScene != idx) {
                    lastVoicedScene = idx
                    val voiceClip = scene.audioClips.firstOrNull { it.kind == AudioKind.VOICEOVER && !it.isMuted && it.filePath.isNotBlank() }
                    if (voiceClip != null) {
                        audio.playVoiceFile(voiceClip.filePath, voiceClip.volume)
                    } else if (proj.enableVoice && scene.narration.isNotBlank()) {
                        audio.speak(scene.narration, proj.language)
                    }
                }

                val nextT = _currentTimeSec.value + (tickMs / 1000f) * _playbackSpeed.value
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
            _exportState.value = ExportState.Exporting(0f, 0, project.scenes.size)
            try {
                val result = exporter.exportProject(project, _exportResolution.value) { p, sIdx, total ->
                    _exportState.value = ExportState.Exporting(p, sIdx, total)
                }
                _exportState.value = ExportState.Success(result.uri.toString(), result.displayName)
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
        viewModelScope.launch { repository.save(project) }
    }

    override fun onCleared() {
        super.onCleared()
        pausePlayback()
        audio.release()
    }
}
