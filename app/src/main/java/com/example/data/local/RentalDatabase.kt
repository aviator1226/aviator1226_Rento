package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.PaymentTransaction
import com.example.data.model.PropertyPost

@Database(
  entities = [PropertyPost::class, PaymentTransaction::class],
  version = 1,
  exportSchema = false,
)
abstract class RentalDatabase : RoomDatabase() {
  abstract fun rentalDao(): RentalDao

  companion object {
    @Volatile private var INSTANCE: RentalDatabase? = null

    fun getInstance(context: Context): RentalDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                RentalDatabase::class.java,
                "rental_home_db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
