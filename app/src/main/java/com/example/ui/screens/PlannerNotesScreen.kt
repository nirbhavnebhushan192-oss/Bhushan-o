package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.NoteSourceType
import com.example.data.ai.TaskPriority
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoseWarmth
import com.example.viewmodel.KaveriViewModel

@Composable
fun PlannerNotesScreen(
    viewModel: KaveriViewModel,
    onBack: () -> Unit
) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()

    var tabIndex by remember { mutableIntStateOf(0) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showHabitDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Planner, Habits & Notes", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            IconButton(
                onClick = {
                    when (tabIndex) {
                        0 -> showTaskDialog = true
                        1 -> showHabitDialog = true
                        else -> showNoteDialog = true
                    }
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add item")
            }
        }

        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Tasks (${tasks.size})") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Habits (${habits.size})") })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Notes (${notes.size})") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tabIndex) {
                0 -> {
                    if (tasks.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Default.EventNote,
                                title = "No tasks planned",
                                description = "Add your daily priorities and reminders. Synced privately with Firestore when cloud sync is ON."
                            )
                        }
                    } else {
                        items(tasks, key = { it.id }) { task ->
                            val priColor = when (task.priority) {
                                "HIGH" -> RoseWarmth
                                "LOW" -> EmeraldOnline
                                else -> AmberNotice
                            }
                            GlassCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = task.completed,
                                        onCheckedChange = { done ->
                                            viewModel.saveTask(task.id, task.title, task.notes, task.priority, task.dueLabel, done)
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(task.title, style = MaterialTheme.typography.titleMedium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            StatusPill(task.priority, priColor)
                                            Text(task.dueLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (task.notes.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(task.notes, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete task")
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = { showTaskDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ObsidianNight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Task")
                        }
                    }
                }

                1 -> {
                    if (habits.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Default.LocalFireDepartment,
                                title = "Build daily streaks",
                                description = "Track study, fitness, hydration, or coding habits every day."
                            )
                        }
                    } else {
                        items(habits, key = { it.id }) { h ->
                            GlassCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = h.completedToday,
                                        onCheckedChange = { checked ->
                                            val nextStreak = if (checked) h.streak + 1 else (h.streak - 1).coerceAtLeast(0)
                                            viewModel.saveHabit(h.id, h.title, nextStreak, checked, h.targetLabel)
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(h.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${h.streak} day streak • ${h.targetLabel}", style = MaterialTheme.typography.bodySmall, color = AmberNotice)
                                    }
                                    IconButton(onClick = { viewModel.deleteHabit(h.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete habit")
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = { showHabitDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ObsidianNight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Habit")
                        }
                    }
                }

                else -> {
                    if (notes.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Default.NoteAlt,
                                title = "No notes saved",
                                description = "Create personal notes or save summaries from Vision, Document AI, and Chat."
                            )
                        }
                    } else {
                        items(notes, key = { it.id }) { n ->
                            GlassCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(n.sourceType, LavenderGlow)
                                    IconButton(onClick = { viewModel.deleteNote(n.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete note")
                                    }
                                }
                                Text(n.title, style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = { showNoteDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ObsidianNight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Note")
                        }
                    }
                }
            }
        }
    }

    if (showTaskDialog) {
        var title by remember { mutableStateOf("") }
        var due by remember { mutableStateOf("Today") }
        var pri by remember { mutableStateOf(TaskPriority.MEDIUM) }
        AlertDialog(
            onDismissRequest = { showTaskDialog = false },
            title = { Text("Add Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task title") }, singleLine = true)
                    OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Due label") }, singleLine = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TaskPriority.entries) { p ->
                            FilterChip(selected = pri == p, onClick = { pri = p }, label = { Text(p.label) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        viewModel.saveTask(title = title, priority = pri.name, dueLabel = due)
                        showTaskDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showTaskDialog = false }) { Text("Cancel") } }
        )
    }

    if (showHabitDialog) {
        var title by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("Daily") }
        AlertDialog(
            onDismissRequest = { showHabitDialog = false },
            title = { Text("Add Habit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Habit name") }, singleLine = true)
                    OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Target cadence") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        viewModel.saveHabit(title = title, streak = 0, completedToday = false, targetLabel = target)
                        showHabitDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showHabitDialog = false }) { Text("Cancel") } }
        )
    }

    if (showNoteDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Add Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Body") }, minLines = 3)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        viewModel.saveNote(title = title, body = body, sourceType = NoteSourceType.TEXT.name)
                        showNoteDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") } }
        )
    }
}
