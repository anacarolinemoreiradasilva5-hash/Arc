package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Rotate90DegreesCw
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.CatalogLibrary
import com.example.model.ViewportToolMode
import com.example.ui.SaveStatus
import com.example.ui.StudioViewModel
import com.example.ui.components.AiAssistantPanel
import com.example.ui.components.InspectorPanel
import com.example.ui.components.PhotoToBuildPanel
import com.example.ui.components.RoomsLayersPanel
import com.example.ui.components.StudioSettingsDialog
import com.example.ui.components.ToolCatalogPanel
import com.example.ui.theme.BlueprintCyan
import com.example.ui.theme.BrassGold
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SageEmerald
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TerracottaWarm
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.viewport.Viewport3DCanvas
import kotlinx.coroutines.delay

private enum class StudioPanel {
    NONE, CATALOG, INSPECTOR, ROOMS, AI, PHOTO
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    viewModel: StudioViewModel,
    onBackToHub: () -> Unit
) {
    BackHandler { onBackToHub() }

    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val camera by viewModel.camera.collectAsStateWithLifecycle()
    val selectedUids by viewModel.selectedUids.collectAsStateWithLifecycle()
    val isolatedUid by viewModel.isolatedUid.collectAsStateWithLifecycle()
    val activeFloorFilter by viewModel.activeFloorFilter.collectAsStateWithLifecycle()
    val toolMode by viewModel.toolMode.collectAsStateWithLifecycle()
    val saveStatus by viewModel.saveStatus.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteTypes.collectAsStateWithLifecycle()
    val customMaterials by viewModel.customMaterials.collectAsStateWithLifecycle()
    val versions by viewModel.versions.collectAsStateWithLifecycle()
    val issues by viewModel.validationIssues.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val toast by viewModel.toastMessage.collectAsStateWithLifecycle()

    val curProject = project ?: return
    val allMaterials = remember(customMaterials) { CatalogLibrary.defaultMaterials + customMaterials }
    val selectedElement = remember(curProject.elements, selectedUids) {
        selectedUids.firstOrNull()?.let { id -> curProject.elements.firstOrNull { it.uid == id } }
    }

    var activeSheet by remember { mutableStateOf(StudioPanel.NONE) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var settingsTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2800L)
            viewModel.clearToast()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
    ) {
        val isWide = maxWidth >= 840.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Command Bar
            Surface(color = StudioSurface, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBackToHub, modifier = Modifier.testTag("back_to_hub_button")) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Projetos", tint = TextSecondaryDark)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                curProject.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                val (stIcon, stTint, stText) = when (saveStatus) {
                                    SaveStatus.Saved -> Triple(Icons.Outlined.CloudDone, SageEmerald, "Salvo")
                                    SaveStatus.Saving -> Triple(Icons.Outlined.CloudSync, BlueprintCyan, "Salvando...")
                                    SaveStatus.Unsaved -> Triple(Icons.Outlined.CloudUpload, BrassGold, "Não salvo")
                                    is SaveStatus.Error -> Triple(Icons.Outlined.CloudUpload, TerracottaWarm, "Erro")
                                }
                                Icon(stIcon, null, tint = stTint, modifier = Modifier.size(12.dp))
                                Text(stText, style = MaterialTheme.typography.labelSmall, color = stTint)
                            }
                        }
                        IconButton(onClick = viewModel::undo, enabled = canUndo, modifier = Modifier.testTag("undo_button")) {
                            Icon(Icons.AutoMirrored.Outlined.Undo, "Desfazer", tint = if (canUndo) BrassGold else TextSecondaryDark.copy(alpha = 0.4f))
                        }
                        IconButton(onClick = viewModel::redo, enabled = canRedo, modifier = Modifier.testTag("redo_button")) {
                            Icon(Icons.AutoMirrored.Outlined.Redo, "Refazer", tint = if (canRedo) BrassGold else TextSecondaryDark.copy(alpha = 0.4f))
                        }
                        IconButton(onClick = viewModel::saveNow, modifier = Modifier.testTag("save_button")) {
                            Icon(Icons.Outlined.Save, "Salvar agora", tint = BrassGold)
                        }
                        IconButton(
                            onClick = { settingsTab = 0; showSettingsDialog = true },
                            modifier = Modifier.testTag("studio_settings_button")
                        ) {
                            Icon(Icons.Outlined.Settings, "Configurações e Exportação", tint = TextSecondaryDark)
                        }
                    }
                    HorizontalDivider(color = StudioOutline, thickness = 1.dp)
                }
            }

            // Central Workspace: Adaptive 3-pane on tablets, maximized viewport on phones
            if (isWide) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    // Left Tools Sidebar
                    Box(modifier = Modifier.width(290.dp).fillMaxHeight()) {
                        ToolCatalogPanel(
                            favoriteTypes = favorites,
                            onAddItem = viewModel::addFromCatalog,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onTerrainPreset = viewModel::applyTerrainPreset
                        )
                    }
                    VerticalDivider(color = StudioOutline)
                    // Center Viewport
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Viewport3DCanvas(
                            project = curProject,
                            camera = camera,
                            selectedUids = selectedUids,
                            isolatedUid = isolatedUid,
                            activeFloorFilter = activeFloorFilter,
                            toolMode = toolMode,
                            onCameraChange = viewModel::setCamera,
                            onElementTap = { viewModel.onElementTap(it) },
                            onMoveSelected = viewModel::moveSelected,
                            onRotateSelected = viewModel::rotateSelected,
                            onResizeSelected = viewModel::resizeSelected,
                            onSculptTerrain = viewModel::sculptTerrain
                        )
                        ToolModeStrip(
                            activeMode = toolMode,
                            onSelect = viewModel::setToolMode,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
                        )
                    }
                    VerticalDivider(color = StudioOutline)
                    // Right Inspector Sidebar
                    Box(modifier = Modifier.width(300.dp).fillMaxHeight()) {
                        InspectorPanel(
                            element = selectedElement,
                            displayUnit = curProject.displayUnit,
                            allMaterials = allMaterials,
                            isIsolated = isolatedUid != null,
                            onUpdate = viewModel::updateElement,
                            onApplyMaterial = viewModel::applyMaterialToSelected,
                            onUpdateSubPartColor = viewModel::updateSubPart,
                            onSaveCustomMaterial = viewModel::saveCustomMaterial,
                            onDuplicate = viewModel::duplicateSelected,
                            onMirror = viewModel::mirrorSelected,
                            onArrayRepeat = { viewModel.arrayRepeatSelected(3, 2.0f) },
                            onToggleIsolate = viewModel::toggleIsolateSelected,
                            onDelete = viewModel::deleteSelected,
                            onApproveAi = viewModel::approveElement
                        )
                    }
                }
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Viewport3DCanvas(
                        project = curProject,
                        camera = camera,
                        selectedUids = selectedUids,
                        isolatedUid = isolatedUid,
                        activeFloorFilter = activeFloorFilter,
                        toolMode = toolMode,
                        onCameraChange = viewModel::setCamera,
                        onElementTap = { viewModel.onElementTap(it) },
                        onMoveSelected = viewModel::moveSelected,
                        onRotateSelected = viewModel::rotateSelected,
                        onResizeSelected = viewModel::resizeSelected,
                        onSculptTerrain = viewModel::sculptTerrain
                    )
                    ToolModeStrip(
                        activeMode = toolMode,
                        onSelect = viewModel::setToolMode,
                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                    )
                    androidx.compose.animation.AnimatedVisibility(
                        visible = toast != null,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Snackbar(containerColor = StudioSurfaceElevated, contentColor = BrassGold) {
                            Text(toast.orEmpty(), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Bottom Studio Action Bar
            NavigationBar(
                containerColor = StudioSurface,
                modifier = Modifier.navigationBarsPadding()
            ) {
                StudioNavItem("Construir", Icons.Outlined.AddBox, activeSheet == StudioPanel.CATALOG) {
                    activeSheet = if (activeSheet == StudioPanel.CATALOG) StudioPanel.NONE else StudioPanel.CATALOG
                }
                StudioNavItem("Inspetor", Icons.Outlined.Tune, activeSheet == StudioPanel.INSPECTOR) {
                    activeSheet = if (activeSheet == StudioPanel.INSPECTOR) StudioPanel.NONE else StudioPanel.INSPECTOR
                }
                StudioNavItem("Andares", Icons.Outlined.Layers, activeSheet == StudioPanel.ROOMS) {
                    activeSheet = if (activeSheet == StudioPanel.ROOMS) StudioPanel.NONE else StudioPanel.ROOMS
                }
                StudioNavItem("IA 3D", Icons.Outlined.AutoAwesome, activeSheet == StudioPanel.AI) {
                    activeSheet = if (activeSheet == StudioPanel.AI) StudioPanel.NONE else StudioPanel.AI
                }
                StudioNavItem("Foto→3D", Icons.Outlined.CameraAlt, activeSheet == StudioPanel.PHOTO) {
                    activeSheet = if (activeSheet == StudioPanel.PHOTO) StudioPanel.NONE else StudioPanel.PHOTO
                }
            }
        }
    }

    // Bottom Sheet for active panel on phone (and Rooms / AI / Photo on tablet)
    if (activeSheet != StudioPanel.NONE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = StudioPanel.NONE },
            sheetState = sheetState,
            containerColor = StudioSurface
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(490.dp)) {
                when (activeSheet) {
                    StudioPanel.CATALOG -> ToolCatalogPanel(
                        favoriteTypes = favorites,
                        onAddItem = {
                            viewModel.addFromCatalog(it)
                            activeSheet = StudioPanel.NONE
                        },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onTerrainPreset = viewModel::applyTerrainPreset
                    )
                    StudioPanel.INSPECTOR -> InspectorPanel(
                        element = selectedElement,
                        displayUnit = curProject.displayUnit,
                        allMaterials = allMaterials,
                        isIsolated = isolatedUid != null,
                        onUpdate = viewModel::updateElement,
                        onApplyMaterial = viewModel::applyMaterialToSelected,
                        onUpdateSubPartColor = viewModel::updateSubPart,
                        onSaveCustomMaterial = viewModel::saveCustomMaterial,
                        onDuplicate = viewModel::duplicateSelected,
                        onMirror = viewModel::mirrorSelected,
                        onArrayRepeat = { viewModel.arrayRepeatSelected(3, 2.0f) },
                        onToggleIsolate = viewModel::toggleIsolateSelected,
                        onDelete = {
                            viewModel.deleteSelected()
                            activeSheet = StudioPanel.NONE
                        },
                        onApproveAi = viewModel::approveElement
                    )
                    StudioPanel.ROOMS -> RoomsLayersPanel(
                        project = curProject,
                        activeFloorFilter = activeFloorFilter,
                        selectedUids = selectedUids,
                        onSelectElement = {
                            viewModel.selectSingle(it)
                            activeSheet = StudioPanel.NONE
                        },
                        onAddRoom = viewModel::addRoom,
                        onToggleRoomVisibility = viewModel::toggleRoomVisibility,
                        onDeleteRoom = viewModel::deleteRoom,
                        onAddFloor = viewModel::addFloor,
                        onDuplicateFloor = viewModel::duplicateFloor,
                        onSetFloorFilter = viewModel::setFloorFilter,
                        onToggleFloorVisibility = viewModel::toggleFloorVisibility,
                        onToggleLayerVisibility = viewModel::toggleLayerVisibility,
                        onToggleLayerLock = viewModel::toggleLayerLock
                    )
                    StudioPanel.AI -> AiAssistantPanel(
                        aiState = aiState,
                        selectedElement = selectedElement,
                        onSendCommand = viewModel::sendAiCommand,
                        onApplyOperations = { ops, lbl ->
                            viewModel.applyAiOperations(ops, lbl)
                            activeSheet = StudioPanel.NONE
                        },
                        onReset = viewModel::resetAiState
                    )
                    StudioPanel.PHOTO -> PhotoToBuildPanel(
                        aiState = aiState,
                        onRunReconstruction = viewModel::runPhotoReconstruction,
                        onApplyReconstruction = { els, replace, title ->
                            viewModel.applyReconstruction(els, replace, title)
                            activeSheet = StudioPanel.NONE
                        },
                        onReset = viewModel::resetAiState
                    )
                    StudioPanel.NONE -> Unit
                }
            }
        }
    }

    if (showSettingsDialog) {
        StudioSettingsDialog(
            project = curProject,
            camera = camera,
            versions = versions,
            issues = issues,
            initialTab = settingsTab,
            onDismiss = { showSettingsDialog = false },
            onApplyPreset = viewModel::applyCameraPreset,
            onSaveCamera = viewModel::saveCurrentCamera,
            onApplySavedCamera = viewModel::applySavedCamera,
            onCameraChange = viewModel::setCamera,
            onRenderMode = viewModel::setRenderMode,
            onThemeChange = viewModel::setViewportTheme,
            onSunHour = viewModel::setSunHour,
            onSunAzimuth = viewModel::setSunAzimuth,
            onUnitsChange = viewModel::setUnits,
            onSaveVersion = viewModel::saveVersionSnapshot,
            onRestoreVersion = viewModel::restoreVersion,
            onDeleteVersion = viewModel::deleteVersion,
            onSelectIssueElement = { viewModel.selectSingle(it) }
        )
    }
}

