package com.madovygabor.maturimate.core.database

import app.cash.sqldelight.db.SqlDriver
import com.madovygabor.maturimate.database.content.ContentDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import maturimate.shared.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.MissingResourceException
import kotlin.concurrent.Volatile

private val DefaultContentEpoch: StateFlow<Long> = MutableStateFlow(0L).asStateFlow()

/** Where the data layer gets the content database from; null when no content is installed. */
fun interface ContentDatabaseSource {
    suspend fun get(): ContentDatabase?

    /** Increments whenever the installed content database is newly installed or swapped. */
    val contentEpoch: StateFlow<Long> get() = DefaultContentEpoch

    /**
     * Runs one read with the content database (null when no content is installed). The provider holds its lock meanwhile,
     * so a content swap waits for the read instead of closing the file under it. The block must not call the source again.
     */
    suspend fun <T> read(block: (ContentDatabase?) -> T): T = block(get())
}

/**
 * Gives access to the read-only content database.
 *
 * On first use it installs the content file bundled with the app (`composeResources/files/content.db`,
 * produced by `./gradlew :tools:content-pipeline:bundleContent`) when it is newer than the installed one,
 * then opens the installed file. Returns null when no content is installed and none is bundled.
 *
 * It also keeps the downloaded packs and swaps them in ([savePack], [applyPending]); the content feature reaches these
 * through its own interfaces (`features/content/data/InstalledContentPacks`).
 */
class ContentDatabaseProvider(private val driverFactory: DatabaseDriverFactory) : ContentDatabaseSource {

    private data class MetadataSnapshot(
        val installedManifest: ContentManifest?,
        val installedState: InstalledContent?,
        val partManifests: Map<String, ContentManifest>,
    ) {
        fun installedVersion(): Long? = installedManifest?.contentVersion

        fun installedSubject(subjectId: Long): SubjectContent? {
            installedState?.let { return it.subject(subjectId) }
            return installedManifest?.let { SubjectContent(it.kind, it.contentVersion) }
        }

        fun availableSubject(subjectId: Long): SubjectContent? {
            val waiting = partManifests[ContentInstaller.packName(subjectId)]
                ?.let { SubjectContent(it.kind, it.contentVersion) }
            return listOfNotNull(installedSubject(subjectId), waiting)
                .maxWithOrNull(compareBy({ it.kind == ContentManifest.KIND_FULL }, { it.contentVersion }))
        }
    }

    private val storage = driverFactory.contentStorage()
    private val installer = ContentInstaller(storage)
    private val mutex = Mutex()
    private var database: ContentDatabase? = null
    private var driver: SqlDriver? = null

    private val _contentEpoch = MutableStateFlow(0L)
    override val contentEpoch: StateFlow<Long> = _contentEpoch.asStateFlow()

    @Volatile
    private var metadata: MetadataSnapshot = readMetadataSnapshot()

    /**
     * False while a lesson, a test or a practice round is open: a downloaded pack then waits, because the swap closes
     * the open file. Set by the navigation ([applyPending] takes the pending packs in as soon as it is true again).
     */
    @Volatile
    var swapAllowed: Boolean = true

    /** Result of the last install attempt of the bundled file, for logging and tests. */
    @Volatile
    var lastInstallResult: ContentInstallResult? = null
        private set

    /** The schema version of the content database this app reads. */
    val schemaVersion: Long get() = ContentDatabase.Schema.version

    private fun readMetadataSnapshot(): MetadataSnapshot {
        val parts = storage.partNames().mapNotNull { name ->
            storage.readPartManifest(name)
                ?.let { runCatching { ContentManifest.fromJson(it) }.getOrNull() }
                ?.let { name to it }
        }.toMap()
        return MetadataSnapshot(
            installedManifest = installer.installedManifest(),
            installedState = installer.installedState(),
            partManifests = parts,
        )
    }

    private fun refreshMetadata() {
        metadata = readMetadataSnapshot()
    }

