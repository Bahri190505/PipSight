package com.pipsight.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [Trade::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class PipSightDatabase : RoomDatabase() {
    abstract fun tradeDao(): TradeDao

    companion object {
        @Volatile private var instance: PipSightDatabase? = null

        fun get(context: Context): PipSightDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PipSightDatabase::class.java,
                    "pipsight.db"
                ).build().also { instance = it }
            }
    }
}
