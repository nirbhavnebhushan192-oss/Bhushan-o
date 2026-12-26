package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.AvatarEmotion
import com.example.data.ai.AvatarEnvironment
import com.example.data.ai.AvatarStyle
import com.example.data.ai.CompanionLanguage
import com.example.data.ai.VoiceState
import com.example.ui.components.GlassCard
import com.example.ui.components.InteractiveAvatarStage
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoseWarmth
import com.example.viewmodel.KaveriViewModel

@Composable
fun VoiceAvatarScreen(viewModel: KaveriViewModel) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val transcript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val emotion by viewModel.avatarEmotion.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            viewModel.startVoiceTurn()
        }
    }

    val lastReply = messages.lastOrNull { !it.isUser }?.text

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("Voice & Companion Stage", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Real-time Android SpeechRecognizer & TextToSpeech lip-sync visualizer",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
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
                stageHeight = 360.dp,
                onTapAvatar = {
                    val next = AvatarEmotion.entries[(emotion.ordinal + 1) % AvatarEmotion.entries.size]
                    viewModel.setEmotion(next)
                }
            )
        }

        // Language picker
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompanionLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = prefs.language == lang,
                        onClick = { viewModel.setLanguage(lang) },
                        label = { Text(lang.label) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    )
                }
            }
        }

        // Mic / Stop controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        when {
                            voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING ->
                                viewModel.stopVoiceOrSpeech()
                            !hasMicPermission ->
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            else ->
                                viewModel.startVoiceTurn()
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING) RoseWarmth else CyanPulse,
                        contentColor = ObsidianNight
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("voice_mic_button")
                ) {
                    Icon(
                        imageVector = if (voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Voice toggle",
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (voiceState) {
                            VoiceState.LISTENING -> "Stop Listening"
                            VoiceState.SPEAKING -> "Interrupt Speech"
                            VoiceState.PROCESSING -> "Thinking..."
                            else -> if (hasMicPermission) "Tap to Talk" else "Enable Mic & Talk"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!lastReply.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { viewModel.speakText(lastReply) },
                        shape = CircleShape,
                        modifier = Modifier.height(58.dp)
                    ) {
                        Text("Replay")
                    }
                }
            }
        }

        // Transcript / Latest Reply / Error
        if (!voiceError.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = voiceError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        item {
            GlassCard {
                Text("Live Transcript", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = transcript.ifBlank { "Tap the microphone and speak in Hindi, English, or Hinglish." },
                    style = MaterialTheme.typography.bodyLarge
                )
                if (!lastReply.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Kaveri's Last Reply", style = MaterialTheme.typography.labelSmall, color = LavenderGlow)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = lastReply, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Avatar Customization
        item {
            SectionHeader(title = "Customize Avatar", subtitle = "Switch companion look, mood & room")
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AvatarStyle.entries) { style ->
                    FilterChip(
                        selected = prefs.avatarStyle == style,
                        onClick = { viewModel.setAvatarStyle(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AvatarEnvironment.entries) { env ->
                    FilterChip(
                        selected = prefs.avatarEnvironment == env,
                        onClick = { viewModel.setAvatarEnvironment(env) },
                        label = { Text(env.label) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AvatarEmotion.entries) { emo ->
                    FilterChip(
                        selected = emotion == emo,
                        onClick = { viewModel.setEmotion(emo) },
                        label = { Text(emo.label) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        // Voice Speed & Pitch
        item {
            GlassCard {
                Text("Voice Tuning", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Speech Rate: ${"%.2f".format(prefs.voiceSpeed)}x", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = prefs.voiceSpeed,
                    onValueChange = { rate -> viewModel.updatePreferences { it.copy(voiceSpeed = rate) } },
                    valueRange = 0.6f..1.6f
                )
                Text("Pitch: ${"%.2f".format(prefs.voicePitch)}", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = prefs.voicePitch,
                    onValueChange = { pitch -> viewModel.updatePreferences { it.copy(voicePitch = pitch) } },
                    valueRange = 0.7f..1.5f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-speak replies in chat", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = prefs.autoSpeakReplies,
                        onCheckedChange = { checked -> viewModel.updatePreferences { it.copy(autoSpeakReplies = checked) } }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lip-sync equalizer animation", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = prefs.lipSyncEnabled,
                        onCheckedChange = { checked -> viewModel.updatePreferences { it.copy(lipSyncEnabled = checked) } }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Continuous follow-up listening", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Re-opens mic after Kaveri finishes speaking while in-app.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.continuousConversation,
                        onCheckedChange = { checked -> viewModel.updatePreferences { it.copy(continuousConversation = checked) } }
                    )
                }
            }
        }

        // Honest 3D Model / Wake Word status notice
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = CyanPulse, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("3D Rig & Wake Word Status", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap-to-talk and optional in-app follow-up loops work natively via Android SpeechRecognizer. Always-on 'Hey Kaveri' wake-word detection is not bundled because native engines require separate licensing and a foreground service (and Android 13 does not allow unrestricted listening after force-stop). No rigged .glb/.gltf 3D avatar file is bundled in assets/models/, so this stage runs the interactive touch-tilt 2D holographic fallback with breathing and TTS-synced waveform animation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
