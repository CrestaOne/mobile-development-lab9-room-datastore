package com.example.tasks.fake

import com.example.tasks.data.TaskRepository
import com.example.tasks.model.TaskItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeTaskRepository(initial: List<TaskItem> = emptyList()) : TaskRepository {
    val tasks = MutableStateFlow(initial)
    val inserted = mutableListOf<TaskItem>()
    val updated = mutableListOf<TaskItem>()
    val deleted = mutableListOf<TaskItem>()
    var failInsert: Boolean = false

    override fun observeTasksForDate(dateEpochDay: Long): Flow<List<TaskItem>> =
        tasks.map { list -> list.filter { it.date.toEpochDay() == dateEpochDay } }

    override fun observeTask(id: Long): Flow<TaskItem?> =
        tasks.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getTask(id: Long): TaskItem? = tasks.value.firstOrNull { it.id == id }

    override suspend fun insertTask(task: TaskItem): Long {
        if (failInsert) throw IllegalStateException("Тестовая ошибка базы данных")
        val id = if (task.id != 0L) task.id else (tasks.value.maxOfOrNull { it.id } ?: 0L) + 1L
        val saved = task.copy(id = id)
        inserted += saved
        tasks.value = tasks.value + saved
        return id
    }

    override suspend fun updateTask(task: TaskItem) {
        updated += task
        tasks.value = tasks.value.map { if (it.id == task.id) task else it }
    }

    override suspend fun deleteTask(task: TaskItem) {
        deleted += task
        tasks.value = tasks.value.filterNot { it.id == task.id }
    }
}
