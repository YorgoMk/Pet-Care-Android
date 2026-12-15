package com.usj.petcare.data

import com.usj.petcare.data.repository.CareTaskRepository
import com.usj.petcare.fakes.FakeCareTaskDao
import com.usj.petcare.model.CareCategory
import com.usj.petcare.model.CareTask
import com.usj.petcare.model.RepeatRule
import com.usj.petcare.model.RepeatUnit
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CareTaskRepositoryTest {
    private val dao = FakeCareTaskDao()
    private val repository = CareTaskRepository(dao)
    private val today = LocalDate.of(2026, 12, 6)

    private fun task(
        id: Long = 0,
        petId: Long = 1,
        title: String = "Flea treatment",
        rule: RepeatRule = RepeatRule(1, RepeatUnit.MONTH),
        start: LocalDate = LocalDate.of(2026, 11, 10)
    ) = CareTask(id, petId, title, CareCategory.MEDICATION, rule, start, start)

    @Test
    fun newTaskGetsTheFirstDueDateFromToday() = runTest {
        val id = repository.saveTask(task(), today)
        assertEquals(LocalDate.of(2026, 12, 10), repository.getTask(id)!!.nextDueDate)
    }

    @Test
    fun renamingKeepsTheCurrentDueDate() = runTest {
        val id = repository.saveTask(task(), today)
        dao.forceNextDue(id, LocalDate.of(2026, 12, 1).toEpochDay())
        repository.saveTask(repository.getTask(id)!!.copy(title = "Flea drops"), today)
        val saved = repository.getTask(id)!!
        assertEquals("Flea drops", saved.title)
        assertEquals(LocalDate.of(2026, 12, 1), saved.nextDueDate)
    }

    @Test
    fun changingTheRepeatRuleRecomputesTheDueDate() = runTest {
        val id = repository.saveTask(task(), today)
        repository.saveTask(repository.getTask(id)!!.copy(repeat = RepeatRule(1, RepeatUnit.WEEK)), today)
        assertEquals(LocalDate.of(2026, 12, 8), repository.getTask(id)!!.nextDueDate)
    }

    @Test
    fun tasksAreListedPerPetSoonestFirst() = runTest {
        repository.saveTask(task(title = "Vet", start = LocalDate.of(2027, 1, 5)), today)
        repository.saveTask(task(title = "Feed", rule = RepeatRule(1, RepeatUnit.DAY), start = today), today)
        repository.saveTask(task(petId = 2, title = "Other pet"), today)
        assertEquals(listOf("Feed", "Vet"), repository.observeTasksForPet(1).first().map { it.title })
    }

    @Test
    fun deletedTaskIsGone() = runTest {
        val id = repository.saveTask(task(), today)
        repository.deleteTask(id)
        assertNull(repository.getTask(id))
    }
}
