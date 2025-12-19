package com.measureapp.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MeasureDao {
    @Query("SELECT * FROM measures WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun getMeasuresByProject(projectId: Long): Flow<List<Measure>>

    @Query("SELECT * FROM measures WHERE id = :id")
    suspend fun getMeasureById(id: Long): Measure?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasure(measure: Measure): Long

    @Update
    suspend fun updateMeasure(measure: Measure)

    @Delete
    suspend fun deleteMeasure(measure: Measure)
}


