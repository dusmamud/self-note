package com.example.feature.widgets

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.Dimens
import com.example.core.design.Shapes
import com.example.data.ChatEntity
import com.example.ui.screens.chatlist.ChatsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetManagementScreen(
    chatsViewModel: ChatsViewModel,
    onNavigateToConfig: (String) -> Unit,
    onNavigateToQuickCapture: (String?) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val chats by chatsViewModel.allChats.collectAsState()

    // Settings PreferencesManager (DataStore) se aati hain aur wahi save hoti hain.
    val preferencesManager = chatsViewModel.preferencesManager
    val defaultTopicId by preferencesManager.widgetDefaultTopicIdFlow.collectAsState(initial = "")
    val widgetThemeMode by preferencesManager.widgetThemeModeFlow.collectAsState(initial = "Adaptive")
    val showBadgeCount by preferencesManager.widgetShowBadgeFlow.collectAsState(initial = true)
    val placedWidgets = remember { SelfNotesWidgetProvider.placedWidgetCount(context) }

    // Jo topic widget par asal me dikhega (default na ho to pehla showInWidget).
    val effectiveTopic = chats.firstOrNull { it.id == defaultTopicId }
        ?: chats.firstOrNull { it.showInWidget }
        ?: chats.firstOrNull()

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            "Home Screen Widgets",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Go back")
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
                .verticalScroll(rememberScrollState())
                .padding(Dimens.SpaceLarge)
        ) {
            Text(
                text = "Available Widgets",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(bottom = Dimens.SpaceMedium)
            )

            // Card 1: Quick Capture Widget
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Dimens.SpaceMedium),
                shape = Shapes.CardRefined,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
            ) {
                Column(modifier = Modifier.padding(Dimens.SpaceLarge)) {
                    Text(
                        text = "Preview",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(bottom = Dimens.SpaceSmall)
                    )
                    WidgetPreviewQuickCap()

                    Spacer(modifier = Modifier.height(Dimens.SpaceMedium))

                    Text(
                        text = "Quick Capture Widget",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Shows your default topic and its latest notes on the home screen. Tap it to open quick capture. Private topics never show note text on the widget.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier.padding(top = 2.dp, bottom = Dimens.SpaceMedium)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SuggestionChip(
                            onClick = {},
                            label = { Text("Size: 4x2", fontSize = 11.sp) },
                            icon = { Icon(Icons.Default.SquareFoot, null, modifier = Modifier.size(12.dp)) }
                        )

                        Button(
                            onClick = { onNavigateToQuickCapture(effectiveTopic?.id) },
                            shape = Shapes.ButtonRefined,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Quick Capture", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Card 2: Topic Shortcut Widget
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Dimens.SpaceDoubleLarge),
                shape = Shapes.CardRefined,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
            ) {
                Column(modifier = Modifier.padding(Dimens.SpaceLarge)) {
                    Text(
                        text = "Preview",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(bottom = Dimens.SpaceSmall)
                    )
                    WidgetPreviewShortcut(effectiveTopic)

                    Spacer(modifier = Modifier.height(Dimens.SpaceMedium))

                    Text(
                        text = "Widget Topic",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Choose which topic the widget shows and how its notes are displayed.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier.padding(top = 2.dp, bottom = Dimens.SpaceMedium)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SuggestionChip(
                            onClick = {},
                            label = { Text(effectiveTopic?.title ?: "No topic", fontSize = 11.sp) },
                            icon = { Icon(Icons.Default.Folder, null, modifier = Modifier.size(12.dp)) }
                        )

                        Button(
                            onClick = {
                                val topic = effectiveTopic
                                if (topic != null) {
                                    onNavigateToConfig(topic.id)
                                } else {
                                    Toast.makeText(context, "Create a topic first!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = Shapes.ButtonRefined,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(Icons.Default.Settings, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Configure", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // SECTION 3: Active Widgets
            Text(
                text = "Home Screen Widget",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(bottom = Dimens.SpaceMedium)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Dimens.SpaceDoubleLarge),
                shape = Shapes.CardRefined,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.08f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            if (placedWidgets > 0) Icons.Default.Done else Icons.Default.Widgets,
                            null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            if (placedWidgets > 0) {
                                "$placedWidgets widget${if (placedWidgets == 1) "" else "s"} on your home screen"
                            } else {
                                "No widget placed yet"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            if (placedWidgets > 0) {
                                "Settings below apply to it right away."
                            } else {
                                "Long-press your home screen, tap Widgets, and add Self Notes."
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            // SECTION 4: Widget Settings Choices
            Text(
                text = "Widget Global Rules",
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
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Setting row 1: Default Topic
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.SpaceLarge),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Default Workspace", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Fallback destination for widget captures", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                        }
                        
                        var dropdownExpanded by remember { mutableStateOf(false) }
                        val matchedTopic = effectiveTopic
                        Box {
                            OutlinedButton(
                                onClick = { dropdownExpanded = true },
                                shape = Shapes.ButtonRefined
                            ) {
                                Text(matchedTopic?.title ?: "Select Topic", fontSize = 12.sp)
                                Icon(Icons.Default.ArrowDropDown, null)
                            }
                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                chats.forEach { chat ->
                                    DropdownMenuItem(
                                        text = { Text(chat.title) },
                                        onClick = {
                                            dropdownExpanded = false
                                            coroutineScope.launch {
                                                preferencesManager.setWidgetDefaultTopicId(chat.id)
                                                SelfNotesWidgetProvider.updateAllWidgets(context)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), modifier = Modifier.padding(horizontal = Dimens.SpaceLarge))

                    // Setting row 2: Theme
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.SpaceLarge),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Widget Theme Mode", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Color styles applied to home widgets", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                        }

                        var themeExpanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(
                                onClick = { themeExpanded = true },
                                shape = Shapes.ButtonRefined
                            ) {
                                Text(widgetThemeMode, fontSize = 12.sp)
                                Icon(Icons.Default.ArrowDropDown, null)
                            }
                            DropdownMenu(
                                expanded = themeExpanded,
                                onDismissRequest = { themeExpanded = false }
                            ) {
                                listOf("Light", "Dark", "Adaptive").forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode) },
                                        onClick = {
                                            themeExpanded = false
                                            coroutineScope.launch {
                                                preferencesManager.setWidgetThemeMode(mode)
                                                SelfNotesWidgetProvider.updateAllWidgets(context)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), modifier = Modifier.padding(horizontal = Dimens.SpaceLarge))

                    // Setting row 3: Badge Count Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.SpaceLarge),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Show Note Count Badge", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Display quantity badge in compact widgets", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                        }

                        Switch(
                            checked = showBadgeCount,
                            onCheckedChange = { enabled ->
                                coroutineScope.launch {
                                    preferencesManager.setWidgetShowBadge(enabled)
                                    SelfNotesWidgetProvider.updateAllWidgets(context)
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceLarge))

            Button(
                onClick = {
                    val sent = SelfNotesWidgetProvider.updateAllWidgets(context)
                    Toast.makeText(
                        context,
                        if (sent) "Widget updated"
                        else "Settings saved. Add the widget from your home screen to see it.",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = Shapes.ButtonRefined,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Refresh, null)
                Spacer(modifier = Modifier.width(Dimens.SpaceSmall))
                Text("Update Widget", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun WidgetPreviewQuickCap() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(Shapes.CardRefined)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), Shapes.CardRefined),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .width(280.dp)
                .height(90.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Self Notes Quick Capture", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Icon(Icons.Default.Mic, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Capture your mind instantly...", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    Icon(Icons.Default.Send, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun WidgetPreviewShortcut(chat: ChatEntity?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(Shapes.CardRefined)
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.12f))
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f), Shapes.CardRefined),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.size(76.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(chat?.emojiIcon ?: "🎯", fontSize = 14.sp)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = chat?.title ?: "Topic",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
