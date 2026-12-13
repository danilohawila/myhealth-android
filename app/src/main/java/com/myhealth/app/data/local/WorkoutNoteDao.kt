package com.myhealth.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutNoteDao {
    @Query("SELECT * FROM workout_notes ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<WorkoutNoteEntity>>

    @Query("SELECT * FROM workout_notes WHERE dateIso >= :fromDateIso ORDER BY dateIso DESC")
    suspend fun getFromDate(fromDateIso: String): List<WorkoutNoteEntity>

    @Upsert
    suspend fun upsert(note: WorkoutNoteEntity)

    @Query("DELETE FROM workout_notes WHERE dateIso = :dateIso")
    suspend fun deleteByDate(dateIso: String)
}