    /**
     * Opens the database. Only for a caller that reads nothing later, or in tests: a read made with the returned database
     * outside [read] can meet a swap that closed it.
     */
    override suspend fun get(): ContentDatabase? = mutex.withLock { openLocked() }

    override suspend fun <T> read(block: (ContentDatabase?) -> T): T = mutex.withLock { block(openLocked()) }

    private suspend fun openLocked(): ContentDatabase? = database ?: withContext(Dispatchers.IO) {
        installBundledContent()
        if (installer.installedManifest() == null) return@withContext null
        val newDriver = driverFactory.createContentDriver()
        ContentDatabase(newDriver).also {
            driver = newDriver
            database = it
        }
    }

    /** Keeps a downloaded pack for the next swap; nothing is closed or replaced here. */
    suspend fun savePack(subjectId: Long, database: ByteArray, manifestJson: String): PackResult = mutex.withLock {
        withContext(Dispatchers.IO) {
            installer.savePack(subjectId, database, manifestJson).also { result ->
                if (result is PackResult.Saved) refreshMetadata()
            }
        }
    }

    /** True when a downloaded pack is not in the installed file yet. */
    suspend fun hasPending(): Boolean = mutex.withLock { withContext(Dispatchers.IO) { installer.hasPendingParts() } }

    /**
     * Builds the installed file from the packs on disk and reopens it, when [swapAllowed]. The open file is closed first,
     * under the same lock as [read], so a read in progress finishes first and the next one opens the new file. Returns
     * true when a swap happened. A failed build leaves the installed file as it was and is not tried again for the same
     * packs (see [installFailed]): the callers (every lesson that closes, every sync) cannot make it a loop.
     */
    suspend fun applyPending(): Boolean = mutex.withLock { applyPendingLocked() }

    /** Updates [swapAllowed] under [mutex] and swaps pending packs when re-enabled. */
    suspend fun setSwapAllowed(allowed: Boolean): Boolean = mutex.withLock {
        swapAllowed = allowed
        if (allowed) applyPendingLocked() else false
    }

    private suspend fun applyPendingLocked(): Boolean {
        if (!swapAllowed) return false
        return withContext(Dispatchers.IO) {
            val result = installer.swapPending(beforeBuild = {
                val openDriver = driver
                database = null
                driver = null
                openDriver?.close()
            })
            when (result) {
                is SwapResult.Swapped -> {
                    refreshMetadata()
                    _contentEpoch.value += 1
                    true
                }
                is SwapResult.NothingPending -> false
                is SwapResult.Failed -> {
                    // the reason names the check and the tables, never a row; logged once, when the build really ran
                    if (result.attempted) println("Content swap failed: ${result.reason}")
                    false
                }
            }
        }
    }

    /** True when the packs on disk could not be built into the installed file (this run): the old content stays. */
    suspend fun installFailed(): Boolean = mutex.withLock { withContext(Dispatchers.IO) { installer.installFailed() } }

    /** The kind and version of the installed content of a subject; null when it holds none. */
    fun installedSubject(subjectId: Long): SubjectContent? = metadata.installedSubject(subjectId)

    /** The same, counting a downloaded pack that waits for its swap. */
    fun availableSubject(subjectId: Long): SubjectContent? = metadata.availableSubject(subjectId)

    /** Version of the installed content, or null when none is installed. */
    fun installedVersion(): Long? = metadata.installedVersion()

    @OptIn(ExperimentalResourceApi::class)
    private suspend fun installBundledContent() {
        val manifest = try {
            Res.readBytes("files/${ContentManifest.FILE_NAME}").decodeToString()
        } catch (_: MissingResourceException) {
            return // this build has no bundled content
        }
        // the database file is read only when it would replace the installed one
        if (!installer.isNewer(manifest)) return
        val bytes = Res.readBytes("files/$CONTENT_DATABASE_NAME")
        val result = installer.installIfNewer(bytes, manifest)
        lastInstallResult = result
        if (result is ContentInstallResult.Installed) {
            refreshMetadata()
            _contentEpoch.value += 1
        }
    }
}
