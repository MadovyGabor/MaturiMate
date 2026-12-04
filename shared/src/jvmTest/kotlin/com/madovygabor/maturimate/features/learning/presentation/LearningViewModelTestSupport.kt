package com.madovygabor.maturimate.features.learning.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.madovygabor.maturimate.core.database.LocalUserProvider
import com.madovygabor.maturimate.core.database.foreignKeysOn
import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.database.content.ContentDatabase
import com.madovygabor.maturimate.database.content.Learning_unit
import com.madovygabor.maturimate.database.content.Page_block
import com.madovygabor.maturimate.database.content.Subject
import com.madovygabor.maturimate.database.content.Topic
import com.madovygabor.maturimate.database.content.Unit_page
import com.madovygabor.maturimate.database.user.UserDatabase
import com.madovygabor.maturimate.features.learning.data.ContentRepositoryImpl
import com.madovygabor.maturimate.features.learning.domain.LearningCourse
import com.madovygabor.maturimate.features.learning.domain.LearningError
import com.madovygabor.maturimate.features.learning.domain.ProgressRepository
import com.madovygabor.maturimate.features.learning.domain.model.UnitProgress
import com.madovygabor.maturimate.features.learning.domain.model.UnitProgressStatus
import com.madovygabor.maturimate.features.userProfile.data.UserProfileRepositoryImpl
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import com.madovygabor.maturimate.features.userProfile.domain.TeachingLanguage
import com.madovygabor.maturimate.features.userProfile.domain.UserProfileRepository
import com.madovygabor.maturimate.features.userProfile.domain.UserRole
import com.madovygabor.maturimate.features.userProfile.domain.UserSubject
import com.madovygabor.maturimate.testutil.testDbDispatcher
import com.madovygabor.maturimate.testutil.unsupported
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** Shared in-memory content and profile helpers for subject-list and topic ViewModel tests. */
@OptIn(ExperimentalTime::class)
abstract class LearningViewModelTestBase {

    // subject 1: the part "Nyelvtan" (10) with the leaf topic "Szóképek" (11): a lesson and a mini test
    private val database = ContentDatabase(
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn()).also { ContentDatabase.Schema.create(it) }
    ).apply {
        subjectQueries.insert(Subject(1, "HU_MJL", "Magyar", "Maďarčina", "HU", null))
        topicQueries.insert(Topic(10, 1, null, "Nyelvtan", null, 1, true, null))
        topicQueries.insert(Topic(11, null, 10, "Szóképek", null, 1, true, null))
        learningUnitQueries.insert(Learning_unit(50, 11, "SUMMARY", "Lecke", null, 3, 5, 10, 1, true, 0, null))
        learningUnitQueries.insertPage(Unit_page(50, 1, null))
        learningUnitQueries.insertBlock(Page_block(50, 1, 1, "PARAGRAPH", "Szöveg"))
        learningUnitQueries.insert(Learning_unit(51, 11, "PRACTICE", "Mini", "MINI", 2, 3, 10, 2, true, 0, null))
    }

    private val dbDispatcher = testDbDispatcher()
    protected val content = ContentRepositoryImpl({ database }, dbDispatcher)

    protected fun course(completed: Set<Long> = emptySet(), fails: Boolean = false) =
        course(fails) { completed }

    /** A course whose completed units are read anew on every read. */
    protected fun course(fails: Boolean = false, completed: () -> Set<Long>) = LearningCourse(
        content,
        object : ProgressRepository by unsupported<ProgressRepository>() {
            override suspend fun unitProgress(): OperationResult<List<UnitProgress>, LearningError> =
                if (fails) OperationResult.Error(LearningError.DATABASE_ERROR)
                else OperationResult.Success(completed().map {
                    UnitProgress(it, UnitProgressStatus.COMPLETED, Instant.fromEpochMilliseconds(0), Instant.fromEpochMilliseconds(1))
                })
        },
    )

    protected suspend fun profileOf(vararg subjects: CatalogSubject): UserProfileRepository {
        val userDatabase = UserDatabase(
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn()).also { UserDatabase.Schema.create(it) }
        )
        return UserProfileRepositoryImpl(userDatabase, LocalUserProvider(userDatabase), testDbDispatcher()).apply {
            saveTeachingLanguage(TeachingLanguage.HU)
            saveRole(UserRole.STUDENT)
            saveSubjects(subjects.map { UserSubject(it.id, compulsory = true) })
        }
    }
}
