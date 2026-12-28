package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppointmentEntity
import com.example.data.AppointmentStatus
import com.example.data.CleDirectRepository
import com.example.data.ConversationEntity
import com.example.data.MessageEntity
import com.example.data.PropertyEntity
import com.example.data.ReviewEntity
import com.example.data.SeedData
import com.example.data.UserProfileEntity
import com.example.data.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UserRatingSummary(
    val average: Double,
    val count: Int,
    val distribution: Map<Int, Int>
)

data class CleDirectUiState(
    val activeRole: UserRole = UserRole.CLIENT,
    val activeUser: UserProfileEntity? = null,
    val allProfiles: List<UserProfileEntity> = emptyList(),
    val properties: List<PropertyEntity> = emptyList(),
    val filteredProperties: List<PropertyEntity> = emptyList(),
    val conversations: List<ConversationEntity> = emptyList(),
    val appointments: List<AppointmentEntity> = emptyList(),
    val reviews: List<ReviewEntity> = emptyList(),
    val ratingsByUser: Map<String, UserRatingSummary> = emptyMap(),
    val totalUnreadMessages: Int = 0,
    val pendingAppointmentsCount: Int = 0,
    val searchQuery: String = "",
    val selectedCategory: String = "Tous"
)

class CleDirectViewModel(
    private val repository: CleDirectRepository
) : ViewModel() {

    private val _activeRole = MutableStateFlow(UserRole.CLIENT)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow("Tous")

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private data class FilterState(
        val role: UserRole,
        val query: String,
        val category: String
    )

    private val filterFlow = combine(_activeRole, _searchQuery, _selectedCategory) { role, q, cat ->
        FilterState(role, q, cat)
    }

    private val coreDataFlow = combine(
        repository.allProfiles,
        repository.allProperties,
        repository.allConversations,
        repository.allAppointments,
        repository.allReviews
    ) { profiles, properties, conversations, appointments, reviews ->
        CoreBundle(profiles, properties, conversations, appointments, reviews)
    }

    private data class CoreBundle(
        val profiles: List<UserProfileEntity>,
        val properties: List<PropertyEntity>,
        val conversations: List<ConversationEntity>,
        val appointments: List<AppointmentEntity>,
        val reviews: List<ReviewEntity>
    )

    val uiState: StateFlow<CleDirectUiState> = combine(filterFlow, coreDataFlow) { filter, data ->
        val activeUserId = if (filter.role == UserRole.CLIENT) {
            SeedData.ACTIVE_CLIENT_ID
        } else {
            SeedData.ACTIVE_LANDLORD_ID
        }
        val activeUser = data.profiles.firstOrNull { it.id == activeUserId }

        val ratingsByUser = data.reviews
            .groupBy { it.targetUserId }
            .mapValues { (_, list) ->
                val avg = if (list.isEmpty()) 0.0 else list.map { it.rating }.average()
                val dist = (1..5).associateWith { star -> list.count { it.rating == star } }
                UserRatingSummary(average = avg, count = list.size, distribution = dist)
            }

        val queryLower = filter.query.trim().lowercase()
        val filteredProps = data.properties.filter { prop ->
            val matchesCat = when (filter.category) {
                "Tous" -> true
                "Favoris" -> prop.isFavorite
                else -> prop.propertyType.equals(filter.category, ignoreCase = true)
            }
            val matchesQuery = queryLower.isEmpty() ||
                prop.title.lowercase().contains(queryLower) ||
                prop.city.lowercase().contains(queryLower) ||
                prop.district.lowercase().contains(queryLower) ||
                prop.propertyType.lowercase().contains(queryLower) ||
                prop.landlordName.lowercase().contains(queryLower)
            matchesCat && matchesQuery
        }

        val roleConversations = data.conversations.filter { conv ->
            if (filter.role == UserRole.CLIENT) conv.clientId == activeUserId
            else conv.landlordId == activeUserId
        }

        val unreadCount = roleConversations.sumOf { conv ->
            if (filter.role == UserRole.CLIENT) conv.unreadCountForClient
            else conv.unreadCountForLandlord
        }

        val roleAppointments = data.appointments.filter { appt ->
            if (filter.role == UserRole.CLIENT) appt.clientId == activeUserId
            else appt.landlordId == activeUserId
        }

        val pendingCount = roleAppointments.count { it.status == AppointmentStatus.PENDING.name }

        CleDirectUiState(
            activeRole = filter.role,
            activeUser = activeUser,
            allProfiles = data.profiles,
            properties = data.properties,
            filteredProperties = filteredProps,
            conversations = roleConversations,
            appointments = roleAppointments,
            reviews = data.reviews,
            ratingsByUser = ratingsByUser,
            totalUnreadMessages = unreadCount,
            pendingAppointmentsCount = pendingCount,
            searchQuery = filter.query,
            selectedCategory = filter.category
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CleDirectUiState()
    )

    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
        repository.observeMessages(conversationId)

    fun observeConversation(conversationId: String): Flow<ConversationEntity?> =
        repository.observeConversation(conversationId)

    fun setActiveRole(role: UserRole) {
        _activeRole.value = role
        val label = if (role == UserRole.CLIENT) "Mode Client (Amélie Laurent)" else "Mode Bailleur (Marc Delacroix)"
        _snackbarEvents.tryEmit(label)
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun toggleFavorite(property: PropertyEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(property)
        }
    }

    fun markConversationRead(conversationId: String) {
        viewModelScope.launch {
            repository.markConversationRead(conversationId, _activeRole.value)
        }
    }

    fun openConversationForProperty(
        property: PropertyEntity,
        onReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            val client = uiState.value.allProfiles.firstOrNull { it.id == SeedData.ACTIVE_CLIENT_ID }
                ?: return@launch
            val convId = repository.getOrCreateConversation(property, client)
            onReady(convId)
        }
    }

    fun sendMessage(conversationId: String, text: String) {
        val sender = uiState.value.activeUser ?: return
        viewModelScope.launch {
            repository.sendTextMessage(conversationId, sender, text)
        }
    }

    fun sendPhoto(conversationId: String, localPhotoPath: String, caption: String = "") {
        val sender = uiState.value.activeUser ?: return
        viewModelScope.launch {
            repository.sendPhotoMessage(conversationId, sender, localPhotoPath, caption)
            _snackbarEvents.tryEmit("Photo envoyée")
        }
    }

    fun scheduleAppointment(
        conversation: ConversationEntity,
        dateMillis: Long,
        timeSlot: String,
        visitMode: String,
        note: String
    ) {
        val sender = uiState.value.activeUser ?: return
        viewModelScope.launch {
            repository.scheduleAppointment(conversation, sender, dateMillis, timeSlot, visitMode, note)
            _snackbarEvents.tryEmit("Demande de rendez-vous envoyée")
        }
    }

    fun updateAppointmentStatus(appointmentId: String, status: AppointmentStatus) {
        val actor = uiState.value.activeUser ?: return
        viewModelScope.launch {
            repository.updateAppointmentStatus(appointmentId, status, actor)
            val msg = when (status) {
                AppointmentStatus.CONFIRMED -> "Rendez-vous confirmé"
                AppointmentStatus.DECLINED -> "Rendez-vous refusé"
                AppointmentStatus.COMPLETED -> "Transaction clôturée — vous pouvez laisser un avis"
                AppointmentStatus.PENDING -> "Statut mis à jour"
            }
            _snackbarEvents.tryEmit(msg)
        }
    }

    fun submitReview(
        appointment: AppointmentEntity,
        rating: Int,
        tags: List<String>,
        comment: String
    ) {
        val reviewer = uiState.value.activeUser ?: return
        viewModelScope.launch {
            repository.submitReview(appointment, reviewer, rating, tags, comment)
            _snackbarEvents.tryEmit("Merci ! Votre avis a été publié.")
        }
    }

    fun submitIdentityVerification(docType: String, docNumber: String, docPhotoPath: String?) {
        val user = uiState.value.activeUser ?: return
        viewModelScope.launch {
            repository.submitIdentityVerification(user.id, docType, docNumber, docPhotoPath)
            _snackbarEvents.tryEmit("Justificatif transmis — en cours d’examen")
        }
    }

    fun approveIdentityVerification(userId: String) {
        viewModelScope.launch {
            repository.approveIdentityVerification(userId)
            _snackbarEvents.tryEmit("Identité vérifiée avec succès")
        }
    }

    fun updateProfileDetails(fullName: String, phone: String, city: String, bio: String) {
        val user = uiState.value.activeUser ?: return
        viewModelScope.launch {
            repository.updateProfileDetails(user.id, fullName, phone, city, bio)
            _snackbarEvents.tryEmit("Profil mis à jour")
        }
    }

    fun createListing(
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
        imageRef: String,
        onCreated: () -> Unit
    ) {
        val landlord = uiState.value.allProfiles.firstOrNull { it.id == SeedData.ACTIVE_LANDLORD_ID }
            ?: return
        viewModelScope.launch {
            repository.createListing(
                landlord = landlord,
                title = title,
                propertyType = propertyType,
                city = city,
                district = district,
                address = address,
                monthlyRent = monthlyRent,
                charges = charges,
                surfaceSqm = surfaceSqm,
                rooms = rooms,
                bedrooms = bedrooms,
                floor = floor,
                description = description,
                amenities = amenities,
                imageRef = imageRef
            )
            _snackbarEvents.tryEmit("Annonce publiée avec succès")
            onCreated()
        }
    }

    class Factory(private val repository: CleDirectRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CleDirectViewModel(repository) as T
        }
    }
}
