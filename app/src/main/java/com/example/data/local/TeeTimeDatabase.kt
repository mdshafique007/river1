package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BookingEntity
import com.example.data.model.PassWalletEntity

@Database(
    entities = [BookingEntity::class, PassWalletEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class TeeTimeDatabase : RoomDatabase() {
    abstract fun teeTimeDao(): TeeTimeDao

    companion object {
        @Volatile
        private var INSTANCE: TeeTimeDatabase? = null

        fun getInstance(context: Context): TeeTimeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TeeTimeDatabase::class.java,
                    "teetime_sim.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
