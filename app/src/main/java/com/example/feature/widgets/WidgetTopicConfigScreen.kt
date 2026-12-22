package com.example.feature.widgets

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.Dimens
import com.example.core.design.Shapes
import com.example.data.ChatEntity
import com.example.ui.screens.chatlist.ChatsViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetTopicConfigScreen(
    chatsViewModel: ChatsViewModel,
    initialChatId: String?,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val chats by chatsViewModel.allChats.collectAsState()
    val preferencesManager = chatsViewModel.preferencesManager

    // Sirf id yaad rakho; chats list badalne par selection reset nahi hoga.
    var selectedChatId by remember(initialChatId) { mutableStateOf(initialChatId) }
    val selectedChat: ChatEntity? = chats.firstOrNull { it.id == selectedChatId }
        ?: chats.firstOrNull { it.showInWidget }
        ?: chats.firstOrNull()

    var notesCountToView by remember { mutableStateOf(3) }
    var isCompactStyle by remember { mutableStateOf(false) }
    var enableQuickAdd by remember { mutableStateOf(true) }
    var settingsLoaded by remember { mutableStateOf(false) }

    // Saved widget settings ek baar load karo.
    LaunchedEffect(Unit) {
        notesCountToView = preferencesManager.widgetNotesCountFlow.first()
        isCompactStyle = preferencesManager.widgetCompactFlow.first()
        enableQuickAdd = preferencesManager.widgetQuickAddFlow.first()
        settingsLoaded = true
    }

    val resolvedAccentColor = remember(selectedChat) {
        try {
            selectedChat?.accentColor?.let { Color(android.graphics.Color.parseColor(it)) } ?: Color.Gray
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
                    verticalAlignment = Alignment.CenterVertically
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
                    
                    Text(
                        text = "Topic Widget Config",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                )
            }
        }
    ) { paddingValues ->
        val chat = selectedChat
        if (chat == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Create a topic first, then configure the widget.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(Dimens.SpaceLarge)
        ) {
            Text(
                text = "Preview",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(bottom = Dimens.SpaceMedium)
            )

            // Preview card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(Shapes.CardRefined)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                resolvedAccentColor.copy(alpha = 0.04f),
                                resolvedAccentColor.copy(alpha = 0.16f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        resolvedAccentColor.copy(alpha = 0.08f),
                        Shapes.CardRefined
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Preview of the home-screen widget
                Card(
                    modifier = Modifier
                        .width(310.dp)
                        .height(140.dp),
                    shape = Shapes.CardRefined,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(resolvedAccentColor.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(chat.emojiIcon ?: "📝", fontSize = 14.sp)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = chat.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            
                            if (enableQuickAdd) {
                                Icon(
                                    imageVector = Icons.Rounded.AddCircle,
                                    contentDescription = null,
                                    tint = resolvedAccentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Preview text — asal widget par topic ke latest notes aayenge.
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (chat.isPrivate) {
                                        "Private topic — note text stays hidden on the widget"
                                    } else {
                                        "Your latest notes will appear here"
                                    },
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }

                            Text(
                                text = if (isCompactStyle) {
                                    "Compact: only the latest note"
                                } else {
                                    "Showing up to last $notesCountToView notes"
                                },
                                fontSize = 8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceDoubleLarge))

            // Configurations Controls
            Text(
                text = "Widget Settings",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(bottom = Dimens.SpaceMedium)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = Shapes.CardRefined,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Control 1: Choose Topic
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.SpaceLarge),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Target Workspace", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Topic displayed on home screen", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                        }

                        var dropdownExpanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(
                                onClick = { dropdownExpanded = true },
                                shape = Shapes.ButtonRefined
                            ) {
                                Text(chat.title, fontSize = 12.sp)
                                Icon(Icons.Rounded.ArrowDropDown, null)
                            }
                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                chats.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.title) },
                                        onClick = {
                                            selectedChatId = option.id
                                            dropdownExpanded = false
                                            // Chuna hua topic hi widget ka default banta hai.
                                            coroutineScope.launch {
                                                preferencesManager.setWidgetDefaultTopicId(option.id)
                                                SelfNotesWidgetProvider.updateAllWidgets(context)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), modifier = Modifier.padding(horizontal = Dimens.SpaceLarge))

                    // Control 2: Notes Count Preset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.SpaceLarge),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Quantity Preview limit", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("How many logs are shown in list", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(3, 5, 10).forEach { limit ->
                                val isSelected = notesCountToView == limit
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { notesCountToView = limit },
                                    label = { Text("$limit", fontSize = 11.sp) },
                                    shape = CircleShape
                                )
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), modifier = Modifier.padding(horizontal = Dimens.SpaceLarge))

                    // Control 3: Compact Style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.SpaceLarge),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Compact Dialogue Layout", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Omit extra lines to save height space", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                        }

                        Switch(
                            checked = isCompactStyle,
                            onCheckedChange = { isCompactStyle = it }
                        )
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), modifier = Modifier.padding(horizontal = Dimens.SpaceLarge))

                    // Control 4: Quick Add Floating button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.SpaceLarge),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Quick Action Button", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Display instant click adder icon", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                        }

                        Switch(
                            checked = enableQuickAdd,
                            onCheckedChange = { enableQuickAdd = it }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            Button(
                onClick = {
                    coroutineScope.launch {
                        preferencesManager.setWidgetDefaultTopicId(chat.id)
                        preferencesManager.setWidgetNotesCount(notesCountToView)
                        preferencesManager.setWidgetCompact(isCompactStyle)
                        preferencesManager.setWidgetQuickAdd(enableQuickAdd)
                        val sent = SelfNotesWidgetProvider.updateAllWidgets(context)
                        Toast.makeText(
                            context,
                            if (sent) "Widget updated"
                            else "Settings saved. Add the widget from your home screen to see it.",
                            Toast.LENGTH_SHORT
                        ).show()
                        onNavigateBack()
                    }
                },
                enabled = settingsLoaded,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = Shapes.ButtonRefined,
                colors = ButtonDefaults.buttonColors(containerColor = resolvedAccentColor)
            ) {
                Icon(Icons.Rounded.Done, null)
                Spacer(modifier = Modifier.width(Dimens.SpaceSmall))
                Text("Apply", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
