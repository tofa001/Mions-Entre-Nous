package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.media.LocalMediaHelper
import com.example.core.model.ChatMessage
import com.example.core.model.Conversation
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MionsMediaBlock
import com.example.ui.components.NeighborAvatar
import kotlinx.coroutines.launch

@Composable
fun MessagesScreen(
    currentUserId: String,
    conversations: List<Conversation>,
    authorPhotos: Map<String, String> = emptyMap(),
    activeMessages: List<ChatMessage>,
    blockedIds: Set<String>,
    selectedConversationId: String?,
    onSelectConversation: (String?) -> Unit,
    onOpenMessages: (String) -> Unit,
    onCloseMessages: () -> Unit,
    onSendMessage: (Conversation, String, String?) -> Unit,
    onToggleBlock: (String) -> Unit,
    onReportUser: (String, String, String) -> Unit,
    onLeaveReview: (otherUserId: String, interactionId: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var search by remember { mutableStateOf("") }

    val selectedConv = conversations.firstOrNull { it.id == selectedConversationId }

    if (selectedConv != null) {
        BackHandler {
            onCloseMessages()
            onSelectConversation(null)
        }
        DisposableEffect(selectedConv.id) {
            onOpenMessages(selectedConv.id)
            onDispose { onCloseMessages() }
        }
        val otherUidInConv = selectedConv.participantIds.firstOrNull { it != currentUserId }.orEmpty()
        ChatDetailView(
            currentUserId = currentUserId,
            conversation = selectedConv,
            otherPhotoUrl = authorPhotos[otherUidInConv].orEmpty(),
            messages = activeMessages,
            blockedIds = blockedIds,
            onBack = {
                onCloseMessages()
                onSelectConversation(null)
            },
            onSend = { text, media -> onSendMessage(selectedConv, text, media) },
            onToggleBlock = onToggleBlock,
            onReportUser = onReportUser,
            onLeaveReview = onLeaveReview
        )
        return
    }

    val filtered = remember(conversations, search) {
        if (search.isBlank()) conversations
        else conversations.filter { conv ->
            conv.participantNames.values.any { it.contains(search, ignoreCase = true) } ||
                conv.lastMessage.contains(search, ignoreCase = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(strings.messagesTitle, style = MaterialTheme.typography.headlineMedium)
            }
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(strings.searchConversationsHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = strings.noConversationsTitle,
                        body = strings.noConversationsBody
                    )
                }
            } else {
                items(filtered, key = { it.id }) { conv ->
                    val otherUid = conv.participantIds.firstOrNull { it != currentUserId }.orEmpty()
                    val otherName = conv.participantNames[otherUid] ?: "Voisin"
                    val isUnread = currentUserId in conv.unreadBy
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectConversation(conv.id) }
                            .testTag("conversation_${conv.id}"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeighborAvatar(
                                name = otherName,
                                size = 48.dp,
                                photoUrl = authorPhotos[otherUid].orEmpty()
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = otherName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    Text(
                                        text = formatShortDate(conv.updatedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (conv.serviceTitle.isNotBlank()) {
                                    Text(
                                        text = conv.serviceTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = conv.lastMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isUnread) {
                                Spacer(Modifier.width(8.dp))
                                Badge { Text("•") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatDetailView(
    currentUserId: String,
    conversation: Conversation,
    otherPhotoUrl: String,
    messages: List<ChatMessage>,
    blockedIds: Set<String>,
    onBack: () -> Unit,
    onSend: (String, String?) -> Unit,
    onToggleBlock: (String) -> Unit,
    onReportUser: (String, String, String) -> Unit,
    onLeaveReview: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val otherUid = conversation.participantIds.firstOrNull { it != currentUserId }.orEmpty()
    val otherName = conversation.participantNames[otherUid] ?: "Voisin"
    val isBlocked = otherUid in blockedIds

    var draft by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val persisted = LocalMediaHelper.persistPickedMedia(context, uri, isVideo = false, prefix = "chat")
                if (!persisted.isNullOrBlank()) {
                    onSend("", persisted)
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val persisted = LocalMediaHelper.persistPickedMedia(context, uri, isVideo = true, prefix = "chatvid")
                if (!persisted.isNullOrBlank()) {
                    onSend("", persisted)
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Chat top bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.closeBtn)
                }
                NeighborAvatar(name = otherName, size = 38.dp, photoUrl = otherPhotoUrl)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(otherName, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    if (conversation.serviceTitle.isNotBlank()) {
                        Text(
                            conversation.serviceTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
                IconButton(onClick = { onLeaveReview(otherUid, conversation.id) }) {
                    Icon(Icons.Rounded.Star, contentDescription = strings.leaveReviewBtn, tint = MaterialTheme.colorScheme.secondary)
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Options")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(strings.leaveReviewBtn) },
                            leadingIcon = { Icon(Icons.Rounded.Star, null) },
                            onClick = {
                                menuExpanded = false
                                onLeaveReview(otherUid, conversation.id)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.reportAction) },
                            leadingIcon = { Icon(Icons.Rounded.Flag, null) },
                            onClick = {
                                menuExpanded = false
                                showReport = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isBlocked) strings.unblockBtn else strings.blockAction) },
                            leadingIcon = { Icon(Icons.Rounded.Block, null) },
                            onClick = {
                                menuExpanded = false
                                onToggleBlock(otherUid)
                            }
                        )
                    }
                }
            }
        }

        // Messages list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUserId
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (msg.mediaRef.isNotBlank()) {
                                MionsMediaBlock(
                                    mediaRef = msg.mediaRef,
                                    contentDescription = "Média partagé",
                                    subtitle = "Vidéo privée"
                                )
                                if (msg.text.isNotBlank()) Spacer(Modifier.height(6.dp))
                            }
                            if (msg.text.isNotBlank()) {
                                Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = formatShortDate(msg.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (isBlocked) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.blockedUserWarning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { onToggleBlock(otherUid) }) { Text(strings.unblockBtn) }
                }
            }
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = strings.addPhotoBtn)
                    }
                    IconButton(
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = strings.addVideoBtn)
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text(strings.typeMessageHint) },
                        shape = RoundedCornerShape(22.dp),
                        maxLines = 3,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSend(draft, null)
                                draft = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .testTag("send_chat_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = strings.sendBtn,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }

    if (showReport) {
        ReportDialog(
            onDismiss = { showReport = false },
            onSubmit = { reason, details ->
                onReportUser(otherUid, reason, details)
                showReport = false
            }
        )
    }
}
