package com.example.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PostCategory(val slug: String) {
    ALL("all"),
    ENTRAIDE("entraide"),
    SERVICES("services"),
    JARDINAGE("jardinage"),
    MAISON("maison"),
    AUTOMOBILE("automobile"),
    EVENEMENTS("evenements"),
    DONS("dons"),
    QUARTIER("quartier"),
    OBJETS("objets");

    companion object {
        fun fromSlug(raw: String): PostCategory =
            entries.firstOrNull { it.slug.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: ENTRAIDE
    }
}

enum class ServiceListingType(val raw: String) {
    NEED_HELP("NEED_HELP"),
    OFFER_HELP("OFFER_HELP");

    companion object {
        fun fromRaw(raw: String): ServiceListingType =
            entries.firstOrNull { it.raw == raw } ?: OFFER_HELP
    }
}

enum class CommunityItemType(val raw: String) {
    EVENT("EVENT"),
    ANNOUNCEMENT("ANNOUNCEMENT"),
    DONATION("DONATION"),
    EXCHANGE("EXCHANGE"),
    LOST_FOUND("LOST_FOUND"),
    RECOMMENDATION("RECOMMENDATION"),
    DISCUSSION("DISCUSSION"),
    VOLUNTEERING("VOLUNTEERING");

    companion object {
        fun fromRaw(raw: String): CommunityItemType =
            entries.firstOrNull { it.raw == raw } ?: ANNOUNCEMENT
    }
}

data class TownLocation(
    val name: String,
    val postalCode: String,
    val approxLat: Double,
    val approxLng: Double,
    val distanceFromMionsKm: Int
)

object MionsGeography {
    val towns = listOf(
        TownLocation("Mions", "69780", 45.6644, 4.9539, 0),
        TownLocation("Toussieu", "69780", 45.6542, 4.9858, 3),
        TownLocation("Saint-Priest", "69800", 45.6967, 4.9439, 4),
        TownLocation("Corbas", "69960", 45.6681, 4.9022, 4),
        TownLocation("Chaponnay", "69970", 45.6272, 4.9403, 5),
        TownLocation("Heyrieux", "38540", 45.6289, 5.0631, 9)
    )

    val neighborhoodsByTown = mapOf(
        "Mions" to listOf("Centre-Ville", "Les Tilleuls", "La Madone", "Parc de Mions", "Les Bruyères", "Le Rambion"),
        "Toussieu" to listOf("Bourg", "Les Roches"),
        "Saint-Priest" to listOf("Village", "Bel-Air", "Manissieux"),
        "Corbas" to listOf("Centre", "Les Balmes"),
        "Chaponnay" to listOf("Centre-Bourg", "La Valette"),
        "Heyrieux" to listOf("Centre", "Les Charmilles")
    )

    fun distanceKmBetween(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLng / 2) * kotlin.math.sin(dLng / 2)
        val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
        return 6371.0 * c
    }
}

@Keep
@IgnoreExtraProperties
data class PrivateUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val city: String = "Mions",
    val neighborhood: String = "Centre-Ville",
    val language: String = "FR",
    val locationSharing: Boolean = true,
    val gdprConsent: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val city: String = "Mions",
    val neighborhood: String = "Centre-Ville",
    val bio: String = "",
    val servicesOffered: String = "",
    val photoUrl: String = "",
    val verified: Boolean = false,
    val completedServices: Long = 0L,
    val ratingSum: Long = 0L,
    val ratingCount: Long = 0L,
    val followerCount: Long = 0L,
    val visibility: String = "COMMUNITY",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val averageRating: Double
        get() = if (ratingCount > 0L) ratingSum.toDouble() / ratingCount.toDouble() else 0.0
}

@Keep
@IgnoreExtraProperties
data class FeedPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorNeighborhood: String = "Centre-Ville",
    val authorVerified: Boolean = false,
    val city: String = "Mions",
    val neighborhood: String = "Centre-Ville",
    val category: String = "entraide",
    val content: String = "",
    val mediaType: String = "NONE",
    val mediaRef: String = "",
    val approxLat: Double = 45.6644,
    val approxLng: Double = 4.9539,
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    val shareCount: Long = 0L,
    val visibility: String = "COMMUNITY",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorNeighborhood: String = "Centre-Ville",
    val parentCommentId: String = "",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceListing(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorNeighborhood: String = "Centre-Ville",
    val authorVerified: Boolean = false,
    val listingType: String = "OFFER_HELP",
    val title: String = "",
    val description: String = "",
    val category: String = "services",
    val city: String = "Mions",
    val neighborhood: String = "Centre-Ville",
    val availability: String = "",
    val priceLabel: String = "Gratuit",
    val priceEur: Double = 0.0,
    val free: Boolean = true,
    val exchangeAllowed: Boolean = true,
    val mediaRef: String = "",
    val approxLat: Double = 45.6644,
    val approxLng: Double = 4.9539,
    val status: String = "ACTIVE",
    val completedWithUserId: String = "",
    val visibility: String = "COMMUNITY",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val unreadBy: List<String> = emptyList(),
    val serviceId: String = "",
    val serviceTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    val mediaRef: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NeighborReview(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val targetUserId: String = "",
    val interactionId: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val visibility: String = "COMMUNITY",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val itemType: String = "EVENT",
    val title: String = "",
    val description: String = "",
    val city: String = "Mions",
    val neighborhood: String = "Centre-Ville",
    val dateLabel: String = "",
    val mediaRef: String = "",
    val visibility: String = "COMMUNITY",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val type: String = "LOCAL_POST",
    val title: String = "",
    val body: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val refId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "POST",
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryConfig(
    @DocumentId val id: String = "",
    val slug: String = "",
    val labelFr: String = "",
    val labelAr: String = "",
    val labelEn: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    val visibility: String = "COMMUNITY",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
