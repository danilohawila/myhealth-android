package com.myhealth.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.myhealth.app.data.local.UserSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    uiState: DashboardUiState,
    onLoadModels: (String, String) -> Unit,
    onSave: (String, String, String, Int) -> Unit,
    onRequestPermissions: () -> Unit,
    onClearChat: () -> Unit
) {
    var apiKey by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var baseUrl by remember(settings.baseUrl) { mutableStateOf(settings.baseUrl) }
    var selectedModel by remember(settings.selectedModel) { mutableStateOf(settings.selectedModel) }
    var contextDays by remember(settings.contextDays) { mutableIntStateOf(settings.contextDays) }
    var modelDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.availableModels) {
        if (uiState.availableModels.isNotEmpty() && selectedModel !in uiState.availableModels) {
            selectedModel = uiState.availableModels.first()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Configurações",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text("OpenCode Go API Key") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = { Text("Base URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedButton(
            onClick = { onLoadModels(apiKey, baseUrl) },
            enabled = !uiState.isLoadingModels,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (uiState.isLoadingModels) "Carregando modelos..." else "Testar & Carregar Modelos")
        }

        ExposedDropdownMenuBox(
            expanded = modelDropdownExpanded,
            onExpandedChange = { modelDropdownExpanded = !modelDropdownExpanded }
        ) {
            OutlinedTextField(
                value = selectedModel,
                onValueChange = { selectedModel = it },
                label = { Text("Modelo OpenCode Go") },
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

        Text(text = "Janela de análise (dias)", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 7, 14, 30).forEach { days ->
                FilterChip(
                    selected = contextDays == days,
                    onClick = { contextDays = days },
                    label = { Text("${days}d") }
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
            onClick = { onSave(apiKey, selectedModel, baseUrl, contextDays) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Salvar configurações")
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = onRequestPermissions,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Permissões do Health Connect")
        }

        OutlinedButton(
            onClick = onClearChat,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Limpar histórico do chat")
        }
    }
}
