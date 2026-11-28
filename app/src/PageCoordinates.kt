package com.example.notebook.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.notebook.domain.model.InkStroke
import com.example.notebook.domain.model.TextBlock
import kotlin.math.min

/** 所有页面内容统一使用 A4 比例的标准坐标，避免设备方向和画布尺寸影响数据。 */
internal const val STANDARD_PAGE_WIDTH = 595f
internal const val STANDARD_PAGE_HEIGHT = 842f
internal const val STANDARD_PAGE_ASPECT_RATIO = STANDARD_PAGE_WIDTH / STANDARD_PAGE_HEIGHT

/** 页面四周保留禁触区，减少书写和滑页时的误操作。 */
internal const val PAGE_TOUCH_INSET_X = 0f
internal const val PAGE_TOUCH_INSET_Y = 0f

/** 页面内容缩放后仍需保留的安全边距，避免笔宽和文字外框被页面边界裁掉。 */
internal const val PAGE_CONTENT_SAFE_MARGIN = 6f

internal data class PageViewport(
    val scale: Float,
    val offset: Offset
) {
    fun toCanvas(point: Offset): Offset = Offset(
        x = offset.x + point.x * scale,
        y = offset.y + point.y * scale
    )

    fun toPage(point: Offset): Offset = Offset(
        x = (point.x - offset.x) / scale,
        y = (point.y - offset.y) / scale
    )

    fun scaledLength(value: Float): Float = value * scale

    companion object {
        fun fromCanvas(width: Float, height: Float): PageViewport {
            if (width <= 0f || height <= 0f) return PageViewport(1f, Offset.Zero)
            val scale = min(width / STANDARD_PAGE_WIDTH, height / STANDARD_PAGE_HEIGHT)
            return PageViewport(
                scale = scale,
                offset = Offset(
                    x = (width - STANDARD_PAGE_WIDTH * scale) / 2f,
                    y = (height - STANDARD_PAGE_HEIGHT * scale) / 2f
                )
            )
        }
    }
}

internal fun writablePageBounds(): Rect = Rect(
    left = PAGE_TOUCH_INSET_X,
    top = PAGE_TOUCH_INSET_Y,
    right = STANDARD_PAGE_WIDTH - PAGE_TOUCH_INSET_X,
    bottom = STANDARD_PAGE_HEIGHT - PAGE_TOUCH_INSET_Y
)

internal fun clampToWritableArea(point: Offset): Offset {
    val bounds = writablePageBounds()
    return Offset(
        x = point.x.coerceIn(bounds.left, bounds.right),
        y = point.y.coerceIn(bounds.top, bounds.bottom)
    )
}

internal fun isInWritableArea(point: Offset): Boolean = writablePageBounds().contains(point)

internal fun shouldBlockFingerScroll(
    pagePoint: Offset,
    palmRejectionActive: Boolean
): Boolean = palmRejectionActive || !isInWritableArea(pagePoint)

internal fun isPositionInWritableBounds(
    position: Offset,
    writableBounds: Collection<Rect>
): Boolean = writableBounds.any { bounds -> bounds.contains(position) }

internal fun writableBoundsInCanvas(pageBounds: Rect): Rect {
    val viewport = PageViewport.fromCanvas(pageBounds.width, pageBounds.height)
    val writable = writablePageBounds()
    val topLeft = viewport.toCanvas(Offset(writable.left, writable.top))
    val bottomRight = viewport.toCanvas(Offset(writable.right, writable.bottom))
    return Rect(
        left = pageBounds.left + topLeft.x,
        top = pageBounds.top + topLeft.y,
        right = pageBounds.left + bottomRight.x,
        bottom = pageBounds.top + bottomRight.y
    )
}

/**
 * 同一页中的笔迹和文字共享一次变换，避免旧横屏像素数据各自缩放后发生相对位置错乱。
 * 新数据已经位于标准页面坐标内时保持原样。
 */
internal fun normalizePageContent(
    strokes: List<InkStroke>,
    textBlocks: List<TextBlock>
): NormalizedPageContent {
    if (strokes.isEmpty() && textBlocks.isEmpty()) {
        return NormalizedPageContent(strokes, textBlocks)
    }

    val bounds = pageContentBounds(strokes, textBlocks)
    val transform = pageContentTransform(bounds)
    if (transform.isIdentity) {
        return NormalizedPageContent(strokes, textBlocks)
    }

    return NormalizedPageContent(
        strokes = strokes.map { stroke -> stroke.transformed(transform) },
        textBlocks = textBlocks.map { block -> block.transformed(transform) }
    )
}

internal data class NormalizedPageContent(
    val strokes: List<InkStroke>,
    val textBlocks: List<TextBlock>
)

