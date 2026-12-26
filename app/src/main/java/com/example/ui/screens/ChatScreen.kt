package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.KaveriMode
import com.example.data.ai.MemoryCategory
import com.example.data.ai.VoiceState
import com.example.data.local.ChatMessageEntity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.ObsidianNight
import com.example.viewmodel.KaveriViewModel

@Composable
fun ChatScreen(
    viewModel: KaveriViewModel,
    onOpenVoice: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(messages.size, streamingReply.length) {
        val target = messages.size + if (streamingReply.isNotBlank()) 1 else 0
        if (target > 0) listState.animateScrollToItem(target - 1)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header bar
        Surface(
            color = DeepSlateSurface.copy(alpha = 0.92f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kaveri Chat", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${prefs.personality.label} • ${prefs.activeMode.label} • ${prefs.language.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (prefs.privacyMode) {
                        StatusPill("PRIVATE", LavenderGlow)
                    }
                    IconButton(
                        onClick = { viewModel.clearChatHistory() },
                        modifier = Modifier.testTag("chat_clear_button")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear chat history")
                    }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    items(KaveriMode.entries) { mode ->
                        FilterChip(
                            selected = prefs.activeMode == mode,
                            onClick = { viewModel.setMode(mode) },
                            label = { Text(mode.shortLabel) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
        }

        if (chatError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = chatError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.dismissChatError() }) {
                        Icon(Icons.Default.Stop, contentDescription = "Dismiss error", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && streamingReply.isBlank()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Default.Mic,
                        title = "Start a conversation with Kaveri",
                        description = "Ask in English, Hindi, or Hinglish—coding help, study plans, writing drafts, or try 'Hey Kaveri, turn on flashlight'."
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    val suggestions = listOf(
                        "Plan my study schedule for Android Kotlin",
                        "Hinglish mein mujhe Coroutines explain karo",
                        "Hey Kaveri, battery status batao",
                        "Write a polite follow-up email draft"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        suggestions.forEach { prompt ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedGlass,
                                border = BorderStroke(1.dp, GlassBorder),
                                onClick = { viewModel.sendChatMessage(prompt) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CyanPulse,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                                )
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    onCopy = { clipboard.setText(AnnotatedString(msg.text)) },
                    onSpeak = { viewModel.speakText(msg.text) },
                    onSaveMemory = {
                        viewModel.saveMemory(
                            title = msg.text.take(40).ifBlank { "Saved reply" },
                            content = msg.text,
                            category = MemoryCategory.NOTE.name
                        )
                    },
                    onShare = { viewModel.shareText("Kaveri AI", msg.text) }
                )
            }

            if (isGenerating) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ElevatedGlass,
                        border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.4f)),
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (streamingReply.isBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = CyanPulse,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Kaveri is thinking...", style = MaterialTheme.typography.bodySmall)
                                }
                            } else {
                                Text(
                                    text = streamingReply,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Composer bar
        Surface(
            color = DeepSlateSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        if (voiceState == VoiceState.SPEAKING) viewModel.stopVoiceOrSpeech()
                        else onOpenVoice()
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(LavenderGlow.copy(alpha = 0.16f))
                        .testTag("chat_mic_button")
                ) {
                    Icon(
                        imageVector = if (voiceState == VoiceState.SPEAKING) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = if (voiceState == VoiceState.SPEAKING) "Stop speaking" else "Open voice assistant",
                        tint = LavenderGlow
                    )
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Ask Kaveri anything...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field")
                )

                IconButton(
                    onClick = {
                        val toSend = input.trim()
                        if (toSend.isNotEmpty()) {
                            input = ""
                            viewModel.sendChatMessage(toSend)
                        }
                    },
                    enabled = input.isNotBlank() && !isGenerating,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (input.isNotBlank() && !isGenerating) CyanPulse else ElevatedGlass)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = if (input.isNotBlank() && !isGenerating) ObsidianNight else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageEntity,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onSaveMemory: () -> Unit,
    onShare: () -> Unit
) {
    val isUser = message.isUser
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) CyanPulse.copy(alpha = 0.2f) else ElevatedGlass,
            border = BorderStroke(1.dp, if (isUser) CyanPulse.copy(alpha = 0.45f) else GlassBorder),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = if (isUser) "You" else "Kaveri • ${message.emotion.lowercase().replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUser) CyanPulse else LavenderGlow
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!isUser) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onSpeak) {
                            Icon(Icons.Default.VolumeUp, contentDescription = "Speak reply", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onCopy) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy reply", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onSaveMemory) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = "Save to memory", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onShare) {
                            Icon(Icons.Default.Share, contentDescription = "Share reply", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
