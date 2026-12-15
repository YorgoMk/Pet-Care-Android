package com.usj.petcare.ui.view_model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usj.petcare.data.repository.CareLogRepository
import com.usj.petcare.data.repository.CareTaskRepository
import com.usj.petcare.data.repository.CompletionResult
import com.usj.petcare.data.repository.PetRepository
import com.usj.petcare.model.CareLog
import com.usj.petcare.model.CareTask
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DueTaskItem(val task: CareTask, val petName: String, val isOverdue: Boolean)

data class CareLogItem(val log: CareLog, val petName: String)

sealed interface TodayUiState {
    data object Loading : TodayUiState

    data class Content(
        val today: LocalDate,
        val due: List<DueTaskItem>,
        val doneToday: List<CareLogItem>,
        val hasAnyTasks: Boolean
    ) : TodayUiState
}

/** One-off message for the snackbar; cleared with [TodayViewModel.onMessageShown]. */
sealed interface TodayMessage {
    data class Completed(val logId: Long, val taskTitle: String) : TodayMessage
    data object AlreadyDone : TodayMessage
}

class TodayViewModel(
    petRepository: PetRepository,
    taskRepository: CareTaskRepository,
    private val logRepository: CareLogRepository,
    private val now: () -> LocalDateTime = { LocalDateTime.now() }
) : ViewModel() {

    val uiState: StateFlow<TodayUiState> =
        combine(
            petRepository.observePets(),
            taskRepository.observeAllTasks(),
            logRepository.observeLogs()
        ) { pets, tasks, logs ->
            val today = now().toLocalDate()
            val petNames = pets.associate { it.id to it.name }
            TodayUiState.Content(
                today = today,
                due = tasks
                    .filter { !it.nextDueDate.isAfter(today) }
                    .sortedWith(
                        compareBy<CareTask>({ it.nextDueDate }, { petNames[it.petId].orEmpty().lowercase() })
                            .thenBy { it.title.lowercase() }
                    )
                    .map { DueTaskItem(it, petNames[it.petId].orEmpty(), it.nextDueDate.isBefore(today)) },
                doneToday = logs
                    .filter { it.completedOn == today }
                    .map { CareLogItem(it, petNames[it.petId].orEmpty()) },
                hasAnyTasks = tasks.isNotEmpty()
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TodayUiState.Loading
        )

    private val _message = MutableStateFlow<TodayMessage?>(null)
    val message: StateFlow<TodayMessage?> = _message.asStateFlow()

    fun complete(taskId: Long) {
        viewModelScope.launch {
            val time = now()
            _message.value = when (val result = logRepository.completeTask(taskId, time.toLocalDate(), time)) {
                is CompletionResult.Done -> TodayMessage.Completed(result.logId, result.taskTitle)
                CompletionResult.AlreadyDone -> TodayMessage.AlreadyDone
                CompletionResult.NotDue, CompletionResult.NotFound -> null
            }
        }
    }

    fun undo(logId: Long) {
        viewModelScope.launch { logRepository.undoCompletion(logId) }
    }

    fun onMessageShown() {
        _message.value = null
    }
}
