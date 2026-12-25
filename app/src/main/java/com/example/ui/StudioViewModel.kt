package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ArqAiRepository
import com.example.data.ProjectRepository
import com.example.engine.GeometryValidator
import com.example.model.AiBuildProposal
import com.example.model.AiOperation
import com.example.model.AiReconstructionResult
import com.example.model.AiSourceStatus
import com.example.model.ArchElement
import com.example.model.ArchProject
import com.example.model.ArchRoom
import com.example.model.CameraPreset
import com.example.model.CameraState
import com.example.model.CatalogItem
import com.example.model.CatalogLibrary
import com.example.model.DisplayUnit
import com.example.model.FloorLevel
import com.example.model.MaterialPreset
import com.example.model.ProjectVersion
import com.example.model.RenderMode
import com.example.model.SavedCamera
import com.example.model.StarterTemplates
import com.example.model.SubPart
import com.example.model.UiState
import com.example.model.UnitSystem
import com.example.model.ValidationIssue
import com.example.model.ViewportTheme
import com.example.model.ViewportToolMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

private const val TAG = "StudioViewModel"

sealed interface SaveStatus {
    data object Saved : SaveStatus
    data object Saving : SaveStatus
    data object Unsaved : SaveStatus
    data class Error(val message: String) : SaveStatus
}

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data class Working(val status: String) : AiTaskState
    data class ProposalReady(val proposal: AiBuildProposal) : AiTaskState
    data class ReconstructionReady(val result: AiReconstructionResult) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

