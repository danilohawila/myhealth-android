package com.myhealth.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myhealth.app.R
import com.myhealth.app.data.local.ChatMessageEntity
import com.myhealth.app.data.local.UserSettings
import com.myhealth.app.data.local.WorkoutNoteEntity
import com.myhealth.app.ui.theme.HealthColors
import java.time.LocalDate

@Composable
fun ChatScreen(
    uiState: DashboardUiState,
    settings: UserSettings,
    latestEvaluation: ChatMessageEntity?,
    workoutNotes: List<WorkoutNoteEntity>,
    messages: List<ChatMessageEntity>,
    onToggleCheckIn: (String) -> Unit,
    onPickWorkoutPhoto: (Uri, String) -> Unit,
    onSaveWorkoutNote: (String, String) -> Unit,
    onEvaluateToday: (String?) -> Unit,
    onSendMessage: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HealthColors.Background)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        // Segmented switcher: Briefing | Chat
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to stringResource(R.string.coach_tab_briefing),
                1 to stringResource(R.string.coach_tab_chat)
            ).forEach { (tabIndex, label) ->
                val selected = selectedTab == tabIndex
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) HealthColors.Blue.copy(alpha = 0.2f) else HealthColors.CardBg,
                    border = BorderStroke(
                        1.dp,
                        if (selected) HealthColors.Blue else HealthColors.CardBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { selectedTab = tabIndex }
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) HealthColors.Blue else HealthColors.TextSecondary
                        )
                    }
                }
            }
        }

        if (selectedTab == 0) {
            CoachBriefingTab(
                uiState = uiState,
                settings = settings,
                latestEvaluation = latestEvaluation,
                workoutNotes = workoutNotes,
                onToggleCheckIn = onToggleCheckIn,
                onPickWorkoutPhoto = onPickWorkoutPhoto,
                onSaveWorkoutNote = onSaveWorkoutNote,
                onEvaluateToday = onEvaluateToday
            )
        } else {
            CoachChatTab(
                messages = messages,
                isSending = uiState.isSendingChat,
                errorMessage = uiState.errorMessage,
                onSendMessage = onSendMessage
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoachBriefingTab(
    uiState: DashboardUiState,
    settings: UserSettings,
    latestEvaluation: ChatMessageEntity?,
    workoutNotes: List<WorkoutNoteEntity>,
    onToggleCheckIn: (String) -> Unit,
    onPickWorkoutPhoto: (Uri, String) -> Unit,
    onSaveWorkoutNote: (String, String) -> Unit,
    onEvaluateToday: (String?) -> Unit
) {
    val selectedCheckIns = settings.dailyCheckInTags
    var selectedWorkoutDateIso by remember { mutableStateOf(LocalDate.now().toString()) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickWorkoutPhoto(uri, selectedWorkoutDateIso)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.checkin_section_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = HealthColors.TextPrimary
            )
            Text(
                text = stringResource(R.string.checkin_section_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = HealthColors.TextSecondary
            )
        }
        val checkInOptions = listOf(
            stringResource(R.string.checkin_well_rested),
            stringResource(R.string.checkin_tired),
            stringResource(R.string.checkin_sore),
            stringResource(R.string.checkin_stressed)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            checkInOptions.forEach { tag ->
                val isSelected = tag in selectedCheckIns
                FilterChip(
                    selected = isSelected,
                    onClick = { onToggleCheckIn(tag) },
                    label = {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = HealthColors.CardBg,
                        labelColor = HealthColors.TextSecondary,
                        selectedContainerColor = HealthColors.Blue.copy(alpha = 0.2f),
                        selectedLabelColor = HealthColors.Blue
                    )
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.workout_section_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = HealthColors.TextPrimary
            )
            Text(
                text = stringResource(R.string.workout_section_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = HealthColors.TextSecondary
            )
        }

        val todayLabel = stringResource(R.string.date_today)
        val yesterdayLabel = stringResource(R.string.date_yesterday)
        val twoDaysAgoLabel = stringResource(R.string.date_2_days_ago)
        val threeDaysAgoLabel = stringResource(R.string.date_3_days_ago)
        val workoutDateOptions = remember(todayLabel, yesterdayLabel, twoDaysAgoLabel, threeDaysAgoLabel) {
            val today = LocalDate.now()
            listOf(
                today.toString() to todayLabel,
                today.minusDays(1).toString() to yesterdayLabel,
                today.minusDays(2).toString() to twoDaysAgoLabel,
                today.minusDays(3).toString() to threeDaysAgoLabel
            )
        }
        val savedDates = remember(workoutNotes) { workoutNotes.map { it.dateIso }.toSet() }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            workoutDateOptions.forEach { (dateIso, label) ->
                val isSelected = selectedWorkoutDateIso == dateIso
                val hasNote = dateIso in savedDates
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedWorkoutDateIso = dateIso },
                    label = {
                        Text(
                            text = if (hasNote) "$label •" else label,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = HealthColors.CardBg,
                        labelColor = HealthColors.TextSecondary,
                        selectedContainerColor = HealthColors.Blue.copy(alpha = 0.2f),
                        selectedLabelColor = HealthColors.Blue
                    )
                )
            }
        }

        val selectedWorkoutNote = workoutNotes
            .firstOrNull { it.dateIso == selectedWorkoutDateIso }
            ?.content
            .orEmpty()

        OutlinedButton(
            onClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            enabled = !uiState.isExtractingWorkout,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, HealthColors.CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (uiState.isExtractingWorkout) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = HealthColors.Blue,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Icon(
                    Icons.Default.PhotoCamera,
                    contentDescription = null,
                    tint = HealthColors.Blue,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when {
                    uiState.isExtractingWorkout -> stringResource(R.string.ocr_reading)
                    selectedWorkoutNote.isNotBlank() -> stringResource(R.string.ocr_replace_photo)
                    else -> stringResource(R.string.ocr_attach_photo)
                },
                color = HealthColors.TextPrimary
            )
        }

        if (selectedWorkoutNote.isNotBlank()) {
            OutlinedTextField(
                value = selectedWorkoutNote,
                onValueChange = { onSaveWorkoutNote(selectedWorkoutDateIso, it) },
                label = { Text(stringResource(R.string.workout_note_label_fmt, selectedWorkoutDateIso)) },
                maxLines = 6,
                trailingIcon = {
                    IconButton(onClick = { onSaveWorkoutNote(selectedWorkoutDateIso, "") }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_clear_workout),
                            tint = HealthColors.TextSecondary
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = {
                val checkIn = selectedCheckIns.takeIf { it.isNotEmpty() }?.joinToString(", ")
                onEvaluateToday(checkIn)
            },
            enabled = !uiState.isEvaluating,
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = HealthColors.Blue,
                contentColor = Color(0xFF041324)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            if (uiState.isEvaluating) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = Color(0xFF041324),
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (uiState.isEvaluating) stringResource(R.string.coach_analyzing) else stringResource(R.string.coach_evaluate_today),
                fontWeight = FontWeight.Bold
            )
        }

        uiState.errorMessage?.let { err ->
            Text(
                text = err,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (latestEvaluation != null) {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, HealthColors.CardBorder),
                colors = CardDefaults.cardColors(containerColor = HealthColors.CardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = HealthColors.Purple,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.coach_briefing_title_fmt, settings.selectedModel),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = HealthColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val formattedTime = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault())
                                .format(java.util.Date(latestEvaluation.timestampMs))
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = HealthColors.TextSecondary
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HealthColors.Purple.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "${latestEvaluation.windowDays}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HealthColors.Purple,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = cleanChatMarkdown(latestEvaluation.content),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HealthColors.TextPrimary,
                        lineHeight = 22.sp
                    )
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, HealthColors.CardBorder),
                colors = CardDefaults.cardColors(containerColor = HealthColors.CardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.coach_briefing_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HealthColors.TextSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(84.dp))
    }
}

@Composable
private fun CoachChatTab(
    messages: List<ChatMessageEntity>,
    isSending: Boolean,
    errorMessage: String?,
    onSendMessage: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val suggestions = listOf(
        stringResource(R.string.chat_suggestion_sleep),
        stringResource(R.string.chat_suggestion_train),
        stringResource(R.string.chat_suggestion_steps)
    )

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { suggestion ->
                AssistChip(
                    onClick = { onSendMessage(suggestion) },
                    label = { Text(suggestion, color = HealthColors.TextPrimary) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = HealthColors.CardBg
                    ),
                    border = BorderStroke(1.dp, HealthColors.CardBorder)
                )
            }
        }

        errorMessage?.let { err ->
            Text(
                text = err,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Card(
                        modifier = Modifier.widthIn(max = 310.dp),
                        shape = RoundedCornerShape(18.dp),
                        border = if (isUser) null else BorderStroke(1.dp, HealthColors.CardBorder),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUser) {
                                HealthColors.Blue.copy(alpha = 0.22f)
                            } else {
                                HealthColors.CardBg
                            }
                        )
                    ) {
                        Text(
                            text = if (isUser) msg.content else cleanChatMarkdown(msg.content),
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = HealthColors.TextPrimary
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(stringResource(R.string.chat_placeholder), color = HealthColors.TextSecondary) },
                modifier = Modifier.weight(1f),
                maxLines = 3,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = HealthColors.TextPrimary,
                    unfocusedTextColor = HealthColors.TextPrimary,
                    focusedBorderColor = HealthColors.Blue,
                    unfocusedBorderColor = HealthColors.CardBorder,
                    focusedContainerColor = HealthColors.CardBg,
                    unfocusedContainerColor = HealthColors.CardBg
                )
            )
            Spacer(modifier = Modifier.padding(4.dp))
            if (isSending) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(8.dp),
                    color = HealthColors.Blue
                )
            } else {
                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onSendMessage(input)
                            input = ""
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.cd_send),
                        tint = HealthColors.Blue
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(84.dp))
    }
}

private fun cleanChatMarkdown(text: String): String {
    return text
        .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
        .replace("**", "")
        .replace("__", "")
        .replace("`", "")
        .trim()
}
