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
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.AvatarEmotion
import com.example.data.ai.CompanionLanguage
import com.example.data.ai.KaveriMode
import com.example.data.ai.KaveriPersonality
import com.example.data.ai.MemoryCategory
import com.example.ui.components.GlassCard
import com.example.ui.components.InteractiveAvatarStage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeepNavyVoid
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoseWarmth
import com.example.viewmodel.KaveriViewModel

@Composable
fun CompanionScreen(
    viewModel: KaveriViewModel,
    onOpenChat: () -> Unit,
    onBack: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val emotion by viewModel.avatarEmotion.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()

    var preferenceText by remember { mutableStateOf("") }

    val moodPresets = listOf(
        Triple("Warm & Caring", AvatarEmotion.CARING, KaveriPersonality.CARING),
        Triple("Affectionate", AvatarEmotion.HAPPY, KaveriPersonality.AFFECTIONATE),
        Triple("Playful", AvatarEmotion.EXCITED, KaveriPersonality.FUNNY),
        Triple("Motivating", AvatarEmotion.MOTIVATIONAL, KaveriPersonality.MOTIVATIONAL)
    )

    val starters = listOf(
        "Aaj mera din kaisa raha, sunogi?",
        "I feel stressed — give me calm encouragement.",
        "Tell me something sweet and motivating in Hinglish!",
        "Help me celebrate a small win today."
    )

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
            Text("Companion Studio", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            StatusPill(label = "AI COMPANION", color = RoseWarmth)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                    stageHeight = 250.dp,
                    onTapAvatar = onOpenChat
                )
            }

            // Transparent AI boundary card
            item {
                GlassCard(borderColor = RoseWarmth.copy(alpha = 0.48f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = RoseWarmth, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Healthy Boundaries & AI Identity", style = MaterialTheme.typography.titleMedium, color = RoseWarmth)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "Kaveri is an affectionate, emotionally supportive virtual AI companion—not a real human. She respects your boundaries, avoids manipulation or unhealthy dependency, and never stores private preferences without your action.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Mood & Language
            item {
                SectionHeader(title = "Companion Tone", subtitle = "Active: ${prefs.personality.label} • ${prefs.language.label}")
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(moodPresets) { (label, emo, personality) ->
                        FilterChip(
                            selected = prefs.personality == personality,
                            onClick = {
                                viewModel.setPersonality(personality)
                                viewModel.setEmotion(emo)
                                viewModel.setMode(KaveriMode.COMPANION)
                            },
                            label = { Text(label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            // Conversation continuity & user-approved preference save
            item {
                GlassCard(borderColor = NeonPurple.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Remember approved preferences", style = MaterialTheme.typography.bodyMedium)
                            Text("Uses saved Memory items during companion chat.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.memoryEnabled,
                            onCheckedChange = { v -> viewModel.updatePreferences { it.copy(memoryEnabled = v) } }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = preferenceText,
                        onValueChange = { preferenceText = it },
                        label = { Text("Save a preference (e.g. likes evening lo-fi & chai)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (preferenceText.isNotBlank()) {
                                viewModel.saveMemory(
                                    title = "Companion Preference",
                                    content = preferenceText.trim(),
                                    category = MemoryCategory.PREFERENCE.name,
                                    pinned = true
                                )
                                preferenceText = ""
                            }
                        },
                        enabled = preferenceText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Memory, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save to Approved Memory")
                    }
                }
            }

            // Quick affectionate conversation starters
            item {
                SectionHeader(title = "Start Talking", subtitle = "Opens Chat in Companion Mode")
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    starters.forEach { prompt ->
                        OutlinedButton(
                            onClick = {
                                viewModel.setMode(KaveriMode.COMPANION)
                                viewModel.sendChatMessage(prompt, speakReply = prefs.autoSpeakReplies)
                                onOpenChat()
                            },
                            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = RoseWarmth, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(prompt, color = Color.White, maxLines = 1, modifier = Modifier.weight(1f))
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.setMode(KaveriMode.COMPANION)
                            onOpenChat()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoseWarmth, contentColor = DeepNavyVoid),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("companion_open_chat_button")
                    ) {
                        Icon(Icons.Default.ChatBubble, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Companion Chat")
                    }
                }
            }
        }
    }
}
