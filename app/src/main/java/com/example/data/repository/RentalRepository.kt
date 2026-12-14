package com.example.data.repository

import com.example.data.local.RentalDao
import com.example.data.model.PaymentTransaction
import com.example.data.model.PostComment
import com.example.data.model.PropertyPost
import kotlinx.coroutines.flow.Flow

class RentalRepository(private val dao: RentalDao) {
  val allPosts: Flow<List<PropertyPost>> = dao.observeAllPosts()
  val myPosts: Flow<List<PropertyPost>> = dao.observeMyPosts()
  val transactions: Flow<List<PaymentTransaction>> = dao.observeTransactions()

  fun observePostById(id: Long): Flow<PropertyPost?> = dao.observePostById(id)

  fun observeCommentsForPost(postId: Long): Flow<List<PostComment>> =
    dao.observeCommentsForPost(postId)

  suspend fun getPostById(id: Long): PropertyPost? = dao.getPostById(id)

  suspend fun savePost(post: PropertyPost): Long {
    val now = System.currentTimeMillis()
    return if (post.id == 0L) {
      dao.insertPost(post.copy(createdAt = now, updatedAt = now))
    } else {
      dao.updatePost(post.copy(updatedAt = now))
      post.id
    }
  }

  suspend fun deletePost(id: Long) = dao.deletePostById(id)

  suspend fun incrementViews(postId: Long) = dao.incrementViews(postId)

  suspend fun toggleLike(postId: Long, currentlyLiked: Boolean) {
    val nextLiked = !currentlyLiked
    val delta = if (nextLiked) 1 else -1
    dao.updateLikeState(postId = postId, liked = nextLiked, delta = delta)
  }

  suspend fun addComment(postId: Long, authorName: String, text: String): Long? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    return dao.addCommentAndIncrementCount(
      PostComment(
        postId = postId,
        authorName = authorName.ifBlank { "Rento User" },
        text = trimmed,
        createdAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun insertDemoPosts(posts: List<PropertyPost>) {
    dao.insertPosts(posts)
  }

  suspend fun saveTransaction(transaction: PaymentTransaction): Long {
    return dao.insertTransaction(transaction)
  }
}
