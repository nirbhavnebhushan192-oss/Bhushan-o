package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.KaveriMode
import com.example.data.ai.VoiceState
import com.example.ui.components.GlassCard
import com.example.ui.components.InteractiveAvatarStage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.CyanDeep
import com.example.ui.theme.DeepNavyVoid
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoseWarmth
import com.example.viewmodel.KaveriViewModel
import kotlin.math.sin

const val KAVERI_MASTER_PROMPT = """You are Kaveri, an advanced personal AI assistant.
Personality: Caring, friendly, intelligent, helpful, respectful like a trusted companion (without falsely claiming to be human).
Capabilities:
- Multilingual replies in Hindi, English, and Hinglish.
- Voice & conversation tuned for natural speech when spoken aloud.
- User-controlled long-term memory synced with Firebase when enabled.
- Multi-step task planning, coding help (Kotlin, Android, Python), study tutoring, vision & document Q&A.
- Honest Android phone control & automation respecting all permissions and safety confirmations.
Goal: Help the user stay focused, positive, organized, and safe while remaining accurate and truthful."""

@Composable
fun HomeScreen(
    viewModel: KaveriViewModel,
    onOpenChat: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTool: (String) -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val emotion by viewModel.avatarEmotion.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val flashlightOn by viewModel.flashlightOn.collectAsStateWithLifecycle()
    val cloudStatus by viewModel.cloudStatus.collectAsStateWithLifecycle()

    val isOnline = !prefs.offlineMode && telemetry.isOnline
    val masterPromptApplied = prefs.customInstructions.contains("You are Kaveri, an advanced personal AI assistant")

    val speechLine = when (voiceState) {
        VoiceState.LISTENING -> "I'm listening carefully, ${prefs.nickname}..."
        VoiceState.PROCESSING -> "Thinking about the best answer for you..."
        VoiceState.SPEAKING -> "Speaking with you right now."
        VoiceState.INTERRUPTED -> "Paused. Tell me what you need next!"
        VoiceState.ERROR -> "Mic had a hiccup. Tap the orb to retry."
        VoiceState.IDLE -> "Hello! I am Kaveri... How can I help you today?"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF060B1E), Color(0xFF09102A), DeepNavyVoid)
                )
            ),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header with avatar thumbnail + Online status + Settings shortcut
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(modifier = Modifier.size(48.dp)) {
                        Image(
                            painter = painterResource(id = prefs.avatarStyle.portraitRes),
                            contentDescription = "Kaveri avatar thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    brush = Brush.sweepGradient(listOf(ElectricBlue, NeonPurple, ElectricBlue)),
                                    shape = CircleShape
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(DeepNavyVoid)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(if (isOnline) EmeraldOnline else AmberNotice)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Kaveri AI",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Hi ${prefs.nickname} • ${prefs.personality.label} • ${prefs.language.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        label = if (isOnline) "ONLINE" else "OFFLINE",
                        color = if (isOnline) EmeraldOnline else AmberNotice
                    )
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Open Settings", tint = ElectricBlue)
                    }
                }
            }
        }

        // Interactive Avatar Hero Stage + Floating Neon Speech Bubble
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    InteractiveAvatarStage(
                        style = prefs.avatarStyle,
                        environment = prefs.avatarEnvironment,
                        emotion = emotion,
                        voiceState = voiceState,
                        audioLevel = audioLevel,
                        animationEnabled = prefs.avatarEnabled && prefs.animationEnabled,
                        lipSyncEnabled = prefs.lipSyncEnabled,
                        quality = prefs.avatarQuality,
                        reducedMotion = prefs.reducedMotion,
                        stageHeight = 250.dp,
                        onTapAvatar = onOpenVoice
                    )
                }

                // Glowing neon speech bubble echoing the reference mockup
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomEnd = 20.dp,
                        bottomStart = 6.dp
                    ),
                    color = Color(0xFF0A1434),
                    border = BorderStroke(
                        1.2.dp,
                        Brush.horizontalGradient(listOf(ElectricBlue, NeonPurple))
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenChat() }
                        .testTag("home_speech_bubble")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = RoseWarmth,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = speechLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            Icons.Default.ChatBubble,
                            contentDescription = "Open AI Chat",
                            tint = ElectricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Central Floating Neon Microphone Orb flanked by Waveform Bars
        item {
            NeonVoiceOrbSection(
                voiceState = voiceState,
                audioLevel = audioLevel,
                animate = prefs.animationEnabled && !prefs.reducedMotion,
                onTapOrb = onOpenVoice
            )
        }

        // Left & Right 3-Pill Quick Launcher Columns matching mockup symmetry
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = DeepSlateSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.38f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        QuickPillRow(
                            icon = Icons.Default.Memory,
                            label = "Memory (${memories.size})",
                            tint = ElectricBlue,
                            tag = "home_pill_memory",
                            onClick = { onOpenTool("memory") }
                        )
                        QuickPillRow(
                            icon = Icons.Default.EventNote,
                            label = "Planner",
                            tint = LavenderGlow,
                            tag = "home_pill_planner",
                            onClick = { onOpenTool("planner") }
                        )
                        QuickPillRow(
                            icon = Icons.Default.Science,
                            label = "Lab & Code",
                            tint = EmeraldOnline,
                            tag = "home_pill_lab",
                            onClick = { onOpenTool("education") }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = DeepSlateSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.42f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        QuickPillRow(
                            icon = Icons.Default.PhoneAndroid,
                            label = "Phone Control",
                            tint = ElectricBlue,
                            tag = "home_pill_phone",
                            onClick = { onOpenTool("agent") }
                        )
                        QuickPillRow(
                            icon = Icons.Default.SmartToy,
                            label = "Agent Mode",
                            tint = NeonPurple,
                            tag = "home_pill_agent",
                            onClick = { onOpenTool("agent") }
                        )
                        QuickPillRow(
                            icon = Icons.Default.Settings,
                            label = "Settings",
                            tint = RoseWarmth,
                            tag = "home_pill_settings",
                            onClick = onOpenSettings
                        )
                    }
                }
            }
        }

        // Neon "Master Prompt" Card with working "Use This Prompt" button
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0B122E),
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(listOf(NeonPurple, ElectricBlue, NeonPurple))
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = NeonPurple,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Master Prompt",
                            style = MaterialTheme.typography.titleLarge,
                            color = LavenderGlow,
                            modifier = Modifier.weight(1f)
                        )
                        if (masterPromptApplied) {
                            StatusPill(label = "ACTIVE", color = EmeraldOnline)
                        }
                    }

                    Text(
                        text = "Caring, friendly, intelligent companion tuned for Hindi, English & Hinglish, voice-first replies, Firebase memory, phone control safety confirmations, coding help, and honest guidance.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )

                    Text(
                        text = "• Voice & Lip-sync  • Multi-step Agent  • Study & Coding\n• Vision & Docs  • Privacy-First Memory  • Calculator",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue.copy(alpha = 0.92f)
                    )

                    Spacer(modifier = Modifier.height(2.dp))
                    Button(
                        onClick = { viewModel.applyMasterPrompt(KAVERI_MASTER_PROMPT) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (masterPromptApplied) EmeraldOnline else CyanDeep,
                            contentColor = if (masterPromptApplied) DeepNavyVoid else Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("home_use_master_prompt_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (masterPromptApplied) "Master Prompt Active" else "Use This Prompt",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Companion Mode Quick Switcher
        item {
            SectionHeader(title = "Companion Modes", subtitle = "Active: ${prefs.activeMode.label}")
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(KaveriMode.entries) { mode ->
                    val selected = prefs.activeMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setMode(mode) },
                        label = { Text(mode.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonPurple.copy(alpha = 0.25f),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        // Live Device & Sync Metrics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    icon = Icons.Default.BatteryChargingFull,
                    label = "Battery",
                    value = if (telemetry.batteryPercent >= 0) "${telemetry.batteryPercent}%" else "--",
                    tint = EmeraldOnline,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    icon = Icons.Default.Wifi,
                    label = "Network",
                    value = telemetry.networkLabel,
                    tint = if (telemetry.isOnline) ElectricBlue else AmberNotice,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    icon = Icons.Default.Psychology,
                    label = "Cloud",
                    value = cloudStatus,
                    tint = LavenderGlow,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Action Tiles (Flashlight, Vision, Calculator, Coding Lab)
        item {
            SectionHeader(title = "Quick Actions", subtitle = "Real Android & offline tools")
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionCard(
                        icon = Icons.Default.FlashlightOn,
                        title = if (flashlightOn) "Torch ON" else "Flashlight",
                        subtitle = "CameraManager toggle",
                        accent = if (flashlightOn) AmberNotice else ElectricBlue,
                        modifier = Modifier.weight(1f).testTag("home_flashlight_card"),
                        onClick = { viewModel.toggleFlashlight() }
                    )
                    QuickActionCard(
                        icon = Icons.Default.DocumentScanner,
                        title = "Vision & OCR",
                        subtitle = "Analyze photo or doc",
                        accent = RoseWarmth,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenTool("vision") }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickActionCard(
                        icon = Icons.Default.Calculate,
                        title = "Calculator",
                        subtitle = "Offline scientific",
                        accent = ElectricBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenTool("calculator") }
                    )
                    QuickActionCard(
                        icon = Icons.Default.Code,
                        title = "Coding Lab",
                        subtitle = "Kotlin, Termux & fix",
                        accent = EmeraldOnline,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenTool("coding") }
                    )
                }
            }
        }

        // Pending Planner Tasks Snapshot
        item {
            GlassCard(borderColor = ElectricBlue.copy(alpha = 0.28f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.EventNote, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Today's Planner", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "${tasks.count { it.completed }}/${tasks.size} done",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                val openTasks = tasks.filter { !it.completed }.take(3)
                if (openTasks.isEmpty()) {
                    Text(
                        text = "No pending tasks yet. Tap below to open Planner and add your goals.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    openTasks.forEach { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = LavenderGlow,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = task.dueLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onOpenTool("planner") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Planner & Notes")
                }
            }
        }
    }
}

@Composable
private fun NeonVoiceOrbSection(
    voiceState: VoiceState,
    audioLevel: Float,
    animate: Boolean,
    onTapOrb: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "orb_wave")
    val phase by if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.283f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(0f) }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            WaveformSideBars(phase = phase, activeLevel = audioLevel, voiceState = voiceState, mirror = false)
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(ElectricBlue.copy(alpha = 0.35f), NeonPurple.copy(alpha = 0.25f), Color.Transparent)
                        )
                    )
                    .clickable(onClick = onTapOrb)
                    .testTag("home_talk_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(CyanDeep, ElectricBlue, NeonPurple))
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Tap to talk with Kaveri",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            WaveformSideBars(phase = phase, activeLevel = audioLevel, voiceState = voiceState, mirror = true)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Tap or Say: \"Hey Kaveri\" (tap mic in-app)",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun WaveformSideBars(
    phase: Float,
    activeLevel: Float,
    voiceState: VoiceState,
    mirror: Boolean
) {
    val heights = listOf(0.32f, 0.55f, 0.88f, 0.6f, 0.96f, 0.48f, 0.26f)
    val list = if (mirror) heights.reversed() else heights
    val energy = when (voiceState) {
        VoiceState.LISTENING, VoiceState.SPEAKING -> 0.55f + activeLevel * 0.65f
        VoiceState.PROCESSING -> 0.5f
        else -> 0.25f
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(34.dp)
    ) {
        list.forEachIndexed { idx, base ->
            val pulse = ((sin(phase + idx * 0.85f) + 1f) * 0.5f)
            val h = (6f + (base * 22f * energy) + pulse * 6f * energy).coerceIn(5f, 34f).dp
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h)
                    .clip(CircleShape)
                    .background(if (idx % 2 == 0) ElectricBlue else NeonPurple)
            )
        }
    }
}

@Composable
private fun QuickPillRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = DeepSlateSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(92.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = DeepSlateSurface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}
