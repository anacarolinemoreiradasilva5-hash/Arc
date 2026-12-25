package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.AiSourceStatus
import com.example.model.ArchElement
import com.example.model.UploadedPhotoRef
import com.example.ui.AiTaskState
import com.example.ui.theme.BlueprintCyan
import com.example.ui.theme.BrassGold
import com.example.ui.theme.OnBrassGold
import com.example.ui.theme.SageEmerald
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TerracottaWarm
import com.example.ui.theme.TextSecondaryDark
import java.util.UUID

@Composable
fun PhotoToBuildPanel(
    aiState: AiTaskState,
    onRunReconstruction: (List<Bitmap>, List<String>, String, String) -> Unit,
    onApplyReconstruction: (List<ArchElement>, Boolean, String) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val photos = remember { mutableStateListOf<UploadedPhotoRef>() }
    val tagCycle = remember { listOf("Fachada Frontal", "Lateral", "Posterior", "Interior", "Aérea", "Planta Baixa") }
    var calibrationNote by remember { mutableStateOf("Porta principal = 2,10m de altura") }
    var instructions by remember { mutableStateOf("") }
    val approvedSet = remember { mutableStateListOf<String>() }
    var initializedForTitle by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(4)
    ) { uris: List<Uri> ->
        uris.forEach { uri ->
            if (photos.size < 4) {
                photos.add(
                    UploadedPhotoRef(
                        id = UUID.randomUUID().toString().take(6),
                        uriString = uri.toString(),
                        tag = tagCycle[photos.size % tagCycle.size]
                    )
                )
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(StudioSurface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.CameraAlt, null, tint = BlueprintCyan, modifier = Modifier.size(22.dp))
                Column {
                    Text("AI Photo-to-Build (Foto → 3D)", style = MaterialTheme.typography.titleMedium)
                    Text("Envie 1 a 4 fotos para reconstruir paredes, portas, janelas, telhados e mobiliário editáveis.", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                }
            }
        }

        // Photo Picker Strip
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.testTag("pick_photos_button")
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Selecionar Fotos (${photos.size}/4)")
                }
                if (photos.isNotEmpty()) {
                    OutlinedButton(onClick = { photos.clear() }) { Text("Limpar") }
                }
            }

            if (photos.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(photos, key = { _, p -> p.id }) { idx, ref ->
                        Surface(
                            color = StudioSurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.width(126.dp).border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                        ) {
                            Column {
                                Box(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                                    AsyncImage(
                                        model = Uri.parse(ref.uriString),
                                        contentDescription = ref.tag,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                    )
                                    IconButton(
                                        onClick = { photos.removeAt(idx) },
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    ) {
                                        Icon(Icons.Outlined.Close, "Remover foto", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    text = ref.tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassGold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val next = tagCycle[(tagCycle.indexOf(ref.tag) + 1) % tagCycle.size]
                                            photos[idx] = ref.copy(tag = next)
                                        }
                                        .padding(6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Calibration & Instructions
        item {
            OutlinedTextField(
                value = calibrationNote,
                onValueChange = { calibrationNote = it },
                label = { Text("Calibração por medida conhecida (opcional)") },
                placeholder = { Text("Ex.: Porta = 2,10m ou pé-direito = 3,00m") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Instruções ou foco (opcional)") },
                placeholder = { Text("Ex.: Focar na fachada frontal e telhado de 4 águas...") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val bitmaps = photos.mapNotNull { ref ->
                        try {
                            context.contentResolver.openInputStream(Uri.parse(ref.uriString))?.use {
                                BitmapFactory.decodeStream(it)
                            }
                        } catch (_: Exception) { null }
                    }
                    if (bitmaps.isNotEmpty()) {
                        onRunReconstruction(bitmaps, photos.map { it.tag }, calibrationNote, instructions)
                    }
                },
                enabled = photos.isNotEmpty() && aiState !is AiTaskState.Working,
                colors = ButtonDefaults.buttonColors(containerColor = BlueprintCyan, contentColor = OnBrassGold),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_photo_to_build_button")
            ) {
                Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Reconstruir Modelo 3D Editável")
            }
        }

        when (aiState) {
            is AiTaskState.Working -> item {
                Surface(color = StudioSurfaceElevated, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = BlueprintCyan, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text(aiState.status, style = MaterialTheme.typography.bodyMedium, color = BlueprintCyan)
                    }
                }
            }

            is AiTaskState.Error -> item {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(aiState.message, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = onReset) { Text("OK") }
                    }
                }
            }

            is AiTaskState.ReconstructionReady -> {
                val res = aiState.result
                if (initializedForTitle != res.title) {
                    initializedForTitle = res.title
                    approvedSet.clear()
                    approvedSet.addAll(res.elements.map { it.uid })
                }

                item {
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, SageEmerald.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("REVISÃO DA RECONSTRUÇÃO 3D", style = MaterialTheme.typography.labelSmall, color = SageEmerald)
                            Text(res.title, style = MaterialTheme.typography.titleMedium)
                            Text(res.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                            Text("Escala: ${res.scaleBasis} · ${res.estimatedFloors} pav.", style = MaterialTheme.typography.labelSmall, color = BrassGold)

                            if (res.warnings.isNotEmpty()) {
                                res.warnings.forEach { w ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.WarningAmber, null, tint = TerracottaWarm, modifier = Modifier.size(15.dp))
                                        Text(w, style = MaterialTheme.typography.bodySmall, color = TerracottaWarm)
                                    }
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Text("Componentes identificados (${approvedSet.size}/${res.elements.size} aprovados):", style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
                            res.elements.forEach { el ->
                                val approved = el.uid in approvedSet
                                val badgeColor = if (el.aiSource == AiSourceStatus.OBSERVED) SageEmerald else TerracottaWarm
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (approved) badgeColor.copy(alpha = 0.12f) else StudioSurface)
                                        .clickable {
                                            if (approved) approvedSet.remove(el.uid) else approvedSet.add(el.uid)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, null, tint = if (approved) badgeColor else TextSecondaryDark, modifier = Modifier.size(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(el.name, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "${el.aiSource.labelPt} ${(el.aiConfidence * 100).toInt()}% · ${String.format("%.1f×%.1f×%.1fm", el.width, el.height, el.depth)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val chosen = res.elements.filter { it.uid in approvedSet }
                                            .map { it.copy(approved = true) }
                                        onApplyReconstruction(chosen, true, res.title)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = OnBrassGold),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Substituir Cena") }
                                OutlinedButton(
                                    onClick = {
                                        val chosen = res.elements.filter { it.uid in approvedSet }
                                            .map { it.copy(approved = true) }
                                        onApplyReconstruction(chosen, false, res.title)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Mesclar") }
                            }
                        }
                    }
                }
            }

            else -> Unit
        }
    }
}
