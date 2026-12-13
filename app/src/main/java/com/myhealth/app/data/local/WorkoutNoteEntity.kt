package com.myhealth.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_notes")
data class WorkoutNoteEntity(
    @PrimaryKey
    val dateIso: String,
    val content: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)
