package com.example.feature.home

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.design.Dimens
import com.example.core.design.Shapes
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.example.core.ui.EmptyState
import com.example.data.ChatEntity
import com.example.data.MessageEntity
import com.example.ui.screens.chatlist.ChatsViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatsHomeScreen(
    viewModel: ChatsViewModel,
    onNavigateToChat: (String) -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToCreateTopic: (String?) -> Unit,
    onNavigateToWidgetManagement: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val chats by viewModel.allChats.collectAsState()
    val isReorderMode by viewModel.isReorderMode.collectAsState()
    val lazyListState = rememberLazyListState()

    var activeChatsList by remember { mutableStateOf<List<ChatEntity>>(emptyList()) }

    LaunchedEffect(chats) {
        activeChatsList = chats
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var chatToEdit by remember { mutableStateOf<ChatEntity?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    // Backup Managers
    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val os = context.contentResolver.openOutputStream(uri)
                val success = viewModel.exportBackup(os)
                if (success) {
                    Toast.makeText(context, "Backup exported successfully", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Backup export failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val success = viewModel.importBackup(context, uri)
                if (success) {
                    Toast.makeText(context, "Notes restored successfully", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Failed to restore backup", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.SpaceDoubleLarge, vertical = Dimens.SpaceLarge),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(id = R.string.home_title),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.0).sp
                            ),
                            modifier = Modifier.testTag("app_title"),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = remember {
                                val sdf = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())
                                sdf.format(Date())
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    
                    // Compact Premium Search + Profile top bar capsule
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), RoundedCornerShape(percent = 50))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onNavigateToSearch,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(id = R.string.search),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "More Options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isReorderMode) "Exit Reorder Mode" else "Reorder Chats", fontSize = 14.sp) },
                                    onClick = {
                                        viewModel.toggleReorderMode()
                                        menuExpanded = false
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Sort, null, modifier = Modifier.size(18.dp)) }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(id = R.string.export_backup), fontSize = 14.sp) },
                                    onClick = {
                                        backupExportLauncher.launch("selfnotes_backup_${System.currentTimeMillis()}.zip")
                                        menuExpanded = false
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Backup, null, modifier = Modifier.size(18.dp)) }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(id = R.string.import_backup), fontSize = 14.sp) },
                                    onClick = {
                                        backupImportLauncher.launch(arrayOf("application/zip", "application/json"))
                                        menuExpanded = false
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(18.dp)) }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(id = R.string.widgets), fontSize = 14.sp) },
                                    onClick = {
                                        onNavigateToWidgetManagement()
                                        menuExpanded = false
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.Widgets, null, modifier = Modifier.size(18.dp)) }
                                )
                            }
                        }
                        
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                                .combinedClickable { onNavigateToSettings() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Profile/Settings",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                )
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = !isReorderMode,
                enter = scaleIn(animationSpec = tween(220)) + fadeIn(),
                exit = scaleOut(animationSpec = tween(200)) + fadeOut()
            ) {
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(id = R.string.new_topic), fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp) },
                    icon = { Icon(Icons.Default.Add, contentDescription = stringResource(id = R.string.new_topic)) },
                    onClick = { onNavigateToCreateTopic(null) },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("create_chat_fab"),
                    shape = Shapes.ButtonRefined,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (chats.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    title = stringResource(id = R.string.no_notes_yet),
                    description = stringResource(id = R.string.new_topic),
                    actionText = stringResource(id = R.string.new_topic),
                    onActionClick = { onNavigateToCreateTopic(null) }
                )
            } else {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Dimens.SpaceLarge,
                        end = Dimens.SpaceLarge,
                        top = Dimens.SpaceMedium,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceLarge)
                ) {
                    items(activeChatsList, key = { it.id }) { chat ->
                        Box(modifier = Modifier.animateItemPlacement()) {
                            ChatListItemRow(
                                chat = chat,
                                isReorderMode = isReorderMode,
                                viewModel = viewModel,
                                activeChatsList = activeChatsList,
                                onActiveChatsListChange = { newList -> activeChatsList = newList },
                                onClick = { onNavigateToChat(chat.id) },
                                onLongPress = { onNavigateToCreateTopic(chat.id) },
                                onPinClick = { viewModel.togglePinChat(chat) },
                                onMoveUp = { viewModel.moveChatUp(chat) },
                                onMoveDown = { viewModel.moveChatDown(chat) }
                            )
                        }
                    }
                }
            }
        }

        // Removed old dialog blocks - now handled by full screen CreateTopicScreen
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatListItemRow(
    chat: ChatEntity,
    isReorderMode: Boolean,
    viewModel: ChatsViewModel,
    activeChatsList: List<ChatEntity>,
    onActiveChatsListChange: (List<ChatEntity>) -> Unit,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onPinClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val dateStr = remember(chat.updatedAt) {
        val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        sdf.format(Date(chat.updatedAt))
    }

    val customAccent = remember(chat.accentColor) {
        if (!chat.accentColor.isNullOrEmpty()) {
            try {
                Color(android.graphics.Color.parseColor(chat.accentColor))
            } catch (e: Exception) {
                null
            }
        } else null
    }

    // Collect real message stream inside this workspace folder reactively!
    val messages by viewModel.getMessagesFlow(chat.id).collectAsState(initial = emptyList())
    val notesCount = messages.size
    val latestSnippet = remember(messages) {
        val lastMsg = messages.lastOrNull()
        if (lastMsg != null) {
            when (lastMsg.type) {
                "TEXT", "MARKDOWN" -> lastMsg.text ?: "Empty log"
                "AUDIO" -> "🎤 Voice Notation"
                "IMAGE" -> "🖼️ Image Attachment"
                "VIDEO" -> "🎥 Video Recording"
                "FILE" -> "📎 [File] ${lastMsg.attachmentFileName ?: "Attachment"}"
                else -> {
                    if (!lastMsg.text.isNullOrEmpty()) lastMsg.text
                    else "Attachment Log"
                }
            }
        } else {
            "No dialogue logs yet"
        }
    }

    // Gesture helper for real-time drag reordering!
    var dragOffsetY by remember { mutableStateOf(0f) }
    val resolvedAccent = customAccent ?: MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress
            )
            .testTag("chat_row_${chat.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 0.8.dp,
            color = if (isReorderMode) resolvedAccent.copy(alpha = 0.25f)
                    else resolvedAccent.copy(alpha = 0.10f)
        ),
        shape = Shapes.CardRefined,
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isReorderMode) 2.dp else 0.5.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min), // Stretch vertical binding ribbon to actual overall card height!
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Elegant vertical accent ribbon mimicking physical notebook bindings
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.dp)
                    .background(
                        resolvedAccent.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
                    )
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Dimens.SpaceLarge, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // If in Reorder mode, display dragging handle which intercepts drags
                if (isReorderMode) {
                    Box(
                        modifier = Modifier
                            .padding(end = Dimens.SpaceMedium)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            .pointerInput(chat.id) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragOffsetY = 0f
                                    },
                                    onDragEnd = {
                                        viewModel.reorderChats(activeChatsList)
                                    },
                                    onDragCancel = {
                                        viewModel.reorderChats(activeChatsList)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y
                                        val swapThreshold = 180f // response delta pixels
                                        val currentIndex = activeChatsList.indexOfFirst { it.id == chat.id }
                                        if (currentIndex != -1) {
                                            if (dragOffsetY > swapThreshold && currentIndex < activeChatsList.lastIndex) {
                                                val newList = activeChatsList.toMutableList()
                                                val targetIndex = currentIndex + 1
                                                val temp = newList[currentIndex]
                                                newList[currentIndex] = newList[targetIndex]
                                                newList[targetIndex] = temp
                                                onActiveChatsListChange(newList)
                                                dragOffsetY -= swapThreshold
                                            } else if (dragOffsetY < -swapThreshold && currentIndex > 0) {
                                                val newList = activeChatsList.toMutableList()
                                                val targetIndex = currentIndex - 1
                                                val temp = newList[currentIndex]
                                                newList[currentIndex] = newList[targetIndex]
                                                newList[targetIndex] = temp
                                                onActiveChatsListChange(newList)
                                                dragOffsetY += swapThreshold
                                            }
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = "Drag to reorder folder",
                            tint = resolvedAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Rounded Topic Avatar with subtle accent ring
                Box(
                    modifier = Modifier
                        .size(Dimens.AvatarMedium)
                        .clip(CircleShape)
                        .border(1.5.dp, resolvedAccent.copy(alpha = 0.15f), CircleShape)
                        .background(resolvedAccent.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!chat.emojiIcon.isNullOrEmpty()) {
                        Text(text = chat.emojiIcon, fontSize = 22.sp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = resolvedAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(Dimens.SpaceLarge))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = chat.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(Dimens.SpaceMedium))
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = latestSnippet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Notes counter pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(Dimens.PillCornerRadius))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$notesCount",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        }

                        if (chat.isPinned) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(Dimens.PillCornerRadius))
                                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = "Pinned",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Pinned",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp
                                    ),
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(Dimens.SpaceSmall))

                // Accessory controls
                if (isReorderMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(onClick = onMoveUp, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ArrowDropUp, "Move Up", tint = resolvedAccent, modifier = Modifier.size(24.dp))
                        }
                        IconButton(onClick = onMoveDown, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ArrowDropDown, "Move Down", tint = resolvedAccent, modifier = Modifier.size(24.dp))
                        }
                    }
                } else {
                    IconButton(
                        onClick = onPinClick,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (chat.isPinned) Icons.Default.PushPin else Icons.Default.PinEnd,
                            contentDescription = "Toggle Pin",
                            tint = if (chat.isPinned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditChatDialog(
    chatEntity: ChatEntity? = null,
    onDismiss: () -> Unit,
    onSave: (String, String?, String?) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(chatEntity?.title ?: "") }
    var selectedEmoji by remember { mutableStateOf(chatEntity?.emojiIcon ?: "📝") }
    var selectedColorHex by remember { mutableStateOf(chatEntity?.accentColor ?: "#1C1C1C") }

    val emojis = listOf("📝", "💡", "💼", "🏠", "🛒", "❤️", "🎯", "✈️", "🎵", "🎨", "🚀", "📅")
    val colors = listOf("#1C1C1C", "#B23B4B", "#C68A00", "#2E3A8C", "#4F6F52", "#5F5F5D", "#457B9D", "#6F4E37")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.SpaceLarge),
            shape = Shapes.CardRefined,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.SpaceDoubleLarge)
            ) {
                Text(
                    text = if (chatEntity == null) "New Space Folder" else "Adjust Workspace",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(Dimens.SpaceLarge))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Folder Name", fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_name_input"),
                    shape = Shapes.ButtonRefined,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    )
                )

                Spacer(modifier = Modifier.height(Dimens.SpaceLarge))

                // Emoji Icons Picker
                Text(
                    text = "Pick Workspace Emoji:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(Dimens.SpaceSmall))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    emojis.take(6).forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selectedEmoji == emoji) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .combinedClickable { selectedEmoji = emoji },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 18.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    emojis.drop(6).forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selectedEmoji == emoji) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .combinedClickable { selectedEmoji = emoji },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 18.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.SpaceLarge))

                // Colors Picker Selection
                Text(
                    text = "Pick Workspace Accent Color:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(Dimens.SpaceSmall))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    colors.take(4).forEach { hex ->
                        val color = remember(hex) { Color(android.graphics.Color.parseColor(hex)) }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .combinedClickable { selectedColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedColorHex == hex) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    colors.drop(4).forEach { hex ->
                        val color = remember(hex) { Color(android.graphics.Color.parseColor(hex)) }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .combinedClickable { selectedColorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedColorHex == hex) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.SpaceDoubleLarge))

                // Action panel
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onDelete != null) {
                        TextButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Delete Folder", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", fontWeight = FontWeight.Medium)
                        }
                        Spacer(modifier = Modifier.width(Dimens.SpaceSmall))
                        Button(
                            onClick = {
                                if (title.trim().isNotEmpty()) {
                                    onSave(title.trim(), selectedEmoji, selectedColorHex)
                                }
                            },
                            enabled = title.trim().isNotEmpty(),
                            shape = Shapes.ButtonRefined,
                            modifier = Modifier.testTag("save_chat_button")
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
