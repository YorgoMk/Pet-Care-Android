package com.usj.petcare.ui.tasks

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.usj.petcare.model.CareSchedule
import com.usj.petcare.model.CareTask
import java.time.LocalDate

@Composable
fun CareTaskRow(task: CareTask, today: LocalDate, onClick: () -> Unit) {
    val overdue = CareSchedule.isOverdue(task.nextDueDate, today)
    val dueToday = task.nextDueDate == today
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(task.category.emoji, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    task.repeat.label(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    CareSchedule.dueLabel(task.nextDueDate, today),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (overdue || dueToday) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        overdue -> MaterialTheme.colorScheme.error
                        dueToday -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(
                    task.nextDueDate.format(TaskDateFormatter),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
