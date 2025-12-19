package com.measureapp.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "measurements",
    foreignKeys = [
        ForeignKey(
            entity = Measure::class,
            parentColumns = ["id"],
            childColumns = ["measureId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Measurement(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val measureId: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val imagePath: String? = null,
    val values: Map<String, Float> = emptyMap(), // Key-value pairs for different measurements
    val isFollowUp: Boolean = false // For room measurements, indicates if this is the 10-min follow-up
)


