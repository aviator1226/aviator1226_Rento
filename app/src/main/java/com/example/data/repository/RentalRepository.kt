package com.example.data.repository

import com.example.data.local.RentalDao
import com.example.data.model.PaymentTransaction
import com.example.data.model.PropertyPost
import kotlinx.coroutines.flow.Flow

class RentalRepository(private val dao: RentalDao) {
  val allPosts: Flow<List<PropertyPost>> = dao.observeAllPosts()
  val myPosts: Flow<List<PropertyPost>> = dao.observeMyPosts()
  val transactions: Flow<List<PaymentTransaction>> = dao.observeTransactions()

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

  suspend fun insertDemoPosts(posts: List<PropertyPost>) {
    dao.insertPosts(posts)
  }

  suspend fun saveTransaction(transaction: PaymentTransaction): Long {
    return dao.insertTransaction(transaction)
  }
}
