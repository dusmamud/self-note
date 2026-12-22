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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetManagementScreen(
    chatsViewModel: ChatsViewModel,
    onNavigateToConfig: (String) -> Unit,
    onNavigateToQuickCapture: (String?) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val chats by chatsViewModel.allChats.collectAsState()

    // Configuration preferences simulation states
    var defaultTopicId by remember { mutableStateOf("") }
    var widgetThemeMode by remember { mutableStateOf("Adaptive") }
    var showBadgeCount by remember { mutableStateOf(true) }

    LaunchedEffect(chats) {
        if (chats.isNotEmpty() && defaultTopicId.isEmpty()) {
            defaultTopicId = chats.first().id
        }
    }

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
                    // Widget Mockup Preview Area
                    WidgetPreviewQuickCap()

                    Spacer(modifier = Modifier.height(Dimens.SpaceMedium))

                    Text(
                        text = "Quick Capture Widget",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Draft thoughts, pin tasks, or record critical vocal clips instantly without opening the app.",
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
                            onClick = { onNavigateToQuickCapture(null) },
                            shape = Shapes.ButtonRefined,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.OpenInNew, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Launch Preview", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                    // Widget Shortcut Mockup Preview
                    WidgetPreviewShortcut(chats.firstOrNull())

                    Spacer(modifier = Modifier.height(Dimens.SpaceMedium))

                    Text(
                        text = "Topic Shortcut Widget",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Launch directly into specific private workspaces or dialogue threads from your home screen.",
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
                            label = { Text("Size: 1x1", fontSize = 11.sp) },
                            icon = { Icon(Icons.Default.SquareFoot, null, modifier = Modifier.size(12.dp)) }
                        )

                        Button(
                            onClick = {
                                if (chats.isNotEmpty()) {
                                    onNavigateToConfig(chats.first().id)
                                } else {
                                    Toast.makeText(context, "Create a topic folder first!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = Shapes.ButtonRefined,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(Icons.Default.Settings, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Configure Shortcut", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // SECTION 3: Active Widgets
            Text(
                text = "Active Home Screen Placements",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(bottom = Dimens.SpaceMedium)
            )

            // Showing standard active preview list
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
                            Icons.Default.Done,
                            null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Widgets Active & Syncing",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Mock Glance receivers updated successfully",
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
                        val matchedTopic = chats.find { it.id == defaultTopicId }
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
                                            defaultTopicId = chat.id
                                            dropdownExpanded = false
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
                                            widgetThemeMode = mode
                                            themeExpanded = false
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
                            onCheckedChange = { showBadgeCount = it }
                        )
                    }
                }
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
                        Text("Self Dialogues Quick Capture", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
                    text = chat?.title ?: "Writing Hub",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
