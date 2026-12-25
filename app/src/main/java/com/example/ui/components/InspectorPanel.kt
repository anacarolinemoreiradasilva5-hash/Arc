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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.Engine3D
import com.example.model.AiSourceStatus
import com.example.model.ArchElement
import com.example.model.CatalogLibrary
import com.example.model.DisplayUnit
import com.example.model.MaterialPreset
import com.example.ui.theme.BlueprintCyan
import com.example.ui.theme.BrassGold
import com.example.ui.theme.OnBrassGold
import com.example.ui.theme.SageEmerald
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TerracottaWarm
import com.example.ui.theme.TextSecondaryDark
import java.util.Locale

@Composable
fun InspectorPanel(
    element: ArchElement?,
    displayUnit: DisplayUnit,
    allMaterials: List<MaterialPreset>,
    isIsolated: Boolean,
    onUpdate: (ArchElement) -> Unit,
    onApplyMaterial: (MaterialPreset) -> Unit,
    onUpdateSubPartColor: (String, Int, String) -> Unit,
    onSaveCustomMaterial: (MaterialPreset) -> Unit,
    onDuplicate: () -> Unit,
    onMirror: () -> Unit,
    onArrayRepeat: () -> Unit,
    onToggleIsolate: () -> Unit,
    onDelete: () -> Unit,
    onApproveAi: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (element == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(StudioSurface)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Nenhum elemento selecionado", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Toque em qualquer parede, porta, janela, telhado ou móvel no viewport 3D para editar dimensões exatas, materiais PBR, subcomponentes e geometria.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryDark
                )
            }
        }
        return
    }

    val colorSwatches = remember {
        listOf("#EAE6DE", "#B8B4AC", "#6B7280", "#2E3238", "#9C6F44", "#3D2B1F", "#A4533C", "#D4A853", "#38BDF8", "#0EA5E9", "#2D6A4F", "#E07A5F")
    }

    var newMatName by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(StudioSurface)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Header & Name + Quick actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(element.type.category.labelPt.uppercase(Locale.ROOT), style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
                        Text(element.name, style = MaterialTheme.typography.titleMedium)
                    }
                    Row {
                        IconButton(onClick = { onUpdate(element.copy(visible = !element.visible)) }) {
                            Icon(if (element.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, "Ocultar/Mostrar", tint = TextSecondaryDark)
                        }
                        IconButton(onClick = { onUpdate(element.copy(locked = !element.locked)) }) {
                            Icon(if (element.locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen, "Bloquear/Desbloquear", tint = if (element.locked) BrassGold else TextSecondaryDark)
                        }
                    }
                }

                // AI Provenance Banner if created/inferred by AI
                if (element.aiSource != AiSourceStatus.MANUAL) {
                    val badgeColor = if (element.aiSource == AiSourceStatus.INFERRED && !element.approved) TerracottaWarm else SageEmerald
                    Surface(
                        color = badgeColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.AutoAwesome, null, tint = badgeColor, modifier = Modifier.size(16.dp))
                                Text(
                                    "${element.aiSource.labelPt} · Confiança ${(element.aiConfidence * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor
                                )
                            }
                            if (element.aiNotes.isNotBlank()) {
                                Text(element.aiNotes, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE2E8F0))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onApproveAi(element.uid, !element.approved) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text(if (element.approved) "Aprovado" else "Aprovar")
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = element.name,
                    onValueChange = { onUpdate(element.copy(name = it)) },
                    label = { Text("Nome do componente") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick Transform Operations
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { ActionMiniButton(Icons.Outlined.ContentCopy, "Duplicar", onDuplicate) }
                    item { ActionMiniButton(Icons.Outlined.Flip, "Espelhar", onMirror) }
                    item { ActionMiniButton(Icons.Outlined.GridView, "Repetir 3x", onArrayRepeat) }
                    item { ActionMiniButton(Icons.Outlined.CenterFocusStrong, if (isIsolated) "Sair Isol." else "Isolar", onToggleIsolate) }
                    item { ActionMiniButton(Icons.Outlined.DeleteOutline, "Excluir", onDelete, tint = MaterialTheme.colorScheme.error) }
                }
            }
        }

        // Exact Dimensions
        item {
            HorizontalDivider(color = StudioOutline)
            Spacer(Modifier.height(8.dp))
            Text("Dimensões Exatas (${displayUnit.symbol})", style = MaterialTheme.typography.labelLarge, color = BrassGold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                DimensionField("Largura (X)", element.width, displayUnit, Modifier.weight(1f)) { onUpdate(element.copy(width = it.coerceIn(0.05f, 40f))) }
                DimensionField("Altura (Y)", element.height, displayUnit, Modifier.weight(1f)) { onUpdate(element.copy(height = it.coerceIn(0.05f, 30f))) }
                DimensionField("Prof. (Z)", element.depth, displayUnit, Modifier.weight(1f)) { onUpdate(element.copy(depth = it.coerceIn(0.05f, 40f))) }
            }
        }

        // Position & Rotation
        item {
            Text("Posição & Rotação", style = MaterialTheme.typography.labelLarge, color = BrassGold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                DimensionField("Pos X", element.x, DisplayUnit.METERS, Modifier.weight(1f)) { onUpdate(element.copy(x = it)) }
                DimensionField("Pos Y", element.y, DisplayUnit.METERS, Modifier.weight(1f)) { onUpdate(element.copy(y = it)) }
                DimensionField("Pos Z", element.z, DisplayUnit.METERS, Modifier.weight(1f)) { onUpdate(element.copy(z = it)) }
            }
            Spacer(Modifier.height(6.dp))
            LabeledSlider("Rotação Y", element.rotationY, 0f..360f, "${element.rotationY.toInt()}°") {
                onUpdate(element.copy(rotationY = it))
            }
            if (element.type.name.contains("CURVED") || element.type.name.contains("STAIR")) {
                LabeledSlider(
                    label = if (element.type.name.contains("CURVED")) "Segmentos da Curva" else "Degraus",
                    value = if (element.type.name.contains("CURVED")) element.curveSegments.toFloat() else element.stepCount.toFloat(),
                    range = 4f..22f,
                    formatted = "${if (element.type.name.contains("CURVED")) element.curveSegments else element.stepCount}"
                ) {
                    if (element.type.name.contains("CURVED")) onUpdate(element.copy(curveSegments = it.toInt()))
                    else onUpdate(element.copy(stepCount = it.toInt()))
                }
            }
        }

        // Editable Subcomponents (doors, windows, etc.)
        if (element.subParts.isNotEmpty()) {
            item {
                HorizontalDivider(color = StudioOutline)
                Spacer(Modifier.height(8.dp))
                Text("Subcomponentes Editáveis", style = MaterialTheme.typography.labelLarge, color = BlueprintCyan)
                Spacer(Modifier.height(6.dp))
                element.subParts.forEachIndexed { idx, part ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(part.name, style = MaterialTheme.typography.titleSmall)
                            Text(part.materialName, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("#3D2B1F", "#7C5233", "#D4A853", "#2E3238", "#93C5FD", "#EAE6DE").forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Engine3D.parseColor(hex))
                                        .border(if (part.colorHex.equals(hex, true)) 2.dp else 1.dp, if (part.colorHex.equals(hex, true)) BrassGold else StudioOutline, CircleShape)
                                        .clickable { onUpdateSubPartColor(element.uid, idx, hex) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // PBR Material & Finish Editor
        item {
            HorizontalDivider(color = StudioOutline)
            Spacer(Modifier.height(8.dp))
            Text("Materiais PBR & Acabamento", style = MaterialTheme.typography.labelLarge, color = BrassGold)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(allMaterials, key = { it.id }) { mat ->
                    val selected = element.materialId == mat.id
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .border(if (selected) 1.5.dp else 1.dp, if (selected) BrassGold else StudioOutline, RoundedCornerShape(8.dp))
                            .clickable { onApplyMaterial(mat) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Engine3D.parseColor(mat.colorHex))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            )
                            Text(mat.name, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Cor rápida", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
            Spacer(Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(colorSwatches) { hex ->
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Engine3D.parseColor(hex))
                            .border(if (element.colorHex.equals(hex, true)) 2.dp else 1.dp, if (element.colorHex.equals(hex, true)) BrassGold else StudioOutline, CircleShape)
                            .clickable { onUpdate(element.copy(colorHex = hex)) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            LabeledSlider("Rugosidade", element.roughness, 0f..1f, "${(element.roughness * 100).toInt()}%") {
                onUpdate(element.copy(roughness = it))
            }
            LabeledSlider("Metálico", element.metallic, 0f..1f, "${(element.metallic * 100).toInt()}%") {
                onUpdate(element.copy(metallic = it))
            }
            LabeledSlider("Opacidade / Vidro", element.opacity, 0.2f..1f, "${(element.opacity * 100).toInt()}%") {
                onUpdate(element.copy(opacity = it))
            }
            LabeledSlider("Emissão (Luz)", element.emissive, 0f..1f, "${(element.emissive * 100).toInt()}%") {
                onUpdate(element.copy(emissive = it))
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newMatName,
                    onValueChange = { newMatName = it },
                    placeholder = { Text("Salvar como novo material...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newMatName.isNotBlank()) {
                            onSaveCustomMaterial(
                                MaterialPreset(
                                    id = "custom_${System.currentTimeMillis()}",
                                    name = newMatName.trim(),
                                    category = "Personalizado",
                                    colorHex = element.colorHex,
                                    roughness = element.roughness,
                                    metallic = element.metallic,
                                    opacity = element.opacity,
                                    favorite = true,
                                    custom = true
                                )
                            )
                            newMatName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = OnBrassGold),
                    modifier = Modifier.testTag("save_custom_material_button")
                ) {
                    Text("Salvar")
                }
            }
        }
    }
}

@Composable
private fun ActionMiniButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = Color(0xFFE2E8F0)
) {
    Surface(
        color = StudioSurfaceElevated,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .border(1.dp, StudioOutline, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
        }
    }
}

@Composable
private fun DimensionField(
    label: String,
    valueMeters: Float,
    unit: DisplayUnit,
    modifier: Modifier = Modifier,
    onCommitMeters: (Float) -> Unit
) {
    val displayed = valueMeters * unit.factorFromMeters
    var text by remember(valueMeters, unit) { mutableStateOf(String.format(Locale.US, "%.2f", displayed)) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            text = raw
            raw.replace(',', '.').toFloatOrNull()?.let { num ->
                onCommitMeters((num / unit.factorFromMeters).toFloat())
            }
        },
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    formatted: String,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
            Text(formatted, style = MaterialTheme.typography.labelSmall, color = BrassGold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = BrassGold, activeTrackColor = BrassGold)
        )
    }
}
