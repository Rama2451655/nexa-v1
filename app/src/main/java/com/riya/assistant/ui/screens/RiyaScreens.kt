package com.riya.assistant.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.riya.assistant.core.model.AiEngineMode
import com.riya.assistant.core.model.AssistantState
import com.riya.assistant.core.model.ChatMessageEntity
import com.riya.assistant.core.model.FeatureCategory
import com.riya.assistant.core.model.FeatureItem
import com.riya.assistant.core.model.FeatureStatus
import com.riya.assistant.core.model.NoteReminderEntity
import com.riya.assistant.core.model.PendingActionProposal
import com.riya.assistant.core.model.RiyaSettings
import com.riya.assistant.core.model.SavedContactEntity
import com.riya.assistant.ui.components.AudioVisualizerBars
import com.riya.assistant.ui.components.FuturisticBackdrop
import com.riya.assistant.ui.components.GlassCard
import com.riya.assistant.ui.components.RiyaAnimatedOrb
import com.riya.assistant.ui.components.RoamingParrotsAroundMic
import com.riya.assistant.ui.theme.AmoledVoid
import com.riya.assistant.ui.theme.GlassSurface
import com.riya.assistant.ui.theme.NeonBlue
import com.riya.assistant.ui.theme.NeonCyan
import com.riya.assistant.ui.theme.NeonPurple
import com.riya.assistant.ui.theme.NeonViolet
import com.riya.assistant.ui.theme.TextPrimary
import com.riya.assistant.ui.theme.TextSecondary
import com.riya.assistant.ui.viewmodel.RiyaViewModel

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val VOICE_LIVE = "voice_live"
    const val DIRECTORY = "directory"
    const val PRODUCTIVITY = "productivity"
    const val HOW_TO_USE = "how_to_use"
    const val SETTINGS = "settings"
    const val PRIVACY = "privacy"
}

class NexaNavigator(private val navController: NavHostController) {
    fun goHome() {
        val current = navController.currentDestination?.route
        if (current == Routes.DASHBOARD) return
        navController.navigate(Routes.DASHBOARD) {
            popUpTo(Routes.DASHBOARD) { inclusive = false }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun goBack(): Boolean {
        val current = navController.currentDestination?.route
        if (current == Routes.DASHBOARD || current == Routes.SPLASH) return false
        return if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        } else {
            goHome()
            true
        }
    }

    fun resetToOnboarding() {
        navController.navigate(Routes.ONBOARDING) {
            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
            launchSingleTop = true
        }
    }
}

private data class SideTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
private fun nexaTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = NeonCyan,
    focusedBorderColor = NeonCyan,
    unfocusedBorderColor = NeonViolet.copy(alpha = 0.55f),
    focusedContainerColor = Color(0xFF0C1326),
    unfocusedContainerColor = Color(0xFF0A1020),
    focusedPlaceholderColor = TextSecondary,
    unfocusedPlaceholderColor = TextSecondary,
    focusedLabelColor = NeonCyan,
    unfocusedLabelColor = TextSecondary
)

@Composable
fun NexaRaisedOrbBottomBar(
    navController: NavHostController,
    currentDestination: NavDestination?,
    assistantState: AssistantState,
    reducedMotion: Boolean,
    lowPerformance: Boolean,
    onVoiceOrbClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val leftTabs = listOf(
        SideTabItem(Routes.DASHBOARD, "Home", Icons.Default.Home),
        SideTabItem(Routes.DIRECTORY, "Actions", Icons.Default.Bolt)
    )
    val rightTabs = listOf(
        SideTabItem(Routes.PRODUCTIVITY, "Notes", Icons.Default.EditNote),
        SideTabItem(Routes.HOW_TO_USE, "Guide", Icons.AutoMirrored.Filled.MenuBook)
    )
    val isVoiceSelected = currentDestination?.hierarchy?.any { it.route == Routes.VOICE_LIVE } == true

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = Color(0xFF0A1020).copy(alpha = 0.97f),
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = 0.45f), NeonViolet.copy(alpha = 0.55f), NeonCyan.copy(alpha = 0.45f)))
            ),
            shadowElevation = 14.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                leftTabs.forEach { tab ->
                    SideTabButton(
                        item = tab,
                        selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true,
                        onClick = { navigateToTab(navController, tab.route) }
                    )
                }
                Spacer(modifier = Modifier.size(68.dp))
                rightTabs.forEach { tab ->
                    SideTabButton(
                        item = tab,
                        selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true,
                        onClick = { navigateToTab(navController, tab.route) }
                    )
                }
            }
        }

        Column(
            modifier = Modifier.offset(y = (-16).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .shadow(
                        elevation = if (lowPerformance) 4.dp else 18.dp,
                        shape = CircleShape,
                        ambientColor = NeonCyan,
                        spotColor = NeonViolet
                    )
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NeonCyan.copy(alpha = if (isVoiceSelected) 0.36f else 0.22f),
                                NeonViolet.copy(alpha = 0.18f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                RiyaAnimatedOrb(
                    state = assistantState,
                    reducedMotion = reducedMotion,
                    size = 68.dp,
                    onClick = onVoiceOrbClick
                )
            }
            Text(
                text = "Voice",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isVoiceSelected) NeonCyan else TextPrimary
            )
        }
    }
}

