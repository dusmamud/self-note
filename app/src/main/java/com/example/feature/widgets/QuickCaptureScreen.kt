package com.example.feature.widgets

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.Dimens
import com.example.core.design.Shapes
import com.example.data.ChatEntity
import com.example.ui.screens.chatlist.ChatsViewModel
import com.example.ui.screens.thread.ThreadViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCaptureScreen(
    chatsViewModel: ChatsViewModel,
    threadViewModel: ThreadViewModel,
    initialChatId: String? = null,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val chats by chatsViewModel.allChats.collectAsState()

    // Sirf id yaad rakho: chats list badalne par user ki choice reset nahi hogi.
    // initialChatId badle tabhi selection naye topic par jayegi.
    var selectedChatId by remember(initialChatId) { mutableStateOf(initialChatId) }
    val selectedChat: ChatEntity? = chats.firstOrNull { it.id == selectedChatId }
        ?: chats.firstOrNull { it.showInWidget }
        ?: chats.firstOrNull()

    LaunchedEffect(selectedChat?.id) {
        selectedChat?.id?.let { id ->
            threadViewModel.setChatId(id)
        }
    }

    val messages by threadViewModel.messages.collectAsState()
    val isRecording by threadViewModel.isRecording.collectAsState()
    val recordingDuration by threadViewModel.recordingDurationSeconds.collectAsState()

    var text by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Mic permission: mile tabhi recording shuru hogi.
    val recordAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            threadViewModel.startRecordingVoice()
        } else {
            Toast.makeText(
                context,
                "Microphone permission is needed for voice notes.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Pehli load par scroll mat karo. Naya message aaye aur user neeche ke
    // paas ho, tabhi neeche scroll karo.
    var previousMessageCount by remember(selectedChat?.id) { mutableStateOf<Int?>(null) }
    LaunchedEffect(messages.size, selectedChat?.id) {
        val previous = previousMessageCount
        if (previous != null && messages.size > previous) {
            val recentCount = minOf(messages.size, 6)
            val lastVisibleIndex =
                listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            if (recentCount > 0 && lastVisibleIndex >= recentCount - 2) {
                listState.animateScrollToItem(recentCount - 1)
            }
        }
        previousMessageCount = messages.size
    }

    val resolvedAccent = remember(selectedChat) {
        try {
            selectedChat?.accentColor?.let { Color(android.graphics.Color.parseColor(it)) } ?: Color.Gray
        } catch (e: Exception) {
            Color.Gray
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                "Quick Capture",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Draft self dialogue instantly",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Horizontal topic selector chips
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = Dimens.SpaceLarge, vertical = Dimens.SpaceMedium),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSmall),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Topic:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val defaultPrimary = MaterialTheme.colorScheme.primary
                    chats.forEach { chat ->
                        val isSelected = chat.id == selectedChat?.id
                        val accent = try {
                            chat.accentColor?.let { Color(android.graphics.Color.parseColor(it)) } ?: defaultPrimary
                        } catch (e: Exception) {
                            defaultPrimary
                        }

                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedChatId = chat.id },
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(chat.emojiIcon ?: "📝")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(chat.title, fontSize = 12.sp)
                                }
                            },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.15f),
                                selectedLabelColor = accent,
                                selectedLeadingIconColor = accent
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                selectedBorderColor = accent.copy(alpha = 0.4f),
                                borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                            )
                        )
                    }
                }
            }

            // Compact last few notes read-only bubble list
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.SpaceLarge)
            ) {
                if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No prior logs here. Capture your first thought now!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                } else {
                    val recentLogs = remember(messages) {
                        messages.takeLast(6)
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = Dimens.SpaceMedium),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(recentLogs, key = { it.id }) { msg ->
                            val isRight = msg.side == "RIGHT"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isRight) Arrangement.End else Arrangement.Start
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isRight) {
                                            resolvedAccent.copy(alpha = 0.12f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        }
                                    ),
                                    shape = RoundedCornerShape(
                                        topStart = 16.dp,
                                        topEnd = 16.dp,
                                        bottomStart = if (isRight) 16.dp else 2.dp,
                                        bottomEnd = if (isRight) 2.dp else 16.dp
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isRight) resolvedAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(
                                            text = msg.text ?: "[Attachment Log]",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (isRight) "Self (Right)" else "Self (Left)",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isRight) resolvedAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Composer
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.SpaceLarge),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isRecording) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(Shapes.ButtonRefined)
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f))
                            .padding(horizontal = Dimens.SpaceLarge, vertical = Dimens.SpaceMedium),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error)
                        )
                        Spacer(modifier = Modifier.width(Dimens.SpaceMedium))
                        Text(
                            text = "Recording voice: ${recordingDuration}s. Tap stop to send.",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text("Capture reflection instantly...", fontSize = 12.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_capture_input"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = resolvedAccent,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background
                        ),
                        shape = Shapes.ButtonRefined
                    )
                }

                Spacer(modifier = Modifier.width(Dimens.SpaceSmall))

                // Left send button
                if (!isRecording) {
                    IconButton(
                        onClick = {
                            if (text.trim().isNotEmpty()) {
                                threadViewModel.sendMessage(text.trim(), "LEFT")
                                text = ""
                            }
                        },
                        enabled = text.trim().isNotEmpty(),
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (text.trim().isNotEmpty()) resolvedAccent.copy(alpha = 0.15f) else Color.Transparent
                            )
                    ) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Send Left",
                            tint = if (text.trim().isNotEmpty()) resolvedAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))
                }

                // Right send / Mic button
                IconButton(
                    onClick = {
                        if (isRecording) {
                            threadViewModel.stopRecordingVoiceAndSend("RIGHT")
                        } else {
                            if (text.trim().isNotEmpty()) {
                                threadViewModel.sendMessage(text.trim(), "RIGHT")
                                text = ""
                            } else if (ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                            ) {
                                threadViewModel.startRecordingVoice()
                            } else {
                                recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (text.trim().isNotEmpty() || isRecording) resolvedAccent
                            else resolvedAccent.copy(alpha = 0.15f)
                        )
                ) {
                    Icon(
                        imageVector = if (text.trim().isEmpty() && !isRecording) Icons.Default.Mic
                        else if (isRecording) Icons.Default.Stop
                        else Icons.Default.ArrowForward,
                        contentDescription = "Capture Right",
                        tint = if (text.trim().isNotEmpty() || isRecording) Color.White else resolvedAccent
                    )
                }
            }
        }
    }
}
