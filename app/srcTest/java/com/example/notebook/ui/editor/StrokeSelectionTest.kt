package com.example.notebook.ui.editor

import androidx.compose.ui.geometry.Offset
import com.example.notebook.domain.model.InkStroke
import com.example.notebook.domain.model.StrokeTool
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrokeSelectionTest {
    private fun stroke(points: List<Offset>) = InkStroke(
        id = "stroke",
        pageId = "page",
        toolType = StrokeTool.PEN,
        color = 0xFF000000,
        width = 2f,
        opacity = 1f,
        points = points
    )

    @Test
    fun lassoSelectsStrokeWhenItsBoundsAreCovered() {
        val selected = stroke(listOf(Offset(40f, 40f), Offset(50f, 50f)))
        val outside = stroke(listOf(Offset(120f, 120f), Offset(130f, 130f)))
        val lasso = listOf(
            Offset(20f, 20f),
            Offset(80f, 20f),
            Offset(80f, 80f),
            Offset(20f, 80f)
        )

        assertTrue(isStrokeInLasso(selected, lasso))
        assertFalse(isStrokeInLasso(outside, lasso))
    }

    @Test
    fun polygonBoundaryAndDegenerateLassoAreSafe() {
        val point = Offset(50f, 50f)
        val square = listOf(
            Offset(0f, 0f),
            Offset(100f, 0f),
            Offset(100f, 100f),
            Offset(0f, 100f)
        )

        assertTrue(isPointInPolygon(point, square))
        assertFalse(isPointInPolygon(point, listOf(point, point)))
    }
}
