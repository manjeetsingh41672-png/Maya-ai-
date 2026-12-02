package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaBackground
import com.example.ui.components.MayaScreenHeader
import com.example.ui.theme.LocalMayaColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    isEmergencyStopped: Boolean,
    onAddTask: (String, String, String, TaskPriority) -> Unit,
    onSmartTaskWithAi: (String) -> Unit,
    onToggleCompleted: (Long, Boolean) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onClearCompleted: () -> Unit,
    onEmergencyStop: () -> Unit,
    onResumeFromStop: () -> Unit,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    var smartInput by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) } // 0=All, 1=Pending, 2=Done
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredTasks = remember(tasks, filterMode) {
        when (filterMode) {
            1 -> tasks.filter { !it.isCompleted }
            2 -> tasks.filter { it.isCompleted }
            else -> tasks
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var dueLabel by remember { mutableStateOf("Today") }
        var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Task / Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Task title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = dueLabel,
                        onValueChange = { dueLabel = it },
                        label = { Text("When (e.g. Today 7 PM)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (optional)") }
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskPriority.entries.forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(p.name) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddTask(title, notes, dueLabel, priority)
                        showAddDialog = false
                    },
                    enabled = title.isNotBlank()
                ) {
                    Text("Save Task")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    MayaBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            MayaScreenHeader(
                title = "Tasks & Reminders",
                subtitle = "${tasks.count { !it.isCompleted }} Pending • Room Local DB",
                onBack = onBack,
                isEmergencyStopped = isEmergencyStopped,
                onEmergencyStop = onEmergencyStop,
                onResume = onResumeFromStop
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 700.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Smart AI Task Input
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Smart AI Task Parser (Hindi / Hinglish / English)",
                            style = MaterialTheme.typography.labelMedium,
                            color = mayaColors.cyanGlow
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = smartInput,
                                onValueChange = { smartInput = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("smart_task_input"),
                                placeholder = { Text("e.g. \"Kal subah 8 baje gym jana hai\"") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp)
                            )
                            Button(
                                onClick = {
                                    val txt = smartInput
                                    smartInput = ""
                                    onSmartTaskWithAi(txt)
                                },
                                enabled = smartInput.isNotBlank(),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("smart_task_add_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "AI Parse Task", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Filter & Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(selected = filterMode == 0, onClick = { filterMode = 0 }, label = { Text("All") })
                    FilterChip(selected = filterMode == 1, onClick = { filterMode = 1 }, label = { Text("Pending") })
                    FilterChip(selected = filterMode == 2, onClick = { filterMode = 2 }, label = { Text("Done") })
                    Spacer(modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("manual_add_task_button")) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }

                if (tasks.any { it.isCompleted }) {
                    TextButton(onClick = onClearCompleted) {
                        Text("Clear Completed Tasks")
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filteredTasks.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No tasks here yet. Type a reminder above in Hindi, Hinglish, or English and tap the sparkle button!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(filteredTasks, key = { it.id }) { task ->
                            val priorityColor = when (task.priority) {
                                TaskPriority.HIGH.name -> mayaColors.emergencyRed
                                TaskPriority.LOW.name -> mayaColors.tealSuccess
                                else -> mayaColors.cyanGlow
                            }
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = if (task.isCompleted) MaterialTheme.colorScheme.outline else priorityColor
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = task.isCompleted,
                                        onCheckedChange = { onToggleCompleted(task.id, it) }
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "${task.priority} • ${task.dueLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = priorityColor
                                        )
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        if (task.notes.isNotBlank()) {
                                            Text(
                                                text = task.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeleteTask(task.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete task")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
