package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ClubCatalog
import com.example.data.model.DateUtils
import com.example.data.model.DayOption
import com.example.data.model.RateMode
import com.example.data.model.SimulatorBay
import com.example.ui.components.LocalAssetImage
import com.example.ui.components.PillBadge
import com.example.ui.state.TeeTimeUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookScreen(
    uiState: TeeTimeUiState,
    onSelectDate: (String) -> Unit,
    onSelectBay: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onUpdatePlayers: (Int) -> Unit,
    onSelectRateMode: (RateMode) -> Unit,
    onSelectHour: (Int) -> Unit,
    onReviewBooking: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val draft = uiState.draft
    val selectedBay = uiState.selectedBay
    val bookedHours = uiState.bookedHoursForSelectedBayAndDate
    val breakdown = uiState.priceBreakdown

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 12.dp,
                bottom = if (draft.selectedStartHour != null) 128.dp else 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Header
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Text(
                        text = "Book a Simulator",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Choose a bay, date, and open hour window. Double-bookings are blocked live.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Date strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. Select Date",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(uiState.days, key = { it.dateKey }) { day ->
                            DayChipCard(
                                day = day,
                                selected = day.dateKey == draft.selectedDateKey,
                                openCount = uiState.openSlotCountForDate(day.dateKey),
                                onClick = { onSelectDate(day.dateKey) },
                            )
                        }
                    }
                }
            }

            // Bay selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "2. Choose Simulator Bay",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(ClubCatalog.bays, key = { it.id }) { bay ->
                            BaySelectChipCard(
                                bay = bay,
                                selected = bay.id == draft.selectedBayId,
                                onClick = { onSelectBay(bay.id) },
                            )
                        }
                    }
                }
            }

            // Session setup: Duration, Players & Rate Mode
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "3. Session Options",
                            style = MaterialTheme.typography.titleMedium,
                        )

                        // Duration
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Duration", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (draft.durationHours >= 2) "Multi-hr discount applied" else "Save $10 on 2 hrs · $20 on 3 hrs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (draft.durationHours >= 2) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1, 2, 3).forEach { hrs ->
                                    FilterChip(
                                        selected = draft.durationHours == hrs,
                                        onClick = { onSelectDuration(hrs) },
                                        label = { Text("${hrs}h") },
                                        modifier = Modifier.testTag("duration_chip_$hrs"),
                                    )
                                }
                            }
                        }

                        // Players stepper
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Players", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Bay max: ${selectedBay.maxPlayers} golfers",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onUpdatePlayers(-1) },
                                    enabled = draft.players > 1,
                                    modifier = Modifier.testTag("players_minus_button"),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Remove,
                                                contentDescription = "Decrease players",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${draft.players}",
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(28.dp),
                                )
                                IconButton(
                                    onClick = { onUpdatePlayers(1) },
                                    enabled = draft.players < selectedBay.maxPlayers,
                                    modifier = Modifier.testTag("players_plus_button"),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = "Increase players",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Rate Mode
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Payment Mode", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Wallet: ${uiState.wallet.remainingHours} hr(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = uiState.effectiveRateMode == RateMode.HOURLY,
                                    onClick = { onSelectRateMode(RateMode.HOURLY) },
                                    label = { Text("Hourly Rate") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("rate_hourly_chip"),
                                )
                                FilterChip(
                                    selected = uiState.effectiveRateMode == RateMode.CREDIT_PASS,
                                    onClick = { onSelectRateMode(RateMode.CREDIT_PASS) },
                                    label = {
                                        Text(
                                            text = "Use Pass (${draft.durationHours}h)",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.ConfirmationNumber,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("rate_pass_chip"),
                                )
                            }
                        }
                    }
                }
            }

            // Tee Time Slot Grid
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "4. Pick Tee Time",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = uiState.selectedDay.displayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    // Legend
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SlotLegendDot(color = MaterialTheme.colorScheme.primaryContainer, label = "Open")
                        SlotLegendDot(color = MaterialTheme.colorScheme.secondaryContainer, label = "Peak")
                        SlotLegendDot(color = MaterialTheme.colorScheme.primary, label = "Selected")
                        SlotLegendDot(color = MaterialTheme.colorScheme.surfaceContainerHigh, label = "Booked")
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        maxItemsInEachRow = 3,
                    ) {
                        for (hour in ClubCatalog.OPEN_HOUR until ClubCatalog.CLOSE_HOUR) {
                            val isBooked = hour in bookedHours
                            val isPeak = ClubCatalog.isPeakHour(hour)
                            val start = draft.selectedStartHour
                            val isSelected = start != null && hour >= start && hour < start + draft.durationHours
                            val canStartHere = uiState.canBookStartingAt(hour)
                            val slotRate = selectedBay.hourlyRate + if (isPeak) selectedBay.peakExtraPerHour else 0.0

                            TimeSlotTile(
                                hour = hour,
                                rate = slotRate,
                                isBooked = isBooked,
                                isPeak = isPeak,
                                isSelected = isSelected,
                                canStart = canStartHere,
                                onClick = { onSelectHour(hour) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Sticky Bottom Summary Bar
        AnimatedVisibility(
            visible = draft.selectedStartHour != null && breakdown != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            val start = draft.selectedStartHour ?: return@AnimatedVisibility
            val price = breakdown ?: return@AnimatedVisibility
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${DateUtils.formatTimeRange(start, draft.durationHours)} · ${draft.players}p",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (price.hoursCreditsNeeded > 0) {
                                "Using ${price.hoursCreditsNeeded} hr pass credit(s)"
                            } else {
                                "${DateUtils.formatCurrency(price.totalDue)} est. total · ${selectedBay.shortName}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = onReviewBooking,
                        shape = RoundedCornerShape(14.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier.testTag("review_booking_button"),
                    ) {
                        Text("Review", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun DayChipCard(
    day: DayOption,
    selected: Boolean,
    openCount: Int,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(68.dp)
            .heightIn(min = 78.dp)
            .testTag("day_chip_${day.dateKey}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = day.dayOfWeekShort,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = day.dayNumber,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "$openCount open",
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BaySelectChipCard(
    bay: SimulatorBay,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(204.dp)
            .testTag("select_bay_chip_${bay.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LocalAssetImage(
                resId = bay.imageRes,
                contentDescription = bay.name,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = bay.shortName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Text(
                    text = "${DateUtils.formatCurrency(bay.hourlyRate)}/hr · Max ${bay.maxPlayers}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SlotLegendDot(
    color: androidx.compose.ui.graphics.Color,
    label: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TimeSlotTile(
    hour: Int,
    rate: Double,
    isBooked: Boolean,
    isPeak: Boolean,
    isSelected: Boolean,
    canStart: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isBooked -> MaterialTheme.colorScheme.surfaceContainerHigh
        isPeak -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.surface
    }
    val fgColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isBooked -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        !canStart -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isBooked -> MaterialTheme.colorScheme.outlineVariant
        isPeak -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    }

    Surface(
        modifier = modifier
            .heightIn(min = 60.dp)
            .testTag("slot_tile_$hour")
            .clickable(enabled = !isBooked, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = DateUtils.formatHour(hour),
                style = MaterialTheme.typography.labelLarge,
                color = fgColor,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = when {
                    isBooked -> "Booked"
                    isSelected -> "Selected"
                    isPeak -> "${DateUtils.formatCurrency(rate)} · Peak"
                    else -> DateUtils.formatCurrency(rate)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                else if (isPeak && !isBooked) MaterialTheme.colorScheme.secondary
                else fgColor.copy(alpha = 0.8f),
                maxLines = 1,
            )
        }
    }
}
