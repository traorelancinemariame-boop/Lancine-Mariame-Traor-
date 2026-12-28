package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserRole(val labelFr: String) {
    CLIENT("Client"),
    LANDLORD("Bailleur")
}

enum class VerificationStatus(val labelFr: String) {
    UNVERIFIED("Non vérifié"),
    PENDING("En cours d’examen"),
    VERIFIED("Identité vérifiée")
}

enum class MessageType {
    TEXT,
    PHOTO,
    APPOINTMENT
}

enum class AppointmentStatus(val labelFr: String) {
    PENDING("En attente"),
    CONFIRMED("Confirmé"),
    DECLINED("Refusé"),
    COMPLETED("Terminé")
}

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val role: String, // "CLIENT" or "LANDLORD"
    val email: String,
    val phone: String,
    val city: String,
    val bio: String,
    val avatarInitials: String,
    val verificationStatus: String = VerificationStatus.UNVERIFIED.name,
    val idDocType: String = "",
    val idDocNumber: String = "",
    val idDocPhotoPath: String? = null,
    val verifiedAt: Long? = null,
    val completedDealsCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "properties")
data class PropertyEntity(
    @PrimaryKey val id: String,
    val landlordId: String,
    val landlordName: String,
    val landlordVerified: Boolean,
    val title: String,
    val propertyType: String, // "Appartement", "Villa", "Studio", "Duplex"
    val city: String,
    val district: String,
    val address: String,
    val monthlyRent: Int,
    val charges: Int,
    val surfaceSqm: Int,
    val rooms: Int,
    val bedrooms: Int,
    val floor: String,
    val description: String,
    val amenitiesCsv: String,
    val imageRef: String, // drawable name e.g. "img_apt_paris" or local file path
    val isFavorite: Boolean = false,
    val isAvailable: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val propertyId: String,
    val propertyTitle: String,
    val propertyImage: String,
    val propertyRent: Int,
    val landlordId: String,
    val landlordName: String,
    val landlordVerified: Boolean,
    val clientId: String,
    val clientName: String,
    val clientVerified: Boolean,
    val lastMessage: String,
    val lastMessageTime: Long,
    val unreadCountForClient: Int = 0,
    val unreadCountForLandlord: Int = 0
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val senderRole: String,
    val messageType: String, // TEXT, PHOTO, APPOINTMENT
    val body: String,
    val photoPath: String? = null,
    val appointmentId: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "appointments")
data class AppointmentEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val propertyId: String,
    val propertyTitle: String,
    val propertyDistrict: String,
    val landlordId: String,
    val landlordName: String,
    val clientId: String,
    val clientName: String,
    val dateMillis: Long,
    val timeSlot: String,
    val visitMode: String, // "Sur place" or "Visio"
    val note: String,
    val status: String = AppointmentStatus.PENDING.name,
    val clientReviewed: Boolean = false,
    val landlordReviewed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reviews")
data class ReviewEntity(
    @PrimaryKey val id: String,
    val appointmentId: String,
    val propertyTitle: String,
    val reviewerId: String,
    val reviewerName: String,
    val reviewerRole: String,
    val targetUserId: String,
    val rating: Int,
    val tagsCsv: String,
    val comment: String,
    val transactionType: String = "Visite & Location",
    val createdAt: Long = System.currentTimeMillis()
)
