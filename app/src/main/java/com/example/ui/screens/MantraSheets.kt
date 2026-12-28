package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.MantraEntity
import com.example.data.model.MantraCategory
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.DevanagariFontFamily
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.SacredKumkum
import com.example.ui.theme.TempleSaffron
import com.example.ui.theme.WarmApricot
import com.example.ui.theme.WarmUmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MantraDetailSheet(
    mantra: MantraEntity,
    isActive: Boolean,
    onDismiss: () -> Unit,
    onChantClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = WarmApricot,
            ) {
                Text(
                    text = if (mantra.isCustom) stringResource(R.string.mantras_custom_badge) else mantra.deity,
                    style = MaterialTheme.typography.labelMedium,
                    color = TempleSaffron,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (mantra.devanagari.isNotBlank()) {
                Text(
                    text = mantra.devanagari,
                    fontFamily = DevanagariFontFamily,
                    fontSize = 26.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.Medium,
                    color = TempleSaffron,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            Text(
                text = mantra.title,
                style = MaterialTheme.typography.headlineMedium,
                color = EspressoInk,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = mantra.transliteration,
                style = MaterialTheme.typography.bodyLarge,
                color = WarmUmber,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            if (mantra.meaning.isNotBlank()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.mantra_meaning_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = AntiqueBrass,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = mantra.meaning,
                        style = MaterialTheme.typography.bodyLarge,
                        color = EspressoInk,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.mantra_recommended_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmUmber,
                )
                Text(
                    text = "${mantra.recommendedCount} beads",
                    style = MaterialTheme.typography.titleSmall,
                    color = EspressoInk,
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onChantClick,
                colors = ButtonDefaults.buttonColors(containerColor = TempleSaffron),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("detail_chant_button"),
            ) {
                Text(
                    text = if (isActive) "Continue Chanting" else stringResource(R.string.mantras_chant_this),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            if (mantra.isCustom) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onEditClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_custom_mantra_button"),
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.mantras_edit))
                    }
                    TextButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("delete_custom_mantra_button"),
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, tint = SacredKumkum)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.mantras_delete), color = SacredKumkum)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MantraEditorSheet(
    existing: MantraEntity?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        devanagari: String,
        transliteration: String,
        meaning: String,
        deity: String,
        recommendedCount: Int,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var devanagari by remember(existing) { mutableStateOf(existing?.devanagari ?: "") }
    var transliteration by remember(existing) { mutableStateOf(existing?.transliteration ?: "") }
    var meaning by remember(existing) { mutableStateOf(existing?.meaning ?: "") }
    var deity by remember(existing) { mutableStateOf(existing?.deity ?: "Peace") }
    var countText by remember(existing) { mutableStateOf((existing?.recommendedCount ?: 108).toString()) }
    var validationError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (existing == null) {
                    stringResource(R.string.mantra_editor_new_title)
                } else {
                    stringResource(R.string.mantra_editor_edit_title)
                },
                style = MaterialTheme.typography.headlineMedium,
                color = EspressoInk,
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = false
                },
                label = { Text(stringResource(R.string.mantra_field_title)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mantra_title_input"),
            )

            OutlinedTextField(
                value = transliteration,
                onValueChange = {
                    transliteration = it
                    validationError = false
                },
                label = { Text(stringResource(R.string.mantra_field_transliteration)) },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mantra_transliteration_input"),
            )

            OutlinedTextField(
                value = devanagari,
                onValueChange = { devanagari = it },
                label = { Text(stringResource(R.string.mantra_field_devanagari)) },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mantra_devanagari_input"),
            )

            OutlinedTextField(
                value = meaning,
                onValueChange = { meaning = it },
                label = { Text(stringResource(R.string.mantra_field_meaning)) },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mantra_meaning_input"),
            )

            Column {
                Text(
                    text = stringResource(R.string.mantra_field_deity),
                    style = MaterialTheme.typography.labelLarge,
                    color = WarmUmber,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MantraCategory.selectableForEditor.forEach { cat ->
                        FilterChip(
                            selected = deity.equals(cat.label, ignoreCase = true),
                            onClick = { deity = cat.label },
                            label = { Text(cat.label) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = countText,
                onValueChange = { input ->
                    countText = input.filter { it.isDigit() }.take(4)
                },
                label = { Text(stringResource(R.string.mantra_field_count)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (validationError) {
                Text(
                    text = stringResource(R.string.mantra_error_required),
                    style = MaterialTheme.typography.bodySmall,
                    color = SacredKumkum,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.chant_cancel))
                }
                Button(
                    onClick = {
                        if (title.isBlank() || transliteration.isBlank()) {
                            validationError = true
                        } else {
                            val count = countText.toIntOrNull()?.coerceIn(9, 1008) ?: 108
                            onSave(title, devanagari, transliteration, meaning, deity, count)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TempleSaffron),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_custom_mantra_button"),
                ) {
                    Text(stringResource(R.string.chant_save))
                }
            }
        }
    }
}
