package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.NoteSourceType
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.ObsidianNight
import com.example.viewmodel.KaveriViewModel

@Composable
fun ResearchScreen(viewModel: KaveriViewModel, onBack: () -> Unit) {
    val state by viewModel.researchState.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    SimpleSubScaffold("Web Research Brief", onBack) {
        item {
            GlassCard {
                Text("Structured Research Assistant", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Note: No paid external live web-search API key is configured. Gemini synthesizes structured briefs without fabricating live URLs, and gives you one-tap Google Search handoff.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Research topic or technical query") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.runResearchBrief(query) },
                        enabled = query.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ObsidianNight),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Brief") }
                    OutlinedButton(
                        onClick = {
                            if (query.isNotBlank()) {
                                viewModel.openExternalUrl("https://www.google.com/search?q=${Uri.encode(query)}", "Google Search")
                            }
                        },
                        enabled = query.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Search Web") }
                }
            }
        }
        item {
            ToolResultCard(
                state = state,
                onSaveNote = { viewModel.saveNote(title = "Research: $query", body = it, sourceType = NoteSourceType.AI.name) },
                onShare = { viewModel.shareText("Research Brief", it) }
            )
        }
    }
}

@Composable
fun EntertainmentScreen(viewModel: KaveriViewModel, onBack: () -> Unit) {
    val state by viewModel.entertainmentState.collectAsStateWithLifecycle()

    SimpleSubScaffold("Entertainment Studio", onBack) {
        item {
            GlassCard {
                Text("Quick Fun & Inspiration", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.runEntertainment("Tell me a short, imaginative sci-fi story set in a glowing Mumbai 2040 studio.") },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ObsidianNight),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Original Short Story") }
                    OutlinedButton(
                        onClick = { viewModel.runEntertainment("Tell me 3 clean, witty tech jokes in Hinglish.") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Hinglish Tech Jokes") }
                    OutlinedButton(
                        onClick = { viewModel.runEntertainment("Give me a grounded, energizing motivational message for a developer working hard today.") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Motivational Boost") }
                    OutlinedButton(
                        onClick = { viewModel.runEntertainment("Start an interactive text mystery game where I make choice A or B.") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Interactive Story Game") }
                }
            }
        }
        item {
            ToolResultCard(
                state = state,
                onSaveNote = { viewModel.saveNote(title = "Creative Draft", body = it, sourceType = NoteSourceType.AI.name) },
                onShare = { viewModel.shareText("Kaveri Story", it) }
            )
        }
    }
}

@Composable
fun TravelScreen(viewModel: KaveriViewModel, onBack: () -> Unit) {
    val state by viewModel.travelState.collectAsStateWithLifecycle()
    var destination by remember { mutableStateOf("") }
    var days by remember { mutableStateOf("2 days") }

    SimpleSubScaffold("Travel & Maps Handoff", onBack) {
        item {
            GlassCard {
                Text("Trip Planner & Maps", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it },
                    label = { Text("Destination city or place") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = days,
                    onValueChange = { days = it },
                    label = { Text("Duration") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.runTravelPlan(destination, days) },
                        enabled = destination.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ObsidianNight),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Plan Trip") }
                    OutlinedButton(
                        onClick = {
                            if (destination.isNotBlank()) {
                                viewModel.openExternalUrl("geo:0,0?q=${Uri.encode(destination)}", "Open Maps")
                            }
                        },
                        enabled = destination.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Open Maps") }
                }
            }
        }
        item {
            ToolResultCard(
                state = state,
                onSaveNote = { viewModel.saveNote(title = "Trip: $destination", body = it, sourceType = NoteSourceType.AI.name) },
                onShare = { viewModel.shareText("Trip Plan: $destination", it) }
            )
        }
    }
}

@Composable
fun AutomationScreen(viewModel: KaveriViewModel, onBack: () -> Unit) {
    val rules by viewModel.automations.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }

    SimpleSubScaffold("Automation Manager", onBack) {
        item {
            GlassCard {
                Text("Custom Companion Routines", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Save reusable triggers and execute them anytime via CommandRouter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { showAdd = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ObsidianNight),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create Rule")
                }
            }
        }
        items(rules, key = { it.id }) { rule ->
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rule.title, style = MaterialTheme.typography.titleMedium)
                        Text("${rule.triggerLabel} → ${rule.actionCommand}", style = MaterialTheme.typography.bodySmall, color = CyanPulse)
                    }
                    Switch(
                        checked = rule.enabled,
                        onCheckedChange = { enabled ->
                            viewModel.saveAutomation(rule.id, rule.title, rule.triggerLabel, rule.actionCommand, enabled)
                        }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.runAgentCommand(rule.actionCommand) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Run Now")
                    }
                    IconButton(onClick = { viewModel.deleteAutomation(rule.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete rule")
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var trigger by remember { mutableStateOf("08:00 AM Daily") }
        var action by remember { mutableStateOf("battery status") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New Automation Rule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Rule title") }, singleLine = true)
                    OutlinedTextField(value = trigger, onValueChange = { trigger = it }, label = { Text("Trigger label") }, singleLine = true)
                    OutlinedTextField(value = action, onValueChange = { action = it }, label = { Text("Command to run") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank() && action.isNotBlank()) {
                        viewModel.saveAutomation(title = title, triggerLabel = trigger, actionCommand = action, enabled = true)
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SmartHomeScreen(onBack: () -> Unit) {
    SimpleSubScaffold("Smart Home Hub", onBack) {
        item {
            GlassCard {
                StatusPill("EXTERNAL SETUP REQUIRED", AmberNotice)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Google Home & IoT Integrations", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Smart home device control is intentionally kept honest: no fake connected lights or thermostats are simulated. To link real devices, configure Google Home Graph / Matter APIs or Home Assistant webhooks on a secured backend with OAuth2.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            GlassCard {
                Text("Supported Extension Points", style = MaterialTheme.typography.titleMedium, color = LavenderGlow)
                Spacer(modifier = Modifier.height(6.dp))
                Text("• Google Home APIs (requires OAuth consent + device authorization)", style = MaterialTheme.typography.bodySmall)
                Text("• Matter / Thread compatible hubs via Android Home APIs", style = MaterialTheme.typography.bodySmall)
                Text("• Authenticated REST webhooks via Cloud Functions Secret Manager", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SimpleSubScaffold(
    title: String,
    onBack: () -> Unit,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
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
            Text(title, style = MaterialTheme.typography.titleLarge)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}
