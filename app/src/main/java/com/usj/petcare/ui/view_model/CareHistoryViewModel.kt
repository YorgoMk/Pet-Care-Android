package com.usj.petcare.ui.view_model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usj.petcare.data.repository.CareLogRepository
import com.usj.petcare.data.repository.PetRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HistoryDay(val date: LocalDate, val entries: List<CareLogItem>)

sealed interface CareHistoryUiState {
    data object Loading : CareHistoryUiState
    data object Empty : CareHistoryUiState
    data class Content(val days: List<HistoryDay>) : CareHistoryUiState
}

class CareHistoryViewModel(
    petRepository: PetRepository,
    logRepository: CareLogRepository
) : ViewModel() {

    /** Completed care, newest day first; within a day, newest first. */
    val uiState: StateFlow<CareHistoryUiState> =
        combine(petRepository.observePets(), logRepository.observeLogs()) { pets, logs ->
            if (logs.isEmpty()) return@combine CareHistoryUiState.Empty
            val petNames = pets.associate { it.id to it.name }
            CareHistoryUiState.Content(
                logs.sortedByDescending { it.completedAt }
                    .groupBy { it.completedOn }
                    .map { (date, dayLogs) ->
                        HistoryDay(date, dayLogs.map { CareLogItem(it, petNames[it.petId].orEmpty()) })
                    }
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CareHistoryUiState.Loading
        )
}