@Composable
private fun ToolModeStrip(
    activeMode: ViewportToolMode,
    onSelect: (ViewportToolMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        ViewportToolMode.SELECT to Icons.Outlined.TouchApp,
        ViewportToolMode.MOVE to Icons.Outlined.OpenWith,
        ViewportToolMode.ROTATE to Icons.Outlined.Rotate90DegreesCw,
        ViewportToolMode.RESIZE to Icons.Outlined.ZoomOutMap,
        ViewportToolMode.TERRAIN_SCULPT to Icons.Outlined.Terrain
    )
    Surface(
        color = ObsidianVoid.copy(alpha = 0.78f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
    ) {
        Column(modifier = Modifier.padding(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items.forEach { (mode, icon) ->
                val sel = activeMode == mode
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(if (sel) BrassGold.copy(alpha = 0.24f) else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable { onSelect(mode) }
                        .testTag("tool_mode_${mode.name}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = mode.labelPt,
                        tint = if (sel) BrassGold else Color(0xFFCBD5E1),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.StudioNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = label) },
        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = BrassGold,
            selectedTextColor = BrassGold,
            indicatorColor = BrassGold.copy(alpha = 0.16f),
            unselectedIconColor = TextSecondaryDark,
            unselectedTextColor = TextSecondaryDark
        )
    )
}
