package com.myhealth.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

class MainActivity : ComponentActivity() {
    private val viewModel: MyHealthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MyHealthTheme {
                val navController = rememberNavController()
                val uiState by viewModel.uiState.collectAsState()
                val settings by viewModel.settings.collectAsState()
                val chatMessages by viewModel.chatMessages.collectAsState()
                val latestEvaluation by viewModel.latestEvaluation.collectAsState()

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = PermissionController.createRequestPermissionResultContract()
                ) {
                    viewModel.refreshHealthData()
                }

                val requestPermissions = {
                    permissionLauncher.launch(viewModel.healthManager.requiredPermissions)
                }

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: "dashboard"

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
                            startDestination = "dashboard",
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
                                    onOpenSettings = { navController.navigate("settings") }
                                )
                            }
                            composable("chat") {
                                val workoutNotes by viewModel.workoutNotes.collectAsState()
                                ChatScreen(
                                    uiState = uiState,
                                    settings = settings,
                                    latestEvaluation = latestEvaluation,
                                    workoutNotes = workoutNotes,
                                    messages = chatMessages,
                                    onToggleCheckIn = { viewModel.toggleCheckInTag(it) },
                                    onPickWorkoutPhoto = { uri, dateIso -> viewModel.extractWorkoutFromPhoto(uri, dateIso) },
                                    onSaveWorkoutNote = { dateIso, content -> viewModel.saveWorkoutNote(dateIso, content) },
                                    onEvaluateToday = { viewModel.evaluateToday(it) },
                                    onSendMessage = { viewModel.sendChatMessage(it) }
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
                                    onClearChat = { viewModel.clearChat() }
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
