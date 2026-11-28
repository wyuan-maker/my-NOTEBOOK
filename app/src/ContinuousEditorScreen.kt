package com.example.notebook.ui.editor

import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.notebook.data.local.entity.PageEntity
import com.example.notebook.domain.model.InkStroke
import com.example.notebook.domain.model.StrokeSegment
import com.example.notebook.domain.model.StrokeTool
import com.example.notebook.ui.CategoryManagerSheet
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class EditorTool { PEN, HIGHLIGHTER, ERASER }
private val editorPalette = listOf(0xFF111827L, 0xFFEF4444L, 0xFFF59E0BL, 0xFF10B981L, 0xFF3B82F6L, 0xFF8B5CF6L)
private const val PALM_REJECTION_COOLDOWN_MS = 450L
private const val PALM_CONTACT_SIZE_THRESHOLD = 0.28f

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun ContinuousEditorScreen(noteId: String, onBack: () -> Unit, viewModel: EditorViewModel = viewModel()) {
    val pages by viewModel.pages.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val noteFolderId by viewModel.noteFolderId.collectAsStateWithLifecycle()
    val paperMode by viewModel.paperMode.collectAsStateWithLifecycle()
    val noteTitle by viewModel.noteTitle.collectAsStateWithLifecycle()
    val saveStatus by viewModel.saveStatus.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    var selectedStrokeCount by remember { mutableStateOf(0) }
    var currentPageId by remember { mutableStateOf<String?>(null) }
    var tool by remember { mutableStateOf(EditorTool.PEN) }
    var currentColor by remember { mutableLongStateOf(editorPalette.first()) }
    var strokeWidth by remember { mutableFloatStateOf(3f) }
    var eraserSize by remember { mutableFloatStateOf(14f) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var showOverview by remember { mutableStateOf(false) }
    var editingTitle by remember { mutableStateOf(false) }
    var palmRejectionActive by remember { mutableStateOf(false) }
    var palmResetJob by remember { mutableStateOf<Job?>(null) }
    val titleFocusRequester = remember { FocusRequester() }
    val overviewScope = rememberCoroutineScope()
    val screenScope = rememberCoroutineScope()
    val pageOffsets = remember { mutableMapOf<String, Int>() }
    val pageWritableBounds = remember { mutableStateMapOf<String, Rect>() }
    val editorCoordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val palmState = rememberUpdatedState(palmRejectionActive)
    val scrollState = rememberScrollState()
    var previousPageCount by remember { mutableStateOf(pages.size) }

    fun updatePalmRejection(active: Boolean) {
        palmResetJob?.cancel()
        if (active) palmRejectionActive = true else palmResetJob = screenScope.launch {
            delay(PALM_REJECTION_COOLDOWN_MS)
            palmRejectionActive = false
        }
    }
    LaunchedEffect(pages.size) {
        if (pages.size > previousPageCount) scrollState.scrollTo(scrollState.maxValue)
        previousPageCount = pages.size
    }
    LaunchedEffect(editingTitle) { if (editingTitle) titleFocusRequester.requestFocus() }

    Scaffold(topBar = {
        Column {
            TopAppBar(title = {
                if (editingTitle) {
                    TextField(noteTitle, viewModel::updateTitle, singleLine = true, textStyle = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.fillMaxWidth().focusRequester(titleFocusRequester)
                            .onFocusChanged { if (!it.isFocused) editingTitle = false })
                } else {
                    Column(Modifier.fillMaxWidth().clickable { editingTitle = true }) {
                        Text(noteTitle, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(folders.firstOrNull { it.id == noteFolderId }?.name ?: "未分类", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }, navigationIcon = {
                IconButton(onBack) { Icon(Icons.Outlined.ArrowBack, contentDescription = "返回") }
            }, actions = {
                IconButton({ showOverview = true }) { Icon(Icons.Outlined.GridView, contentDescription = "页面全览") }
                IconButton({ showCategorySheet = true }) { Icon(Icons.Outlined.FolderOpen, contentDescription = "分类") }
                IconButton(viewModel::addPage) { Icon(Icons.Outlined.Add, contentDescription = "添加页面") }
            })
            EditorToolbar(tool, currentColor, strokeWidth, eraserSize, paperMode, { tool = it }, { currentColor = it }, { strokeWidth = it }, { eraserSize = it }, {
                viewModel.setPaperMode(if (it && paperMode.isEyeCare) PaperMode.RULED_EYE_CARE else if (it) PaperMode.RULED else if (paperMode.isEyeCare) PaperMode.BLANK_EYE_CARE else PaperMode.BLANK)
            }, {
                viewModel.setPaperMode(if (it && paperMode.isRuled) PaperMode.RULED_EYE_CARE else if (it) PaperMode.BLANK_EYE_CARE else if (paperMode.isRuled) PaperMode.RULED else PaperMode.BLANK)
            })
        }
    }) { paddingValues ->
        Box(Modifier.fillMaxSize().padding(paddingValues)) {
            if (pages.isEmpty()) Text("正在打开", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) else {
                Column(Modifier.fillMaxSize().onGloballyPositioned { editorCoordinates[0] = it }
                    .verticalScroll(scrollState).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    pages.forEach { page ->
                        val pageStrokes by remember(page.id) { viewModel.strokesForPage(page.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
                        ContinuousPage(page, pageStrokes, paperMode, tool, currentColor, strokeWidth, eraserSize, palmRejectionActive,
                            { pageOffsets[page.id] = it }, { pageWritableBounds[page.id] = it }, ::updatePalmRejection, viewModel)
                    }
                }
            }
        }
    }
    if (showCategorySheet) CategoryManagerSheet(folders, noteFolderId, { viewModel.selectFolder(it); showCategorySheet = false }, viewModel::createFolder, viewModel::renameFolder, { showCategorySheet = false })
    if (showOverview) PageOverviewSheet(pages, paperMode, viewModel, {
        overviewScope.launch { scrollState.animateScrollTo(pageOffsets[it] ?: 0) }
        showOverview = false
    }, { showOverview = false })
}
@Composable
private fun ContinuousPage(
    page: PageEntity,
    strokes: List<InkStroke>,
    paperMode: PaperMode,
    tool: EditorTool,
    color: Long,
    width: Float,
    eraserSize: Float,
    palmRejectionActive: Boolean,
    onPagePositioned: (Int) -> Unit,
    onWritableBoundsChanged: (Rect) -> Unit,
    onStylusInteractionChanged: (Boolean) -> Unit,
    viewModel: EditorViewModel
) {
    var activePoints by remember(page.id) { mutableStateOf<List<Offset>>(emptyList()) }
    var activeColor by remember(page.id) { mutableLongStateOf(color) }
    var activeWidth by remember(page.id) { mutableFloatStateOf(width) }
    var activeOpacity by remember(page.id) { mutableFloatStateOf(1f) }
    var activePressures by remember(page.id) { mutableStateOf<List<Float>>(emptyList()) }
    var eraserPoints by remember(page.id) { mutableStateOf<List<Offset>>(emptyList()) }
    var eraserGestureActive by remember(page.id) { mutableStateOf(false) }
    var pendingErasedStrokeIds by remember(page.id) { mutableStateOf<Set<String>>(emptySet()) }
    var pendingErasedStrokes by remember(page.id) { mutableStateOf<List<InkStroke>>(emptyList()) }
    var erasedStrokesOverride by remember(page.id) { mutableStateOf<List<InkStroke>?>(null) }
    val normalizedStrokes = remember(strokes, erasedStrokesOverride) { normalizePageContent(erasedStrokesOverride ?: strokes, emptyList()).strokes }
    val renderedStrokes = normalizedStrokes
    val toolState = rememberUpdatedState(tool)
    val colorState = rememberUpdatedState(color)
    val widthState = rememberUpdatedState(width)
    val eraserSizeState = rememberUpdatedState(eraserSize)
    val palmState = rememberUpdatedState(palmRejectionActive)
    val strokesState = rememberUpdatedState(normalizedStrokes)
    val visibleStrokes = remember(normalizedStrokes, eraserPoints, eraserSize) {
        if (eraserPoints.isEmpty()) renderedStrokes else renderedStrokes.flatMap { stroke ->
            splitStrokeForDisplay(stroke, eraserPoints, eraserSize).map { stroke.copy(points = it.points, pressures = it.pressures) }
        }
    }
    Box(Modifier.fillMaxWidth().aspectRatio(STANDARD_PAGE_ASPECT_RATIO)
        .onGloballyPositioned {
            onPagePositioned(it.positionInParent().y.roundToInt())
            onWritableBoundsChanged(writableBoundsInCanvas(it.boundsInRoot()))
        }.clip(RoundedCornerShape(4.dp)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
        .background(paperBackgroundColor(paperMode))) {
        Canvas(Modifier.fillMaxSize().handwritingInput(
            scrollState = rememberScrollState(),
            onStylusInteractionChanged = onStylusInteractionChanged,
            onStylusDown = { point -> point.consume() },
            onStylusMove = { change -> change.consume() },
            onStylusUp = { change -> change.consume() }
        )) {
            val viewport = PageViewport.fromCanvas(size.width, size.height)
            drawRuledLines(paperMode, viewport); drawStrokes(visibleStrokes, viewport)
            if (activePoints.isNotEmpty()) drawActiveStroke(activePoints, activeColor, activeWidth, activeOpacity, activePressures, viewport)
            if (eraserGestureActive && eraserPoints.isNotEmpty()) drawEraserTrail(viewport.toCanvas(eraserPoints.last()), viewport.scaledLength(eraserSize))
        }
    }
}

private suspend fun AwaitPointerEventScope.swallowGesture(down: PointerInputChange) {
    down.consume(); var change = down
    while (change.pressed) {
        change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break; change.consume()
    }
}

private fun splitStrokeForDisplay(stroke: InkStroke, eraserPoints: List<Offset>, eraserSize: Float): List<StrokeSegment> {
    val threshold = maxOf(eraserSize, stroke.width + 8f); val thresholdSquared = threshold * threshold
    val keep = stroke.points.map { point -> eraserPoints.none { val dx = point.x - it.x; val dy = point.y - it.y; dx * dx + dy * dy <= thresholdSquared } }
    val segments = mutableListOf<StrokeSegment>(); var points = mutableListOf<Offset>(); var pressures = mutableListOf<Float>()
    stroke.points.forEachIndexed { index, point ->
        if (keep[index]) { points += point; pressures += stroke.pressures.getOrElse(index) { 1f } } else if (points.isNotEmpty()) {
            segments += StrokeSegment(points, pressures); points = mutableListOf(); pressures = mutableListOf()
        }
    }
    if (points.isNotEmpty()) segments += StrokeSegment(points, pressures)
    return segments
}
private fun paperBackgroundColor(mode: PaperMode): Color = if (mode.isEyeCare) Color(0xFFF6F0DC) else Color.White

private fun DrawScope.drawRuledLines(mode: PaperMode, viewport: PageViewport) {
    if (!mode.isRuled) return
    var y = 36f
    while (y < STANDARD_PAGE_HEIGHT) {
        drawLine(Color(0xFFCBD5E1), viewport.toCanvas(Offset(0f, y)), viewport.toCanvas(Offset(STANDARD_PAGE_WIDTH, y)), strokeWidth = viewport.scaledLength(1f).coerceAtLeast(1f))
        y += 36f
    }
}

private fun DrawScope.drawStrokes(strokes: List<InkStroke>, viewport: PageViewport) = strokes.forEach { drawStroke(it, viewport) }

private fun DrawScope.drawStroke(stroke: InkStroke, viewport: PageViewport) {
    if (stroke.points.size < 2) return
    val path = Path()
    stroke.points.forEachIndexed { index, point ->
        val canvas = viewport.toCanvas(point)
        if (index == 0) path.moveTo(canvas.x, canvas.y) else path.lineTo(canvas.x, canvas.y)
    }
    val alpha = if (stroke.toolType == StrokeTool.HIGHLIGHTER) 0.35f else stroke.opacity
    stroke.points.indices.drop(1).forEach { index -> val pressure = stroke.pressures.getOrElse(index) { 1f }.coerceIn(0.25f, 1.5f); drawLine(Color(stroke.color).copy(alpha = alpha), viewport.toCanvas(stroke.points[index - 1]), viewport.toCanvas(stroke.points[index]), strokeWidth = viewport.scaledLength(stroke.width * pressure).coerceAtLeast(1f), cap = StrokeCap.Round) }
}

private fun DrawScope.drawActiveStroke(points: List<Offset>, color: Long, width: Float, opacity: Float, pressures: List<Float>, viewport: PageViewport) {
    if (points.size < 2) return
    val path = Path()
    points.forEachIndexed { index, point ->
        val canvas = viewport.toCanvas(point)
        if (index == 0) path.moveTo(canvas.x, canvas.y) else path.lineTo(canvas.x, canvas.y)
    }
    points.indices.drop(1).forEach { index -> val pressure = pressures.getOrElse(index) { 1f }.coerceIn(0.25f, 1.5f); drawLine(Color(color).copy(alpha = opacity), viewport.toCanvas(points[index - 1]), viewport.toCanvas(points[index]), strokeWidth = viewport.scaledLength(width * pressure).coerceAtLeast(1f), cap = StrokeCap.Round) }
}

private fun DrawScope.drawEraserTrail(point: Offset, radiusPx: Float) {
    drawCircle(Color(0xFFCBD5E1).copy(alpha = 0.5f), radiusPx, center = point)
}

@Composable
private fun EditorToolbar(
    tool: EditorTool,
    color: Long,
    width: Float,
    eraserSize: Float,
    paperMode: PaperMode,
    onToolChange: (EditorTool) -> Unit,
    onColorChange: (Long) -> Unit,
    onWidthChange: (Float) -> Unit,
    onEraserSizeChange: (Float) -> Unit,
    onRuledChange: (Boolean) -> Unit,
    onEyeCareChange: (Boolean) -> Unit
) {
    Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolButton(Icons.Outlined.Edit, tool == EditorTool.PEN, "钢笔") { onToolChange(EditorTool.PEN) }
                ToolButton(Icons.Outlined.BorderColor, tool == EditorTool.HIGHLIGHTER, "荧光笔") { onToolChange(EditorTool.HIGHLIGHTER) }
                ToolButton(Icons.Outlined.Delete, tool == EditorTool.ERASER, "橡皮擦") { onToolChange(EditorTool.ERASER) }
                ToolbarDivider()
                editorPalette.forEach { ColorSwatch(it, it == color) { onColorChange(it) } }
                ToolbarDivider()
                Text(if (tool == EditorTool.ERASER) "橡皮" else "笔宽", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = if (tool == EditorTool.ERASER) eraserSize else width, onValueChange = if (tool == EditorTool.ERASER) onEraserSizeChange else onWidthChange, valueRange = if (tool == EditorTool.ERASER) 8f..64f else 1f..12f, modifier = Modifier.width(152.dp))
                ToolbarDivider()
                ToolbarToggle("横线", paperMode.isRuled) { onRuledChange(!paperMode.isRuled) }
                ToolbarToggle("护眼", paperMode.isEyeCare) { onEyeCareChange(!paperMode.isEyeCare) }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable private fun ToolbarDivider() { Box(Modifier.width(1.dp).height(28.dp).background(MaterialTheme.colorScheme.outlineVariant)) }

@Composable
private fun ToolbarToggle(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(shape = CircleShape, color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.clip(CircleShape).clickable(onClick = onClick)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp))
    }
}

@Composable
private fun ColorSwatch(color: Long, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(28.dp).clip(CircleShape).background(Color(color)).border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        if (selected) Icon(Icons.Outlined.Check, contentDescription = "当前颜色", tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ToolButton(icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, contentDescription: String, onClick: () -> Unit) {
    IconButton(onClick, modifier = Modifier.size(40.dp).clip(CircleShape).background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)) {
        Icon(icon, contentDescription = contentDescription, tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PageOverviewSheet(pages: List<PageEntity>, paperMode: PaperMode, viewModel: EditorViewModel, onSelectPage: (String) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, modifier = Modifier.fillMaxHeight(0.92f)) {
        Column(Modifier.fillMaxWidth().fillMaxHeight()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("页面全览", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.weight(1f))
                Text("${pages.size} 页", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(pages.size) { index -> PageOverviewItem(index, pages[index], paperMode, viewModel) { onSelectPage(pages[index].id) } }
            }
        }
    }
}

private fun MotionEvent.hasPalmLikePointer(): Boolean = (0 until pointerCount).any {
    val type = getToolType(it)
    (type == MotionEvent.TOOL_TYPE_FINGER || type == MotionEvent.TOOL_TYPE_UNKNOWN) && getSize(it) >= PALM_CONTACT_SIZE_THRESHOLD
}

@Composable
private fun PageOverviewItem(index: Int, page: PageEntity, paperMode: PaperMode, viewModel: EditorViewModel, onClick: () -> Unit) {
    val strokes by remember(page.id) { viewModel.strokesForPage(page.id) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val normalizedStrokes = remember(strokes) { normalizePageContent(strokes, emptyList()).strokes }
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(STANDARD_PAGE_ASPECT_RATIO).clip(RoundedCornerShape(6.dp)).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp)).background(paperBackgroundColor(paperMode))) {
            Canvas(Modifier.fillMaxSize()) {
                val viewport = PageViewport.fromCanvas(size.width, size.height)
                drawRuledLines(paperMode, viewport); drawStrokes(normalizedStrokes, viewport)
            }
        }
        Text("第 ${index + 1} 页", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
    }
}
