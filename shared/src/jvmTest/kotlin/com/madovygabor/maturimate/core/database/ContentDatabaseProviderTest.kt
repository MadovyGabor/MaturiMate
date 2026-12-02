package com.madovygabor.maturimate.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.madovygabor.maturimate.database.content.ContentDatabase
import com.madovygabor.maturimate.database.content.Subject
import com.madovygabor.maturimate.database.content.Task_format
import com.madovygabor.maturimate.database.content.Topic
import kotlinx.coroutines.runBlocking
import maturimate.shared.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.MissingResourceException
import org.junit.Assume.assumeTrue
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests [ContentDatabaseProvider] bundled installation, pack swaps, epoch signaling, and metadata snapshots.
 * Bundled-content tests are skipped when no bundled content exists in resources.
 */
class ContentDatabaseProviderTest {

    private val appDir: File = Files.createTempDirectory("app").toFile()
    private val workDir: File = Files.createTempDirectory("pack-work").toFile()

    @OptIn(ExperimentalResourceApi::class)
    private fun requireBundledContent() {
        val bundled = runBlocking {
            try {
                Res.readBytes("files/content-manifest.json")
                true
            } catch (_: MissingResourceException) {
                false
            }
        }
        assumeTrue("no bundled content in this build", bundled)
    }

    @AfterTest
    fun cleanUp() {
        appDir.deleteRecursively()
        workDir.deleteRecursively()
    }

    private fun packRelease(driverFactory: DatabaseDriverFactory, subjectId: Long, version: Long, label: String = "Téma"): Pair<ByteArray, String> {
        val file = File(workDir, "pack-${System.nanoTime()}.db")
        JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}", foreignKeysOn()).use { driver ->
            ContentDatabase.Schema.create(driver)
            val db = ContentDatabase(driver)
            db.taskFormatQueries.insert(Task_format(1, "MC_SINGLE", "Multiple choice", "CHOICE", null))
            db.subjectQueries.insert(Subject(subjectId, "S$subjectId", "hu $subjectId", "sk $subjectId", "HU", null))
            db.topicQueries.insert(Topic(subjectId * 10, subjectId, null, label, null, 1, true, null))
            driver.execute(null, "PRAGMA user_version = ${ContentDatabase.Schema.version}", 0)
        }
        val bytes = file.readBytes().also { file.delete() }
        val sha = driverFactory.contentStorage().sha256(bytes)
        val manifest = ContentManifest(
            contentVersion = version,
            schemaVersion = ContentDatabase.Schema.version,
            fileName = CONTENT_DATABASE_NAME,
            sizeBytes = bytes.size.toLong(),
            sha256 = sha,
            kind = ContentManifest.KIND_FULL,
            subjectIds = listOf(subjectId),
        ).toJson()
        return bytes to manifest
    }

    @Test
    fun firstStartInstallsAndOpensTheBundledContent() = runBlocking {
        requireBundledContent()
        val provider = ContentDatabaseProvider(DatabaseDriverFactory(appDir))
        assertEquals(0L, provider.contentEpoch.value)

        val db = assertNotNull(provider.get())

        assertIs<ContentInstallResult.Installed>(provider.lastInstallResult)
        assertEquals(1L, provider.contentEpoch.value)
        assertNotNull(provider.installedVersion())
        assertEquals(true, db.subjectQueries.selectAll().executeAsList().isNotEmpty())
    }

    @Test
    fun secondStartDoesNotInstallAgain() = runBlocking {
        requireBundledContent()
        ContentDatabaseProvider(DatabaseDriverFactory(appDir)).get()
        val modified = File(appDir, CONTENT_DATABASE_NAME).lastModified()

        val provider = ContentDatabaseProvider(DatabaseDriverFactory(appDir))
        assertNotNull(provider.get())

        assertNull(provider.lastInstallResult)
        assertEquals(0L, provider.contentEpoch.value)
        assertEquals(modified, File(appDir, CONTENT_DATABASE_NAME).lastModified())
    }

    @Test
    fun savingAPackUpdatesAvailableSubjectAndApplyingSwapsAndBumpsEpoch() = runBlocking {
        val factory = DatabaseDriverFactory(appDir)
        val provider = ContentDatabaseProvider(factory)
        val version = 9_999_999_999L
        val (bytes, manifest) = packRelease(factory, subjectId = 1L, version = version, label = "Új téma")

        val saved = provider.savePack(1L, bytes, manifest)
        assertIs<PackResult.Saved>(saved)

        // Pending pack is reflected in availableSubject before swap; installedVersion & epoch remain unset.
        assertEquals(SubjectContent(ContentManifest.KIND_FULL, version), provider.availableSubject(1L))
        assertNull(provider.installedVersion())
        assertEquals(0L, provider.contentEpoch.value)

        assertTrue(provider.applyPending())
        assertEquals(1L, provider.contentEpoch.value)
        assertEquals(version, provider.installedVersion())
        assertEquals(SubjectContent(ContentManifest.KIND_FULL, version), provider.installedSubject(1L))

        // No more pending packs: applyPending is a no-op and does not advance epoch.
        assertFalse(provider.applyPending())
        assertEquals(1L, provider.contentEpoch.value)

        // Reopening under read() returns the swapped content.
        val title = provider.read { db -> db?.topicQueries?.selectPublishedById(10L)?.executeAsOneOrNull()?.title }
        assertEquals("Új téma", title)
    }

    @Test
    fun swapDoesNotRunWhileSwapAllowedIsFalseAndRunsWhenReenabled() = runBlocking {
        val factory = DatabaseDriverFactory(appDir)
        val provider = ContentDatabaseProvider(factory)
        val version = 9_999_999_998L
        val (bytes, manifest) = packRelease(factory, subjectId = 1L, version = version)

        assertFalse(provider.setSwapAllowed(false))
        assertIs<PackResult.Saved>(provider.savePack(1L, bytes, manifest))

        assertFalse(provider.applyPending())
        assertEquals(0L, provider.contentEpoch.value)

        assertTrue(provider.setSwapAllowed(true))
        assertEquals(1L, provider.contentEpoch.value)
        assertEquals(version, provider.installedVersion())
    }
}
