package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_presets")
data class PresetEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val creatorHandle: String,
  val sourceTikTokUrl: String,
  val presetUrl: String,
  val linkType: String,
  val localFilePath: String?,
  val fileName: String?,
  val fileSizeBytes: Long,
  val xmlSummary: String,
  val xmlSnippet: String,
  val thumbnailUrl: String?,
  val isFavorite: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)
