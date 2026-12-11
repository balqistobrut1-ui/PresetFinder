package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PresetDao {
  @Query("SELECT * FROM saved_presets ORDER BY createdAt DESC")
  fun observeAllPresets(): Flow<List<PresetEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPreset(preset: PresetEntity): Long

  @Query("UPDATE saved_presets SET isFavorite = :isFavorite WHERE id = :id")
  suspend fun updateFavorite(id: Long, isFavorite: Boolean)

  @Query("DELETE FROM saved_presets WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("SELECT * FROM saved_presets WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): PresetEntity?
}
