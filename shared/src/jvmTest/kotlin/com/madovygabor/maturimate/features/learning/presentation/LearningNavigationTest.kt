package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import com.madovygabor.maturimate.database.content.ContentDatabase
import com.madovygabor.maturimate.database.content.Learning_unit
import com.madovygabor.maturimate.database.content.Page_block
import com.madovygabor.maturimate.database.content.Subject
import com.madovygabor.maturimate.database.content.Topic
import com.madovygabor.maturimate.database.content.Unit_page
import com.madovygabor.maturimate.features.learning.data.ContentRepositoryImpl
import maturimate.shared.generated.resources.common_back
import maturimate.shared.generated.resources.learning_search_open
import maturimate.shared.generated.resources.learning_search_placeholder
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
    fun deepLinkStartsDirectlyAtTargetTopicAndPopsSafelyBackToSubjects() = runDesktopComposeUiTest(width = 412, height = 915) {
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

    // Hungarian: Nyelvtan (10) > Szóképek (11), Irodalom (12) > Epika (13), optionally Szótár (14) as a path; Mathematics: Algebra (20), a path itself
    private fun twoSubjectContent(leafPart: Boolean = false): ContentRepository {
        val db = ContentDatabase(
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn()).also { ContentDatabase.Schema.create(it) }
        ).apply {
            subjectQueries.insert(Subject(CatalogSubject.HUNGARIAN.id, "HU_MJL", "Magyar", "Maďarčina", "HU", null))
            topicQueries.insert(Topic(10, CatalogSubject.HUNGARIAN.id, null, "Nyelvtan", null, 1, true, null))
            topicQueries.insert(Topic(11, null, 10, "Szóképek", null, 1, true, null))
            lesson(50, 11, "Lecke")
            topicQueries.insert(Topic(12, CatalogSubject.HUNGARIAN.id, null, "Irodalom", null, 2, true, null))
            topicQueries.insert(Topic(13, null, 12, "Epika", null, 1, true, null))
            lesson(52, 13, "Regény")
            if (leafPart) {
                // a big part that is a path itself
                topicQueries.insert(Topic(14, CatalogSubject.HUNGARIAN.id, null, "Szótár", null, 3, true, null))
                lesson(53, 14, "Szólecke")
            }
            subjectQueries.insert(Subject(CatalogSubject.MATHEMATICS.id, "MAT", "Matematika", "Matematika", "HU", null))
            topicQueries.insert(Topic(20, CatalogSubject.MATHEMATICS.id, null, "Algebra", null, 1, true, null))
            lesson(90, 20, "Egyenletek")
        }
        return ContentRepositoryImpl({ db }, testDbDispatcher())
    }

    private fun ContentDatabase.lesson(id: Long, topicId: Long, title: String) {
        learningUnitQueries.insert(Learning_unit(id, topicId, "SUMMARY", title, null, 3, 5, 10, 1, true, 0, null))
        learningUnitQueries.insertPage(Unit_page(id, 1, null))
        learningUnitQueries.insertBlock(Page_block(id, 1, 1, "PARAGRAPH", "Szöveg"))
    }

    private fun startWith(contentRepository: ContentRepository, vararg subjects: CatalogSubject) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val userDatabase = UserDatabase(
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn()).also { UserDatabase.Schema.create(it) }
        )
        runBlocking {
            UserProfileRepositoryImpl(userDatabase, LocalUserProvider(userDatabase), testDbDispatcher()).apply {
                saveTeachingLanguage(TeachingLanguage.HU)
                saveRole(UserRole.STUDENT)
                saveSubjects(subjects.map { UserSubject(it.id, compulsory = true) })
            }
        }
        startKoin {
            allowOverride(true)
            modules(
                sharedModule,
                module {
                    single { userDatabase }
                    single<ContentRepository> { contentRepository }
                },
            )
        }
    }

    private fun ComposeUiTest.waitForText(text: String) = waitUntil(timeoutMillis = TEST_TIMEOUT.inWholeMilliseconds) {
        onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    private fun ComposeUiTest.waitForNoText(text: String) = waitUntil(timeoutMillis = TEST_TIMEOUT.inWholeMilliseconds) {
        onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
    }

    private fun tab(title: String) = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab).and(hasText(title))

    private val selectedTab = SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)

    @Test
    fun wideOpensTheFirstSubjectBesideTheSubjectsAndSwitchesPartsInPlace() = runDesktopComposeUiTest(width = 1280, height = 800) {
        startWith(twoSubjectContent(), CatalogSubject.HUNGARIAN, CatalogSubject.MATHEMATICS)
        setContent { AppTheme { LearningNavigation(onOpenLesson = {}, onOpenTest = {}) } }

        val subjectsTitle = runBlocking { getString(Res.string.learning_subjects_title) }
        // the first subject opens on the right at its first part, under the part switcher
        waitForText("Szóképek")
        onNodeWithText(subjectsTitle).assertIsDisplayed()
        onNode(tab("Nyelvtan").and(selectedTab)).assertIsDisplayed()

        // another part takes the place of the shown one
        onNode(tab("Irodalom")).performClick()
        waitForText("Epika")
        waitForNoText("Szóképek")
        onNode(tab("Irodalom").and(selectedTab)).assertIsDisplayed()

        // a subject whose only part is a path shows that path, without a switcher
        onNodeWithText("Matematika").performClick()
        waitForText("Egyenletek")
        waitUntil(timeoutMillis = TEST_TIMEOUT.inWholeMilliseconds) {
            onAllNodes(tab("Algebra")).fetchSemanticsNodes().isEmpty()
        }
        // ... but the search stays
        val searchOpen = runBlocking { getString(Res.string.learning_search_open) }
        onNodeWithContentDescription(searchOpen).assertIsDisplayed()

        // back to Hungarian: it opens at the part chosen last
        onNodeWithText("Magyar nyelv és irodalom").performClick()
        waitForText("Epika")
        onNode(tab("Irodalom").and(selectedTab)).assertIsDisplayed()

        // a topic opens on the right; its back row returns to the part under the switcher
        onNodeWithText("Epika").performClick()
        waitForText("Regény")
        onNodeWithText(subjectsTitle).assertIsDisplayed()
        val back = runBlocking { getString(Res.string.common_back) }
        onNodeWithContentDescription(back).performClick()
        waitForNoText("Regény")
        onNode(tab("Irodalom").and(selectedTab)).assertIsDisplayed()
    }

    @Test
    fun resizingKeepsTheScreenAndItsPlace() = runDesktopComposeUiTest(width = 1280, height = 800) {
        startWith(twoSubjectContent(), CatalogSubject.HUNGARIAN)
        var width by mutableStateOf(412.dp)
        setContent {
            AppTheme {
                Box(Modifier.width(width).fillMaxHeight()) {
                    LearningNavigation(onOpenLesson = {}, onOpenTest = {})
                }
            }
        }
        val subjectsTitle = runBlocking { getString(Res.string.learning_subjects_title) }
        val partsTitle = runBlocking { getString(Res.string.learning_parts_title) }
        val back = runBlocking { getString(Res.string.common_back) }

        // narrow: the parts of the subject to choose from
        waitForText(subjectsTitle)
        onNodeWithText("Magyar nyelv és irodalom").performClick()
        waitForText(partsTitle)
        waitForNoText(subjectsTitle)

        // wide: the subject root beside the subjects: the selected tab and its topics, not the chooser
        width = 1280.dp
        waitForText(subjectsTitle)
        waitForText("Szóképek")
        onNode(tab("Nyelvtan").and(selectedTab)).assertIsDisplayed()
        onNodeWithText(partsTitle).assertDoesNotExist()
        onNodeWithContentDescription(back).assertDoesNotExist()

        // narrow again: the chooser, with its row back
        width = 412.dp
        waitForNoText(subjectsTitle)
        onNodeWithText(partsTitle).assertIsDisplayed()
        onNodeWithContentDescription(back).assertExists()

        // a part, then a topic: the topic stays open across both widths
        onNodeWithText("Irodalom").performClick()
        waitForText("Epika")
        onNodeWithText("Epika").performClick()
        waitForText("Regény")
        width = 1280.dp
        waitForText(subjectsTitle)
        onNodeWithText("Regény").assertIsDisplayed()
        width = 412.dp
        waitForNoText(subjectsTitle)
        onNodeWithText("Regény").assertIsDisplayed()

        // Back still walks the whole chain on the phone: topic, part
        onNodeWithContentDescription(back).performClick()
        waitForNoText("Regény")
        waitForText("Epika")
        onNodeWithText("Irodalom").assertIsDisplayed()
    }

    @Test
    fun resizeOnEveryStackShape() = runDesktopComposeUiTest(width = 1280, height = 800) {
        startWith(twoSubjectContent(), CatalogSubject.HUNGARIAN)
        var width by mutableStateOf(412.dp)
        setContent {
            AppTheme {
                Box(Modifier.width(width).fillMaxHeight()) {
                    LearningNavigation(onOpenLesson = {}, onOpenTest = {})
                }
            }
        }
        val subjectsTitle = runBlocking { getString(Res.string.learning_subjects_title) }
        val partsTitle = runBlocking { getString(Res.string.learning_parts_title) }

        fun ComposeUiTest.wideRoot() {
            width = 1280.dp
            waitForText(subjectsTitle)
            waitForText("Szóképek")
            onNodeWithText(partsTitle).assertDoesNotExist()
        }

        // [Selection]: the subjects alone on the phone, the subject root on the wide screen
        waitForText(subjectsTitle)
        wideRoot()
        // [Selection, Parts]: the chooser on the phone
        width = 412.dp
        waitForNoText(subjectsTitle)
        onNodeWithText(partsTitle).assertIsDisplayed()
        wideRoot()
        width = 412.dp
        waitForText(partsTitle)

        // [Selection, Parts, part]: the part's topics on the phone
        onNodeWithText("Nyelvtan").performClick()
        waitForNoText(partsTitle)
        waitForText("Szóképek")
        wideRoot()
        onNode(tab("Nyelvtan").and(selectedTab)).assertIsDisplayed()
        width = 412.dp
        waitForNoText(subjectsTitle)
        onNodeWithText(partsTitle).assertDoesNotExist()
        onNodeWithText("Szóképek").assertIsDisplayed()

        // [Selection, Parts, part, child]: the child on both
        onNodeWithText("Szóképek").performClick()
        waitForText("Lecke")
        width = 1280.dp
        waitForText(subjectsTitle)
        onNodeWithText("Lecke").assertIsDisplayed()
        onNodeWithText(partsTitle).assertDoesNotExist()
        width = 412.dp
        waitForNoText(subjectsTitle)
        onNodeWithText("Lecke").assertIsDisplayed()
    }

    @Test
    fun wideDeepLinkWithoutATopicShowsTheRoot() = runDesktopComposeUiTest(width = 1280, height = 800) {
        startWith(twoSubjectContent(), CatalogSubject.HUNGARIAN)
        setContent {
            AppTheme {
                LearningNavigation(onOpenLesson = {}, onOpenTest = {}, deepLink = LearningDeepLink(1L, emptyList()))
            }
        }
        val partsTitle = runBlocking { getString(Res.string.learning_parts_title) }
        waitForText("Szóképek")
        onNode(tab("Nyelvtan").and(selectedTab)).assertIsDisplayed()
        onNodeWithText(partsTitle).assertDoesNotExist()
    }

    @Test
    fun wideLeafPartShowsTabsAndItsPathWithoutBackRow() = runDesktopComposeUiTest(width = 1280, height = 800) {
        startWith(twoSubjectContent(leafPart = true), CatalogSubject.HUNGARIAN)
        setContent {
            AppTheme {
                LearningNavigation(onOpenLesson = {}, onOpenTest = {}, deepLink = LearningDeepLink(1L, listOf(14L)))
            }
        }
        val back = runBlocking { getString(Res.string.common_back) }
        waitForText("Szólecke")
        onNode(tab("Szótár").and(selectedTab)).assertIsDisplayed()
        onNode(tab("Nyelvtan")).assertIsDisplayed()
        onNodeWithContentDescription(back).assertDoesNotExist()

        // the tabs still switch
        onNode(tab("Nyelvtan")).performClick()
        waitForText("Szóképek")
        waitForNoText("Szólecke")
    }

    @Test
    fun wideChildFromTheRootThenNarrowBackWalksPartGridThenChooser() = runDesktopComposeUiTest(width = 1280, height = 800) {
        startWith(twoSubjectContent(), CatalogSubject.HUNGARIAN)
        var width by mutableStateOf(1280.dp)
        setContent {
            AppTheme {
                Box(Modifier.width(width).fillMaxHeight()) {
                    LearningNavigation(onOpenLesson = {}, onOpenTest = {})
                }
            }
        }
        val subjectsTitle = runBlocking { getString(Res.string.learning_subjects_title) }
        val partsTitle = runBlocking { getString(Res.string.learning_parts_title) }
        val back = runBlocking { getString(Res.string.common_back) }

        waitForText("Szóképek")
        onNodeWithText("Szóképek").performClick()
        waitForText("Lecke")

        width = 412.dp
        waitForNoText(subjectsTitle)
        // the part grid, then the chooser
        onNodeWithContentDescription(back).performClick()
        waitForNoText("Lecke")
        onNodeWithText("Szóképek").assertIsDisplayed()
        onNodeWithText(partsTitle).assertDoesNotExist()
        onNodeWithContentDescription(back).performClick()
        waitForText(partsTitle)
    }

    @Test
    fun wideTabSwitchOnAPartRouteThenNarrowShowsTheChooser() = runDesktopComposeUiTest(width = 1280, height = 800) {
        startWith(twoSubjectContent(), CatalogSubject.HUNGARIAN)
        var width by mutableStateOf(1280.dp)
        setContent {
            AppTheme {
                Box(Modifier.width(width).fillMaxHeight()) {
                    LearningNavigation(onOpenLesson = {}, onOpenTest = {}, deepLink = LearningDeepLink(1L, listOf(10L, 11L)))
                }
            }
        }
        val partsTitle = runBlocking { getString(Res.string.learning_parts_title) }
        val back = runBlocking { getString(Res.string.common_back) }

        waitForText("Lecke")
        onNodeWithContentDescription(back).performClick()
        waitForText("Szóképek")
        onNode(tab("Irodalom")).performClick()
        waitForText("Epika")
        onNode(tab("Irodalom").and(selectedTab)).assertIsDisplayed()

        // the tab was not pushed on the stack: the phone shows the chooser
        width = 412.dp
        waitForText(partsTitle)
        // and the wide screen still has the chosen part
        width = 1280.dp
        waitForText("Epika")
        onNode(tab("Irodalom").and(selectedTab)).assertIsDisplayed()
    }

    @Test
    fun searchHitInWideOpensTheTopicAndBackReturnsToTheRootAtItsPart() = runDesktopComposeUiTest(width = 1280, height = 800) {
        startWith(twoSubjectContent(), CatalogSubject.HUNGARIAN)
        setContent { AppTheme { LearningNavigation(onOpenLesson = {}, onOpenTest = {}) } }
        val searchOpen = runBlocking { getString(Res.string.learning_search_open) }
        val back = runBlocking { getString(Res.string.common_back) }

        waitForText("Szóképek")
        onNode(tab("Irodalom")).performClick()
        waitForText("Epika")
        onNodeWithContentDescription(searchOpen).performClick()
        onNode(hasSetTextAction()).performTextInput("epika")
        // the hit of the topic Epika below Irodalom
        waitUntil(timeoutMillis = TEST_TIMEOUT.inWholeMilliseconds) {
            onAllNodesWithText("Epika").fetchSemanticsNodes().size >= 2
        }
        onAllNodesWithText("Epika").onLast().performClick()
        waitForText("Regény")
        // Back: one level up, the root at the part of the hit
        onNodeWithContentDescription(back).performClick()
        waitForNoText("Regény")
        onNode(tab("Irodalom").and(selectedTab)).assertIsDisplayed()
        waitForText("Epika")
    }

    @Test
    fun wideDeepLinkOpensTheTopicBesideTheSubjects() = runDesktopComposeUiTest(width = 1280, height = 800) {
        startWith(twoSubjectContent(), CatalogSubject.HUNGARIAN)
        setContent {
            AppTheme {
                LearningNavigation(onOpenLesson = {}, onOpenTest = {}, deepLink = LearningDeepLink(1L, listOf(12L, 13L)))
            }
        }
        val subjectsTitle = runBlocking { getString(Res.string.learning_subjects_title) }
        waitForText("Regény")
        onNodeWithText(subjectsTitle).assertIsDisplayed()

        val back = runBlocking { getString(Res.string.common_back) }
        onNodeWithContentDescription(back).performClick()
        waitForText("Epika")
        onNode(tab("Irodalom").and(selectedTab)).assertIsDisplayed()
    }

    @Test
    fun wideWithoutAnySubjectContentStaysASinglePane() = runDesktopComposeUiTest(width = 1280, height = 800) {
        startWith(twoSubjectContent(), CatalogSubject.ENGLISH_B2)
        setContent { AppTheme { LearningNavigation(onOpenLesson = {}, onOpenTest = {}) } }

        waitForText("Angol nyelv (B2)")
        val placeholder = runBlocking { getString(Res.string.learning_search_placeholder) }
        onNodeWithText(placeholder).assertDoesNotExist()
        onNodeWithText("Angol nyelv (B2)").assertIsDisplayed()
    }
}
