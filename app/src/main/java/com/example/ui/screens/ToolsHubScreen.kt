package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.RoseWarmth

private data class ToolEntry(
    val route: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val color: Color
)

@Composable
fun ToolsHubScreen(
    onOpenTool: (String) -> Unit
) {
    val entries = listOf(
        ToolEntry("companion", "Girlfriend Companion", "Warm, playful, boundary-safe AI companion in Hindi/English/Hinglish", "LIVE", Icons.Default.Favorite, RoseWarmth),
        ToolEntry("agent", "AI Agent & Phone Control", "JARVIS CommandRouter, volume, brightness, flashlight, alarms & Termux", "LIVE", Icons.Default.SmartToy, CyanPulse),
        ToolEntry("hacking", "Ethical Hacking Lab", "Linux/Kali concepts, networking, OWASP checklist & defensive reports", "SAFE", Icons.Default.Shield, EmeraldOnline),
        ToolEntry("coding", "Coding Lab", "Kotlin, Java, Python, XML, Termux commands & debugging", "LIVE", Icons.Default.Code, EmeraldOnline),
        ToolEntry("apikeys", "API Key Manager (14)", "Keystore-encrypted keys, real HTTP health checks & fallback routing", "SEC", Icons.Default.Key, LavenderGlow),
        ToolEntry("security", "Security Center", "Keystore audit, HTTPS guards, permissions & wipe-all-keys", "SEC", Icons.Default.Security, EmeraldOnline),
        ToolEntry("vision", "Camera Vision & OCR", "Pick photos or capture camera shots for Gemini multimodal analysis", "LIVE", Icons.Default.Visibility, RoseWarmth),
        ToolEntry("documents", "Document AI", "Read local TXT/Markdown/CSV files via SAF, summarize & Q&A", "LIVE", Icons.Default.Description, AmberNotice),
        ToolEntry("memory", "Memory Manager", "User-controlled memories with search, edit, delete, sync & export", "SYNC", Icons.Default.Memory, LavenderGlow),
        ToolEntry("planner", "Planner, Habits & Notes", "Daily tasks, streaks, voice/text notes & Firestore cloud sync", "SYNC", Icons.Default.EventNote, EmeraldOnline),
        ToolEntry("education", "Education Center", "Personal AI Tutor + structured JSON multiple-choice quizzes", "LIVE", Icons.Default.School, CyanPulse),
        ToolEntry("calculator", "Scientific Calculator", "Offline safe parser with trig, powers, sqrt & history", "OFFLINE", Icons.Default.Calculate, CyanPulse),
        ToolEntry("translator", "Translator Mode", "Instant Hindi, English & Hinglish translation in Chat", "LIVE", Icons.Default.Translate, LavenderGlow),
        ToolEntry("research", "Web Research Brief", "Structured research briefs with honest citation caveats & search links", "LIVE", Icons.Default.Public, LavenderGlow),
        ToolEntry("entertainment", "Entertainment Studio", "Original stories, jokes, interactive games & motivational boosts", "LIVE", Icons.Default.MovieFilter, RoseWarmth),
        ToolEntry("travel", "Travel & Maps Handoff", "AI trip itineraries & one-tap Google Maps navigation handoff", "LIVE", Icons.Default.FlightTakeoff, AmberNotice),
        ToolEntry("automation", "Automation Rules", "Custom rule triggers & one-tap CommandRouter execution", "SYNC", Icons.Default.AutoFixHigh, CyanPulse),
        ToolEntry("smarthome", "Smart Home Hub", "Integration readiness status for Google Home & Matter", "INFO", Icons.Default.Home, LavenderGlow)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 6.dp)) {
                Text("Kaveri Tools & Modules", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Every module connects to real Android APIs, Room, Firestore, or Gemini",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(entries, key = { it.route }) { entry ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenTool(entry.route) }
                    .testTag("tool_${entry.route}"),
                shape = RoundedCornerShape(18.dp),
                color = DeepSlateSurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = entry.color.copy(alpha = 0.16f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(entry.icon, contentDescription = entry.title, tint = entry.color, modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = entry.color.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = entry.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = entry.color,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = entry.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
