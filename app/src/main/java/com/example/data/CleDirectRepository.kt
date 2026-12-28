package com.example.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class CleDirectRepository(private val db: CleDirectDatabase) {
    private val userDao = db.userProfileDao()
    private val propertyDao = db.propertyDao()
    private val conversationDao = db.conversationDao()
    private val messageDao = db.messageDao()
    private val appointmentDao = db.appointmentDao()
    private val reviewDao = db.reviewDao()

    val allProfiles: Flow<List<UserProfileEntity>> = userDao.observeAllProfiles()
    val allProperties: Flow<List<PropertyEntity>> = propertyDao.observeAllProperties()
    val allConversations: Flow<List<ConversationEntity>> = conversationDao.observeAllConversations()
    val allAppointments: Flow<List<AppointmentEntity>> = appointmentDao.observeAllAppointments()
    val allReviews: Flow<List<ReviewEntity>> = reviewDao.observeAllReviews()

    suspend fun ensureSeeded() {
        SeedData.ensureSeeded(db)
    }

    fun observeProfile(userId: String): Flow<UserProfileEntity?> = userDao.observeProfile(userId)
    fun observeProperty(propertyId: String): Flow<PropertyEntity?> = propertyDao.observeProperty(propertyId)
    fun observeConversation(conversationId: String): Flow<ConversationEntity?> =
        conversationDao.observeConversation(conversationId)
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
        messageDao.observeMessages(conversationId)
    fun observeReviewsForUser(userId: String): Flow<List<ReviewEntity>> =
        reviewDao.observeReviewsForUser(userId)

    suspend fun toggleFavorite(property: PropertyEntity) {
        propertyDao.setFavorite(property.id, !property.isFavorite)
    }

    suspend fun createListing(
        landlord: UserProfileEntity,
        title: String,
        propertyType: String,
        city: String,
        district: String,
        address: String,
        monthlyRent: Int,
        charges: Int,
        surfaceSqm: Int,
        rooms: Int,
        bedrooms: Int,
        floor: String,
        description: String,
        amenities: String,
        imageRef: String
    ): String {
        val id = "prop_${UUID.randomUUID().toString().take(8)}"
        propertyDao.upsertProperty(
            PropertyEntity(
                id = id,
                landlordId = landlord.id,
                landlordName = landlord.fullName,
                landlordVerified = landlord.verificationStatus == VerificationStatus.VERIFIED.name,
                title = title.trim(),
                propertyType = propertyType,
                city = city.trim(),
                district = district.trim(),
                address = address.trim().ifBlank { "$district, $city" },
                monthlyRent = monthlyRent,
                charges = charges,
                surfaceSqm = surfaceSqm,
                rooms = rooms,
                bedrooms = bedrooms,
                floor = floor.trim().ifBlank { "1er étage" },
                description = description.trim(),
                amenitiesCsv = amenities.ifBlank { "Fibre optique,Lumineux" },
                imageRef = imageRef.ifBlank { "img_apt_paris" },
                isFavorite = false,
                isAvailable = true
            )
        )
        return id
    }

    suspend fun getOrCreateConversation(
        property: PropertyEntity,
        client: UserProfileEntity
    ): String {
        val existing = conversationDao.findConversation(property.id, client.id)
        if (existing != null) return existing.id

        val id = "conv_${UUID.randomUUID().toString().take(8)}"
        val now = System.currentTimeMillis()
        conversationDao.upsertConversation(
            ConversationEntity(
                id = id,
                propertyId = property.id,
                propertyTitle = property.title,
                propertyImage = property.imageRef,
                propertyRent = property.monthlyRent,
                landlordId = property.landlordId,
                landlordName = property.landlordName,
                landlordVerified = property.landlordVerified,
                clientId = client.id,
                clientName = client.fullName,
                clientVerified = client.verificationStatus == VerificationStatus.VERIFIED.name,
                lastMessage = "Conversation ouverte pour ce bien",
                lastMessageTime = now,
                unreadCountForClient = 0,
                unreadCountForLandlord = 0
            )
        )
        messageDao.insertMessage(
            MessageEntity(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                conversationId = id,
                senderId = property.landlordId,
                senderRole = UserRole.LANDLORD.name,
                messageType = MessageType.TEXT.name,
                body = "Bonjour ${client.fullName.substringBefore(" ")}, merci pour votre intérêt pour « ${property.title} ». Je suis disponible pour répondre à vos questions ou organiser une visite.",
                timestamp = now
            )
        )
        return id
    }

    suspend fun markConversationRead(conversationId: String, role: UserRole) {
        if (role == UserRole.CLIENT) {
            conversationDao.clearClientUnread(conversationId)
        } else {
            conversationDao.clearLandlordUnread(conversationId)
        }
    }

    suspend fun sendTextMessage(
        conversationId: String,
        sender: UserProfileEntity,
        text: String
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val now = System.currentTimeMillis()
        messageDao.insertMessage(
            MessageEntity(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                conversationId = conversationId,
                senderId = sender.id,
                senderRole = sender.role,
                messageType = MessageType.TEXT.name,
                body = trimmed,
                timestamp = now
            )
        )
        val isClient = sender.role == UserRole.CLIENT.name
        conversationDao.updateLastMessage(
            conversationId = conversationId,
            lastMessage = trimmed,
            timestamp = now,
            incClient = if (isClient) 0 else 1,
            incLandlord = if (isClient) 1 else 0
        )
    }

    suspend fun sendPhotoMessage(
        conversationId: String,
        sender: UserProfileEntity,
        localPhotoPath: String,
        caption: String = ""
    ) {
        val now = System.currentTimeMillis()
        val displayBody = caption.trim().ifBlank { "Photo partagée" }
        messageDao.insertMessage(
            MessageEntity(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                conversationId = conversationId,
                senderId = sender.id,
                senderRole = sender.role,
                messageType = MessageType.PHOTO.name,
                body = displayBody,
                photoPath = localPhotoPath,
                timestamp = now
            )
        )
        val isClient = sender.role == UserRole.CLIENT.name
        conversationDao.updateLastMessage(
            conversationId = conversationId,
            lastMessage = "📷 $displayBody",
            timestamp = now,
            incClient = if (isClient) 0 else 1,
            incLandlord = if (isClient) 1 else 0
        )
    }

    suspend fun scheduleAppointment(
        conversation: ConversationEntity,
        sender: UserProfileEntity,
        dateMillis: Long,
        timeSlot: String,
        visitMode: String,
        note: String
    ): String {
        val now = System.currentTimeMillis()
        val apptId = "appt_${UUID.randomUUID().toString().take(8)}"
        val prop = propertyDao.getPropertyById(conversation.propertyId)
        val district = prop?.let { "${it.district}, ${it.city}" } ?: ""

        appointmentDao.upsertAppointment(
            AppointmentEntity(
                id = apptId,
                conversationId = conversation.id,
                propertyId = conversation.propertyId,
                propertyTitle = conversation.propertyTitle,
                propertyDistrict = district,
                landlordId = conversation.landlordId,
                landlordName = conversation.landlordName,
                clientId = conversation.clientId,
                clientName = conversation.clientName,
                dateMillis = dateMillis,
                timeSlot = timeSlot,
                visitMode = visitMode,
                note = note.trim(),
                status = AppointmentStatus.PENDING.name,
                createdAt = now
            )
        )
        messageDao.insertMessage(
            MessageEntity(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                conversationId = conversation.id,
                senderId = sender.id,
                senderRole = sender.role,
                messageType = MessageType.APPOINTMENT.name,
                body = note.trim().ifBlank { "Proposition de rendez-vous ($visitMode)" },
                appointmentId = apptId,
                timestamp = now
            )
        )
        val isClient = sender.role == UserRole.CLIENT.name
        conversationDao.updateLastMessage(
            conversationId = conversation.id,
            lastMessage = "Demande de visite : $timeSlot ($visitMode)",
            timestamp = now,
            incClient = if (isClient) 0 else 1,
            incLandlord = if (isClient) 1 else 0
        )
        return apptId
    }

    suspend fun updateAppointmentStatus(
        appointmentId: String,
        newStatus: AppointmentStatus,
        actor: UserProfileEntity
    ) {
        val appt = appointmentDao.getById(appointmentId) ?: return
        appointmentDao.updateStatus(appointmentId, newStatus.name)
        val now = System.currentTimeMillis()
        val statusSummary = when (newStatus) {
            AppointmentStatus.CONFIRMED -> "Rendez-vous confirmé pour ${appt.timeSlot} (${appt.visitMode})"
            AppointmentStatus.DECLINED -> "Rendez-vous décliné — proposez un autre créneau."
            AppointmentStatus.COMPLETED -> "Transaction clôturée — vous pouvez laisser un avis."
            AppointmentStatus.PENDING -> "Rendez-vous en attente de confirmation."
        }
        if (newStatus == AppointmentStatus.COMPLETED) {
            userDao.incrementCompletedDeals(appt.clientId)
            userDao.incrementCompletedDeals(appt.landlordId)
        }
        messageDao.insertMessage(
            MessageEntity(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                conversationId = appt.conversationId,
                senderId = actor.id,
                senderRole = actor.role,
                messageType = MessageType.TEXT.name,
                body = statusSummary,
                timestamp = now
            )
        )
        val isClient = actor.role == UserRole.CLIENT.name
        conversationDao.updateLastMessage(
            conversationId = appt.conversationId,
            lastMessage = statusSummary,
            timestamp = now,
            incClient = if (isClient) 0 else 1,
            incLandlord = if (isClient) 1 else 0
        )
    }

    suspend fun submitReview(
        appointment: AppointmentEntity,
        reviewer: UserProfileEntity,
        rating: Int,
        tags: List<String>,
        comment: String
    ) {
        val isClientReviewer = reviewer.role == UserRole.CLIENT.name
        val targetUserId = if (isClientReviewer) appointment.landlordId else appointment.clientId
        reviewDao.insertReview(
            ReviewEntity(
                id = "rev_${UUID.randomUUID().toString().take(8)}",
                appointmentId = appointment.id,
                propertyTitle = appointment.propertyTitle,
                reviewerId = reviewer.id,
                reviewerName = reviewer.fullName,
                reviewerRole = reviewer.role,
                targetUserId = targetUserId,
                rating = rating.coerceIn(1, 5),
                tagsCsv = tags.joinToString(","),
                comment = comment.trim(),
                transactionType = "Visite & Location"
            )
        )
        if (isClientReviewer) {
            appointmentDao.markClientReviewed(appointment.id)
        } else {
            appointmentDao.markLandlordReviewed(appointment.id)
        }
    }

    suspend fun submitIdentityVerification(
        userId: String,
        docType: String,
        docNumber: String,
        docPhotoPath: String?
    ) {
        userDao.updateVerification(
            userId = userId,
            status = VerificationStatus.PENDING.name,
            docType = docType,
            docNumber = docNumber.trim(),
            docPhotoPath = docPhotoPath,
            verifiedAt = null
        )
    }

    suspend fun approveIdentityVerification(userId: String) {
        val profile = userDao.getProfileById(userId) ?: return
        userDao.updateVerification(
            userId = userId,
            status = VerificationStatus.VERIFIED.name,
            docType = profile.idDocType.ifBlank { "Carte nationale d’identité" },
            docNumber = profile.idDocNumber.ifBlank { "FR-••••-0001" },
            docPhotoPath = profile.idDocPhotoPath,
            verifiedAt = System.currentTimeMillis()
        )
        if (profile.role == UserRole.LANDLORD.name) {
            propertyDao.syncLandlordVerification(userId, true)
            conversationDao.syncLandlordVerification(userId, true)
        } else {
            conversationDao.syncClientVerification(userId, true)
        }
    }

    suspend fun updateProfileDetails(
        userId: String,
        fullName: String,
        phone: String,
        city: String,
        bio: String
    ) {
        userDao.updateBioDetails(
            userId = userId,
            fullName = fullName.trim(),
            phone = phone.trim(),
            city = city.trim(),
            bio = bio.trim()
        )
    }
}
