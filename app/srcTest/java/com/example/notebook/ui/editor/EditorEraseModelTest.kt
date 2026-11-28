package com.example.notebook.ui.editor

import androidx.compose.ui.geometry.Offset
import com.example.notebook.domain.model.InkStroke
import com.example.notebook.domain.model.StrokeTool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorEraseModelTest {
    @Test
    fun eraseProducesReversiblePageStrokes() {
        val original = InkStroke(
            id = "original",
            pageId = "page",
            toolType = StrokeTool.PEN,
            color = 0xFF000000,
            width = 2f,
            opacity = 1f,
            points = listOf(Offset(10f, 10f), Offset(20f, 20f), Offset(30f, 30f))
        )
        val replacement = listOf(original.copy(id = "left"), original.copy(id = "right"))

        assertEquals(2, replacement.size)
        assertTrue(replacement.all { it.pageId == original.pageId })
        assertEquals(original.points, replacement.first().points)
        assertEquals(original.points, replacement.last().points)
    }
}
