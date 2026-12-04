package org.fireescape.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** M3.1 L1: the handover log records every level, newest first, capped, and survives corruption. */
class DataHandoverLogTest {

    private fun handover(
        id: String,
        level: DataLevel = DataLevel.CANDIDATE_POOL,
        timestamp: String = "2026-12-03T10:00:00Z",
    ) = DataHandover("org.example.$id", "Example $id", level, timestamp)

    private fun recordAll(
        entries: List<DataHandover>,
        maxEntries: Int = DataHandoverPolicy.MAX_ENTRIES,
    ): List<DataHandover> = entries.fold(emptyList()) { log, entry ->
        DataHandoverPolicy.record(log, entry, maxEntries)
    }

    @Test
    fun recordKeepsNewestFirst() {
        val log = recordAll(listOf(handover("a"), handover("b"), handover("c")))
        assertEquals(
            listOf("org.example.c", "org.example.b", "org.example.a"),
            log.map { it.providerPackage },
        )
    }

    @Test
    fun recordsEveryDataLevel() {
        val log = recordAll(
            listOf(
                handover("pool", DataLevel.CANDIDATE_POOL),
                handover("ratings", DataLevel.PLUS_RATINGS),
                handover("history", DataLevel.PLUS_WATCH_HISTORY),
            ),
        )
        assertEquals(
            setOf(DataLevel.CANDIDATE_POOL, DataLevel.PLUS_RATINGS, DataLevel.PLUS_WATCH_HISTORY),
            log.map { it.dataLevel }.toSet(),
        )
    }

    @Test
    fun trimsAtCustomMaxEntries() {
        val log = recordAll(
            listOf(handover("a"), handover("b"), handover("c"), handover("d"), handover("e")),
            maxEntries = 3,
        )
        assertEquals(3, log.size)
        assertEquals(
            listOf("org.example.e", "org.example.d", "org.example.c"),
            log.map { it.providerPackage },
        )
    }

    @Test
    fun trimsAtTheDefaultCap() {
        assertEquals(200, DataHandoverPolicy.MAX_ENTRIES)
        val entries = (1..(DataHandoverPolicy.MAX_ENTRIES + 1)).map { handover("p$it") }
        val log = recordAll(entries)
        assertEquals(DataHandoverPolicy.MAX_ENTRIES, log.size)
        assertEquals("org.example.p201", log.first().providerPackage)
        assertFalse(log.any { it.providerPackage == "org.example.p1" })
    }

    @Test
    fun jsonRoundTrip() {
        val entries = recordAll(
            listOf(
                handover("pool", DataLevel.CANDIDATE_POOL, "2026-12-03T10:00:00Z"),
                handover("ratings", DataLevel.PLUS_RATINGS, "2026-12-03T10:05:00Z"),
                handover("history", DataLevel.PLUS_WATCH_HISTORY, "2026-12-03T10:10:00Z"),
            ),
        )
        assertEquals(entries, DataHandoverPolicy.fromJson(DataHandoverPolicy.toJson(entries)))
    }

    @Test
    fun corruptJsonFallsBackToEmpty() {
        assertTrue(DataHandoverPolicy.fromJson("this is not json").isEmpty())
        assertTrue(DataHandoverPolicy.fromJson("").isEmpty())
        // Well-formed JSON that is not a log reads back empty too.
        assertTrue(DataHandoverPolicy.fromJson("[1,2,3]").isEmpty())
        assertTrue(
            DataHandoverPolicy.fromJson(
                "[{\"providerPackage\":\"p\",\"providerName\":\"n\"," +
                    "\"dataLevel\":\"BOGUS\",\"timestampIso\":\"t\"}]",
            ).isEmpty(),
        )
    }
}
