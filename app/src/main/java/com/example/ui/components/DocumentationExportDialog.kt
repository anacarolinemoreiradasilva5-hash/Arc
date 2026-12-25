package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.engine.ProjectExporter
import com.example.model.ArchProject
import com.example.model.CameraPreset
import com.example.model.CameraState
import com.example.model.DisplayUnit
import com.example.model.ProjectVersion
import com.example.model.RenderMode
import com.example.model.SavedCamera
import com.example.model.UnitSystem
import com.example.model.ValidationIssue
import com.example.model.ViewportTheme
import com.example.ui.theme.BlueprintCyan
import com.example.ui.theme.BrassGold
import com.example.ui.theme.OnBrassGold
import com.example.ui.theme.SageEmerald
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TerracottaWarm
import com.example.ui.theme.TextSecondaryDark
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun StudioSettingsDialog(
    project: ArchProject,
    camera: CameraState,
    versions: List<ProjectVersion>,
    issues: List<ValidationIssue>,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onApplyPreset: (CameraPreset) -> Unit,
    onSaveCamera: (String) -> Unit,
    onApplySavedCamera: (SavedCamera) -> Unit,
    onCameraChange: (CameraState) -> Unit,
    onRenderMode: (RenderMode) -> Unit,
    onThemeChange: (ViewportTheme) -> Unit,
    onSunHour: (Float) -> Unit,
    onSunAzimuth: (Float) -> Unit,
    onUnitsChange: (UnitSystem, DisplayUnit, Int) -> Unit,
    onSaveVersion: (String) -> Unit,
    onRestoreVersion: (ProjectVersion) -> Unit,
    onDeleteVersion: (String) -> Unit,
    onSelectIssueElement: (String) -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(initialTab) }
    val tabs = listOf("Câmera/Sol", "Histórico", "Validar", "Exportar")
    var camName by remember { mutableStateOf("") }
    var verLabel by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        title = { Text("Estúdio & Configurações", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                TabRow(selectedTabIndex = tab, containerColor = StudioSurface, contentColor = BrassGold) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(label, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Spacer(Modifier.height(10.dp))

                when (tab) {
                    0 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Text("Vistas & Projeção", style = MaterialTheme.typography.labelLarge, color = BrassGold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(CameraPreset.entries) { preset ->
                                    FilterChip(selected = false, onClick = { onApplyPreset(preset) }, label = { Text(preset.labelPt) })
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(value = camName, onValueChange = { camName = it }, placeholder = { Text("Salvar vista atual...") }, singleLine = true, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onSaveCamera(camName); camName = "" }) {
                                    Icon(Icons.Outlined.BookmarkAdd, "Salvar câmera", tint = BrassGold)
                                }
                            }
                            if (project.savedCameras.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(project.savedCameras, key = { it.uid }) { sc ->
                                        OutlinedButton(onClick = { onApplySavedCamera(sc) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                            Text(sc.name, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Text("Modo de Renderização", style = MaterialTheme.typography.labelLarge, color = BrassGold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(RenderMode.entries) { mode ->
                                    FilterChip(selected = project.renderMode == mode, onClick = { onRenderMode(mode) }, label = { Text(mode.labelPt) })
                                }
                            }
                        }
                        item {
                            Text("Tema do Viewport", style = MaterialTheme.typography.labelLarge, color = BrassGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ViewportTheme.entries.forEach { t ->
                                    FilterChip(selected = project.viewportTheme == t, onClick = { onThemeChange(t) }, label = { Text(t.labelPt) })
                                }
                            }
                        }
                        item {
                            Text("Horário Solar: ${String.format(Locale.US, "%02d:00", project.sunHour.toInt())}", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                            Slider(value = project.sunHour, onValueChange = onSunHour, valueRange = 0f..24f, colors = SliderDefaults.colors(thumbColor = BrassGold, activeTrackColor = BrassGold))
                            Text("Azimute Solar: ${project.sunAzimuth.toInt()}°", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                            Slider(value = project.sunAzimuth, onValueChange = onSunAzimuth, valueRange = 0f..360f)
                            Text("Corte / Seção Vertical (Y): ${String.format(Locale.US, "%.1f m", camera.sectionCutY)}", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                            Slider(value = camera.sectionCutY, onValueChange = { onCameraChange(camera.copy(sectionCutY = it)) }, valueRange = 0.5f..20f)
                            Text("Vista Explodida: ${(camera.explodedFactor * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                            Slider(value = camera.explodedFactor, onValueChange = { onCameraChange(camera.copy(explodedFactor = it)) }, valueRange = 0f..1.5f)
                        }
                        item {
                            ToggleRow("Ocultar Tetos/Telhados", camera.hideCeilings) { onCameraChange(camera.copy(hideCeilings = it)) }
                            ToggleRow("Sombras em Tempo Real", camera.showShadows) { onCameraChange(camera.copy(showShadows = it)) }
                            ToggleRow("Grade & Snap Magnético", camera.snapEnabled) { onCameraChange(camera.copy(snapEnabled = it, showGrid = it)) }
                            ToggleRow("Medidas & Cotas Visíveis", camera.showDimensions) { onCameraChange(camera.copy(showDimensions = it)) }
                            ToggleRow("Rótulos dos Cômodos", camera.showRoomLabels) { onCameraChange(camera.copy(showRoomLabels = it)) }
                        }
                        item {
                            Text("Unidade de Medida", style = MaterialTheme.typography.labelLarge, color = BrassGold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(DisplayUnit.entries) { u ->
                                    val sys = if (u == DisplayUnit.FEET || u == DisplayUnit.INCHES) UnitSystem.IMPERIAL else UnitSystem.METRIC
                                    FilterChip(selected = project.displayUnit == u, onClick = { onUnitsChange(sys, u, project.decimalPrecision) }, label = { Text(u.labelPt) })
                                }
                            }
                        }
                    }

                    1 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(value = verLabel, onValueChange = { verLabel = it }, placeholder = { Text("Rótulo do snapshot...") }, singleLine = true, modifier = Modifier.weight(1f))
                                Button(
                                    onClick = { onSaveVersion(verLabel); verLabel = "" },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = OnBrassGold)
                                ) {
                                    Text("Salvar")
                                }
                            }
                        }
                        if (versions.isEmpty()) {
                            item {
                                Text("Nenhuma versão registrada ainda. Crie snapshots para recuperar estados anteriores do projeto.", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                            }
                        } else {
                            items(versions, key = { it.id }) { v ->
                                val d = v.createdAt?.toDate()?.let { SimpleDateFormat("dd/MM HH:mm", Locale.forLanguageTag("pt-BR")).format(it) } ?: "Agora"
                                Surface(
                                    color = StudioSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.History, null, tint = BlueprintCyan, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.size(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(v.label, style = MaterialTheme.typography.titleSmall)
                                            Text("${v.elementCount} obj · $d", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                                        }
                                        IconButton(onClick = { onRestoreVersion(v); onDismiss() }) {
                                            Icon(Icons.Outlined.Restore, "Restaurar versão", tint = SageEmerald)
                                        }
                                        IconButton(onClick = { onDeleteVersion(v.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, "Excluir versão", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(issues) { issue ->
                            val tint = when (issue.severity) {
                                "ERROR" -> MaterialTheme.colorScheme.error
                                "WARNING" -> TerracottaWarm
                                else -> SageEmerald
                            }
                            Surface(
                                color = tint.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .clickable(enabled = issue.elementUid != null) {
                                        issue.elementUid?.let { onSelectIssueElement(it); onDismiss() }
                                    }
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        when (issue.severity) {
                                            "ERROR" -> Icons.Outlined.ErrorOutline
                                            "WARNING" -> Icons.Outlined.WarningAmber
                                            else -> Icons.Outlined.CheckCircle
                                        },
                                        null,
                                        tint = tint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(issue.title, style = MaterialTheme.typography.titleSmall, color = tint)
                                        Text(issue.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }

                    3 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Exporte a geometria tridimensional real ou a documentação arquitetônica completa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryDark
                        )
                        ExportButton("Exportar Modelo 3D (.OBJ)", "Malha Wavefront com todos os elementos visíveis", Icons.Outlined.Download) {
                            ProjectExporter.shareTextFile(context, project, "obj", "text/plain", ProjectExporter.generateObj(project))
                        }
                        ExportButton("Exportar Cena PBR (.GLTF 2.0)", "Hierarquia JSON com transformações e materiais PBR", Icons.Outlined.Download) {
                            ProjectExporter.shareTextFile(context, project, "gltf", "application/json", ProjectExporter.generateGltfJson(project))
                        }
                        ExportButton("Relatório Arquitetônico (.MD)", "Cômodos, áreas, materiais e tabela de componentes", Icons.Outlined.Description) {
                            ProjectExporter.shareTextFile(context, project, "md", "text/markdown", ProjectExporter.generateReportMarkdown(project))
                        }
                        Text(
                            "Aviso: documentos conceituais e estimativas dimensionais geradas por IA exigem validação técnica profissional antes de execução em obra.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TerracottaWarm
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar", color = BrassGold) }
        }
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ExportButton(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = BrassGold, modifier = Modifier.size(24.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
            }
        }
    }
}
