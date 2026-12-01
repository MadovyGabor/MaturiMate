package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.madovygabor.maturimate.core.database.LocalUserProvider
import com.madovygabor.maturimate.core.database.foreignKeysOn
import com.madovygabor.maturimate.core.di.sharedModule
import com.madovygabor.maturimate.core.presentation.navigation.Route
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.database.user.UserDatabase
import com.madovygabor.maturimate.features.learning.domain.ContentRepository
import com.madovygabor.maturimate.features.userProfile.data.UserProfileRepositoryImpl
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import com.madovygabor.maturimate.features.userProfile.domain.TeachingLanguage
import com.madovygabor.maturimate.features.userProfile.domain.UserRole
import com.madovygabor.maturimate.features.userProfile.domain.UserSubject
import com.madovygabor.maturimate.testutil.TEST_TIMEOUT
import com.madovygabor.maturimate.testutil.testDbDispatcher
import kotlinx.coroutines.runBlocking
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_parts_title
import maturimate.shared.generated.resources.learning_subjects_title
import org.jetbrains.compose.resources.getString
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class LearningNavigationTest : LearningViewModelTestBase() {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun tearDown() {
        stopKoin()
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun deepLinkRoutesIncludeSelectionPartsAndTopicChain() {
        assertContentEquals(
            arrayOf(Route.Main.Subject.Selection),
            deepLinkRoutes(null),
        )
        assertContentEquals(
            arrayOf(
                Route.Main.Subject.Selection,
                Route.Main.Subject.Parts(1L),
                Route.Main.Subject.Topic(10L),
                Route.Main.Subject.Topic(11L),
            ),
            deepLinkRoutes(LearningDeepLink(1L, listOf(10L, 11L))),
        )
    }

    @Test
    fun deepLinkStartsDirectlyAtTargetTopicAndPopsSafelyBackToSubjects() = runDesktopComposeUiTest {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val userDatabase = UserDatabase(
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn()).also { UserDatabase.Schema.create(it) }
        )
        runBlocking {
            UserProfileRepositoryImpl(userDatabase, LocalUserProvider(userDatabase), testDbDispatcher()).apply {
                saveTeachingLanguage(TeachingLanguage.HU)
                saveRole(UserRole.STUDENT)
                saveSubjects(listOf(UserSubject(CatalogSubject.HUNGARIAN.id, compulsory = true)))
            }
        }
        startKoin {
            allowOverride(true)
            modules(
                sharedModule,
                module {
                    single { userDatabase }
                    single<ContentRepository> { content }
                },
            )
        }

        var handled = 0
        setContent {
            AppTheme {
                LearningNavigation(
                    onOpenLesson = {},
                    onOpenTest = {},
                    deepLink = LearningDeepLink(1L, listOf(10L, 11L)),
                    onDeepLinkHandled = { handled++ },
                )
            }
        }

        waitUntil(timeoutMillis = TEST_TIMEOUT.inWholeMilliseconds) {
            handled > 0 && runCatching { onNodeWithText("Lecke").assertExists(); true }.getOrDefault(false)
        }
        assertEquals(1, handled)
        onNodeWithText("Lecke").assertIsDisplayed()

        // Back moves up from topic 11 -> topic 10 -> subject parts -> subjects without dropping the root entry.
        onNodeWithText("Nyelvtan").performClick()
        waitUntil(timeoutMillis = TEST_TIMEOUT.inWholeMilliseconds) {
            onAllNodesWithText("Lecke").fetchSemanticsNodes().isEmpty()
        }
        val partsTitle = runBlocking { getString(Res.string.learning_parts_title) }
        val subjectsTitle = runBlocking { getString(Res.string.learning_subjects_title) }
        onNodeWithText("Magyar nyelv és irodalom").performClick()
        waitUntil(timeoutMillis = TEST_TIMEOUT.inWholeMilliseconds) {
            onAllNodesWithText(partsTitle).fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithText("Magyar nyelv és irodalom").performClick()
        waitUntil(timeoutMillis = TEST_TIMEOUT.inWholeMilliseconds) {
            onAllNodesWithText(subjectsTitle).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
