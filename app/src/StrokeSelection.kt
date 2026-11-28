package com.example.notebook.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.notebook.domain.model.InkStroke
import kotlin.math.max
import kotlin.math.min

/** 笔迹命中测试和套索选择规则。 */
internal fun strokeBounds(stroke: InkStroke): Rect {
    if (stroke.points.isEmpty()) return Rect.Zero
    var left = Float.POSITIVE_INFINITY
    var top = Float.POSITIVE_INFINITY
    var right = Float.NEGATIVE_INFINITY
    var bottom = Float.NEGATIVE_INFINITY
    stroke.points.forEach { point ->
        left = min(left, point.x)
        top = min(top, point.y)
        right = max(right, point.x)
        bottom = max(bottom, point.y)
    }
    val radius = max(1f, stroke.width / 2f)
    return Rect(left - radius, top - radius, right + radius, bottom + radius)
}

internal fun isStrokeInLasso(stroke: InkStroke, lassoPoints: List<Offset>): Boolean {
    if (lassoPoints.size < 3) return false
    val bounds = strokeBounds(stroke)
    if (bounds.width <= 0f || bounds.height <= 0f) return false
    val candidates = listOf(
        bounds.center,
        bounds.topLeft,
        bounds.topRight,
        bounds.bottomLeft,
        bounds.bottomRight
    )
    return candidates.any { point -> isPointInPolygon(point, lassoPoints) } ||
        stroke.points.any { point -> isPointInPolygon(point, lassoPoints) }
}

internal fun isPointInPolygon(point: Offset, polygon: List<Offset>): Boolean {
    if (polygon.size < 3) return false
    var inside = false
    var previous = polygon.last()
    polygon.forEach { current ->
        val intersects = ((current.y > point.y) != (previous.y > point.y)) &&
            point.x < (previous.x - current.x) * (point.y - current.y) /
            (previous.y - current.y) + current.x
        if (intersects) inside = !inside
        previous = current
    }
    return inside
}
