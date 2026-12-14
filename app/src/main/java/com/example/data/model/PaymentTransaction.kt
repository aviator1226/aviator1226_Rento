package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "payment_transactions")
data class PaymentTransaction(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val transactionRef: String,
  val postId: Long,
  val propertyTitle: String,
  val city: String,
  val area: String,
  val currencyCode: String,
  val currencySymbol: String,
  val amount: Double,
  val paymentMethod: String,
  val maskedAccount: String,
  val status: String,
  val payerName: String,
  val createdAt: Long = System.currentTimeMillis(),
)
