package com.nh.typemotion.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nh.typemotion.TypeMotionApp
import com.nh.typemotion.data.repository.StorageStats
import com.nh.typemotion.data.repository.TemplateCatalog
import com.nh.typemotion.engine.DeviceExportCapabilities
import com.nh.typemotion.engine.ExportProgress
import com.nh.typemotion.engine.KeyframeEngine
import com.nh.typemotion.engine.Timebase
import com.nh.typemotion.engine.UndoRedoManager
import com.nh.typemotion.model.AnimationConfig
import com.nh.typemotion.model.AnimationPresetType
import com.nh.typemotion.model.AppSettings
import com.nh.typemotion.model.AspectRatio
import com.nh.typemotion.model.BackgroundConfig
import com.nh.typemotion.model.BackgroundType
import com.nh.typemotion.model.BeatMarker
import com.nh.typemotion.model.CustomFontInfo
import com.nh.typemotion.model.EffectConfig
import com.nh.typemotion.model.ExportConfig
import com.nh.typemotion.model.ExportRecord
import com.nh.typemotion.model.InterpolationType
import com.nh.typemotion.model.Keyframe
import com.nh.typemotion.model.KeyframeProperty
import com.nh.typemotion.model.LayerType
import com.nh.typemotion.model.Project
import com.nh.typemotion.model.ProjectJsonCodec
import com.nh.typemotion.model.RecoverySnapshot
import com.nh.typemotion.model.ShapeLayerProps
import com.nh.typemotion.model.TemplateCategory
import com.nh.typemotion.model.TemplateItem
import com.nh.typemotion.model.TextLayerProps
import com.nh.typemotion.model.ThreeDTextProps
import com.nh.typemotion.model.TimelineLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as TypeMotionApp
    private val repo = app.repository
    private val settingsStore = app.settingsStore
    val fontManager = app.fontManager
    val compositor = app.compositor
    val audioEngine = app.audioEngine
    private val exportEngine = app.exportEngine
    private val undoRedo = UndoRedoManager()

    val projects: StateFlow<List<Project>> = repo.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fonts: StateFlow<List<CustomFontInfo>> = repo.observeFonts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repo.builtInFonts())

    val exports: StateFlow<List<ExportRecord>> = repo.observeExports()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recoveries: StateFlow<List<RecoverySnapshot>> = repo.observeRecoveries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val templates: List<TemplateItem> = TemplateCatalog.allTemplates

    private val _activeProject = MutableStateFlow<Project?>(null)
    val activeProject: StateFlow<Project?> = _activeProject.asStateFlow()

    private val _selectedLayerId = MutableStateFlow<String?>(null)
    val selectedLayerId: StateFlow<String?> = _selectedLayerId.asStateFlow()

    private val _playheadUs = MutableStateFlow(0L)
    val playheadUs: StateFlow<Long> = _playheadUs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _autoSaveStatus = MutableStateFlow("Saved")
    val autoSaveStatus: StateFlow<String> = _autoSaveStatus.asStateFlow()

    private val _exportConfig = MutableStateFlow(ExportConfig())
    val exportConfig: StateFlow<ExportConfig> = _exportConfig.asStateFlow()

    private val _exportProgress = MutableStateFlow(ExportProgress(0, 1, "Ready"))
    val exportProgress: StateFlow<ExportProgress> = _exportProgress.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _lastExportRecord = MutableStateFlow<ExportRecord?>(null)
    val lastExportRecord: StateFlow<ExportRecord?> = _lastExportRecord.asStateFlow()

    private val _exportError = MutableStateFlow<String?>(null)
    val exportError: StateFlow<String?> = _exportError.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _storageStats = MutableStateFlow(repo.calculateStorageBreakdown())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _capabilities = MutableStateFlow(exportEngine.detectCapabilities())
    val capabilities: StateFlow<DeviceExportCapabilities> = _capabilities.asStateFlow()

    private val _copiedKeyframes = MutableStateFlow<List<Keyframe>>(emptyList())
    val copiedKeyframes: StateFlow<List<Keyframe>> = _copiedKeyframes.asStateFlow()

    private var playbackJob: Job? = null
    private var autoSaveJob: Job? = null
    private var exportJob: Job? = null
    @Volatile
    private var exportCancelled = false

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun completeOnboarding() {
        viewModelScope.launch { settingsStore.setOnboardingCompleted(true) }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsStore.updateSettings(transform) }
    }

    fun createNewProject(
        name: String,
        aspectRatio: AspectRatio,
        fps: Int,
        durationSec: Int,
        initialText: String = "TYPEMOTION"
    ): Project {
        val durUs = durationSec.coerceIn(1, 120) * Timebase.US_PER_SECOND
        val layer = TimelineLayer(
            name = "Title 1",
            type = LayerType.TEXT,
            startTimeUs = 0L,
            endTimeUs = durUs,
            zIndex = 0,
            textProps = TextLayerProps(text = initialText),
            animations = listOf(
                AnimationConfig(
                    preset = AnimationPresetType.FADE_IN,
                    startTimeUs = 0L,
                    durationUs = 900_000L
                )
            )
        )
        val project = Project(
            name = name.ifBlank { "Untitled Project" },
            aspectRatio = aspectRatio,
            fps = fps,
            durationUs = durUs,
            layers = listOf(layer)
        )
        openProject(project, saveImmediately = true)
        return project
    }

    fun createFromTemplate(template: TemplateItem): Project {
        val cloned = template.project.copy(
            id = UUID.randomUUID().toString(),
            name = template.name,
            createdAtMs = System.currentTimeMillis(),
            updatedAtMs = System.currentTimeMillis()
        )
        openProject(cloned, saveImmediately = true)
        return cloned
    }

    fun openProject(project: Project, saveImmediately: Boolean = false) {
        stopPlayback()
        undoRedo.clear()
        _activeProject.value = project
        _selectedLayerId.value = project.layers.firstOrNull()?.id
        _playheadUs.value = 0L
        _exportConfig.value = _exportConfig.value.copy(
            aspectRatio = project.aspectRatio,
            fps = project.fps
        )
        syncUndoRedoFlags()
        if (saveImmediately) {
            saveNow("Created")
        }
    }

    fun openProjectById(id: String) {
        viewModelScope.launch {
            val loaded = repo.getProject(id)
            if (loaded != null) {
                openProject(loaded, saveImmediately = false)
            }
        }
    }

    fun duplicateProject(projectId: String) {
        viewModelScope.launch {
            val copy = repo.duplicateProject(projectId)
            if (copy != null) {
                _statusMessage.value = "Duplicated '${copy.name}'"
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            if (_activeProject.value?.id == projectId) {
                _activeProject.value = null
            }
            repo.deleteProject(projectId)
            refreshStorageStats()
        }
    }

    fun restoreRecovery(snapshot: RecoverySnapshot) {
        runCatching { ProjectJsonCodec.decode(snapshot.projectJson) }
            .onSuccess { proj ->
                openProject(proj, saveImmediately = true)
                viewModelScope.launch { repo.discardRecovery(snapshot.id) }
                _statusMessage.value = "Recovered '${proj.name}'"
            }
            .onFailure {
                _statusMessage.value = "Recovery data could not be parsed."
            }
    }

    fun discardRecovery(id: String) {
        viewModelScope.launch { repo.discardRecovery(id) }
    }

    fun selectedLayer(): TimelineLayer? {
        val proj = _activeProject.value ?: return null
        val id = _selectedLayerId.value
        return proj.layers.firstOrNull { it.id == id } ?: proj.layers.firstOrNull()
    }

    fun selectLayer(layerId: String) {
        _selectedLayerId.value = layerId
    }

    fun mutateProject(actionLabel: String, transform: (Project) -> Project) {
        val current = _activeProject.value ?: return
        undoRedo.recordBeforeChange(current, actionLabel)
        val updated = transform(current).copy(updatedAtMs = System.currentTimeMillis())
        _activeProject.value = updated
        syncUndoRedoFlags()
        scheduleAutoSave(updated, actionLabel)
    }

    fun mutateSelectedLayer(actionLabel: String, transform: (TimelineLayer) -> TimelineLayer) {
        val layerId = selectedLayer()?.id ?: return
        mutateProject(actionLabel) { proj ->
            proj.copy(
                layers = proj.layers.map { if (it.id == layerId) transform(it) else it }
            )
        }
    }

    fun undo() {
        val current = _activeProject.value ?: return
        val restored = undoRedo.undo(current) ?: return
        _activeProject.value = restored
        syncUndoRedoFlags()
        scheduleAutoSave(restored, "Undo")
    }

    fun redo() {
        val current = _activeProject.value ?: return
        val restored = undoRedo.redo(current) ?: return
        _activeProject.value = restored
        syncUndoRedoFlags()
        scheduleAutoSave(restored, "Redo")
    }

    private fun syncUndoRedoFlags() {
        _canUndo.value = undoRedo.canUndo
        _canRedo.value = undoRedo.canRedo
    }

    private fun scheduleAutoSave(project: Project, reason: String) {
        _autoSaveStatus.value = "Saving..."
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(800L)
            repo.saveProject(project)
            repo.saveRecoverySnapshot(project, reason)
            repo.recordHistory(project.id, reason, ProjectJsonCodec.encode(project))
            _autoSaveStatus.value = "Saved"
        }
    }

    fun saveNow(reason: String = "Manual Save") {
        val proj = _activeProject.value ?: return
        autoSaveJob?.cancel()
        viewModelScope.launch {
            _autoSaveStatus.value = "Saving..."
            repo.saveProject(proj)
            repo.saveRecoverySnapshot(proj, reason)
            _autoSaveStatus.value = "Saved"
            refreshStorageStats()
        }
    }

    fun onAppBackgrounded() {
        val proj = _activeProject.value ?: return
        viewModelScope.launch {
            repo.saveProject(proj)
            repo.saveRecoverySnapshot(proj, "App backgrounded")
        }
    }

    // Layer CRUD
    fun addTextLayer(is3D: Boolean = false) {
        val proj = _activeProject.value ?: return
        val nextZ = (proj.layers.maxOfOrNull { it.zIndex } ?: -1) + 1
        val newLayer = TimelineLayer(
            name = if (is3D) "3D Text ${proj.layers.size + 1}" else "Text ${proj.layers.size + 1}",
            type = if (is3D) LayerType.THREE_D_TEXT else LayerType.TEXT,
            startTimeUs = 0L,
            endTimeUs = proj.durationUs,
            zIndex = nextZ,
            textProps = TextLayerProps(text = if (is3D) "3D TYPE" else "NEW TEXT"),
            threeDProps = if (is3D) ThreeDTextProps(enabled = true) else null
        )
        mutateProject("Add Text Layer") { it.copy(layers = it.layers + newLayer) }
        _selectedLayerId.value = newLayer.id
    }

    fun addShapeLayer() {
        val proj = _activeProject.value ?: return
        val nextZ = (proj.layers.maxOfOrNull { it.zIndex } ?: -1) + 1
        val newLayer = TimelineLayer(
            name = "Shape ${proj.layers.size + 1}",
            type = LayerType.SHAPE,
            startTimeUs = 0L,
            endTimeUs = proj.durationUs,
            zIndex = nextZ,
            shapeProps = ShapeLayerProps()
        )
        mutateProject("Add Shape Layer") { it.copy(layers = it.layers + newLayer) }
        _selectedLayerId.value = newLayer.id
    }

    fun duplicateLayer(layerId: String) {
        val proj = _activeProject.value ?: return
        val src = proj.layers.firstOrNull { it.id == layerId } ?: return
        val nextZ = (proj.layers.maxOfOrNull { it.zIndex } ?: 0) + 1
        val copy = src.copy(
            id = UUID.randomUUID().toString(),
            name = "${src.name} Copy",
            zIndex = nextZ
        )
        mutateProject("Duplicate Layer") { it.copy(layers = it.layers + copy) }
        _selectedLayerId.value = copy.id
    }

    fun deleteLayer(layerId: String) {
        mutateProject("Delete Layer") { proj ->
            val remaining = proj.layers.filterNot { it.id == layerId }
            proj.copy(layers = remaining)
        }
        if (_selectedLayerId.value == layerId) {
            _selectedLayerId.value = _activeProject.value?.layers?.firstOrNull()?.id
        }
    }

    fun splitLayerAtPlayhead(layerId: String) {
        val t = _playheadUs.value
        val proj = _activeProject.value ?: return
        val src = proj.layers.firstOrNull { it.id == layerId } ?: return
        if (t <= src.startTimeUs + 100_000L || t >= src.endTimeUs - 100_000L) return
        val firstHalf = src.copy(endTimeUs = t)
        val secondHalf = src.copy(
            id = UUID.randomUUID().toString(),
            name = "${src.name} (2)",
            startTimeUs = t
        )
        mutateProject("Split Layer") { p ->
            p.copy(layers = p.layers.flatMap { if (it.id == layerId) listOf(firstHalf, secondHalf) else listOf(it) })
        }
    }

    fun moveLayerOrder(layerId: String, delta: Int) {
        val proj = _activeProject.value ?: return
        val sorted = proj.layers.sortedBy { it.zIndex }.toMutableList()
        val idx = sorted.indexOfFirst { it.id == layerId }
        val target = (idx + delta).coerceIn(0, sorted.lastIndex)
        if (idx < 0 || idx == target) return
        val item = sorted.removeAt(idx)
        sorted.add(target, item)
        val reindexed = sorted.mapIndexed { i, l -> l.copy(zIndex = i) }
        mutateProject("Reorder Layers") { it.copy(layers = reindexed) }
    }

    // Keyframes
    fun addOrUpdateKeyframeAtPlayhead(property: KeyframeProperty, value: Float, interp: InterpolationType) {
        val t = _playheadUs.value
        mutateSelectedLayer("Add Keyframe") { layer ->
            layer.copy(
                keyframes = KeyframeEngine.upsertKeyframe(
                    list = layer.keyframes,
                    timeUs = t,
                    property = property,
                    value = value,
                    interpolation = interp
                )
            )
        }
    }

    fun deleteKeyframe(keyframeId: String) {
        mutateSelectedLayer("Delete Keyframe") { layer ->
            layer.copy(keyframes = KeyframeEngine.deleteKeyframe(layer.keyframes, keyframeId))
        }
    }

    fun copyLayerKeyframes() {
        _copiedKeyframes.value = selectedLayer()?.keyframes.orEmpty()
        _statusMessage.value = "Copied ${_copiedKeyframes.value.size} keyframe(s)"
    }

    fun pasteKeyframesAtPlayhead() {
        val clip = _copiedKeyframes.value
        if (clip.isEmpty()) return
        val t = _playheadUs.value
        mutateSelectedLayer("Paste Keyframes") { layer ->
            layer.copy(keyframes = KeyframeEngine.pasteKeyframesAt(layer.keyframes, clip, t))
        }
    }

    // Playback
    fun seekTo(timeUs: Long) {
        val proj = _activeProject.value ?: return
        val targets = buildList {
            add(0L)
            add(proj.durationUs)
            proj.beatMarkers.forEach { add(it.timeUs) }
            proj.layers.forEach { add(it.startTimeUs); add(it.endTimeUs) }
        }
        val snapped = if (settings.value.snapToMarkers && !_isPlaying.value) {
            Timebase.snapTimeUs(timeUs, targets, thresholdUs = 50_000L)
        } else {
            timeUs
        }
        _playheadUs.value = Timebase.clampUs(snapped, 0L, proj.durationUs)
    }

    fun togglePlayback() {
        if (_isPlaying.value) stopPlayback() else startPlayback()
    }

    fun startPlayback() {
        val proj = _activeProject.value ?: return
        if (_isPlaying.value) return
        _isPlaying.value = true
        val audioLayer = proj.layers.firstOrNull { it.type == LayerType.AUDIO && !it.isMuted && it.audioProps != null }
        if (audioLayer?.audioProps != null) {
            audioEngine.startPreview(audioLayer.audioProps.filePath, _playheadUs.value, audioLayer.audioProps.volume)
        }
        playbackJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive && _isPlaying.value) {
                val nowNs = System.nanoTime()
                val deltaUs = (nowNs - lastNs) / 1_000L
                lastNs = nowNs
                val next = _playheadUs.value + deltaUs
                if (next >= proj.durationUs) {
                    _playheadUs.value = 0L
                    if (audioLayer?.audioProps != null) {
                        audioEngine.startPreview(audioLayer.audioProps.filePath, 0L, audioLayer.audioProps.volume)
                    }
                } else {
                    _playheadUs.value = next
                }
                delay(16L)
            }
        }
    }

    fun stopPlayback() {
        _isPlaying.value = false
        playbackJob?.cancel()
        playbackJob = null
        audioEngine.stopPreview()
    }

    // Media & Font Import
    fun importCustomFont(uri: Uri) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { fontManager.importFontFromUri(uri) }
            res.onSuccess { info ->
                repo.saveFont(info)
                _statusMessage.value = "Imported font '${info.displayName}'"
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Font import failed"
            }
        }
    }

    fun renameFont(id: String, newName: String) {
        viewModelScope.launch { repo.renameFont(id, newName) }
    }

    fun deleteFont(font: CustomFontInfo) {
        viewModelScope.launch {
            repo.deleteFont(font)
            refreshStorageStats()
        }
    }

    fun importBackgroundMedia(uri: Uri, isVideo: Boolean) {
        viewModelScope.launch {
            val copied = copyUriToMediaDir(uri, if (isVideo) "bg_vid.mp4" else "bg_img.png")
            if (copied != null) {
                mutateProject("Set Background Media") { proj ->
                    proj.copy(
                        background = proj.background.copy(
                            type = if (isVideo) BackgroundType.VIDEO else BackgroundType.IMAGE,
                            mediaPath = copied.absolutePath
                        )
                    )
                }
                _statusMessage.value = "Background media imported"
            } else {
                _statusMessage.value = "Failed to import media"
            }
        }
    }

    fun importAudioTrack(uri: Uri) {
        viewModelScope.launch {
            val res = audioEngine.importAudioFromUri(uri)
            res.onSuccess { audioProps ->
                val proj = _activeProject.value ?: return@onSuccess
                val nextZ = (proj.layers.maxOfOrNull { it.zIndex } ?: 0) + 1
                val audioLayer = TimelineLayer(
                    name = audioProps.title,
                    type = LayerType.AUDIO,
                    startTimeUs = 0L,
                    endTimeUs = minOf(proj.durationUs, audioProps.trimEndUs),
                    zIndex = nextZ,
                    audioProps = audioProps
                )
                mutateProject("Import Audio") { it.copy(layers = it.layers + audioLayer) }
                _selectedLayerId.value = audioLayer.id
                _statusMessage.value = "Imported '${audioProps.title}'"
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Audio import failed"
            }
        }
    }

    fun addBeatMarkerAtPlayhead() {
        val t = _playheadUs.value
        mutateProject("Add Beat Marker") { proj ->
            val marker = BeatMarker(timeUs = t, label = "Beat ${proj.beatMarkers.size + 1}")
            proj.copy(beatMarkers = (proj.beatMarkers + marker).sortedBy { it.timeUs })
        }
    }

    fun removeBeatMarker(id: String) {
        mutateProject("Remove Beat Marker") { proj ->
            proj.copy(beatMarkers = proj.beatMarkers.filterNot { it.id == id })
        }
    }

    // Export
    fun updateExportConfig(transform: (ExportConfig) -> ExportConfig) {
        _exportConfig.value = transform(_exportConfig.value)
    }

    fun refreshCapabilities() {
        _capabilities.value = exportEngine.detectCapabilities()
    }

    fun startExport(onFinished: (Boolean) -> Unit) {
        val proj = _activeProject.value ?: return
        if (_isExporting.value) return
        stopPlayback()
        _isExporting.value = true
        _exportError.value = null
        _lastExportRecord.value = null
        exportCancelled = false

        exportJob = viewModelScope.launch {
            repo.saveRecoverySnapshot(proj, "Before export")
            val result = exportEngine.exportProject(
                project = proj,
                config = _exportConfig.value,
                playheadTimeUs = _playheadUs.value,
                isCancelled = { exportCancelled },
                onProgress = { prog -> _exportProgress.value = prog }
            )
            _isExporting.value = false
            result.onSuccess { record ->
                repo.saveExportRecord(record)
                repo.discardRecovery("rec_${proj.id}")
                _lastExportRecord.value = record
                refreshStorageStats()
                onFinished(true)
            }.onFailure { err ->
                _exportError.value = err.message ?: "Export failed"
                onFinished(false)
            }
        }
    }

    fun cancelExport() {
        exportCancelled = true
        exportJob?.cancel()
        _isExporting.value = false
        _exportError.value = "Export cancelled"
    }

    fun deleteExport(record: ExportRecord) {
        viewModelScope.launch {
            repo.deleteExportRecord(record)
            refreshStorageStats()
        }
    }

    fun createShareIntent(filePath: String): Intent? {
        val file = File(filePath)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(
            app,
            "${app.packageName}.fileprovider",
            file
        )
        val mime = when (file.extension.lowercase()) {
            "mp4" -> "video/mp4"
            "gif" -> "image/gif"
            "png" -> "image/png"
            "zip" -> "application/zip"
            else -> "*/*"
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun refreshStorageStats() {
        _storageStats.value = repo.calculateStorageBreakdown()
    }

    fun clearCache() {
        repo.clearCache()
        compositor.clearCache()
        refreshStorageStats()
        _statusMessage.value = "Cache cleared"
    }

    private suspend fun copyUriToMediaDir(uri: Uri, fallbackName: String): File? = withContext(Dispatchers.IO) {
        runCatching {
            val dest = File(repo.mediaDir, "${UUID.randomUUID()}_$fallbackName")
            app.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            dest
        }.getOrNull()
    }

    fun templatesByCategory(category: TemplateCategory): List<TemplateItem> =
        TemplateCatalog.byCategory(category)

    override fun onCleared() {
        super.onCleared()
        stopPlayback()
        compositor.clearCache()
    }
}
