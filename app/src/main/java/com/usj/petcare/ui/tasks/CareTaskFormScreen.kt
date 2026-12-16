package com.usj.petcare.ui.tasks

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.usj.petcare.data.reminders.ReminderNotifier
import com.usj.petcare.model.CareCategory
import com.usj.petcare.model.RepeatUnit
import com.usj.petcare.ui.theme.PetCareTheme
import com.usj.petcare.ui.view_model.AppViewModelProvider
import com.usj.petcare.ui.view_model.CareTaskFormErrors
import com.usj.petcare.ui.view_model.CareTaskFormUiState
import com.usj.petcare.ui.view_model.CareTaskFormViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

val TaskDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM yyyy")
val ReminderTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun CareTaskFormRoute(
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: CareTaskFormViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notifier = remember { ReminderNotifier(context) }
    var notificationsAllowed by remember { mutableStateOf(notifier.canNotify()) }

    // The user may change the permission in system settings and come back.
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = notifier.canNotify()
        onPauseOrDispose {}
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { notificationsAllowed = notifier.canNotify() }

    LaunchedEffect(uiState.isSaved, uiState.isDeleted) {
        if (uiState.isSaved || uiState.isDeleted) onDone()
    }

    CareTaskFormScreen(
        uiState = uiState,
        onBack = onBack,
        onTitleChange = viewModel::onTitleChange,
        onCategoryChange = viewModel::onCategoryChange,
        onIntervalChange = viewModel::onIntervalChange,
        onUnitChange = viewModel::onUnitChange,
        onStartDateChange = viewModel::onStartDateChange,
        onNotesChange = viewModel::onNotesChange,
        onSave = viewModel::save,
        onConfirmDelete = viewModel::delete,
        notificationsAllowed = notificationsAllowed,
        onReminderEnabledChange = { enabled ->
            viewModel.onReminderEnabledChange(enabled)
            if (enabled && !notifier.canNotify() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onReminderTimeChange = viewModel::onReminderTimeChange,
        onOpenNotificationSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CareTaskFormScreen(
    uiState: CareTaskFormUiState,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onCategoryChange: (CareCategory) -> Unit,
    onIntervalChange: (String) -> Unit,
    onUnitChange: (RepeatUnit) -> Unit,
    onStartDateChange: (LocalDate) -> Unit,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = remember { LocalDate.now() },
    notificationsAllowed: Boolean = true,
    onReminderEnabledChange: (Boolean) -> Unit = {},
    onReminderTimeChange: (LocalTime) -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {}
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.isEditing) "Edit care task" else "New care task") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (uiState.isEditing) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete task")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = uiState.title,
                onValueChange = onTitleChange,
                label = { Text("Task *") },
                placeholder = { Text("e.g. Flea treatment") },
                singleLine = true,
                isError = uiState.errors.title != null,
                supportingText = uiState.errors.title?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Category", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CareCategory.entries.forEach { category ->
                    FilterChip(
                        selected = uiState.category == category,
                        onClick = { onCategoryChange(category) },
                        label = { Text("${category.emoji} ${category.label}") }
                    )
                }
            }

            Text("Repeats every", style = MaterialTheme.typography.titleSmall)
            Row(verticalAlignment = Alignment.Top) {
                OutlinedTextField(
                    value = uiState.intervalText,
                    onValueChange = onIntervalChange,
                    singleLine = true,
                    isError = uiState.errors.interval != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(80.dp)
                )
                FlowRow(
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepeatUnit.entries.forEach { unit ->
                        val count = uiState.intervalText.toIntOrNull() ?: 1
                        FilterChip(
                            selected = uiState.unit == unit,
                            onClick = { onUnitChange(unit) },
                            label = { Text(if (count == 1) unit.singular else unit.plural) }
                        )
                    }
                }
            }
            uiState.errors.interval?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            OutlinedTextField(
                value = uiState.startDate.format(TaskDateFormatter),
                onValueChange = {},
                readOnly = true,
                label = { Text("Starts on") },
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "Pick start date")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.notes,
                onValueChange = onNotesChange,
                label = { Text("Notes (optional)") },
                placeholder = { Text("Dose, brand, anything to remember") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            ReminderSection(
                enabled = uiState.reminderEnabled,
                time = uiState.reminderTime,
                notificationsAllowed = notificationsAllowed,
                paused = uiState.remindersPaused,
                onEnabledChange = onReminderEnabledChange,
                onPickTime = { showTimePicker = true },
                onOpenNotificationSettings = onOpenNotificationSettings
            )

            val nextDue = uiState.previewNextDue(today)
            val rule = uiState.repeatRule
            if (nextDue != null && rule != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Next due: ${nextDue.format(TaskDateFormatter)}", style = MaterialTheme.typography.titleSmall)
                        Text("Then ${rule.label().replaceFirstChar { it.lowercase() }}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) {
                Text(if (uiState.isEditing) "Save changes" else "Save task")
            }
        }
    }

    if (showDatePicker) {
        StartDatePickerDialog(
            initialDate = uiState.startDate,
            onDismiss = { showDatePicker = false },
            onDateSelected = {
                onStartDateChange(it)
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        ReminderTimePickerDialog(
            initialTime = uiState.reminderTime,
            onDismiss = { showTimePicker = false },
            onTimeSelected = {
                onReminderTimeChange(it)
                showTimePicker = false
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete this task?") },
            text = { Text("\"${uiState.title}\" will be removed from this pet.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onConfirmDelete()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ReminderSection(
    enabled: Boolean,
    time: LocalTime,
    notificationsAllowed: Boolean,
    paused: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onPickTime: () -> Unit,
    onOpenNotificationSettings: () -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                Text(
                    "Remind me",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f).padding(start = 12.dp)
                )
                Switch(checked = enabled, onCheckedChange = onEnabledChange)
            }
            if (enabled) {
                OutlinedTextField(
                    value = time.format(ReminderTimeFormatter),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Reminder time") },
                    trailingIcon = {
                        IconButton(onClick = onPickTime) {
                            Icon(Icons.Filled.Schedule, contentDescription = "Pick reminder time")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Around ${time.format(ReminderTimeFormatter)} on each due day, then once a day while " +
                        "it is overdue. Android may deliver it a few minutes late to save battery.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (paused) {
                    Text(
                        "Reminders are paused for all tasks in Settings. This one is saved and starts " +
                            "again when you turn them back on.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (!notificationsAllowed) {
                    Text(
                        "Notifications are turned off for Pet Care. The reminder is saved, but it " +
                            "won't appear until you allow notifications.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = onOpenNotificationSettings) { Text("Open notification settings") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReminderTimePickerDialog(
    initialTime: LocalTime,
    onDismiss: () -> Unit,
    onTimeSelected: (LocalTime) -> Unit
) {
    val state = rememberTimePickerState(initialTime.hour, initialTime.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reminder time") },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onTimeSelected(LocalTime.of(state.hour, state.minute)) }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onDateSelected: (LocalDate) -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    onDateSelected(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                } ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        DatePicker(state = state)
    }
}

@Preview(showBackground = true)
@Composable
private fun CareTaskFormPreview() {
    PetCareTheme {
        CareTaskFormScreen(
            uiState = CareTaskFormUiState(
                title = "Flea treatment",
                category = CareCategory.MEDICATION,
                intervalText = "1",
                unit = RepeatUnit.MONTH,
                startDate = LocalDate.of(2026, 12, 1),
                reminderEnabled = true,
                errors = CareTaskFormErrors()
            ),
            onBack = {}, onTitleChange = {}, onCategoryChange = {}, onIntervalChange = {},
            onUnitChange = {}, onStartDateChange = {}, onNotesChange = {}, onSave = {}, onConfirmDelete = {},
            today = LocalDate.of(2026, 12, 6)
        )
    }
}
