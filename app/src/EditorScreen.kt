package com.example.notebook.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.notebook.domain.model.StrokeTool

private enum class LegacyEditorTool {
    PEN,
    HIGHLIGHTER,
    ERASER
}

private val legacyPalette = listOf(
    0xFF111827L,
    0xFFEF4444L,
    0xFFF59E0BL,
    0xFF10B981L,
    0xFF3B82F6L,
    0xFF8B5CF6L
)

/**
 * 单页翻页版编辑器。
 *
 * 目前导航图使用 [ContinuousEditorScreen]，本界面暂未接入，保留以作备选方案。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    noteId: String,
    onBack: () -> Unit,
    viewModel: EditorViewModel = viewModel()
) {
    val page by viewModel.page.collectAsStateWithLifecycle()
    val strokes by viewModel.strokes.collectAsStateWithLifecycle()
    val noteTitle by viewModel.noteTitle.collectAsStateWithLifecycle()
    val pages by viewModel.pages.collectAsStateWithLifecycle()

    var editorTool by remember { mutableStateOf(LegacyEditorTool.PEN) }
    var currentColor by remember { mutableLongStateOf(legacyPalette.first()) }
    var strokeWidth by remember { mutableFloatStateOf(3f) }
    var eraserSize by remember { mutableFloatStateOf(14f) }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var activeTool by remember { mutableStateOf(StrokeTool.PEN) }
    var activeColor by remember { mutableLongStateOf(legacyPalette.first()) }
    var activeWidth by remember { mutableFloatStateOf(3f) }
    var activeOpacity by remember { mutableFloatStateOf(1f) }
    var activePressures by remember { mutableStateOf<List<Float>>(emptyList()) }
    val pageId = page?.id
    val currentPageIndex = pages.indexOfFirst { it.id == pageId }.coerceAtLeast(0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    TextField(
                        value = noteTitle,
                        onValueChange = viewModel::updateTitle,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (currentPageIndex > 0) {
                                viewModel.selectPage(pages[currentPageIndex - 1].id)
                            }
                        },
                        enabled = currentPageIndex > 0
                    ) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "上一页")
                    }
                    Text(
                        text = "${currentPageIndex + 1} / ${pages.size}",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    IconButton(
                        onClick = {
                            if (currentPageIndex < pages.lastIndex) {
                                viewModel.selectPage(pages[currentPageIndex + 1].id)
                            }
                        },
                        enabled = currentPageIndex < pages.lastIndex
                    ) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "下一页")
                    }
                    IconButton(onClick = viewModel::addPage) {
                        Icon(Icons.Outlined.Add, contentDescription = "添加页面")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LegacyEditorToolbar(
                tool = editorTool,
                color = currentColor,
                width = strokeWidth,
                eraserSize = eraserSize,
                onToolChange = { editorTool = it },
                onColorChange = { currentColor = it },
                onWidthChange = { strokeWidth = it },
                onEraserSizeChange = { eraserSize = it }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(12.dp)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                    )
            ) {
                if (page == null) {
                    Text(
                        text = "正在打开",
                        modifier = Modifier.padding(24.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(pageId, editorTool, currentColor, strokeWidth, eraserSize) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val isInkPointer = down.type == PointerType.Stylus ||
                                        down.type == PointerType.Eraser
                                    if (!isInkPointer) return@awaitEachGesture
                                    down.consume()

                                    val points = mutableListOf(down.position)
                                    val pressures = mutableListOf(down.pressure)
                                    activePoints = points.toList()
                                    activePressures = pressures.toList()
                                    activeTool = when (editorTool) {
                                        LegacyEditorTool.HIGHLIGHTER -> StrokeTool.HIGHLIGHTER
                                        else -> StrokeTool.PEN
                                    }
                                    activeColor = currentColor
                                    activeWidth = strokeWidth
                                    activeOpacity = if (editorTool == LegacyEditorTool.HIGHLIGHTER) {
                                        0.35f
                                    } else {
                                        1f
                                    }

                                    var change = down
                                    while (change.pressed) {
                                        val event = awaitPointerEvent()
                                        change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        change.consume()
                                        if (change.pressed) {
                                            points += change.position
                                            pressures += change.pressure
                                            activePoints = points.toList()
                                            activePressures = pressures.toList()
                                        }
                                    }

                                    when (editorTool) {
                                        LegacyEditorTool.ERASER -> {
                                            viewModel.eraseStrokeAt(points.toList())
                                            activePoints = emptyList()
                                            activePressures = emptyList()
                                            return@awaitEachGesture
                                        }
                                        else -> Unit
                                    }

                                    viewModel.saveCurrentStroke(
                                        points = points.toList(),
                                        toolType = activeTool,
                                        color = currentColor,
                                        width = strokeWidth,
                                        opacity = activeOpacity,
                                        pressures = pressures.toList()
                                    )
                                    activePoints = emptyList()
                                    activePressures = emptyList()
                                }
                            }
                    ) {
                        drawLegacyStrokes(strokes)
                        if (activePoints.isNotEmpty()) {
                            drawLegacyActiveStroke(
                                points = activePoints,
                                color = activeColor,
                                width = activeWidth,
                                opacity = activeOpacity
                            )
                        }
                    }
                }
            }
        }
    }

}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLegacyStrokes(
    strokes: List<com.example.notebook.domain.model.InkStroke>
) {
    strokes.forEach { stroke ->
        if (stroke.points.size < 2) return@forEach
        val path = Path()
        stroke.points.forEachIndexed { index, point ->
            if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        val color = Color(stroke.color)
        val effectiveColor = if (stroke.toolType == StrokeTool.HIGHLIGHTER) {
            color.copy(alpha = 0.35f)
        } else {
            color.copy(alpha = stroke.opacity)
        }
        drawPath(
            path = path,
            color = effectiveColor,
            style = Stroke(width = stroke.width, cap = StrokeCap.Round)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLegacyActiveStroke(
    points: List<Offset>,
    color: Long,
    width: Float,
    opacity: Float
) {
    if (points.size < 2) return
    val path = Path()
    points.forEachIndexed { index, point ->
        if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    drawPath(
        path = path,
        color = Color(color).copy(alpha = opacity),
        style = Stroke(width = width, cap = StrokeCap.Round)
    )
}

@Composable
private fun LegacyEditorToolbar(
    tool: LegacyEditorTool,
    color: Long,
    width: Float,
    eraserSize: Float,
    onToolChange: (LegacyEditorTool) -> Unit,
    onColorChange: (Long) -> Unit,
    onWidthChange: (Float) -> Unit,
    onEraserSizeChange: (Float) -> Unit
) {
    Surface(
        tonalElevation = 3.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegacyToolButton(
                    icon = Icons.Outlined.Edit,
                    selected = tool == LegacyEditorTool.PEN,
                    contentDescription = "钢笔",
                    onClick = { onToolChange(LegacyEditorTool.PEN) }
                )
                LegacyToolButton(
                    icon = Icons.Outlined.BorderColor,
                    selected = tool == LegacyEditorTool.HIGHLIGHTER,
                    contentDescription = "荧光笔",
                    onClick = { onToolChange(LegacyEditorTool.HIGHLIGHTER) }
                )
                LegacyToolButton(
                    icon = Icons.Outlined.Delete,
                    selected = tool == LegacyEditorTool.ERASER,
                    contentDescription = "橡皮擦",
                    onClick = { onToolChange(LegacyEditorTool.ERASER) }
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                legacyPalette.forEach { paletteColor ->
                    LegacyColorSwatch(
                        color = paletteColor,
                        selected = paletteColor == color,
                        onClick = { onColorChange(paletteColor) }
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = if (tool == LegacyEditorTool.ERASER) "橡皮擦大小" else "笔宽",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = if (tool == LegacyEditorTool.ERASER) eraserSize else width,
                    onValueChange = if (tool == LegacyEditorTool.ERASER) {
                        onEraserSizeChange
                    } else {
                        onWidthChange
                    },
                    valueRange = if (tool == LegacyEditorTool.ERASER) 4f..48f else 1f..12f,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun LegacyColorSwatch(
    color: Long,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(color))
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "当前颜色",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun LegacyToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    val background = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(background)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}
