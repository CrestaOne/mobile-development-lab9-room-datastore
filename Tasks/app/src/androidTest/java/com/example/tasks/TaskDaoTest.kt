package com.example.tasks

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.tasks.data.TaskDao
import com.example.tasks.data.TaskEntity
import com.example.tasks.data.TasksDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskDaoTest {

    private lateinit var database: TasksDatabase
    private lateinit var taskDao: TaskDao
    private val day = 20_480L

    @Before
    fun createDb() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TasksDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        taskDao = database.taskDao()
    }

    @After
    fun closeDb() {
        database.close()
    }

    private fun entity(
        title: String,
        timeMinutes: Int,
        epochDay: Long = day,
        id: Long = 0L
    ) = TaskEntity(
        id = id,
        title = title,
        description = "Описание: $title",
        dateEpochDay = epochDay,
        timeMinutes = timeMinutes
    )

    @Test
    fun daoInsert_generatesIdAndStoresAllFields() = runBlocking {
        val id = taskDao.insert(entity("Встреча", 10 * 60 + 30))

        assertTrue(id > 0L)
        assertEquals(
            entity("Встреча", 10 * 60 + 30, id = id),
            taskDao.getTask(id)
        )
    }

    @Test
    fun daoGetTask_returnsNullForMissingId() = runBlocking {
        assertNull(taskDao.getTask(999L))
    }

    @Test
    fun daoObserveTasksForDate_filtersByDayAndSortsByTime() = runBlocking {
        taskDao.insert(entity("Вечер", 18 * 60))
        taskDao.insert(entity("Другой день", 9 * 60, epochDay = day + 1))
        taskDao.insert(entity("Утро", 9 * 60))

        val tasks = taskDao.observeTasksForDate(day).first()

        assertEquals(listOf("Утро", "Вечер"), tasks.map { it.title })
        assertTrue(tasks.all { it.dateEpochDay == day })
    }

    @Test
    fun daoObserveTasksForDate_emitsUpdatedListAfterInsert() = runBlocking {
        assertTrue(taskDao.observeTasksForDate(day).first().isEmpty())

        taskDao.insert(entity("Задача", 12 * 60))

        val afterInsert = taskDao.observeTasksForDate(day).first()
        assertEquals(listOf("Задача"), afterInsert.map { it.title })
    }

    @Test
    fun daoUpdate_changesTaskFields() = runBlocking {
        val id = taskDao.insert(entity("Старое название", 8 * 60))
        val changed = entity("Новое название", 11 * 60 + 45, id = id)

        taskDao.update(changed)

        assertEquals(changed, taskDao.getTask(id))
    }

    @Test
    fun daoDelete_removesTaskFromDatabase() = runBlocking {
        val id = taskDao.insert(entity("Удаляемая задача", 13 * 60))
        assertNotNull(taskDao.getTask(id))

        taskDao.delete(taskDao.getTask(id)!!)

        assertNull(taskDao.getTask(id))
        assertTrue(taskDao.observeTasksForDate(day).first().isEmpty())
    }

    @Test
    fun daoObserveTask_emitsChangesAndThenNullAfterDelete() = runBlocking {
        val id = taskDao.insert(entity("Первая версия", 10 * 60))
        assertEquals("Первая версия", taskDao.observeTask(id).first()?.title)

        taskDao.update(entity("Обновлённая версия", 15 * 60, id = id))
        assertEquals("Обновлённая версия", taskDao.observeTask(id).first()?.title)

        taskDao.delete(taskDao.getTask(id)!!)
        assertNull(taskDao.observeTask(id).first())
    }
}
