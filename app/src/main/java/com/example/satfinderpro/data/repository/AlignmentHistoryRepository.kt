package com.example.satfinderpro.data.repository

import android.content.Context
import com.example.satfinderpro.data.database.AppDatabase
import com.example.satfinderpro.data.entity.AlignmentHistory
import kotlinx.coroutines.flow.Flow

class AlignmentHistoryRepository(context: Context) {
    private val historyDao = AppDatabase.getDatabase(context).alignmentHistoryDao()

    suspend fun saveAlignment(history: AlignmentHistory): Long {
        return historyDao.insert(history)
    }

    fun getAllHistory(): Flow<List<AlignmentHistory>> {
        return historyDao.getAllHistory()
    }

    suspend fun deleteAlignment(history: AlignmentHistory) {
        historyDao.delete(history)
    }

    suspend fun deleteAlignmentById(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearAll() {
        historyDao.clearAll()
    }
}
