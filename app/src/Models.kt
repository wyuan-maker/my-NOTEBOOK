package com.example.notebook.domain.model

import androidx.compose.ui.geometry.Offset

enum class StrokeTool {
    PEN,
    HIGHLIGHTER
}

data class InkStroke(
    val id: String,
    val pageId: String,
    val toolType: StrokeTool,
    val color: Long,
    val width: Float,
    val opacity: Float,
    val points: List<Offset>,
    val pressures: List<Float> = emptyList()
)

data class TextBlock(
    val id: String,
    val pageId: String,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Long,
    val fontSize: Float
)

data class StrokeSegment(
    val points: List<Offset>,
    val pressures: List<Float>
)
