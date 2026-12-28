package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserProfileEntity::class,
        PropertyEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        AppointmentEntity::class,
        ReviewEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CleDirectDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun propertyDao(): PropertyDao
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun appointmentDao(): AppointmentDao
    abstract fun reviewDao(): ReviewDao

    companion object {
        @Volatile
        private var INSTANCE: CleDirectDatabase? = null

        fun getInstance(context: Context): CleDirectDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CleDirectDatabase::class.java,
                    "cledirect_local.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

object SeedData {
    const val ACTIVE_CLIENT_ID = "user_client_amelie"
    const val ACTIVE_LANDLORD_ID = "user_landlord_marc"
    private const val LANDLORD_CLAIRE_ID = "user_landlord_claire"
    private const val LANDLORD_JULIEN_ID = "user_landlord_julien"

    suspend fun ensureSeeded(db: CleDirectDatabase) {
        if (db.userProfileDao().getProfileById(ACTIVE_CLIENT_ID) == null) {
            populate(db)
        }
    }

    suspend fun populate(db: CleDirectDatabase) {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val day = 86_400_000L

        val users = listOf(
            UserProfileEntity(
                id = ACTIVE_CLIENT_ID,
                fullName = "Amélie Laurent",
                role = UserRole.CLIENT.name,
                email = "amelie.laurent@exemple.fr",
                phone = "06 42 18 75 90",
                city = "Paris",
                bio = "Architecte d’intérieur à la recherche d’un logement lumineux proche des transports. Dossier locatif complet et garant prêt.",
                avatarInitials = "AL",
                verificationStatus = VerificationStatus.UNVERIFIED.name,
                completedDealsCount = 3,
                createdAt = now - 90 * day
            ),
            UserProfileEntity(
                id = ACTIVE_LANDLORD_ID,
                fullName = "Marc Delacroix",
                role = UserRole.LANDLORD.name,
                email = "marc.delacroix@exemple.fr",
                phone = "06 11 54 89 23",
                city = "Paris",
                bio = "Propriétaire particulier depuis 9 ans. Je privilégie des échanges transparents, réactifs et des logements parfaitement entretenus.",
                avatarInitials = "MD",
                verificationStatus = VerificationStatus.VERIFIED.name,
                idDocType = "Carte nationale d’identité",
                idDocNumber = "FR-••••-4821",
                verifiedAt = now - 60 * day,
                completedDealsCount = 12,
                createdAt = now - 240 * day
            ),
            UserProfileEntity(
                id = LANDLORD_CLAIRE_ID,
                fullName = "Claire Moreau",
                role = UserRole.LANDLORD.name,
                email = "claire.moreau@exemple.fr",
                phone = "06 78 33 12 45",
                city = "Lyon",
                bio = "Propriétaire de biens familiaux rénovés avec goût en région lyonnaise et bordelaise.",
                avatarInitials = "CM",
                verificationStatus = VerificationStatus.VERIFIED.name,
                idDocType = "Passeport",
                idDocNumber = "22FR••••91",
                verifiedAt = now - 45 * day,
                completedDealsCount = 8,
                createdAt = now - 180 * day
            ),
            UserProfileEntity(
                id = LANDLORD_JULIEN_ID,
                fullName = "Julien Lefèvre",
                role = UserRole.LANDLORD.name,
                email = "julien.lefevre@exemple.fr",
                phone = "06 90 44 61 08",
                city = "Nice",
                bio = "Investisseur indépendant attaché à la qualité d’accueil et au suivi direct sans frais d’agence.",
                avatarInitials = "JL",
                verificationStatus = VerificationStatus.VERIFIED.name,
                idDocType = "Carte nationale d’identité",
                idDocNumber = "FR-••••-3190",
                verifiedAt = now - 30 * day,
                completedDealsCount = 6,
                createdAt = now - 120 * day
            )
        )

        val properties = listOf(
            PropertyEntity(
                id = "prop_paris_1",
                landlordId = ACTIVE_LANDLORD_ID,
                landlordName = "Marc Delacroix",
                landlordVerified = true,
                title = "Appartement Haussmannien lumineux",
                propertyType = "Appartement",
                city = "Paris",
                district = "Le Marais, 3e",
                address = "18 Rue de Bretagne, 75003 Paris",
                monthlyRent = 1950,
                charges = 120,
                surfaceSqm = 62,
                rooms = 3,
                bedrooms = 2,
                floor = "4e avec ascenseur",
                description = "Magnifique 3 pièces traversant offrant parquet point de Hongrie, moulures d’époque et balcons filants en fer forgé. Cuisine équipée sur mesure, double vitrage récent et fibre optique installée.",
                amenitiesCsv = "Balcon,Parquet chêne,Ascenseur,Fibre optique,Cheminée,Cuisine équipée",
                imageRef = "img_apt_paris",
                isFavorite = true,
                isAvailable = true,
                createdAt = now - 5 * day
            ),
            PropertyEntity(
                id = "prop_lyon_1",
                landlordId = LANDLORD_CLAIRE_ID,
                landlordName = "Claire Moreau",
                landlordVerified = true,
                title = "Villa contemporaine avec bassin",
                propertyType = "Villa",
                city = "Lyon",
                district = "Monts d’Or",
                address = "42 Chemin des Pierres Dorées, 69450",
                monthlyRent = 2480,
                charges = 95,
                surfaceSqm = 128,
                rooms = 5,
                bedrooms = 3,
                floor = "Plain-pied + étage",
                description = "Villa en pierre claire baignée de lumière avec grande terrasse paysagée, bassin chauffé et oliviers centenaires. Vue dégagée au calme absolu, à 20 minutes du centre de Lyon.",
                amenitiesCsv = "Terrasse,Piscine,Jardin,Garage,Climatisation,Fibre optique",
                imageRef = "img_villa_lyon",
                isFavorite = false,
                isAvailable = true,
                createdAt = now - 4 * day
            ),
            PropertyEntity(
                id = "prop_bordeaux_1",
                landlordId = ACTIVE_LANDLORD_ID,
                landlordName = "Marc Delacroix",
                landlordVerified = true,
                title = "Studio en pierre avec mezzanine",
                propertyType = "Studio",
                city = "Bordeaux",
                district = "Saint-Pierre",
                address = "9 Rue des Argentiers, 33000 Bordeaux",
                monthlyRent = 890,
                charges = 60,
                surfaceSqm = 34,
                rooms = 1,
                bedrooms = 1,
                floor = "2e étage",
                description = "Studio de charme au cœur historique de Bordeaux. Mur en pierre blonde apparente, belle hauteur sous plafond, couchage en mezzanine et kitchenette en chêne massif entièrement équipée.",
                amenitiesCsv = "Meublé,Pierre apparente,Cuisine équipée,Local vélo,Fibre optique",
                imageRef = "img_studio_bordeaux",
                isFavorite = false,
                isAvailable = true,
                createdAt = now - 3 * day
            ),
            PropertyEntity(
                id = "prop_nice_1",
                landlordId = LANDLORD_JULIEN_ID,
                landlordName = "Julien Lefèvre",
                landlordVerified = true,
                title = "Duplex terrasse vue mer",
                propertyType = "Duplex",
                city = "Nice",
                district = "Vieux-Nice",
                address = "14 Rue du Château, 06300 Nice",
                monthlyRent = 1720,
                charges = 85,
                surfaceSqm = 74,
                rooms = 3,
                bedrooms = 2,
                floor = "Dernier étage",
                description = "Duplex plein sud couronné d’une terrasse en terre cuite offrant une vue dégagée sur les toits pastel et la Méditerranée. Pergola ombragée, climatisation réversible et calme exceptionnel.",
                amenitiesCsv = "Vue mer,Terrasse,Climatisation,Meublé,Fibre optique,Calme",
                imageRef = "img_duplex_nice",
                isFavorite = true,
                isAvailable = true,
                createdAt = now - 2 * day
            )
        )

        val conv1Id = "conv_paris_amelie"
        val conv2Id = "conv_nice_amelie"

        val appt1Id = "appt_paris_upcoming"
        val appt2Id = "appt_bordeaux_done"

        val conversations = listOf(
            ConversationEntity(
                id = conv1Id,
                propertyId = "prop_paris_1",
                propertyTitle = "Appartement Haussmannien lumineux",
                propertyImage = "img_apt_paris",
                propertyRent = 1950,
                landlordId = ACTIVE_LANDLORD_ID,
                landlordName = "Marc Delacroix",
                landlordVerified = true,
                clientId = ACTIVE_CLIENT_ID,
                clientName = "Amélie Laurent",
                clientVerified = false,
                lastMessage = "Demande de visite : Sam. à 11:00 (Sur place)",
                lastMessageTime = now - 2 * hour,
                unreadCountForClient = 0,
                unreadCountForLandlord = 1
            ),
            ConversationEntity(
                id = conv2Id,
                propertyId = "prop_nice_1",
                propertyTitle = "Duplex terrasse vue mer",
                propertyImage = "img_duplex_nice",
                propertyRent = 1720,
                landlordId = LANDLORD_JULIEN_ID,
                landlordName = "Julien Lefèvre",
                landlordVerified = true,
                clientId = ACTIVE_CLIENT_ID,
                clientName = "Amélie Laurent",
                clientVerified = false,
                lastMessage = "Merci pour votre visite ! N’hésitez pas à partager votre avis.",
                lastMessageTime = now - 1 * day,
                unreadCountForClient = 1,
                unreadCountForLandlord = 0
            )
        )

        val appointments = listOf(
            AppointmentEntity(
                id = appt1Id,
                conversationId = conv1Id,
                propertyId = "prop_paris_1",
                propertyTitle = "Appartement Haussmannien lumineux",
                propertyDistrict = "Le Marais, Paris 3e",
                landlordId = ACTIVE_LANDLORD_ID,
                landlordName = "Marc Delacroix",
                clientId = ACTIVE_CLIENT_ID,
                clientName = "Amélie Laurent",
                dateMillis = now + 2 * day,
                timeSlot = "11:00",
                visitMode = "Sur place",
                note = "Je souhaiterais vérifier l’exposition du séjour et la cave.",
                status = AppointmentStatus.PENDING.name,
                clientReviewed = false,
                landlordReviewed = false,
                createdAt = now - 2 * hour
            ),
            AppointmentEntity(
                id = appt2Id,
                conversationId = conv2Id,
                propertyId = "prop_nice_1",
                propertyTitle = "Duplex terrasse vue mer",
                propertyDistrict = "Vieux-Nice",
                landlordId = LANDLORD_JULIEN_ID,
                landlordName = "Julien Lefèvre",
                clientId = ACTIVE_CLIENT_ID,
                clientName = "Amélie Laurent",
                dateMillis = now - 3 * day,
                timeSlot = "16:30",
                visitMode = "Visio",
                note = "Visite complète de la terrasse et du séjour.",
                status = AppointmentStatus.COMPLETED.name,
                clientReviewed = false,
                landlordReviewed = true,
                createdAt = now - 5 * day
            )
        )

        val messages = listOf(
            MessageEntity(
                id = "msg_1",
                conversationId = conv1Id,
                senderId = ACTIVE_CLIENT_ID,
                senderRole = UserRole.CLIENT.name,
                messageType = MessageType.TEXT.name,
                body = "Bonjour Marc, votre appartement rue de Bretagne est-il toujours disponible à compter du mois prochain ?",
                timestamp = now - 6 * hour
            ),
            MessageEntity(
                id = "msg_2",
                conversationId = conv1Id,
                senderId = ACTIVE_LANDLORD_ID,
                senderRole = UserRole.LANDLORD.name,
                messageType = MessageType.TEXT.name,
                body = "Bonjour Amélie ! Oui tout à fait, il est libre dès le 1er. Vous pouvez m’envoyer vos questions ou proposer un créneau de visite directement ici.",
                timestamp = now - 5 * hour
            ),
            MessageEntity(
                id = "msg_3",
                conversationId = conv1Id,
                senderId = ACTIVE_CLIENT_ID,
                senderRole = UserRole.CLIENT.name,
                messageType = MessageType.APPOINTMENT.name,
                body = "Je vous propose une visite pour découvrir le logement.",
                appointmentId = appt1Id,
                timestamp = now - 2 * hour
            ),
            MessageEntity(
                id = "msg_4",
                conversationId = conv2Id,
                senderId = LANDLORD_JULIEN_ID,
                senderRole = UserRole.LANDLORD.name,
                messageType = MessageType.TEXT.name,
                body = "Bonjour Amélie, voici le lien pour notre visite en visio du duplex.",
                timestamp = now - 3 * day
            ),
            MessageEntity(
                id = "msg_5",
                conversationId = conv2Id,
                senderId = LANDLORD_JULIEN_ID,
                senderRole = UserRole.LANDLORD.name,
                messageType = MessageType.APPOINTMENT.name,
                body = "Rendez-vous clôturé avec succès.",
                appointmentId = appt2Id,
                timestamp = now - 26 * hour
            ),
            MessageEntity(
                id = "msg_6",
                conversationId = conv2Id,
                senderId = LANDLORD_JULIEN_ID,
                senderRole = UserRole.LANDLORD.name,
                messageType = MessageType.TEXT.name,
                body = "Merci pour votre visite ! N’hésitez pas à partager votre avis sur notre échange.",
                timestamp = now - 24 * hour
            )
        )

        val reviews = listOf(
            ReviewEntity(
                id = "rev_1",
                appointmentId = "past_deal_1",
                propertyTitle = "Appartement Haussmannien lumineux",
                reviewerId = "user_past_1",
                reviewerName = "Sophie Bernard",
                reviewerRole = UserRole.CLIENT.name,
                targetUserId = ACTIVE_LANDLORD_ID,
                rating = 5,
                tagsCsv = "Réactif,Bien conforme,Professionnel",
                comment = "Échange direct très fluide avec Marc. L’appartement correspondait exactement aux photos et la signature s’est faite en toute confiance.",
                transactionType = "Location",
                createdAt = now - 25 * day
            ),
            ReviewEntity(
                id = "rev_2",
                appointmentId = "past_deal_2",
                propertyTitle = "Studio en pierre avec mezzanine",
                reviewerId = "user_past_2",
                reviewerName = "Lucas Martin",
                reviewerRole = UserRole.CLIENT.name,
                targetUserId = ACTIVE_LANDLORD_ID,
                rating = 5,
                tagsCsv = "Ponctuel,Transparent",
                comment = "Propriétaire très disponible et à l’écoute, état des lieux clair et rapide. Je recommande vivement.",
                transactionType = "Location",
                createdAt = now - 48 * day
            ),
            ReviewEntity(
                id = "rev_3",
                appointmentId = appt2Id,
                propertyTitle = "Duplex terrasse vue mer",
                reviewerId = LANDLORD_JULIEN_ID,
                reviewerName = "Julien Lefèvre",
                reviewerRole = UserRole.LANDLORD.name,
                targetUserId = ACTIVE_CLIENT_ID,
                rating = 5,
                tagsCsv = "Ponctuel,Sérieuse,Dossier complet",
                comment = "Locataire exemplaire, très ponctuelle lors de la visite en visio et échanges courtois.",
                transactionType = "Visite",
                createdAt = now - 20 * hour
            ),
            ReviewEntity(
                id = "rev_4",
                appointmentId = "past_deal_3",
                propertyTitle = "Villa contemporaine avec bassin",
                reviewerId = "user_past_3",
                reviewerName = "Nadia Benali",
                reviewerRole = UserRole.CLIENT.name,
                targetUserId = LANDLORD_CLAIRE_ID,
                rating = 5,
                tagsCsv = "Bien conforme,Accueillante",
                comment = "Une maison exceptionnelle et une propriétaire d’une grande gentillesse.",
                transactionType = "Location",
                createdAt = now - 15 * day
            )
        )

        db.userProfileDao().insertAll(users)
        db.propertyDao().insertAll(properties)
        db.conversationDao().insertAll(conversations)
        db.appointmentDao().insertAll(appointments)
        db.messageDao().insertAll(messages)
        db.reviewDao().insertAll(reviews)
    }
}
