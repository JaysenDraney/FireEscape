package org.fireescape.launcher.trust

import org.fireescape.model.DataHandoverPolicy
import org.fireescape.model.DataLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** M3.1 L1: the data log persists handovers newest-first and survives a corrupt file. */
class DataLogStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun logFile() = File(folder.root, "data-log.json")

    @Test
    fun missingFileReadsBackEmpty() {
        assertTrue(DataLogStore(logFile()).list().isEmpty())
    }

    @Test
    fun recordThenListNewestFirst() {
        val store = DataLogStore(logFile())
        store.record("org.example.a", "A", DataLevel.CANDIDATE_POOL, "2026-12-03T10:00:00Z")
        store.record("org.example.b", "B", DataLevel.PLUS_RATINGS, "2026-12-03T10:05:00Z")
        store.record("org.example.c", "C", DataLevel.PLUS_WATCH_HISTORY, "2026-12-03T10:10:00Z")
        val entries = store.list()
        assertEquals(
            listOf("org.example.c", "org.example.b", "org.example.a"),
            entries.map { it.providerPackage },
        )
        assertEquals(
            listOf(DataLevel.PLUS_WATCH_HISTORY, DataLevel.PLUS_RATINGS, DataLevel.CANDIDATE_POOL),
            entries.map { it.dataLevel },
        )
        assertEquals(
            listOf("2026-12-03T10:10:00Z", "2026-12-03T10:05:00Z", "2026-12-03T10:00:00Z"),
            entries.map { it.timestampIso },
        )
    }

    @Test
    fun recordDefaultsTheTimestamp() {
        val store = DataLogStore(logFile())
        store.record("org.example.a", "A", DataLevel.CANDIDATE_POOL)
        assertTrue(store.list().single().timestampIso.isNotBlank())
    }

    @Test
    fun clearEmptiesTheLog() {
        val store = DataLogStore(logFile())
        store.record("org.example.a", "A", DataLevel.CANDIDATE_POOL)
        store.clear()
        assertTrue(store.list().isEmpty())
    }

    @Test
    fun entriesSurviveAFreshStoreInstance() {
        val file = logFile()
        DataLogStore(file).record("org.example.a", "A", DataLevel.PLUS_RATINGS, "2026-12-03T10:00:00Z")
        val entries = DataLogStore(file).list()
        assertEquals(1, entries.size)
        assertEquals("org.example.a", entries[0].providerPackage)
        assertEquals(DataLevel.PLUS_RATINGS, entries[0].dataLevel)
    }

    @Test
    fun logIsCappedAtMaxEntries() {
        val store = DataLogStore(logFile())
        repeat(DataHandoverPolicy.MAX_ENTRIES + 1) { i ->
            store.record("org.example.p$i", "P$i", DataLevel.CANDIDATE_POOL)
        }
        val entries = store.list()
        assertEquals(DataHandoverPolicy.MAX_ENTRIES, entries.size)
        // Newest first: the last recorded entry leads, the first one fell off the end.
        assertEquals("org.example.p200", entries.first().providerPackage)
        assertTrue(entries.none { it.providerPackage == "org.example.p0" })
    }

    @Test
    fun corruptFileReadsBackEmptyAndIsReplacedOnRecord() {
        val file = logFile()
        file.writeText("this is not json{")
        val store = DataLogStore(file)
        assertTrue(store.list().isEmpty())
        store.record("org.example.a", "A", DataLevel.CANDIDATE_POOL, "2026-12-03T10:00:00Z")
        assertEquals(1, DataLogStore(file).list().size)
    }
}
