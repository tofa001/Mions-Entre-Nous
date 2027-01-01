package com.example.core.data

import com.example.core.model.CommunityItem
import com.example.core.model.FeedPost
import com.example.core.model.NeighborReview
import com.example.core.model.PublicProfile
import com.example.core.model.ServiceListing
import com.google.firebase.Timestamp

/**
 * Starter neighborhood content based on Mions, France (69780) and neighboring towns.
 * Merged seamlessly with live real-time Firestore records without bypassing security rules.
 */
object MionsDemoCatalog {
    private val nowSeconds = System.currentTimeMillis() / 1000L

    private fun tsHoursAgo(hours: Long): Timestamp = Timestamp(nowSeconds - hours * 3600L, 0)

    val neighbors: List<PublicProfile> = listOf(
        PublicProfile(
            id = "demo_marie",
            userId = "demo_marie",
            displayName = "Marie Dupont",
            city = "Mions",
            neighborhood = "Centre-Ville",
            bio = "Retraitée passionnée de potager et bénévole au marché du samedi à Mions.",
            servicesOffered = "Arrosage, conseils jardinage, garde de plantes",
            verified = true,
            completedServices = 18,
            ratingSum = 89,
            ratingCount = 18,
            followerCount = 42
        ),
        PublicProfile(
            id = "demo_karim",
            userId = "demo_karim",
            displayName = "Karim Benali",
            city = "Mions",
            neighborhood = "Les Tilleuls",
            bio = "Bricoleur amateur et toujours ravi d'aider un voisin pour un montage de meuble ou un dépannage vélo.",
            servicesOffered = "Bricolage, montage meubles, réparation vélo",
            verified = true,
            completedServices = 14,
            ratingSum = 68,
            ratingCount = 14,
            followerCount = 31
        ),
        PublicProfile(
            id = "demo_sophie",
            userId = "demo_sophie",
            displayName = "Sophie Laurent",
            city = "Mions",
            neighborhood = "Parc de Mions",
            bio = "Maman de deux enfants, je propose du covoiturage local et du soutien scolaire primaire.",
            servicesOffered = "Soutien scolaire, covoiturage Saint-Priest",
            verified = true,
            completedServices = 9,
            ratingSum = 44,
            ratingCount = 9,
            followerCount = 26
        ),
        PublicProfile(
            id = "demo_jeanpierre",
            userId = "demo_jeanpierre",
            displayName = "Jean-Pierre Moreau",
            city = "Toussieu",
            neighborhood = "Bourg",
            bio = "Ancien mécanicien, je conseille volontiers les voisins pour l'entretien courant et le contrôle des pneus.",
            servicesOffered = "Conseil auto, démarrage batterie, prêt d'outils",
            verified = true,
            completedServices = 22,
            ratingSum = 107,
            ratingCount = 22,
            followerCount = 39
        )
    )

    val posts: List<FeedPost> = listOf(
        FeedPost(
            id = "demo_post_garden",
            authorId = "demo_marie",
            authorName = "Marie Dupont",
            authorNeighborhood = "Centre-Ville",
            authorVerified = true,
            city = "Mions",
            neighborhood = "Centre-Ville",
            category = "jardinage",
            content = "Bonjour les voisins ! Les bacs partagés du Parc de Mions sont prêts pour les plantations de tomates et de lavande. J'apporte des plants gratuits ce samedi à 10h pour ceux qui souhaitent partager un moment convivial.",
            mediaType = "IMAGE",
            mediaRef = "drawable:img_community_garden",
            approxLat = 45.6652,
            approxLng = 4.9560,
            likeCount = 24,
            commentCount = 3,
            shareCount = 5,
            createdAt = tsHoursAgo(2),
            updatedAt = tsHoursAgo(2)
        ),
        FeedPost(
            id = "demo_post_market",
            authorId = "demo_sophie",
            authorName = "Sophie Laurent",
            authorNeighborhood = "Parc de Mions",
            authorVerified = true,
            city = "Mions",
            neighborhood = "Centre-Ville",
            category = "evenements",
            content = "Superbe ambiance ce matin sur la place du marché ! Les producteurs de Toussieu et Chaponnay ont déjà les premiers abricots. Pensez à apporter vos paniers réutilisables.",
            mediaType = "IMAGE",
            mediaRef = "drawable:img_local_market",
            approxLat = 45.6641,
            approxLng = 4.9532,
            likeCount = 31,
            commentCount = 2,
            shareCount = 7,
            createdAt = tsHoursAgo(5),
            updatedAt = tsHoursAgo(5)
        ),
        FeedPost(
            id = "demo_post_moving",
            authorId = "demo_karim",
            authorName = "Karim Benali",
            authorNeighborhood = "Les Tilleuls",
            authorVerified = true,
            city = "Mions",
            neighborhood = "Les Tilleuls",
            category = "entraide",
            content = "Un grand merci à Sophie et Henri pour le coup de main lors de l'emménagement d'une nouvelle famille rue des Tilleuls ! Ça fait plaisir de voir l'entraide vivante à Mions.",
            mediaType = "IMAGE",
            mediaRef = "drawable:img_help_moving",
            approxLat = 45.6621,
            approxLng = 4.9498,
            likeCount = 42,
            commentCount = 4,
            shareCount = 9,
            createdAt = tsHoursAgo(11),
            updatedAt = tsHoursAgo(11)
        ),
        FeedPost(
            id = "demo_post_keys",
            authorId = "demo_jeanpierre",
            authorName = "Jean-Pierre Moreau",
            authorNeighborhood = "Bourg",
            authorVerified = true,
            city = "Toussieu",
            neighborhood = "Bourg",
            category = "objets",
            content = "Trousseau de 3 clés avec porte-clé vert retrouvé près de l'arrêt de bus Mions Mairie vers 16h. Déposé en lieu sûr — envoyez-moi un message privé en décrivant le porte-clé.",
            mediaType = "VIDEO",
            mediaRef = "",
            approxLat = 45.6649,
            approxLng = 4.9522,
            likeCount = 15,
            commentCount = 1,
            shareCount = 12,
            createdAt = tsHoursAgo(18),
            updatedAt = tsHoursAgo(18)
        )
    )

