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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.security.ApiHealthStatus
import com.example.data.security.ApiProviderConfig
import com.example.data.security.ApiProviderType
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.DeepNavyVoid
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoseWarmth
import com.example.viewmodel.KaveriViewModel

@Composable
fun ApiKeyManagerScreen(
    viewModel: KaveriViewModel,
    onBack: () -> Unit
) {
    val configs by viewModel.apiConfigs.collectAsStateWithLifecycle()
    val primaryId by viewModel.primaryProviderId.collectAsStateWithLifecycle()
    val secondaryId by viewModel.secondaryProviderId.collectAsStateWithLifecycle()
    val autoFallback by viewModel.autoFallbackEnabled.collectAsStateWithLifecycle()
    val testingId by viewModel.testingProviderId.collectAsStateWithLifecycle()

    var editingConfig by remember { mutableStateOf<ApiProviderConfig?>(null) }
    var deleteConfirm by remember { mutableStateOf<ApiProviderConfig?>(null) }

    val totalRequests = configs.sumOf { it.requestCount }
    val totalErrors = configs.sumOf { it.errorCount }
    val connectedCount = configs.count {
        it.healthStatus == ApiHealthStatus.CONNECTED || it.healthStatus == ApiHealthStatus.SDK_MANAGED
    }
    val chatProviders = ApiProviderType.entries.filter { it.supportsChatRouting }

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
            Text("API Key Manager (14)", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Icon(Icons.Default.Security, contentDescription = "Keystore encrypted", tint = EmeraldOnline, modifier = Modifier.padding(end = 12.dp))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Usage & Health Dashboard
            item {
                GlassCard(borderColor = ElectricBlue.copy(alpha = 0.45f)) {
                    Text("Health & Usage Dashboard", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Keys are encrypted on-device with Android Keystore (AES-256-GCM), excluded from backups, and never logged. Prefer a backend proxy for production secrets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatBadge("Healthy", "$connectedCount/${configs.size}", EmeraldOnline)
                        StatBadge("Requests", "$totalRequests", ElectricBlue)
                        StatBadge("Errors", "$totalErrors", if (totalErrors > 0) RoseWarmth else LavenderGlow)
                    }
                }
            }

            // Primary / Secondary AI Routing & Automatic Fallback
            item {
                GlassCard(borderColor = NeonPurple.copy(alpha = 0.48f)) {
                    Text("Multi-AI Routing & Fallback", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Primary AI Provider", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(chatProviders) { p ->
                            FilterChip(
                                selected = primaryId == p.id,
                                onClick = { viewModel.setPrimaryProvider(p.id) },
                                label = { Text(p.displayName.removeSuffix(" API")) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Secondary Fallback Provider", style = MaterialTheme.typography.labelSmall, color = LavenderGlow)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(chatProviders) { p ->
                            FilterChip(
                                selected = secondaryId == p.id,
                                onClick = { viewModel.setSecondaryProvider(p.id) },
                                label = { Text(p.displayName.removeSuffix(" API")) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Automatic fallback to secondary / Gemini", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = autoFallback, onCheckedChange = { viewModel.setAutoFallback(it) })
                    }
                }
            }

            item {
                SectionHeader(title = "All Providers", subtitle = "Tap Configure to add/edit key, model & HTTPS endpoint")
            }

            items(configs, key = { it.type.id }) { cfg ->
                val isTesting = testingId == cfg.type.id
                val statusColor = when (cfg.healthStatus) {
                    ApiHealthStatus.CONNECTED, ApiHealthStatus.SDK_MANAGED -> EmeraldOnline
                    ApiHealthStatus.ERROR -> RoseWarmth
                    ApiHealthStatus.TESTING -> ElectricBlue
                    ApiHealthStatus.DISABLED -> MaterialTheme.colorScheme.onSurfaceVariant
                    ApiHealthStatus.NOT_CONFIGURED -> AmberNotice
                }
                GlassCard(borderColor = if (cfg.hasKey || cfg.healthStatus == ApiHealthStatus.SDK_MANAGED) statusColor.copy(alpha = 0.45f) else GlassBorder) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cfg.type.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${cfg.type.category.label} • Model: ${cfg.selectedModel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = if (isTesting) "TESTING" else cfg.healthStatus.label.uppercase(),
                            color = statusColor
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(cfg.lastMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (cfg.hasKey) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Stored: ${cfg.maskedKeyPreview} • Reqs: ${cfg.requestCount} • Errs: ${cfg.errorCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Switch(
                            checked = cfg.enabled,
                            onCheckedChange = { viewModel.setProviderEnabled(cfg.type, it) }
                        )
                        OutlinedButton(
                            onClick = { editingConfig = cfg },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("api_edit_${cfg.type.id}")
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (cfg.hasKey) "Edit" else "Add Key", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.testApiConnection(cfg.type) },
                            enabled = !isTesting,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("api_test_${cfg.type.id}")
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ElectricBlue)
                            } else {
                                Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test", maxLines = 1)
                        }
                        if (cfg.hasKey) {
                            IconButton(onClick = { deleteConfirm = cfg }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete key", tint = RoseWarmth)
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingConfig != null) {
        val cfg = editingConfig!!
        var keyDraft by remember(cfg.type.id) { mutableStateOf("") }
        var revealed by remember(cfg.type.id) { mutableStateOf(false) }
        var revealedValue by remember(cfg.type.id) { mutableStateOf<String?>(null) }
        var modelDraft by remember(cfg.type.id) { mutableStateOf(cfg.selectedModel) }
        var endpointDraft by remember(cfg.type.id) { mutableStateOf(cfg.customEndpoint) }

        AlertDialog(
            onDismissRequest = { editingConfig = null },
            title = { Text("Configure ${cfg.type.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(cfg.type.setupNote, style = MaterialTheme.typography.bodySmall)
                    if (cfg.type != ApiProviderType.FIREBASE) {
                        OutlinedTextField(
                            value = if (revealed && keyDraft.isEmpty() && !revealedValue.isNullOrBlank()) revealedValue!! else keyDraft,
                            onValueChange = {
                                keyDraft = it
                                revealedValue = null
                            },
                            label = { Text(if (cfg.hasKey) "Replace API key (leave blank to keep)" else "Enter API key") },
                            singleLine = true,
                            visualTransformation = if (revealed) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        revealed = !revealed
                                        if (revealed && keyDraft.isEmpty() && cfg.hasKey) {
                                            revealedValue = viewModel.revealApiKey(cfg.type)
                                        }
                                    }
                                ) {
                                    Icon(
                                        if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (revealed) "Hide key" else "Show key"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (cfg.type.availableModels.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(cfg.type.availableModels) { m ->
                                FilterChip(
                                    selected = modelDraft == m,
                                    onClick = { modelDraft = m },
                                    label = { Text(m) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = modelDraft,
                            onValueChange = { modelDraft = it },
                            label = { Text("Model ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = endpointDraft,
                        onValueChange = { endpointDraft = it },
                        label = { Text("HTTPS Endpoint URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateProviderConfig(cfg.type, modelDraft, endpointDraft)
                        if (keyDraft.isNotBlank()) {
                            viewModel.saveApiKey(cfg.type, keyDraft)
                        }
                        editingConfig = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = DeepNavyVoid)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingConfig = null }) { Text("Cancel") }
            }
        )
    }

    if (deleteConfirm != null) {
        val cfg = deleteConfirm!!
        AlertDialog(
            onDismissRequest = { deleteConfirm = null },
            title = { Text("Delete ${cfg.type.displayName} Key?") },
            text = { Text("This removes the encrypted key stored on this device. You can add it again anytime.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteApiKey(cfg.type)
                    deleteConfirm = null
                }) { Text("Delete", color = RoseWarmth) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirm = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatBadge(label: String, value: String, tint: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = tint)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
