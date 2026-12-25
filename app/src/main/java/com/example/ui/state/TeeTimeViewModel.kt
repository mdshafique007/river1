package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.TeeTimeDatabase
import com.example.data.local.TeeTimeRepository
import com.example.data.model.BookingEntity
import com.example.data.model.BookingStatus
import com.example.data.model.ClubCatalog
import com.example.data.model.DateUtils
import com.example.data.model.DayOption
import com.example.data.model.PassWalletEntity
import com.example.data.model.PriceBreakdown
import com.example.data.model.RateMode
import com.example.data.model.SessionPackage
import com.example.data.model.SimulatorBay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuickSlot(
    val bay: SimulatorBay,
    val dateKey: String,
    val hour: Int,
    val isPeak: Boolean,
)

enum class BookingFilterTab(val label: String) {
    UPCOMING("Upcoming"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
}

data class BookingDraft(
    val selectedDateKey: String = DateUtils.todayKey(),
    val selectedBayId: String = ClubCatalog.bays.first().id,
    val durationHours: Int = 1,
    val players: Int = 2,
    val selectedStartHour: Int? = null,
    val selectedCourseId: String = ClubCatalog.virtualCourses.first().id,
    val rateMode: RateMode = RateMode.HOURLY,
    val guestName: String = "",
    val guestContact: String = "",
    val isReviewSheetOpen: Boolean = false,
)

data class TeeTimeUiState(
    val days: List<DayOption> = DateUtils.upcomingDays(14),
    val draft: BookingDraft = BookingDraft(),
    val userBookings: List<BookingEntity> = emptyList(),
    val activeReservations: List<BookingEntity> = emptyList(),
    val wallet: PassWalletEntity = PassWalletEntity(),
    val bookingFilter: BookingFilterTab = BookingFilterTab.UPCOMING,
    val confirmedBooking: BookingEntity? = null,
    val snackbarMessage: String? = null,
    val darkThemeOverride: Boolean? = null,
    val isSubmitting: Boolean = false,
) {
    val selectedBay: SimulatorBay get() = ClubCatalog.bayById(draft.selectedBayId)

    val selectedDay: DayOption
        get() = days.firstOrNull { it.dateKey == draft.selectedDateKey } ?: days.first()

    val bookedHoursForSelectedBayAndDate: Set<Int>
        get() = activeReservations
            .filter { it.bayId == draft.selectedBayId && it.dateKey == draft.selectedDateKey }
            .flatMap { booking -> (booking.startHour until booking.startHour + booking.durationHours).toList() }
            .toSet()

    val effectiveRateMode: RateMode
        get() = if (draft.rateMode == RateMode.CREDIT_PASS && wallet.remainingHours >= draft.durationHours) {
            RateMode.CREDIT_PASS
        } else {
            RateMode.HOURLY
        }

    val priceBreakdown: PriceBreakdown?
        get() {
            val start = draft.selectedStartHour ?: return null
            return ClubCatalog.calculatePrice(
                bay = selectedBay,
                startHour = start,
                durationHours = draft.durationHours,
                rateMode = effectiveRateMode,
                availableCredits = wallet.remainingHours,
            )
        }

    val quickSlotsToday: List<QuickSlot>
        get() {
            val today = DateUtils.todayKey()
            val minHour = DateUtils.currentMinBookableHour(today)
            val result = mutableListOf<QuickSlot>()
            for (hour in minHour until ClubCatalog.CLOSE_HOUR) {
                for (bay in ClubCatalog.bays) {
                    val occupied = activeReservations.any {
                        it.bayId == bay.id && it.dateKey == today && it.occupiesHour(hour)
                    }
                    if (!occupied) {
                        result.add(QuickSlot(bay, today, hour, ClubCatalog.isPeakHour(hour)))
                    }
                    if (result.size >= 8) return result
                }
            }
            return result
        }

    val filteredBookings: List<BookingEntity>
        get() = userBookings.filter {
            when (bookingFilter) {
                BookingFilterTab.UPCOMING -> it.status == BookingStatus.UPCOMING.name
                BookingFilterTab.COMPLETED -> it.status == BookingStatus.COMPLETED.name
                BookingFilterTab.CANCELLED -> it.status == BookingStatus.CANCELLED.name
            }
        }

    val upcomingCount: Int
        get() = userBookings.count { it.status == BookingStatus.UPCOMING.name }

    fun canBookStartingAt(hour: Int, bayId: String = draft.selectedBayId, dateKey: String = draft.selectedDateKey, duration: Int = draft.durationHours, excludeBookingId: Long? = null): Boolean {
        if (hour < ClubCatalog.OPEN_HOUR || hour + duration > ClubCatalog.CLOSE_HOUR) return false
        return (hour until hour + duration).none { h ->
            activeReservations.any { res ->
                res.id != excludeBookingId &&
                    res.bayId == bayId &&
                    res.dateKey == dateKey &&
                    res.occupiesHour(h)
            }
        }
    }

    fun openSlotCountForDate(dateKey: String, bayId: String = draft.selectedBayId): Int {
        return (ClubCatalog.OPEN_HOUR until ClubCatalog.CLOSE_HOUR).count { h ->
            activeReservations.none { it.bayId == bayId && it.dateKey == dateKey && it.occupiesHour(h) }
        }
    }
}

class TeeTimeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: TeeTimeRepository

