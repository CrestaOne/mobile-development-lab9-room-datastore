package com.example.tasks.data

import com.example.tasks.model.TaskItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

interface TaskRepository {
    fun observeTasksForDate(dateEpochDay: Long): Flow<List<TaskItem>>
    fun observeTask(id: Long): Flow<TaskItem?>
    suspend fun getTask(id: Long): TaskItem?
    suspend fun insertTask(task: TaskItem): Long
    suspend fun updateTask(task: TaskItem)
    suspend fun deleteTask(task: TaskItem)
}

class OfflineTaskRepository(private val taskDao: TaskDao) : TaskRepository {
    override fun observeTasksForDate(dateEpochDay: Long): Flow<List<TaskItem>> =
        taskDao.observeTasksForDate(dateEpochDay).map { entities -> entities.map { it.toDomain() } }

    override fun observeTask(id: Long): Flow<TaskItem?> =
        taskDao.observeTask(id).map { it?.toDomain() }

    override suspend fun getTask(id: Long): TaskItem? = taskDao.getTask(id)?.toDomain()

    override suspend fun insertTask(task: TaskItem): Long = taskDao.insert(task.toEntity())

    override suspend fun updateTask(task: TaskItem) = taskDao.update(task.toEntity())

    override suspend fun deleteTask(task: TaskItem) = taskDao.delete(task.toEntity())
}

private fun TaskEntity.toDomain() = TaskItem(
    id = id,
    title = title,
    description = description,
    date = LocalDate.ofEpochDay(dateEpochDay),
    timeMinutes = timeMinutes
)

private fun TaskItem.toEntity() = TaskEntity(
    id = id,
    title = title,
    description = description,
    dateEpochDay = date.toEpochDay(),
    timeMinutes = timeMinutes
)
