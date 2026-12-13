package com.myhealth.app

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.health.connect.client.PermissionController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.myhealth.app.ui.ChatScreen
import com.myhealth.app.ui.DashboardScreen
import com.myhealth.app.ui.MyHealthViewModel
import com.myhealth.app.ui.SettingsScreen
import com.myhealth.app.ui.theme.HealthColors
import com.myhealth.app.ui.theme.MyHealthTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : FragmentActivity() {
    private val viewModel: MyHealthViewModel by viewModels()
    private val pendingTab = MutableStateFlow<String?>(null)
    private val isUnlocked = MutableStateFlow(false)
    private var lastBackgroundAtMs: Long = 0L

    override fun onStart() {
        super.onStart()
        if (lastBackgroundAtMs > 0L && SystemClock.elapsedRealtime() - lastBackgroundAtMs > 15_000L) {
            isUnlocked.value = false
        }
    }

    override fun onStop() {
        super.onStop()
        lastBackgroundAtMs = SystemClock.elapsedRealtime()
    }

    private fun authenticateBiometric() {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val canAuth = BiometricManager.from(this).canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            isUnlocked.value = true
            return
        }
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    isUnlocked.value = true
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.biometric_prompt_title))
            .setSubtitle(getString(R.string.biometric_prompt_subtitle))
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("open_tab")?.let { pendingTab.value = it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingTab.value = intent?.getStringExtra("open_tab")

        setContent {
            MyHealthTheme {
                val navController = rememberNavController()
                val uiState by viewModel.uiState.collectAsState()
                val settings by viewModel.settings.collectAsState()
                val chatMessages by viewModel.chatMessages.collectAsState()
                val latestEvaluation by viewModel.latestEvaluation.collectAsState()
                val unlocked by isUnlocked.collectAsState()
                val lockRequired = settings.biometricLockEnabled && !unlocked

                LaunchedEffect(settings.biometricLockEnabled) {
                    if (settings.biometricLockEnabled) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                LaunchedEffect(lockRequired) {
                    if (lockRequired) authenticateBiometric()
                }

                BackHandler(enabled = lockRequired) {
                    moveTaskToBack(true)
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = PermissionController.createRequestPermissionResultContract()
                ) {
                    viewModel.refreshHealthData()
                }

                val requestPermissions = {
                    permissionLauncher.launch(viewModel.healthManager.requiredPermissions)
                }
                val requestBackgroundPermission = {
                    permissionLauncher.launch(setOf(com.myhealth.app.data.health.HealthConnectManager.BACKGROUND_READ_PERMISSION))
                }

                val initialRoute = if (intent?.getStringExtra("open_tab") == "chat") "chat" else "dashboard"
                val targetTab by pendingTab.collectAsState()
                LaunchedEffect(targetTab) {
                    if (targetTab == "chat") {
                        navController.navigate("chat") { launchSingleTop = true }
                        pendingTab.value = null
                    }
                }
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: "dashboard"
                LaunchedEffect(currentRoute) { viewModel.clearError() }

                if (uiState.showAiConsentDialog && !lockRequired) {
                    AlertDialog(
                        onDismissRequest = { viewModel.dismissAiConsent() },
                        title = { Text(stringResource(R.string.ai_consent_title)) },
                        text = {
                            Text(
                                stringResource(
                                    R.string.ai_consent_body_fmt,
                                    settings.baseUrl,
                                    settings.selectedModel
                                )
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = { viewModel.confirmAiConsent() }) {
                                Text(stringResource(R.string.ai_consent_agree))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { viewModel.dismissAiConsent() }) {
                                Text(stringResource(R.string.ai_consent_cancel))
                            }
                        }
                    )
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        containerColor = HealthColors.Background
                    ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = initialRoute,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable("dashboard") {
                                DashboardScreen(
                                    uiState = uiState,
                                    settings = settings,
                                    latestEvaluation = latestEvaluation,
                                    onRequestPermissions = requestPermissions,
                                    onRefresh = { viewModel.refreshHealthData() },
                                    onSelectContextDays = { viewModel.setContextDays(it) },
                                    onOpenCoach = { navController.navigate("chat") { launchSingleTop = true } },
                                    onOpenSettings = { navController.navigate("settings") },
                                    onDismissError = { viewModel.clearError() },
                                    onExportReport = {
                                        val report = viewModel.buildMarkdownReport() ?: return@DashboardScreen
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, report)
                                        }
                                        startActivity(Intent.createChooser(shareIntent, null))
                                    }
                                )
                            }
                            composable("chat") {
                                val briefingMedia by viewModel.briefingMedia.collectAsState()
                                val chatMedia by viewModel.chatMedia.collectAsState()
                                val recentEvaluations by viewModel.recentEvaluations.collectAsState()
                                ChatScreen(
                                    uiState = uiState,
                                    settings = settings,
                                    latestEvaluation = latestEvaluation,
                                    recentEvaluations = recentEvaluations,
                                    briefingMedia = briefingMedia,
                                    chatMedia = chatMedia,
                                    messages = chatMessages,
                                    onToggleCheckIn = { viewModel.toggleCheckInTag(it) },
                                    onAttachBriefingMedia = { uris, dateIso -> viewModel.attachBriefingMedia(uris, dateIso) },
                                    onAddManualNote = { dateIso -> viewModel.addManualMediaNote(dateIso) },
                                    onUpdateMediaText = { id, content -> viewModel.updateMediaText(id, content) },
                                    onDeleteMedia = { id -> viewModel.deleteMedia(id) },
                                    onEvaluateToday = { viewModel.evaluateToday(it) },
                                    onCancelBriefing = { viewModel.cancelBriefingStream() },
                                    onSendMessage = { text, uris -> viewModel.sendChatMessage(text, uris) },
                                    onCancelChat = { viewModel.cancelChatStream() }
                                )
                            }
                            composable("settings") {
                                SettingsScreen(
                                    settings = settings,
                                    uiState = uiState,
                                    onLoadModels = { key, url -> viewModel.loadModels(key, url) },
                                    onSave = { key, model, url, days, stepGoal, age, heightCm, sex, goal ->
                                        viewModel.saveSettings(key, model, url, days, stepGoal, age, heightCm?.toDouble(), sex, goal)
                                    },
                                    onCheckUpdate = { viewModel.checkForUpdates() },
                                    onInstallUpdate = { viewModel.downloadAndInstallUpdate() },
                                    onRequestPermissions = requestPermissions,
                                    onClearChat = { viewModel.clearChat() },
                                    onRevokeAiConsent = { viewModel.revokeAiConsent() },
                                    onUpdateMorningBriefing = { enabled, hour, minute ->
                                        viewModel.updateMorningBriefing(enabled, hour, minute)
                                    },
                                    onRequestBackgroundPermission = requestBackgroundPermission,
                                    onUpdateBiometricLock = { enabled ->
                                        if (enabled) isUnlocked.value = true
                                        viewModel.updateBiometricLock(enabled)
                                    },
                                    onUpdateMediaRetention = { viewModel.updateMediaRetention(it) },
                                    onRefreshPermissions = { viewModel.refreshPermissionsStatus() },
                                    onEraseAllData = { viewModel.resetAllData() }
                                )
                            }
                        }

                        FloatingPillBottomBar(
                            currentRoute = currentRoute,
                            onNavigate = { route ->
                                navController.navigate(route) { launchSingleTop = true }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 36.dp, vertical = 12.dp)
                        )
                    }
                }

                if (lockRequired) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(HealthColors.Background)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = HealthColors.Blue,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = stringResource(R.string.biometric_locked_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = HealthColors.TextPrimary
                            )
                            Button(onClick = { authenticateBiometric() }) {
                                Text(stringResource(R.string.biometric_unlock_button))
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun FloatingPillBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = HealthColors.PillBg.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, HealthColors.CardBorder),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PillNavItem(
                icon = Icons.Default.Home,
                label = stringResource(R.string.nav_home),
                selected = currentRoute == "dashboard",
                onClick = { onNavigate("dashboard") }
            )
            PillNavItem(
                icon = Icons.Default.AutoAwesome,
                label = stringResource(R.string.nav_coach),
                selected = currentRoute == "chat",
                onClick = { onNavigate("chat") }
            )
            PillNavItem(
                icon = Icons.Default.Settings,
                label = stringResource(R.string.nav_config),
                selected = currentRoute == "settings",
                onClick = { onNavigate("settings") }
            )
        }
    }
}

@Composable
private fun PillNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val color = if (selected) HealthColors.TextPrimary else HealthColors.TextSecondary
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = color
        )
    }
}
