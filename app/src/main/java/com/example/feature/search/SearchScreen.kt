package com.example.feature.search

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.Dimens
import com.example.core.design.Shapes
import com.example.core.ui.EmptyState
import com.example.data.ChatEntity
import com.example.data.ChatRepository
import com.example.data.MessageEntity
import com.example.data.MessageRepository
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    chatRepository: ChatRepository,
    messageRepository: MessageRepository,
    onNavigateToChat: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<MessageEntity>>(emptyList()) }
    var chatMap by remember { mutableStateOf<Map<String, ChatEntity>>(emptyMap()) }

    // Resolve dialogue topics map
    LaunchedEffect(key1 = true) {
        val list = chatRepository.getAllChatsDirect()
        chatMap = list.associateBy { it.id }
    }

    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.length >= 2) {
            messageRepository.searchAllMessagesFlow(trimmed).collect { list ->
                searchResults = list
            }
        } else {
            searchResults = emptyList()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(modifier = Modifier.statusBarsPadding()) {
                TopAppBar(
                    title = {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text(stringResource(id = R.string.search), fontSize = 13.sp) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("global_search_input"),
                            singleLine = true,
                            shape = Shapes.InputRefined,
                            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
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
            if (searchResults.isEmpty()) {
                val isEmptyQuery = query.trim().length < 2
                EmptyState(
                    icon = Icons.Default.Search,
                    title = if (isEmptyQuery) stringResource(id = R.string.search) else stringResource(id = R.string.no_results),
                    description = if (isEmptyQuery) stringResource(id = R.string.search) else stringResource(id = R.string.no_results)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = Dimens.SpaceLarge, vertical = Dimens.SpaceMedium),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMedium)
                ) {
                    items(searchResults, key = { it.id }) { msg ->
                        val chat = chatMap[msg.chatId]
                        SearchResultRow(
                            message = msg,
                            chat = chat,
                            query = query.trim(),
                            onClick = { onNavigateToChat(msg.chatId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SearchResultRow(
    message: MessageEntity,
    chat: ChatEntity?,
    query: String,
    onClick: () -> Unit
) {
    val dateStr = remember(message.createdAt) {
        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        sdf.format(Date(message.createdAt))
    }

    val customAccent = remember(chat?.accentColor) {
        if (!chat?.accentColor.isNullOrEmpty()) {
            try {
                Color(AndroidColor.parseColor(chat?.accentColor))
            } catch (e: Exception) {
                null
            }
        } else null
    }

    // Highlight helper to underline or italicize matched words
    val highlightedText = remember(message.text, message.attachmentFileName, query) {
        val baseText = message.text ?: message.attachmentFileName ?: ""
        if (query.isEmpty() || !baseText.contains(query, ignoreCase = true)) {
            buildAnnotatedString { append(baseText) }
        } else {
            buildAnnotatedString {
                var currentIndex = 0
                val lowercaseBase = baseText.lowercase()
                val lowercaseQuery = query.lowercase()
                
                while (currentIndex < baseText.length) {
                    val matchIndex = lowercaseBase.indexOf(lowercaseQuery, currentIndex)
                    if (matchIndex == -1) {
                        append(baseText.substring(currentIndex))
                        break
                    }
                    if (matchIndex > currentIndex) {
                        append(baseText.substring(currentIndex, matchIndex))
                    }
                    withStyle(style = SpanStyle(fontWeight = FontWeight.Bold, background = Color.Yellow.copy(alpha = 0.35f))) {
                        append(baseText.substring(matchIndex, matchIndex + query.length))
                    }
                    currentIndex = matchIndex + query.length
                }
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = Shapes.CardRefined,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(Dimens.SpaceLarge)
        ) {
            // Header Topic label
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background((customAccent ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (chat != null && !chat.emojiIcon.isNullOrEmpty()) {
                        Text(chat.emojiIcon, fontSize = 11.sp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = customAccent ?: MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(Dimens.SpaceSmall))
                Text(
                    text = chat?.title ?: "Unresolved Dialogue",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = customAccent ?: MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = dateStr,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceMedium))

            // Body Highlight matching text
            Text(
                text = highlightedText,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )

            if (message.attachmentPath != null) {
                Spacer(modifier = Modifier.height(Dimens.SpaceSmall))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.InsertDriveFile,
                        contentDescription = "Attachment indicator icon",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "File Attachment: ${message.type}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
