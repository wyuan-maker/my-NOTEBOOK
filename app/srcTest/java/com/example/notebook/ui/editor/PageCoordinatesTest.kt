package com.example.notebook.ui.editor

import androidx.compose.ui.geometry.Offset
import com.example.notebook.domain.model.InkStroke
import com.example.notebook.domain.model.StrokeTool
import com.example.notebook.domain.model.TextBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageCoordinatesTest {

    @Test
    fun transform_roundTripKeepsOriginalPoint() {
        val viewport = PageViewport.fromCanvas(
            width = STANDARD_PAGE_WIDTH * 2f,
            height = STANDARD_PAGE_HEIGHT * 2f
        )
        val canvasPoint = Offset(1180f, 320f)
        val pagePoint = viewport.toPage(canvasPoint)
        val restored = viewport.toCanvas(pagePoint)

        assertEquals(canvasPoint.x, restored.x, 0.001f)
        assertEquals(canvasPoint.y, restored.y, 0.001f)
        assertTrue(pagePoint.x in 0f..STANDARD_PAGE_WIDTH)
        assertTrue(pagePoint.y in 0f..STANDARD_PAGE_HEIGHT)
    }

    @Test
    fun pointWrittenNearEdgeInLandscapeStillVisibleInPortrait() {
        val landscape = PageViewport.fromCanvas(
            width = STANDARD_PAGE_WIDTH * 2f,
            height = STANDARD_PAGE_HEIGHT * 2f
        )
        val portrait = PageViewport.fromCanvas(
            width = STANDARD_PAGE_WIDTH,
            height = STANDARD_PAGE_HEIGHT
        )

        val pagePoint = landscape.toPage(Offset(1180f, 420f))
        val portraitPoint = portrait.toCanvas(pagePoint)

        assertTrue(portraitPoint.x <= STANDARD_PAGE_WIDTH)
        assertTrue(portraitPoint.y <= STANDARD_PAGE_HEIGHT)
    }

    @Test
    fun legacyPixelStrokeIsScaledBackInsideStandardPage() {
        val stroke = InkStroke(
            id = "legacy",
            pageId = "page",
            toolType = StrokeTool.PEN,
            color = 0xFF000000,
            width = 8f,
            opacity = 1f,
            points = listOf(Offset(1180f, 420f), Offset(1190f, 480f))
        )

        val normalized = normalizeLegacyStroke(stroke)

        assertTrue(
            normalized.points.maxOf { it.x } <=
                STANDARD_PAGE_WIDTH - PAGE_CONTENT_SAFE_MARGIN
        )
        assertTrue(
            normalized.points.maxOf { it.y } <=
                STANDARD_PAGE_HEIGHT - PAGE_CONTENT_SAFE_MARGIN
        )
    }

    @Test
    fun legacyPageContentUsesOneTransformForEveryItem() {
        val leftStroke = InkStroke(
            id = "left",
            pageId = "page",
            toolType = StrokeTool.PEN,
            color = 0xFF000000,
            width = 4f,
            opacity = 1f,
            points = listOf(Offset(80f, 120f), Offset(100f, 140f))
        )
        val rightStroke = InkStroke(
            id = "right",
            pageId = "page",
            toolType = StrokeTool.PEN,
            color = 0xFF000000,
            width = 4f,
            opacity = 1f,
            points = listOf(Offset(1180f, 120f), Offset(1190f, 140f))
        )
        val textBlock = TextBlock(
            id = "text",
            pageId = "page",
            x = 1190f,
            y = 180f,
            text = "边缘文字",
            color = 0xFF000000,
            fontSize = 24f
        )

        val normalized = normalizePageContent(
            strokes = listOf(leftStroke, rightStroke),
            textBlocks = listOf(textBlock)
        )
        val normalizedLeft = normalized.strokes.first { it.id == leftStroke.id }
        val normalizedRight = normalized.strokes.first { it.id == rightStroke.id }
        val normalizedText = normalized.textBlocks.single()
        val originalStrokeDistance = rightStroke.points.first().x - leftStroke.points.first().x
        val normalizedStrokeDistance = normalizedRight.points.first().x -
            normalizedLeft.points.first().x
        val scale = normalizedStrokeDistance / originalStrokeDistance

        assertEquals(
            (textBlock.x - rightStroke.points.first().x) * scale,
            normalizedText.x - normalizedRight.points.first().x,
            0.001f
        )
        assertTrue(scale > 0f && scale < 1f)
        assertTrue(
            normalized.strokes.flatMap { it.points }.all { point ->
                point.x >= PAGE_CONTENT_SAFE_MARGIN &&
                    point.x <= STANDARD_PAGE_WIDTH - PAGE_CONTENT_SAFE_MARGIN
            }
        )
    }

    @Test
    fun writableBoundsExcludesEdgeAndClampsInkBackInside() {
        val clamped = clampToWritableArea(Offset(0f, 0f))
        val bounds = writablePageBounds()

        assertEquals(bounds.left, clamped.x, 0.001f)
        assertEquals(bounds.top, clamped.y, 0.001f)
        assertTrue(isInWritableArea(Offset(4f, 4f)))
        assertTrue(isInWritableArea(Offset(bounds.center.x, bounds.center.y)))
    }

    @Test
    fun palmRejectionBlocksFingerScrollInsideWritableArea() {
        val center = writablePageBounds().center

        assertFalse(shouldBlockFingerScroll(center, palmRejectionActive = false))
        assertTrue(shouldBlockFingerScroll(center, palmRejectionActive = true))
        assertFalse(shouldBlockFingerScroll(Offset(4f, 4f), palmRejectionActive = false))
    }

    @Test
    fun fingerNavigationOnlyStartsInsideVisibleWritablePageBounds() {
        val pageBounds = androidx.compose.ui.geometry.Rect(
            left = 20f,
            top = 100f,
            right = 460f,
            bottom = 720f
        )

        assertTrue(
            isPositionInWritableBounds(
                position = Offset(200f, 300f),
                writableBounds = listOf(pageBounds)
            )
        )
        assertFalse(
            isPositionInWritableBounds(
                position = Offset(10f, 300f),
                writableBounds = listOf(pageBounds)
            )
        )
    }
}