@Composable
private fun SideTabButton(item: SideTabItem, selected: Boolean, onClick: () -> Unit) {
    val tint = if (selected) NeonCyan else TextSecondary
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) NeonCyan.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint
        )
    }
}

private fun navigateToTab(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun NexaCompleteApp(
    vm: RiyaViewModel,
    navController: NavHostController = rememberNavController()
) {
    val navigator = remember(navController) { NexaNavigator(navController) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val activeRoute = currentDest?.route

    val settings by vm.settings.collectAsState()
    val state by vm.assistantState.collectAsState()
    val liveTranscript by vm.liveTranscript.collectAsState()
    val lastHeardExact by vm.lastHeardExact.collectAsState()
    val isDictating by vm.isContinuousDictationActive.collectAsState()
    val isLiveChat by vm.isLiveConversationActive.collectAsState()
    val messages by vm.messages.collectAsState()
    val notes by vm.notesAndReminders.collectAsState()
    val contacts by vm.contacts.collectAsState()
    val pending by vm.pendingAction.collectAsState()
    val hasKey by vm.hasApiKey.collectAsState()
    val hasVault by vm.hasVaultPass.collectAsState()
    val errorMsg by vm.lastError.collectAsState()

    LaunchedEffect(Unit) {
        vm.navigationEvent.collect { target ->
            if (target == "home") navigator.goHome()
            else if (target == "back") navigator.goBack()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        vm.startWakeServiceIfEnabled()
        vm.toggleListening()
    }

    val backgroundWakePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        vm.startWakeServiceIfEnabled()
    }

    val allRuntimePermissions = remember {
        arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.ANSWER_PHONE_CALLS,
            Manifest.permission.POST_NOTIFICATIONS
        )
    }

    // Ensure background wake service starts automatically once permissions are granted
    LaunchedEffect(activeRoute) {
        if (activeRoute == Routes.DASHBOARD) {
            backgroundWakePermissionLauncher.launch(allRuntimePermissions)
        }
    }

    val mainTabRoutes = remember {
        setOf(Routes.DASHBOARD, Routes.VOICE_LIVE, Routes.DIRECTORY, Routes.PRODUCTIVITY, Routes.HOW_TO_USE)
    }

    BackHandler(enabled = activeRoute != null && activeRoute != Routes.DASHBOARD && activeRoute != Routes.SPLASH) {
        if (!navigator.goBack()) navigator.goHome()
    }

    BackHandler(enabled = activeRoute == Routes.DASHBOARD && (state == AssistantState.SPEAKING || state == AssistantState.LISTENING)) {
        if (state == AssistantState.SPEAKING) vm.stopSpeaking()
        if (state == AssistantState.LISTENING) vm.toggleListening()
    }

    val startDestination = if (settings.onboardingCompleted) Routes.SPLASH else Routes.ONBOARDING

    FuturisticBackdrop(
        reducedMotion = settings.reducedMotion,
        lowPerformance = settings.lowPerformanceMode
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (activeRoute in mainTabRoutes) {
                    NexaRaisedOrbBottomBar(
                        navController = navController,
                        currentDestination = currentDest,
                        assistantState = state,
                        reducedMotion = settings.reducedMotion,
                        lowPerformance = settings.lowPerformanceMode,
                        onVoiceOrbClick = {
                            if (activeRoute != Routes.VOICE_LIVE) {
                                navigateToTab(navController, Routes.VOICE_LIVE)
                            }
                            permissionLauncher.launch(allRuntimePermissions)
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                NavHost(navController = navController, startDestination = startDestination) {
                    composable(Routes.SPLASH) {
                        SplashScreen(
                            settings = settings,
                            onFinished = {
                                navController.navigate(Routes.DASHBOARD) {
                                    popUpTo(Routes.SPLASH) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(Routes.ONBOARDING) {
                        OnboardingScreen(
                            settings = settings,
                            onComplete = { name, owner, city ->
                                vm.saveSettings(
                                    settings.copy(
                                        assistantName = name.ifBlank { "Nexa" },
                                        ownerName = owner.ifBlank { "RK" },
                                        defaultCity = city.ifBlank { "Hanamkonda" },
                                        wakeWordEnabled = true,
                                        silentAutoListen = true,
                                        onboardingCompleted = true
                                    ),
                                    newApiKey = null
                                )
                                backgroundWakePermissionLauncher.launch(allRuntimePermissions)
                                navigator.goHome()
                            }
                        )
                    }

                    composable(Routes.DASHBOARD) {
                        DashboardScreen(
                            settings = settings,
                            assistantState = state,
                            liveTranscript = liveTranscript,
                            lastHeardExact = lastHeardExact,
                            isDictating = isDictating,
                            messages = messages,
                            hasApiKey = hasKey,
                            errorMsg = errorMsg,
                            onMicClick = { permissionLauncher.launch(allRuntimePermissions) },
                            onStopSpeaking = vm::stopSpeaking,
                            onTriggerPopup = vm::triggerOverlayPopup,
                            onSendText = { vm.submitCommand(it, fromVoice = false) },
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                            onOpenPrivacy = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } }
                        )
                    }

                    composable(Routes.VOICE_LIVE) {
                        VoiceInteractionScreen(
                            settings = settings,
                            state = state,
                            isLiveChat = isLiveChat,
                            liveTranscript = liveTranscript,
                            lastHeardExact = lastHeardExact,
                            onBack = { navigator.goHome() },
                            onOrbPress = { permissionLauncher.launch(allRuntimePermissions) },
                            onToggleLiveChat = {
                                if (isLiveChat) vm.stopRealTimeConversation()
                                else vm.startRealTimeConversation()
                            },
                            onStopSpeaking = vm::stopSpeaking
                        )
                    }

                    composable(Routes.DIRECTORY) {
                        FeatureDirectoryScreen(
                            features = vm.getFeatureDirectory(),
                            onBack = { navigator.goHome() },
                            onTryCommand = { cmd ->
                                vm.submitCommand(cmd, fromVoice = false)
                                navigator.goHome()
                            }
                        )
                    }

                    composable(Routes.HOW_TO_USE) {
                        FeatureGuideScreen(
                            onBack = { navigator.goHome() },
                            onRunSampleCommand = { cmd ->
                                vm.submitCommand(cmd, fromVoice = false)
                                navigator.goHome()
                            }
                        )
                    }

                    composable(Routes.PRODUCTIVITY) {
                        NotesAndContactsScreen(
                            notes = notes,
                            contacts = contacts,
                            onBack = { navigator.goHome() },
                            onDeleteNote = vm::deleteNoteOrReminder,
                            onAddQuickNote = { vm.submitCommand("note $it", fromVoice = false) }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            hasApiKey = hasKey,
                            hasVaultPass = hasVault,
                            hasDevicePin = vm.hasDevicePin.collectAsState().value,
                            onBack = { navigator.goBack() },
                            onHome = { navigator.goHome() },
                            onSave = { updated, apiKey, vaultPass, devicePin ->
                                vm.saveSettings(updated, apiKey, vaultPass)
                                if (devicePin != null) vm.saveDevicePin(devicePin)
                            },
                            onClearDevicePin = { vm.saveDevicePin("") },
                            onWipeAll = {
                                vm.wipeAllLocalData()
                                navigator.resetToOnboarding()
                            }
                        )
                    }

                    composable(Routes.PRIVACY) {
                        PrivacyAndBackupScreen(
                            settings = settings,
                            hasVaultPass = hasVault,
                            hasDevicePin = vm.hasDevicePin.collectAsState().value,
                            onBack = { navigator.goBack() },
                            onHome = { navigator.goHome() },
                            onSaveVaultPass = { pass -> vm.saveSettings(settings, null, pass) },
                            onSaveDevicePin = { pin -> vm.saveDevicePin(pin) },
                            onWipeAll = {
                                vm.wipeAllLocalData()
                                navigator.resetToOnboarding()
                            }
                        )
                    }
                }
            }
        }

        if (pending != null) {
            PendingActionDialog(
                proposal = pending!!,
                onConfirm = vm::confirmPendingAction,
                onCancel = vm::cancelPendingAction
            )
        }
    }
}

@Composable
private fun SplashScreen(settings: RiyaSettings, onFinished: () -> Unit) {
    com.riya.assistant.ui.components.NexaParrotFormationSplash(
        assistantName = settings.assistantName,
        reducedMotion = settings.reducedMotion,
        onFinished = onFinished
    )
}

@Composable
private fun OnboardingScreen(
    settings: RiyaSettings,
    onComplete: (assistantName: String, ownerName: String, city: String) -> Unit
) {
    var name by remember { mutableStateOf(settings.assistantName) }
    var owner by remember { mutableStateOf(settings.ownerName) }
    var city by remember { mutableStateOf(settings.defaultCity) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Welcome to Nexa", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = NeonCyan)
            Spacer(Modifier.height(4.dp))
            Text(
                "Say \"Nexa\", \"Hey Nexa\", or \"Ok Nexa\" anytime—even outside the app—to wake Nexa silently with zero beep.",
                color = TextSecondary
            )
        }
        item {
            GlassCard {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Assistant Name") }, colors = nexaTextFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text("Your Name") }, colors = nexaTextFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Default City for Weather") }, colors = nexaTextFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        }
        item {
            Button(
                onClick = { onComplete(name, owner, city) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = AmoledVoid),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Enter Nexa Dashboard", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DashboardScreen(
    settings: RiyaSettings,
    assistantState: AssistantState,
    liveTranscript: String,
    lastHeardExact: String,
    isDictating: Boolean,
    messages: List<ChatMessageEntity>,
    hasApiKey: Boolean,
    errorMsg: String?,
    onMicClick: () -> Unit,
    onStopSpeaking: () -> Unit,
    onTriggerPopup: () -> Unit,
    onSendText: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    var input by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "${settings.assistantName.uppercase()} AI",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeonCyan
                )
                Text(
                    "${settings.engineMode.label} • ${if (hasApiKey) "Key Vaulted" else "Offline Ready"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onTriggerPopup) { Icon(Icons.Default.OpenInNew, contentDescription = "Pop-Up Dock", tint = NeonCyan) }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.25f), NeonViolet.copy(alpha = 0.35f))))
                        .border(1.2.dp, NeonCyan, CircleShape)
                        .clickable(onClick = onOpenPrivacy),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, contentDescription = "Profile & Security", tint = TextPrimary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onOpenSettings) { Icon(Icons.Default.Settings, contentDescription = "Settings", tint = NeonCyan) }
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val chipColors = FilterChipDefaults.filterChipColors(
                containerColor = Color(0xFF0E162B),
                labelColor = TextPrimary,
                selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                selectedLabelColor = NeonCyan
            )
            item { FilterChip(selected = false, onClick = onTriggerPopup, colors = chipColors, label = { Text("Pop-Up Dock") }) }
            item { FilterChip(selected = false, onClick = { onSendText("weather") }, colors = chipColors, label = { Text("Weather") }) }
            item { FilterChip(selected = false, onClick = { onSendText("battery") }, colors = chipColors, label = { Text("Battery") }) }
            item { FilterChip(selected = isDictating, onClick = { onSendText("start typing") }, colors = chipColors, label = { Text(if (isDictating) "Dictating..." else "Voice Type") }) }
        }

        if (liveTranscript.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text("Hearing: \"$liveTranscript\"", color = NeonCyan, style = MaterialTheme.typography.bodySmall)
        } else if (lastHeardExact.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text("Heard: \"$lastHeardExact\"", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
        }
        if (errorMsg != null) {
            Spacer(Modifier.height(4.dp))
            Text(errorMsg, color = Color(0xFFFF7B7B), style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.sender == "user"
                Surface(
                    modifier = Modifier.fillMaxWidth(0.92f),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isUser) Color(0xFF23153C) else Color(0xFF0E172E),
                    border = BorderStroke(
                        1.dp,
                        if (isUser) NeonPurple.copy(alpha = 0.55f) else NeonCyan.copy(alpha = 0.45f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            msg.engineUsed,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUser) NeonPurple else NeonCyan
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask ${settings.assistantName}...") },
                colors = nexaTextFieldColors(),
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp)
            )
            if (assistantState == AssistantState.SPEAKING) {
                IconButton(onClick = onStopSpeaking) {
                    Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Stop Speaking", tint = NeonPurple)
                }
            }
            Box(
                modifier = Modifier.size(66.dp),
                contentAlignment = Alignment.Center
            ) {
                RoamingParrotsAroundMic(
                    active = assistantState == AssistantState.LISTENING || assistantState == AssistantState.SPEAKING,
                    reducedMotion = settings.reducedMotion,
                    lowPerformance = settings.lowPerformanceMode,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onMicClick,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF101C36))
                        .border(1.2.dp, if (assistantState == AssistantState.LISTENING) Color(0xFF00FFA3) else NeonCyan, CircleShape)
                ) {
                    Icon(
                        imageVector = if (assistantState == AssistantState.LISTENING) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Voice Input",
                        tint = if (assistantState == AssistantState.LISTENING) Color(0xFF00FFA3) else NeonCyan
                    )
                }
            }
            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        onSendText(input)
                        input = ""
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = NeonCyan)
            }
        }
    }
}

