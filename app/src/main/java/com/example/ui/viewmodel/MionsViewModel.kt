package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.LocalPreferences
import com.example.core.data.MionsDemoCatalog
import com.example.core.data.MionsRepository
import com.example.core.data.PreferencesRepository
import com.example.core.i18n.AppLanguage
import com.example.core.media.LocalMediaHelper
import com.example.core.model.CategoryConfig
import com.example.core.model.ChatMessage
import com.example.core.model.CommunityItem
import com.example.core.model.Conversation
import com.example.core.model.FeedPost
import com.example.core.model.ModerationReport
import com.example.core.model.NeighborReview
import com.example.core.model.NotificationItem
import com.example.core.model.PostCategory
import com.example.core.model.PostComment
import com.example.core.model.PrivateUser
import com.example.core.model.PublicProfile
import com.example.core.model.ServiceListing
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MionsViewModel(
    private val repository: MionsRepository,
    private val preferencesRepository: PreferencesRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserDisplayName: String,
    val currentUserPhotoUrl: String,
    val isEmailVerified: Boolean
) : ViewModel() {

    val isAdmin: Boolean = currentUserEmail.equals("cevatechnology68@gmail.com", ignoreCase = true) && isEmailVerified

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    val localPreferences: StateFlow<LocalPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalPreferences())

    private fun <T> Flow<T>.safeState(initial: T, label: String): StateFlow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Stream error in $label", fsError ?: error)
            emit(initial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val privateUser: StateFlow<PrivateUser?> = repository.observePrivateUser(currentUserId)
        .safeState(null, "privateUser")

    val remoteProfiles: StateFlow<List<PublicProfile>> = repository.observeProfiles(currentUserId)
        .safeState(emptyList(), "profiles")

    val remotePosts: StateFlow<List<FeedPost>> = repository.observePosts(currentUserId)
        .safeState(emptyList(), "posts")

    val remoteServices: StateFlow<List<ServiceListing>> = repository.observeServices(currentUserId)
        .safeState(emptyList(), "services")

    val remoteCommunityItems: StateFlow<List<CommunityItem>> = repository.observeCommunityItems(currentUserId)
        .safeState(emptyList(), "community")

    val remoteReviews: StateFlow<List<NeighborReview>> = repository.observeReviews(currentUserId)
        .safeState(emptyList(), "reviews")

    val conversations: StateFlow<List<Conversation>> = repository.observeConversations(currentUserId)
        .safeState(emptyList(), "conversations")

    val notifications: StateFlow<List<NotificationItem>> = repository.observeNotifications(currentUserId)
        .safeState(emptyList(), "notifications")

    val followingIds: StateFlow<Set<String>> = repository.observeFollowingIds(currentUserId)
        .safeState(emptySet(), "following")

    val blockedIds: StateFlow<Set<String>> = repository.observeBlockedIds(currentUserId)
        .safeState(emptySet(), "blocked")

    val reports: StateFlow<List<ModerationReport>> = repository.observeReports(isAdmin, currentUserId)
        .safeState(emptyList(), "reports")

    val remoteCategories: StateFlow<List<CategoryConfig>> = repository.observeCategories(currentUserId)
        .safeState(emptyList(), "categories")

    // Optimistic local state for starter Mions demo likes & comments count
    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _selectedCategory = MutableStateFlow(PostCategory.ALL)
    val selectedCategory: StateFlow<PostCategory> = _selectedCategory.asStateFlow()

    private val _activeComments = MutableStateFlow<List<PostComment>>(emptyList())
    val activeComments: StateFlow<List<PostComment>> = _activeComments.asStateFlow()
    private var commentsJob: Job? = null

    private val _activeMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val activeMessages: StateFlow<List<ChatMessage>> = _activeMessages.asStateFlow()
    private var messagesJob: Job? = null

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserInitialized(
                displayName = currentUserDisplayName,
                email = currentUserEmail,
                photoUrl = currentUserPhotoUrl
            )
        }
    }

    fun currentProfile(profiles: List<PublicProfile>): PublicProfile {
        return profiles.firstOrNull { it.userId == currentUserId }
            ?: PublicProfile(
                userId = currentUserId,
                displayName = currentUserDisplayName.ifBlank { currentUserEmail.substringBefore("@").ifBlank { "Voisin" } },
                city = privateUser.value?.city ?: "Mions",
                neighborhood = privateUser.value?.neighborhood ?: "Centre-Ville",
                photoUrl = currentUserPhotoUrl,
                verified = false
            )
    }

    fun mergedProfiles(remote: List<PublicProfile>): List<PublicProfile> {
        val seen = remote.map { it.userId }.toSet()
        return remote + MionsDemoCatalog.neighbors.filter { it.userId !in seen }
    }

    fun mergedPosts(remote: List<FeedPost>, blocked: Set<String>): List<FeedPost> {
        val live = remote.filter { (it.status == "ACTIVE" || isAdmin) && it.authorId !in blocked }
        val demo = MionsDemoCatalog.posts.filter { it.authorId !in blocked }
        return live + demo
    }

    fun mergedServices(remote: List<ServiceListing>, blocked: Set<String>): List<ServiceListing> {
        val live = remote.filter { it.status != "REMOVED" && it.authorId !in blocked }
        val demo = MionsDemoCatalog.services.filter { it.authorId !in blocked }
        return live + demo
    }

    fun mergedCommunity(remote: List<CommunityItem>): List<CommunityItem> {
        val live = remote.filter { it.status == "ACTIVE" }
        return live + MionsDemoCatalog.communityItems
    }

    fun mergedReviews(remote: List<NeighborReview>): List<NeighborReview> =
        remote + MionsDemoCatalog.reviews

    fun selectCategory(category: PostCategory) {
        _selectedCategory.value = category
    }

    fun updatePrivacy(locationSharing: Boolean, notificationsEnabled: Boolean, gdprConsent: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setLocationSharing(locationSharing)
            preferencesRepository.setNotificationsEnabled(notificationsEnabled)
            preferencesRepository.setGdprConsent(gdprConsent)
            repository.updatePrivacySettings(
                language = AppLanguage.FR.code,
                locationSharing = locationSharing,
                notificationsEnabled = notificationsEnabled,
                gdprConsent = gdprConsent
            )
        }
    }

    fun toggleLike(post: FeedPost) {
        val isLiked = post.id in _likedPostIds.value
        val isRemote = !post.id.startsWith("demo_")
        _likedPostIds.value = if (isLiked) _likedPostIds.value - post.id else _likedPostIds.value + post.id
        viewModelScope.launch {
            repository.togglePostLike(post.id, isLiked, isRemote)
            if (!isLiked) {
                repository.createNotification(
                    targetUserId = post.authorId,
                    type = "LIKE",
                    title = "Nouveau J'aime",
                    body = "${currentProfile(remoteProfiles.value).displayName} a aimé votre publication.",
                    actorName = currentProfile(remoteProfiles.value).displayName,
                    refId = post.id
                )
            }
        }
    }

    fun sharePost(post: FeedPost, feedback: String) {
        viewModelScope.launch {
            if (!post.id.startsWith("demo_")) {
                repository.incrementShareCount(post.id)
            }
            _toastEvents.emit(feedback)
        }
    }

    fun startObservingComments(postId: String) {
        commentsJob?.cancel()
        _activeComments.value = emptyList()
        commentsJob = viewModelScope.launch {
            repository.observeComments(postId, currentUserId)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Comments error", fsError ?: error)
                }
                .collect { _activeComments.value = it }
        }
    }

    fun stopObservingComments() {
        commentsJob?.cancel()
        commentsJob = null
    }

    fun addComment(post: FeedPost, text: String, parentCommentId: String? = null) {
        val profile = currentProfile(remoteProfiles.value)
        viewModelScope.launch {
            val res = repository.addComment(
                postId = post.id,
                authorName = profile.displayName,
                authorNeighborhood = profile.neighborhood,
                content = text,
                parentCommentId = parentCommentId,
                isRemotePost = !post.id.startsWith("demo_")
            )
            if (res.isSuccess) {
                repository.createNotification(
                    targetUserId = post.authorId,
                    type = if (parentCommentId.isNullOrBlank()) "COMMENT" else "REPLY",
                    title = if (parentCommentId.isNullOrBlank()) "Nouveau commentaire" else "Nouvelle réponse",
                    body = text.take(120),
                    actorName = profile.displayName,
                    refId = post.id
                )
            }
        }
    }

    fun toggleFollow(targetUserId: String) {
        if (targetUserId == currentUserId) return
        val currentlyFollowing = targetUserId in followingIds.value
        viewModelScope.launch {
            repository.toggleFollow(targetUserId, currentlyFollowing)
        }
    }

    fun toggleBlock(targetUserId: String, toastMessage: String? = null) {
        if (targetUserId == currentUserId) return
        val currentlyBlocked = targetUserId in blockedIds.value
        viewModelScope.launch {
            repository.toggleBlockUser(targetUserId, currentlyBlocked)
            if (!currentlyBlocked && toastMessage != null) _toastEvents.emit(toastMessage)
        }
    }

    fun publishPost(
        category: String,
        content: String,
        city: String,
        neighborhood: String,
        mediaType: String,
        mediaRef: String?,
        lat: Double,
        lng: Double,
        successMsg: String,
        onDone: () -> Unit
    ) {
        val profile = currentProfile(remoteProfiles.value)
        _isBusy.value = true
        viewModelScope.launch {
            val res = repository.createPost(
                authorName = profile.displayName,
                authorNeighborhood = profile.neighborhood,
                authorVerified = profile.verified,
                city = city,
                neighborhood = neighborhood,
                category = category,
                content = content,
                mediaType = mediaType,
                mediaRef = mediaRef,
                approxLat = lat,
                approxLng = lng
            )
            _isBusy.value = false
            if (res.isSuccess) {
                _toastEvents.emit(successMsg)
                onDone()
            } else {
                _toastEvents.emit(res.exceptionOrNull()?.localizedMessage ?: "Erreur lors de la publication")
            }
        }
    }

    fun publishService(
        listingType: String,
        title: String,
        description: String,
        category: String,
        city: String,
        neighborhood: String,
        availability: String,
        priceEur: Double,
        free: Boolean,
        exchangeAllowed: Boolean,
        mediaRef: String?,
        lat: Double,
        lng: Double,
        successMsg: String,
        onDone: () -> Unit
    ) {
        val profile = currentProfile(remoteProfiles.value)
        val priceLabel = when {
            free && exchangeAllowed -> "Gratuit / Échange"
            free -> "Gratuit"
            exchangeAllowed -> "${priceEur.toInt()} € ou échange"
            else -> "${priceEur.toInt()} €"
        }
        _isBusy.value = true
        viewModelScope.launch {
            val res = repository.createService(
                authorName = profile.displayName,
                authorNeighborhood = profile.neighborhood,
                authorVerified = profile.verified,
                listingType = listingType,
                title = title,
                description = description,
                category = category,
                city = city,
                neighborhood = neighborhood,
                availability = availability,
                priceLabel = priceLabel,
                priceEur = if (free) 0.0 else priceEur,
                free = free,
                exchangeAllowed = exchangeAllowed,
                mediaRef = mediaRef,
                approxLat = lat,
                approxLng = lng
            )
            _isBusy.value = false
            if (res.isSuccess) {
                _toastEvents.emit(successMsg)
                onDone()
            } else {
                _toastEvents.emit(res.exceptionOrNull()?.localizedMessage ?: "Erreur lors de la publication")
            }
        }
    }

    fun publishCommunityItem(
        itemType: String,
        title: String,
        description: String,
        city: String,
        neighborhood: String,
        dateLabel: String?,
        mediaRef: String?,
        successMsg: String,
        onDone: () -> Unit
    ) {
        val profile = currentProfile(remoteProfiles.value)
        _isBusy.value = true
        viewModelScope.launch {
            val res = repository.createCommunityItem(
                authorName = profile.displayName,
                itemType = itemType,
                title = title,
                description = description,
                city = city,
                neighborhood = neighborhood,
                dateLabel = dateLabel,
                mediaRef = mediaRef
            )
            _isBusy.value = false
            if (res.isSuccess) {
                _toastEvents.emit(successMsg)
                onDone()
            } else {
                _toastEvents.emit(res.exceptionOrNull()?.localizedMessage ?: "Erreur")
            }
        }
    }

    fun startConversation(
        otherUserId: String,
        otherUserName: String,
        serviceId: String? = null,
        serviceTitle: String? = null,
        onReady: (String) -> Unit
    ) {
        val profile = currentProfile(remoteProfiles.value)
        viewModelScope.launch {
            val res = repository.getOrCreateConversation(
                myName = profile.displayName,
                otherUserId = otherUserId,
                otherUserName = otherUserName,
                serviceId = serviceId,
                serviceTitle = serviceTitle
            )
            res.onSuccess { convId ->
                onReady(convId)
            }.onFailure {
                _toastEvents.emit(it.localizedMessage ?: "Impossible d'ouvrir la conversation")
            }
        }
    }

    fun openMessages(conversationId: String) {
        messagesJob?.cancel()
        _activeMessages.value = emptyList()
        messagesJob = viewModelScope.launch {
            repository.markConversationRead(conversationId)
            repository.observeMessages(conversationId, currentUserId)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    Log.w(TAG, "Messages error", fsError ?: error)
                }
                .collect { _activeMessages.value = it }
        }
    }

    fun closeMessages() {
        messagesJob?.cancel()
        messagesJob = null
    }

    fun sendMessage(conversation: Conversation, text: String, mediaRef: String?) {
        val profile = currentProfile(remoteProfiles.value)
        viewModelScope.launch {
            val res = repository.sendMessage(
                conversationId = conversation.id,
                participantIds = conversation.participantIds,
                senderName = profile.displayName,
                text = text,
                mediaRef = mediaRef
            )
            if (res.isSuccess) {
                val otherUid = conversation.participantIds.firstOrNull { it != currentUserId }
                if (otherUid != null) {
                    repository.createNotification(
                        targetUserId = otherUid,
                        type = "MESSAGE",
                        title = "Nouveau message",
                        body = text.ifBlank {
                            if (LocalMediaHelper.isVideoRef(mediaRef.orEmpty())) "Vidéo partagée" else "Photo partagée"
                        }.take(120),
                        actorName = profile.displayName,
                        refId = conversation.id
                    )
                }
            }
        }
    }

    fun markServiceCompleted(serviceId: String, msg: String) {
        viewModelScope.launch {
            if (!serviceId.startsWith("demo_")) {
                repository.markServiceCompleted(serviceId)
            }
            _toastEvents.emit(msg)
        }
    }

    fun submitReview(
        targetUserId: String,
        interactionId: String,
        rating: Int,
        comment: String,
        successMsg: String,
        onDone: () -> Unit
    ) {
        val profile = currentProfile(remoteProfiles.value)
        viewModelScope.launch {
            val res = repository.createVerifiedReview(
                authorName = profile.displayName,
                targetUserId = targetUserId,
                interactionId = interactionId,
                rating = rating,
                comment = comment
            )
            if (res.isSuccess) {
                repository.createNotification(
                    targetUserId = targetUserId,
                    type = "REVIEW",
                    title = "Nouvel avis 5 étoiles",
                    body = comment.take(120),
                    actorName = profile.displayName,
                    refId = interactionId
                )
                _toastEvents.emit(successMsg)
                onDone()
            } else {
                _toastEvents.emit("Avis réservé aux échanges réels vérifiés.")
            }
        }
    }

    fun submitReport(targetType: String, targetId: String, reason: String, details: String, successMsg: String) {
        viewModelScope.launch {
            val res = repository.submitReport(targetType, targetId, reason, details)
            if (res.isSuccess) {
                _toastEvents.emit(successMsg)
            }
        }
    }

    fun updateProfile(
        displayName: String,
        city: String,
        neighborhood: String,
        bio: String,
        servicesOffered: String,
        successMsg: String,
        photoUrl: String? = null,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.updateProfile(displayName, city, neighborhood, bio, servicesOffered, photoUrl)
            if (res.isSuccess) {
                _toastEvents.emit(successMsg)
                onDone()
            } else {
                _toastEvents.emit(res.exceptionOrNull()?.localizedMessage ?: "Erreur")
            }
        }
    }

    fun updateProfilePhoto(photoUrl: String, successMsg: String) {
        viewModelScope.launch {
            val res = repository.updateProfilePhoto(photoUrl)
            if (res.isSuccess) {
                _toastEvents.emit(successMsg)
            } else {
                _toastEvents.emit(res.exceptionOrNull()?.localizedMessage ?: "Erreur")
            }
        }
    }

    fun markAllNotificationsRead() {
        val unreadIds = notifications.value.filter { !it.read }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(currentUserId, unreadIds)
        }
    }

    fun deleteUserDataGdpr(successMsg: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteUserDataGdpr()
            preferencesRepository.clearAll()
            if (res.isSuccess) {
                _toastEvents.emit(successMsg)
                onDeleted()
            }
        }
    }

    // --- ADMIN ---

    fun adminUpdateReport(reportId: String, status: String) {
        viewModelScope.launch { repository.updateReportStatus(reportId, status) }
    }

    fun adminModeratePost(postId: String, status: String) {
        viewModelScope.launch { repository.moderatePostStatus(postId, status) }
    }

    fun adminToggleVerified(userId: String, current: Boolean) {
        viewModelScope.launch { repository.adminToggleUserVerified(userId, !current) }
    }

    fun adminToggleSuspended(userId: String, suspended: Boolean) {
        viewModelScope.launch { repository.adminToggleUserSuspended(userId, suspended) }
    }

    fun adminAddCategory(slug: String, fr: String, ar: String, en: String) {
        viewModelScope.launch { repository.adminAddCategory(slug, fr, ar, en) }
    }

    override fun onCleared() {
        super.onCleared()
        commentsJob?.cancel()
        messagesJob?.cancel()
    }

    private companion object {
        const val TAG = "MionsVM"
    }
}
