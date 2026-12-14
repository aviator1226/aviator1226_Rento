package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.PaymentTransaction
import com.example.data.model.PostComment
import com.example.data.model.PropertyPost

@Database(
  entities = [PropertyPost::class, PaymentTransaction::class, PostComment::class],
  version = 3,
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

    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE `property_posts` ADD COLUMN `viewsCount` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE `property_posts` ADD COLUMN `likesCount` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE `property_posts` ADD COLUMN `isLiked` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE `property_posts` ADD COLUMN `commentsCount` INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "CREATE TABLE IF NOT EXISTS `post_comments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `postId` INTEGER NOT NULL, `authorName` TEXT NOT NULL, `text` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`postId`) REFERENCES `property_posts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_post_comments_postId_createdAt` ON `post_comments` (`postId`, `createdAt`)"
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
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
              .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