class StudioViewModel(
    private val projectRepo: ProjectRepository,
    private val aiRepo: ArqAiRepository,
    val currentUserId: String
) : ViewModel() {

    val projectsState: StateFlow<UiState<List<ArchProject>>> = projectRepo.observeProjects(currentUserId)
        .map<List<ArchProject>, UiState<List<ArchProject>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Failed observing projects", root)
            emit(UiState.Error(root.message ?: "Erro ao carregar projetos."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val customMaterials: StateFlow<List<MaterialPreset>> = projectRepo.observeCustomMaterials(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Failed observing custom materials", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeProject = MutableStateFlow<ArchProject?>(null)
    val activeProject: StateFlow<ArchProject?> = _activeProject.asStateFlow()

    private val _versions = MutableStateFlow<List<ProjectVersion>>(emptyList())
    val versions: StateFlow<List<ProjectVersion>> = _versions.asStateFlow()
    private var versionsJob: Job? = null

    private val _camera = MutableStateFlow(CameraState())
    val camera: StateFlow<CameraState> = _camera.asStateFlow()

    private val _selectedUids = MutableStateFlow<Set<String>>(emptySet())
    val selectedUids: StateFlow<Set<String>> = _selectedUids.asStateFlow()

    private val _isolatedUid = MutableStateFlow<String?>(null)
    val isolatedUid: StateFlow<String?> = _isolatedUid.asStateFlow()

    private val _activeFloorFilter = MutableStateFlow<Int?>(null)
    val activeFloorFilter: StateFlow<Int?> = _activeFloorFilter.asStateFlow()

    private val _toolMode = MutableStateFlow(ViewportToolMode.SELECT)
    val toolMode: StateFlow<ViewportToolMode> = _toolMode.asStateFlow()

    private val _saveStatus = MutableStateFlow<SaveStatus>(SaveStatus.Saved)
    val saveStatus: StateFlow<SaveStatus> = _saveStatus.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _favoriteTypes = MutableStateFlow<Set<String>>(
        setOf("WALL_STRAIGHT", "DOOR_PIVOT", "WINDOW_PANORAMIC", "ROOF_GABLE", "SOFA", "POOL_RECT", "TREE_DECIDUOUS")
    )
    val favoriteTypes: StateFlow<Set<String>> = _favoriteTypes.asStateFlow()

    private val _aiState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiState: StateFlow<AiTaskState> = _aiState.asStateFlow()

    private val _validationIssues = MutableStateFlow<List<ValidationIssue>>(emptyList())
    val validationIssues: StateFlow<List<ValidationIssue>> = _validationIssues.asStateFlow()

    private val undoStack = ArrayDeque<ArchProject>()
    private val redoStack = ArrayDeque<ArchProject>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private var autosaveJob: Job? = null

    fun clearToast() { _toastMessage.value = null }
    private fun showToast(msg: String) { _toastMessage.value = msg }

    fun createAndOpenProject(templateKey: String, name: String) {
        val cleanName = name.trim().ifBlank { "Novo Projeto" }
        val draft = StarterTemplates.build(templateKey, cleanName, currentUserId)
        viewModelScope.launch {
            _saveStatus.value = SaveStatus.Saving
            val res = projectRepo.createProject(draft)
            res.onSuccess { id ->
                openProject(draft.copy(id = id))
                _saveStatus.value = SaveStatus.Saved
                showToast("Projeto '$cleanName' criado.")
            }.onFailure { err ->
                _saveStatus.value = SaveStatus.Error(err.localizedMessage ?: "Erro ao criar projeto.")
                showToast("Erro ao salvar na nuvem: ${err.localizedMessage}")
            }
        }
    }

    fun openProject(project: ArchProject) {
        undoStack.clear()
        redoStack.clear()
        syncUndoRedoFlags()
        _activeProject.value = project
        _selectedUids.value = emptySet()
        _isolatedUid.value = null
        _activeFloorFilter.value = null
        _camera.value = CameraState(yawDeg = 38f, pitchDeg = 24f, zoom = 1.0f)
        _saveStatus.value = SaveStatus.Saved
        refreshValidation(project)

        versionsJob?.cancel()
        if (project.id.isNotBlank()) {
            versionsJob = viewModelScope.launch {
                projectRepo.observeVersions(currentUserId, project.id)
                    .catch { emit(emptyList()) }
                    .collect { _versions.value = it }
            }
        }
    }

    fun closeProject() {
        autosaveJob?.cancel()
        val p = _activeProject.value
        if (p != null && _saveStatus.value == SaveStatus.Unsaved) {
            saveNow()
        }
        versionsJob?.cancel()
        _activeProject.value = null
        _selectedUids.value = emptySet()
        _isolatedUid.value = null
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            projectRepo.deleteProject(projectId).onSuccess {
                if (_activeProject.value?.id == projectId) _activeProject.value = null
                showToast("Projeto excluído.")
            }.onFailure { showToast("Não foi possível excluir: ${it.localizedMessage}") }
        }
    }

    fun duplicateProject(project: ArchProject) {
        viewModelScope.launch {
            val copy = project.copy(id = "", name = "${project.name} (Cópia)")
            projectRepo.createProject(copy).onSuccess {
                showToast("Projeto duplicado.")
            }.onFailure { showToast("Erro ao duplicar: ${it.localizedMessage}") }
        }
    }

    fun renameProject(project: ArchProject, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        if (_activeProject.value?.id == project.id) {
            mutateProject { it.copy(name = clean) }
        } else {
            viewModelScope.launch {
                projectRepo.updateProject(project.copy(name = clean))
            }
        }
    }

    private fun pushUndo(snapshot: ArchProject) {
        undoStack.addLast(snapshot)
        if (undoStack.size > 35) undoStack.removeFirst()
        redoStack.clear()
        syncUndoRedoFlags()
    }

    private fun syncUndoRedoFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    private fun mutateProject(recordUndo: Boolean = true, transform: (ArchProject) -> ArchProject) {
        val current = _activeProject.value ?: return
        if (recordUndo) pushUndo(current)
        val updated = transform(current)
        _activeProject.value = updated
        _saveStatus.value = SaveStatus.Unsaved
        refreshValidation(updated)
        scheduleAutosave()
    }

    private fun refreshValidation(project: ArchProject) {
        _validationIssues.value = GeometryValidator.validate(project)
    }

    private fun scheduleAutosave() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(2500L)
            saveNow()
        }
    }

    fun saveNow() {
        val p = _activeProject.value ?: return
        if (p.id.isBlank()) return
        viewModelScope.launch {
            _saveStatus.value = SaveStatus.Saving
            projectRepo.updateProject(p).onSuccess {
                _saveStatus.value = SaveStatus.Saved
            }.onFailure { err ->
                _saveStatus.value = SaveStatus.Error(err.localizedMessage ?: "Falha ao salvar")
            }
        }
    }

    fun saveVersionSnapshot(label: String) {
        val p = _activeProject.value ?: return
        if (p.id.isBlank()) return
        viewModelScope.launch {
            val clean = label.trim().ifBlank { "Versão ${p.elements.size} obj." }
            projectRepo.saveVersionSnapshot(p, clean, "${p.elements.size} elementos · ${p.floors.size} pavimentos")
                .onSuccess { showToast("Versão '$clean' salva no histórico.") }
                .onFailure { showToast("Erro ao criar versão: ${it.localizedMessage}") }
        }
    }

    fun restoreVersion(version: ProjectVersion) {
        mutateProject { p ->
            p.copy(
                elements = version.elements,
                rooms = version.rooms,
                floors = version.floors.ifEmpty { p.floors }
            )
        }
        showToast("Versão '${version.label}' restaurada.")
    }

    fun deleteVersion(versionId: String) {
        val pid = _activeProject.value?.id ?: return
        viewModelScope.launch {
            projectRepo.deleteVersion(pid, versionId)
        }
    }

    fun undo() {
        val current = _activeProject.value ?: return
        if (undoStack.isEmpty()) return
        redoStack.addLast(current)
        val prev = undoStack.removeLast()
        _activeProject.value = prev
        syncUndoRedoFlags()
        _saveStatus.value = SaveStatus.Unsaved
        refreshValidation(prev)
        scheduleAutosave()
    }

    fun redo() {
        val current = _activeProject.value ?: return
        if (redoStack.isEmpty()) return
        undoStack.addLast(current)
        val next = redoStack.removeLast()
        _activeProject.value = next
        syncUndoRedoFlags()
        _saveStatus.value = SaveStatus.Unsaved
        refreshValidation(next)
        scheduleAutosave()
    }

    // Camera & Viewport
    fun setCamera(cam: CameraState) { _camera.value = cam }
    fun applyCameraPreset(preset: CameraPreset) {
        _camera.value = _camera.value.copy(
            yawDeg = preset.yawDeg,
            pitchDeg = preset.pitchDeg,
            ortho = preset.ortho,
            zoom = if (preset == CameraPreset.TOP_PLAN) 1.08f else 1.0f
        )
    }

    fun saveCurrentCamera(name: String) {
        val cam = _camera.value
        val preset = SavedCamera(
            uid = "cam_${UUID.randomUUID().toString().take(6)}",
            name = name.trim().ifBlank { "Vista Salva" },
            yawDeg = cam.yawDeg,
            pitchDeg = cam.pitchDeg,
            zoom = cam.zoom,
            ortho = cam.ortho
        )
        mutateProject(recordUndo = false) { it.copy(savedCameras = it.savedCameras + preset) }
        showToast("Câmera '${preset.name}' salva.")
    }

    fun applySavedCamera(cam: SavedCamera) {
        _camera.value = _camera.value.copy(
            yawDeg = cam.yawDeg,
            pitchDeg = cam.pitchDeg,
            zoom = cam.zoom,
            ortho = cam.ortho
        )
    }

    fun setToolMode(mode: ViewportToolMode) { _toolMode.value = mode }
    fun setFloorFilter(floor: Int?) { _activeFloorFilter.value = floor }
    fun setRenderMode(mode: RenderMode) { mutateProject(false) { it.copy(renderMode = mode) } }
    fun setViewportTheme(theme: ViewportTheme) { mutateProject(false) { it.copy(viewportTheme = theme) } }
    fun setSunHour(hour: Float) { mutateProject(false) { it.copy(sunHour = hour.coerceIn(0f, 24f)) } }
    fun setSunAzimuth(az: Float) { mutateProject(false) { it.copy(sunAzimuth = az.coerceIn(0f, 360f)) } }
    fun setUnits(system: UnitSystem, unit: DisplayUnit, precision: Int) {
        mutateProject(false) { it.copy(unitSystem = system, displayUnit = unit, decimalPrecision = precision.coerceIn(0, 4)) }
    }

    fun toggleFavorite(typeName: String) {
        val cur = _favoriteTypes.value
        _favoriteTypes.value = if (typeName in cur) cur - typeName else cur + typeName
    }

    // Selection & Element Manipulation
    fun onElementTap(uid: String?, multiSelect: Boolean = false) {
        if (uid == null) {
            if (!multiSelect) _selectedUids.value = emptySet()
            return
        }
        _selectedUids.value = if (multiSelect) {
            val cur = _selectedUids.value
            if (uid in cur) cur - uid else cur + uid
        } else {
            setOf(uid)
        }
    }

    fun selectSingle(uid: String) { _selectedUids.value = setOf(uid) }

    fun toggleIsolateSelected() {
        val sel = _selectedUids.value.firstOrNull() ?: return
        _isolatedUid.value = if (_isolatedUid.value == sel) null else sel
    }

    fun addFromCatalog(item: CatalogItem) {
        val p = _activeProject.value ?: return
        val floorIdx = _activeFloorFilter.value ?: 0
        val floorY = p.floors.firstOrNull { it.levelIndex == floorIdx }?.elevationM ?: (floorIdx * 3.1f)
        val el = CatalogLibrary.createElementFromCatalog(
            item = item,
            x = ((p.elements.size % 5) - 2) * 0.6f,
            y = floorY,
            z = ((p.elements.size % 3) - 1) * 0.6f,
            floorLevel = floorIdx
        )
        mutateProject { it.copy(elements = it.elements + el) }
        _selectedUids.value = setOf(el.uid)
        showToast("${el.name} adicionado.")
    }

    private fun snap(v: Float): Float {
        val cam = _camera.value
        if (!cam.snapEnabled) return v
        val step = cam.snapStepM.coerceAtLeast(0.05f)
        return (v / step).roundToInt() * step
    }

    fun moveSelected(dx: Float, dz: Float) {
        val sel = _selectedUids.value
        if (sel.isEmpty()) return
        mutateProject(recordUndo = false) { p ->
            p.copy(elements = p.elements.map { el ->
                if (el.uid in sel && !el.locked) el.copy(x = snap(el.x + dx), z = snap(el.z + dz)) else el
            })
        }
    }

    fun rotateSelected(deltaDeg: Float) {
        val sel = _selectedUids.value
        if (sel.isEmpty()) return
        mutateProject(recordUndo = false) { p ->
            p.copy(elements = p.elements.map { el ->
                if (el.uid in sel && !el.locked) el.copy(rotationY = (el.rotationY + deltaDeg) % 360f) else el
            })
        }
    }

    fun resizeSelected(scaleFactor: Float) {
        val sel = _selectedUids.value
        if (sel.isEmpty()) return
        val safe = scaleFactor.coerceIn(0.8f, 1.25f)
        mutateProject(recordUndo = false) { p ->
            p.copy(elements = p.elements.map { el ->
                if (el.uid in sel && !el.locked) {
                    el.copy(
                        width = (el.width * safe).coerceIn(0.1f, 35f),
                        height = (el.height * safe).coerceIn(0.05f, 25f),
                        depth = (el.depth * safe).coerceIn(0.05f, 35f)
                    )
                } else el
            })
        }
    }

    fun updateElement(updated: ArchElement) {
        mutateProject { p ->
            p.copy(elements = p.elements.map { if (it.uid == updated.uid) updated else it })
        }
    }

    fun applyMaterialToSelected(mat: MaterialPreset) {
        val sel = _selectedUids.value
        if (sel.isEmpty()) return
        mutateProject { p ->
            p.copy(elements = p.elements.map { el ->
                if (el.uid in sel && !el.locked) {
                    el.copy(
                        materialId = mat.id,
                        colorHex = mat.colorHex,
                        roughness = mat.roughness,
                        metallic = mat.metallic,
                        opacity = mat.opacity
                    )
                } else el
            })
        }
        showToast("Material '${mat.name}' aplicado.")
    }

    fun saveCustomMaterial(mat: MaterialPreset) {
        viewModelScope.launch {
            projectRepo.saveCustomMaterial(mat)
                .onSuccess { showToast("Material '${mat.name}' salvo na biblioteca.") }
                .onFailure { showToast("Erro ao salvar material: ${it.localizedMessage}") }
        }
    }

    fun updateSubPart(elementUid: String, index: Int, newColorHex: String) {
        mutateProject { p ->
            p.copy(elements = p.elements.map { el ->
                if (el.uid != elementUid) el else {
                    val list = el.subParts.toMutableList()
                    if (index in list.indices) {
                        list[index] = list[index].copy(colorHex = newColorHex)
                    }
                    el.copy(subParts = list)
                }
            })
        }
    }

    fun duplicateSelected() {
        val p = _activeProject.value ?: return
        val sel = _selectedUids.value
        val clones = p.elements.filter { it.uid in sel }.map { el ->
            el.copy(
                uid = "el_${UUID.randomUUID().toString().take(8)}",
                name = "${el.name} (Cópia)",
                x = el.x + 1.2f,
                z = el.z + 0.8f
            )
        }
        if (clones.isEmpty()) return
        mutateProject { it.copy(elements = it.elements + clones) }
        _selectedUids.value = clones.map { it.uid }.toSet()
        showToast("${clones.size} elemento(s) duplicado(s).")
    }

    fun mirrorSelected() {
        val sel = _selectedUids.value
        if (sel.isEmpty()) return
        mutateProject { p ->
            p.copy(elements = p.elements.map { el ->
                if (el.uid in sel && !el.locked) el.copy(x = -el.x, rotationY = -el.rotationY) else el
            })
        }
        showToast("Elemento espelhado no eixo X.")
    }

    fun arrayRepeatSelected(count: Int = 3, stepX: Float = 2.0f) {
        val p = _activeProject.value ?: return
        val base = p.elements.firstOrNull { it.uid in _selectedUids.value } ?: return
        val copies = (1 until count.coerceIn(2, 6)).map { i ->
            base.copy(
                uid = "el_${UUID.randomUUID().toString().take(8)}",
                name = "${base.name} #$i",
                x = base.x + i * stepX
            )
        }
        mutateProject { it.copy(elements = it.elements + copies) }
        showToast("Repetição procedural: +${copies.size} cópias.")
    }

    fun deleteSelected() {
        val sel = _selectedUids.value
        if (sel.isEmpty()) return
        mutateProject { p ->
            p.copy(elements = p.elements.filterNot { it.uid in sel && !it.locked })
        }
        _selectedUids.value = emptySet()
        if (_isolatedUid.value in sel) _isolatedUid.value = null
        showToast("Elemento(s) removido(s).")
    }

    fun approveElement(uid: String, approved: Boolean) {
        mutateProject { p ->
            p.copy(elements = p.elements.map { if (it.uid == uid) it.copy(approved = approved) else it })
        }
    }

    // Terrain Sculpting
    fun sculptTerrain(deltaY: Float) {
        mutateProject(recordUndo = false) { p ->
            val updated = p.terrainGrid.mapIndexed { idx, h ->
                val gx = idx % 9
                val gz = idx / 9
                val centerWeight = 1f - ((kotlin.math.abs(gx - 4) + kotlin.math.abs(gz - 4)) / 10f)
                (h + deltaY * centerWeight.coerceAtLeast(0.15f)).coerceIn(-2.5f, 4.5f)
            }
            p.copy(terrainGrid = updated)
        }
    }

    fun applyTerrainPreset(preset: String) {
        mutateProject { p ->
            val grid = List(81) { idx ->
                val gx = idx % 9; val gz = idx / 9
                when (preset) {
                    "HILL" -> (1.8f * (1f - ((gx - 4) * (gx - 4) + (gz - 4) * (gz - 4)) / 24f)).coerceAtLeast(0f)
                    "VALLEY" -> (-1.2f * (1f - ((gx - 4) * (gx - 4) + (gz - 4) * (gz - 4)) / 24f)).coerceAtMost(0f)
                    "SLOPE" -> (gz - 4) * 0.28f
                    "PLATEAU" -> if (gx in 2..6 && gz in 2..6) 1.0f else 0f
                    else -> 0f
                }
            }
            p.copy(terrainGrid = grid)
        }
        showToast("Terreno atualizado ($preset).")
    }

    // Floors, Rooms & Layers
    fun addFloor(name: String, isBasement: Boolean = false) {
        val p = _activeProject.value ?: return
        val nextIdx = if (isBasement) (p.floors.minOfOrNull { it.levelIndex } ?: 0) - 1
        else (p.floors.maxOfOrNull { it.levelIndex } ?: 0) + 1
        val elev = if (isBasement) nextIdx * 3.0f else p.floors.filter { it.levelIndex >= 0 }.sumOf { it.heightM.toDouble() }.toFloat()
        val floor = FloorLevel(nextIdx, name.ifBlank { if (isBasement) "Subsolo $nextIdx" else "Pavimento $nextIdx" }, elev, 3.0f)
        mutateProject { it.copy(floors = (it.floors + floor).sortedBy { f -> f.levelIndex }) }
        showToast("Pavimento '${floor.name}' adicionado.")
    }

    fun duplicateFloor(sourceLevel: Int) {
        val p = _activeProject.value ?: return
        val maxIdx = (p.floors.maxOfOrNull { it.levelIndex } ?: 0) + 1
        val elev = p.floors.filter { it.levelIndex >= 0 }.sumOf { it.heightM.toDouble() }.toFloat()
        val srcElev = p.floors.firstOrNull { it.levelIndex == sourceLevel }?.elevationM ?: 0f
        val clones = p.elements.filter { it.floorLevel == sourceLevel && it.type.category != com.example.model.ElementCategory.TERRAIN }
            .map { el ->
                el.copy(
                    uid = "el_${UUID.randomUUID().toString().take(8)}",
                    floorLevel = maxIdx,
                    y = el.y - srcElev + elev
                )
            }
        val newFloor = FloorLevel(maxIdx, "Pavimento $maxIdx", elev, 3.0f)
        mutateProject { it.copy(floors = it.floors + newFloor, elements = it.elements + clones) }
        showToast("Pavimento duplicado com ${clones.size} elementos.")
    }

    fun toggleFloorVisibility(levelIndex: Int) {
        mutateProject(false) { p ->
            p.copy(floors = p.floors.map { if (it.levelIndex == levelIndex) it.copy(visible = !it.visible) else it })
        }
    }

    fun toggleLayerVisibility(layerUid: String) {
        mutateProject(false) { p ->
            p.copy(layers = p.layers.map { if (it.uid == layerUid) it.copy(visible = !it.visible) else it })
        }
    }

    fun toggleLayerLock(layerUid: String) {
        mutateProject(false) { p ->
            p.copy(layers = p.layers.map { if (it.uid == layerUid) it.copy(locked = !it.locked) else it })
        }
    }

    fun addRoom(name: String, category: String, width: Float, depth: Float, height: Float) {
        val floor = _activeFloorFilter.value ?: 0
        val room = ArchRoom(
            uid = "rm_${UUID.randomUUID().toString().take(6)}",
            name = name.trim().ifBlank { "Novo Cômodo" },
            category = category,
            floorLevel = floor,
            width = width.coerceIn(1f, 30f),
            depth = depth.coerceIn(1f, 30f),
            ceilingHeight = height.coerceIn(2.0f, 12f)
        )
        mutateProject { it.copy(rooms = it.rooms + room) }
        showToast("Cômodo '${room.name}' adicionado.")
    }

    fun toggleRoomVisibility(roomUid: String) {
        mutateProject(false) { p ->
            p.copy(rooms = p.rooms.map { if (it.uid == roomUid) it.copy(visible = !it.visible) else it })
        }
    }

    fun deleteRoom(roomUid: String) {
        mutateProject { p -> p.copy(rooms = p.rooms.filterNot { it.uid == roomUid }) }
    }

    // AI Construction Assistant
    fun resetAiState() { _aiState.value = AiTaskState.Idle }

    fun sendAiCommand(command: String, generateAlternative: Boolean = false) {
        val p = _activeProject.value ?: return
        val selected = _selectedUids.value.firstOrNull()?.let { id -> p.elements.firstOrNull { it.uid == id } }
        viewModelScope.launch {
            _aiState.value = AiTaskState.Working("Enviando comando ao Gemini...")
            try {
                val proposal = aiRepo.interpretConstructionCommand(
                    command = command,
                    project = p,
                    selectedElement = selected,
                    generateAlternative = generateAlternative,
                    onStatus = { _aiState.value = AiTaskState.Working(it) }
                )
                _aiState.value = AiTaskState.ProposalReady(proposal)
            } catch (e: TimeoutCancellationException) {
                _aiState.value = AiTaskState.Error("Tempo esgotado. Tente um comando mais direto.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI command failed", e)
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Falha na comunicação com a IA.")
            }
        }
    }

    fun applyAiOperations(ops: List<AiOperation>, summaryLabel: String) {
        mutateProject { p ->
            var list = p.elements.toMutableList()
            for (op in ops) {
                when (op.action) {
                    "ADD" -> list.add(aiRepo.operationToElement(op))
                    "UPDATE" -> {
                        val idx = list.indexOfFirst { it.uid == op.targetUid }
                        if (idx >= 0) {
                            val cur = list[idx]
                            list[idx] = cur.copy(
                                name = op.name.ifBlank { cur.name },
                                x = op.x, y = op.y, z = op.z,
                                width = op.width, height = op.height, depth = op.depth,
                                rotationY = op.rotationY,
                                floorLevel = op.floorLevel,
                                colorHex = op.colorHex,
                                materialId = op.materialId,
                                opacity = op.opacity,
                                aiSource = AiSourceStatus.AI_GENERATED,
                                aiNotes = op.notes
                            )
                        }
                    }
                    "DELETE" -> list.removeAll { it.uid == op.targetUid }
                }
            }
            p.copy(elements = list)
        }
        _aiState.value = AiTaskState.Idle
        showToast("IA aplicada: $summaryLabel")
    }

    // AI Photo-to-Build
    fun runPhotoReconstruction(
        bitmaps: List<Bitmap>,
        tags: List<String>,
        calibrationNote: String,
        instructions: String
    ) {
        viewModelScope.launch {
            _aiState.value = AiTaskState.Working("Preparando imagens para reconstrução 3D...")
            try {
                val result = aiRepo.reconstructFromPhotos(
                    bitmaps = bitmaps,
                    tags = tags,
                    calibrationNote = calibrationNote,
                    instructions = instructions,
                    onStatus = { _aiState.value = AiTaskState.Working(it) }
                )
                _aiState.value = AiTaskState.ReconstructionReady(result)
            } catch (e: TimeoutCancellationException) {
                _aiState.value = AiTaskState.Error("A análise de fotografia expirou. Tente menos imagens ou mais leves.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Photo reconstruction failed", e)
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Falha na reconstrução por fotografia.")
            }
        }
    }

    fun applyReconstruction(elements: List<ArchElement>, replaceCurrent: Boolean, title: String) {
        mutateProject { p ->
            val merged = if (replaceCurrent) elements else p.elements + elements
            val maxFloor = (merged.maxOfOrNull { it.floorLevel } ?: 0).coerceAtLeast(0)
            val newFloors = (0..maxFloor).map { idx ->
                p.floors.firstOrNull { it.levelIndex == idx }
                    ?: FloorLevel(idx, if (idx == 0) "Térreo" else "Pavimento $idx", idx * 3.1f, 3.1f)
            }
            p.copy(
                name = if (replaceCurrent && title.isNotBlank()) title else p.name,
                elements = merged,
                floors = newFloors
            )
        }
        _aiState.value = AiTaskState.Idle
        showToast("${elements.size} elementos reconstruídos inseridos no viewport 3D.")
    }
}