internal data class PageContentTransform(
    val scale: Float,
    val offset: Offset
) {
    val isIdentity: Boolean
        get() = scale >= 0.9999f && offset == Offset.Zero

    fun apply(point: Offset): Offset = Offset(
        x = offset.x + point.x * scale,
        y = offset.y + point.y * scale
    )

    companion object {
        val Identity = PageContentTransform(scale = 1f, offset = Offset.Zero)
    }
}

private fun pageContentTransform(bounds: Rect?): PageContentTransform {
    if (bounds == null) return PageContentTransform.Identity

    val safeBounds = Rect(
        left = PAGE_CONTENT_SAFE_MARGIN,
        top = PAGE_CONTENT_SAFE_MARGIN,
        right = STANDARD_PAGE_WIDTH - PAGE_CONTENT_SAFE_MARGIN,
        bottom = STANDARD_PAGE_HEIGHT - PAGE_CONTENT_SAFE_MARGIN
    )
    if (bounds.isInsideContentSafeArea()) return PageContentTransform.Identity

    val contentWidth = bounds.width.coerceAtLeast(1f)
    val contentHeight = bounds.height.coerceAtLeast(1f)
    val scale = min(
        1f,
        min(safeBounds.width / contentWidth, safeBounds.height / contentHeight)
    )

    val scaledLeft = bounds.left * scale
    val scaledTop = bounds.top * scale
    val scaledWidth = contentWidth * scale
    val scaledHeight = contentHeight * scale
    val targetLeft = when {
        scaledLeft < safeBounds.left -> safeBounds.left
        scaledLeft + scaledWidth > safeBounds.right -> safeBounds.right - scaledWidth
        else -> scaledLeft
    }
    val targetTop = when {
        scaledTop < safeBounds.top -> safeBounds.top
        scaledTop + scaledHeight > safeBounds.bottom -> safeBounds.bottom - scaledHeight
        else -> scaledTop
    }

    return PageContentTransform(
        scale = scale,
        offset = Offset(
            x = targetLeft - scaledLeft,
            y = targetTop - scaledTop
        )
    )
}

private fun pageContentBounds(
    strokes: List<InkStroke>,
    textBlocks: List<TextBlock>
): Rect? {
    var left = Float.POSITIVE_INFINITY
    var top = Float.POSITIVE_INFINITY
    var right = Float.NEGATIVE_INFINITY
    var bottom = Float.NEGATIVE_INFINITY

    fun include(x: Float, y: Float) {
        left = min(left, x)
        top = min(top, y)
        right = maxOf(right, x)
        bottom = maxOf(bottom, y)
    }

    strokes.forEach { stroke ->
        val radius = (stroke.width / 2f).coerceAtLeast(0.5f)
        stroke.points.forEach { point ->
            include(point.x - radius, point.y - radius)
            include(point.x + radius, point.y + radius)
        }
    }

    textBlocks.forEach { block ->
        include(block.x, block.y)
        include(
            x = block.x + estimatedGlyphWidth(block),
            y = block.y + block.fontSize * 1.4f
        )
    }

    if (!left.isFinite()) return null
    return Rect(left = left, top = top, right = right, bottom = bottom)
}

private fun estimatedGlyphWidth(block: TextBlock): Float {
    val glyph = block.text.firstOrNull() ?: return 0f
    val wideGlyph = glyph.code >= 0x2E80
    return block.fontSize * if (wideGlyph) 1f else 0.65f
}

private fun Rect.isInsideContentSafeArea(): Boolean =
    left >= PAGE_CONTENT_SAFE_MARGIN &&
        top >= PAGE_CONTENT_SAFE_MARGIN &&
        right <= STANDARD_PAGE_WIDTH - PAGE_CONTENT_SAFE_MARGIN &&
        bottom <= STANDARD_PAGE_HEIGHT - PAGE_CONTENT_SAFE_MARGIN

private fun InkStroke.transformed(transform: PageContentTransform): InkStroke =
    copy(
        points = points.map(transform::apply),
        width = (width * transform.scale).coerceAtLeast(1f)
    )

private fun TextBlock.transformed(transform: PageContentTransform): TextBlock {
    val transformedPosition = transform.apply(Offset(x, y))
    return copy(
        x = transformedPosition.x,
        y = transformedPosition.y,
        fontSize = (fontSize * transform.scale).coerceAtLeast(8f)
    )
}

/**
 * 兼容旧调用方。页面渲染统一使用 [normalizePageContent]，以保留同一页内容的相对坐标。
 */
internal fun normalizeLegacyStroke(stroke: InkStroke): InkStroke {
    return normalizePageContent(listOf(stroke), emptyList()).strokes.first()
}

internal fun normalizeLegacyTextBlock(block: TextBlock): TextBlock {
    return normalizePageContent(emptyList(), listOf(block)).textBlocks.first()
}