    val services: List<ServiceListing> = listOf(
        ServiceListing(
            id = "demo_srv_1",
            authorId = "demo_karim",
            authorName = "Karim Benali",
            authorNeighborhood = "Les Tilleuls",
            authorVerified = true,
            listingType = "OFFER_HELP",
            title = "Montage de meubles & petits travaux",
            description = "Disponible avec perceuse et caisse à outils pour aider les seniors ou nouveaux arrivants à monter des meubles ou fixer des étagères.",
            category = "maison",
            city = "Mions",
            neighborhood = "Les Tilleuls",
            availability = "Mercredi après-midi & samedi matin",
            priceLabel = "Gratuit / Café offert",
            priceEur = 0.0,
            free = true,
            exchangeAllowed = true,
            mediaRef = "drawable:img_help_moving",
            approxLat = 45.6625,
            approxLng = 4.9495,
            createdAt = tsHoursAgo(3),
            updatedAt = tsHoursAgo(3)
        ),
        ServiceListing(
            id = "demo_srv_2",
            authorId = "demo_marie",
            authorName = "Marie Dupont",
            authorNeighborhood = "Centre-Ville",
            authorVerified = true,
            listingType = "OFFER_HELP",
            title = "Arrosage et entretien potager",
            description = "Je peux arroser vos plantes et vérifier votre jardin pendant vos déplacements à Mions et Toussieu.",
            category = "jardinage",
            city = "Mions",
            neighborhood = "Centre-Ville",
            availability = "Tous les matins avant 10h",
            priceLabel = "Échange ou 10€",
            priceEur = 10.0,
            free = false,
            exchangeAllowed = true,
            mediaRef = "drawable:img_community_garden",
            approxLat = 45.6660,
            approxLng = 4.9562,
            createdAt = tsHoursAgo(6),
            updatedAt = tsHoursAgo(6)
        ),
        ServiceListing(
            id = "demo_srv_3",
            authorId = "demo_sophie",
            authorName = "Sophie Laurent",
            authorNeighborhood = "Parc de Mions",
            authorVerified = true,
            listingType = "NEED_HELP",
            title = "Besoin d'un diable pour samedi",
            description = "Nous déplaçons deux cartons lourds vers la rue du 11 Novembre. Si un voisin peut prêter un diable ou aider 20 minutes, merci d'avance !",
            category = "entraide",
            city = "Mions",
            neighborhood = "Parc de Mions",
            availability = "Samedi entre 14h et 17h",
            priceLabel = "Gratuit / Échange",
            priceEur = 0.0,
            free = true,
            exchangeAllowed = true,
            mediaRef = "drawable:img_help_moving",
            approxLat = 45.6682,
            approxLng = 4.9548,
            createdAt = tsHoursAgo(9),
            updatedAt = tsHoursAgo(9)
        ),
        ServiceListing(
            id = "demo_srv_4",
            authorId = "demo_jeanpierre",
            authorName = "Jean-Pierre Moreau",
            authorNeighborhood = "Bourg",
            authorVerified = true,
            listingType = "OFFER_HELP",
            title = "Aide batterie & diagnostic auto simple",
            description = "Câbles de démarrage, compresseur pneus et lecture des voyants de base pour éviter une panne avant d'aller au garage.",
            category = "automobile",
            city = "Corbas",
            neighborhood = "Centre",
            availability = "En semaine après 17h30",
            priceLabel = "Gratuit entre voisins",
            priceEur = 0.0,
            free = true,
            exchangeAllowed = true,
            mediaRef = "",
            approxLat = 45.6681,
            approxLng = 4.9022,
            createdAt = tsHoursAgo(14),
            updatedAt = tsHoursAgo(14)
        ),
        ServiceListing(
            id = "demo_srv_5",
            authorId = "demo_sophie",
            authorName = "Sophie Laurent",
            authorNeighborhood = "Parc de Mions",
            authorVerified = true,
            listingType = "NEED_HELP",
            title = "Accompagnement courses senior mardi",
            description = "Ma voisine de 81 ans cherche quelqu'un pour l'accompagner au marché de Mions ou au supermarché mardi matin.",
            category = "entraide",
            city = "Saint-Priest",
            neighborhood = "Village",
            availability = "Mardi 9h30 - 11h00",
            priceLabel = "Gratuit / Solidarité",
            priceEur = 0.0,
            free = true,
            exchangeAllowed = false,
            mediaRef = "drawable:img_local_market",
            approxLat = 45.6967,
            approxLng = 4.9439,
            createdAt = tsHoursAgo(20),
            updatedAt = tsHoursAgo(20)
        )
    )

