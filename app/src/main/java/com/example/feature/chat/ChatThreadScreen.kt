package com.example.feature.chat

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.MapsUgc
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.design.Dimens
import com.example.core.design.Shapes
import com.example.core.ui.EmptyState
import com.example.data.ChatEntity
import com.example.data.MessageEntity
import com.example.ui.screens.thread.MessageComposer
import com.example.ui.screens.thread.ThreadViewModel
import com.example.utils.FileHelper
import com.example.utils.MarkdownParser
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatThreadScreen(
    viewModel: ThreadViewModel,
    chatId: String,
    onNavigateBack: () -> Unit,
    onNavigateToPinned: () -> Unit,
    onNavigateToTopicSettings: (String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    LaunchedEffect(chatId) {
        viewModel.setChatId(chatId)
    }

    val chat by viewModel.currentChat.collectAsState()
    val messages by viewModel.filteredMessages.collectAsState()
    val isSearchActive by viewModel.isSearchActive.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    val isMultiSelectMode by viewModel.isMultiSelectMode.collectAsState()
    val selectedIds by viewModel.selectedMessageIds.collectAsState()
    val replyMessage by viewModel.replyMessage.collectAsState()
    val messageFontSize by viewModel.preferencesManager.fontSizeFlow.collectAsState(initial = 15f)

    var showReminderMsg by remember { mutableStateOf<MessageEntity?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    // Scroll to new ones
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Capture Local Attachment launcher
    val attachmentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val meta = FileHelper.copyUriToLocal(context, uri)
                if (meta != null) {
                    val side = if (viewModel.preferencesManager.oppositeSideEnabledFlow.firstOrNull() == true) "LEFT" else "RIGHT"
                    var type = "FILE"
                    if (meta.mimeType.startsWith("image/")) type = "IMAGE"
                    else if (meta.mimeType.startsWith("video/")) type = "VIDEO"
                    else if (meta.mimeType.startsWith("audio/")) type = "AUDIO"

                    viewModel.sendMessage(
                        text = null,
                        side = side,
                        type = type,
                        attachmentPath = meta.absolutePath,
                        attachmentMimeType = meta.mimeType,
                        attachmentFileName = meta.fileName,
                        attachmentFileSize = meta.fileSize
                    )
                } else {
                    Toast.makeText(context, "Failed to clone file locally", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0), // Full control of IME
        topBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.SpaceLarge, vertical = Dimens.SpaceMedium),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        // Soft circular back button
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable { onNavigateBack() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(Dimens.SpaceMedium))
                        
                        if (isSearchActive) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.setSearchQuery(it) },
                                placeholder = { Text(stringResource(id = R.string.search)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .testTag("chat_search_query"),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium,
                                shape = Shapes.InputRefined,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                                )
                            )
                        } else {
                            chat?.let {
                                val customAccent = remember(it.accentColor) {
                                    if (!it.accentColor.isNullOrEmpty()) {
                                        try {
                                            Color(AndroidColor.parseColor(it.accentColor))
                                        } catch (e: Exception) {
                                            null
                                        }
                                    } else null
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(Dimens.AvatarSmall)
                                            .clip(CircleShape)
                                            .background((customAccent ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!it.emojiIcon.isNullOrEmpty()) {
                                            Text(it.emojiIcon, fontSize = 16.sp)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Folder,
                                                contentDescription = null,
                                                tint = customAccent ?: MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(Dimens.SpaceMedium))
                                    Column {
                                        Text(
                                            text = it.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Self dialogue thread",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.width(Dimens.SpaceMedium))
                    
                    // Grouped actions aligning right
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isMultiSelectMode) {
                            IconButton(onClick = { viewModel.copySelectedMessagesText(context) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.ContentCopy, "Copy selected", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { viewModel.shareSelectedMessages(context) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Share, "Share selected", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { viewModel.pinSelectedMessages() }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.PushPin, "Pin selected", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { viewModel.deleteSelectedMessages() }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Delete, "Delete selected", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { viewModel.clearSelections() }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, "Cancel Selection", modifier = Modifier.size(18.dp))
                            }
                        } else {
                            if (!isSearchActive) {
                                IconButton(onClick = { viewModel.toggleSearch() }, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                IconButton(onClick = { viewModel.toggleSearch() }, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close Search",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(onClick = onNavigateToPinned, modifier = Modifier.size(36.dp)) {
                                Icon(imageVector = Icons.Rounded.PushPin, contentDescription = "Pinned Notes", modifier = Modifier.size(18.dp))
                            }
                            Box {
                                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Rounded.MoreVert, "More Options", modifier = Modifier.size(18.dp))
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                    modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(id = R.string.edit_topic), fontSize = 14.sp) },
                                        onClick = {
                                            onNavigateToTopicSettings(chatId)
                                            menuExpanded = false
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(18.dp)) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Clear Entire Chat", fontSize = 14.sp) },
                                        onClick = {
                                            viewModel.clearChat()
                                            menuExpanded = false
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp)) }
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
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
                .imePadding() // Floats with keyboard perfectly
        ) {
            // Message Feed
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messages.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.MapsUgc,
                        title = "Dialogues Mind-Dump",
                        description = "Draft, double-tap, format log markdown, thread vocal notations. Everything is completely private to yourself here."
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = Dimens.SpaceLarge, vertical = Dimens.SpaceMedium),
                        verticalArrangement = Arrangement.spacedBy(4.dp) // iMessage style tighter lists
                    ) {
                        itemsIndexed(messages, key = { _, msg -> msg.id }) { index, msg ->
                            val isPrevSame = index > 0 && messages[index - 1].side == msg.side
                            val isNextSame = index < messages.lastIndex && messages[index + 1].side == msg.side && 
                                    (messages[index + 1].createdAt - msg.createdAt < 2 * 60 * 1000)

                            // Show date header if time window changes
                            val showDateSeparator = if (index == 0) {
                                true
                            } else {
                                val currentCal = Calendar.getInstance().apply { timeInMillis = msg.createdAt }
                                val prevCal = Calendar.getInstance().apply { timeInMillis = messages[index - 1].createdAt }
                                currentCal.get(Calendar.DAY_OF_YEAR) != prevCal.get(Calendar.DAY_OF_YEAR) ||
                                        currentCal.get(Calendar.YEAR) != prevCal.get(Calendar.YEAR)
                            }

                            if (showDateSeparator) {
                                DateSeparatorPill(timestamp = msg.createdAt)
                            }

                            MessageBubbleRow(
                                message = msg,
                                isSelected = selectedIds.contains(msg.id),
                                isMultiSelectMode = isMultiSelectMode,
                                audioPlayer = viewModel.audioPlayer,
                                isPrevSameSide = isPrevSame,
                                isNextSameSide = isNextSame,
                                onSelectToggle = { viewModel.toggleMessageSelected(msg.id) },
                                onReplyTo = { viewModel.setReplyTo(msg) },
                                onPinToggle = { viewModel.togglePinMessage(msg) },
                                onSetReminder = { showReminderMsg = msg },
                                onDeleteClick = { viewModel.deleteMessage(msg) },
                                messageFontSize = messageFontSize
                            )
                        }
                    }
                }
            }

            // Reply Preview Container style
            AnimatedVisibility(
                visible = replyMessage != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                replyMessage?.let { reply ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(horizontal = Dimens.SpaceLarge, vertical = Dimens.SpaceMedium),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Reply, "Reply", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(Dimens.SpaceSmall))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Replying to ${if (reply.side == "RIGHT") "Self (Right)" else "Self (Left)"}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = reply.text ?: reply.attachmentFileName ?: "Attachment note",
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.setReplyTo(null) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, "Cancel Reply", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // The Visual Composer Bar
            MessageComposer(
                viewModel = viewModel,
                onAttachmentClick = { attachmentLauncher.launch("*/*") }
            )
        }

        // Reminder picker dialog launcher
        showReminderMsg?.let { msg ->
            ReminderPickerDialog(
                context = context,
                onDismiss = { showReminderMsg = null },
                onReminderSelected = { timeMs ->
                    viewModel.setReminder(msg, timeMs)
                    showReminderMsg = null
                    Toast.makeText(context, "Note Reminder Set!", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubbleRow(
    message: MessageEntity,
    isSelected: Boolean,
    isMultiSelectMode: Boolean,
    audioPlayer: com.example.utils.AudioPlayer,
    isPrevSameSide: Boolean,
    isNextSameSide: Boolean,
    onSelectToggle: () -> Unit,
    onReplyTo: () -> Unit,
    onPinToggle: () -> Unit,
    onSetReminder: () -> Unit,
    onDeleteClick: () -> Unit,
    messageFontSize: Float = 15f
) {
    val isSelf = message.side == "RIGHT"
    var showContextMenu by remember { mutableStateOf(false) }

    // Dynamic, language-adaptive typography custom scaling for thread bubbles
    val config = LocalContext.current.resources.configuration
    val bubbleLocale = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
        if (!config.locales.isEmpty) config.locales[0] else null
    } else {
        @Suppress("DEPRECATION")
        config.locale
    }
    val lang = bubbleLocale?.language ?: "en"
    val isLatin = lang == "en" || lang.isEmpty()
    val sizeMultiplier = if (isLatin) 1.0f else 0.88f

    val finalFontSize = (messageFontSize * sizeMultiplier).sp
    val finalLineHeight = (messageFontSize * sizeMultiplier * (if (isLatin) 1.3f else 1.45f)).sp

    val formattedTime = remember(message.createdAt) {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        sdf.format(Date(message.createdAt))
    }

    // Dynamic Corner shape depending on sequential same-sender status (improving bubble clipping aesthetics)
    val bubbleShape = remember(isSelf, isPrevSameSide, isNextSameSide) {
        if (isSelf) {
            when {
                isPrevSameSide && isNextSameSide -> RoundedCornerShape(20.dp, 6.dp, 6.dp, 20.dp)
                isPrevSameSide -> RoundedCornerShape(20.dp, 6.dp, 20.dp, 20.dp)
                isNextSameSide -> RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
                else -> Shapes.BubbleSelf
            }
        } else {
            when {
                isPrevSameSide && isNextSameSide -> RoundedCornerShape(6.dp, 20.dp, 20.dp, 6.dp)
                isPrevSameSide -> RoundedCornerShape(6.dp, 20.dp, 20.dp, 20.dp)
                isNextSameSide -> RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
                else -> Shapes.BubbleOther
            }
        }
    }

    val bubbleColor = if (isSelf) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    val itemContentColor = if (isSelf) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                else Color.Transparent
            )
            .combinedClickable(
                onClick = {
                    if (isMultiSelectMode) {
                        onSelectToggle()
                    } else {
                        showContextMenu = true
                    }
                },
                onLongClick = {
                    if (!isMultiSelectMode) {
                        onSelectToggle()
                    }
                    showContextMenu = true
                }
            )
            .padding(
                top = if (isPrevSameSide) 1.dp else 4.dp,
                bottom = if (isNextSameSide) 1.dp else 4.dp
            )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = if (isSelf) Alignment.End else Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .wrapContentWidth(align = if (isSelf) Alignment.End else Alignment.Start)
            ) {
                Surface(
                    shape = bubbleShape,
                    color = bubbleColor,
                    contentColor = itemContentColor,
                    border = if (isSelf) null else BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.testTag("message_bubble_${message.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        // Display Replied snippet mini label
                        if (message.replyToMessageId != null) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.45f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "↕️ Thread referenced",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                                )
                            }
                        }

                        // Payload Types Routing
                        when (message.type) {
                            "IMAGE" -> {
                                msgImagePayload(path = message.attachmentPath)
                            }
                            "VIDEO" -> {
                                msgVideoPayload(path = message.attachmentPath)
                            }
                            "AUDIO" -> {
                                msgAudioPayload(
                                    msgId = message.id,
                                    path = message.attachmentPath,
                                    durationMs = message.audioDurationMs ?: 0L,
                                    audioPlayer = audioPlayer,
                                    isSelf = isSelf
                                )
                            }
                            "FILE" -> {
                                msgFilePayload(
                                    name = message.attachmentFileName ?: "Attached File",
                                    size = message.attachmentFileSize ?: 0L
                                )
                            }
                            else -> {
                                // Dynamic Markdown rendering
                                val text = message.text ?: ""
                                val parsed = remember(text) { MarkdownParser.parseMarkdown(text) }
                                Text(
                                    text = parsed,
                                    fontSize = finalFontSize,
                                    color = itemContentColor,
                                    modifier = Modifier.testTag("parsed_markdown_text"),
                                    lineHeight = finalLineHeight
                                )
                            }
                        }

                        // Text Comment captions on image/videos
                        if (message.type != "TEXT" && message.type != "MARKDOWN" && !message.text.isNullOrEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = message.text,
                                fontSize = (finalFontSize.value * 0.933f).sp,
                                color = itemContentColor,
                                lineHeight = (finalLineHeight.value * 0.9f).sp
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Status indicators
                        Row(
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            if (message.reminderAt != null) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = "Active Alarm",
                                    tint = if (isSelf) itemContentColor.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(12.dp)
                                        .padding(end = 2.dp)
                                )
                            }
                            if (message.isPinned) {
                                Icon(
                                    imageVector = Icons.Outlined.PushPin,
                                    contentDescription = "Pinned note",
                                    tint = if (isSelf) itemContentColor.copy(alpha = 0.85f) else MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier
                                        .size(12.dp)
                                        .padding(end = 2.dp)
                                )
                            }
                            Text(
                                text = formattedTime,
                                fontSize = 9.sp,
                                color = itemContentColor.copy(alpha = 0.65f),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Message Bottom Sheet / Dropdown Options context menu
        DropdownMenu(
            expanded = showContextMenu,
            onDismissRequest = { showContextMenu = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
        ) {
            DropdownMenuItem(
                text = { Text("Reply / Reference Thread", fontSize = 13.sp) },
                onClick = {
                    onReplyTo()
                    showContextMenu = false
                },
                leadingIcon = { Icon(Icons.Default.Reply, null, modifier = Modifier.size(16.dp)) }
            )
            DropdownMenuItem(
                text = { Text(if (message.isPinned) "Unpin Note" else "Pin Note", fontSize = 13.sp) },
                onClick = {
                    onPinToggle()
                    showContextMenu = false
                },
                leadingIcon = { Icon(Icons.Default.PushPin, null, modifier = Modifier.size(16.dp)) }
            )
            DropdownMenuItem(
                text = { Text("Schedule Alert Reminder", fontSize = 13.sp) },
                onClick = {
                    onSetReminder()
                    showContextMenu = false
                },
                leadingIcon = { Icon(Icons.Default.Notifications, null, modifier = Modifier.size(16.dp)) }
            )
            DropdownMenuItem(
                text = { Text("Toggle Multi-Select", fontSize = 13.sp) },
                onClick = {
                    onSelectToggle()
                    showContextMenu = false
                },
                leadingIcon = { Icon(Icons.Default.Checklist, null, modifier = Modifier.size(16.dp)) }
            )
            DropdownMenuItem(
                text = { Text("Discard Note", fontSize = 13.sp) },
                onClick = {
                    onDeleteClick()
                    showContextMenu = false
                },
                leadingIcon = { Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp)) }
            )
        }
    }
}

@Composable
fun DateSeparatorPill(timestamp: Long) {
    val dateText = remember(timestamp) {
        val today = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = timestamp }

        if (today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) &&
            today.get(Calendar.YEAR) == target.get(Calendar.YEAR)) {
            "Today"
        } else {
            today.add(Calendar.DAY_OF_YEAR, -1)
            if (today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) &&
                today.get(Calendar.YEAR) == target.get(Calendar.YEAR)) {
                "Yesterday"
            } else {
                val sdf = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())
                sdf.format(Date(timestamp))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.SpaceMedium),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(Shapes.ButtonRefined)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .padding(horizontal = Dimens.SpaceLarge, vertical = 4.dp)
        ) {
            Text(
                text = dateText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun msgImagePayload(path: String?) {
    if (path != null) {
        val file = remember(path) { File(path) }
        AsyncImage(
            model = file,
            contentDescription = "Uploaded File Image Preview",
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .padding(vertical = Dimens.SpaceSmall)
                .clip(Shapes.CardRefined),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun msgVideoPayload(path: String?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .padding(vertical = Dimens.SpaceSmall)
            .clip(Shapes.CardRefined)
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.PlayCircle,
            contentDescription = "Play Video payload",
            tint = Color.White.copy(alpha = 0.82f),
            modifier = Modifier.size(44.dp)
        )
        Text(
            text = "Video Attachment",
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(6.dp)
        )
    }
}

@Composable
fun msgAudioPayload(
    msgId: String,
    path: String?,
    durationMs: Long,
    audioPlayer: com.example.utils.AudioPlayer,
    isSelf: Boolean
) {
    val isPlayingFlow = remember(audioPlayer) { audioPlayer.isPlaying }
    val currentPlayingPathFlow = remember(audioPlayer) { audioPlayer.currentPath }
    val progressFlow = remember(audioPlayer) { audioPlayer.currentProgress }

    val isPlaying by isPlayingFlow.collectAsState(initial = false)
    val curPlayingPath by currentPlayingPathFlow.collectAsState(initial = null)
    val progress by progressFlow.collectAsState(initial = 0f)

    val isThisPlaying = isPlaying && curPlayingPath == path

    val formattedDuration = remember(durationMs) {
        val sec = (durationMs / 1000) % 60
        val min = (durationMs / 60000) % 60
        String.format("%02d:%02d", min, sec)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = Dimens.SpaceSmall)
    ) {
        IconButton(
            onClick = {
                if (path != null) {
                    audioPlayer.play(path)
                }
            },
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (isSelf) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = if (isThisPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isThisPlaying) "Pause" else "Play voice note",
                tint = if (isSelf) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(Dimens.SpaceMedium))

        Column {
            Text(
                text = "Voice Notation ($formattedDuration)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelf) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .width(150.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelf) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(if (isThisPlaying) progress else 0f)
                        .background(if (isSelf) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@Composable
fun msgFilePayload(name: String, size: Long) {
    val sizeStr = remember(size) {
        if (size <= 0) "0 B"
        else {
            val units = arrayOf("B", "KB", "MB", "GB")
            val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
            String.format("%.1f %s", size / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Dimens.SpaceSmall)
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f), Shapes.CardRefined)
            .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), Shapes.CardRefined)
            .padding(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.InsertDriveFile,
            contentDescription = "File Attached",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(34.dp)
        )
        Spacer(modifier = Modifier.width(Dimens.SpaceMedium))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sizeStr,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun ReminderPickerDialog(
    context: Context,
    onDismiss: () -> Unit,
    onReminderSelected: (Long) -> Unit
) {
    val calendar = remember { Calendar.getInstance() }

    LaunchedEffect(key1 = true) {
        val datePickerDialog = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)

                val timePickerDialog = TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                        calendar.set(Calendar.MINUTE, minute)
                        calendar.set(Calendar.SECOND, 0)
                        calendar.set(Calendar.MILLISECOND, 0)

                        if (calendar.timeInMillis > System.currentTimeMillis()) {
                            onReminderSelected(calendar.timeInMillis)
                        } else {
                            Toast.makeText(context, "Cannot select past time!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    true
                )
                timePickerDialog.setOnCancelListener { onDismiss() }
                timePickerDialog.show()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        datePickerDialog.setOnCancelListener { onDismiss() }
        datePickerDialog.show()
    }
}

