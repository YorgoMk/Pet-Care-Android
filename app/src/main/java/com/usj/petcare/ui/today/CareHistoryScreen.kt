package com.usj.petcare.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.usj.petcare.model.CareCategory
import com.usj.petcare.model.CareLog
import com.usj.petcare.ui.tasks.TaskDateFormatter
import com.usj.petcare.ui.theme.PetCareTheme
import com.usj.petcare.ui.view_model.AppViewModelProvider
import com.usj.petcare.ui.view_model.CareHistoryUiState
import com.usj.petcare.ui.view_model.CareHistoryViewModel
import com.usj.petcare.ui.view_model.CareLogItem
import com.usj.petcare.ui.view_model.HistoryDay
import java.time.LocalDate

@Composable
fun CareHistoryRoute(
    onBack: () -> Unit,
    viewModel: CareHistoryViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CareHistoryScreen(uiState = uiState, onBack = onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareHistoryScreen(uiState: CareHistoryUiState, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val today = remember { LocalDate.now() }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Activity history") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        when (uiState) {
            CareHistoryUiState.Loading -> Box(Modifier.fillMaxSize().padding(innerPadding), Alignment.Center) {
                CircularProgressIndicator()
            }

            CareHistoryUiState.Empty -> Column(
                Modifier.fillMaxSize().padding(innerPadding).padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🗒️", style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.height(16.dp))
                Text("No activity yet", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Care you mark as done on \"Today's care\" is listed here.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            is CareHistoryUiState.Content -> LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                uiState.days.forEach { day ->
                    item(key = "day-${day.date}") {
                        Text(
                            dayLabel(day.date, today),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(day.entries, key = { "log-${it.log.id}" }) { CareLogRow(it) }
                }
            }
        }
    }
}

private fun dayLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> date.format(TaskDateFormatter)
}

@Preview(showBackground = true)
@Composable
private fun CareHistoryPreview() {
    val today = LocalDate.now()
    PetCareTheme {
        CareHistoryScreen(
            uiState = CareHistoryUiState.Content(
                listOf(
                    HistoryDay(
                        today,
                        listOf(
                            CareLogItem(
                                CareLog(2, 1, 1, "Morning walk", CareCategory.WALK, today, today.atTime(7, 45)),
                                "Luna"
                            )
                        )
                    ),
                    HistoryDay(
                        today.minusDays(1),
                        listOf(
                            CareLogItem(
                                CareLog(1, 2, 1, "Flea drops", CareCategory.MEDICATION, today.minusDays(3),
                                    today.minusDays(1).atTime(19, 10)),
                                "Luna"
                            )
                        )
                    )
                )
            ),
            onBack = {}
        )
    }
}
