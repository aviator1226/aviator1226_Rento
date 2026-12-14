package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.PaymentTransaction
import com.example.data.model.PropertyPost
import kotlinx.coroutines.flow.Flow

@Dao
interface RentalDao {
  @Query("SELECT * FROM property_posts ORDER BY updatedAt DESC")
  fun observeAllPosts(): Flow<List<PropertyPost>>

  @Query("SELECT * FROM property_posts WHERE isMine = 1 ORDER BY updatedAt DESC")
  fun observeMyPosts(): Flow<List<PropertyPost>>

  @Query("SELECT * FROM property_posts WHERE id = :id LIMIT 1")
  suspend fun getPostById(id: Long): PropertyPost?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPost(post: PropertyPost): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPosts(posts: List<PropertyPost>)

  @Update
  suspend fun updatePost(post: PropertyPost)

  @Query("DELETE FROM property_posts WHERE id = :id")
  suspend fun deletePostById(id: Long)

  @Query("SELECT * FROM payment_transactions ORDER BY createdAt DESC")
  fun observeTransactions(): Flow<List<PaymentTransaction>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTransaction(transaction: PaymentTransaction): Long
}
