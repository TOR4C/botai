package com.companionai.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AudioCacheDao {
    @Query("SELECT * FROM audio_cache WHERE personaId = :personaId ORDER BY triggerType ASC")
    fun observeForPersona(personaId: String): Flow<List<AudioCacheEntity>>

    @Query("SELECT * FROM audio_cache WHERE personaId = :personaId AND triggerType = :triggerType")
    suspend fun getByTrigger(personaId: String, triggerType: String): List<AudioCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AudioCacheEntity): Long

    @Delete
    suspend fun delete(item: AudioCacheEntity)
}
