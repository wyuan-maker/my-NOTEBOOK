package com.example.notebook.ui.editor

import com.example.notebook.domain.model.EditorCommand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorHistoryTest {
    @Test
    fun recordClearsRedoAndUndoRestoresPreviousCommand() {
        val history = EditorHistory()
        val first = EditorCommand.MovePages(listOf("a"), listOf("b"))
        val second = EditorCommand.MovePages(listOf("b"), listOf("a"))

        history.record(first)
        history.record(second)
        assertTrue(history.canUndo)
        assertFalse(history.canRedo)

        assertEquals(second, history.undo())
        assertTrue(history.canRedo)
        assertEquals(second, history.redo())
        assertFalse(history.canRedo)
    }

    @Test
    fun capacityDropsOldestCommand() {
        val history = EditorHistory(capacity = 1)
        val first = EditorCommand.MovePages(listOf("a"), listOf("b"))
        val second = EditorCommand.MovePages(listOf("b"), listOf("c"))

        history.record(first)
        history.record(second)

        assertEquals(second, history.undo())
        assertFalse(history.canUndo)
    }
}
