package com.blankpages.trackify

import com.blankpages.trackify.domain.CourierNote
import com.blankpages.trackify.domain.TrackifyEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteSortingTest {

    private val sampleNotes = listOf(
        CourierNote(
            id = 1,
            title = "Alpha Note",
            content = "Content A",
            isPinned = false,
            isResolved = false,
            updatedAt = "2026-11-01",
        ),
        CourierNote(
            id = 2,
            title = "Beta Note",
            content = "Content B",
            isPinned = true,
            isResolved = false,
            updatedAt = "2026-11-03",
        ),
        CourierNote(
            id = 3,
            title = "Gamma Note",
            content = "Content C",
            isPinned = false,
            isResolved = true,
            updatedAt = "2026-11-02",
        ),
    )

    @Test
    fun testFilterNotesActive() {
        val active = TrackifyEngine.filterNotes(sampleNotes, query = "", filterMode = 1)
        assertEquals(2, active.size)
        assertEquals(listOf(1, 2), active.map { it.id })
    }

    @Test
    fun testFilterNotesResolved() {
        val resolved = TrackifyEngine.filterNotes(sampleNotes, query = "", filterMode = 2)
        assertEquals(1, resolved.size)
        assertEquals(3, resolved.first().id)
    }

    @Test
    fun testFilterNotesSearchQuery() {
        val search = TrackifyEngine.filterNotes(sampleNotes, query = "Beta", filterMode = 0)
        assertEquals(1, search.size)
        assertEquals(2, search.first().id)
    }
}
