package com.mylifeos.app

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mylifeos.app.data.local.FinanceTransactionEntity
import com.mylifeos.app.data.local.MyLifeDatabase
import com.mylifeos.app.data.local.PlannerTaskEntity
import com.mylifeos.app.data.local.ReadingItemEntity
import com.mylifeos.app.data.local.ResearchStageEntity
import com.mylifeos.app.data.local.StudyNoteEntity
import com.mylifeos.app.data.local.TutoringLessonEntity
import com.mylifeos.app.data.local.TutoringStudentEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented DAO CRUD tests verifying persistence across Planner, Study (including newly added
 * notes, reading items, and research stages), and atomic Tutoring -> Finance transactions.
 */
@RunWith(AndroidJUnit4::class)
class MyLifeDaoTest {

    private lateinit var db: MyLifeDatabase

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MyLifeDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun plannerTask_crudPersistsAndDeletesCleanly() = runBlocking {
        val dao = db.plannerTaskDao()
        val task = PlannerTaskEntity(
            id = "t_test_1",
            title = "Review chapter 4",
            dateIso = "2026-12-31",
            category = "Study"
        )
        dao.upsert(task)
        assertEquals(1, dao.getAll().size)

        dao.setDone("t_test_1", true)
        assertTrue(dao.observeAll().first().first().done)

        dao.deleteById("t_test_1")
        assertEquals(0, dao.getAll().size)
    }

    @Test
    fun studyDao_notesReadingAndResearchCrudWork() = runBlocking {
        val dao = db.studyDao()
        dao.upsertNote(
            StudyNoteEntity(
                id = "n1",
                title = "Sampling notes",
                content = "Stratified vs random",
                updatedAtIso = "2026-12-31"
            )
        )
        dao.upsertReadingItem(
            ReadingItemEntity(
                id = "r1",
                title = "Research Methods",
                kind = "book",
                status = "reading",
                currentPage = 10,
                totalPages = 100
            )
        )
        dao.upsertResearchStage(
            ResearchStageEntity(
                id = "rs1",
                level = "undergraduate",
                title = "Thesis Proposal",
                targetPeriod = "2027",
                milestoneSummary = "Draft outline",
                status = "active"
            )
        )

        assertEquals(1, dao.getAllNotes().size)
        dao.updateReadingProgress("r1", 100, "finished")
        assertEquals("finished", dao.getAllReadingItems().first().status)
        dao.updateResearchStageStatus("rs1", "completed")
        assertEquals("completed", dao.getAllResearchStages().first().status)

        dao.deleteNoteById("n1")
        dao.deleteReadingItemById("r1")
        dao.deleteResearchStageById("rs1")
        assertEquals(0, dao.getAllNotes().size)
        assertEquals(0, dao.getAllReadingItems().size)
        assertEquals(0, dao.getAllResearchStages().size)
    }

    @Test
    fun lifeModulesDao_atomicTutoringPaymentInsertsIncome() = runBlocking {
        val dao = db.lifeModulesDao()
        dao.upsertStudent(
            TutoringStudentEntity(
                id = "st1",
                label = "Student A",
                subject = "Math",
                scheduleNote = "Mon 17:00",
                ratePerLesson = 800.0
            )
        )
        dao.upsertLesson(
            TutoringLessonEntity(
                id = "ls1",
                studentId = "st1",
                dateIso = "2026-12-31",
                attended = true,
                paid = false,
                amount = 800.0
            )
        )

        dao.recordTutoringPaymentAndIncome(
            lessonId = "ls1",
            incomeEntry = FinanceTransactionEntity(
                id = "tx_ls1",
                dateIso = "2026-12-31",
                kind = "income",
                category = "Tutoring",
                description = "Tutoring lesson (Student A)",
                amount = 800.0,
                source = "Tutoring"
            )
        )

        assertTrue(dao.getAllLessons().first().paid)
        assertEquals(1, dao.getAllTransactions().size)
    }

    @Test
    fun plannerAndTutoring_searchAndAtomicCascadeDeleteWork() = runBlocking {
        val plannerDao = db.plannerTaskDao()
        plannerDao.upsert(
            PlannerTaskEntity(id = "s1", title = "Prepare physics slides", dateIso = "2026-12-31", category = "Study")
        )
        plannerDao.upsert(
            PlannerTaskEntity(id = "s2", title = "Buy groceries", dateIso = "2026-12-31", category = "Personal")
        )
        val found = plannerDao.search("physics").first()
        assertEquals(1, found.size)
        assertEquals("s1", found.first().id)

        val lifeDao = db.lifeModulesDao()
        lifeDao.upsertStudent(
            TutoringStudentEntity(
                id = "st_del",
                label = "Student B",
                subject = "Physics",
                scheduleNote = "Tue 18:00",
                ratePerLesson = 700.0
            )
        )
        lifeDao.upsertLesson(
            TutoringLessonEntity(
                id = "ls_del",
                studentId = "st_del",
                dateIso = "2026-12-31",
                attended = true,
                paid = false,
                amount = 700.0
            )
        )
        lifeDao.deleteStudentAndLessons("st_del")
        assertTrue(lifeDao.getAllStudents().none { it.id == "st_del" })
        assertTrue(lifeDao.getAllLessons().none { it.studentId == "st_del" })
    }
}
