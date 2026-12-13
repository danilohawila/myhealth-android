package com.myhealth.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.myhealth.app.R
import com.myhealth.app.data.local.ProfileOptions
import com.myhealth.app.data.local.UserSettings
import com.myhealth.app.ui.theme.HealthColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    uiState: DashboardUiState,
    onLoadModels: (String, String) -> Unit,
    onSave: (String, String, String, Int, Long, Int?, Int?, String, String) -> Unit,
    onCheckUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onRequestPermissions: () -> Unit,
    onClearChat: () -> Unit,
    onRevokeAiConsent: () -> Unit = {},
    onUpdateMorningBriefing: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onRequestBackgroundPermission: () -> Unit = {},
    onUpdateBiometricLock: (Boolean) -> Unit = {},
    onUpdateMediaRetention: (Int) -> Unit = {},
    onRefreshPermissions: () -> Unit = {},
    onEraseAllData: () -> Unit = {}
) {
    val lifecycleOwner = LocalContext.current as? LifecycleOwner
    var resumeTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
                onRefreshPermissions()
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }
    var apiKey by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var baseUrl by remember(settings.baseUrl) { mutableStateOf(settings.baseUrl) }
    var selectedModel by remember(settings.selectedModel) { mutableStateOf(settings.selectedModel) }
    var contextDays by remember(settings.contextDays) { mutableIntStateOf(settings.contextDays) }
    var stepGoalText by remember(settings.stepGoal) { mutableStateOf(settings.stepGoal.toString()) }
    var ageText by remember(settings.age) { mutableStateOf(settings.age?.toString() ?: "") }
    var heightCmText by remember(settings.heightCm) { mutableStateOf(settings.heightCm?.toInt()?.toString() ?: "") }
    var biologicalSex by remember(settings.biologicalSex) { mutableStateOf(settings.biologicalSex) }
    var goal by remember(settings.goal) { mutableStateOf(settings.goal) }
    var modelDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.availableModels) {
        if (uiState.availableModels.isNotEmpty() && selectedModel !in uiState.availableModels) {
            selectedModel = uiState.availableModels.first()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = HealthColors.TextPrimary,
        unfocusedTextColor = HealthColors.TextPrimary,
        focusedBorderColor = HealthColors.Blue,
        unfocusedBorderColor = HealthColors.CardBorder,
        focusedLabelColor = HealthColors.Blue,
        unfocusedLabelColor = HealthColors.TextSecondary,
        focusedContainerColor = HealthColors.CardBg,
        unfocusedContainerColor = HealthColors.CardBg
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HealthColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = HealthColors.TextPrimary
        )

        // 1. Perfil e objetivos
        SectionHeader(stringResource(R.string.profile_goals_title))

        OutlinedTextField(
            value = stepGoalText,
            onValueChange = { stepGoalText = it.filter { c -> c.isDigit() } },
            label = { Text(stringResource(R.string.label_step_goal)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = ageText,
                onValueChange = { ageText = it.filter { c -> c.isDigit() } },
                label = { Text(stringResource(R.string.label_age)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = heightCmText,
                onValueChange = { heightCmText = it.filter { c -> c.isDigit() } },
                label = { Text(stringResource(R.string.label_height_cm)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = stringResource(R.string.label_sex),
            style = MaterialTheme.typography.labelLarge,
            color = HealthColors.TextPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("M", "F").forEach { sex ->
                FilterChip(
                    selected = biologicalSex == sex,
                    onClick = { biologicalSex = sex },
                    label = { Text(sex) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = HealthColors.CardBg,
                        labelColor = HealthColors.TextSecondary,
                        selectedContainerColor = HealthColors.Blue.copy(alpha = 0.2f),
                        selectedLabelColor = HealthColors.Blue
                    )
                )
            }
        }

        Text(
            text = stringResource(R.string.label_goal),
            style = MaterialTheme.typography.labelLarge,
            color = HealthColors.TextPrimary
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                ProfileOptions.GOAL_LOSE_FAT to stringResource(R.string.goal_lose_fat),
                ProfileOptions.GOAL_GAIN_MUSCLE to stringResource(R.string.goal_gain_muscle),
                ProfileOptions.GOAL_CONDITIONING to stringResource(R.string.goal_conditioning),
                ProfileOptions.GOAL_GENERAL_HEALTH to stringResource(R.string.goal_general_health)
            ).forEach { (key, label) ->
                FilterChip(
                    selected = goal == key,
                    onClick = { goal = key },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = HealthColors.CardBg,
                        labelColor = HealthColors.TextSecondary,
                        selectedContainerColor = HealthColors.Blue.copy(alpha = 0.2f),
                        selectedLabelColor = HealthColors.Blue
                    )
                )
            }
        }

        Text(
            text = stringResource(R.string.analysis_window_days),
            style = MaterialTheme.typography.labelLarge,
            color = HealthColors.TextPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 7, 14, 30).forEach { days ->
                FilterChip(
                    selected = contextDays == days,
                    onClick = { contextDays = days },
                    label = { Text("${days}d") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = HealthColors.CardBg,
                        labelColor = HealthColors.TextSecondary,
                        selectedContainerColor = HealthColors.Blue.copy(alpha = 0.2f),
                        selectedLabelColor = HealthColors.Blue
                    )
                )
            }
        }

        // 2. Coach IA
        SectionHeader(stringResource(R.string.settings_section_ai))
        Text(
            text = stringResource(R.string.settings_section_ai_hint),
            style = MaterialTheme.typography.bodySmall,
            color = HealthColors.TextSecondary
        )

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text(stringResource(R.string.label_api_key)) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        val isBaseUrlValid = remember(baseUrl) {
            com.myhealth.app.data.ai.OpenCodeGoClient.isValidBaseUrl(baseUrl)
        }

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = { Text(stringResource(R.string.label_base_url)) },
            isError = baseUrl.isNotBlank() && !isBaseUrlValid,
            supportingText = if (baseUrl.isNotBlank() && !isBaseUrlValid) {
                { Text(stringResource(R.string.err_invalid_base_url), color = MaterialTheme.colorScheme.error) }
            } else null,
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedButton(
            onClick = { onLoadModels(apiKey, baseUrl) },
            enabled = !uiState.isLoadingModels && isBaseUrlValid,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (uiState.isLoadingModels) stringResource(R.string.loading_models)
                else stringResource(R.string.test_load_models)
            )
        }

        ExposedDropdownMenuBox(
            expanded = modelDropdownExpanded,
            onExpandedChange = { modelDropdownExpanded = !modelDropdownExpanded }
        ) {
            OutlinedTextField(
                value = selectedModel,
                onValueChange = { selectedModel = it },
                label = { Text(stringResource(R.string.label_model)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelDropdownExpanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            if (uiState.availableModels.isNotEmpty()) {
                ExposedDropdownMenu(
                    expanded = modelDropdownExpanded,
                    onDismissRequest = { modelDropdownExpanded = false }
                ) {
                    uiState.availableModels.forEach { modelId ->
                        DropdownMenuItem(
                            text = { Text(modelId) },
                            onClick = {
                                selectedModel = modelId
                                modelDropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }

        uiState.statusMessage?.let { msg ->
            Text(text = msg, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        }
        uiState.errorMessage?.let { err ->
            Text(text = err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        if (settings.aiDataConsentAccepted) {
            OutlinedButton(
                onClick = onRevokeAiConsent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.revoke_ai_consent))
            }
        }

        val notifPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { _ ->
            onUpdateMorningBriefing(true, settings.morningBriefingHour, settings.morningBriefingMinute)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(R.string.morning_briefing_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = HealthColors.TextPrimary
                )
                Text(
                    text = stringResource(R.string.morning_briefing_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = HealthColors.TextSecondary
                )
            }
            Switch(
                checked = settings.morningBriefingEnabled,
                onCheckedChange = { checked ->
                    if (checked && Build.VERSION.SDK_INT >= 33) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onUpdateMorningBriefing(checked, settings.morningBriefingHour, settings.morningBriefingMinute)
                    }
                }
            )
        }

        if (settings.morningBriefingEnabled) {
            Text(
                text = stringResource(R.string.morning_briefing_time_label),
                style = MaterialTheme.typography.labelLarge,
                color = HealthColors.TextPrimary
            )
            val timeOptions = listOf(6 to 30, 7 to 0, 7 to 30, 8 to 0, 8 to 30)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                timeOptions.forEach { (h, m) ->
                    val label = "%02d:%02d".format(h, m)
                    val selected = settings.morningBriefingHour == h && settings.morningBriefingMinute == m
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateMorningBriefing(true, h, m) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = HealthColors.CardBg,
                            labelColor = HealthColors.TextSecondary,
                            selectedContainerColor = HealthColors.Blue.copy(alpha = 0.2f),
                            selectedLabelColor = HealthColors.Blue
                        )
                    )
                }
            }
            if (uiState.hasBackgroundHealthPermission) {
                Text(
                    text = stringResource(R.string.morning_briefing_bg_granted),
                    style = MaterialTheme.typography.bodySmall,
                    color = HealthColors.Green
                )
            } else {
                Text(
                    text = stringResource(R.string.morning_briefing_bg_missing),
                    style = MaterialTheme.typography.bodySmall,
                    color = HealthColors.Yellow
                )
                OutlinedButton(
                    onClick = onRequestBackgroundPermission,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.morning_briefing_bg_grant_btn))
                }
            }
            val context = LocalContext.current
            val hasNotifPermission = remember(context, resumeTick) {
                Build.VERSION.SDK_INT < 33 ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            }
            if (!hasNotifPermission) {
                Text(
                    text = stringResource(R.string.morning_briefing_notif_denied),
                    style = MaterialTheme.typography.bodySmall,
                    color = HealthColors.Yellow
                )
            }
            if (settings.morningBriefingLastRunMs > 0L) {
                val formattedRun = remember(settings.morningBriefingLastRunMs) {
                    java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault())
                        .format(java.util.Date(settings.morningBriefingLastRunMs))
                }
                Text(
                    text = stringResource(R.string.morning_briefing_last_run_fmt, formattedRun, settings.morningBriefingLastStatus),
                    style = MaterialTheme.typography.bodySmall,
                    color = HealthColors.TextSecondary
                )
            }
            val ignoringBatteryOpt = remember(context, resumeTick) {
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
            }
            if (!ignoringBatteryOpt) {
                Text(
                    text = stringResource(R.string.morning_briefing_battery_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = HealthColors.TextSecondary
                )
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.morning_briefing_battery_btn))
                }
            }
        }

        val isDirty = apiKey != settings.apiKey ||
            baseUrl != settings.baseUrl ||
            selectedModel != settings.selectedModel ||
            contextDays != settings.contextDays ||
            stepGoalText != settings.stepGoal.toString() ||
            ageText != (settings.age?.toString() ?: "") ||
            heightCmText.toIntOrNull() != settings.heightCm?.toInt() ||
            biologicalSex != settings.biologicalSex ||
            goal != settings.goal

        if (isDirty) {
            Text(
                text = stringResource(R.string.settings_unsaved_changes),
                color = HealthColors.Yellow,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Button(
            onClick = {
                val parsedSteps = stepGoalText.toLongOrNull()?.coerceAtLeast(1000L) ?: 8000L
                val parsedAge = ageText.toIntOrNull()
                val parsedHeight = heightCmText.toIntOrNull()
                onSave(
                    apiKey,
                    selectedModel,
                    baseUrl,
                    contextDays,
                    parsedSteps,
                    parsedAge,
                    parsedHeight,
                    biologicalSex,
                    goal
                )
            },
            enabled = isDirty && isBaseUrlValid,
            colors = ButtonDefaults.buttonColors(
                containerColor = HealthColors.Blue,
                contentColor = Color(0xFF041324)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.save_settings), fontWeight = FontWeight.Bold)
        }

        // 3. App
        SectionHeader(stringResource(R.string.settings_section_app))

        Text(
            text = stringResource(R.string.app_update_title),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = HealthColors.TextPrimary
        )
        Text(
            text = stringResource(R.string.current_version_fmt, uiState.currentVersion),
            style = MaterialTheme.typography.bodySmall,
            color = HealthColors.TextSecondary
        )
        OutlinedButton(
            onClick = onCheckUpdate,
            enabled = !uiState.isCheckingUpdate && !uiState.isDownloadingUpdate,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (uiState.isCheckingUpdate) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                if (uiState.isCheckingUpdate) stringResource(R.string.checking_updates)
                else stringResource(R.string.check_updates)
            )
        }
        uiState.updateStatusMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = if (uiState.availableRelease != null) HealthColors.Blue else HealthColors.TextSecondary
            )
        }
        uiState.availableRelease?.let { release ->
            Button(
                onClick = onInstallUpdate,
                enabled = !uiState.isDownloadingUpdate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = HealthColors.Blue,
                    contentColor = Color(0xFF041324)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isDownloadingUpdate) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = Color(0xFF041324), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (uiState.isDownloadingUpdate) {
                        stringResource(R.string.downloading_version_fmt, release.tagName)
                    } else {
                        stringResource(R.string.download_install_version_fmt, release.tagName)
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = onRequestPermissions,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.hc_permissions_button))
        }

        OutlinedButton(
            onClick = onClearChat,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.clear_chat_button))
        }

        val appContext = LocalContext.current
        val canUseBiometric = remember(appContext, resumeTick) {
            BiometricManager.from(appContext).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            ) == BiometricManager.BIOMETRIC_SUCCESS
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stringResource(R.string.biometric_lock_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = HealthColors.TextPrimary
                )
                Text(
                    text = if (canUseBiometric) {
                        stringResource(R.string.biometric_lock_subtitle)
                    } else {
                        stringResource(R.string.biometric_unavailable)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = HealthColors.TextSecondary
                )
            }
            Switch(
                checked = settings.biometricLockEnabled,
                enabled = canUseBiometric,
                onCheckedChange = { onUpdateBiometricLock(it) }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.media_retention_title),
                style = MaterialTheme.typography.labelLarge,
                color = HealthColors.TextPrimary
            )
            Text(
                text = stringResource(R.string.media_retention_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = HealthColors.TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7, 30, 90).forEach { days ->
                    FilterChip(
                        selected = settings.mediaRetentionDays == days,
                        onClick = { onUpdateMediaRetention(days) },
                        label = { Text("${days}d") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = HealthColors.CardBg,
                            labelColor = HealthColors.TextSecondary,
                            selectedContainerColor = HealthColors.Blue.copy(alpha = 0.2f),
                            selectedLabelColor = HealthColors.Blue
                        )
                    )
                }
            }
        }

        var showEraseConfirm by remember { mutableStateOf(false) }
        OutlinedButton(
            onClick = { showEraseConfirm = true },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.erase_all_data_button))
        }

        if (showEraseConfirm) {
            AlertDialog(
                onDismissRequest = { showEraseConfirm = false },
                title = { Text(stringResource(R.string.erase_all_data_title)) },
                text = { Text(stringResource(R.string.erase_all_data_body)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showEraseConfirm = false
                            onEraseAllData()
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.erase_all_data_confirm),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEraseConfirm = false }) {
                        Text(stringResource(R.string.ai_consent_cancel))
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(84.dp))
    }
}

@Composable
private fun SectionHeader(text: String) {
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = HealthColors.TextPrimary
    )
}
