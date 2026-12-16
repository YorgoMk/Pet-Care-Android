package com.usj.petcare.ui.view_model

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.usj.petcare.data.repository.CareTaskRepository
import com.usj.petcare.data.repository.RescheduleBasis
import com.usj.petcare.data.settings.ReminderSettingsStore
import com.usj.petcare.model.CareCategory
import com.usj.petcare.model.CareSchedule
import com.usj.petcare.model.CareTask
import com.usj.petcare.model.RepeatRule
import com.usj.petcare.model.RepeatUnit
import com.usj.petcare.ui.navigation.PetCareDestinations
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CareTaskFormUiState(
    val title: String = "",
    val category: CareCategory = CareCategory.FOOD,
    val intervalText: String = "1",
    val unit: RepeatUnit = RepeatUnit.DAY,
    val startDate: LocalDate = LocalDate.ofEpochDay(0),
    val notes: String = "",
    val reminderEnabled: Boolean = false,
    val reminderTime: LocalTime = DEFAULT_REMINDER_TIME,
    /** Reminders are switched off for every task in Settings. */
    val remindersPaused: Boolean = false,
    val errors: CareTaskFormErrors = CareTaskFormErrors(),
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val isDeleted: Boolean = false,
    /** The task as it is saved, when editing. */
    val savedTask: CareTask? = null,
    /** Where the due date restarts if the schedule is changed (from the care log). */
    val rescheduleBasis: RescheduleBasis? = null
) {
    val repeatRule: RepeatRule?
        get() = CareTaskValidator.parseInterval(intervalText)
            ?.takeIf { it in 1..CareTaskValidator.MAX_INTERVAL }
            ?.let { RepeatRule(it, unit) }

    /** The due date saving would give, worked out the same way as [CareTaskRepository.saveTask]. */
    fun previewNextDue(today: LocalDate): LocalDate? {
        val rule = repeatRule ?: return null
        val saved = savedTask
        if (saved != null && saved.repeat == rule && saved.startDate == startDate) return saved.nextDueDate
        return rescheduleBasis?.dueDate(startDate, rule) ?: CareSchedule.firstOnOrAfter(startDate, rule, today)
    }

    companion object {
        val DEFAULT_REMINDER_TIME: LocalTime = LocalTime.of(9, 0)
    }
}

class CareTaskFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: CareTaskRepository,
    private val reminderSettings: ReminderSettingsStore? = null,
    private val today: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {
    private val petId: Long = checkNotNull(savedStateHandle[PetCareDestinations.PET_ID_ARG])
    private val taskId: Long? = savedStateHandle[PetCareDestinations.TASK_ID_ARG]

    private val _uiState = MutableStateFlow(
        CareTaskFormUiState(startDate = today(), isEditing = taskId != null, isLoading = taskId != null)
    )
    val uiState: StateFlow<CareTaskFormUiState> = _uiState.asStateFlow()

    init {
        if (taskId != null) loadTask(taskId)
        loadReminderSettings(isNewTask = taskId == null)
    }

    /** A new task's reminder starts at the default time chosen in Settings. */
    private fun loadReminderSettings(isNewTask: Boolean) {
        val store = reminderSettings ?: return
        viewModelScope.launch {
            val settings = store.current()
            _uiState.update {
                it.copy(
                    remindersPaused = !settings.enabled,
                    reminderTime = if (isNewTask && !it.reminderEnabled) settings.defaultTime else it.reminderTime
                )
            }
        }
    }

    private fun loadTask(id: Long) {
        viewModelScope.launch {
            val task = repository.getTask(id)
            val basis = task?.let { repository.rescheduleBasis(it, today()) }
            _uiState.update { state ->
                if (task == null) state.copy(isLoading = false)
                else state.copy(
                    title = task.title,
                    category = task.category,
                    intervalText = task.repeat.interval.toString(),
                    unit = task.repeat.unit,
                    startDate = task.startDate,
                    notes = task.notes,
                    reminderEnabled = task.reminderTime != null,
                    reminderTime = task.reminderTime ?: CareTaskFormUiState.DEFAULT_REMINDER_TIME,
                    savedTask = task,
                    rescheduleBasis = basis,
                    isLoading = false
                )
            }
        }
    }

    fun onTitleChange(value: String) =
        _uiState.update { it.copy(title = value, errors = it.errors.copy(title = null)) }

    fun onCategoryChange(value: CareCategory) = _uiState.update { it.copy(category = value) }

    fun onIntervalChange(value: String) =
        _uiState.update { it.copy(intervalText = value.filter(Char::isDigit).take(2), errors = it.errors.copy(interval = null)) }

    fun onUnitChange(value: RepeatUnit) = _uiState.update { it.copy(unit = value) }

    fun onStartDateChange(value: LocalDate) = _uiState.update { it.copy(startDate = value) }

    fun onNotesChange(value: String) = _uiState.update { it.copy(notes = value) }

    fun onReminderEnabledChange(value: Boolean) = _uiState.update { it.copy(reminderEnabled = value) }

    fun onReminderTimeChange(value: LocalTime) =
        _uiState.update { it.copy(reminderTime = value.withSecond(0).withNano(0)) }

    fun save() {
        val state = _uiState.value
        val errors = CareTaskValidator.validate(state.title, state.intervalText)
        val rule = state.repeatRule
        if (errors.hasErrors || rule == null) {
            _uiState.update { it.copy(errors = errors) }
            return
        }
        val task = CareTask(
            id = taskId ?: 0,
            petId = petId,
            title = state.title.trim(),
            category = state.category,
            repeat = rule,
            startDate = state.startDate,
            nextDueDate = state.startDate,
            notes = state.notes.trim(),
            reminderTime = if (state.reminderEnabled) state.reminderTime else null
        )
        viewModelScope.launch {
            repository.saveTask(task, today())
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    fun delete() {
        val id = taskId ?: return
        viewModelScope.launch {
            repository.deleteTask(id)
            _uiState.update { it.copy(isDeleted = true) }
        }
    }
}
