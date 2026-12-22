package com.example.feature.pinned

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.Dimens
import com.example.core.design.Shapes
import com.example.core.ui.EmptyState
import com.example.data.MessageEntity
import com.example.ui.screens.thread.ThreadViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinnedMessagesScreen(
    viewModel: ThreadViewModel,
    onNavigateBack: () -> Unit
) {
    val pinnedMessages by viewModel.pinnedMessages.collectAsState()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(modifier = Modifier.statusBarsPadding()) {
                TopAppBar(
                    title = {
                        Text(
                            text = "Pinned Notes",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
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
            if (pinnedMessages.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.PushPin,
                    title = "No Pinned Messages",
                    description = "When managing self-dialogues, pull contextual menu options to pin milestones, ideas, check lists or bookmarks here."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = Dimens.SpaceLarge, vertical = Dimens.SpaceMedium),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMedium)
                ) {
                    items(pinnedMessages, key = { it.id }) { msg ->
                        PinnedMessageRow(
                            message = msg,
                            onUnpinClick = { viewModel.togglePinMessage(msg) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PinnedMessageRow(
    message: MessageEntity,
    onUnpinClick: () -> Unit
) {
    val formattedDate = remember(message.createdAt) {
        val sdf = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault())
        sdf.format(Date(message.createdAt))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = Shapes.CardRefined,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(Dimens.SpaceLarge)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.PushPin,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(Dimens.SpaceSmall))
                Text(
                    text = "Pinned on $formattedDate",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = onUnpinClick,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.heightIn(max = 24.dp)
                ) {
                    Text("Unpin", fontSize = 12.sp, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceSmall))

            // Body text preview
            Text(
                text = message.text ?: message.attachmentFileName ?: "[Attachment payload]",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 18.sp
            )

            if (message.attachmentPath != null) {
                Spacer(modifier = Modifier.height(Dimens.SpaceSmall))
                SuggestionChip(
                    onClick = {},
                    label = { Text("Meta: ${message.artificialMimeType ?: message.attachmentMimeType ?: "Unknown"}", fontSize = 10.sp) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                )
            }
        }
    }
}

// Inline extension mapping
private val MessageEntity.artificialMimeType: String?
    get() = if (type != "TEXT" && type != "MARKDOWN") type else null
