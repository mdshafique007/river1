package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GolfCourse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.BookingEntity
import com.example.data.model.ClubCatalog
import com.example.data.model.DateUtils
import com.example.ui.components.PillBadge
import com.example.ui.components.ReceiptRow
import com.example.ui.components.SimulationNoticeBanner
import com.example.ui.components.launchAddToCalendar
import com.example.ui.state.TeeTimeUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReviewBookingSheet(
    uiState: TeeTimeUiState,
    onSelectCourse: (String) -> Unit,
    onUpdateGuestName: (String) -> Unit,
    onUpdateGuestContact: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val startHour = uiState.draft.selectedStartHour ?: return
    val breakdown = uiState.priceBreakdown ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Review Booking",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = uiState.selectedBay.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close review")
                }
            }

            // Summary strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SummaryItem(label = "DATE", value = uiState.selectedDay.displayLabel)
                    SummaryItem(
                        label = "TEE TIME",
                        value = DateUtils.formatTimeRange(startHour, uiState.draft.durationHours),
                    )
                    SummaryItem(label = "PLAYERS", value = "${uiState.draft.players}")
                }
            }

            // Virtual Course picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Starting Course / Mode",
                    style = MaterialTheme.typography.titleSmall,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ClubCatalog.virtualCourses, key = { it.id }) { course ->
                        FilterChip(
                            selected = uiState.draft.selectedCourseId == course.id,
                            onClick = { onSelectCourse(course.id) },
                            label = { Text(course.name) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.GolfCourse,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("course_chip_${course.id}"),
                        )
                    }
                }
            }

            // Guest Info
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Golfer Details", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = uiState.draft.guestName,
                    onValueChange = onUpdateGuestName,
                    label = { Text("Full Name") },
                    placeholder = { Text("Club Guest") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_name_input"),
                )
                OutlinedTextField(
                    value = uiState.draft.guestContact,
                    onValueChange = onUpdateGuestContact,
                    label = { Text("Phone or Email (Optional)") },
                    placeholder = { Text("golfer@example.com") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guest_contact_input"),
                )
            }

            // Price Breakdown
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    ReceiptRow(
                        label = "Bay rate (${uiState.draft.durationHours} hr × ${DateUtils.formatCurrency(uiState.selectedBay.hourlyRate)})",
                        value = DateUtils.formatCurrency(breakdown.baseSubtotal),
                    )
                    if (breakdown.peakSurcharge > 0) {
                        ReceiptRow(
                            label = "Peak hour surcharge",
                            value = "+${DateUtils.formatCurrency(breakdown.peakSurcharge)}",
                            valueColor = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    if (breakdown.multiHourDiscount > 0) {
                        ReceiptRow(
                            label = "Multi-hour bundle discount",
                            value = "-${DateUtils.formatCurrency(breakdown.multiHourDiscount)}",
                            valueColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (breakdown.creditCoverage > 0) {
                        ReceiptRow(
                            label = "Hour Pass (${breakdown.hoursCreditsNeeded} hr credit)",
                            value = "-${DateUtils.formatCurrency(breakdown.creditCoverage)}",
                            valueColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    ReceiptRow(
                        label = if (breakdown.hoursCreditsNeeded > 0) "Simulated Due Today" else "Estimated Total",
                        value = DateUtils.formatCurrency(breakdown.totalDue),
                        valueColor = MaterialTheme.colorScheme.primary,
                        bold = true,
                    )
                }
            }

            SimulationNoticeBanner(
                text = stringResource(R.string.sim_no_charge_note),
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = onConfirm,
                enabled = !uiState.isSubmitting,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_booking_button"),
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = if (breakdown.hoursCreditsNeeded > 0) {
                            "Confirm Using ${breakdown.hoursCreditsNeeded} Hr Credit(s)"
                        } else {
                            "Confirm Simulated Booking"
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryItem(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
fun BookingConfirmedDialog(
    booking: BookingEntity,
    onViewBookings: () -> Unit,
    onDismiss: () -> Unit,
    onCalendarUnavailable: () -> Unit,
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Booking confirmed",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp),
                    )
                }
                PillBadge(text = "CONFIRMED · ${booking.confirmationCode}")
                Text(
                    text = "Your Bay Is Reserved",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Simulated tee time saved locally on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        ReceiptRow(label = "Bay", value = booking.bayName)
                        ReceiptRow(label = "Date", value = DateUtils.formatDateKey(booking.dateKey))
                        ReceiptRow(label = "Time", value = DateUtils.formatTimeRange(booking.startHour, booking.durationHours))
                        ReceiptRow(label = "Course", value = booking.virtualCourse)
                        ReceiptRow(label = "Players", value = "${booking.players}")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        ReceiptRow(
                            label = if (booking.hoursCreditsUsed > 0) "Credits Used" else "Simulated Total",
                            value = if (booking.hoursCreditsUsed > 0) "${booking.hoursCreditsUsed} hr pass"
                            else DateUtils.formatCurrency(booking.totalPrice),
                            valueColor = MaterialTheme.colorScheme.primary,
                            bold = true,
                        )
                    }
                }

                Button(
                    onClick = onViewBookings,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("view_my_bookings_after_confirm"),
                ) {
                    Text("View My Bookings")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            if (!launchAddToCalendar(context, booking)) {
                                onCalendarUnavailable()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Calendar")
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RescheduleDialog(
    booking: BookingEntity,
    uiState: TeeTimeUiState,
    onDismiss: () -> Unit,
    onConfirmReschedule: (dateKey: String, startHour: Int, bayId: String) -> Unit,
) {
    var pickedDate by remember { mutableStateOf(booking.dateKey) }
    var pickedBay by remember { mutableStateOf(booking.bayId) }
    var pickedHour by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Reschedule ${booking.confirmationCode}",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Duration stays ${booking.durationHours} hr(s). Pick a new open slot:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(uiState.days.take(7), key = { it.dateKey }) { day ->
                        FilterChip(
                            selected = pickedDate == day.dateKey,
                            onClick = {
                                pickedDate = day.dateKey
                                pickedHour = null
                            },
                            label = { Text("${day.dayOfWeekShort} ${day.dayNumber}") },
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ClubCatalog.bays, key = { it.id }) { bay ->
                        FilterChip(
                            selected = pickedBay == bay.id,
                            onClick = {
                                pickedBay = bay.id
                                pickedHour = null
                            },
                            label = { Text(bay.shortName) },
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (hour in ClubCatalog.OPEN_HOUR until ClubCatalog.CLOSE_HOUR) {
                        val available = uiState.canBookStartingAt(
                            hour = hour,
                            bayId = pickedBay,
                            dateKey = pickedDate,
                            duration = booking.durationHours,
                            excludeBookingId = booking.id,
                        )
                        val selected = pickedHour == hour
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable(enabled = available) { pickedHour = hour },
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                selected -> MaterialTheme.colorScheme.primary
                                available -> MaterialTheme.colorScheme.surfaceVariant
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
                            },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = DateUtils.formatHourShort(hour),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        selected -> MaterialTheme.colorScheme.onPrimary
                                        available -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    },
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = pickedHour ?: return@Button
                    onConfirmReschedule(pickedDate, h, pickedBay)
                },
                enabled = pickedHour != null,
            ) {
                Text("Save Time")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
