package com.usj.petcare.ui.today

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.usj.petcare.model.CareCategory
import com.usj.petcare.model.CareLog
import com.usj.petcare.model.CareSchedule
import com.usj.petcare.model.CareTask
import com.usj.petcare.model.RepeatRule
import com.usj.petcare.model.RepeatUnit
import com.usj.petcare.ui.theme.PetCareTheme
import com.usj.petcare.ui.view_model.AppViewModelProvider
import com.usj.petcare.ui.view_model.CareLogItem
import com.usj.petcare.ui.view_model.DueTaskItem
import com.usj.petcare.ui.view_model.TodayMessage
import com.usj.petcare.ui.view_model.TodayUiState
import com.usj.petcare.ui.view_model.TodayViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val TodayHeaderFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM")

@Composable
fun TodayRoute(
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: TodayViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        when (val current = message) {
            is TodayMessage.Completed -> {
                val result = snackbarHostState.showSnackbar(
                    message = "${current.taskTitle} marked as done",
                    actionLabel = "Undo",
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) viewModel.undo(current.logId)
                viewModel.onMessageShown()
            }

            TodayMessage.AlreadyDone -> {
                snackbarHostState.showSnackbar("This one is already done")
                viewModel.onMessageShown()
            }

            null -> Unit
        }
    }

    TodayScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onOpenHistory = onOpenHistory,
        onComplete = viewModel::complete
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    uiState: TodayUiState,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onComplete: (Long) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Today's care") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Filled.History, contentDescription = "Activity history")
                    }
                }
            )
        }
    ) { innerPadding ->
        when (uiState) {
            TodayUiState.Loading -> Box(Modifier.fillMaxSize().padding(innerPadding), Alignment.Center) {
                CircularProgressIndicator()
            }

            is TodayUiState.Content -> TodayContent(uiState, onComplete, innerPadding)
        }
    }
}

@Composable
private fun TodayContent(state: TodayUiState.Content, onComplete: (Long) -> Unit, padding: PaddingValues) {
    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                state.today.format(TodayHeaderFormatter),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item { SectionTitle("To do", state.due.size) }
        if (state.due.isEmpty()) {
            item { EmptyDue(hasAnyTasks = state.hasAnyTasks, doneSomething = state.doneToday.isNotEmpty()) }
        } else {
            items(state.due, key = { "due-${it.task.id}" }) { item ->
                DueTaskCard(item, state.today, onDone = { onComplete(item.task.id) })
            }
        }

        if (state.doneToday.isNotEmpty()) {
            item { SectionTitle("Done today", state.doneToday.size) }
            items(state.doneToday, key = { "log-${it.log.id}" }) { CareLogRow(it) }
        }
    }
}

@Composable
private fun SectionTitle(text: String, count: Int) {
    Text(
        "$text ($count)",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun DueTaskCard(item: DueTaskItem, today: LocalDate, onDone: () -> Unit) {
    val task = item.task
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(task.category.emoji, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    item.petName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    CareSchedule.dueLabel(task.nextDueDate, today),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (item.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
            FilledTonalButton(onClick = onDone) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Done")
            }
        }
    }
}

@Composable
private fun EmptyDue(hasAnyTasks: Boolean, doneSomething: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(if (hasAnyTasks) "🎉" else "📋", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text(
            when {
                !hasAnyTasks -> "No care tasks yet"
                doneSomething -> "All done for today"
                else -> "Nothing due today"
            },
            style = MaterialTheme.typography.titleMedium
        )
        if (!hasAnyTasks) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Open a pet and add its feeding, grooming or medication routines.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TodayPreview() {
    val today = LocalDate.of(2026, 12, 15)
    PetCareTheme {
        TodayScreen(
            uiState = TodayUiState.Content(
                today = today,
                due = listOf(
                    DueTaskItem(
                        CareTask(1, 1, "Flea drops", CareCategory.MEDICATION, RepeatRule(1, RepeatUnit.MONTH),
                            today.minusMonths(2), today.minusDays(2)),
                        "Luna",
                        isOverdue = true
                    ),
                    DueTaskItem(
                        CareTask(2, 2, "Evening meal", CareCategory.FOOD, RepeatRule(1, RepeatUnit.DAY),
                            today, today),
                        "Milo",
                        isOverdue = false
                    )
                ),
                doneToday = listOf(
                    CareLogItem(
                        CareLog(1, 3, 1, "Morning walk", CareCategory.WALK, today, today.atTime(7, 45)),
                        "Luna"
                    )
                ),
                hasAnyTasks = true
            ),
            onBack = {},
            onOpenHistory = {},
            onComplete = {}
        )
    }
}
