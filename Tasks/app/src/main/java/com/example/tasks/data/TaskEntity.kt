package com.example.tasks.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Строка таблицы tasks. Дата хранится как epochDay, время — как минуты от полуночи. */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val description: String,
    val dateEpochDay: Long,
    val timeMinutes: Int
)
