package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.StoryboardAiGenerator
import com.example.audio.ArabicTtsController
import com.example.data.ProjectRepository
import com.example.export.VideoExporter
import com.example.model.AppDestination
import com.example.model.BoardFontStyle
import com.example.model.BoardTheme
import com.example.model.CustomStroke
import com.example.model.ExportState
import com.example.model.GenerationState
import com.example.model.SketchAccent
import com.example.model.WhiteboardProject
import com.example.model.WhiteboardScene
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProjectRepository(application)
    private val aiGenerator = StoryboardAiGenerator()
    private val exporter = VideoExporter(application)
    private val tts = ArabicTtsController(application)

    val savedProjects: StateFlow<List<WhiteboardProject>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _destination = MutableStateFlow(AppDestination.CREATE)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _darkMode = MutableStateFlow(false)
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    // Create screen form state
    private val _scriptInput = MutableStateFlow("")
    val scriptInput: StateFlow<String> = _scriptInput.asStateFlow()

    private val _targetScenes = MutableStateFlow(4)
    val targetScenes: StateFlow<Int> = _targetScenes.asStateFlow()

    private val _selectedTheme = MutableStateFlow(BoardTheme.WHITEBOARD)
    val selectedTheme: StateFlow<BoardTheme> = _selectedTheme.asStateFlow()

    private val _selectedFont = MutableStateFlow(BoardFontStyle.CAIRO)
    val selectedFont: StateFlow<BoardFontStyle> = _selectedFont.asStateFlow()

    private val _showHand = MutableStateFlow(true)
    val showHand: StateFlow<Boolean> = _showHand.asStateFlow()

    private val _enableVoice = MutableStateFlow(true)
    val enableVoice: StateFlow<Boolean> = _enableVoice.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    // Studio state
    private val _activeProject = MutableStateFlow<WhiteboardProject?>(null)
    val activeProject: StateFlow<WhiteboardProject?> = _activeProject.asStateFlow()

    private val _activeSceneIndex = MutableStateFlow(0)
    val activeSceneIndex: StateFlow<Int> = _activeSceneIndex.asStateFlow()

    private val _sceneProgress = MutableStateFlow(0f)
    val sceneProgress: StateFlow<Float> = _sceneProgress.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var playbackJob: Job? = null
    private var generationJob: Job? = null
    private var exportJob: Job? = null

    fun navigateTo(dest: AppDestination) {
        if (dest != AppDestination.STUDIO) {
            pausePlayback()
            _isFullscreen.value = false
        }
        _destination.value = dest
    }

    fun toggleDarkMode() {
        _darkMode.value = !_darkMode.value
    }

    fun setScriptInput(text: String) {
        _scriptInput.value = text
        if (_generationState.value is GenerationState.Error) {
            _generationState.value = GenerationState.Idle
        }
    }

    fun setTargetScenes(count: Int) {
        _targetScenes.value = count.coerceIn(2, 8)
    }

    fun setSelectedTheme(theme: BoardTheme) {
        _selectedTheme.value = theme
        _activeProject.value?.let { proj ->
            val updated = proj.copy(boardTheme = theme)
            _activeProject.value = updated
            saveSilently(updated)
        }
    }

    fun setSelectedFont(font: BoardFontStyle) {
        _selectedFont.value = font
        _activeProject.value?.let { proj ->
            val updated = proj.copy(fontStyle = font)
            _activeProject.value = updated
            saveSilently(updated)
        }
    }

    fun setShowHand(enabled: Boolean) {
        _showHand.value = enabled
        _activeProject.value?.let { proj ->
            val updated = proj.copy(showHand = enabled)
            _activeProject.value = updated
            saveSilently(updated)
        }
    }

    fun setEnableVoice(enabled: Boolean) {
        _enableVoice.value = enabled
        if (!enabled) tts.stop()
        _activeProject.value?.let { proj ->
            val updated = proj.copy(enableVoice = enabled)
            _activeProject.value = updated
            saveSilently(updated)
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun generateWithAi() {
        val text = _scriptInput.value.trim()
        if (text.length < 4) {
            _generationState.value = GenerationState.Error("يرجى كتابة موضوع الدرس أو نص الشرح أولاً (4 أحرف على الأقل).")
            return
        }
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _generationState.value = GenerationState.Generating("جاري تحليل النص ورسم المشاهد...")
            try {
                val project = aiGenerator.generateStoryboard(
                    sourceText = text,
                    targetScenes = _targetScenes.value,
                    boardTheme = _selectedTheme.value,
                    fontStyle = _selectedFont.value,
                    showHand = _showHand.value,
                    enableVoice = _enableVoice.value,
                    onStatusUpdate = { status, preview ->
                        _generationState.value = GenerationState.Generating(status, preview)
                    }
                )
                repository.saveProject(project)
                _generationState.value = GenerationState.Idle
                openProjectInStudio(project, autoPlay = true)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI storyboard generation timed out", e)
                _generationState.value = GenerationState.Error(
                    "انتهت مهلة الاتصال بالنموذج. تحقق من الشبكة أو جرب تقليص عدد المشاهد."
                )
            } catch (e: CancellationException) {
                _generationState.value = GenerationState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI storyboard generation failed", e)
                _generationState.value = GenerationState.Error(
                    e.localizedMessage ?: "حدث خطأ أثناء توليد المشاهد بالذكاء الاصطناعي."
                )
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
            _generationState.value = GenerationState.Error("يرجى إدخال النص أولاً لتقسيمه إلى مشاهد.")
            return
        }
        val project = StoryboardAiGenerator.splitTextLocally(
            sourceText = text,
            boardTheme = _selectedTheme.value,
            fontStyle = _selectedFont.value,
            showHand = _showHand.value,
            enableVoice = _enableVoice.value,
        )
        saveSilently(project)
        _generationState.value = GenerationState.Idle
        openProjectInStudio(project, autoPlay = true)
    }

    fun openProjectInStudio(project: WhiteboardProject, autoPlay: Boolean = false) {
        pausePlayback()
        _activeProject.value = project
        _selectedTheme.value = project.boardTheme
        _selectedFont.value = project.fontStyle
        _showHand.value = project.showHand
        _enableVoice.value = project.enableVoice
        _activeSceneIndex.value = 0
        _sceneProgress.value = 0f
        _exportState.value = ExportState.Idle
        _destination.value = AppDestination.STUDIO
        if (autoPlay && project.scenes.isNotEmpty()) {
            startPlayback()
        }
    }

    fun createNewProjectWithSketch(sketchId: String, labelAr: String) {
        val existing = _activeProject.value
        if (existing != null) {
            val newScene = WhiteboardScene(
                title = labelAr,
                explanation = "اكتب شرحاً تعليمياً مبسطاً يظهر باليد بجانب رسم «$labelAr».",
                narration = "في هذا المشهد نستعرض مفهوم $labelAr.",
                sketchId = sketchId,
                accent = SketchAccent.TEAL,
                durationSeconds = 7,
            )
            val updated = existing.copy(scenes = existing.scenes + newScene)
            _activeProject.value = updated
            saveSilently(updated)
            _activeSceneIndex.value = updated.scenes.lastIndex
            _sceneProgress.value = 0f
            _destination.value = AppDestination.STUDIO
            _toastMessage.value = "تمت إضافة مشهد «$labelAr» إلى الاستوديو"
        } else {
            val project = WhiteboardProject(
                title = "شرح: $labelAr",
                sourceText = labelAr,
                boardTheme = _selectedTheme.value,
                fontStyle = _selectedFont.value,
                showHand = _showHand.value,
                enableVoice = _enableVoice.value,
                scenes = listOf(
                    WhiteboardScene(
                        title = labelAr,
                        explanation = "اكتب شرحك التعليمي هنا من زر التعديل ليشاهد الطلاب النص وهو يُكتب باليد.",
                        narration = labelAr,
                        sketchId = sketchId,
                        accent = SketchAccent.AMBER,
                        durationSeconds = 7,
                    )
                ),
            )
            saveSilently(project)
            openProjectInStudio(project, autoPlay = true)
        }
    }

    fun togglePlayPause() {
        if (_isPlaying.value) {
            pausePlayback()
        } else {
            startPlayback()
        }
    }

    fun startPlayback() {
        val project = _activeProject.value ?: return
        if (project.scenes.isEmpty()) return

        if (_activeSceneIndex.value >= project.scenes.lastIndex && _sceneProgress.value >= 0.99f) {
            _activeSceneIndex.value = 0
            _sceneProgress.value = 0f
        }

        _isPlaying.value = true
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            var lastSpokenScene = -1
            val tickMs = 33L // ~30 fps smooth timer (Compose draws smoothly)
            while (_isPlaying.value) {
                val proj = _activeProject.value ?: break
                val idx = _activeSceneIndex.value.coerceIn(0, proj.scenes.lastIndex)
                val scene = proj.scenes[idx]

                if (lastSpokenScene != idx) {
                    lastSpokenScene = idx
                    if (proj.enableVoice && _sceneProgress.value < 0.2f) {
                        tts.speak(scene.narration.ifBlank { "${scene.title}. ${scene.explanation}" })
                    }
                }

                val durationMs = (scene.durationSeconds.coerceIn(3, 18) * 1000f) / _playbackSpeed.value
                val delta = tickMs / durationMs
                val next = _sceneProgress.value + delta
                if (next >= 1f) {
                    if (idx < proj.scenes.lastIndex) {
                        _activeSceneIndex.value = idx + 1
                        _sceneProgress.value = 0f
                    } else {
                        _sceneProgress.value = 1f
                        _isPlaying.value = false
                        break
                    }
                } else {
                    _sceneProgress.value = next
                }
                delay(tickMs)
            }
        }
    }

    fun pausePlayback() {
        _isPlaying.value = false
        playbackJob?.cancel()
        playbackJob = null
        tts.stop()
    }

    fun restartPlayback() {
        pausePlayback()
        _activeSceneIndex.value = 0
        _sceneProgress.value = 0f
        startPlayback()
    }

    fun selectScene(index: Int) {
        val project = _activeProject.value ?: return
        if (project.scenes.isEmpty()) return
        val wasPlaying = _isPlaying.value
        pausePlayback()
        _activeSceneIndex.value = index.coerceIn(0, project.scenes.lastIndex)
        _sceneProgress.value = 0f
        if (wasPlaying) startPlayback()
    }

    fun scrubSceneProgress(progress: Float) {
        _sceneProgress.value = progress.coerceIn(0f, 1f)
    }

    fun cycleSpeed() {
        _playbackSpeed.value = when (_playbackSpeed.value) {
            0.75f -> 1f
            1f -> 1.5f
            1.5f -> 2f
            else -> 0.75f
        }
    }

    fun setFullscreen(enabled: Boolean) {
        _isFullscreen.value = enabled
    }

    fun updateActiveScene(updated: WhiteboardScene) {
        val proj = _activeProject.value ?: return
        val newList = proj.scenes.map { if (it.id == updated.id) updated else it }
        val newProj = proj.copy(scenes = newList)
        _activeProject.value = newProj
        saveSilently(newProj)
        _sceneProgress.value = 0.01f
    }

    fun appendUserStrokeToActiveScene(stroke: CustomStroke) {
        val proj = _activeProject.value ?: return
        val idx = _activeSceneIndex.value.coerceIn(0, proj.scenes.lastIndex)
        val scene = proj.scenes[idx]
        updateActiveScene(scene.copy(customStrokes = scene.customStrokes + stroke))
    }

    fun clearUserStrokesOnActiveScene() {
        val proj = _activeProject.value ?: return
        val idx = _activeSceneIndex.value.coerceIn(0, proj.scenes.lastIndex)
        val scene = proj.scenes[idx]
        updateActiveScene(scene.copy(customStrokes = scene.customStrokes.filter { !it.isUserDrawn }))
    }

    fun addBlankScene() {
        val proj = _activeProject.value ?: return
        val newScene = WhiteboardScene(
            title = "مشهد جديد ${proj.scenes.size + 1}",
            explanation = "أضف شرح هذا المشهد التعليمي ليُكتب باليد تلقائياً.",
            narration = "هذا مشهد جديد في الشرح.",
            sketchId = "lightbulb",
            accent = SketchAccent.entries[proj.scenes.size % SketchAccent.entries.size],
            durationSeconds = 7,
        )
        val updated = proj.copy(scenes = proj.scenes + newScene)
        _activeProject.value = updated
        _activeSceneIndex.value = updated.scenes.lastIndex
        _sceneProgress.value = 0f
        saveSilently(updated)
    }

    fun deleteScene(sceneId: String) {
        val proj = _activeProject.value ?: return
        if (proj.scenes.size <= 1) {
            _toastMessage.value = "يجب إبقاء مشهد واحد على الأقل في الفيديو"
            return
        }
        pausePlayback()
        val newList = proj.scenes.filterNot { it.id == sceneId }
        val updated = proj.copy(scenes = newList)
        _activeProject.value = updated
        _activeSceneIndex.value = _activeSceneIndex.value.coerceIn(0, newList.lastIndex)
        _sceneProgress.value = 0f
        saveSilently(updated)
    }

    fun moveScene(index: Int, delta: Int) {
        val proj = _activeProject.value ?: return
        val target = index + delta
        if (target !in proj.scenes.indices) return
        val mutable = proj.scenes.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(target, item)
        val updated = proj.copy(scenes = mutable)
        _activeProject.value = updated
        _activeSceneIndex.value = target
        saveSilently(updated)
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repository.deleteProject(id)
            if (_activeProject.value?.id == id) {
                pausePlayback()
                _activeProject.value = null
            }
            _toastMessage.value = "تم حذف المشروع"
        }
    }

    fun exportActiveProject() {
        val project = _activeProject.value ?: return
        pausePlayback()
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            _exportState.value = ExportState.Exporting(0f, 0, project.scenes.size)
            try {
                val result = exporter.exportProjectToMp4(project) { progress, sIdx, total ->
                    _exportState.value = ExportState.Exporting(progress, sIdx, total)
                }
                _exportState.value = ExportState.Success(result.uri.toString(), result.displayName)
            } catch (e: CancellationException) {
                _exportState.value = ExportState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video export failed", e)
                _exportState.value = ExportState.Error(
                    e.localizedMessage ?: "تعذر تصدير الفيديو بصيغة MP4."
                )
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        _exportState.value = ExportState.Idle
    }

    fun dismissExportBanner() {
        _exportState.value = ExportState.Idle
    }

    private fun saveSilently(project: WhiteboardProject) {
        viewModelScope.launch {
            repository.saveProject(project)
        }
    }

    override fun onCleared() {
        super.onCleared()
        pausePlayback()
        tts.release()
    }
}
