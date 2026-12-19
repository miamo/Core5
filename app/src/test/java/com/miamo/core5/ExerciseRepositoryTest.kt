package com.miamo.core5

import com.miamo.core5.model.Exercise
import com.miamo.core5.model.ExerciseDao
import com.miamo.core5.repository.ExerciseRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseRepositoryTest {

    private class FakeExerciseDao : ExerciseDao {
        private val items = mutableListOf<Exercise>()
        private var nextId = 1

        override suspend fun getAll(): List<Exercise> = items.sortedBy { it.displayOrder }

        override suspend fun getExerciseByName(name: String): Exercise? =
            items.find { it.name == name }

        override suspend fun insert(exercise: Exercise): Long {
            val id = if (exercise.id == 0) nextId++ else exercise.id
            val stored = exercise.copy(id = id)
            items.removeAll { it.id == id || it.name == stored.name }
            items.add(stored)
            return id.toLong()
        }

        override suspend fun delete(exercise: Exercise) {
            items.removeAll { it.id == exercise.id }
        }

        override suspend fun deleteAll() {
            items.clear()
        }
    }

    @Test
    fun `ensureDefaultExercises seeds the 5 core exercises in order`() = runTest {
        val dao = FakeExerciseDao()
        val repository = ExerciseRepository(dao)

        repository.ensureDefaultExercises()

        val all = repository.getAllExercises()
        assertEquals(listOf("Pull-ups", "Squats", "Push-ups", "Dead Bug", "Plank"), all.map { it.name })
        assertEquals("timed", all.last().type)
        assertEquals(4, all.count { it.type == "rep" })
    }

    @Test
    fun `ensureDefaultExercises removes legacy Handstand and is idempotent`() = runTest {
        val dao = FakeExerciseDao()
        dao.insert(
            Exercise(
                name = "Handstand",
                type = "timed",
                description = "Legacy",
                gifResName = "handstand_gif",
                displayOrder = 1
            )
        )
        val repository = ExerciseRepository(dao)

        repository.ensureDefaultExercises()
        repository.ensureDefaultExercises()

        assertNull(repository.getExerciseByName("Handstand"))
        assertEquals(5, repository.getAllExercises().size)
    }
}
