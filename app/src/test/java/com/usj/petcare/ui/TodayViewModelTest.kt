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
import com.usj.petcare.ui.view_model.TodayMessage
import com.usj.petcare.ui.view_model.TodayUiState
import com.usj.petcare.ui.view_model.TodayViewModel
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModelTest {
    private val taskDao = FakeCareTaskDao()
    private val pets = PetRepository(FakePetDao())
    private val tasks = CareTaskRepository(taskDao)
    private val logs = CareLogRepository(FakeCareLogDao(taskDao), taskDao)
    private val today = LocalDate.of(2026, 12, 6)
    private val now = today.atTime(18, 0)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): TodayViewModel {
        val vm = TodayViewModel(pets, tasks, logs) { now }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        return vm
    }

    private fun TodayViewModel.content() = uiState.value as TodayUiState.Content

    private suspend fun task(petId: Long, title: String, start: LocalDate, rule: RepeatRule = RepeatRule(1, RepeatUnit.DAY)) =
        tasks.saveTask(CareTask(0, petId, title, CareCategory.FOOD, rule, start, start), today)

    @Test
    fun showsOverdueThenTodayAndHidesFutureTasks() = runTest {
        val luna = pets.savePet(Pet(name = "Luna", species = Species.DOG))
        val milo = pets.savePet(Pet(name = "Milo", species = Species.CAT))
        task(milo, "Dinner", today)
        task(luna, "Vet", today.plusDays(3))
        val flea = task(luna, "Flea drops", LocalDate.of(2026, 11, 1), RepeatRule(1, RepeatUnit.MONTH))
        taskDao.forceNextDue(flea, LocalDate.of(2026, 12, 1).toEpochDay())

        val due = viewModel().content().due

        assertEquals(listOf("Flea drops", "Dinner"), due.map { it.task.title })
        assertEquals(listOf("Luna", "Milo"), due.map { it.petName })
        assertEquals(listOf(true, false), due.map { it.isOverdue })
    }

    @Test
    fun completingMovesTheTaskToDoneTodayAndOffersUndo() = runTest {
        val luna = pets.savePet(Pet(name = "Luna", species = Species.DOG))
        val id = task(luna, "Dinner", today)
        val vm = viewModel()

        vm.complete(id)

        assertTrue(vm.content().due.isEmpty())
        val done = vm.content().doneToday.single()
        assertEquals("Dinner", done.log.taskTitle)
        assertEquals("Luna", done.petName)
        val message = vm.message.value as TodayMessage.Completed
        assertEquals("Dinner", message.taskTitle)

        vm.undo(message.logId)
        vm.onMessageShown()

        assertEquals(listOf("Dinner"), vm.content().due.map { it.task.title })
        assertTrue(vm.content().doneToday.isEmpty())
        assertNull(vm.message.value)
    }

    @Test
    fun withoutTasksTheScreenSaysSo() = runTest {
        val state = viewModel().content()
        assertFalse(state.hasAnyTasks)
        assertTrue(state.due.isEmpty())
        assertEquals(today, state.today)
    }
}
