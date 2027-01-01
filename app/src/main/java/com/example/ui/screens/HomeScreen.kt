package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.FeedPost
import com.example.core.model.PostCategory
import com.example.core.model.PostComment
import com.example.core.model.PublicProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MionsImage
import com.example.ui.components.MionsLogoBadge
import com.example.ui.components.MionsMediaBlock
import com.example.ui.components.NeighborAvatar
import com.example.ui.components.PillBadge
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    currentUser: PublicProfile,
    posts: List<FeedPost>,
    authorPhotos: Map<String, String> = emptyMap(),
    selectedCategory: PostCategory,
    likedPostIds: Set<String>,
    followingIds: Set<String>,
    activeComments: List<PostComment>,
    unreadNotificationCount: Int,
    onSelectCategory: (PostCategory) -> Unit,
    onToggleLike: (FeedPost) -> Unit,
    onSharePost: (FeedPost) -> Unit,
    onToggleFollow: (String) -> Unit,
    onOpenComments: (String) -> Unit,
    onCloseComments: () -> Unit,
    onAddComment: (FeedPost, String, String?) -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenNotifications: () -> Unit,
    onMessageAuthor: (String, String) -> Unit,
    onReportPost: (String, String, String) -> Unit,
    onBlockUser: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var commentSheetPost by remember { mutableStateOf<FeedPost?>(null) }
    var reportTargetPost by remember { mutableStateOf<FeedPost?>(null) }

    val filteredPosts = remember(posts, selectedCategory) {
        if (selectedCategory == PostCategory.ALL) posts
        else posts.filter { PostCategory.fromSlug(it.category) == selectedCategory }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top editorial header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MionsLogoBadge(size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.welcomeNeighbor}, ${currentUser.displayName.substringBefore(" ")}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${currentUser.city} · ${currentUser.neighborhood}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationCount > 0) {
                                    Badge { Text("$unreadNotificationCount") }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = strings.notificationsTitle,
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Sunlit Mions Community Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(152.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onOpenCommunity() }
                        .testTag("community_hub_banner")
                ) {
                    MionsImage(
                        mediaRef = "drawable:img_mions_hero",
                        contentDescription = strings.communityTitle,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xD9124732),
                                        Color(0x88124732),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PillBadge(
                            text = strings.communitySpaceBtn,
                            containerColor = Color.White.copy(alpha = 0.92f),
                            contentColor = MaterialTheme.colorScheme.primary,
                            icon = Icons.Rounded.Groups
                        )
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.widthIn(max = 260.dp)
                        )
                        Text(
                            text = "${posts.size} publications locales actives",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            // Recent community quick strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.recentActivityTitle,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(PostCategory.entries) { category ->
                            val selected = category == selectedCategory
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectCategory(category) },
                                label = { Text(strings.categoryLabel(category)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("cat_chip_${category.slug}")
                            )
                        }
                    }
                }
            }

            if (filteredPosts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.VolunteerActivism,
                        title = strings.emptyFeedTitle,
                        body = strings.emptyFeedBody,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(filteredPosts, key = { it.id }) { post ->
                    FeedPostCard(
                        post = post,
                        authorPhotoUrl = authorPhotos[post.authorId].orEmpty(),
                        isLiked = post.id in likedPostIds,
                        isFollowing = post.authorId in followingIds,
                        isOwnPost = post.authorId == currentUser.userId,
                        onLike = { onToggleLike(post) },
                        onComment = {
                            commentSheetPost = post
                            onOpenComments(post.id)
                        },
                        onShare = { onSharePost(post) },
                        onToggleFollow = { onToggleFollow(post.authorId) },
                        onMessageAuthor = { onMessageAuthor(post.authorId, post.authorName) },
                        onReport = { reportTargetPost = post },
                        onBlock = { onBlockUser(post.authorId) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    if (commentSheetPost != null) {
        val targetPost = commentSheetPost!!
        DisposableEffect(targetPost.id) {
            onDispose { onCloseComments() }
        }
        CommentsBottomSheet(
            post = targetPost,
            comments = activeComments,
            onDismiss = {
                commentSheetPost = null
                onCloseComments()
            },
            onSendComment = { text, parentId ->
                onAddComment(targetPost, text, parentId)
            }
        )
    }

    if (reportTargetPost != null) {
        val target = reportTargetPost!!
        ReportDialog(
            onDismiss = { reportTargetPost = null },
            onSubmit = { reason, details ->
                onReportPost(target.id, reason, details)
                reportTargetPost = null
            }
        )
    }
}

@Composable
private fun FeedPostCard(
    post: FeedPost,
    authorPhotoUrl: String,
    isLiked: Boolean,
    isFollowing: Boolean,
    isOwnPost: Boolean,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onToggleFollow: () -> Unit,
    onMessageAuthor: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var menuExpanded by remember { mutableStateOf(false) }
    val cat = PostCategory.fromSlug(post.category)
    val dateStr = remember(post.createdAt) {
        formatShortDate(post.createdAt)
    }
    val displayLikes = post.likeCount + if (isLiked && post.id.startsWith("demo_")) 1 else 0

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeighborAvatar(
                    name = post.authorName,
                    size = 44.dp,
                    verified = post.authorVerified,
                    photoUrl = authorPhotoUrl
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${post.neighborhood} · $dateStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!isOwnPost) {
                    TextButton(
                        onClick = onToggleFollow,
                        modifier = Modifier.testTag("follow_btn_${post.id}")
                    ) {
                        Text(
                            text = if (isFollowing) strings.followingLabel else strings.followAction,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Options")
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(strings.contactBtn) },
                                onClick = {
                                    menuExpanded = false
                                    onMessageAuthor()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.reportAction) },
                                leadingIcon = { Icon(Icons.Rounded.Flag, null) },
                                onClick = {
                                    menuExpanded = false
                                    onReport()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.blockAction, color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuExpanded = false
                                    onBlock()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillBadge(text = strings.categoryLabel(cat))
                if (post.status == "REMOVED") {
                    PillBadge(
                        text = "Retiré",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = post.content,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (post.mediaRef.isNotBlank() || post.mediaType == "VIDEO") {
                Spacer(Modifier.height(12.dp))
                MionsMediaBlock(
                    mediaRef = post.mediaRef,
                    mediaType = post.mediaType,
                    contentDescription = post.content.take(40),
                    subtitle = post.neighborhood
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = onLike,
                    modifier = Modifier.testTag("like_btn_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = strings.likeAction,
                        tint = if (isLiked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("$displayLikes")
                }
                TextButton(
                    onClick = onComment,
                    modifier = Modifier.testTag("comment_btn_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = strings.commentAction,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("${post.commentCount}")
                }
                TextButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("share_btn_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = strings.shareAction,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.shareAction)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsBottomSheet(
    post: FeedPost,
    comments: List<PostComment>,
    onDismiss: () -> Unit,
    onSendComment: (String, String?) -> Unit
) {
    val strings = LocalAppStrings.current
    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<PostComment?>(null) }

    val topLevel = comments.filter { it.parentCommentId.isBlank() }
    val repliesByParent = comments.filter { it.parentCommentId.isNotBlank() }.groupBy { it.parentCommentId }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(strings.commentsTitle, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (topLevel.isEmpty()) {
                    item {
                        Text(
                            text = "Aucun commentaire pour l'instant. Lancez la conversation !",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(topLevel, key = { it.id }) { comment ->
                        CommentBubble(
                            comment = comment,
                            onReply = { replyingTo = comment }
                        )
                        val replies = repliesByParent[comment.id].orEmpty()
                        replies.forEach { reply ->
                            Box(modifier = Modifier.padding(start = 28.dp, top = 6.dp)) {
                                CommentBubble(comment = reply, onReply = { replyingTo = comment })
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = replyingTo != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${strings.replyToPrefix}${replyingTo?.authorName.orEmpty()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = { replyingTo = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.cancelBtn, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(strings.writeCommentHint) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input"),
                    shape = RoundedCornerShape(16.dp),
                    maxLines = 3
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSendComment(draft, replyingTo?.id)
                            draft = ""
                            replyingTo = null
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("send_comment_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = strings.sendBtn,
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentBubble(comment: PostComment, onReply: () -> Unit) {
    val strings = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(comment.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(comment.authorNeighborhood, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(4.dp))
            Text(comment.content, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onReply) {
                Text(strings.replyAction, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun ReportDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var reason by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.reportUserTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(strings.reportReasonHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text(strings.reportDetailsHint) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(reason.ifBlank { "Contenu inapproprié" }, details) }) {
                Text(strings.submitReportBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBtn) }
        }
    )
}

fun formatShortDate(timestamp: Timestamp?): String {
    if (timestamp == null) return "À l'instant"
    val diffMin = (System.currentTimeMillis() - timestamp.toDate().time) / 60000L
    return when {
        diffMin < 1 -> "À l'instant"
        diffMin < 60 -> "Il y a $diffMin min"
        diffMin < 1440 -> "Il y a ${diffMin / 60} h"
        else -> SimpleDateFormat("d MMM", Locale.FRENCH).format(timestamp.toDate())
    }
}
