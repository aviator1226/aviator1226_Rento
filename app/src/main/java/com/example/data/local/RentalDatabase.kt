package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.PaymentTransaction
import com.example.data.model.PropertyPost

@Database(
  entities = [PropertyPost::class, PaymentTransaction::class],
  version = 2,
  exportSchema = false,
)
abstract class RentalDatabase : RoomDatabase() {
  abstract fun rentalDao(): RentalDao

  companion object {
    @Volatile private var INSTANCE: RentalDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_property_posts_updatedAt` ON `property_posts` (`updatedAt`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_property_posts_isMine_updatedAt` ON `property_posts` (`isMine`, `updatedAt`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_property_posts_city` ON `property_posts` (`city`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_property_posts_country` ON `property_posts` (`country`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_property_posts_propertyType` ON `property_posts` (`propertyType`)"
          )
        }
      }

    fun getInstance(context: Context): RentalDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                RentalDatabase::class.java,
                "rental_home_db",
              )
              .addMigrations(MIGRATION_1_2)
              .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
