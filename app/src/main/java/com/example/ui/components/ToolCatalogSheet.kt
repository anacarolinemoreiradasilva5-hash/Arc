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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.Engine3D
import com.example.model.CatalogItem
import com.example.model.CatalogLibrary
import com.example.model.ElementCategory
import com.example.ui.theme.BlueprintCyan
import com.example.ui.theme.BrassGold
import com.example.ui.theme.OnBrassGold
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextSecondaryDark
import java.util.Locale

@Composable
fun ToolCatalogPanel(
    favoriteTypes: Set<String>,
    onAddItem: (CatalogItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onTerrainPreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ElementCategory?>(null) }
    var onlyFavorites by remember { mutableStateOf(false) }

    val filtered = remember(search, selectedCategory, onlyFavorites, favoriteTypes) {
        CatalogLibrary.items.filter { item ->
            val matchCat = selectedCategory == null || item.type.category == selectedCategory
            val matchFav = !onlyFavorites || item.type.name in favoriteTypes
            val matchQuery = search.isBlank() ||
                item.type.labelPt.contains(search, ignoreCase = true) ||
                item.description.contains(search, ignoreCase = true) ||
                item.type.category.labelPt.contains(search, ignoreCase = true)
            matchCat && matchFav && matchQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Buscar parede, porta, sofá, árvore...", style = MaterialTheme.typography.bodySmall) },
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = TextSecondaryDark, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().testTag("catalog_search_input")
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = onlyFavorites,
                    onClick = { onlyFavorites = !onlyFavorites },
                    label = { Text("Favoritos") },
                    leadingIcon = { Icon(if (onlyFavorites) Icons.Filled.Star else Icons.Outlined.StarBorder, null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = OnBrassGold, selectedLeadingIconColor = OnBrassGold)
                )
            }
            item {
                FilterChip(
                    selected = selectedCategory == null && !onlyFavorites,
                    onClick = { selectedCategory = null; onlyFavorites = false },
                    label = { Text("Todos") }
                )
            }
            items(ElementCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat; onlyFavorites = false },
                    label = { Text(cat.labelPt) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BlueprintCyan.copy(alpha = 0.25f), selectedLabelColor = BlueprintCyan)
                )
            }
        }

        // Terrain quick sculpting controls when viewing Terrain or All
        if (selectedCategory == ElementCategory.TERRAIN) {
            Surface(
                color = StudioSurfaceElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Landscape, null, tint = BrassGold, modifier = Modifier.size(18.dp))
                        Text("Esculpir Relevo do Terreno", style = MaterialTheme.typography.titleSmall)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val presets = listOf("FLAT" to "Plano", "HILL" to "Colina", "VALLEY" to "Vale", "SLOPE" to "Declive", "PLATEAU" to "Platô")
                        items(presets) { (key, label) ->
                            OutlinedButton(
                                onClick = { onTerrainPreset(key) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(filtered, key = { it.type.name }) { item ->
                val isFav = item.type.name in favoriteTypes
                val swatch = Engine3D.parseColor(item.defaultColor)
                Surface(
                    color = StudioSurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                        .clickable { onAddItem(item) }
                        .testTag("catalog_item_${item.type.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(swatch)
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.type.labelPt, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${item.type.category.labelPt} · ${String.format(Locale.US, "%.1f×%.1f×%.1fm", item.defaultWidth, item.defaultHeight, item.defaultDepth)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassGold
                            )
                            Text(item.description, style = MaterialTheme.typography.bodySmall, color = TextSecondaryDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onToggleFavorite(item.type.name) }) {
                            Icon(
                                if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Favoritar item",
                                tint = if (isFav) BrassGold else TextSecondaryDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onAddItem(item) }) {
                            Icon(Icons.Filled.Add, contentDescription = "Adicionar ao 3D", tint = BlueprintCyan, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}
