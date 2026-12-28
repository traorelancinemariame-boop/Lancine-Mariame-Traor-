package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles ORDER BY role ASC, fullName ASC")
    fun observeAllProfiles(): Flow<List<UserProfileEntity>>

    @Query("SELECT * FROM user_profiles WHERE id = :id LIMIT 1")
    fun observeProfile(id: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE id = :id LIMIT 1")
    suspend fun getProfileById(id: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(profiles: List<UserProfileEntity>)

    @Query(
        """
        UPDATE user_profiles
        SET verificationStatus = :status,
            idDocType = :docType,
            idDocNumber = :docNumber,
            idDocPhotoPath = COALESCE(:docPhotoPath, idDocPhotoPath),
            verifiedAt = :verifiedAt
        WHERE id = :userId
        """
    )
    suspend fun updateVerification(
        userId: String,
        status: String,
        docType: String,
        docNumber: String,
        docPhotoPath: String?,
        verifiedAt: Long?
    )

    @Query("UPDATE user_profiles SET completedDealsCount = completedDealsCount + 1 WHERE id = :userId")
    suspend fun incrementCompletedDeals(userId: String)

    @Query("UPDATE user_profiles SET fullName = :fullName, phone = :phone, city = :city, bio = :bio WHERE id = :userId")
    suspend fun updateBioDetails(userId: String, fullName: String, phone: String, city: String, bio: String)
}

@Dao
interface PropertyDao {
    @Query("SELECT * FROM properties ORDER BY createdAt DESC")
    fun observeAllProperties(): Flow<List<PropertyEntity>>

    @Query("SELECT * FROM properties WHERE id = :id LIMIT 1")
    fun observeProperty(id: String): Flow<PropertyEntity?>

    @Query("SELECT * FROM properties WHERE id = :id LIMIT 1")
    suspend fun getPropertyById(id: String): PropertyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProperty(property: PropertyEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(properties: List<PropertyEntity>)

    @Query("UPDATE properties SET isFavorite = :favorite WHERE id = :propertyId")
    suspend fun setFavorite(propertyId: String, favorite: Boolean)

    @Query("UPDATE properties SET landlordVerified = :verified WHERE landlordId = :landlordId")
    suspend fun syncLandlordVerification(landlordId: String, verified: Boolean)

    @Query("UPDATE properties SET isAvailable = :available WHERE id = :propertyId")
    suspend fun setAvailable(propertyId: String, available: Boolean)
}

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY lastMessageTime DESC")
    fun observeAllConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    fun observeConversation(id: String): Flow<ConversationEntity?>

    @Query("SELECT * FROM conversations WHERE propertyId = :propertyId AND clientId = :clientId LIMIT 1")
    suspend fun findConversation(propertyId: String, clientId: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(conversations: List<ConversationEntity>)

    @Query(
        """
        UPDATE conversations
        SET lastMessage = :lastMessage,
            lastMessageTime = :timestamp,
            unreadCountForClient = unreadCountForClient + :incClient,
            unreadCountForLandlord = unreadCountForLandlord + :incLandlord
        WHERE id = :conversationId
        """
    )
    suspend fun updateLastMessage(
        conversationId: String,
        lastMessage: String,
        timestamp: Long,
        incClient: Int,
        incLandlord: Int
    )

    @Query("UPDATE conversations SET unreadCountForClient = 0 WHERE id = :conversationId")
    suspend fun clearClientUnread(conversationId: String)

    @Query("UPDATE conversations SET unreadCountForLandlord = 0 WHERE id = :conversationId")
    suspend fun clearLandlordUnread(conversationId: String)

    @Query("UPDATE conversations SET landlordVerified = :verified WHERE landlordId = :landlordId")
    suspend fun syncLandlordVerification(landlordId: String, verified: Boolean)

    @Query("UPDATE conversations SET clientVerified = :verified WHERE clientId = :clientId")
    suspend fun syncClientVerification(clientId: String, verified: Boolean)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(messages: List<MessageEntity>)
}

@Dao
interface AppointmentDao {
    @Query("SELECT * FROM appointments ORDER BY dateMillis ASC, timeSlot ASC")
    fun observeAllAppointments(): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE conversationId = :conversationId ORDER BY createdAt DESC")
    fun observeAppointmentsForConversation(conversationId: String): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AppointmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppointment(appointment: AppointmentEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(appointments: List<AppointmentEntity>)

    @Query("UPDATE appointments SET status = :status WHERE id = :appointmentId")
    suspend fun updateStatus(appointmentId: String, status: String)

    @Query("UPDATE appointments SET clientReviewed = 1 WHERE id = :appointmentId")
    suspend fun markClientReviewed(appointmentId: String)

    @Query("UPDATE appointments SET landlordReviewed = 1 WHERE id = :appointmentId")
    suspend fun markLandlordReviewed(appointmentId: String)
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews ORDER BY createdAt DESC")
    fun observeAllReviews(): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews WHERE targetUserId = :userId ORDER BY createdAt DESC")
    fun observeReviewsForUser(userId: String): Flow<List<ReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: ReviewEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(reviews: List<ReviewEntity>)
}
