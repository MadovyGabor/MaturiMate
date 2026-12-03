package com.madovygabor.maturimate.core.di

import com.madovygabor.maturimate.features.auth.domain.SessionRevoker
import com.madovygabor.maturimate.features.content.data.InstalledContentPacks
import com.madovygabor.maturimate.features.content.domain.ContentPacks
import com.madovygabor.maturimate.features.content.domain.ContentSwapGate
import org.koin.dsl.binds
import com.madovygabor.maturimate.features.practice.domain.PracticeMode
import com.madovygabor.maturimate.core.database.ContentDatabaseProvider
import com.madovygabor.maturimate.core.database.ContentDatabaseSource
import com.madovygabor.maturimate.core.database.LocalUserProvider
import com.madovygabor.maturimate.core.database.createUserDatabase
import com.madovygabor.maturimate.core.network.createAppSupabaseClient
import com.madovygabor.maturimate.core.presentation.AppViewModel
import com.madovygabor.maturimate.core.presentation.utils.snackbar.SnackbarController
import com.madovygabor.maturimate.features.appOnboarding.presentation.OnboardingNavigationViewModel
import com.madovygabor.maturimate.features.appOnboarding.presentation.date.DateViewModel
import com.madovygabor.maturimate.features.appOnboarding.presentation.goal.GoalViewModel
import com.madovygabor.maturimate.features.appOnboarding.presentation.plan.PlanViewModel
import com.madovygabor.maturimate.features.appOnboarding.presentation.reminder.ReminderViewModel
import com.madovygabor.maturimate.features.appOnboarding.presentation.language.LanguageViewModel
import com.madovygabor.maturimate.features.appOnboarding.presentation.role.RoleViewModel
import com.madovygabor.maturimate.features.appOnboarding.presentation.subjects.SubjectsViewModel
import com.madovygabor.maturimate.features.auth.data.AccountSettingsImpl
import com.madovygabor.maturimate.features.auth.data.AccountSetupImpl
import com.madovygabor.maturimate.features.auth.domain.AccountSettings
import com.madovygabor.maturimate.features.auth.data.AuthRepositoryImpl
import com.madovygabor.maturimate.features.auth.data.SupabaseAccountRepository
import com.madovygabor.maturimate.features.auth.domain.AccountRepository
import com.madovygabor.maturimate.features.auth.presentation.AccountViewModel
import com.madovygabor.maturimate.features.auth.presentation.SignInViewModel
import com.madovygabor.maturimate.features.auth.domain.AccountSetup
import com.madovygabor.maturimate.features.auth.domain.AuthRepository
import com.madovygabor.maturimate.features.learning.data.ContentRepositoryImpl
import com.madovygabor.maturimate.features.learning.data.ProgressRepositoryImpl
import com.madovygabor.maturimate.features.learning.domain.ContentRepository
import com.madovygabor.maturimate.features.learning.domain.LearningCourse
import com.madovygabor.maturimate.features.learning.domain.TopicSearch
import com.madovygabor.maturimate.features.learning.domain.HomeOverview
import com.madovygabor.maturimate.features.learning.domain.RecentActivities
import com.madovygabor.maturimate.features.reminder.domain.ReminderSync
import com.madovygabor.maturimate.features.learning.domain.StudySettings
import com.madovygabor.maturimate.features.learning.domain.StudyTracker
import com.madovygabor.maturimate.features.learning.domain.TestRecorder
import com.madovygabor.maturimate.features.learning.presentation.HomeViewModel
import com.madovygabor.maturimate.features.learning.presentation.LessonViewModel
import com.madovygabor.maturimate.features.learning.presentation.SubjectListViewModel
import com.madovygabor.maturimate.features.learning.presentation.SubjectPartsChromeViewModel
import com.madovygabor.maturimate.features.learning.presentation.TestSessionViewModel
import com.madovygabor.maturimate.features.learning.presentation.TopicTarget
import com.madovygabor.maturimate.features.learning.presentation.TopicViewModel
import com.madovygabor.maturimate.features.learning.domain.ProgressRepository
import com.madovygabor.maturimate.features.practice.domain.PracticeCatalog
import com.madovygabor.maturimate.features.practice.domain.PracticeRoundSource
import com.madovygabor.maturimate.features.practice.presentation.PRACTICE_ROUND
import com.madovygabor.maturimate.features.practice.presentation.PracticePickerViewModel
import com.madovygabor.maturimate.features.practice.presentation.PracticeViewModel
import com.madovygabor.maturimate.features.profileDetails.domain.ActivityHistory
import com.madovygabor.maturimate.features.profileDetails.domain.ProfileOverview
import com.madovygabor.maturimate.features.profileDetails.presentation.HistoryViewModel
import com.madovygabor.maturimate.features.profileDetails.presentation.ProfileOverviewViewModel
import com.madovygabor.maturimate.features.profileDetails.presentation.SettingsViewModel
import com.madovygabor.maturimate.features.userProfile.data.UserProfileRepositoryImpl
import com.madovygabor.maturimate.features.userProfile.domain.UserProfileRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import org.koin.core.module.dsl.bind
import com.madovygabor.maturimate.features.auth.data.PendingRevocation
import com.madovygabor.maturimate.features.auth.data.SettingsPendingTokenStore
import com.madovygabor.maturimate.core.config.ContentConfig
import com.madovygabor.maturimate.features.content.data.AccessTokens
import com.madovygabor.maturimate.features.content.data.SupabaseAccessTokens
import com.madovygabor.maturimate.features.content.data.WorkerPackSource
import com.madovygabor.maturimate.features.content.domain.ContentUpdater
import com.madovygabor.maturimate.features.content.domain.NetworkState
import io.ktor.client.HttpClient
import com.madovygabor.maturimate.features.auth.domain.SignInsInFlight
import com.madovygabor.maturimate.features.sync.data.SupabaseSyncRepository
import com.madovygabor.maturimate.features.userProfile.data.ExamDateRepositoryImpl
import com.madovygabor.maturimate.features.userProfile.domain.ExamDateRepository
import com.madovygabor.maturimate.features.sync.data.SyncSessionImpl
import com.madovygabor.maturimate.features.sync.data.SyncStoreImpl
import com.madovygabor.maturimate.features.sync.domain.SyncEngine
import com.madovygabor.maturimate.features.sync.domain.SyncRepository
import com.madovygabor.maturimate.features.sync.domain.SyncSession
import com.madovygabor.maturimate.features.sync.domain.SyncStore
import com.madovygabor.maturimate.features.sync.domain.SyncTriggers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.features.practice.domain.TopicScores
import com.madovygabor.maturimate.features.practice.domain.ReviewList

