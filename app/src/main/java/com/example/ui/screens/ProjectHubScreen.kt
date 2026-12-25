package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ArchProject
import com.example.model.StarterTemplates
import com.example.model.UiState
import com.example.ui.theme.BlueprintCyan
import com.example.ui.theme.BrassGold
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnBrassGold
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextSecondaryDark
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ProjectHubScreen(
    projectsState: UiState<List<ArchProject>>,
    userDisplayName: String,
    onOpenProject: (ArchProject) -> Unit,
    onCreateProject: (templateKey: String, name: String) -> Unit,
    onDuplicateProject: (ArchProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedTemplateKey by remember { mutableStateOf("modern_villa") }
    var newProjectName by remember { mutableStateOf("Residência Horizonte") }
    var searchQuery by remember { mutableStateOf("") }

    Scaffold(
        containerColor = ObsidianVoid,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = BrassGold,
                contentColor = OnBrassGold,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("new_project_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Criar novo projeto")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            // Compact Studio Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = BrassGold.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(40.dp).border(1.dp, BrassGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Architecture, null, tint = BrassGold, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column {
                        Text("ArqStudio", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                        Text(userDisplayName.ifBlank { "Estúdio Arquitetônico" }, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                    }
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Sair da conta", tint = TextSecondaryDark)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Featured Hero Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, StudioOutline, RoundedCornerShape(16.dp))
                            .clickable { showCreateDialog = true }
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.arqstudio_hero_1798223668937),
                            contentDescription = "Banner arquitetônico",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(ObsidianVoid.copy(alpha = 0.90f), ObsidianVoid.copy(alpha = 0.35f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("ESTÚDIO 3D + IA", style = MaterialTheme.typography.labelSmall, color = BrassGold)
                            Text("Criar novo projeto", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            Text("Casas, prédios, interiores ou\nFoto → 3D editável", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD1D5DB))
                        }
                    }
                }

                // Quick Starter Templates
                item {
                    Text("Modelos iniciais", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(StarterTemplates.list) { tpl ->
                            Surface(
                                color = StudioSurface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .width(178.dp)
                                    .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedTemplateKey = tpl.key
                                        newProjectName = tpl.title
                                        showCreateDialog = true
                                    }
                                    .testTag("template_card_${tpl.key}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.ViewInAr, null, tint = BlueprintCyan, modifier = Modifier.size(16.dp))
                                        Text(tpl.areaLabel, style = MaterialTheme.typography.labelSmall, color = BlueprintCyan)
                                    }
                                    Text(tpl.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                // Search bar
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar projetos...", color = TextSecondaryDark) },
                        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = TextSecondaryDark) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Saved projects section
                item {
                    Text("Meus projetos", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                }

                when (projectsState) {
                    is UiState.Loading -> {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = BrassGold)
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(projectsState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(16.dp))
                            }
                        }
                    }
                    is UiState.Success -> {
                        val filtered = projectsState.data.filter {
                            searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)
                        }
                        if (filtered.isEmpty()) {
                            item {
                                Surface(
                                    color = StudioSurface,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, StudioOutline, RoundedCornerShape(14.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Outlined.FolderOpen, null, tint = BrassGold, modifier = Modifier.size(38.dp))
                                        Text("Nenhum projeto ainda", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                                        Text("Escolha um modelo inicial acima ou toque em + para começar a construir em 3D.", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                                    }
                                }
                            }
                        } else {
                            items(filtered, key = { it.id }) { proj ->
                                ProjectCard(
                                    project = proj,
                                    onOpen = { onOpenProject(proj) },
                                    onDuplicate = { onDuplicateProject(proj) },
                                    onDelete = { onDeleteProject(proj.id) }
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = StudioSurfaceElevated,
            title = { Text("Novo Projeto 3D", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newProjectName,
                        onValueChange = { newProjectName = it },
                        label = { Text("Nome do projeto") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_project_name_input")
                    )
                    Text("Base estrutural", style = MaterialTheme.typography.labelLarge, color = BrassGold)
                    StarterTemplates.list.forEach { tpl ->
                        val selected = selectedTemplateKey == tpl.key
                        Surface(
                            color = if (selected) BrassGold.copy(alpha = 0.16f) else StudioSurface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (selected) BrassGold else StudioOutline, RoundedCornerShape(10.dp))
                                .clickable { selectedTemplateKey = tpl.key }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tpl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
                                }
                                Text(tpl.floorsLabel, style = MaterialTheme.typography.labelSmall, color = if (selected) BrassGold else BlueprintCyan)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateDialog = false
                        onCreateProject(selectedTemplateKey, newProjectName)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = OnBrassGold),
                    modifier = Modifier.testTag("confirm_create_project_button")
                ) {
                    Text("Criar e Abrir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ProjectCard(
    project: ArchProject,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = remember(project.updatedAt, project.createdAt) {
        val ts = project.updatedAt ?: project.createdAt
        if (ts != null) SimpleDateFormat("dd/MM/yy HH:mm", Locale.forLanguageTag("pt-BR")).format(ts.toDate()) else "Agora"
    }

    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioOutline, RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
            .testTag("project_card_${project.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = BlueprintCyan.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Layers, null, tint = BlueprintCyan, modifier = Modifier.size(24.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(project.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${project.elements.size} objetos · ${project.floors.size} pav. · ${project.totalAreaM2.toInt()} m²",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassGold
                )
                Text("Atualizado: $dateStr", style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark)
            }
            Row {
                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicar projeto", tint = TextSecondaryDark, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir projeto", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
