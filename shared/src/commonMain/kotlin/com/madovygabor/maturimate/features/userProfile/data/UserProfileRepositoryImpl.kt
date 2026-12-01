package com.madovygabor.maturimate.features.userProfile.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.madovygabor.maturimate.core.database.LocalUserProvider
import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.database.user.SelectUserProfile
import com.madovygabor.maturimate.database.user.UserDatabase
import com.madovygabor.maturimate.database.user.User_role
import com.madovygabor.maturimate.database.user.User_subject
import com.madovygabor.maturimate.features.userProfile.domain.DataError
import com.madovygabor.maturimate.features.userProfile.domain.SubjectLevel
import com.madovygabor.maturimate.features.userProfile.domain.TeachingLanguage
import com.madovygabor.maturimate.features.userProfile.domain.UserProfile
import com.madovygabor.maturimate.features.userProfile.domain.UserProfileRepository
import com.madovygabor.maturimate.features.userProfile.domain.UserRole
import com.madovygabor.maturimate.features.userProfile.domain.UserSubject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * SQLDelight implementation of [UserProfileRepository] over the `user_profile`,
 * `user_settings`, `user_role` and `user_subject` rows of the local user.
 *
 * The first save creates both rows; the time zone comes from the phone.
 */
class UserProfileRepositoryImpl(
    private val database: UserDatabase,
    private val localUser: LocalUserProvider,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val timeZone: () -> String = { TimeZone.currentSystemDefault().id },
    private val now: () -> Instant = { Clock.System.now() },
    private val shareScope: CoroutineScope? = null,
) : UserProfileRepository {

    private val queries get() = database.profileQueries

    // follows the local user, so the profile moves along when a guest signs up or signs in;
    // when shareScope is provided, all active collectors share one SQLDelight subscription
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun coldProfile(): Flow<UserProfile?> =
        localUser.userIdFlow(dispatcher).flatMapLatest { userId -> profileOf(userId) }.flowOn(dispatcher)

    override val profile: Flow<UserProfile?> = if (shareScope == null) {
        coldProfile()
    } else {
        coldProfile()
            .map { Result.success(it) }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(Result.failure(e))
            }
            .shareIn(
                shareScope,
                SharingStarted.WhileSubscribed(stopTimeoutMillis = 0L, replayExpirationMillis = 0L),
                replay = 1,
            )
            .map { it.getOrThrow() }
    }

    // straight from the database, on its dispatcher: a read after a write sees that write (the shared flow may not yet)
    override suspend fun currentProfile(): UserProfile? = withContext(dispatcher) {
        val userId = localUser.userId()
        queries.selectUserProfile(userId).executeAsOneOrNull()?.toDomain(
            role = queries.selectRoles(userId).executeAsList().firstNotNullOfOrNull { UserRole.fromId(it.role_id) },
            subjects = queries.selectSubjects(userId).executeAsList().map { it.toDomain() },
        )
    }

    private fun profileOf(userId: String): Flow<UserProfile?> = flow {
        val profileRow = queries.selectUserProfile(userId).asFlow().mapToOneOrNull(dispatcher)
        val roleRows = queries.selectRoles(userId).asFlow().mapToList(dispatcher)
        val subjectRows = queries.selectSubjects(userId).asFlow().mapToList(dispatcher)
        emitAll(combine(profileRow, roleRows, subjectRows) { row, roles, subjects ->
            row?.toDomain(
                role = roles.firstNotNullOfOrNull { UserRole.fromId(it.role_id) },
                subjects = subjects.map { it.toDomain() },
            )
        })
    }

    override suspend fun saveTeachingLanguage(language: TeachingLanguage) = save { userId ->
        dropSubjectsOnLanguageChange(userId, language)
        queries.updateTeachingLanguage(language.name, userId)
        queries.updateUiLanguage(language.name, userId)
    }

    override suspend fun saveSchoolLanguage(language: TeachingLanguage) = save { userId ->
        dropSubjectsOnLanguageChange(userId, language)
        queries.updateTeachingLanguage(language.name, userId)
    }

    /**
     * The subjects depend on the school language, so a real change removes all of them (marked removed with a new
     * `updated_at`, like [saveSubjects], so the removal syncs) and the user is asked again. Runs inside the save's
     * transaction. A first language (none stored yet) or the same language leaves the subjects alone.
     */
    private fun dropSubjectsOnLanguageChange(userId: String, language: TeachingLanguage) {
        val stored = queries.selectUserProfile(userId).executeAsOneOrNull()?.teaching_language
        if (stored != null && stored != language.name) queries.deleteSubjects(userId)
    }

    override suspend fun saveUiLanguage(language: TeachingLanguage) = save { userId ->
        queries.updateUiLanguage(language.name, userId)
    }

    /**
     * The subjects offered depend on the role too (a teacher gets the subjects of both school languages, a student only
     * the compulsory ones of the own school), so a real change of the role removes the subjects the same way a change of
     * the language does. The role is only set in the onboarding, where the subjects step follows and asks again. A first
     * role (none stored yet) or the same role leaves the subjects alone.
     */
    override suspend fun saveRole(role: UserRole) = save { userId ->
        val stored = queries.selectRoles(userId).executeAsList().firstNotNullOfOrNull { UserRole.fromId(it.role_id) }
        if (stored != null && stored != role) queries.deleteSubjects(userId)
        queries.deleteOnboardingRoles(userId)
        queries.insertRole(User_role(userId, role.id, now().toEpochMilliseconds()))
    }

    override suspend fun saveSubjects(subjects: List<UserSubject>) = save { userId -> writeSubjects(userId, subjects) }

    // one transaction: the role and its subjects together, or nothing (a failure leaves the old role and subjects)
    override suspend fun saveRoleAndSubjects(role: UserRole, subjects: List<UserSubject>) = save { userId ->
        queries.deleteOnboardingRoles(userId)
        queries.insertRole(User_role(userId, role.id, now().toEpochMilliseconds()))
        writeSubjects(userId, subjects)
    }

    private fun writeSubjects(userId: String, subjects: List<UserSubject>) {
        queries.deleteSubjects(userId)
        val addedAt = now().toEpochMilliseconds()
        // added_at keeps the order of the list
        subjects.forEachIndexed { index, subject ->
            val source = if (subject.compulsory) "AUTO" else "CHOSEN"
            val at = addedAt + index
            queries.insertSubject(userId, subject.subjectId, source, at, subject.level?.name)
            queries.reviveSubject(source, subject.level?.name, at, userId, subject.subjectId)
        }
    }

    override suspend fun saveGraduationDate(date: LocalDate) = save { userId ->
        queries.updateGraduationDate(date.toString(), userId)
    }

    override suspend fun saveDailyGoal(minutes: Int) = save { userId ->
        queries.updateDailyGoal(minutes.toLong(), userId)
    }

    override suspend fun saveReminder(enabled: Boolean, time: LocalTime?) = save { userId ->
        // hours and minutes only: "18:00"
        queries.updateReminder(enabled, time?.let { "${it.hour.toString().padStart(2, '0')}:${it.minute.toString().padStart(2, '0')}" }, userId)
    }

    override suspend fun saveNames(firstName: String, lastName: String) = save { userId ->
        queries.updateNames(firstName, lastName, userId)
    }

    override suspend fun completeOnboarding(at: Instant) = save { userId ->
        queries.updateOnboardingCompletedAt(at.toEpochMilliseconds(), userId)
    }

    override suspend fun refreshTimeZone(): OperationResult<Unit, DataError> = withContext(dispatcher) {
        try {
            queries.updateTimezone(timeZone(), localUser.userId())
            OperationResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            OperationResult.Error(e.toDataError())
        }
    }

    /** Creates the user's rows if needed and runs [block] in one transaction on the IO dispatcher. */
    private suspend fun save(block: (userId: String) -> Unit): OperationResult<Unit, DataError> =
        withContext(dispatcher) {
            try {
                // the guest id is created in its own transaction, so a failed save cannot roll it back
                localUser.userId()
                database.transaction {
                    // read again inside, so a sign-up that moves the guest's rows cannot come in between
                    val userId = localUser.userId()
                    queries.ensureProfile(userId)
                    queries.ensureSettings(userId, timeZone())
                    block(userId)
                }
                OperationResult.Success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                OperationResult.Error(e.toDataError())
            }
        }

    private fun Exception.toDataError(): DataError {
        val text = message.orEmpty()
        return if ("SQLITE_FULL" in text || "disk is full" in text) DataError.STORAGE_FULL else DataError.IO_ERROR
    }

    private fun User_subject.toDomain() = UserSubject(
        subjectId = subject_id,
        compulsory = source == "AUTO",
        // a level this version does not know: no level
        level = level?.let { runCatching { SubjectLevel.valueOf(it) }.getOrNull() },
    )

    private fun SelectUserProfile.toDomain(role: UserRole?, subjects: List<UserSubject>) = UserProfile(
        firstName = first_name?.takeIf { it.isNotBlank() },
        lastName = last_name?.takeIf { it.isNotBlank() },
        // a value this version cannot read (the sync may bring one) falls back instead of failing the whole profile:
        // no school language (the onboarding asks it again)
        teachingLanguage = teaching_language?.let { runCatching { TeachingLanguage.valueOf(it) }.getOrNull() },
        role = role,
        graduationDate = graduation_date?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        uiLanguage = runCatching { TeachingLanguage.valueOf(ui_language) }.getOrDefault(TeachingLanguage.SK),
        dailyGoalMinutes = daily_goal_minutes?.toInt(),
        timezone = timezone,
        onboardingCompletedAt = onboarding_completed_at?.let { Instant.fromEpochMilliseconds(it) },
        subjects = subjects,
        reminderEnabled = reminder_enabled,
        reminderTime = reminder_time?.let { runCatching { LocalTime.parse(it) }.getOrNull() },
    )
}
