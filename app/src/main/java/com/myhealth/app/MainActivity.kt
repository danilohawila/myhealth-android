package com.myhealth.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.health.connect.client.PermissionController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.myhealth.app.ui.ChatScreen
import com.myhealth.app.ui.DashboardScreen
import com.myhealth.app.ui.MyHealthViewModel
import com.myhealth.app.ui.SettingsScreen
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
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = currentRoute == "dashboard",
                                onClick = { navController.navigate("dashboard") { launchSingleTop = true } },
                                icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                                label = { Text("Dashboard") }
                            )
                            NavigationBarItem(
                                selected = currentRoute == "chat",
                                onClick = { navController.navigate("chat") { launchSingleTop = true } },
                                icon = { Icon(Icons.Default.Chat, contentDescription = null) },
                                label = { Text("Chat") }
                            )
                            NavigationBarItem(
                                selected = currentRoute == "settings",
                                onClick = { navController.navigate("settings") { launchSingleTop = true } },
                                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                label = { Text("Config") }
                            )
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "dashboard",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("dashboard") {
                            DashboardScreen(
                                uiState = uiState,
                                settings = settings,
                                latestEvaluation = latestEvaluation,
                                onRequestPermissions = requestPermissions,
                                onRefresh = { viewModel.refreshHealthData() },
                                onEvaluateToday = { viewModel.evaluateToday() },
                                onOpenSettings = { navController.navigate("settings") }
                            )
                        }
                        composable("chat") {
                            ChatScreen(
                                messages = chatMessages,
                                isSending = uiState.isSendingChat,
                                errorMessage = uiState.errorMessage,
                                onSendMessage = { viewModel.sendChatMessage(it) }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                settings = settings,
                                uiState = uiState,
                                onLoadModels = { key, url -> viewModel.loadModels(key, url) },
                                onSave = { key, model, url, days -> viewModel.saveSettings(key, model, url, days) },
                                onRequestPermissions = requestPermissions,
                                onClearChat = { viewModel.clearChat() }
                            )
                        }
                    }
                }
            }
        }
    }
}
