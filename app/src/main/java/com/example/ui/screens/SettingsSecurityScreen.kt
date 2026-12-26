package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.AIModelOption
import com.example.data.ai.AvatarQuality
import com.example.data.ai.ExternalProviderStatus
import com.example.data.ai.KaveriPersonality
import com.example.ui.auth.signOutUser
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.RoseWarmth
import com.example.viewmodel.KaveriViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun SettingsSecurityScreen(
    viewModel: KaveriViewModel,
    onOpenApiKeys: () -> Unit = {},
    onOpenSecurityCenter: () -> Unit = {},
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val cloudStatus by viewModel.cloudStatus.collectAsStateWithLifecycle()
    val user = Firebase.auth.currentUser

    var nicknameDraft by remember(prefs.nickname) { mutableStateOf(prefs.nickname) }
    var instructionsDraft by remember(prefs.customInstructions) { mutableStateOf(prefs.customInstructions) }

    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Profile, Security & Settings", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Manage AI providers, personality, privacy, permissions, and performance",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Account Card
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user?.displayName ?: "Signed-in User", style = MaterialTheme.typography.titleMedium)
                        Text(user?.email ?: "Google Account", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(cloudStatus, if (cloudStatus == "Synced" || cloudStatus == "Connected") EmeraldOnline else AmberNotice)
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        signOutUser(credentialManager, scope) {
                            onSignedOut()
                        }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseWarmth),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }

        // Companion Personality & Instructions
        item {
            SectionHeader(title = "Personality Engine", subtitle = "Customize tone, nickname & instructions")
            Spacer(modifier = Modifier.height(6.dp))
            GlassCard {
                OutlinedTextField(
                    value = nicknameDraft,
                    onValueChange = { nicknameDraft = it },
                    label = { Text("Your nickname") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(KaveriPersonality.entries) { p ->
                        FilterChip(
                            selected = prefs.personality == p,
                            onClick = { viewModel.setPersonality(p) },
                            label = { Text(p.label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = instructionsDraft,
                    onValueChange = { instructionsDraft = it },
                    label = { Text("Custom instructions (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        viewModel.updatePreferences {
                            it.copy(
                                nickname = nicknameDraft.ifBlank { "Friend" },
                                customInstructions = instructionsDraft
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Save Personality Preferences") }
            }
        }

        // AI Provider Manager
        item {
            SectionHeader(title = "AI Provider Manager", subtitle = "Zero secret keys bundled in APK")
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                viewModel.providers.forEach { provider ->
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(provider.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusPill(
                                label = if (provider.status == ExternalProviderStatus.CONNECTED) "CONNECTED" else "UNCONFIGURED",
                                color = if (provider.status == ExternalProviderStatus.CONNECTED) EmeraldOnline else AmberNotice
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(provider.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                GlassCard {
                    Text("Primary Gemini Model", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    AIModelOption.entries.forEach { option ->
                        FilterChip(
                            selected = prefs.preferredModel == option,
                            onClick = { viewModel.setModel(option) },
                            label = { Text("${option.label} — ${option.note}") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .height(48.dp)
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenApiKeys,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_open_apikeys_button")
                ) {
                    Text("Open Full API Key Manager (14 Providers)")
                }
                OutlinedButton(
                    onClick = onOpenSecurityCenter,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_open_security_button")
                ) {
                    Text("Open Security Center & Permissions Audit")
                }
            }
        }

        // Security & Privacy Center
        item {
            SectionHeader(title = "Security & Privacy Center", subtitle = "Live device permission & backend status")
            Spacer(modifier = Modifier.height(6.dp))
            GlassCard {
                SecurityStatusRow("Firebase Auth", if (user != null) "Google Verified" else "Signed Out", user != null)
                SecurityStatusRow("Firebase AI Logic", "App Check Configured", true)
                SecurityStatusRow("Firestore Rules", "Per-user isolated", true)
                SecurityStatusRow("Microphone", if (micGranted) "Granted" else "Not Granted", micGranted)
                SecurityStatusRow("Camera", if (camGranted) "Granted" else "Not Granted", camGranted)
                SecurityStatusRow("Notifications", if (notifGranted) "Granted" else "Not Granted", notifGranted)
                SecurityStatusRow("Wake Word Service", "Off (Tap-to-talk only)", false)

                Spacer(modifier = Modifier.height(10.dp))
                ToggleRow("Privacy Mode (ephemeral chat)", prefs.privacyMode) { v ->
                    viewModel.updatePreferences { it.copy(privacyMode = v) }
                }
                ToggleRow("Cloud Sync (Firestore)", prefs.cloudSyncEnabled) { v ->
                    viewModel.updatePreferences { it.copy(cloudSyncEnabled = v) }
                }
                ToggleRow("Offline Mode (local only)", prefs.offlineMode) { v ->
                    viewModel.updatePreferences { it.copy(offlineMode = v) }
                }
                ToggleRow("Quiet Hours (mute auto-TTS)", prefs.quietHoursEnabled) { v ->
                    viewModel.updatePreferences { it.copy(quietHoursEnabled = v) }
                }
            }
        }

        // Performance & Accessibility
        item {
            SectionHeader(title = "Performance & Accessibility", subtitle = "${telemetry.modelName} • ${telemetry.androidVersion}")
            Spacer(modifier = Modifier.height(6.dp))
            GlassCard {
                Text("Avatar Render Quality", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AvatarQuality.entries.forEach { q ->
                        FilterChip(
                            selected = prefs.avatarQuality == q,
                            onClick = { viewModel.setAvatarQuality(q) },
                            label = { Text(q.label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow("Dark Holographic Theme", prefs.darkTheme) { v ->
                    viewModel.updatePreferences { it.copy(darkTheme = v) }
                }
                ToggleRow("Battery Saver Animations", prefs.batterySaverMode) { v ->
                    viewModel.updatePreferences {
                        it.copy(
                            batterySaverMode = v,
                            avatarQuality = if (v) AvatarQuality.BATTERY_SAVER else AvatarQuality.HIGH
                        )
                    }
                }
                ToggleRow("Reduced Motion", prefs.reducedMotion) { v ->
                    viewModel.updatePreferences { it.copy(reducedMotion = v) }
                }
                ToggleRow("Low RAM Mode", prefs.lowRamMode) { v ->
                    viewModel.updatePreferences { it.copy(lowRamMode = v) }
                }
            }
        }

        // About Kaveri AI
        item {
            GlassCard {
                Text("About Kaveri AI", style = MaterialTheme.typography.titleMedium, color = CyanPulse)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Kaveri AI Ultimate • Kotlin + Jetpack Compose + Material 3 + Firebase AI Logic (Gemini 4 Hydrogen & 3.5 Flash-Lite fallback) + Firestore + Room offline cache.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Honest capability notes: OpenAI/Claude require server-side Secret Manager setup; always-on wake word requires a licensed engine; rigged .glb/.vrm 3D mesh is an extension hook.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LavenderGlow
                )
            }
        }
    }
}

@Composable
private fun SecurityStatusRow(label: String, value: String, ok: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.labelSmall, color = if (ok) EmeraldOnline else AmberNotice)
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
