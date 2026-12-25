package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.BookingEntity
import com.example.data.model.PassWalletEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TeeTimeDao {
    @Query("SELECT * FROM bookings WHERE isDemoReserved = 0 ORDER BY dateKey ASC, startHour ASC")
    fun observeUserBookings(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE status = 'UPCOMING' ORDER BY dateKey ASC, startHour ASC")
    fun observeActiveReservations(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE status = 'UPCOMING' AND dateKey = :dateKey")
    suspend fun getActiveReservationsForDate(dateKey: String): List<BookingEntity>

    @Query("SELECT COUNT(*) FROM bookings WHERE isDemoReserved = 1")
    suspend fun countDemoReservations(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: BookingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllBookings(bookings: List<BookingEntity>)

    @Update
    suspend fun updateBooking(booking: BookingEntity)

    @Query("UPDATE bookings SET status = :status WHERE id = :id")
    suspend fun updateBookingStatus(id: Long, status: String)

    @Query("DELETE FROM bookings WHERE id = :id")
    suspend fun deleteBookingById(id: Long)

    @Query("DELETE FROM bookings WHERE isDemoReserved = 1")
    suspend fun clearDemoReservations()

    @Query("SELECT * FROM pass_wallet WHERE id = 1")
    fun observeWallet(): Flow<PassWalletEntity?>

    @Query("SELECT * FROM pass_wallet WHERE id = 1")
    suspend fun getWallet(): PassWalletEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallet(wallet: PassWalletEntity)
}