    private val localState = MutableStateFlow(LocalUiState())

    private data class LocalUiState(
        val draft: BookingDraft = BookingDraft(),
        val bookingFilter: BookingFilterTab = BookingFilterTab.UPCOMING,
        val confirmedBooking: BookingEntity? = null,
        val snackbarMessage: String? = null,
        val darkThemeOverride: Boolean? = null,
        val isSubmitting: Boolean = false,
    )

    init {
        val dao = TeeTimeDatabase.getInstance(application).teeTimeDao()
        repository = TeeTimeRepository(dao)
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val uiState: StateFlow<TeeTimeUiState> = combine(
        localState,
        repository.userBookings,
        repository.activeReservations,
        repository.wallet,
    ) { local, userBookings, activeReservations, wallet ->
        TeeTimeUiState(
            days = DateUtils.upcomingDays(14),
            draft = local.draft,
            userBookings = userBookings,
            activeReservations = activeReservations,
            wallet = wallet,
            bookingFilter = local.bookingFilter,
            confirmedBooking = local.confirmedBooking,
            snackbarMessage = local.snackbarMessage,
            darkThemeOverride = local.darkThemeOverride,
            isSubmitting = local.isSubmitting,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TeeTimeUiState(),
    )

    fun selectDate(dateKey: String) {
        localState.update { state ->
            state.copy(
                draft = state.draft.copy(
                    selectedDateKey = dateKey,
                    selectedStartHour = null,
                )
            )
        }
    }

    fun selectBay(bayId: String) {
        val bay = ClubCatalog.bayById(bayId)
        localState.update { state ->
            state.copy(
                draft = state.draft.copy(
                    selectedBayId = bayId,
                    players = state.draft.players.coerceAtMost(bay.maxPlayers),
                    selectedStartHour = null,
                )
            )
        }
    }

    fun quickPickSlot(bayId: String, dateKey: String, startHour: Int) {
        val bay = ClubCatalog.bayById(bayId)
        localState.update { state ->
            state.copy(
                draft = state.draft.copy(
                    selectedBayId = bayId,
                    selectedDateKey = dateKey,
                    durationHours = 1,
                    players = state.draft.players.coerceAtMost(bay.maxPlayers),
                    selectedStartHour = startHour,
                )
            )
        }
    }

    fun selectDuration(hours: Int) {
        localState.update { state ->
            val currentStart = state.draft.selectedStartHour
            val stillValid = currentStart != null &&
                uiState.value.canBookStartingAt(currentStart, duration = hours)
            val usePassIfEnough = if (hours > uiState.value.wallet.remainingHours && state.draft.rateMode == RateMode.CREDIT_PASS) {
                RateMode.HOURLY
            } else {
                state.draft.rateMode
            }
            state.copy(
                draft = state.draft.copy(
                    durationHours = hours,
                    selectedStartHour = if (stillValid) currentStart else null,
                    rateMode = usePassIfEnough,
                )
            )
        }
    }

    fun updatePlayers(delta: Int) {
        localState.update { state ->
            val max = ClubCatalog.bayById(state.draft.selectedBayId).maxPlayers
            val updated = (state.draft.players + delta).coerceIn(1, max)
            state.copy(draft = state.draft.copy(players = updated))
        }
    }

    fun selectStartHour(hour: Int) {
        val snapshot = uiState.value
        if (!snapshot.canBookStartingAt(hour)) {
            showMessage("Not enough consecutive open hours for a ${snapshot.draft.durationHours}-hr session.")
            return
        }
        localState.update { state ->
            state.copy(draft = state.draft.copy(selectedStartHour = hour))
        }
    }

    fun selectRateMode(mode: RateMode) {
        val snapshot = uiState.value
        if (mode == RateMode.CREDIT_PASS && snapshot.wallet.remainingHours < snapshot.draft.durationHours) {
            showMessage("You need ${snapshot.draft.durationHours} hr credit(s). Purchase a pack in the Club tab.")
            return
        }
        localState.update { state ->
            state.copy(draft = state.draft.copy(rateMode = mode))
        }
    }

    fun selectCourse(courseId: String) {
        localState.update { state ->
            state.copy(draft = state.draft.copy(selectedCourseId = courseId))
        }
    }

    fun updateGuestName(value: String) {
        localState.update { state ->
            state.copy(draft = state.draft.copy(guestName = value))
        }
    }

    fun updateGuestContact(value: String) {
        localState.update { state ->
            state.copy(draft = state.draft.copy(guestContact = value))
        }
    }

    fun openReviewSheet() {
        if (localState.value.draft.selectedStartHour == null) {
            showMessage("Please select an available tee-time slot first.")
            return
        }
        localState.update { state ->
            state.copy(draft = state.draft.copy(isReviewSheetOpen = true))
        }
    }

    fun dismissReviewSheet() {
        localState.update { state ->
            state.copy(draft = state.draft.copy(isReviewSheetOpen = false))
        }
    }

    fun confirmBooking() {
        val snapshot = uiState.value
        val startHour = snapshot.draft.selectedStartHour ?: return
        val breakdown = snapshot.priceBreakdown ?: return
        val guestName = snapshot.draft.guestName.trim().ifEmpty { "Club Guest" }
        val course = ClubCatalog.virtualCourses.firstOrNull { it.id == snapshot.draft.selectedCourseId }
            ?: ClubCatalog.virtualCourses.first()
        val bay = snapshot.selectedBay

        localState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            val booking = BookingEntity(
                confirmationCode = "",
                bayId = bay.id,
                bayName = bay.name,
                dateKey = snapshot.draft.selectedDateKey,
                startHour = startHour,
                durationHours = snapshot.draft.durationHours,
                players = snapshot.draft.players,
                virtualCourse = course.name,
                guestName = guestName,
                guestContact = snapshot.draft.guestContact.trim(),
                rateMode = snapshot.effectiveRateMode.name,
                hoursCreditsUsed = breakdown.hoursCreditsNeeded,
                totalPrice = breakdown.totalDue,
                peakSurcharge = breakdown.peakSurcharge,
                discountAmount = breakdown.multiHourDiscount,
                status = BookingStatus.UPCOMING.name,
                isDemoReserved = false,
            )
            val result = repository.createBooking(booking)
            result.fold(
                onSuccess = { saved ->
                    localState.update { state ->
                        state.copy(
                            isSubmitting = false,
                            confirmedBooking = saved,
                            draft = state.draft.copy(
                                selectedStartHour = null,
                                isReviewSheetOpen = false,
                                rateMode = RateMode.HOURLY,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    localState.update { state ->
                        state.copy(
                            isSubmitting = false,
                            snackbarMessage = error.message ?: "Unable to complete booking.",
                        )
                    }
                },
            )
        }
    }

    fun dismissConfirmation() {
        localState.update { it.copy(confirmedBooking = null) }
    }

    fun setBookingFilter(tab: BookingFilterTab) {
        localState.update { it.copy(bookingFilter = tab) }
    }

    fun cancelBooking(booking: BookingEntity) {
        viewModelScope.launch {
            repository.cancelBooking(booking)
            val refundedNote = if (booking.hoursCreditsUsed > 0) {
                " ${booking.hoursCreditsUsed} hr credit(s) refunded."
            } else ""
            showMessage("Booking ${booking.confirmationCode} cancelled.$refundedNote")
        }
    }

    fun completeBooking(booking: BookingEntity) {
        viewModelScope.launch {
            repository.markCompleted(booking)
            showMessage("Marked ${booking.confirmationCode} as completed.")
        }
    }

    fun deleteBooking(id: Long) {
        viewModelScope.launch {
            repository.deleteBooking(id)
            showMessage("Removed from booking history.")
        }
    }

    fun rescheduleBooking(
        booking: BookingEntity,
        newDateKey: String,
        newStartHour: Int,
        newBayId: String,
        onResult: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.rescheduleBooking(booking, newDateKey, newStartHour, newBayId)
            result.fold(
                onSuccess = {
                    showMessage("Rescheduled ${booking.confirmationCode} to ${DateUtils.formatDateKey(newDateKey)} at ${DateUtils.formatHour(newStartHour)}.")
                    onResult(true)
                },
                onFailure = { e ->
                    showMessage(e.message ?: "Unable to reschedule to that slot.")
                    onResult(false)
                },
            )
        }
    }

    fun purchasePackage(pack: SessionPackage) {
        viewModelScope.launch {
            repository.purchasePack(pack)
            showMessage("Added ${pack.hours} simulated hour credits (${pack.name}).")
        }
    }

    fun resetDemoSchedule() {
        viewModelScope.launch {
            repository.resetDemoSchedule()
            localState.update { state ->
                state.copy(
                    draft = state.draft.copy(selectedStartHour = null),
                    snackbarMessage = "Demo tee-sheet schedule refreshed.",
                )
            }
        }
    }

    fun toggleDarkTheme(isCurrentlyDark: Boolean) {
        localState.update { it.copy(darkThemeOverride = !isCurrentlyDark) }
    }

    fun showMessage(message: String) {
        localState.update { it.copy(snackbarMessage = message) }
    }

    fun clearMessage() {
        localState.update { it.copy(snackbarMessage = null) }
    }
}
