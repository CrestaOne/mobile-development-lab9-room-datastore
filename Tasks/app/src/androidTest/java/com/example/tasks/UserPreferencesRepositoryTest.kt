package com.example.tasks

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.tasks.data.UserPreferencesRepository
import com.example.tasks.model.TaskSortMode
import com.example.tasks.model.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class UserPreferencesRepositoryTest {

    private lateinit var scope: CoroutineScope
    private lateinit var file: File
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: UserPreferencesRepository

    @Before
    fun createDataStore() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        file = File(context.cacheDir, "task_settings_${UUID.randomUUID()}.preferences_pb")
        dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file }
        )
        repository = UserPreferencesRepository(dataStore)
    }

    @After
    fun closeDataStore() {
        scope.cancel()
        file.delete()
    }

    @Test
    fun defaults_haveNoSelectedDateAndDateAscendingSort() = runBlocking {
        val settings = repository.settings.first()

        assertNull(settings.selectedDateEpochDay)
        assertEquals(TaskSortMode.DATE_ASC, settings.sortMode)
    }

    @Test
    fun setSelectedDate_isStoredInDataStore() = runBlocking {
        repository.setSelectedDate(20_480L)

        assertEquals(20_480L, repository.settings.first().selectedDateEpochDay)
        val anotherRepository = UserPreferencesRepository(dataStore)
        assertEquals(20_480L, anotherRepository.settings.first().selectedDateEpochDay)
    }

    @Test
    fun setSortMode_dateDescendingIsPersisted() = runBlocking {
        repository.setSortMode(TaskSortMode.DATE_DESC)

        val anotherRepository = UserPreferencesRepository(dataStore)
        assertEquals(TaskSortMode.DATE_DESC, anotherRepository.settings.first().sortMode)
    }

    @Test
    fun setSortMode_titleAscendingIsPersisted() = runBlocking {
        repository.setSortMode(TaskSortMode.TITLE_ASC)

        assertEquals(TaskSortMode.TITLE_ASC, repository.settings.first().sortMode)
    }

    @Test
    fun dateAndSortMode_areStoredTogether() = runBlocking {
        repository.setSelectedDate(20_500L)
        repository.setSortMode(TaskSortMode.DATE_DESC)

        val anotherRepository = UserPreferencesRepository(dataStore)
        assertEquals(
            UserSettings(20_500L, TaskSortMode.DATE_DESC),
            anotherRepository.settings.first()
        )
    }

    @Test
    fun unknownStoredSortMode_fallsBackToDateAscending() = runBlocking {
        dataStore.edit { preferences ->
            preferences[stringPreferencesKey("sort_mode")] = "UNKNOWN_MODE"
        }

        assertEquals(TaskSortMode.DATE_ASC, repository.settings.first().sortMode)
    }
}
