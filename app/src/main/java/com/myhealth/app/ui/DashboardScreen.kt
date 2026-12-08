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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myhealth.app.data.local.ChatMessageEntity
import com.myhealth.app.data.local.UserSettings

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    settings: UserSettings,
    latestEvaluation: ChatMessageEntity?,
    onRequestPermissions: () -> Unit,
    onRefresh: () -> Unit,
    onEvaluateToday: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MyHealth",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = "Atualizar")
            }
        }

        if (!uiState.isHealthConnectAvailable) {
            BannerCard(
                title = "Health Connect indisponível",
                body = "Instale ou atualize o app Health Connect na Play Store para sincronizar seu Galaxy Watch / Samsung Health."
            )
        } else if (!uiState.hasPermissions) {
            BannerCard(
                title = "Permissões necessárias",
                body = "Conceda acesso de leitura ao Health Connect para visualizar passos, sono, treinos e vitais.",
                actionLabel = "Conceder permissões",
                onAction = onRequestPermissions
            )
        }

        if (settings.apiKey.isBlank()) {
            BannerCard(
                title = "OpenCode Go não configurado",
                body = "Adicione sua API Key na aba Config para ativar avaliações diárias e o chat com IA.",
                actionLabel = "Ir para Config",
                onAction = onOpenSettings
            )
        }

        uiState.errorMessage?.let { err ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (uiState.isLoadingMetrics) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
            }
        }

        val payload = uiState.healthContext
        if (payload != null) {
            val today = payload.today
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Passos Hoje",
                    value = "${today.steps}",
                    subtitle = "Média ${payload.windowDays}d: ${payload.avgDailySteps}",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Sono",
                    value = today.sleep?.let { formatMinutes(it.totalMinutes) } ?: "—",
                    subtitle = payload.avgSleepMinutes?.let { "Média: ${formatMinutes(it)}" } ?: "Sem registro",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "FC / HRV",
                    value = today.vitals?.avgHr?.let { "${it.toInt()} bpm" } ?: "—",
                    subtitle = today.vitals?.hrvRmssdMs?.let { "HRV: $it ms" } ?: "SpO2: ${today.vitals?.avgSpo2Pct ?: "—"}%",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Peso",
                    value = payload.latestBody?.weightKg?.let { "$it kg" } ?: "—",
                    subtitle = payload.latestBody?.bodyFatPct?.let { "Gordura: $it%" } ?: "${payload.recentWorkouts.size} treinos (${payload.windowDays}d)",
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = onEvaluateToday,
                enabled = !uiState.isEvaluating,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isEvaluating) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.height(18.dp)
                    )
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                }
                Spacer(modifier = Modifier.padding(4.dp))
                Text(if (uiState.isEvaluating) "Analisando com OpenCode Go..." else "Avaliar meu dia com IA")
            }
        }

        if (latestEvaluation != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Avaliação Diária (${settings.selectedModel})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = latestEvaluation.content,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BannerCard(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = body, style = MaterialTheme.typography.bodySmall)
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

private fun formatMinutes(minutes: Long): String {
    val h = minutes / 60
    val m = minutes % 60
    return "${h}h${m.toString().padStart(2, '0')}m"
}
