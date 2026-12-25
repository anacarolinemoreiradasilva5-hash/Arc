package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.engine.Engine3D
import com.example.engine.GeometryValidator
import com.example.model.ArchProject
import com.example.ui.theme.BlueprintCyan
import com.example.ui.theme.BrassGold
import com.example.ui.theme.OnBrassGold
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextSecondaryDark
import java.util.Locale

@Composable
fun RoomsLayersPanel(
    project: ArchProject,
    activeFloorFilter: Int?,
    selectedUids: Set<String>,
    onSelectElement: (String) -> Unit,
    onAddRoom: (String, String, Float, Float, Float) -> Unit,
    onToggleRoomVisibility: (String) -> Unit,
    onDeleteRoom: (String) -> Unit,
    onAddFloor: (String, Boolean) -> Unit,
    onDuplicateFloor: (Int) -> Unit,
    onSetFloorFilter: (Int?) -> Unit,
    onToggleFloorVisibility: (Int) -> Unit,
    onToggleLayerVisibility: (String) -> Unit,
    onToggleLayerLock: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Cômodos", "Pavimentos", "Camadas")

    var newRoomName by remember { mutableStateOf("") }
    var newRoomW by remember { mutableStateOf("4.5") }
    var newRoomD by remember { mutableStateOf("4.0") }
    var newFloorName by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize().background(StudioSurface)) {
        TabRow(selectedTabIndex = tab, containerColor = StudioSurfaceElevated, contentColor = BrassGold) {
            tabs.forEachIndexed { idx, label ->
                Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(label, style = MaterialTheme.typography.labelLarge) })
            }
        }

        when (tab) {
            0 -> LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Novo Cômodo", style = MaterialTheme.typography.labelLarge, color = BrassGold)
                            OutlinedTextField(
                                value = newRoomName,
                                onValueChange = { newRoomName = it },
                                placeholder = { Text("Ex.: Suíte Hóspedes, Escritório...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(value = newRoomW, onValueChange = { newRoomW = it }, label = { Text("L (m)") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = newRoomD, onValueChange = { newRoomD = it }, label = { Text("P (m)") }, singleLine = true, modifier = Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        onAddRoom(newRoomName, "Personalizado", newRoomW.toFloatOrNull() ?: 4f, newRoomD.toFloatOrNull() ?: 4f, 2.9f)
                                        newRoomName = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = OnBrassGold)
                                ) {
                                    Icon(Icons.Filled.Add, "Adicionar")
                                }
                            }
                        }
                    }
                }
                items(project.rooms, key = { it.uid }) { room ->
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(room.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${GeometryValidator.formatArea(room.areaM2, project.displayUnit, 1)} · Vol ${String.format(Locale.US, "%.1f m³", room.volumeM3)} · Perím. ${String.format(Locale.US, "%.1f m", room.perimeterM)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassGold
                                )
                                Text("Pav ${room.floorLevel} · ${room.floorMaterial} / ${room.wallMaterial}", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                            }
                            IconButton(onClick = { onToggleRoomVisibility(room.uid) }) {
                                Icon(if (room.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, "Visibilidade")
                            }
                            IconButton(onClick = { onDeleteRoom(room.uid) }) {
                                Icon(Icons.Outlined.DeleteOutline, "Excluir cômodo", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            1 -> LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onSetFloorFilter(null) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (activeFloorFilter == null) "✓ Todos os Pav." else "Mostrar Todos")
                        }
                        OutlinedButton(
                            onClick = { onAddFloor("Subsolo", true) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+ Subsolo")
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newFloorName,
                            onValueChange = { newFloorName = it },
                            placeholder = { Text("Nome do novo pavimento...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onAddFloor(newFloorName, false); newFloorName = "" },
                            colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = OnBrassGold)
                        ) { Text("+ Andar") }
                    }
                }
                items(project.floors.sortedByDescending { it.levelIndex }, key = { it.levelIndex }) { fl ->
                    val count = project.elements.count { it.floorLevel == fl.levelIndex }
                    val isIsolated = activeFloorFilter == fl.levelIndex
                    Surface(
                        color = if (isIsolated) BlueprintCyan.copy(alpha = 0.14f) else StudioSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (isIsolated) BlueprintCyan else StudioOutline, RoundedCornerShape(10.dp))
                            .clickable { onSetFloorFilter(if (isIsolated) null else fl.levelIndex) }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${fl.name} (Nível ${fl.levelIndex})", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    String.format(Locale.US, "Cota %.2fm · Altura %.2fm · %d objetos", fl.elevationM, fl.heightM, count),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassGold
                                )
                            }
                            IconButton(onClick = { onDuplicateFloor(fl.levelIndex) }) {
                                Icon(Icons.Outlined.ContentCopy, "Duplicar pavimento", tint = BlueprintCyan)
                            }
                            IconButton(onClick = { onToggleFloorVisibility(fl.levelIndex) }) {
                                Icon(if (fl.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, "Ocultar pavimento")
                            }
                        }
                    }
                }
            }

            2 -> LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(project.layers, key = { it.uid }) { layer ->
                    val els = project.elements.filter { it.layerId == layer.uid }
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Engine3D.parseColor(layer.colorHex))
                            )
                            Spacer(Modifier.size(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(layer.name, style = MaterialTheme.typography.titleSmall)
                                Text("${els.size} objetos", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                            }
                            IconButton(onClick = { onToggleLayerLock(layer.uid) }) {
                                Icon(if (layer.locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen, "Travar camada", tint = if (layer.locked) BrassGold else TextSecondaryDark)
                            }
                            IconButton(onClick = { onToggleLayerVisibility(layer.uid) }) {
                                Icon(if (layer.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, "Visibilidade camada")
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("Árvore de Objetos (${project.elements.size})", style = MaterialTheme.typography.labelLarge, color = BlueprintCyan)
                }
                items(project.elements, key = { it.uid }) { el ->
                    val sel = el.uid in selectedUids
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) BrassGold.copy(alpha = 0.16f) else StudioSurfaceElevated)
                            .clickable { onSelectElement(el.uid) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(el.name, style = MaterialTheme.typography.bodyMedium, color = if (sel) BrassGold else MaterialTheme.colorScheme.onSurface)
                        Text("P${el.floorLevel} · ${el.type.category.labelPt}", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                    }
                }
            }
        }
    }
}
