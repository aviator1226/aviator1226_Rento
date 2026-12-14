package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
  tableName = "post_comments",
  foreignKeys = [
    ForeignKey(
      entity = PropertyPost::class,
      parentColumns = ["id"],
      childColumns = ["postId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [
    Index(value = ["postId", "createdAt"]),
  ],
)
data class PostComment(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val postId: Long,
  val authorName: String,
  val text: String,
  val createdAt: Long = System.currentTimeMillis(),
)
