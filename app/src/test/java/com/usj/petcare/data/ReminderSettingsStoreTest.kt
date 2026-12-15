package com.usj.petcare.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.usj.petcare.data.settings.DataStoreReminderSettings
import com.usj.petcare.model.ReminderSettings
import java.io.File
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Uses a real Preferences DataStore file, so "kept after a restart" is actually tested. */
class ReminderSettingsStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "settings.preferences_pb") }

    /** Opens the store, runs [block], then closes it, like one launch of the app. */
    private fun <T> launchApp(block: suspend (DataStoreReminderSettings) -> T): T {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val store = DataStoreReminderSettings(PreferenceDataStoreFactory.create(scope = scope) { file })
            return runBlocking { block(store) }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun firstLaunchUsesTheDefaults() {
        assertEquals(ReminderSettings(enabled = true, defaultTime = LocalTime.of(9, 0)), launchApp { it.current() })
    }

    @Test
    fun choicesAreKeptAfterARestart() {
        launchApp {
            it.setEnabled(false)
            it.setDefaultTime(LocalTime.of(19, 45))
        }
        assertEquals(ReminderSettings(enabled = false, defaultTime = LocalTime.of(19, 45)), launchApp { it.current() })
    }

    @Test
    fun aDamagedFileFallsBackToTheDefaultsInsteadOfCrashing() {
        file.writeBytes(byteArrayOf(0x13, 0x37, 0x00, 0x7F, 0x42))
        assertEquals(ReminderSettings(), launchApp { it.current() })
    }
}
