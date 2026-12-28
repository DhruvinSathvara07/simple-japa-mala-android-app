package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.MantraEntity
import com.example.data.model.MantraCategory
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.BrassLight
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.SacredKumkum
import com.example.ui.theme.TempleSaffron
import com.example.ui.theme.WarmApricot
import com.example.ui.theme.WarmUmber
import com.example.ui.viewmodel.MantrasUiState

@Composable
fun MantrasScreen(
    state: MantrasUiState,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (MantraCategory) -> Unit,
    onToggleFavorite: (MantraEntity) -> Unit,
    onSelectForChanting: (Long) -> Unit,
    onSaveCustomMantra: (
        existing: MantraEntity?,
        title: String,
        devanagari: String,
        transliteration: String,
        meaning: String,
        deity: String,
        recommendedCount: Int,
        onDone: () -> Unit,
    ) -> Unit,
    onDeleteCustomMantra: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var detailMantra by remember { mutableStateOf<MantraEntity?>(null) }
    var editorTarget by remember { mutableStateOf<Pair<Boolean, MantraEntity?>>(false to null) }
    var deleteCandidate by remember { mutableStateOf<MantraEntity?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
        ) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp, bottom = 10.dp),
            ) {
                Text(
                    text = stringResource(R.string.mantras_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = EspressoInk,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.mantras_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmUmber,
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Search bar
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            stringResource(R.string.mantras_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = WarmUmber,
                        )
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("mantras_clear_search"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = WarmUmber,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = TempleSaffron,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mantras_search_input"),
                )
            }

            // Category Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(MantraCategory.entries) { category ->
                    val selected = state.selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { onCategorySelected(category) },
                        label = {
                            Text(
                                text = category.label,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = WarmApricot,
                            selectedLabelColor = TempleSaffron,
                        ),
                        modifier = Modifier.testTag("filter_chip_${category.label.lowercase()}"),
                    )
                }
            }

            // Mantra Cards List
            if (state.mantras.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "ॐ", fontSize = 44.sp, color = AntiqueBrass.copy(alpha = 0.6f))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (state.selectedCategory == MantraCategory.CUSTOM) {
                                stringResource(R.string.mantras_empty_custom)
                            } else {
                                stringResource(R.string.mantras_empty_search)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = WarmUmber,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = state.mantras,
                        key = { it.id },
                        contentType = { "mantra_card" },
                    ) { mantra ->
                        MantraLibraryCard(
                            mantra = mantra,
                            isActive = mantra.id == state.activeMantraId,
                            onCardClick = { detailMantra = mantra },
                            onFavoriteClick = { onToggleFavorite(mantra) },
                            onChantClick = { onSelectForChanting(mantra.id) },
                        )
                    }
                }
            }
        }

        // FAB to add personal custom mantra
        FloatingActionButton(
            onClick = { editorTarget = true to null },
            containerColor = TempleSaffron,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_mantra_fab"),
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.mantras_add),
            )
        }
    }

    // Detail Sheet
    detailMantra?.let { mantra ->
        MantraDetailSheet(
            mantra = mantra,
            isActive = mantra.id == state.activeMantraId,
            onDismiss = { detailMantra = null },
            onChantClick = {
                detailMantra = null
                onSelectForChanting(mantra.id)
            },
            onEditClick = {
                detailMantra = null
                editorTarget = true to mantra
            },
            onDeleteClick = {
                detailMantra = null
                deleteCandidate = mantra
            },
        )
    }

    // Add / Edit Custom Mantra Sheet
    if (editorTarget.first) {
        MantraEditorSheet(
            existing = editorTarget.second,
            onDismiss = { editorTarget = false to null },
            onSave = { title, devanagari, transliteration, meaning, deity, count ->
                onSaveCustomMantra(
                    editorTarget.second,
                    title,
                    devanagari,
                    transliteration,
                    meaning,
                    deity,
                    count,
                ) {
                    editorTarget = false to null
                }
            },
        )
    }

    // Delete Confirmation Dialog
    deleteCandidate?.let { candidate ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(stringResource(R.string.mantras_delete_title)) },
            text = { Text(stringResource(R.string.mantras_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteCandidate = null
                        onDeleteCustomMantra(candidate.id)
                    },
                    modifier = Modifier.testTag("confirm_delete_mantra"),
                ) {
                    Text(stringResource(R.string.mantras_delete), color = SacredKumkum)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(stringResource(R.string.chant_cancel))
                }
            },
        )
    }
}

@Composable
private fun MantraLibraryCard(
    mantra: MantraEntity,
    isActive: Boolean,
    onCardClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onChantClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) TempleSaffron else MaterialTheme.colorScheme.outlineVariant,
        ),
        tonalElevation = if (isActive) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onCardClick)
            .testTag("mantra_card_${mantra.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (mantra.isCustom) BrassLight else WarmApricot,
                    ) {
                        Text(
                            text = if (mantra.isCustom) stringResource(R.string.mantras_custom_badge) else mantra.deity,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (mantra.isCustom) EspressoInk else TempleSaffron,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    if (isActive) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = TempleSaffron,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.mantras_active_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = TempleSaffron,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier.testTag("favorite_mantra_${mantra.id}"),
                ) {
                    Icon(
                        imageVector = if (mantra.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (mantra.isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (mantra.isFavorite) SacredKumkum else WarmUmber,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (mantra.devanagari.isNotBlank()) {
                Text(
                    text = mantra.devanagari.replace("\n", " "),
                    fontFamily = DevanagariFontFamily,
                    fontSize = 20.sp,
                    lineHeight = 28.sp,
                    color = TempleSaffron,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            Text(
                text = mantra.title,
                style = MaterialTheme.typography.titleMedium,
                color = EspressoInk,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = mantra.transliteration,
                style = MaterialTheme.typography.bodySmall,
                color = WarmUmber,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (mantra.meaning.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = mantra.meaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = EspressoInk.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${mantra.recommendedCount} beads",
                    style = MaterialTheme.typography.labelMedium,
                    color = AntiqueBrass,
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isActive) MaterialTheme.colorScheme.surfaceVariant else TempleSaffron,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onChantClick)
                        .testTag("chant_this_mantra_${mantra.id}"),
                ) {
                    Text(
                        text = if (isActive) "Continue Chanting" else stringResource(R.string.mantras_chant_this),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isActive) EspressoInk else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}
