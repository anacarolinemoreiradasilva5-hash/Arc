package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AiOperation
import com.example.model.ArchElement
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

@Composable
fun AiAssistantPanel(
    aiState: AiTaskState,
    selectedElement: ArchElement?,
    onSendCommand: (String, Boolean) -> Unit,
    onApplyOperations: (List<AiOperation>, String) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    var command by remember { mutableStateOf("") }
    var generateAlternative by remember { mutableStateOf(true) }

    val quickPrompts = remember(selectedElement) {
        if (selectedElement != null) {
            listOf(
                "Aumente a largura em 30%",
                "Troque o material para madeira freijó",
                "Gire 90 graus e duplique ao lado",
                "Deixe mais alto e adicione iluminação"
            )
        } else {
            listOf(
                "Adicione uma escada helicoidal no centro",
                "Crie um jardim com piscina e 3 árvores",
                "Acrescente um telhado de 4 águas",
                "Crie uma biblioteca com pé-direito duplo",
                "Adicione uma varanda frontal com guarda-corpo de vidro"
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(StudioSurface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.AutoAwesome, null, tint = BrassGold, modifier = Modifier.size(22.dp))
                Column {
                    Text("Assistente Arquitetônico IA", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (selectedElement != null) "Contexto ativo: ${selectedElement.name}"
                        else "Descreva o que criar — elementos existentes são preservados",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selectedElement != null) BlueprintCyan else TextSecondaryDark
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(quickPrompts) { prompt ->
                    FilterChip(
                        selected = false,
                        onClick = { command = prompt },
                        label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = command,
                onValueChange = { command = it },
                placeholder = { Text("Ex.: Crie uma fachada moderna com brises e piscina...") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("ai_command_input")
            )
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Switch(checked = generateAlternative, onCheckedChange = { generateAlternative = it })
                    Text("Gerar alternativa A/B", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                }
                Button(
                    onClick = {
                        if (command.isNotBlank()) onSendCommand(command.trim(), generateAlternative)
                    },
                    enabled = command.isNotBlank() && aiState !is AiTaskState.Working,
                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = OnBrassGold),
                    modifier = Modifier.testTag("ai_send_command_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Executar")
                }
            }
        }

        when (aiState) {
            is AiTaskState.Working -> {
                item {
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, BlueprintCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(color = BlueprintCyan, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Text(aiState.status, style = MaterialTheme.typography.bodyMedium, color = BlueprintCyan)
                        }
                    }
                }
            }

            is AiTaskState.Error -> {
                item {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(aiState.message, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = onReset) { Text("Dispensar") }
                        }
                    }
                }
            }

            is AiTaskState.ProposalReady -> {
                val prop = aiState.proposal
                item {
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, BrassGold.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("PRÉ-VISUALIZAÇÃO DA PROPOSTA (OPÇÃO A)", style = MaterialTheme.typography.labelSmall, color = BrassGold)
                            Text(prop.summary, style = MaterialTheme.typography.titleSmall)
                            if (prop.rationale.isNotBlank()) {
                                Text(prop.rationale, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                            }
                            Text("${prop.operations.size} operação(ões) sobre o modelo 3D:", style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
                            prop.operations.take(10).forEach { op ->
                                val tagColor = when (op.action) {
                                    "DELETE" -> TerracottaWarm
                                    "UPDATE" -> BlueprintCyan
                                    else -> SageEmerald
                                }
                                Text(
                                    "• [${op.action}] ${op.name} (${op.type}) — ${String.format("%.1f×%.1f×%.1fm", op.width, op.height, op.depth)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tagColor
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onApplyOperations(prop.operations, prop.summary) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SageEmerald, contentColor = OnBrassGold),
                                    modifier = Modifier.weight(1f).testTag("apply_ai_proposal_a")
                                ) {
                                    Icon(Icons.Outlined.Check, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Aplicar Opção A")
                                }
                                OutlinedButton(onClick = onReset) {
                                    Icon(Icons.Outlined.Close, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Descartar")
                                }
                            }
                        }
                    }
                }

                if (prop.alternativeOperations.isNotEmpty()) {
                    item {
                        Surface(
                            color = StudioSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, BlueprintCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("ALTERNATIVA B — ${prop.alternativeTitle.ifBlank { "Variação Criativa" }}", style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
                                prop.alternativeOperations.take(8).forEach { op ->
                                    Text("• [${op.action}] ${op.name} (${op.type})", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                                }
                                Button(
                                    onClick = { onApplyOperations(prop.alternativeOperations, prop.alternativeTitle.ifBlank { "Alternativa B" }) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BlueprintCyan, contentColor = OnBrassGold),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Aplicar Alternativa B")
                                }
                            }
                        }
                    }
                }
            }

            else -> Unit
        }
    }
}
