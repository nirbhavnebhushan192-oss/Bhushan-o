package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.KaveriMode
import com.example.ui.screens.AgentAndPhoneScreen
import com.example.ui.screens.ApiKeyManagerScreen
import com.example.ui.screens.AutomationScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CompanionScreen
import com.example.ui.screens.EducationCodingScreen
import com.example.ui.screens.EntertainmentScreen
import com.example.ui.screens.HackingModeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemoryManagerScreen
import com.example.ui.screens.PlannerNotesScreen
import com.example.ui.screens.ResearchScreen
import com.example.ui.screens.SecurityCenterScreen
import com.example.ui.screens.SettingsSecurityScreen
import com.example.ui.screens.SmartHomeScreen
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.screens.TravelScreen
import com.example.ui.screens.VisionAndDocsScreen
import com.example.ui.screens.VoiceAvatarScreen
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.NeonPurple
import com.example.viewmodel.KaveriViewModel

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    CHAT("Chat", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chat"),
    VOICE("Avatar", Icons.Filled.Mic, Icons.Outlined.MicNone, "nav_voice"),
    TOOLS("Tools", Icons.Filled.GridView, Icons.Outlined.GridView, "nav_tools"),
    SETTINGS("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_settings")
}

@Composable
fun KaveriAppShell(
    viewModel: KaveriViewModel,
    onSignedOut: () -> Unit
) {
    var activeTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var activeSubRoute by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    // Mandatory BackHandler for custom sub-screen state switching
    BackHandler(enabled = activeSubRoute != null) {
        activeSubRoute = null
    }
    BackHandler(enabled = activeSubRoute == null && activeTab != MainTab.HOME) {
        activeTab = MainTab.HOME
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail && activeSubRoute == null) {
                    NavigationBar(containerColor = DeepSlateSurface) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    activeSubRoute = null
                                    activeTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanPulse,
                                    selectedTextColor = CyanPulse,
                                    indicatorColor = NeonPurple.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = DeepSlateSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab && activeSubRoute == null
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    activeSubRoute = null
                                    activeTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val backToMain: () -> Unit = { activeSubRoute = null }
                    when (activeSubRoute) {
                        "agent" -> AgentAndPhoneScreen(viewModel, backToMain)
                        "vision" -> VisionAndDocsScreen(viewModel, initialTab = 0, onBack = backToMain)
                        "documents" -> VisionAndDocsScreen(viewModel, initialTab = 1, onBack = backToMain)
                        "memory" -> MemoryManagerScreen(viewModel, backToMain)
                        "planner" -> PlannerNotesScreen(viewModel, backToMain)
                        "education" -> EducationCodingScreen(viewModel, initialTab = 0, onBack = backToMain)
                        "coding" -> EducationCodingScreen(viewModel, initialTab = 2, onBack = backToMain)
                        "research" -> ResearchScreen(viewModel, backToMain)
                        "entertainment" -> EntertainmentScreen(viewModel, backToMain)
                        "travel" -> TravelScreen(viewModel, backToMain)
                        "automation" -> AutomationScreen(viewModel, backToMain)
                        "smarthome" -> SmartHomeScreen(backToMain)
                        "calculator" -> CalculatorScreen(viewModel, backToMain)
                        "apikeys" -> ApiKeyManagerScreen(viewModel, backToMain)
                        "companion" -> CompanionScreen(
                            viewModel = viewModel,
                            onOpenChat = {
                                activeSubRoute = null
                                activeTab = MainTab.CHAT
                            },
                            onBack = backToMain
                        )
                        "hacking" -> HackingModeScreen(viewModel, backToMain)
                        "security" -> SecurityCenterScreen(
                            viewModel = viewModel,
                            onOpenApiKeys = { activeSubRoute = "apikeys" },
                            onBack = backToMain
                        )
                        else -> when (activeTab) {
                            MainTab.HOME -> HomeScreen(
                                viewModel = viewModel,
                                onOpenChat = { activeTab = MainTab.CHAT },
                                onOpenVoice = { activeTab = MainTab.VOICE },
                                onOpenSettings = { activeTab = MainTab.SETTINGS },
                                onOpenTool = { route ->
                                    if (route == "translator") {
                                        viewModel.setMode(KaveriMode.TRANSLATOR)
                                        activeSubRoute = null
                                        activeTab = MainTab.CHAT
                                    } else {
                                        activeSubRoute = route
                                    }
                                }
                            )
                            MainTab.CHAT -> ChatScreen(
                                viewModel = viewModel,
                                onOpenVoice = { activeTab = MainTab.VOICE }
                            )
                            MainTab.VOICE -> VoiceAvatarScreen(viewModel = viewModel)
                            MainTab.TOOLS -> ToolsHubScreen(
                                onOpenTool = { route ->
                                    if (route == "translator") {
                                        viewModel.setMode(KaveriMode.TRANSLATOR)
                                        activeSubRoute = null
                                        activeTab = MainTab.CHAT
                                    } else {
                                        activeSubRoute = route
                                    }
                                }
                            )
                            MainTab.SETTINGS -> SettingsSecurityScreen(
                                viewModel = viewModel,
                                onOpenApiKeys = { activeSubRoute = "apikeys" },
                                onOpenSecurityCenter = { activeSubRoute = "security" },
                                onSignedOut = onSignedOut
                            )
                        }
                    }
                }
            }
        }
    }
}
