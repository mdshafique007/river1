package com.example.data.local

import com.example.data.model.BookingEntity
import com.example.data.model.BookingStatus
import com.example.data.model.ClubCatalog
import com.example.data.model.DateUtils
import com.example.data.model.PassWalletEntity
import com.example.data.model.SessionPackage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.random.Random

class TeeTimeRepository(private val dao: TeeTimeDao) {
    val userBookings: Flow<List<BookingEntity>> = dao.observeUserBookings()
    val activeReservations: Flow<List<BookingEntity>> = dao.observeActiveReservations()
    val wallet: Flow<PassWalletEntity> = dao.observeWallet().map { it ?: PassWalletEntity() }

    suspend fun ensureSeeded() {
        if (dao.getWallet() == null) {
            dao.upsertWallet(
                PassWalletEntity(
                    id = 1,
                    remainingHours = 0,
                    totalPurchasedHours = 0,
                    lastPackName = "No active pass",
                )
            )
        }
        if (dao.countDemoReservations() == 0) {
            seedDemoSchedule()
        }
    }

    suspend fun resetDemoSchedule() {
        dao.clearDemoReservations()
        seedDemoSchedule()
    }

    private suspend fun seedDemoSchedule() {
        val d0 = DateUtils.dayOffsetKey(0)
        val d1 = DateUtils.dayOffsetKey(1)
        val d2 = DateUtils.dayOffsetKey(2)
        val d3 = DateUtils.dayOffsetKey(3)
        val samples = listOf(
            // Today
            demoReservation("bay_trackman", d0, 9, 2),
            demoReservation("bay_trackman", d0, 13, 1),
            demoReservation("bay_trackman", d0, 18, 2),
            demoReservation("bay_executive", d0, 10, 1),
            demoReservation("bay_executive", d0, 15, 2),
            demoReservation("bay_group", d0, 12, 2),
            demoReservation("bay_group", d0, 19, 2),
            // Tomorrow
            demoReservation("bay_trackman", d1, 10, 1),
            demoReservation("bay_trackman", d1, 17, 2),
            demoReservation("bay_executive", d1, 11, 2),
            demoReservation("bay_group", d1, 14, 2),
            // Day 2 & 3
            demoReservation("bay_trackman", d2, 12, 2),
            demoReservation("bay_executive", d2, 18, 1),
            demoReservation("bay_group", d3, 16, 2),
        )
        dao.insertAllBookings(samples)
    }

    private fun demoReservation(bayId: String, dateKey: String, startHour: Int, duration: Int): BookingEntity {
        val bay = ClubCatalog.bayById(bayId)
        return BookingEntity(
            confirmationCode = "SIM-CLUB",
            bayId = bay.id,
            bayName = bay.name,
            dateKey = dateKey,
            startHour = startHour,
            durationHours = duration,
            players = 2,
            virtualCourse = "Club Member Reservation",
            guestName = "Reserved",
            guestContact = "",
            rateMode = "HOURLY",
            hoursCreditsUsed = 0,
            totalPrice = 0.0,
            peakSurcharge = 0.0,
            discountAmount = 0.0,
            status = BookingStatus.UPCOMING.name,
            isDemoReserved = true,
        )
    }

    suspend fun createBooking(booking: BookingEntity): Result<BookingEntity> {
        val existing = dao.getActiveReservationsForDate(booking.dateKey)
        val hasConflict = existing.any { res ->
            res.bayId == booking.bayId &&
                (booking.startHour until booking.startHour + booking.durationHours).any { h ->
                    res.occupiesHour(h)
                }
        }
        if (hasConflict) {
            return Result.failure(IllegalStateException("One or more selected hours are no longer available."))
        }

        if (booking.hoursCreditsUsed > 0) {
            val currentWallet = dao.getWallet() ?: PassWalletEntity()
            if (currentWallet.remainingHours < booking.hoursCreditsUsed) {
                return Result.failure(IllegalStateException("Not enough hour credits in your pass wallet."))
            }
            dao.upsertWallet(
                currentWallet.copy(
                    remainingHours = currentWallet.remainingHours - booking.hoursCreditsUsed,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }

        val code = booking.confirmationCode.ifBlank { generateConfirmationCode() }
        val toSave = booking.copy(confirmationCode = code)
        val id = dao.insertBooking(toSave)
        return Result.success(toSave.copy(id = id))
    }

    suspend fun rescheduleBooking(
        booking: BookingEntity,
        newDateKey: String,
        newStartHour: Int,
        newBayId: String,
    ): Result<BookingEntity> {
        val existing = dao.getActiveReservationsForDate(newDateKey)
        val hasConflict = existing.any { res ->
            res.id != booking.id &&
                res.bayId == newBayId &&
                (newStartHour until newStartHour + booking.durationHours).any { h ->
                    res.occupiesHour(h)
                }
        }
        if (hasConflict) {
            return Result.failure(IllegalStateException("That time slot overlaps with an existing reservation."))
        }
        val bay = ClubCatalog.bayById(newBayId)
        val updated = booking.copy(
            dateKey = newDateKey,
            startHour = newStartHour,
            bayId = bay.id,
            bayName = bay.name,
        )
        dao.updateBooking(updated)
        return Result.success(updated)
    }

    suspend fun cancelBooking(booking: BookingEntity) {
        if (booking.status != BookingStatus.UPCOMING.name) return
        dao.updateBookingStatus(booking.id, BookingStatus.CANCELLED.name)
        if (booking.hoursCreditsUsed > 0) {
            val currentWallet = dao.getWallet() ?: PassWalletEntity()
            dao.upsertWallet(
                currentWallet.copy(
                    remainingHours = currentWallet.remainingHours + booking.hoursCreditsUsed,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun markCompleted(booking: BookingEntity) {
        dao.updateBookingStatus(booking.id, BookingStatus.COMPLETED.name)
    }

    suspend fun deleteBooking(id: Long) {
        dao.deleteBookingById(id)
    }

    suspend fun purchasePack(pack: SessionPackage) {
        val currentWallet = dao.getWallet() ?: PassWalletEntity()
        dao.upsertWallet(
            currentWallet.copy(
                remainingHours = currentWallet.remainingHours + pack.hours,
                totalPurchasedHours = currentWallet.totalPurchasedHours + pack.hours,
                lastPackName = pack.name,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    private fun generateConfirmationCode(): String {
        val num = Random.nextInt(1000, 9999)
        return "TT-$num"
    }
}
