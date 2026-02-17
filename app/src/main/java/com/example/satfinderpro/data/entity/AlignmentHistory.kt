package com.example.satfinderpro.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alignment_history")
data class AlignmentHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val satelliteName: String,
    val longitude: Double,
    val latitude: Double,
    val altitude: Double,
    val azimuth: Double,
    val elevation: Double,
    val polarization: Double,
    val timestamp: Long = System.currentTimeMillis()
)
