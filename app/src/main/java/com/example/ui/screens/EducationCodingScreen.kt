package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.NoteSourceType
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianNight
import com.example.viewmodel.KaveriViewModel
import com.example.viewmodel.QuizState
import com.example.viewmodel.ToolResultState

@Composable
fun EducationCodingScreen(
    viewModel: KaveriViewModel,
    initialTab: Int = 0,
    onBack: () -> Unit
) {
    val tutorState by viewModel.tutorState.collectAsStateWithLifecycle()
    val quizState by viewModel.quizState.collectAsStateWithLifecycle()
    val codingState by viewModel.codingState.collectAsStateWithLifecycle()

    var tabIndex by remember { mutableIntStateOf(initialTab) }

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
            Text("Education & Coding Lab", style = MaterialTheme.typography.titleLarge)
        }

        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("AI Tutor") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Quiz") })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Coding Lab") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (tabIndex) {
                0 -> {
                    item {
                        var subject by remember { mutableStateOf("Kotlin & Android") }
                        var topic by remember { mutableStateOf("") }
                        val subjects = listOf("Kotlin & Android", "Java", "Python", "Math", "Science", "English", "Hindi", "Exam Prep")
                        GlassCard {
                            Text("Personal AI Tutor", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(subjects) { s ->
                                    FilterChip(
                                        selected = subject == s,
                                        onClick = { subject = s },
                                        label = { Text(s) },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = topic,
                                onValueChange = { topic = it },
                                label = { Text("What topic should I teach?") },
                                placeholder = { Text("e.g. Coroutines StateFlow vs SharedFlow") },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.askTutor(subject, topic) },
                                enabled = topic.isNotBlank() && tutorState !is ToolResultState.Loading,
                                colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ObsidianNight),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text("Teach Me Step by Step")
                            }
                        }
                    }
                    item {
                        ToolResultCard(
                            state = tutorState,
                            onSaveNote = { viewModel.saveNote(title = "Study Lesson", body = it, sourceType = NoteSourceType.AI.name) },
                            onShare = { viewModel.shareText("Kaveri AI Lesson", it) }
                        )
                    }
                }

                1 -> {
                    item {
                        var topic by remember { mutableStateOf("") }
                        GlassCard {
                            Text("Structured Quiz Generator", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Generates interactive multiple-choice questions via Gemini structured JSON.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = topic,
                                onValueChange = { topic = it },
                                label = { Text("Quiz topic") },
                                placeholder = { Text("e.g. Android Activity Lifecycle") },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.generateQuiz(topic) },
                                enabled = topic.isNotBlank() && quizState !is QuizState.Loading,
                                colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ObsidianNight),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text("Generate 4-Question Quiz")
                            }
                        }
                    }

                    when (val qs = quizState) {
                        QuizState.Idle -> Unit
                        QuizState.Loading -> item {
                            GlassCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = CyanPulse, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Building your quiz...")
                                }
                            }
                        }
                        is QuizState.Error -> item {
                            GlassCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                                Text(qs.message, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is QuizState.Ready -> {
                            item {
                                val selectedAnswers = remember(qs.topic) { mutableStateMapOf<Int, Int>() }
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    qs.questions.forEachIndexed { qIdx, q ->
                                        val chosen = selectedAnswers[qIdx]
                                        GlassCard {
                                            Text("Q${qIdx + 1}. ${q.question}", style = MaterialTheme.typography.titleMedium)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            q.options.forEachIndexed { optIdx, optText ->
                                                val isChosen = chosen == optIdx
                                                val isCorrect = optIdx == q.correctIndex
                                                val borderColor = when {
                                                    chosen == null -> GlassBorder
                                                    isCorrect -> EmeraldOnline
                                                    isChosen && !isCorrect -> MaterialTheme.colorScheme.error
                                                    else -> GlassBorder
                                                }
                                                Surface(
                                                    onClick = { selectedAnswers[qIdx] = optIdx },
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, borderColor),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 3.dp)
                                                ) {
                                                    Text(
                                                        text = optText,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                                    )
                                                }
                                            }
                                            if (chosen != null && q.explanation.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = q.explanation,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (chosen == q.correctIndex) EmeraldOnline else CyanPulse
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        var lang by remember { mutableStateOf("Kotlin / Compose") }
                        var action by remember { mutableStateOf("Explain & Fix Error") }
                        var code by remember { mutableStateOf("") }
                        val langs = listOf("Kotlin / Compose", "Java", "Python", "XML / Manifest", "Gradle", "Bash / Termux")
                        val actions = listOf("Explain & Fix Error", "Generate Code", "Code Review", "Unit Tests", "Terminal Commands")

                        GlassCard {
                            Text("Coding Lab Assistant", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Note: Code is analyzed statically via Gemini (no remote compiler/sandbox is attached).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(langs) { l ->
                                    FilterChip(selected = lang == l, onClick = { lang = l }, label = { Text(l) }, modifier = Modifier.height(48.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(actions) { a ->
                                    FilterChip(selected = action == a, onClick = { action = a }, label = { Text(a) }, modifier = Modifier.height(48.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = code,
                                onValueChange = { code = it },
                                label = { Text("Paste code, error log, or specification") },
                                minLines = 5,
                                maxLines = 10,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.runCodingLab(action, lang, code) },
                                enabled = code.isNotBlank() && codingState !is ToolResultState.Loading,
                                colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ObsidianNight),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Text("Run $action")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { viewModel.openTermux() },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Open Termux Shell")
                            }
                        }
                    }
                    item {
                        ToolResultCard(
                            state = codingState,
                            onSaveNote = { viewModel.saveNote(title = "Coding Lab Output", body = it, sourceType = NoteSourceType.AI.name) },
                            onShare = { viewModel.shareText("Kaveri Coding Lab", it) }
                        )
                    }
                }
            }
        }
    }
}
