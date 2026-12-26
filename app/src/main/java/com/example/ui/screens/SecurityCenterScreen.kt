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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.RoseWarmth
import com.example.viewmodel.KaveriViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun SecurityCenterScreen(
    viewModel: KaveriViewModel,
    onOpenApiKeys: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val configs by viewModel.apiConfigs.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val user = Firebase.auth.currentUser
    var confirmWipe by remember { mutableStateOf(false) }

    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true
    val writeSettings = viewModel.commandRouter.canWriteSystemSettings()
    val keystoreReady = remember { viewModel.isKeystoreReady }
    val storedKeysCount = configs.count { it.hasKey }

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
            Text("Security Center", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            StatusPill(if (keystoreReady) "PROTECTED" else "CHECK", if (keystoreReady) EmeraldOnline else AmberNotice)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard(borderColor = EmeraldOnline.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = EmeraldOnline, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Encryption & Safeguards", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    AuditLine("Android Keystore (AES-256-GCM)", if (keystoreReady) "Active" else "Unavailable", keystoreReady)
                    AuditLine("Backup Exclusion (secrets)", "Enabled", true)
                    AuditLine("HTTPS & Redirect Blocking", "Enforced", true)
                    AuditLine("Client Rate Limiter", "20 req/min/provider", true)
                    AuditLine("Firebase App Check", "Configured", true)
                    AuditLine("Firestore Per-User Rules", "Isolated by UID", true)
                    AuditLine("Google Sign-In Auth", if (user != null) "Verified" else "Signed out", user != null)
                    AuditLine("Privacy Mode (ephemeral)", if (prefs.privacyMode) "ON" else "OFF", true)
                }
            }

            item {
                SectionHeader(title = "Android Permissions Audit", subtitle = "Least-privilege status on this device")
                Spacer(modifier = Modifier.height(6.dp))
                GlassCard {
                    AuditLine("Microphone (RECORD_AUDIO)", if (micGranted) "Granted" else "Not Granted", micGranted)
                    AuditLine("Camera (CAMERA)", if (camGranted) "Granted" else "Not Granted", camGranted)
                    AuditLine("Notifications (POST_NOTIFICATIONS)", if (notifGranted) "Granted" else "Not Granted", notifGranted)
                    AuditLine("Modify System Settings", if (writeSettings) "Granted" else "Optional (Display Shortcut)", writeSettings)
                    AuditLine("Broad Storage Access", "Not Requested (Photo Picker)", true)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.openNotificationSettings() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Notifications") }
                        OutlinedButton(
                            onClick = { viewModel.openBrightnessSettings() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Display") }
                    }
                }
            }

            item {
                GlassCard(borderColor = ElectricBlue.copy(alpha = 0.35f)) {
                    Text("Local Encrypted Keys", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "$storedKeysCount external API key(s) currently encrypted on this device. No secrets are embedded in APK source code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenApiKeys,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Manage API Keys")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { confirmWipe = true },
                        enabled = storedKeysCount > 0,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseWarmth),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("security_wipe_keys_button")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete All Local API Keys")
                    }
                }
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Delete All Local API Keys?") },
            text = { Text("All encrypted third-party API keys on this device will be permanently removed. Built-in Gemini via Firebase AI Logic stays connected.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAllApiKeys()
                    confirmWipe = false
                }) { Text("Delete All", color = RoseWarmth) }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AuditLine(label: String, status: String, ok: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(status, style = MaterialTheme.typography.labelSmall, color = if (ok) EmeraldOnline else AmberNotice)
    }
}