    val communityItems: List<CommunityItem> = listOf(
        CommunityItem(
            id = "demo_comm_1",
            authorId = "demo_marie",
            authorName = "Marie Dupont",
            itemType = "EVENT",
            title = "Atelier Boutures & Graines au Parc",
            description = "Apportez vos boutures, graines de courgettes ou pots vides pour un échange gratuit entre habitants de Mions.",
            city = "Mions",
            neighborhood = "Parc de Mions",
            dateLabel = "Samedi 10h00 - 12h30",
            mediaRef = "drawable:img_community_garden",
            createdAt = tsHoursAgo(4),
            updatedAt = tsHoursAgo(4)
        ),
        CommunityItem(
            id = "demo_comm_2",
            authorId = "demo_sophie",
            authorName = "Sophie Laurent",
            itemType = "ANNOUNCEMENT",
            title = "Marché hebdomadaire — Place de la République",
            description = "Les maraîchers locaux seront présents avec des produits de saison. Zone piétonne aménagée dès 7h.",
            city = "Mions",
            neighborhood = "Centre-Ville",
            dateLabel = "Tous les samedis matins",
            mediaRef = "drawable:img_local_market",
            createdAt = tsHoursAgo(7),
            updatedAt = tsHoursAgo(7)
        ),
        CommunityItem(
            id = "demo_comm_3",
            authorId = "demo_karim",
            authorName = "Karim Benali",
            itemType = "DONATION",
            title = "Don de 2 cartons de livres jeunesse",
            description = "Albums et romans 6-10 ans en très bon état à récupérer près des Tilleuls.",
            city = "Mions",
            neighborhood = "Les Tilleuls",
            dateLabel = "Disponible cette semaine",
            mediaRef = "",
            createdAt = tsHoursAgo(12),
            updatedAt = tsHoursAgo(12)
        ),
        CommunityItem(
            id = "demo_comm_4",
            authorId = "demo_jeanpierre",
            authorName = "Jean-Pierre Moreau",
            itemType = "VOLUNTEERING",
            title = "Nettoyage citoyen du chemin de la Madone",
            description = "Rejoignez l'équipe de bénévoles avec gants et sacs fournis. Goûter convivial à la fin !",
            city = "Mions",
            neighborhood = "La Madone",
            dateLabel = "Dimanche 9h00",
            mediaRef = "drawable:img_mions_hero",
            createdAt = tsHoursAgo(16),
            updatedAt = tsHoursAgo(16)
        ),
        CommunityItem(
            id = "demo_comm_5",
            authorId = "demo_marie",
            authorName = "Marie Dupont",
            itemType = "RECOMMENDATION",
            title = "Réparation vélo solidaire à Corbas",
            description = "Super atelier associatif ouvert le mercredi soir pour réviser les freins et dérailleurs à prix libre.",
            city = "Corbas",
            neighborhood = "Centre",
            dateLabel = "Mercredi 18h - 20h",
            mediaRef = "",
            createdAt = tsHoursAgo(24),
            updatedAt = tsHoursAgo(24)
        ),
        CommunityItem(
            id = "demo_comm_6",
            authorId = "demo_jeanpierre",
            authorName = "Jean-Pierre Moreau",
            itemType = "LOST_FOUND",
            title = "Trousseau de 3 clés retrouvé",
            description = "Retrouvé devant l'arrêt Mions Mairie. Contactez-moi avec la couleur du porte-clé pour restitution.",
            city = "Mions",
            neighborhood = "Centre-Ville",
            dateLabel = "Hier à 16h",
            mediaRef = "",
            createdAt = tsHoursAgo(19),
            updatedAt = tsHoursAgo(19)
        )
    )

    val reviews: List<NeighborReview> = listOf(
        NeighborReview(
            id = "demo_rev_1",
            authorId = "demo_sophie",
            authorName = "Sophie Laurent",
            targetUserId = "demo_karim",
            interactionId = "demo_srv_1",
            rating = 5,
            comment = "Karim est ponctuel, très serviable et soigneux. Étagère fixée en 20 minutes avec le sourire !",
            createdAt = tsHoursAgo(48)
        ),
        NeighborReview(
            id = "demo_rev_2",
            authorId = "demo_karim",
            authorName = "Karim Benali",
            targetUserId = "demo_marie",
            interactionId = "demo_srv_2",
            rating = 5,
            comment = "Marie s'est occupée de notre potager pendant une semaine entière, tout était parfait à notre retour.",
            createdAt = tsHoursAgo(72)
        )
    )
}
