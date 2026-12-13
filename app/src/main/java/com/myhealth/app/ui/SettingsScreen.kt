package com.myhealth.app.ui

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.myhealth.app.R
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
    onClearChat: () -> Unit
) {
    var apiKey by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var baseUrl by remember(settings.baseUrl) { mutableStateOf(settings.baseUrl) }
    var selectedModel by remember(settings.selectedModel) { mutableStateOf(settings.selectedModel) }
    var contextDays by remember(settings.contextDays) { mutableIntStateOf(settings.contextDays) }
    var stepGoalText by remember(settings.stepGoal) { mutableStateOf(settings.stepGoal.toString()) }
    var ageText by remember(settings.age) { mutableStateOf(settings.age?.toString() ?: "") }
    var heightCmText by remember(settings.heightCm) { mutableStateOf(settings.heightCm?.toString() ?: "") }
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

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text(stringResource(R.string.label_api_key)) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = { Text(stringResource(R.string.label_base_url)) },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedButton(
            onClick = { onLoadModels(apiKey, baseUrl) },
            enabled = !uiState.isLoadingModels,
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

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.profile_goals_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = HealthColors.TextPrimary
        )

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
                stringResource(R.string.goal_lose_fat),
                stringResource(R.string.goal_gain_muscle),
                stringResource(R.string.goal_conditioning),
                stringResource(R.string.goal_general_health)
            ).forEach { item ->
                FilterChip(
                    selected = goal == item,
                    onClick = { goal = item },
                    label = { Text(item) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = HealthColors.CardBg,
                        labelColor = HealthColors.TextSecondary,
                        selectedContainerColor = HealthColors.Blue.copy(alpha = 0.2f),
                        selectedLabelColor = HealthColors.Blue
                    )
                )
            }
        }

        uiState.statusMessage?.let { msg ->
            Text(text = msg, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
        }
        uiState.errorMessage?.let { err ->
            Text(text = err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
            colors = ButtonDefaults.buttonColors(
                containerColor = HealthColors.Blue,
                contentColor = Color(0xFF041324)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.save_settings), fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.app_update_title),
            style = MaterialTheme.typography.titleMedium,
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

        Spacer(modifier = Modifier.height(84.dp))
    }
}
