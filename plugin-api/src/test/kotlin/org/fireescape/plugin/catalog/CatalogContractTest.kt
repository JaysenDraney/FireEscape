package org.fireescape.plugin.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** M2.4 L1: catalog contract parsing and cross-provider result merging. */
class CatalogContractTest {

    private fun title(id: String, name: String = "Name $id", year: Int = 2020, kind: String = "movie") =
        CatalogTitle(id, name, year, kind, "")

    private fun expectRejection(fragment: String, titles: List<CatalogTitle>) {
        try {
            CatalogContract.validateTitles(titles)
            fail("expected rejection: $fragment")
        } catch (e: IllegalArgumentException) {
            assertTrue("message '${e.message}' should mention '$fragment'", e.message!!.contains(fragment))
        }
    }

    @Test
    fun validTitlesPass() {
        val titles = listOf(title("a"), title("b", kind = "show"))
        assertEquals(titles, CatalogContract.validateTitles(titles))
    }

    @Test
    fun blankIdIsRejected() {
        expectRejection("title id is blank", listOf(title(" ")))
    }

    @Test
    fun blankNameIsRejected() {
        expectRejection("title name is blank", listOf(title("a", name = " ")))
    }

    @Test
    fun unknownKindIsRejected() {
        expectRejection("kind must be movie or show", listOf(title("a", kind = "game")))
    }

    @Test
    fun negativeYearIsRejected() {
        expectRejection("year must not be negative", listOf(title("a", year = -1)))
    }

    @Test
    fun duplicateIdsAreRejected() {
        expectRejection("duplicate title id", listOf(title("a"), title("a")))
    }

    @Test
    fun mergeDropsDuplicatesAndKeepsProviderOrder() {
        val first = listOf(title("a", name = "Dune", year = 2021), title("b", name = "Arrival"))
        val second = listOf(title("x", name = "dune ", year = 2021), title("y", name = "Blade"))
        val merged = CatalogContract.mergeResults(listOf(first, second))
        assertEquals(listOf("a", "b", "y"), merged.map { it.id })
    }

    @Test
    fun mergeKeepsSameNameOfDifferentYearOrKind() {
        val first = listOf(title("a", name = "Dune", year = 2021))
        val second = listOf(title("x", name = "Dune", year = 1984), title("y", name = "Dune", year = 2021, kind = "show"))
        val merged = CatalogContract.mergeResults(listOf(first, second))
        assertEquals(listOf("a", "x", "y"), merged.map { it.id })
    }

    @Test
    fun mergeOfEmptyProvidersIsEmpty() {
        assertEquals(emptyList<CatalogTitle>(), CatalogContract.mergeResults(listOf(emptyList(), emptyList())))
    }
}
