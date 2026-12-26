package com.example.ui.screens

import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.DeepNavyVoid
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoseWarmth
import com.example.viewmodel.AgentPlanState
import com.example.viewmodel.KaveriViewModel

private data class PendingActionConfirmation(
    val title: String,
    val message: String,
    val onConfirm: () -> Unit
)

@Composable
fun AgentAndPhoneScreen(
    viewModel: KaveriViewModel,
    onBack: () -> Unit
) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val flashlightOn by viewModel.flashlightOn.collectAsStateWithLifecycle()
    val lastResult by viewModel.lastAgentResult.collectAsStateWithLifecycle()
    val logs by viewModel.agentLogs.collectAsStateWithLifecycle()
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    val mediaVol by viewModel.mediaVolume.collectAsStateWithLifecycle()
    val ringVol by viewModel.ringVolume.collectAsStateWithLifecycle()
    val alarmVol by viewModel.alarmVolume.collectAsStateWithLifecycle()
    val termuxInstalled by viewModel.termuxInstalled.collectAsStateWithLifecycle()
    val agentPlan by viewModel.agentPlanState.collectAsStateWithLifecycle()

    var commandText by remember { mutableStateOf("") }
    var agentGoal by remember { mutableStateOf("") }
    var pendingConfirm by remember { mutableStateOf<PendingActionConfirmation?>(null) }

    if (pendingConfirm != null) {
        val req = pendingConfirm!!
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            title = { Text(req.title) },
            text = { Text(req.message) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirm = null
                        req.onConfirm()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = DeepNavyVoid)
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) {
                    Text("Cancel")
                }
            }
        )
    }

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
            Text("AI Agent & Phone Control", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = { viewModel.refreshDeviceInfo() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh device telemetry")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Multi-step AI Agent Task Planner with Cancel button
            item {
                GlassCard(borderColor = NeonPurple.copy(alpha = 0.52f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SmartToy, contentDescription = null, tint = NeonPurple)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Multi-Step AI Agent Planner", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (agentPlan is AgentPlanState.Planning) {
                            StatusPill(label = "RUNNING", color = ElectricBlue)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Break complex tasks into checkable steps using Gemini. Cancel anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = agentGoal,
                        onValueChange = { agentGoal = it },
                        placeholder = { Text("e.g. Prepare my phone for a 2-hour study session") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agent_goal_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.startAgentPlan(agentGoal) },
                            enabled = agentGoal.isNotBlank() && agentPlan !is AgentPlanState.Planning,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("agent_plan_button")
                        ) {
                            Text("Plan Steps")
                        }
                        if (agentPlan is AgentPlanState.Planning || agentPlan is AgentPlanState.Ready) {
                            OutlinedButton(
                                onClick = { viewModel.cancelAgentPlan() },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, RoseWarmth.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("agent_cancel_button")
                            ) {
                                Icon(Icons.Default.Cancel, contentDescription = "Cancel task", tint = RoseWarmth, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cancel", color = RoseWarmth)
                            }
                        }
                    }

                    when (val state = agentPlan) {
                        AgentPlanState.Idle -> Unit
                        is AgentPlanState.Planning -> {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ElectricBlue, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Planning steps for \"${state.goal}\"...", style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
                            }
                            if (state.partial.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(state.partial, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        is AgentPlanState.Ready -> {
                            Spacer(modifier = Modifier.height(10.dp))
                            val completed = state.steps.count { it.done }
                            Text(
                                "Progress: $completed/${state.steps.size} steps checked",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldOnline
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            state.steps.forEach { step ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.toggleAgentStepDone(step.index) }
                                        .padding(vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (step.done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = if (step.done) "Completed" else "Pending",
                                        tint = if (step.done) EmeraldOnline else ElectricBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${step.index}. ${step.text}",
                                        style = MaterialTheme.typography.bodySmall,
                                        textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (step.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        is AgentPlanState.Cancelled -> {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Cancelled plan for \"${state.goal}\".", style = MaterialTheme.typography.bodySmall, color = AmberNotice)
                        }
                        is AgentPlanState.Error -> {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(state.message, style = MaterialTheme.typography.bodySmall, color = RoseWarmth)
                        }
                    }
                }
            }

            // Direct CommandRouter Console
            item {
                GlassCard {
                    Text("CommandRouter Console", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Try: 'turn on flashlight', 'volume 40', 'mute', 'open wifi', 'battery status', 'set alarm 7:30', or 'open termux'.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = commandText,
                            onValueChange = { commandText = it },
                            placeholder = { Text("Enter agent command...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("agent_command_input")
                        )
                        Button(
                            onClick = {
                                if (commandText.isNotBlank()) {
                                    viewModel.runAgentCommand(commandText)
                                    commandText = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = DeepNavyVoid),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("agent_execute_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Run command")
                        }
                    }

                    if (lastResult != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        StatusPill(
                            label = if (lastResult!!.succeeded) "SUCCESS: ${lastResult!!.actionTitle}" else lastResult!!.actionTitle,
                            color = if (lastResult!!.succeeded) EmeraldOnline else AmberNotice
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(lastResult!!.detail, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // Real Volume Controls (with DND safety & max-volume confirmation)
            item {
                GlassCard(borderColor = ElectricBlue.copy(alpha = 0.35f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Volume Controls (AudioManager)", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Real Android audio stream controls. Ring/Alarm may be restricted by Do Not Disturb.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Media: $mediaVol%", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = mediaVol.toFloat(),
                        onValueChange = { pct ->
                            val target = pct.toInt()
                            if (target >= 95 && mediaVol < 95) {
                                pendingConfirm = PendingActionConfirmation(
                                    title = "Set Max Media Volume?",
                                    message = "Confirm setting Media volume to $target%.",
                                    onConfirm = { viewModel.setStreamVolume(AudioManager.STREAM_MUSIC, target, "Media") }
                                )
                            } else {
                                viewModel.setStreamVolume(AudioManager.STREAM_MUSIC, target, "Media")
                            }
                        },
                        valueRange = 0f..100f
                    )
                    Text("Ring: $ringVol%", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = ringVol.toFloat(),
                        onValueChange = { viewModel.setStreamVolume(AudioManager.STREAM_RING, it.toInt(), "Ring") },
                        valueRange = 0f..100f
                    )
                    Text("Alarm: $alarmVol%", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = alarmVol.toFloat(),
                        onValueChange = { viewModel.setStreamVolume(AudioManager.STREAM_ALARM, it.toInt(), "Alarm") },
                        valueRange = 0f..100f
                    )
                }
            }

            // Termux Integration Card
            item {
                GlassCard(borderColor = if (termuxInstalled) EmeraldOnline.copy(alpha = 0.45f) else GlassBorder) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Terminal, contentDescription = null, tint = if (termuxInstalled) EmeraldOnline else AmberNotice)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Termux Handoff", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusPill(
                            label = if (termuxInstalled) "INSTALLED" else "NOT FOUND",
                            color = if (termuxInstalled) EmeraldOnline else AmberNotice
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        if (termuxInstalled) "Launch Termux with explicit confirmation (Android does not allow silent shell injection)."
                        else "Termux (com.termux) is not installed on this device. Install it from F-Droid if you want shell handoff.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (termuxInstalled) {
                                pendingConfirm = PendingActionConfirmation(
                                    title = "Launch Termux?",
                                    message = "Kaveri will switch focus to Termux so you can run commands yourself.",
                                    onConfirm = { viewModel.openTermux() }
                                )
                            } else {
                                viewModel.openTermux()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("agent_termux_button")
                    ) {
                        Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (termuxInstalled) "Launch Termux" else "Check Termux Status")
                    }
                }
            }

            // Live device telemetry
            item {
                GlassCard {
                    Text("Real Device Telemetry", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("${telemetry.modelName} • ${telemetry.androidVersion}", style = MaterialTheme.typography.bodySmall, color = CyanPulse)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Battery: ${if (telemetry.batteryPercent >= 0) "${telemetry.batteryPercent}%" else "--"} ${if (telemetry.isCharging) "(Charging)" else ""}", style = MaterialTheme.typography.bodySmall)
                        Text("Net: ${telemetry.networkLabel}", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("RAM: ${telemetry.ramUsedMb}/${telemetry.ramTotalMb} MB", style = MaterialTheme.typography.bodySmall)
                        Text("Free Storage: ${"%.1f".format(telemetry.freeStorageGb)} GB", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // Hardware & System Intents
            item {
                SectionHeader(title = "Phone Controls", subtitle = "Uses official Android APIs & Intents")
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.toggleFlashlight() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (flashlightOn) AmberNotice else CyanPulse,
                                contentColor = DeepNavyVoid
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Icon(if (flashlightOn) Icons.Default.FlashlightOff else Icons.Default.FlashlightOn, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (flashlightOn) "Torch OFF" else "Torch ON")
                        }
                        OutlinedButton(
                            onClick = { viewModel.setQuickAlarm(7, 30, "Kaveri Morning Alarm") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Alarm 7:30")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.launchSystemSetting(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Wi-Fi")
                        }
                        OutlinedButton(
                            onClick = { viewModel.launchSystemSetting(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("BT")
                        }
                        OutlinedButton(
                            onClick = { viewModel.launchSystemSetting(Settings.ACTION_LOCATION_SOURCE_SETTINGS, "Location") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("GPS")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.launchSystemSetting(Settings.ACTION_SETTINGS, "Settings") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Settings")
                        }
                        OutlinedButton(
                            onClick = { viewModel.runAgentCommand("open camera") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Camera")
                        }
                        OutlinedButton(
                            onClick = { viewModel.launchSystemSetting(Intent.ACTION_POWER_USAGE_SUMMARY, "Battery") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Battery")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.openBrightnessSettings() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Brightness & Display", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.openNotificationSettings() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Notifications", maxLines = 1)
                        }
                    }
                }
            }

            // Launch installed apps (with confirmation dialog)
            if (apps.isNotEmpty()) {
                item {
                    SectionHeader(title = "Installed Apps (${apps.size})", subtitle = "Confirmed launch via PackageManager")
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(apps, key = { it.packageName }) { app ->
                            OutlinedButton(
                                onClick = {
                                    pendingConfirm = PendingActionConfirmation(
                                        title = "Open ${app.label}?",
                                        message = "Leave Kaveri AI and open ${app.label}?",
                                        onConfirm = { viewModel.launchApp(app) }
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(app.label, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Execution History
            item {
                SectionHeader(
                    title = "Execution Log (${logs.size})",
                    trailing = {
                        if (logs.isNotEmpty()) {
                            IconButton(onClick = { viewModel.clearAgentLogs() }) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear logs")
                            }
                        }
                    }
                )
            }

            items(logs.take(15), key = { it.id }) { log ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(log.command, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(
                                log.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (log.status == "SUCCESS") EmeraldOnline else LavenderGlow
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(log.resultDetail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
