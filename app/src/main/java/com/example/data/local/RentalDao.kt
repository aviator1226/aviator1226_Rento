package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.PaymentTransaction
import com.example.data.model.PostComment
import com.example.data.model.PropertyPost
import kotlinx.coroutines.flow.Flow

@Dao
interface RentalDao {
  @Query("SELECT * FROM property_posts ORDER BY updatedAt DESC")
  fun observeAllPosts(): Flow<List<PropertyPost>>

  @Query("SELECT * FROM property_posts WHERE isMine = 1 ORDER BY updatedAt DESC")
  fun observeMyPosts(): Flow<List<PropertyPost>>

  @Query("SELECT * FROM property_posts WHERE id = :id LIMIT 1")
  fun observePostById(id: Long): Flow<PropertyPost?>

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

  @Query("UPDATE property_posts SET viewsCount = viewsCount + 1 WHERE id = :postId")
  suspend fun incrementViews(postId: Long)

  @Query("UPDATE property_posts SET isLiked = :liked, likesCount = MAX(0, likesCount + :delta) WHERE id = :postId")
  suspend fun updateLikeState(postId: Long, liked: Boolean, delta: Int)

  @Query("SELECT * FROM post_comments WHERE postId = :postId ORDER BY createdAt DESC")
  fun observeCommentsForPost(postId: Long): Flow<List<PostComment>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertComment(comment: PostComment): Long

  @Query("UPDATE property_posts SET commentsCount = commentsCount + 1 WHERE id = :postId")
  suspend fun incrementCommentsCount(postId: Long)

  @Transaction
  suspend fun addCommentAndIncrementCount(comment: PostComment): Long {
    val insertedId = insertComment(comment)
    incrementCommentsCount(comment.postId)
    return insertedId
  }

  @Query("SELECT * FROM payment_transactions ORDER BY createdAt DESC")
  fun observeTransactions(): Flow<List<PaymentTransaction>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTransaction(transaction: PaymentTransaction): Long
}
