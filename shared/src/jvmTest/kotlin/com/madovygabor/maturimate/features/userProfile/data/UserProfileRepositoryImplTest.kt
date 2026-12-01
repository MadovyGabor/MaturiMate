package com.madovygabor.maturimate.features.userProfile.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.madovygabor.maturimate.core.database.LocalUserProvider
import com.madovygabor.maturimate.core.database.foreignKeysOn
import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.database.user.UserDatabase
import com.madovygabor.maturimate.database.user.User_role
import com.madovygabor.maturimate.features.userProfile.domain.DataError
import com.madovygabor.maturimate.features.userProfile.domain.TeachingLanguage
import com.madovygabor.maturimate.features.userProfile.domain.UserProfile
import com.madovygabor.maturimate.features.userProfile.domain.SubjectLevel
import com.madovygabor.maturimate.features.userProfile.domain.UserRole
import com.madovygabor.maturimate.features.userProfile.domain.UserSubject
import com.madovygabor.maturimate.testutil.testDbDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
class UserProfileRepositoryImplTest {

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn()).also { UserDatabase.Schema.create(it) }
    private val database = UserDatabase(driver)
    private val localUser = LocalUserProvider(database, newGuestId = { "guest-1" })
    private val repository = UserProfileRepositoryImpl(
        database, localUser, Dispatchers.Unconfined,
        timeZone = { "Europe/Budapest" },
        now = { Instant.fromEpochMilliseconds(7_000) },
    )

    private fun OperationResult<Unit, DataError>.ok() {
        if (this is OperationResult.Error) fail("expected success, got $error")
    }

    private suspend fun current(): UserProfile = repository.profile.first() ?: fail("expected a profile")

    @Test
    fun theTimeZoneOfTheDeviceReplacesTheStoredOne() = runBlocking {
        var device = "Europe/Budapest"
        val moving = UserProfileRepositoryImpl(database, localUser, Dispatchers.Unconfined, timeZone = { device }, now = { Instant.fromEpochMilliseconds(7_000) })
        // nothing to update before the first save; the first save writes the device's zone
        moving.refreshTimeZone().ok()
        assertNull(moving.profile.first())
        moving.saveGraduationDate(LocalDate(2027, 3, 15)).ok()
        assertEquals("Europe/Budapest", moving.profile.first()!!.timezone)

        device = "Europe/Lisbon"
        moving.refreshTimeZone().ok()
        assertEquals("Europe/Lisbon", moving.profile.first()!!.timezone)
    }

    @Test
    fun noProfileBeforeTheFirstSave() = runBlocking {
        assertNull(repository.profile.first())
    }

    @Test
    fun firstSaveCreatesProfileAndSettings() = runBlocking {
        repository.saveGraduationDate(LocalDate(2027, 3, 15)).ok()

        val profile = current()
        assertEquals(LocalDate(2027, 3, 15), profile.graduationDate)
        assertNull(profile.teachingLanguage)
        assertEquals("Europe/Budapest", profile.timezone)
        // the daily goal is not answered yet
        assertNull(profile.dailyGoalMinutes)
        assertFalse(profile.isOnboardingCompleted)
    }

    @Test
    fun teachingLanguageAlsoSetsTheAppLanguage() = runBlocking {
        repository.saveTeachingLanguage(TeachingLanguage.HU).ok()

        val profile = current()
        assertEquals(TeachingLanguage.HU, profile.teachingLanguage)
        assertEquals(TeachingLanguage.HU, profile.uiLanguage)
    }

    @Test
    fun eachSaveKeepsTheOtherFields() = runBlocking {
        repository.saveTeachingLanguage(TeachingLanguage.SK).ok()
        repository.saveGraduationDate(LocalDate(2027, 3, 15)).ok()
        repository.saveDailyGoal(20).ok()
        repository.saveGraduationDate(LocalDate(2028, 3, 14)).ok()

        val profile = current()
        assertEquals(TeachingLanguage.SK, profile.teachingLanguage)
        assertEquals(LocalDate(2028, 3, 14), profile.graduationDate)
        assertEquals(20, profile.dailyGoalMinutes)
    }

    @Test
    fun onboardingEndIsSaved() = runBlocking {
        repository.completeOnboarding(Instant.fromEpochMilliseconds(5_000)).ok()

        val profile = current()
        assertTrue(profile.isOnboardingCompleted)
        assertEquals(Instant.fromEpochMilliseconds(5_000), profile.onboardingCompletedAt)
    }

    @Test
    fun rowsBelongToTheLocalGuest() = runBlocking {
        repository.saveTeachingLanguage(TeachingLanguage.HU).ok()

        assertEquals("guest-1", database.profileQueries.selectLocalUser().executeAsOne().user_id)
        assertEquals("HU", database.profileQueries.selectProfile("guest-1").executeAsOne().teaching_language)
    }

    @Test
    fun profileFlowFollowsChanges() = runBlocking {
        repository.saveDailyGoal(10).ok()
        val changed = async { repository.profile.first { it?.dailyGoalMinutes == 15 } }

        repository.saveDailyGoal(15).ok()

        assertEquals(15, withTimeout(5_000) { changed.await() }?.dailyGoalMinutes)
    }

    @Test
    fun invalidValueIsAnIoError() = runBlocking {
        // ck_user_settings_goal allows 1 to 240 minutes
        assertEquals(OperationResult.Error(DataError.IO_ERROR), repository.saveDailyGoal(0))
        assertNull(repository.profile.first())
    }

    @Test
    fun roleIsSavedAndReplaced() = runBlocking {
        repository.saveRole(UserRole.STUDENT).ok()
        assertEquals(UserRole.STUDENT, current().role)

        repository.saveRole(UserRole.TEACHER).ok()

        assertEquals(UserRole.TEACHER, current().role)
        val rows = database.profileQueries.selectRoles("guest-1").executeAsList()
        assertEquals(listOf(3L), rows.map { it.role_id })
        assertEquals(7_000L, rows.single().assigned_at)
    }

    @Test
    fun savingTheRoleKeepsServerGivenRoles() = runBlocking {
        repository.saveRole(UserRole.LEARNER).ok()
        // curator (4) is given by the server, never by the onboarding
        database.profileQueries.insertRole(User_role("guest-1", 4, 1_000))

        repository.saveRole(UserRole.STUDENT).ok()

        assertEquals(listOf(1L, 4L), database.profileQueries.selectRoles("guest-1").executeAsList().map { it.role_id })
        assertEquals(UserRole.STUDENT, current().role)
    }

    @Test
    fun profileFlowFollowsTheRole() = runBlocking {
        repository.saveRole(UserRole.STUDENT).ok()
        val changed = async { repository.profile.first { it?.role == UserRole.LEARNER } }

        repository.saveRole(UserRole.LEARNER).ok()

        assertEquals(UserRole.LEARNER, withTimeout(5_000) { changed.await() }?.role)
    }

    @Test
    fun subjectsAreSavedInOrderAndReplaced() = runBlocking {
        repository.saveSubjects(
            listOf(
                UserSubject(1, compulsory = true),
                UserSubject(3, compulsory = true, level = SubjectLevel.B2),
                UserSubject(4, compulsory = false),
            )
        ).ok()
        assertEquals(listOf(1L, 3L, 4L), current().subjects.map { it.subjectId })
        assertEquals(SubjectLevel.B2, current().subjects[1].level)
        assertEquals(listOf("AUTO", "AUTO", "CHOSEN"), database.profileQueries.selectSubjects("guest-1").executeAsList().map { it.source })

        repository.saveSubjects(listOf(UserSubject(4, compulsory = false))).ok()

        assertEquals(listOf(UserSubject(4, compulsory = false)), current().subjects)
    }

    private suspend fun saveTwoSubjects() {
        repository.saveSubjects(listOf(UserSubject(1, compulsory = true), UserSubject(4, compulsory = false))).ok()
    }

    @Test
    fun aRealSchoolLanguageChangeRemovesAllSubjectsAndTheRemovalSyncs() = runBlocking {
        repository.saveTeachingLanguage(TeachingLanguage.SK).ok()
        saveTwoSubjects()
        // an old stamp, so the change below is the only one newer than it
        driver.execute(null, "UPDATE user_subject SET updated_at = 1", 0)

        repository.saveSchoolLanguage(TeachingLanguage.HU).ok()

        assertEquals(TeachingLanguage.HU, current().teachingLanguage)
        assertEquals(emptyList(), current().subjects)
        val changed = database.syncQueries.selectChangedSubjects("guest-1", 1).executeAsList()
        assertEquals(listOf(1L, 4L), changed.map { it.subject_id }.sorted())
        assertTrue(changed.all { it.removed_at != null })
    }

    @Test
    fun theFirstOnboardingLanguageAlsoRemovesTheSubjectsOfAnotherLanguage() = runBlocking {
        repository.saveTeachingLanguage(TeachingLanguage.SK).ok()
        saveTwoSubjects()
        repository.saveTeachingLanguage(TeachingLanguage.HU).ok()
        assertEquals(emptyList(), current().subjects)
    }

    @Test
    fun theSameLanguageKeepsTheSubjects() = runBlocking {
        repository.saveTeachingLanguage(TeachingLanguage.SK).ok()
        saveTwoSubjects()
        driver.execute(null, "UPDATE user_subject SET updated_at = 1", 0)

        repository.saveSchoolLanguage(TeachingLanguage.SK).ok()
        repository.saveTeachingLanguage(TeachingLanguage.SK).ok()

        assertEquals(listOf(1L, 4L), current().subjects.map { it.subjectId })
        assertTrue(database.syncQueries.selectChangedSubjects("guest-1", 1).executeAsList().isEmpty())
    }

    @Test
    fun aRealRoleChangeRemovesTheSubjectsAndTheRemovalSyncs() = runBlocking {
        repository.saveTeachingLanguage(TeachingLanguage.SK).ok()
        repository.saveRole(UserRole.TEACHER).ok()
        saveTwoSubjects()
        driver.execute(null, "UPDATE user_subject SET updated_at = 1", 0)

        repository.saveRole(UserRole.STUDENT).ok()

        assertEquals(UserRole.STUDENT, current().role)
        assertEquals(emptyList(), current().subjects)
        val changed = database.syncQueries.selectChangedSubjects("guest-1", 1).executeAsList()
        assertEquals(listOf(1L, 4L), changed.map { it.subject_id }.sorted())
        assertTrue(changed.all { it.removed_at != null })
    }

    @Test
    fun theSameRoleKeepsTheSubjects() = runBlocking {
        repository.saveTeachingLanguage(TeachingLanguage.SK).ok()
        repository.saveRole(UserRole.STUDENT).ok()
        saveTwoSubjects()
        driver.execute(null, "UPDATE user_subject SET updated_at = 1", 0)

        repository.saveRole(UserRole.STUDENT).ok()

        assertEquals(listOf(1L, 4L), current().subjects.map { it.subjectId })
        assertTrue(database.syncQueries.selectChangedSubjects("guest-1", 1).executeAsList().isEmpty())
    }

    @Test
    fun valuesTheAppCannotReadFallBackInsteadOfFailingTheProfile() = runBlocking {
        repository.saveTeachingLanguage(TeachingLanguage.SK).ok()
        repository.saveSubjects(listOf(UserSubject(3, compulsory = true, level = SubjectLevel.B2))).ok()
        driver.execute(null, "PRAGMA ignore_check_constraints = ON", 0)
        driver.execute(null, "UPDATE user_profile SET teaching_language = 'XX', graduation_date = 'soon'", 0)
        driver.execute(null, "UPDATE user_settings SET ui_language = 'XX', reminder_time = 'late'", 0)
        driver.execute(null, "UPDATE user_subject SET level = 'C9'", 0)

        val profile = current()

        assertNull(profile.teachingLanguage)
        assertNull(profile.graduationDate)
        assertNull(profile.reminderTime)
        assertEquals(TeachingLanguage.SK, profile.uiLanguage)
        assertNull(profile.subjects.single().level)
    }

    @Test
    fun reminderIsSavedOnAndOff() = runBlocking {
        repository.saveReminder(true, LocalTime(7, 30)).ok()
        assertTrue(current().reminderEnabled)
        assertEquals(LocalTime(7, 30), current().reminderTime)
        assertEquals("07:30", database.profileQueries.selectSettings("guest-1").executeAsOne().reminder_time)

        repository.saveReminder(false, LocalTime(7, 30)).ok()

        assertFalse(current().reminderEnabled)
        // the time is kept to offer it again
        assertEquals(LocalTime(7, 30), current().reminderTime)
    }

    @Test
    fun sharedProfileDeliversUpdatesAndAccountSwitchesToAllCollectors() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + testDbDispatcher())
        try {
            val shared = UserProfileRepositoryImpl(
                database, localUser, testDbDispatcher(),
                timeZone = { "Europe/Budapest" },
                now = { Instant.fromEpochMilliseconds(7_000) },
                shareScope = scope,
            )
            shared.saveDailyGoal(10).ok()
            val firstGoal = async { shared.profile.first { it?.dailyGoalMinutes == 15 } }
            val secondGoal = async { shared.profile.first { it?.dailyGoalMinutes == 15 } }

            shared.saveDailyGoal(15).ok()

            assertEquals(15, withTimeout(5_000) { firstGoal.await() }?.dailyGoalMinutes)
            assertEquals(15, withTimeout(5_000) { secondGoal.await() }?.dailyGoalMinutes)

            localUser.adoptAccount("account-42")
            val switched = withTimeout(5_000) { shared.profile.first { it?.dailyGoalMinutes == 15 } }
            assertEquals(15, switched?.dailyGoalMinutes)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun aReadAfterAWriteSeesTheWriteWhileAnObserverKeepsTheSharedProfileOpen() = runBlocking {
        val db = testDbDispatcher()
        val scope = CoroutineScope(SupervisorJob() + db)
        try {
            val shared = UserProfileRepositoryImpl(
                database, localUser, db,
                timeZone = { "Europe/Budapest" },
                now = { Instant.fromEpochMilliseconds(7_000) },
                shareScope = scope,
            )
            shared.saveDailyGoal(10).ok()
            // an observer for the whole test, as AppViewModel is in the app: the shared profile keeps its last value
            val observer = scope.launch { shared.profile.collect {} }
            withTimeout(5_000) { shared.profile.first { it?.dailyGoalMinutes == 10 } }

            // the write and the read on the database's own thread, with no pause in between (as AccountSetupImpl does):
            // the shared flow cannot have read the new row yet, the one-shot read must
            val read = withContext(db) {
                shared.saveDailyGoal(20).ok()
                shared.currentProfile()
            }

            assertEquals(20, read?.dailyGoalMinutes)
            observer.cancel()
        } finally {
            scope.cancel()
        }
    }
}
