package com.usj.petcare.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.usj.petcare.data.reminders.ReminderNotifier
import com.usj.petcare.model.ReminderSettings
import com.usj.petcare.ui.tasks.ReminderTimeFormatter
import com.usj.petcare.ui.tasks.ReminderTimePickerDialog
import com.usj.petcare.ui.theme.PetCareTheme
import com.usj.petcare.ui.view_model.AppViewModelProvider
import com.usj.petcare.ui.view_model.SettingsUiState
import com.usj.petcare.ui.view_model.SettingsViewModel
import java.time.LocalTime

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notifier = remember { ReminderNotifier(context) }
    var notificationsAllowed by remember { mutableStateOf(notifier.canNotify()) }
    var testResult by remember { mutableStateOf<String?>(null) }

    LifecycleResumeEffect(Unit) {
        notificationsAllowed = notifier.canNotify()
        onPauseOrDispose {}
    }

    SettingsScreen(
        uiState = uiState,
        notificationsAllowed = notificationsAllowed,
        testResult = testResult,
        onBack = onBack,
        onRemindersEnabledChange = viewModel::setRemindersEnabled,
        onDefaultTimeChange = viewModel::setDefaultTime,
        onSendTest = {
            testResult = if (notifier.showTest()) {
                "Test notification sent. If you don't see it, check the app's notification settings."
            } else {
                "Couldn't send it: notifications are turned off for Pet Care."
            }
        },
        onOpenNotificationSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    notificationsAllowed: Boolean,
    testResult: String?,
    onBack: () -> Unit,
    onRemindersEnabledChange: (Boolean) -> Unit,
    onDefaultTimeChange: (LocalTime) -> Unit,
    onSendTest: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        val reminders = (uiState as? SettingsUiState.Content)?.reminders
        if (reminders == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Reminders", style = MaterialTheme.typography.titleMedium)
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Care reminders", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (reminders.enabled) {
                                    "Tasks with \"Remind me\" switched on send a notification."
                                } else {
                                    "Paused for every task. Each task keeps its own setting for when you turn this back on."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = reminders.enabled, onCheckedChange = onRemindersEnabledChange)
                    }

                    HorizontalDivider()

                    OutlinedTextField(
                        value = reminders.defaultTime.format(ReminderTimeFormatter),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Default time for new tasks") },
                        trailingIcon = {
                            IconButton(onClick = { showTimePicker = true }) {
                                Icon(Icons.Filled.Schedule, contentDescription = "Pick default reminder time")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Reminders arrive around the chosen time. Android may deliver them a few minutes " +
                            "late to save battery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text("Notifications", style = MaterialTheme.typography.titleMedium)
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (notificationsAllowed) "Allowed" else "Turned off for Pet Care",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (notificationsAllowed) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                    if (!notificationsAllowed) {
                        Text(
                            "Reminders are still saved, but they can't appear until you allow notifications.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onSendTest) { Text("Send a test notification") }
                        TextButton(onClick = onOpenNotificationSettings) { Text("Open settings") }
                    }
                    testResult?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (showTimePicker) {
            ReminderTimePickerDialog(
                initialTime = reminders.defaultTime,
                onDismiss = { showTimePicker = false },
                onTimeSelected = {
                    onDefaultTimeChange(it)
                    showTimePicker = false
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsPreview() {
    PetCareTheme {
        SettingsScreen(
            uiState = SettingsUiState.Content(ReminderSettings(enabled = true, defaultTime = LocalTime.of(8, 30))),
            notificationsAllowed = false,
            testResult = null,
            onBack = {},
            onRemindersEnabledChange = {},
            onDefaultTimeChange = {},
            onSendTest = {},
            onOpenNotificationSettings = {}
        )
    }
}