@Composable
private fun VoiceInteractionScreen(
    settings: RiyaSettings,
    state: AssistantState,
    isLiveChat: Boolean,
    liveTranscript: String,
    lastHeardExact: String,
    onBack: () -> Unit,
    onOrbPress: () -> Unit,
    onToggleLiveChat: () -> Unit,
    onStopSpeaking: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Centered NEXA + 3D Voice Stage header matching mockup
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Home", tint = NeonCyan)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = settings.assistantName.uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = NeonCyan
                )
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(48.dp))
            }
            Text(
                text = "3D Voice Stage",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
        }

        // Large 3D Orb with 6 orbiting winged parrots + neon wave ribbon
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            RiyaAnimatedOrb(
                state = state,
                reducedMotion = settings.reducedMotion,
                size = 246.dp,
                onClick = onOrbPress
            )
            Spacer(Modifier.height(14.dp))
            AudioVisualizerBars(
                active = state == AssistantState.LISTENING || state == AssistantState.SPEAKING || isLiveChat,
                reducedMotion = settings.reducedMotion,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = when {
                    isLiveChat -> if (liveTranscript.isNotBlank()) liveTranscript else "Gemini Live active — speak & interrupt naturally"
                    state == AssistantState.IDLE -> "Tap mic or say \"Nexa\", \"Hey Nexa\", \"Ok Nexa\""
                    state == AssistantState.LISTENING -> if (liveTranscript.isNotBlank()) liveTranscript else "Listening silently..."
                    state == AssistantState.THINKING -> "Processing: \"$lastHeardExact\""
                    else -> "Speaking response..."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }

        // Bottom controls: glowing 3D neon pill buttons (Stop Mic with roaming parrots | Live Chat | Mute)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1.18f)
                    .height(74.dp),
                contentAlignment = Alignment.Center
            ) {
                RoamingParrotsAroundMic(
                    active = true,
                    reducedMotion = settings.reducedMotion,
                    lowPerformance = settings.lowPerformanceMode,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .shadow(14.dp, CircleShape, ambientColor = NeonCyan, spotColor = NeonCyan)
                        .clip(CircleShape)
                        .clickable(onClick = onOrbPress),
                    shape = CircleShape,
                    color = Color(0xFF0A2436),
                    border = BorderStroke(2.2.dp, Brush.horizontalGradient(listOf(NeonCyan, Color(0xFF7DF9FF), NeonCyan)))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (state == AssistantState.LISTENING) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = "Mic",
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (state == AssistantState.LISTENING) "Stop Mic" else "Start Mic",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1.12f)
                    .height(50.dp)
                    .shadow(14.dp, CircleShape, ambientColor = NeonPurple, spotColor = NeonViolet)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleLiveChat),
                shape = CircleShape,
                color = if (isLiveChat) Color(0xFF3A1224) else Color(0xFF21123B),
                border = BorderStroke(
                    2.2.dp,
                    Brush.horizontalGradient(
                        if (isLiveChat) listOf(Color(0xFFFF6B6B), Color(0xFFFF9E9E))
                        else listOf(NeonViolet, NeonPurple, NeonViolet)
                    )
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isLiveChat) "End Live" else "Live Chat",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isLiveChat) Color(0xFFFF9E9E) else Color(0xFFE6C6FF)
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(0.88f)
                    .height(50.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onStopSpeaking),
                shape = CircleShape,
                color = Color(0xFF0C1428),
                border = BorderStroke(1.6.dp, Color(0xFF2E4472))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Mute",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureDirectoryScreen(
    features: List<FeatureItem>,
    onBack: () -> Unit,
    onTryCommand: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<FeatureCategory?>(null) }

    val filtered = features.filter { item ->
        val catMatch = selectedCategory == null || item.category == selectedCategory
        val qMatch = query.isBlank() || item.title.contains(query, ignoreCase = true) || item.description.contains(query, ignoreCase = true)
        catMatch && qMatch
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Home", tint = NeonCyan) }
            Text("Actions & Status", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search features...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NeonCyan) },
            colors = nexaTextFieldColors(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val chipColors = FilterChipDefaults.filterChipColors(
                containerColor = Color(0xFF0E162B),
                labelColor = TextPrimary,
                selectedContainerColor = NeonViolet.copy(alpha = 0.35f),
                selectedLabelColor = NeonCyan
            )
            item { FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, colors = chipColors, label = { Text("All") }) }
            items(FeatureCategory.entries) { cat ->
                FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = if (selectedCategory == cat) null else cat }, colors = chipColors, label = { Text(cat.label) })
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filtered, key = { it.id }) { item ->
                val badgeColor = when (item.status) {
                    FeatureStatus.READY -> Color(0xFF00FFA3)
                    FeatureStatus.NEEDS_SETUP -> NeonCyan
                    FeatureStatus.PERMISSION_REQUIRED -> Color(0xFFFFC857)
                    FeatureStatus.UNAVAILABLE -> Color(0xFFFF6B6B)
                }
                GlassCard(accentColor = badgeColor.copy(alpha = 0.65f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = badgeColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, badgeColor)
                        ) {
                            Text(
                                item.status.label,
                                color = badgeColor,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(item.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text(item.statusReason, style = MaterialTheme.typography.labelSmall, color = TextPrimary.copy(alpha = 0.85f))
                    if (item.voiceExamples.isNotEmpty() && item.status != FeatureStatus.UNAVAILABLE) {
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = { onTryCommand(item.voiceExamples.first()) }) {
                            Text("Try: \"${item.voiceExamples.first()}\"", color = NeonCyan, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

data class FeatureGuideCard(
    val id: String,
    val title: String,
    val howToUseSteps: String,
    val sayExamples: List<String>,
    val setupNote: String,
    val sampleTestCommand: String
)

@Composable
fun FeatureGuideScreen(
    onBack: () -> Unit,
    onRunSampleCommand: (String) -> Unit
) {
    val guides = remember {
        listOf(
            FeatureGuideCard(
                id = "wake_nexa",
                title = "1. Wake Word & Hands-Free Response (No Beep)",
                howToUseSteps = "Say \"Nexa\", \"Hey Nexa\", or \"Ok Nexa\" anytime—even when Nexa is closed—to wake Nexa silently and speak your command.",
                sayExamples = listOf("Nexa", "Hey Nexa, what movies released recently in Kadapa?", "Ok Nexa, weather in Hanamkonda"),
                setupNote = "Background Voice Service listens silently and opens the floating Nexa dock.",
                sampleTestCommand = "Hey Nexa, flip a coin"
            ),
            FeatureGuideCard(
                id = "media_reels",
                title = "2. Next / Previous in Music, YouTube & Reels",
                howToUseSteps = "Say \"next song\" or \"previous song\" in any music app or YouTube. When watching Instagram Reels or YouTube Shorts, say \"next\" or \"previous\" to swipe.",
                sayExamples = listOf("Nexa, next song", "Hey Nexa, previous song", "Nexa, next"),
                setupNote = "Enable Nexa Accessibility service & Notification Access in Android Settings.",
                sampleTestCommand = "next song"
            ),
            FeatureGuideCard(
                id = "calls_wa",
                title = "3. Smart Calling & WhatsApp Contact Disambiguation",
                howToUseSteps = "Say \"Call <name>\" or \"Open WhatsApp <name>\". If multiple contacts match, Nexa announces each name and number so you can pick one.",
                sayExamples = listOf("Call Ravi", "Open WhatsApp Vinod", "Answer call"),
                setupNote = "Grant Contacts, Phone, and Call Log permissions.",
                sampleTestCommand = "Save contact Mom number 9876543210"
            ),
            FeatureGuideCard(
                id = "open_type_send",
                title = "4. Open Any App + Continuous Dictation & Send",
                howToUseSteps = "Say \"Open <any app name>\" to open any installed app. Tap a text box, say \"start typing\", dictate sentences naturally, and say \"send\" to tap Send.",
                sayExamples = listOf("Open WhatsApp", "Start typing", "Send", "Stop typing"),
                setupNote = "Requires Nexa Accessibility service for typing and clicking Send.",
                sampleTestCommand = "Open Camera"
            ),
            FeatureGuideCard(
                id = "lock_upi",
                title = "5. Screen Lock, Vault Passphrase & UPI Payments",
                howToUseSteps = "Say \"Lock them\" to lock the screen, or \"Open lock\" to verify your Keystore passphrase. For UPI, say \"Pay 250 to Ravi on PhonePe\" and enter PIN manually.",
                sayExamples = listOf("Lock them", "Open lock", "Pay 250 to Ravi on PhonePe"),
                setupNote = "Save your passphrase in Privacy & Security.",
                sampleTestCommand = "Convert 10 km to miles"
            )
        )
    }

    var expandedId by remember { mutableStateOf<String?>(guides.first().id) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Home", tint = NeonCyan) }
                Text("How to Use Nexa", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = NeonCyan)
            }
        }
        items(guides, key = { it.id }) { item ->
            val isExpanded = expandedId == item.id
            GlassCard(accentColor = if (isExpanded) NeonCyan else NeonPurple.copy(alpha = 0.55f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { expandedId = if (isExpanded) null else item.id },
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f))
                    ) {
                        Text(if (isExpanded) "Hide" else "Steps", color = NeonCyan)
                    }
                }
                if (isExpanded) {
                    Spacer(Modifier.height(8.dp))
                    Text(item.howToUseSteps, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    item.sayExamples.forEach { ex ->
                        Text("• \"$ex\"", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(item.setupNote, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onRunSampleCommand(item.sampleTestCommand) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = AmoledVoid),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Test: \"${item.sampleTestCommand}\"", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesAndContactsScreen(
    notes: List<NoteReminderEntity>,
    contacts: List<SavedContactEntity>,
    onBack: () -> Unit,
    onDeleteNote: (Long) -> Unit,
    onAddQuickNote: (String) -> Unit
) {
    var quickNote by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Home", tint = NeonCyan) }
            Text("Notes & Contacts", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = quickNote,
                onValueChange = { quickNote = it },
                placeholder = { Text("New note...") },
                colors = nexaTextFieldColors(),
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp)
            )
            Button(
                onClick = {
                    if (quickNote.isNotBlank()) {
                        onAddQuickNote(quickNote)
                        quickNote = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = AmoledVoid),
                shape = RoundedCornerShape(16.dp)
            ) { Text("Save", fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.height(14.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Text("Notes, Timers & Reminders (${notes.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NeonCyan) }
            if (notes.isEmpty()) {
                item {
                    GlassCard {
                        Text("No saved notes or reminders yet. Say \"Nexa, note buy groceries\" or type above.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
            items(notes, key = { it.id }) { n ->
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(n.type.uppercase(), style = MaterialTheme.typography.labelSmall, color = NeonPurple, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(n.content, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                        IconButton(onClick = { onDeleteNote(n.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF7B7B))
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Text("Saved Contacts (${contacts.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NeonCyan)
            }
            if (contacts.isEmpty()) {
                item {
                    GlassCard {
                        Text("Device contacts are searched automatically when you say \"Call <name>\" or \"Open WhatsApp <name>\".", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
            items(contacts, key = { it.normalizedName }) { c ->
                GlassCard {
                    Text(c.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(c.phoneNumber, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    settings: RiyaSettings,
    hasApiKey: Boolean,
    hasVaultPass: Boolean,
    hasDevicePin: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onSave: (RiyaSettings, String?, String?, String?) -> Unit,
    onClearDevicePin: () -> Unit,
    onWipeAll: () -> Unit
) {
    val context = LocalContext.current
    var draft by remember(settings) { mutableStateOf(settings) }
    var apiKeyInput by remember { mutableStateOf("") }
    var vaultPassInput by remember { mutableStateOf("") }
    var pinField by remember { mutableStateOf("") }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                    }
                    Text("All Nexa Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
                IconButton(onClick = onHome) {
                    Icon(Icons.Default.Home, contentDescription = "Home", tint = NeonCyan)
                }
            }
            if (statusBanner != null) {
                Spacer(Modifier.height(4.dp))
                Text(statusBanner!!, color = Color(0xFF00FFA3), style = MaterialTheme.typography.bodySmall)
            }
        }

        // 1. Single API Key Input Box & AI Engine
        item {
            GlassCard {
                Text("AI & Gemini API Key (Single Input)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NeonCyan)
                Spacer(Modifier.height(8.dp))
                AiEngineMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(mode.label, color = TextPrimary)
                        Switch(
                            checked = draft.engineMode == mode,
                            onCheckedChange = { if (it) draft = draft.copy(engineMode = mode) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = draft.geminiModel,
                    onValueChange = { draft = draft.copy(geminiModel = it) },
                    label = { Text("Gemini Model") },
                    colors = nexaTextFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text(if (hasApiKey) "Gemini API Key (Saved — enter new to replace)" else "Gemini API Key") },
                    placeholder = { Text("Paste Gemini API key here...") },
                    colors = nexaTextFieldColors(),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 2. Voice, Wake Word, Language & System Admin Controls (All in One Place)
        item {
            GlassCard {
                Text("Voice, Wake Word & Admin Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NeonPurple)
                Spacer(Modifier.height(8.dp))
                Text("Language", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val teSelected = draft.languageTag.lowercase().startsWith("te")
                    if (teSelected) {
                        Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = AmoledVoid)) {
                            Text("తెలుగు (Telugu)")
                        }
                    } else {
                        OutlinedButton(onClick = { draft = draft.copy(languageTag = "te-IN") }) {
                            Text("తెలుగు (Telugu)", color = TextPrimary)
                        }
                    }
                    if (!teSelected) {
                        Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = AmoledVoid)) {
                            Text("English")
                        }
                    } else {
                        OutlinedButton(onClick = { draft = draft.copy(languageTag = "en-IN") }) {
                            Text("English", color = TextPrimary)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Speech Rate: ${"%.2f".format(draft.speechRate)}", color = TextPrimary)
                Slider(value = draft.speechRate, onValueChange = { draft = draft.copy(speechRate = it) }, valueRange = 0.6f..1.6f)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Background Wake Service (\"Nexa\")", color = TextPrimary)
                    Switch(checked = draft.wakeWordEnabled, onCheckedChange = { draft = draft.copy(wakeWordEnabled = it) })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Silent Auto-Listen After Reply", color = TextPrimary)
                    Switch(checked = draft.silentAutoListen, onCheckedChange = { draft = draft.copy(silentAutoListen = it) })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Announce Incoming Calls", color = TextPrimary)
                    Switch(checked = draft.announceIncomingCalls, onCheckedChange = { draft = draft.copy(announceIncomingCalls = it) })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Reduced Motion", color = TextPrimary)
                    Switch(checked = draft.reducedMotion, onCheckedChange = { draft = draft.copy(reducedMotion = it) })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Low-Performance Device Mode", color = TextPrimary)
                    Switch(checked = draft.lowPerformanceMode, onCheckedChange = { draft = draft.copy(lowPerformanceMode = it) })
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Accessibility Admin", color = NeonCyan) }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Overlay Popup", color = NeonPurple) }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Media Access", color = NeonCyan) }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Battery Unrestricted", color = NeonPurple) }
                }
            }
        }

        // 3. Vault Passphrase & Voice Unlock PIN in the Same Settings Screen
        item {
            GlassCard {
                Text("Vault Passphrase & Voice Unlock PIN", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NeonCyan)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (hasVaultPass) "Vault passphrase is saved in Android Keystore."
                    else "Optional passphrase for \"Nexa, open lock <passphrase>\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = vaultPassInput,
                    onValueChange = { vaultPassInput = it },
                    label = { Text(if (hasVaultPass) "New Vault Passphrase (blank = keep)" else "Vault Passphrase") },
                    colors = nexaTextFieldColors(),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pinField,
                    onValueChange = { v -> pinField = v.filter { it.isDigit() }.take(12) },
                    label = {
                        Text(
                            if (hasDevicePin) "Phone Lock PIN (Saved — enter 4+ digits to replace)"
                            else "Phone Lock PIN (for \"Nexa, unlock phone\")"
                        )
                    },
                    placeholder = { Text("Enter numeric PIN (4-12 digits)") },
                    colors = nexaTextFieldColors(),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (hasDevicePin) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = onClearDevicePin) {
                        Text("Remove Saved Phone PIN", color = Color(0xFFFF7B7B))
                    }
                }
            }
        }

        // 4. Single Save Button for Everything in One Place
        item {
            Button(
                onClick = {
                    onSave(
                        draft,
                        apiKeyInput.takeIf { it.isNotBlank() },
                        vaultPassInput.takeIf { it.isNotBlank() },
                        pinField.takeIf { it.length >= 4 }
                    )
                    statusBanner = "Saved all Nexa settings."
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = AmoledVoid),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Save All Settings", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PrivacyAndBackupScreen(
    settings: RiyaSettings,
    hasVaultPass: Boolean,
    hasDevicePin: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onSaveVaultPass: (String) -> Unit,
    onSaveDevicePin: (String) -> Unit,
    onWipeAll: () -> Unit
) {
    // Redirect to unified SettingsScreen so all settings, API key, vault passphrase, and PIN live in one place
    LaunchedEffect(Unit) {
        onBack()
    }
}

@Composable
private fun PendingActionDialog(
    proposal: PendingActionProposal,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(proposal.title) },
        text = { Text(proposal.detail) },
        confirmButton = { Button(onClick = onConfirm) { Text("Confirm") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancel") } }
    )
}
