package com.usj.petcare.ui

import com.usj.petcare.data.repository.CareLogRepository
import com.usj.petcare.data.repository.CareTaskRepository
import com.usj.petcare.data.repository.PetRepository
import com.usj.petcare.fakes.FakeCareLogDao
import com.usj.petcare.fakes.FakeCareTaskDao
import com.usj.petcare.fakes.FakePetDao
import com.usj.petcare.model.CareCategory
import com.usj.petcare.model.CareTask
import com.usj.petcare.model.Pet
import com.usj.petcare.model.RepeatRule
import com.usj.petcare.model.RepeatUnit
import com.usj.petcare.model.Species
import com.usj.petcare.ui.view_model.CareHistoryUiState
import com.usj.petcare.ui.view_model.CareHistoryViewModel
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CareHistoryViewModelTest {
    private val taskDao = FakeCareTaskDao()
    private val pets = PetRepository(FakePetDao())
    private val tasks = CareTaskRepository(taskDao)
    private val logs = CareLogRepository(FakeCareLogDao(taskDao), taskDao)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun emptyWhenNothingWasDone() = runTest {
        val vm = CareHistoryViewModel(pets, logs)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        assertEquals(CareHistoryUiState.Empty, vm.uiState.value)
    }

    @Test
    fun groupsCompletionsByDayNewestFirst() = runTest {
        val start = LocalDate.of(2026, 12, 1)
        val luna = pets.savePet(Pet(name = "Luna", species = Species.DOG))
        val feed = tasks.saveTask(
            CareTask(0, luna, "Feed", CareCategory.FOOD, RepeatRule(1, RepeatUnit.DAY), start, start), start
        )
        logs.completeTask(feed, start, start.atTime(8, 0))
        logs.completeTask(feed, start.plusDays(1), start.plusDays(1).atTime(8, 0))
        logs.completeTask(feed, start.plusDays(1), start.plusDays(1).atTime(20, 0)) // not due again: ignored

        val vm = CareHistoryViewModel(pets, logs)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        val days = (vm.uiState.value as CareHistoryUiState.Content).days
        assertEquals(listOf(start.plusDays(1), start), days.map { it.date })
        assertEquals(listOf(1, 1), days.map { it.entries.size })
        assertEquals("Luna", days.first().entries.single().petName)
    }
}
