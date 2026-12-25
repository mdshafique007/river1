package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.GolfCourse
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BookingEntity
import com.example.data.model.BookingStatus
import com.example.data.model.DateUtils
import com.example.ui.components.StatusPill
import com.example.ui.components.launchAddToCalendar
import com.example.ui.state.BookingFilterTab
import com.example.ui.state.TeeTimeUiState

@Composable
fun BookingsScreen(
    uiState: TeeTimeUiState,
    onFilterChange: (BookingFilterTab) -> Unit,
    onBookNew: () -> Unit,
    onCancelBooking: (BookingEntity) -> Unit,
    onCompleteBooking: (BookingEntity) -> Unit,
    onDeleteBooking: (Long) -> Unit,
    onRescheduleBooking: (BookingEntity, String, Int, String, (Boolean) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var cancelTarget by remember { mutableStateOf<BookingEntity?>(null) }
    var rescheduleTarget by remember { mutableStateOf<BookingEntity?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
            ) {
                Text(
                    text = "My Bookings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Manage simulated reservations, reschedule bays, or cancel to reopen slots.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BookingFilterTab.entries.forEach { tab ->
                    val count = uiState.userBookings.count { it.status == tab.name }
                    FilterChip(
                        selected = uiState.bookingFilter == tab,
                        onClick = { onFilterChange(tab) },
                        label = { Text("${tab.label} ($count)", maxLines = 1) },
                        modifier = Modifier.testTag("filter_tab_${tab.name.lowercase()}"),
                    )
                }
            }
        }

        if (uiState.filteredBookings.isEmpty()) {
            item {
                EmptyBookingsCard(
                    tab = uiState.bookingFilter,
                    onBookNew = onBookNew,
                )
            }
        } else {
            items(uiState.filteredBookings, key = { it.id }) { booking ->
                BookingTicketCard(
                    booking = booking,
                    onReschedule = { rescheduleTarget = booking },
                    onCancel = { cancelTarget = booking },
                    onComplete = { onCompleteBooking(booking) },
                    onDelete = { onDeleteBooking(booking.id) },
                    onAddToCalendar = {
                        if (!launchAddToCalendar(context, booking)) {
                            onShowMessage("No calendar app available on this device.")
                        }
                    },
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    cancelTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text("Cancel Booking?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    text = "Cancel ${target.confirmationCode} (${target.bayName}) on ${DateUtils.formatDateKey(target.dateKey)} at ${DateUtils.formatHour(target.startHour)}? The time slot will immediately reopen." +
                        if (target.hoursCreditsUsed > 0) " Your ${target.hoursCreditsUsed} hr pass credit(s) will be refunded." else "",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelBooking(target)
                        cancelTarget = null
                    },
                    modifier = Modifier.testTag("confirm_cancel_booking_button"),
                ) {
                    Text("Cancel Slot")
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelTarget = null }) {
                    Text("Keep Booking")
                }
            },
        )
    }

    rescheduleTarget?.let { target ->
        RescheduleDialog(
            booking = target,
            uiState = uiState,
            onDismiss = { rescheduleTarget = null },
            onConfirmReschedule = { dateKey, startHour, bayId ->
                onRescheduleBooking(target, dateKey, startHour, bayId) { success ->
                    if (success) rescheduleTarget = null
                }
            },
        )
    }
}

@Composable
private fun EmptyBookingsCard(
    tab: BookingFilterTab,
    onBookNew: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ConfirmationNumber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = when (tab) {
                    BookingFilterTab.UPCOMING -> "No upcoming tee times"
                    BookingFilterTab.COMPLETED -> "No completed rounds yet"
                    BookingFilterTab.CANCELLED -> "No cancelled bookings"
                },
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = when (tab) {
                    BookingFilterTab.UPCOMING -> "Reserve a simulator bay to generate your instant booking ticket."
                    BookingFilterTab.COMPLETED -> "Mark finished sessions as completed to build your log."
                    BookingFilterTab.CANCELLED -> "Cancelled reservations appear here if you release a slot."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (tab == BookingFilterTab.UPCOMING) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onBookNew,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("empty_state_book_button"),
                ) {
                    Text("Book a Simulator")
                }
            }
        }
    }
}

@Composable
private fun BookingTicketCard(
    booking: BookingEntity,
    onReschedule: () -> Unit,
    onCancel: () -> Unit,
    onComplete: () -> Unit,
    onDelete: () -> Unit,
    onAddToCalendar: () -> Unit,
) {
    val isUpcoming = booking.status == BookingStatus.UPCOMING.name
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("booking_card_${booking.confirmationCode}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = booking.confirmationCode,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = booking.bayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                StatusPill(status = booking.status)
            }

            // Key details row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MetaItem(
                    icon = Icons.Filled.Schedule,
                    text = "${DateUtils.formatDateKey(booking.dateKey)} · ${DateUtils.formatTimeRange(booking.startHour, booking.durationHours)}",
                    modifier = Modifier.weight(1f),
                )
                MetaItem(
                    icon = Icons.Filled.Groups,
                    text = "${booking.players}p",
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MetaItem(
                    icon = Icons.Filled.GolfCourse,
                    text = "${booking.virtualCourse} · ${booking.guestName}",
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (booking.hoursCreditsUsed > 0) "${booking.hoursCreditsUsed}h Pass"
                    else DateUtils.formatCurrency(booking.totalPrice),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (isUpcoming) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onReschedule,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EditCalendar,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Reschedule", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onComplete,
                        modifier = Modifier.testTag("complete_booking_${booking.id}"),
                    ) {
                        Text("Check In")
                    }
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("cancel_booking_${booking.id}"),
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.error)
                    }
                    IconButton(onClick = onAddToCalendar) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = "Add booking to calendar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_booking_${booking.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Remove", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
