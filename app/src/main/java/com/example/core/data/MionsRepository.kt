package com.example.core.data

import android.content.Context
import com.example.R
import com.example.core.model.CategoryConfig
import com.example.core.model.ChatMessage
import com.example.core.model.CommunityItem
import com.example.core.model.Conversation
import com.example.core.model.FeedPost
import com.example.core.model.ModerationReport
import com.example.core.model.NeighborReview
import com.example.core.model.NotificationItem
import com.example.core.model.PostComment
import com.example.core.model.PrivateUser
import com.example.core.model.PublicProfile
import com.example.core.model.ServiceListing
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MionsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: (error as? Exception)
            if (root != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    // --- BOOTSTRAP & PROFILES ---

    suspend fun ensureUserInitialized(
        displayName: String,
        email: String,
        photoUrl: String
    ): Result<Unit> = runCatchingFirestore(OperationType.WRITE, "users/bootstrap") {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        val userSnap = userRef.get().await()
        if (!userSnap.exists()) {
            val payload = mapOf(
                "userId" to uid,
                "email" to email.take(160),
                "city" to "Mions",
                "neighborhood" to "Centre-Ville",
                "language" to "FR",
                "locationSharing" to true,
                "gdprConsent" to true,
                "notificationsEnabled" to true,
                "suspended" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(payload).await()
        }

        val profileRef = db.collection("profiles").document(uid)
        val profileSnap = profileRef.get().await()
        if (!profileSnap.exists()) {
            val cleanName = displayName.ifBlank { email.substringBefore("@").ifBlank { "Voisin de Mions" } }.take(80)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "city" to "Mions",
                "neighborhood" to "Centre-Ville",
                "bio" to "Nouveau voisin sur Mions Entraide.",
                "servicesOffered" to "",
                "photoUrl" to photoUrl.take(500),
                "verified" to false,
                "completedServices" to 0L,
                "ratingSum" to 0L,
                "ratingCount" to 0L,
                "followerCount" to 0L,
                "visibility" to "COMMUNITY",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            profileRef.set(payload).await()
        }
    }

    fun observePrivateUser(userId: String): Flow<PrivateUser?> = flow {
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(PrivateUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(OperationType.GET, "users/$userId", userId)
        )
    }

    fun observeProfiles(currentUid: String): Flow<List<PublicProfile>> = flow {
        emitAll(
            db.collection("profiles")
                .whereEqualTo("visibility", "COMMUNITY")
                .snapshots()
                .map { snap -> snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(OperationType.LIST, "profiles", currentUid)
        )
    }

    suspend fun updateProfile(
        displayName: String,
        city: String,
        neighborhood: String,
        bio: String,
        servicesOffered: String,
        photoUrl: String? = null
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "profiles") {
        val uid = requireUserId()
        require(displayName.trim().isNotEmpty()) { "Name required" }
        val profileUpdates = buildMap<String, Any> {
            put("displayName", displayName.trim().take(80))
            put("city", city.trim().take(80))
            put("neighborhood", neighborhood.trim().take(80))
            put("bio", bio.trim().take(500))
            put("servicesOffered", servicesOffered.trim().take(300))
            if (photoUrl != null) {
                put("photoUrl", photoUrl.trim().take(500))
            }
            put("updatedAt", FieldValue.serverTimestamp())
        }
        db.collection("profiles").document(uid).update(profileUpdates).await()
        db.collection("users").document(uid).update(
            mapOf(
                "city" to city.trim().take(80),
                "neighborhood" to neighborhood.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateProfilePhoto(photoUrl: String): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "profiles") {
            val uid = requireUserId()
            db.collection("profiles").document(uid).update(
                mapOf(
                    "photoUrl" to photoUrl.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun updatePrivacySettings(
        language: String,
        locationSharing: Boolean,
        notificationsEnabled: Boolean,
        gdprConsent: Boolean
    ): Result<Unit> = runCatchingFirestore(OperationType.UPDATE, "users") {
        val uid = requireUserId()
        db.collection("users").document(uid).update(
            mapOf(
                "language" to language,
                "locationSharing" to locationSharing,
                "notificationsEnabled" to notificationsEnabled,
                "gdprConsent" to gdprConsent,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteUserDataGdpr(): Result<Unit> = runCatchingFirestore(OperationType.DELETE, "users") {
        val uid = requireUserId()
        db.collection("profiles").document(uid).delete().await()
        db.collection("users").document(uid).delete().await()
    }

    // --- FEED POSTS ---

    fun observePosts(currentUid: String): Flow<List<FeedPost>> = flow {
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "COMMUNITY")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FeedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, "posts", currentUid)
        )
    }

    suspend fun createPost(
        authorName: String,
        authorNeighborhood: String,
        authorVerified: Boolean,
        city: String,
        neighborhood: String,
        category: String,
        content: String,
        mediaType: String,
        mediaRef: String?,
        approxLat: Double,
        approxLng: Double
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "posts") {
        val uid = requireUserId()
        val cleanContent = content.trim()
        require(cleanContent.length >= 3) { "Content too short" }
        val payload = buildMap<String, Any> {
            put("authorId", uid)
            put("authorName", authorName.ifBlank { "Voisin" }.take(80))
            put("authorNeighborhood", authorNeighborhood.ifBlank { "Centre-Ville" }.take(80))
            put("authorVerified", authorVerified)
            put("city", city.ifBlank { "Mions" }.take(80))
            put("neighborhood", neighborhood.ifBlank { "Centre-Ville" }.take(80))
            put("category", category.take(60))
            put("content", cleanContent.take(2000))
            put("mediaType", mediaType)
            if (!mediaRef.isNullOrBlank()) put("mediaRef", mediaRef.take(500))
            put("approxLat", approxLat)
            put("approxLng", approxLng)
            put("likeCount", 0L)
            put("commentCount", 0L)
            put("shareCount", 0L)
            put("visibility", "COMMUNITY")
            put("status", "ACTIVE")
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        db.collection("posts").document().set(payload).await()
    }

    suspend fun togglePostLike(postId: String, currentlyLiked: Boolean, isRemotePost: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "posts/$postId/likes") {
            val uid = requireUserId()
            val likeRef = db.collection("posts").document(postId).collection("likes").document(uid)
            if (currentlyLiked) {
                likeRef.delete().await()
                if (isRemotePost) {
                    db.collection("posts").document(postId).update(
                        mapOf("likeCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            } else {
                likeRef.set(mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
                if (isRemotePost) {
                    db.collection("posts").document(postId).update(
                        mapOf("likeCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            }
        }

    fun observeComments(postId: String, currentUid: String): Flow<List<PostComment>> = flow {
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, "posts/$postId/comments", currentUid)
        )
    }

    suspend fun addComment(
        postId: String,
        authorName: String,
        authorNeighborhood: String,
        content: String,
        parentCommentId: String?,
        isRemotePost: Boolean
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "posts/$postId/comments") {
        val uid = requireUserId()
        val clean = content.trim()
        require(clean.isNotEmpty()) { "Comment empty" }
        val payload = buildMap<String, Any> {
            put("postId", postId)
            put("authorId", uid)
            put("authorName", authorName.ifBlank { "Voisin" }.take(80))
            put("authorNeighborhood", authorNeighborhood.ifBlank { "Centre-Ville" }.take(80))
            if (!parentCommentId.isNullOrBlank()) put("parentCommentId", parentCommentId.take(128))
            put("content", clean.take(1000))
            put("createdAt", FieldValue.serverTimestamp())
        }
        db.collection("posts").document(postId).collection("comments").document().set(payload).await()
        if (isRemotePost) {
            db.collection("posts").document(postId).update(
                mapOf("commentCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }
    }

    suspend fun incrementShareCount(postId: String): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "posts/$postId") {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf("shareCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    // --- FOLLOWING & BLOCKING ---

    fun observeFollowingIds(userId: String): Flow<Set<String>> = flow {
        emitAll(
            db.collection("users").document(userId).collection("following")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .logAndRethrow(OperationType.LIST, "users/$userId/following", userId)
        )
    }

    suspend fun toggleFollow(targetUserId: String, currentlyFollowing: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "users/following/$targetUserId") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("following").document(targetUserId)
            if (currentlyFollowing) {
                ref.delete().await()
            } else {
                ref.set(mapOf("targetUserId" to targetUserId, "createdAt" to FieldValue.serverTimestamp())).await()
            }
        }

    fun observeBlockedIds(userId: String): Flow<Set<String>> = flow {
        emitAll(
            db.collection("users").document(userId).collection("blocked")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .logAndRethrow(OperationType.LIST, "users/$userId/blocked", userId)
        )
    }

    suspend fun toggleBlockUser(targetUserId: String, currentlyBlocked: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.WRITE, "users/blocked/$targetUserId") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("blocked").document(targetUserId)
            if (currentlyBlocked) {
                ref.delete().await()
            } else {
                ref.set(mapOf("targetUserId" to targetUserId, "createdAt" to FieldValue.serverTimestamp())).await()
            }
        }

    // --- LOCAL SERVICES ---

    fun observeServices(currentUid: String): Flow<List<ServiceListing>> = flow {
        emitAll(
            db.collection("services")
                .whereEqualTo("visibility", "COMMUNITY")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, "services", currentUid)
        )
    }

    suspend fun createService(
        authorName: String,
        authorNeighborhood: String,
        authorVerified: Boolean,
        listingType: String,
        title: String,
        description: String,
        category: String,
        city: String,
        neighborhood: String,
        availability: String,
        priceLabel: String,
        priceEur: Double,
        free: Boolean,
        exchangeAllowed: Boolean,
        mediaRef: String?,
        approxLat: Double,
        approxLng: Double
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "services") {
        val uid = requireUserId()
        require(title.trim().length >= 3) { "Title too short" }
        require(description.trim().length >= 5) { "Description too short" }
        val payload = buildMap<String, Any> {
            put("authorId", uid)
            put("authorName", authorName.ifBlank { "Voisin" }.take(80))
            put("authorNeighborhood", authorNeighborhood.ifBlank { "Centre-Ville" }.take(80))
            put("authorVerified", authorVerified)
            put("listingType", listingType)
            put("title", title.trim().take(120))
            put("description", description.trim().take(1500))
            put("category", category.take(60))
            put("city", city.ifBlank { "Mions" }.take(80))
            put("neighborhood", neighborhood.ifBlank { "Centre-Ville" }.take(80))
            put("availability", availability.trim().ifBlank { "Flexible" }.take(120))
            put("priceLabel", priceLabel.trim().ifBlank { if (free) "Gratuit" else "${priceEur.toInt()} €" }.take(60))
            put("priceEur", priceEur)
            put("free", free)
            put("exchangeAllowed", exchangeAllowed)
            if (!mediaRef.isNullOrBlank()) put("mediaRef", mediaRef.take(500))
            put("approxLat", approxLat)
            put("approxLng", approxLng)
            put("status", "ACTIVE")
            put("visibility", "COMMUNITY")
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        db.collection("services").document().set(payload).await()
    }

    suspend fun markServiceCompleted(serviceId: String): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "services/$serviceId") {
            val uid = requireUserId()
            db.collection("services").document(serviceId).update(
                mapOf("status" to "COMPLETED", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            db.collection("profiles").document(uid).update(
                mapOf("completedServices" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    // --- PRIVATE MESSAGING ---

    fun conversationIdFor(uidA: String, uidB: String): String {
        val sorted = listOf(uidA, uidB).sorted()
        return "${sorted[0]}__${sorted[1]}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    }

    fun observeConversations(currentUid: String): Flow<List<Conversation>> = flow {
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantIds", currentUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, "conversations", currentUid)
        )
    }

    fun observeMessages(conversationId: String, currentUid: String): Flow<List<ChatMessage>> = flow {
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantIds", currentUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, "conversations/$conversationId/messages", currentUid)
        )
    }

    suspend fun getOrCreateConversation(
        myName: String,
        otherUserId: String,
        otherUserName: String,
        serviceId: String? = null,
        serviceTitle: String? = null
    ): Result<String> = runCatchingFirestore(OperationType.CREATE, "conversations") {
        val uid = requireUserId()
        val convId = conversationIdFor(uid, otherUserId)
        val ref = db.collection("conversations").document(convId)
        val snap = ref.get().await()
        if (!snap.exists()) {
            val participants = listOf(uid, otherUserId).sorted()
            val payload = buildMap<String, Any> {
                put("participantIds", participants)
                put("participantNames", mapOf(uid to myName.ifBlank { "Moi" }, otherUserId to otherUserName.ifBlank { "Voisin" }))
                put("lastMessage", if (!serviceTitle.isNullOrBlank()) "À propos : $serviceTitle" else "Nouvelle conversation")
                put("lastSenderId", uid)
                put("unreadBy", listOf(otherUserId))
                if (!serviceId.isNullOrBlank()) put("serviceId", serviceId.take(128))
                if (!serviceTitle.isNullOrBlank()) put("serviceTitle", serviceTitle.take(120))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
        }
        convId
    }

    suspend fun sendMessage(
        conversationId: String,
        participantIds: List<String>,
        senderName: String,
        text: String,
        mediaRef: String?
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "conversations/$conversationId/messages") {
        val uid = requireUserId()
        val clean = text.trim()
        require(clean.isNotEmpty() || !mediaRef.isNullOrBlank()) { "Empty message" }
        val otherUid = participantIds.firstOrNull { it != uid } ?: uid
        val msgPayload = buildMap<String, Any> {
            put("conversationId", conversationId)
            put("senderId", uid)
            put("senderName", senderName.ifBlank { "Voisin" }.take(80))
            put("participantIds", participantIds)
            put("text", clean.take(1500))
            if (!mediaRef.isNullOrBlank()) put("mediaRef", mediaRef.take(500))
            put("createdAt", FieldValue.serverTimestamp())
        }
        db.collection("conversations").document(conversationId).collection("messages").document().set(msgPayload).await()
        db.collection("conversations").document(conversationId).update(
            mapOf(
                "lastMessage" to (if (clean.isNotEmpty()) clean.take(200) else "Photo partagée"),
                "lastSenderId" to uid,
                "unreadBy" to listOf(otherUid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun markConversationRead(conversationId: String): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "conversations/$conversationId") {
            val uid = requireUserId()
            db.collection("conversations").document(conversationId).update(
                mapOf("unreadBy" to FieldValue.arrayRemove(uid), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    // --- COMMUNITY ---

    fun observeCommunityItems(currentUid: String): Flow<List<CommunityItem>> = flow {
        emitAll(
            db.collection("community_items")
                .whereEqualTo("visibility", "COMMUNITY")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, "community_items", currentUid)
        )
    }

    suspend fun createCommunityItem(
        authorName: String,
        itemType: String,
        title: String,
        description: String,
        city: String,
        neighborhood: String,
        dateLabel: String?,
        mediaRef: String?
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "community_items") {
        val uid = requireUserId()
        val payload = buildMap<String, Any> {
            put("authorId", uid)
            put("authorName", authorName.ifBlank { "Voisin" }.take(80))
            put("itemType", itemType)
            put("title", title.trim().take(120))
            put("description", description.trim().take(1500))
            put("city", city.ifBlank { "Mions" }.take(80))
            put("neighborhood", neighborhood.ifBlank { "Centre-Ville" }.take(80))
            if (!dateLabel.isNullOrBlank()) put("dateLabel", dateLabel.trim().take(80))
            if (!mediaRef.isNullOrBlank()) put("mediaRef", mediaRef.take(500))
            put("visibility", "COMMUNITY")
            put("status", "ACTIVE")
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        db.collection("community_items").document().set(payload).await()
    }

    // --- REVIEWS ---

    fun observeReviews(currentUid: String): Flow<List<NeighborReview>> = flow {
        emitAll(
            db.collection("reviews")
                .whereEqualTo("visibility", "COMMUNITY")
                .snapshots()
                .map { snap ->
                    snap.toObjects(NeighborReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, "reviews", currentUid)
        )
    }

    suspend fun createVerifiedReview(
        authorName: String,
        targetUserId: String,
        interactionId: String,
        rating: Int,
        comment: String
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "reviews") {
        val uid = requireUserId()
        require(uid != targetUserId) { "Self-review forbidden" }
        require(rating in 1..5) { "Invalid rating" }
        require(comment.trim().length >= 3) { "Comment too short" }
        val payload = mapOf(
            "authorId" to uid,
            "authorName" to authorName.ifBlank { "Voisin" }.take(80),
            "targetUserId" to targetUserId,
            "interactionId" to interactionId,
            "rating" to rating.toLong(),
            "comment" to comment.trim().take(800),
            "visibility" to "COMMUNITY",
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("reviews").document().set(payload).await()
    }

    // --- NOTIFICATIONS ---

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, "users/$userId/notifications", userId)
        )
    }

    suspend fun createNotification(
        targetUserId: String,
        type: String,
        title: String,
        body: String,
        actorName: String,
        refId: String? = null
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "users/$targetUserId/notifications") {
        val uid = requireUserId()
        if (targetUserId == uid || targetUserId.startsWith("demo_")) return@runCatchingFirestore
        val payload = buildMap<String, Any> {
            put("type", type)
            put("title", title.take(120))
            put("body", body.take(300))
            put("actorId", uid)
            put("actorName", actorName.ifBlank { "Voisin" }.take(80))
            if (!refId.isNullOrBlank()) put("refId", refId.take(128))
            put("read", false)
            put("createdAt", FieldValue.serverTimestamp())
        }
        db.collection("users").document(targetUserId).collection("notifications").document().set(payload).await()
    }

    suspend fun markAllNotificationsRead(userId: String, ids: List<String>): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "users/$userId/notifications") {
            requireUserId()
            ids.forEach { id ->
                db.collection("users").document(userId).collection("notifications").document(id)
                    .update("read", true).await()
            }
        }

    // --- MODERATION & ADMIN ---

    fun observeReports(isAdmin: Boolean, currentUid: String): Flow<List<ModerationReport>> = flow {
        val query = if (isAdmin) {
            db.collection("reports")
        } else {
            db.collection("reports").whereEqualTo("reporterId", currentUid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, "reports", currentUid)
        )
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String
    ): Result<Unit> = runCatchingFirestore(OperationType.CREATE, "reports") {
        val uid = requireUserId()
        val payload = buildMap<String, Any> {
            put("reporterId", uid)
            put("targetType", targetType)
            put("targetId", targetId.take(128))
            put("reason", reason.trim().ifBlank { "Contenu inapproprié" }.take(120))
            if (details.isNotBlank()) put("details", details.trim().take(800))
            put("status", "OPEN")
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        db.collection("reports").document().set(payload).await()
    }

    suspend fun updateReportStatus(reportId: String, status: String): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "reports/$reportId") {
            requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun moderatePostStatus(postId: String, status: String): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "posts/$postId") {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun adminToggleUserSuspended(targetUserId: String, suspended: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "users/$targetUserId") {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf("suspended" to suspended, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun adminToggleUserVerified(targetUserId: String, verified: Boolean): Result<Unit> =
        runCatchingFirestore(OperationType.UPDATE, "profiles/$targetUserId") {
            requireUserId()
            db.collection("profiles").document(targetUserId).update(
                mapOf("verified" to verified, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    fun observeCategories(currentUid: String): Flow<List<CategoryConfig>> = flow {
        emitAll(
            db.collection("categories")
                .whereEqualTo("visibility", "COMMUNITY")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CategoryConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .logAndRethrow(OperationType.LIST, "categories", currentUid)
        )
    }

    suspend fun adminAddCategory(slug: String, labelFr: String, labelAr: String, labelEn: String): Result<Unit> =
        runCatchingFirestore(OperationType.CREATE, "categories") {
            requireUserId()
            val payload = mapOf(
                "slug" to slug.trim().lowercase().take(50),
                "labelFr" to labelFr.trim().take(60),
                "labelAr" to labelAr.trim().take(60),
                "labelEn" to labelEn.trim().take(60),
                "active" to true,
                "sortOrder" to 10L,
                "visibility" to "COMMUNITY",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("categories").document().set(payload, SetOptions.merge()).await()
        }

    private suspend fun <T> runCatchingFirestore(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
