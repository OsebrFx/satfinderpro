package com.example.satfinderpro.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.satfinderpro.data.entity.AlignmentHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface AlignmentHistoryDao {
    @Insert
    suspend fun insert(history: AlignmentHistory): Long

    @Delete
    suspend fun delete(history: AlignmentHistory)

    @Query("SELECT * FROM alignment_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<AlignmentHistory>>

    @Query("DELETE FROM alignment_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM alignment_history")
    suspend fun clearAll()
}
