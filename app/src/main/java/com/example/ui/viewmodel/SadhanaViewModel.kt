package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.JapmalaRepository
import com.example.data.local.ChantSessionEntity
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class DailyChartPoint(
    val dateKey: String,
    val dayLabel: String,
    val malas: Int,
    val isToday: Boolean,
)

@Immutable
data class SessionDayGroup(
    val dateKey: String,
    val headerLabel: String,
    val totalMalas: Int,
    val sessions: List<ChantSessionEntity>,
)

@Immutable
data class SadhanaUiState(
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalMalas: Int = 0,
    val totalChants: Int = 0,
    val todayMalas: Int = 0,
    val dailySankalpaMalas: Int = 4,
    val sevenDayChart: List<DailyChartPoint> = emptyList(),
    val groupedSessions: List<SessionDayGroup> = emptyList(),
    val hasSessions: Boolean = false,
)

class SadhanaViewModel(
    private val repository: JapmalaRepository,
) : ViewModel() {

    val uiState: StateFlow<SadhanaUiState> = combine(
        repository.allSessions,
        repository.preferences.map { it.dailySankalpaMalas }.distinctUntilChanged(),
    ) { sessions, goalMalas ->
        val today = DateUtils.todayKey()
        val activeDates = sessions.map { it.dateKey }.toSet()
        val (currentStreak, longestStreak) = DateUtils.calculateStreaks(activeDates)

        val totalMalas = sessions.sumOf { it.malasCompleted }
        val totalChants = sessions.sumOf { it.beadsCompleted }
        val malasByDate = sessions.groupBy { it.dateKey }
            .mapValues { entry -> entry.value.sumOf { it.malasCompleted } }
        val todayMalas = malasByDate[today] ?: 0

        val chartPoints = (6 downTo 0).map { daysAgo ->
            val key = DateUtils.dateKeyDaysAgo(daysAgo)
            DailyChartPoint(
                dateKey = key,
                dayLabel = DateUtils.shortDayLabel(key),
                malas = malasByDate[key] ?: 0,
                isToday = daysAgo == 0,
            )
        }

        val grouped = sessions
            .groupBy { it.dateKey }
            .entries
            .sortedByDescending { it.key }
            .map { (dateKey, items) ->
                SessionDayGroup(
                    dateKey = dateKey,
                    headerLabel = DateUtils.friendlyDateHeader(dateKey),
                    totalMalas = items.sumOf { it.malasCompleted },
                    sessions = items.sortedByDescending { it.completedAtMillis },
                )
            }

        SadhanaUiState(
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            totalMalas = totalMalas,
            totalChants = totalChants,
            todayMalas = todayMalas,
            dailySankalpaMalas = goalMalas,
            sevenDayChart = chartPoints,
            groupedSessions = grouped,
            hasSessions = sessions.isNotEmpty(),
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SadhanaUiState(),
        )

    fun updateDailySankalpa(malas: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setDailySankalpa(malas)
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSession(sessionId)
        }
    }
}
