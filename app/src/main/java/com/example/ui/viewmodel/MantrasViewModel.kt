package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.JapmalaRepository
import com.example.data.local.MantraEntity
import com.example.data.model.MantraCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class MantrasUiState(
    val mantras: List<MantraEntity> = emptyList(),
    val activeMantraId: Long = 1L,
    val selectedCategory: MantraCategory = MantraCategory.ALL,
    val searchQuery: String = "",
    val totalCount: Int = 0,
)

class MantrasViewModel(
    private val repository: JapmalaRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow(MantraCategory.ALL)

    val uiState: StateFlow<MantrasUiState> = combine(
        repository.allMantras,
        repository.preferences.map { it.activeMantraId }.distinctUntilChanged(),
        _searchQuery,
        _selectedCategory,
    ) { all, activeMantraId, query, category ->
        val q = query.trim().lowercase()
        val filtered = all.filter { mantra ->
            val matchesCategory = when (category) {
                MantraCategory.ALL -> true
                MantraCategory.CUSTOM -> mantra.isCustom
                else -> mantra.deity.equals(category.label, ignoreCase = true)
            }
            val matchesQuery = q.isEmpty() ||
                mantra.title.lowercase().contains(q) ||
                mantra.deity.lowercase().contains(q) ||
                mantra.transliteration.lowercase().contains(q) ||
                mantra.meaning.lowercase().contains(q) ||
                mantra.devanagari.contains(query.trim())
            matchesCategory && matchesQuery
        }

        MantrasUiState(
            mantras = filtered,
            activeMantraId = activeMantraId,
            selectedCategory = category,
            searchQuery = query,
            totalCount = all.size,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = MantrasUiState(),
        )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(category: MantraCategory) {
        _selectedCategory.value = category
    }

    fun selectActiveMantra(mantraId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.selectActiveMantra(mantraId, resetBeads = false)
        }
    }

    fun toggleFavorite(mantra: MantraEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleFavorite(mantra)
        }
    }

    fun saveCustomMantra(
        existing: MantraEntity?,
        title: String,
        devanagari: String,
        transliteration: String,
        meaning: String,
        deity: String,
        recommendedCount: Int,
        onDone: () -> Unit,
    ) {
        if (title.isBlank() || transliteration.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            if (existing == null) {
                repository.addCustomMantra(
                    title = title,
                    devanagari = devanagari,
                    transliteration = transliteration,
                    meaning = meaning,
                    deity = deity,
                    recommendedCount = recommendedCount,
                )
            } else {
                repository.updateCustomMantra(
                    existing.copy(
                        title = title.trim(),
                        devanagari = devanagari.trim(),
                        transliteration = transliteration.trim(),
                        meaning = meaning.trim(),
                        deity = deity.trim().ifEmpty { "Custom" },
                        recommendedCount = recommendedCount.coerceIn(9, 1008),
                    )
                )
            }
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                onDone()
            }
        }
    }

    fun deleteCustomMantra(mantraId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCustomMantra(mantraId)
        }
    }
}
