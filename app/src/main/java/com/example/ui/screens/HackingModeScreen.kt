package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.NoteSourceType
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.DeepNavyVoid
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.RoseWarmth
import com.example.viewmodel.KaveriViewModel
import com.example.viewmodel.ToolResultState

@Composable
fun HackingModeScreen(
    viewModel: KaveriViewModel,
    onBack: () -> Unit
) {
    val hackingState by viewModel.hackingState.collectAsStateWithLifecycle()

    val modules = listOf(
        "Linux & Kali Concepts",
        "Networking Basics",
        "OWASP Top 10",
        "Authorized Vulnerability Review",
        "Security Report Builder",
        "Safe Lab Exercises"
    )
    var selectedModule by remember { mutableStateOf(modules.first()) }
    var promptText by remember { mutableStateOf("") }

    val owaspChecklist = listOf(
        "A01 Broken Access Control — verify role & ownership checks",
        "A02 Cryptographic Failures — enforce HTTPS & Keystore encryption",
        "A03 Injection — parameterize queries & avoid shell execution",
        "A04 Insecure Design — threat model before coding",
        "A05 Security Misconfiguration — disable debug logs & auto-backup secrets",
        "A07 Auth Failures — strong sign-in & session validation"
    )
    val checkedMap = remember { mutableStateMapOf<String, Boolean>() }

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
            Text("Ethical Hacking Lab", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            StatusPill(label = "EDUCATIONAL", color = EmeraldOnline)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard(borderColor = EmeraldOnline.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = EmeraldOnline, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Authorized & Defensive Use Only", style = MaterialTheme.typography.titleMedium, color = EmeraldOnline)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "This lab teaches Linux, Kali concepts, networking, OWASP hardening, and security report writing. Kaveri does not run network scans, exploits, or dangerous shell commands.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(borderColor = ElectricBlue.copy(alpha = 0.4f)) {
                    Text("Cybersecurity Assistant", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(modules) { mod ->
                            FilterChip(
                                selected = selectedModule == mod,
                                onClick = { selectedModule = mod },
                                label = { Text(mod) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        label = { Text("Ask about $selectedModule") },
                        placeholder = { Text("e.g. Explain TCP 3-way handshake or draft a defensive report template") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hacking_prompt_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.runHackingLab(selectedModule, promptText) },
                            enabled = promptText.isNotBlank() && hackingState !is ToolResultState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOnline, contentColor = DeepNavyVoid),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("hacking_run_button")
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Learn / Analyze")
                        }
                        OutlinedButton(
                            onClick = { viewModel.openTermux() },
                            border = BorderStroke(1.dp, LavenderGlow.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text("Termux")
                        }
                    }
                }
            }

            item {
                ToolResultCard(
                    state = hackingState,
                    onSaveNote = { viewModel.saveNote(title = "Security: $selectedModule", body = it, sourceType = NoteSourceType.AI.name) },
                    onShare = { viewModel.shareText("Kaveri Security Report", it) }
                )
            }

            item {
                SectionHeader(title = "OWASP Self-Audit Checklist", subtitle = "Safe app-hardening review list")
                Spacer(modifier = Modifier.height(6.dp))
                GlassCard {
                    owaspChecklist.forEach { item ->
                        val checked = checkedMap[item] == true
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { checkedMap[item] = !checked }
                                .padding(vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = if (checked) "Verified" else "Unchecked",
                                tint = if (checked) EmeraldOnline else AmberNotice,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(item, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
