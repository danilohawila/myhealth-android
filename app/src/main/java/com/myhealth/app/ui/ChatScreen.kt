package com.myhealth.app.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myhealth.app.R
import com.myhealth.app.data.local.ChatMessageEntity
import com.myhealth.app.data.local.MediaAttachmentEntity
import com.myhealth.app.data.local.MediaStorage
import com.myhealth.app.data.local.ProfileOptions
import com.myhealth.app.data.local.UserSettings
import com.myhealth.app.ui.theme.HealthColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun ChatScreen(
    uiState: DashboardUiState,
    settings: UserSettings,
    latestEvaluation: ChatMessageEntity?,
    recentEvaluations: List<ChatMessageEntity> = emptyList(),
    briefingMedia: List<MediaAttachmentEntity>,
    chatMedia: List<MediaAttachmentEntity>,
    messages: List<ChatMessageEntity>,
    onToggleCheckIn: (String) -> Unit,
    onAttachBriefingMedia: (List<Uri>, String) -> Unit,
    onAddManualNote: (String) -> Unit = {},
    onUpdateMediaText: (Long, String) -> Unit,
    onDeleteMedia: (Long) -> Unit,
    onEvaluateToday: (String?) -> Unit,
    onCancelBriefing: () -> Unit = {},
    onSendMessage: (String, List<Uri>) -> Unit,
    onCancelChat: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var lightboxPath by remember { mutableStateOf<String?>(null) }

    lightboxPath?.let { path ->
        MediaLightboxDialog(filePath = path, onDismiss = { lightboxPath = null })
    }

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
                recentEvaluations = recentEvaluations,
                briefingMedia = briefingMedia,
                onToggleCheckIn = onToggleCheckIn,
                onAttachBriefingMedia = onAttachBriefingMedia,
                onAddManualNote = onAddManualNote,
                onUpdateMediaText = onUpdateMediaText,
                onDeleteMedia = onDeleteMedia,
                onEvaluateToday = onEvaluateToday,
                onCancelBriefing = onCancelBriefing,
                onOpenImage = { lightboxPath = it }
            )
        } else {
            CoachChatTab(
                messages = messages,
                chatMedia = chatMedia,
                streamingText = uiState.streamingChatText,
                isSending = uiState.isSendingChat,
                errorMessage = uiState.errorMessage,
                onSendMessage = onSendMessage,
                onCancelChat = onCancelChat,
                onOpenImage = { lightboxPath = it }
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
    recentEvaluations: List<ChatMessageEntity> = emptyList(),
    briefingMedia: List<MediaAttachmentEntity>,
    onToggleCheckIn: (String) -> Unit,
    onAttachBriefingMedia: (List<Uri>, String) -> Unit,
    onAddManualNote: (String) -> Unit,
    onUpdateMediaText: (Long, String) -> Unit,
    onDeleteMedia: (Long) -> Unit,
    onEvaluateToday: (String?) -> Unit,
    onCancelBriefing: () -> Unit,
    onOpenImage: (String) -> Unit
) {
    val context = LocalContext.current
    val selectedCheckIns = settings.dailyCheckInTags
    var selectedWorkoutDateIso by remember { mutableStateOf(LocalDate.now().toString()) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (ok && uri != null) {
            onAttachBriefingMedia(listOf(uri), selectedWorkoutDateIso)
        }
    }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uris = extractImageUris(result.data)
            if (uris.isNotEmpty()) {
                onAttachBriefingMedia(uris.take(5), selectedWorkoutDateIso)
            }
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
            ProfileOptions.CHECKIN_WELL_RESTED to stringResource(R.string.checkin_well_rested),
            ProfileOptions.CHECKIN_TIRED to stringResource(R.string.checkin_tired),
            ProfileOptions.CHECKIN_SORE to stringResource(R.string.checkin_sore),
            ProfileOptions.CHECKIN_STRESSED to stringResource(R.string.checkin_stressed)
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            checkInOptions.forEach { (key, label) ->
                val isSelected = key in selectedCheckIns
                FilterChip(
                    selected = isSelected,
                    onClick = { onToggleCheckIn(key) },
                    label = {
                        Text(
                            text = label,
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
        val countsByDate = remember(briefingMedia) {
            briefingMedia.groupingBy { it.dateIso }.eachCount()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            workoutDateOptions.forEach { (dateIso, label) ->
                val isSelected = selectedWorkoutDateIso == dateIso
                val count = countsByDate[dateIso] ?: 0
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedWorkoutDateIso = dateIso },
                    label = {
                        Text(
                            text = when {
                                count > 1 -> "$label • $count"
                                count == 1 -> "$label •"
                                else -> label
                            },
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

        val mediaForSelectedDate = remember(briefingMedia, selectedWorkoutDateIso) {
            briefingMedia.filter { it.dateIso == selectedWorkoutDateIso }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    runCatching {
                        val uri = MediaStorage.createCameraCaptureUri(context)
                        pendingCameraUri = uri
                        cameraLauncher.launch(uri)
                    }.onFailure { e ->
                        Toast.makeText(
                            context,
                            "Erro ao abrir câmera: ${e.javaClass.simpleName}: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                enabled = !uiState.isExtractingWorkout,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, HealthColors.CardBorder),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = HealthColors.Blue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.media_camera_btn), color = HealthColors.TextPrimary, maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    launchGalleryPicker(context, photoPickerLauncher)
                },
                enabled = !uiState.isExtractingWorkout,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, HealthColors.CardBorder),
                modifier = Modifier.weight(1f)
            ) {
                if (uiState.isExtractingWorkout) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = HealthColors.Blue, modifier = Modifier.size(16.dp))
                } else {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = HealthColors.Blue, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (uiState.isExtractingWorkout) stringResource(R.string.ocr_reading) else stringResource(R.string.media_gallery_btn),
                    color = HealthColors.TextPrimary,
                    maxLines = 1
                )
            }
            OutlinedButton(
                onClick = { onAddManualNote(selectedWorkoutDateIso) },
                enabled = !uiState.isExtractingWorkout,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, HealthColors.CardBorder)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = HealthColors.Blue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.media_note_btn), color = HealthColors.TextPrimary, maxLines = 1)
            }
        }

        mediaForSelectedDate.forEach { item ->
            BriefingMediaCard(
                item = item,
                dateIso = selectedWorkoutDateIso,
                onUpdateText = onUpdateMediaText,
                onDelete = onDeleteMedia,
                onOpenImage = onOpenImage
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                    .weight(1f)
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
            if (uiState.isEvaluating) {
                OutlinedButton(
                    onClick = onCancelBriefing,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.height(50.dp)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = stringResource(R.string.stop_generation), tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        uiState.errorMessage?.let { err ->
            Text(
                text = err,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (uiState.isEvaluating && !uiState.streamingBriefingText.isNullOrBlank()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, HealthColors.Blue.copy(alpha = 0.5f)),
                colors = CardDefaults.cardColors(containerColor = HealthColors.CardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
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
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = HealthColors.Blue.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = stringResource(R.string.coach_streaming),
                                style = MaterialTheme.typography.labelSmall,
                                color = HealthColors.Blue,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    MarkdownText(
                        markdown = uiState.streamingBriefingText,
                        color = HealthColors.TextPrimary,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp)
                    )
                }
            }
        } else if (latestEvaluation != null) {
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
                    MarkdownText(
                        markdown = latestEvaluation.content,
                        color = HealthColors.TextPrimary,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TextActionRow(text = latestEvaluation.content)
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

        if (recentEvaluations.size > 1) {
            var historyExpanded by remember { mutableStateOf(false) }
            var expandedId by remember { mutableStateOf<Long?>(null) }
            val older = recentEvaluations.drop(1)

            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HealthColors.CardBorder),
                colors = CardDefaults.cardColors(containerColor = HealthColors.CardBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { historyExpanded = !historyExpanded }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.previous_briefings_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = HealthColors.TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.previous_briefings_count_fmt, older.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = HealthColors.Blue
                    )
                }
            }

            if (historyExpanded) {
                older.forEach { eval ->
                    val isItemExpanded = expandedId == eval.id
                    val formattedTime = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault())
                        .format(java.util.Date(eval.timestampMs))
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HealthColors.CardBorder),
                        colors = CardDefaults.cardColors(containerColor = HealthColors.CardBg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedId = if (isItemExpanded) null else eval.id }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formattedTime,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = HealthColors.TextPrimary
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = HealthColors.Purple.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "${eval.windowDays}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HealthColors.Purple,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (isItemExpanded) {
                                Spacer(modifier = Modifier.height(8.dp))
                                MarkdownText(
                                    markdown = eval.content,
                                    color = HealthColors.TextPrimary,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(84.dp))
    }
}

private fun extractImageUris(data: Intent?): List<Uri> {
    if (data == null) return emptyList()
    val clip = data.clipData
    if (clip != null) {
        return (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
    }
    return listOfNotNull(data.data)
}

private fun launchGalleryPicker(
    context: Context,
    launcher: ActivityResultLauncher<Intent>
) {
    val candidates = listOf(
        Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        },
        Intent.createChooser(
            Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            },
            null
        ),
        Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
    )
    var lastError: Throwable? = null
    for (intent in candidates) {
        val result = runCatching { launcher.launch(intent) }
        if (result.isSuccess) return
        lastError = result.exceptionOrNull()
    }
    Toast.makeText(
        context,
        "Erro ao abrir galeria: ${lastError?.javaClass?.simpleName}: ${lastError?.message}",
        Toast.LENGTH_LONG
    ).show()
}

@Composable
private fun CoachChatTab(
    messages: List<ChatMessageEntity>,
    chatMedia: List<MediaAttachmentEntity>,
    streamingText: String? = null,
    isSending: Boolean,
    errorMessage: String?,
    onSendMessage: (String, List<Uri>) -> Unit,
    onCancelChat: () -> Unit,
    onOpenImage: (String) -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var pendingImages by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val chatCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (ok && uri != null) {
            pendingImages = (pendingImages + uri).distinct().take(4)
        }
    }
    val chatPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uris = extractImageUris(result.data)
            if (uris.isNotEmpty()) {
                pendingImages = (pendingImages + uris).distinct().take(4)
            }
        }
    }
    val mediaByMessageId = remember(chatMedia) {
        chatMedia.filter { it.chatMessageId != null }.groupBy { it.chatMessageId!! }
    }
    val listState = rememberLazyListState()
    val suggestions = listOf(
        stringResource(R.string.chat_suggestion_sleep),
        stringResource(R.string.chat_suggestion_train),
        stringResource(R.string.chat_suggestion_steps)
    )

    LaunchedEffect(messages.size, streamingText?.length) {
        val totalItems = messages.size + if (!streamingText.isNullOrBlank()) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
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
                    onClick = { onSendMessage(suggestion, emptyList()) },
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
                        if (isUser) {
                            val attached = mediaByMessageId[msg.id].orEmpty()
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (attached.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        attached.forEach { att ->
                                            val bmp by produceState<Bitmap?>(initialValue = null, key1 = att.filePath) {
                                                value = if (att.filePath.isNotBlank()) {
                                                    withContext(Dispatchers.IO) { MediaStorage.loadThumbnailBitmap(att.filePath, 240) }
                                                } else null
                                            }
                                            bmp?.let { b ->
                                                Image(
                                                    bitmap = b.asImageBitmap(),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(64.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { onOpenImage(att.filePath) }
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HealthColors.TextPrimary
                                )
                            }
                        } else {
                            Column(modifier = Modifier.padding(12.dp)) {
                                MarkdownText(
                                    markdown = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HealthColors.TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                TextActionRow(text = msg.content)
                            }
                        }
                    }
                }
            }
            if (!streamingText.isNullOrBlank()) {
                item(key = "streaming_reply") {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Card(
                            modifier = Modifier.widthIn(max = 310.dp),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, HealthColors.Blue.copy(alpha = 0.5f)),
                            colors = CardDefaults.cardColors(containerColor = HealthColors.CardBg)
                        ) {
                            MarkdownText(
                                markdown = streamingText,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = HealthColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }

        if (pendingImages.isNotEmpty()) {
            val ctx = LocalContext.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pendingImages.forEach { uri ->
                    val bmp by produceState<Bitmap?>(initialValue = null, key1 = uri) {
                        value = withContext(Dispatchers.IO) { MediaStorage.loadThumbnailFromUri(ctx, uri, 200) }
                    }
                    Box(modifier = Modifier.size(60.dp)) {
                        bmp?.let { b ->
                            Image(
                                bitmap = b.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(20.dp)
                                .clickable { pendingImages = pendingImages.filterNot { it == uri } }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_remove_media),
                                tint = Color.White,
                                modifier = Modifier.padding(2.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    runCatching {
                        val uri = MediaStorage.createCameraCaptureUri(context)
                        pendingCameraUri = uri
                        chatCameraLauncher.launch(uri)
                    }.onFailure { e ->
                        Toast.makeText(
                            context,
                            "Erro ao abrir câmera: ${e.javaClass.simpleName}: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                enabled = !isSending,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Default.CameraAlt,
                    contentDescription = stringResource(R.string.media_camera_btn),
                    tint = HealthColors.TextSecondary
                )
            }
            IconButton(
                onClick = {
                    launchGalleryPicker(context, chatPhotoPicker)
                },
                enabled = !isSending,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Default.PhotoLibrary,
                    contentDescription = stringResource(R.string.cd_attach_media),
                    tint = HealthColors.TextSecondary
                )
            }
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
                IconButton(onClick = onCancelChat) {
                    Icon(
                        Icons.Default.Stop,
                        contentDescription = stringResource(R.string.stop_generation),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                IconButton(
                    onClick = {
                        if (input.isNotBlank() || pendingImages.isNotEmpty()) {
                            onSendMessage(input, pendingImages)
                            input = ""
                            pendingImages = emptyList()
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

private fun extractImageUris(data: Intent?): List<Uri> {
    if (data == null) return emptyList()
    val clip = data.clipData
    if (clip != null) {
        return (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
    }
    return listOfNotNull(data.data)
}

private fun launchGalleryPicker(
    context: Context,
    launcher: ActivityResultLauncher<Intent>
) {
    val candidates = listOf(
        Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        },
        Intent.createChooser(
            Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            },
            null
        ),
        Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
    )
    var lastError: Throwable? = null
    for (intent in candidates) {
        val result = runCatching { launcher.launch(intent) }
        if (result.isSuccess) return
        lastError = result.exceptionOrNull()
    }
    Toast.makeText(
        context,
        "Erro ao abrir galeria: ${lastError?.javaClass?.simpleName}: ${lastError?.message}",
        Toast.LENGTH_LONG
    ).show()
}
