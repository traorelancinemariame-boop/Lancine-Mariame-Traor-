package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppointmentEntity
import com.example.data.AppointmentStatus
import com.example.data.UserRole
import com.example.ui.CleDirectUiState
import com.example.ui.components.AppointmentStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleSwitcherPill
import com.example.ui.util.formatDateFrench

@Composable
fun AppointmentsScreen(
    uiState: CleDirectUiState,
    onSelectRole: (UserRole) -> Unit,
    onOpenConversation: (String) -> Unit,
    onUpdateStatus: (String, AppointmentStatus) -> Unit,
    onSubmitReview: (AppointmentEntity, Int, List<String>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var reviewTarget by remember { mutableStateOf<AppointmentEntity?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Rendez-vous",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Gérez vos visites et notez vos transactions terminées",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            RoleSwitcherPill(
                activeRole = uiState.activeRole,
                onSelectRole = onSelectRole,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (uiState.appointments.isEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                EmptyStateCard(
                    icon = Icons.Outlined.EventAvailable,
                    title = "Aucun rendez-vous prévu",
                    subtitle = "Proposez un créneau directement depuis la messagerie avec un bailleur."
                )
            }
        } else {
            items(uiState.appointments, key = { it.id }) { appt ->
                AppointmentCard(
                    appointment = appt,
                    activeRole = uiState.activeRole,
                    onOpenChat = { onOpenConversation(appt.conversationId) },
                    onConfirm = { onUpdateStatus(appt.id, AppointmentStatus.CONFIRMED) },
                    onDecline = { onUpdateStatus(appt.id, AppointmentStatus.DECLINED) },
                    onComplete = { onUpdateStatus(appt.id, AppointmentStatus.COMPLETED) },
                    onLeaveReview = { reviewTarget = appt }
                )
            }
        }
    }

    reviewTarget?.let { appt ->
        ReviewBottomSheet(
            appointment = appt,
            reviewerRole = uiState.activeRole,
            onDismiss = { reviewTarget = null },
            onSubmit = { rating, tags, comment ->
                onSubmitReview(appt, rating, tags, comment)
                reviewTarget = null
            }
        )
    }
}

@Composable
private fun AppointmentCard(
    appointment: AppointmentEntity,
    activeRole: UserRole,
    onOpenChat: () -> Unit,
    onConfirm: () -> Unit,
    onDecline: () -> Unit,
    onComplete: () -> Unit,
    onLeaveReview: () -> Unit
) {
    val status = AppointmentStatus.entries.firstOrNull { it.name == appointment.status } ?: AppointmentStatus.PENDING
    val counterpartName = if (activeRole == UserRole.CLIENT) appointment.landlordName else appointment.clientName
    val alreadyReviewed = if (activeRole == UserRole.CLIENT) appointment.clientReviewed else appointment.landlordReviewed

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${formatDateFrench(appointment.dateMillis)} · ${appointment.timeSlot}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                AppointmentStatusPill(status = status)
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = appointment.propertyTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Avec $counterpartName · ${appointment.propertyDistrict}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (appointment.visitMode == "Visio") Icons.Filled.Videocam else Icons.Outlined.Home,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Visite ${appointment.visitMode.lowercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                if (appointment.note.isNotBlank()) {
                    Text(
                        text = "« ${appointment.note} »",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenChat,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Discuter", style = MaterialTheme.typography.labelMedium)
                }

                when (status) {
                    AppointmentStatus.PENDING -> {
                        if (activeRole == UserRole.LANDLORD) {
                            OutlinedButton(
                                onClick = onDecline,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Refuser", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = onConfirm,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("list_confirm_${appointment.id}")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Confirmer", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    AppointmentStatus.CONFIRMED -> {
                        Button(
                            onClick = onComplete,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Clôturer", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    AppointmentStatus.COMPLETED -> {
                        if (!alreadyReviewed) {
                            Button(
                                onClick = onLeaveReview,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("list_review_${appointment.id}")
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Laisser un avis", style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "✓ Avis publié",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    AppointmentStatus.DECLINED -> Unit
                }
            }
        }
    }
}