/**
 * Platform-specific module declaration.
 * Implemented in androidMain and desktopMain.
 */
expect val platformModule : org.koin.core.module.Module

/** The dispatcher of the user database (see [sharedModule]). */
private val USER_DATABASE = named("userDatabase")
private val APP_SCOPE = named("appScope")

/**
 * Shared dependencies for all platforms.
 */
val sharedModule = module {

    // Data Sources & Repositories

    // Local user database (profile, settings, progress); opened on first use
    single { createUserDatabase(get()) }

    // Read-only content database; installs the bundled content file on first use
    singleOf(::ContentDatabaseProvider) { bind<ContentDatabaseSource>() }

    single<ContentRepository> { ContentRepositoryImpl(get()) }
    // Whose rows the user database holds: a guest id until sign-up
    single { LocalUserProvider(get()) }
    // Every call to the user database runs on this dispatcher, one at a time: no two transactions
    // overlap, and a sign-up that moves the guest's rows cannot interleave with a save
    single(USER_DATABASE) { Dispatchers.IO.limitedParallelism(1) }
    single<ProgressRepository> { ProgressRepositoryImpl(get(), get(), get(USER_DATABASE), onProgressSaved = { get<SyncTriggers>().onRoundEnd() }) }

    // The learning path: subjects, parts, topics, steps and their progress
    single {
        val localUser = get<LocalUserProvider>()
        val dispatcher = get<CoroutineDispatcher>(USER_DATABASE)
        LearningCourse(get(), get(), isGuest = { withContext(dispatcher) { localUser.isGuest() } })
    }
    single { TopicSearch(get()) }
    // Study time per day, the daily goal and the streak; the goal and the time zone come from the profile
    single {
        val profile = get<UserProfileRepository>()
        StudyTracker(get(), settings = {
            val current = profile.currentProfile()
            StudySettings(current?.dailyGoalMinutes, current?.timezone?.let { runCatching { TimeZone.of(it) }.getOrNull() } ?: TimeZone.currentSystemDefault())
        })
    }
    // The last finished lessons and tests, for the home screen
    single { RecentActivities(get(), get()) }
    // Everything the home screen shows
    single {
        val catalog = get<PracticeCatalog>()
        HomeOverview(get(), get(), get(), get(), mistakeCount = { (catalog.allMistakes() as? OperationResult.Success)?.data?.size ?: 0 }, examDates = getOrNull())
    }
    // Everything the profile tab shows, and its full history
    single { ProfileOverview(get(), get(), get(), get()) }
    single { ActivityHistory(get(), get()) }
    // What a test round leaves in the user database: the attempt, the answers, the progress
    factory { TestRecorder(get(), get()) }
    // The finished topics the student may practice freely, and their tasks
    single { PracticeCatalog(get(), get()) }
    // The weak and strong topics of the practice tab
    single { TopicScores(get(), get()) }
    // The finished topics not seen for a long time (the review of old material)
    single { ReviewList(get(), get(), timeZone = { get<StudyTracker>().timeZone() }) }

    // Keeps the planned daily reminder in line with the profile (started by the app)
    single { ReminderSync(get(), get()) }

    // The official exam dates the sync brings
    single<ExamDateRepository> { ExamDateRepositoryImpl(get(), get(USER_DATABASE)) }

    // Application-wide scope for shared flows and background triggers
    single(APP_SCOPE) { CoroutineScope(SupervisorJob() + Dispatchers.Default) }

    // Profile and settings of the local user
    single<UserProfileRepository> { UserProfileRepositoryImpl(get(), get(), get(USER_DATABASE), shareScope = get(APP_SCOPE)) }

    // Supabase: accounts (sign-up, sign-in, password reset)
    single { createAppSupabaseClient() }
    single<AuthRepository> {
        val profiles = get<UserProfileRepository>()
        // the app language goes with a sign-up, for the language of the e-mail ("hu" or "sk")
        AuthRepositoryImpl(get<SupabaseClient>().auth, appLanguage = { profiles.currentProfile()?.uiLanguage?.name?.lowercase() })
    }
    single<AccountRepository> { SupabaseAccountRepository(get<SupabaseClient>().auth, get<SupabaseClient>().postgrest) }
    // The sync of the account's data with Supabase (a guest has nothing to sync)
    single<SyncRepository> { SupabaseSyncRepository(get<SupabaseClient>().auth, get<SupabaseClient>().postgrest, get(), get(USER_DATABASE)) }
    single<SyncStore> { SyncStoreImpl(get(), get(), get(USER_DATABASE)) }
    single<SyncSession> { SyncSessionImpl(get<SupabaseClient>().auth, get(), get(USER_DATABASE)) }
    single { SyncEngine(get(), get(), get(), now = { Clock.System.now().toEpochMilliseconds() }) }
    // When the sync runs; started by the app (run) and by the screens
    single {
        SyncTriggers(
            { get<SyncEngine>() }, get(), get(APP_SCOPE), now = { Clock.System.now().toEpochMilliseconds() },
            // the releases of the server: the content of the chosen subjects is downloaded when newer
            afterSync = { releases -> get<ContentUpdater>().onReleases(releases) },
        )
    }
    // The content packs: a link from the Worker, the file, the swap when no lesson is open
    single<AccessTokens> { SupabaseAccessTokens(get<SupabaseClient>().auth) }
    single { InstalledContentPacks(get()) } binds arrayOf(ContentPacks::class, ContentSwapGate::class)
    single {
        val profiles = get<UserProfileRepository>()
        ContentUpdater(
            packs = get(),
            source = WorkerPackSource(ContentConfig.LINK_URL, get(), HttpClient()),
            network = getOrNull<NetworkState>() ?: NetworkState { false },
            chosenSubjects = { profiles.currentProfile()?.subjects?.map { it.subjectId }.orEmpty() },
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            now = { Clock.System.now().toEpochMilliseconds() },
        )
    }
    single<AccountSetup> { AccountSetupImpl(get(), get(), get(), get(), get(USER_DATABASE), sync = get()) }
    single { PendingRevocation(get(), get(), get(USER_DATABASE), SettingsPendingTokenStore()) }
    // At every opening: a session of another account left on this account's phone (a deletion proof that never finished)
    // is ended first, then the sessions waiting to be ended are told to the server.
    single<SessionRevoker> {
        SessionRevoker {
            get<AccountSettings>().endForeignSession()
            get<PendingRevocation>().revokePending()
        }
    }
    // the browser sign-ins in flight (desktop Google): a cancelled deletion proof waits for them
    single { SignInsInFlight() }
    single<AccountSettings> { AccountSettingsImpl(get(), get(), get(), get(USER_DATABASE), sync = get(), revocation = get(), account = get(), exportSaver = getOrNull(), signIns = get()) }

    // UI Controllers

    // Singleton for managing global snackbar events
    singleOf(::SnackbarController)

    // ViewModels
    viewModel {
        AppViewModel(
            get(), syncTriggers = getOrNull(), sessionRevoker = getOrNull(),
            // a screen test without the content database has none
            contentSwapGate = runCatching { get<ContentSwapGate>() }.getOrNull(),
            // the whole app is rebuilt on the home screen when another user takes the phone (decision 11)
            userId = get<LocalUserProvider>().userIdFlow(get(USER_DATABASE)),
        )
    }
    viewModelOf(::OnboardingNavigationViewModel)
    viewModelOf(::LanguageViewModel)
    viewModelOf(::RoleViewModel)
    viewModelOf(::SubjectsViewModel)
    viewModel { DateViewModel(get(), get()) }
    viewModelOf(::GoalViewModel)
    viewModelOf(::ReminderViewModel)
    viewModel { PlanViewModel(get(), getOrNull()) }
    viewModel { AccountViewModel(get(), get(), get(), get(), now = { Clock.System.now() }) }
    viewModelOf(::SignInViewModel)
    viewModel {
        SettingsViewModel(
            get(), auth = get(), accountSettings = get(), progress = get(), snackbar = get(), examDates = get(),
            syncEngine = getOrNull(), syncTriggers = getOrNull(), contentUpdater = runCatching { get<ContentUpdater>() }.getOrNull(),
        )
    }
    viewModel { ProfileOverviewViewModel(get(), getOrNull<SyncEngine>()) }
    viewModel { HistoryViewModel(get()) }
    viewModel {
        val contentEpoch = runCatching { get<ContentDatabaseSource>().contentEpoch }.getOrElse { MutableStateFlow(0L) }
        SubjectListViewModel(get(), get(), contentEpoch)
    }
    viewModel {
        val contentEpoch = runCatching { get<ContentDatabaseSource>().contentEpoch }.getOrElse { MutableStateFlow(0L) }
        SubjectPartsChromeViewModel(get(), contentEpoch, getOrNull())
    }
    viewModel { (target: TopicTarget) ->
        val contentEpoch = runCatching { get<ContentDatabaseSource>().contentEpoch }.getOrElse { MutableStateFlow(0L) }
        TopicViewModel(get(), target, get(), contentEpoch, getOrNull())
    }
    viewModel { HomeViewModel(get(), getOrNull(), getOrNull()) }
    viewModel { (unitId: Long) -> LessonViewModel(unitId, get(), get(), get(), get()) }
    viewModel { (unitId: Long) -> TestSessionViewModel(unitId, get(), get(), snackbarController = get()) }
    // The practice tab and its picker
    viewModel { PracticeViewModel(get(), get(), get()) }
    viewModel { (mode: PracticeMode) -> PracticePickerViewModel(get(), mode) }
    // A free practice round: the same round view-model with the tasks of the chosen finished topics
    viewModel(named(PRACTICE_ROUND)) { (topicIds: List<Long>, count: Int, title: String, mode: PracticeMode) ->
        TestSessionViewModel(PracticeRoundSource(topicIds, count, title, get(), get(), get(), mode), snackbarController = get())
    }
}

