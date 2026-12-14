package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PromptDao {
  @Query(
    """
    SELECT * FROM prompt_history
    ORDER BY is_pinned DESC, updated_at_epoch_ms DESC
    """
  )
  fun observeAll(): Flow<List<PromptEntity>>

  @Query("SELECT * FROM prompt_history WHERE id = :id LIMIT 1")
  fun observeById(id: Long): Flow<PromptEntity?>

  @Query("SELECT * FROM prompt_history WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): PromptEntity?

  @Query("SELECT * FROM prompt_history ORDER BY updated_at_epoch_ms DESC")
  suspend fun getAllOnce(): List<PromptEntity>

  @Query(
    """
    SELECT * FROM prompt_history
    WHERE idea_title = :ideaTitle
      AND platform = :platform
      AND master_prompt = :masterPrompt
    LIMIT 1
    """
  )
  suspend fun findExactDuplicate(
    ideaTitle: String,
    platform: String,
    masterPrompt: String,
  ): PromptEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: PromptEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entities: List<PromptEntity>): List<Long>

  @Update suspend fun update(entity: PromptEntity)

  @Query(
    "UPDATE prompt_history SET is_pinned = :isPinned, updated_at_epoch_ms = :updatedAtEpochMs WHERE id = :id"
  )
  suspend fun updatePinned(id: Long, isPinned: Boolean, updatedAtEpochMs: Long)

  @Query("DELETE FROM prompt_history WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM prompt_history WHERE is_seed_example = 1")
  suspend fun deleteSeedExamples()

  @Query("DELETE FROM prompt_history")
  suspend fun deleteAll()

  @Query("SELECT COUNT(*) FROM prompt_history")
  suspend fun countAll(): Int
}
