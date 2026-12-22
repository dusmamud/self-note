package com.example.feature.topic.create

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.design.Dimens
import com.example.core.design.Shapes
import com.example.data.ChatEntity
import com.example.ui.screens.chatlist.ChatsViewModel
import java.io.File
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CreateTopicScreen(
    viewModel: ChatsViewModel,
    topicIdToEdit: String?,
    onNavigateBack: () -> Unit,
    onNavigateToChat: (String) -> Unit,
    onLaunchCrop: (String) -> Unit,
    croppedImagePath: String? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    // Retrieve topic to edit if editing
    val editingTopic = remember(topicIdToEdit) {
        if (!topicIdToEdit.isNullOrEmpty()) {
            viewModel.allChats.value.find { it.id == topicIdToEdit }
        } else null
    }

    // States
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("📝") }
    var selectedColorHex by remember { mutableStateOf("#1C1C1C") }
    var isPrivate by remember { mutableStateOf(false) }
    var remindersAllowed by remember { mutableStateOf(true) }
    var showInWidget by remember { mutableStateOf(true) }
    var avatarPath by remember { mutableStateOf<String?>(null) }

    // Init state if editing or if a newly cropped image is confirmed
    LaunchedEffect(editingTopic) {
        if (editingTopic != null) {
            title = editingTopic.title
            description = editingTopic.description ?: ""
            selectedEmoji = editingTopic.emojiIcon ?: "📝"
            selectedColorHex = editingTopic.accentColor ?: "#1C1C1C"
            isPrivate = editingTopic.isPrivate
            remindersAllowed = editingTopic.remindersAllowed
            showInWidget = editingTopic.showInWidget
            avatarPath = editingTopic.imageIconPath
        }
    }

    // Capture cropped image passed back from Crop screen
    LaunchedEffect(croppedImagePath) {
        if (!croppedImagePath.isNullOrEmpty()) {
            avatarPath = croppedImagePath
        }
    }

    // Dialog sheets
    var showActionSheet by remember { mutableStateOf(false) }

    // File / Uri variables for Camera
    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }

    // Launches Gallery
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onLaunchCrop(uri.toString())
        }
    }

    // Launches Camera
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && cameraTempUri != null) {
            onLaunchCrop(cameraTempUri.toString())
        }
    }

    fun launchCameraFlow() {
        try {
            val file = File(context.cacheDir, "camera_temp_capture.jpg")
            val authority = "${context.packageName}.fileprovider"
            val uri = androidx.core.content.FileProvider.getUriForFile(context, authority, file)
            cameraTempUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(context, "Error starting Camera: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // Autofocus topic name on entry (if creating)
    LaunchedEffect(Unit) {
        if (topicIdToEdit.isNullOrEmpty()) {
            focusRequester.requestFocus()
        }
    }

    val resolvedColor = remember(selectedColorHex) {
        try {
            Color(android.graphics.Color.parseColor(selectedColorHex))
        } catch (e: Exception) {
            Color.Gray
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                                imageVector = Icons.Rounded.ArrowBack,
                                contentDescription = "Go back",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(Dimens.SpaceMedium))
                        
                        Text(
                            text = if (editingTopic == null) stringResource(id = R.string.new_topic) else stringResource(id = R.string.edit_topic),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    
                    TextButton(
                        onClick = {
                            if (title.trim().isNotEmpty()) {
                                val finalId = editingTopic?.id ?: UUID.randomUUID().toString()
                                val newTopic = ChatEntity(
                                    id = finalId,
                                    title = title.trim(),
                                    emojiIcon = selectedEmoji,
                                    imageIconPath = avatarPath,
                                    accentColor = selectedColorHex,
                                    description = description.trim().takeIf { it.isNotEmpty() },
                                    isPrivate = isPrivate,
                                    remindersAllowed = remindersAllowed,
                                    showInWidget = showInWidget,
                                    isPinned = editingTopic?.isPinned ?: false,
                                    position = editingTopic?.position ?: 0,
                                    createdAt = editingTopic?.createdAt ?: System.currentTimeMillis(),
                                    updatedAt = System.currentTimeMillis()
                                )
                                viewModel.createOrUpdateChat(newTopic)
                                onNavigateToChat(finalId)
                            }
                        },
                        enabled = title.trim().isNotEmpty(),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = resolvedColor,
                            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (title.trim().isNotEmpty()) resolvedColor.copy(alpha = 0.12f)
                                else Color.Transparent
                            )
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(stringResource(id = R.string.save), fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(Dimens.SpaceLarge),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(Dimens.SpaceMedium))

                // SECTION 1: Topic Profile Photo
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(resolvedColor.copy(alpha = 0.08f))
                        .combinedClickable(
                            onLongClick = {
                                if (avatarPath != null) {
                                    showActionSheet = true
                                }
                            },
                            onClick = { showActionSheet = true }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!avatarPath.isNullOrEmpty()) {
                        AsyncImage(
                            model = File(avatarPath!!),
                            contentDescription = "Topic avatar preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        // Initials based on text
                        val initials = remember(title) {
                            if (title.trim().isNotEmpty()) {
                                title.trim().take(2).uppercase()
                            } else {
                                selectedEmoji
                            }
                        }
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = initials,
                                fontSize = if (initials.length <= 2) 32.sp else 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = resolvedColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.SpaceMedium))

                // Gallery / Camera action pickers
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceMedium),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        shape = Shapes.ButtonRefined,
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(id = R.string.gallery), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    FilledTonalButton(
                        onClick = { launchCameraFlow() },
                        shape = Shapes.ButtonRefined,
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Default.PhotoCamera, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(id = R.string.camera), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.SpaceDoubleLarge))

                // SECTION 2: Topic Name with Character Count
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Topic Name",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(bottom = Dimens.SpaceSmall)
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 40) title = it },
                        placeholder = { Text("e.g., Creative Writing", style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("topic_name_textfield"),
                        shape = Shapes.ButtonRefined,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = resolvedColor,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f)
                        ),
                        supportingText = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = "${title.length}/40",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                    )
                }

                // SECTION 3: Topic Description
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Dimens.SpaceMedium)
                ) {
                    Text(
                        text = "Description",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(bottom = Dimens.SpaceSmall)
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        placeholder = { Text("Optional summary or workspace guidelines...", style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = Shapes.ButtonRefined,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = resolvedColor,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.SpaceLarge))

                // Mini Emoji & Palette pickers
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Shapes.CardRefined,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                ) {
                    Column(modifier = Modifier.padding(Dimens.SpaceLarge)) {
                        Text(
                            text = "Aesthetic Styling",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(Dimens.SpaceMedium))

                        // Emojis Row
                        val emojis = listOf("📝", "💡", "💼", "🏠", "🛒", "❤️", "🎯", "✈️", "🎵", "🎨", "🚀", "📅")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            emojis.forEach { emoji ->
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (selectedEmoji == emoji) resolvedColor.copy(alpha = 0.15f) else Color.Transparent)
                                        .clickable { selectedEmoji = emoji },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(emoji, fontSize = 18.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(Dimens.SpaceMedium))

                        // Colors Row
                        val colors = listOf("#1C1C1C", "#B23B4B", "#C68A00", "#2E3A8C", "#4F6F52", "#5F5F5D", "#457B9D", "#6F4E37")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            colors.forEach { hex ->
                                val color = remember(hex) { Color(android.graphics.Color.parseColor(hex)) }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .clickable { selectedColorHex = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selectedColorHex == hex) {
                                        Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.SpaceMedium))

                // SECTION 4: Topic Settings Rows
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Shapes.CardRefined,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Row 1: Private
                        SettingsRow(
                            icon = Icons.Default.Lock,
                            title = "Private Topic",
                            subtitle = "Require credentials to access or view logs",
                            control = {
                                Switch(
                                    checked = isPrivate,
                                    onCheckedChange = { isPrivate = it },
                                    colors = SwitchDefaults.colors(checkedThumbColor = resolvedColor)
                                )
                            }
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), modifier = Modifier.padding(horizontal = Dimens.SpaceLarge))

                        // Row 2: Reminders
                        SettingsRow(
                            icon = Icons.Default.NotificationsActive,
                            title = "Reminders Allowed",
                            subtitle = "Trigger schedule alarms for critical logs",
                            control = {
                                Switch(
                                    checked = remindersAllowed,
                                    onCheckedChange = { remindersAllowed = it },
                                    colors = SwitchDefaults.colors(checkedThumbColor = resolvedColor)
                                )
                            }
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), modifier = Modifier.padding(horizontal = Dimens.SpaceLarge))

                        // Row 3: Widgets
                        SettingsRow(
                            icon = Icons.Default.Widgets,
                            title = "Show in Widget",
                            subtitle = "Expose in home screen Quick Capture cards",
                            control = {
                                Switch(
                                    checked = showInWidget,
                                    onCheckedChange = { showInWidget = it },
                                    colors = SwitchDefaults.colors(checkedThumbColor = resolvedColor)
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // SECTION 5: Sticky save area triggered
                Button(
                    onClick = {
                        if (title.trim().isNotEmpty()) {
                            val finalId = editingTopic?.id ?: UUID.randomUUID().toString()
                            val newTopic = ChatEntity(
                                id = finalId,
                                title = title.trim(),
                                emojiIcon = selectedEmoji,
                                imageIconPath = avatarPath,
                                accentColor = selectedColorHex,
                                description = description.trim().takeIf { it.isNotEmpty() },
                                isPrivate = isPrivate,
                                remindersAllowed = remindersAllowed,
                                showInWidget = showInWidget,
                                isPinned = editingTopic?.isPinned ?: false,
                                position = editingTopic?.position ?: 0,
                                createdAt = editingTopic?.createdAt ?: System.currentTimeMillis(),
                                updatedAt = System.currentTimeMillis()
                            )
                            viewModel.createOrUpdateChat(newTopic)
                            onNavigateToChat(finalId)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_topic_sticky_button"),
                    enabled = title.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = resolvedColor),
                    shape = Shapes.ButtonRefined
                ) {
                    Icon(Icons.Default.Save, null)
                    Spacer(modifier = Modifier.width(Dimens.SpaceSmall))
                    Text(stringResource(id = R.string.save), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Photo actions sheet
    if (showActionSheet) {
        AlertDialog(
            onDismissRequest = { showActionSheet = false },
            title = { Text(stringResource(id = R.string.add_photo), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    TextButton(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        onClick = {
                            showActionSheet = false
                            galleryLauncher.launch("image/*")
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PhotoLibrary, null)
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(stringResource(id = R.string.gallery), color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    TextButton(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        onClick = {
                            showActionSheet = false
                            launchCameraFlow()
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PhotoCamera, null)
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(stringResource(id = R.string.camera), color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    if (avatarPath != null) {
                        TextButton(
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            onClick = {
                                avatarPath = null
                                showActionSheet = false
                            }
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(stringResource(id = R.string.remove_photo), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showActionSheet = false }) {
                    Text(stringResource(id = R.string.cancel))
                }
            },
            shape = Shapes.CardRefined
        )
    }
}

@Composable
fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    control: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.SpaceLarge, vertical = Dimens.SpaceMedium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Spacer(modifier = Modifier.width(Dimens.SpaceLarge))

        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
        }

        control()
    }
}
