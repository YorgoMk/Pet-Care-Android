package com.usj.petcare.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.usj.petcare.data.local.AppDatabase
import com.usj.petcare.data.reminders.TaskReminderSync
import com.usj.petcare.data.reminders.WorkManagerReminderScheduler
import com.usj.petcare.data.remote.DogApiClient
import com.usj.petcare.data.repository.BreedRepository
import com.usj.petcare.data.repository.CareLogRepository
import com.usj.petcare.data.repository.CareTaskRepository
import com.usj.petcare.data.repository.PetRepository
import com.usj.petcare.data.settings.DataStoreReminderSettings
import com.usj.petcare.data.settings.ReminderSettingsStore

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class AppContainer(context: Context) {
    private val database: AppDatabase by lazy {
        AppDatabase.getDatabase(context)
    }

    val petRepository: PetRepository by lazy {
        PetRepository(database.petDao())
    }

    val reminderSettings: ReminderSettingsStore by lazy {
        DataStoreReminderSettings(context.applicationContext.settingsDataStore)
    }

    val reminderSync: TaskReminderSync by lazy {
        TaskReminderSync(
            database.careTaskDao(),
            WorkManagerReminderScheduler(context),
            remindersEnabled = { reminderSettings.current().enabled }
        )
    }

    val careTaskRepository: CareTaskRepository by lazy {
        CareTaskRepository(database.careTaskDao(), reminderSync, database.careLogDao())
    }

    val careLogRepository: CareLogRepository by lazy {
        CareLogRepository(database.careLogDao(), database.careTaskDao(), reminders = reminderSync)
    }

    val breedRepository: BreedRepository by lazy {
        BreedRepository(DogApiClient.service)
    }
}
