package com.measureapp.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "measures",
    foreignKeys = [
        ForeignKey(
            entity = Project::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Measure(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val projectId: Long,
    val name: String,
    val measureType: MeasureType,
    val createdAt: Long = System.currentTimeMillis(),
    val reminderScheduled: Boolean = false
)

enum class MeasureType {
    WATER_CONSUMPTION,
    ROOM_HUMIDITY_TEMP
}


