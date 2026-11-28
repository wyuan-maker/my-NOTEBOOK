package com.example.notebook.ui.editor

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.notebook.NotebookApplication
import com.example.notebook.data.local.entity.PageEntity
import com.example.notebook.domain.model.EditorCommand
import com.example.notebook.domain.model.InkStroke
import com.example.notebook.domain.model.StrokeSegment
import com.example.notebook.domain.model.StrokeTool
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {
    private val repository = (application as NotebookApplication).container.repository
    private val noteId: String = savedStateHandle.get<String>("noteId").orEmpty()
    private val history = EditorHistory()

    private val pageFlow = MutableStateFlow<PageEntity?>(null)
    val page: StateFlow<PageEntity?> = pageFlow.asStateFlow()

    private val noteTitleFlow = MutableStateFlow("未命名笔记")
    val noteTitle: StateFlow<String> = noteTitleFlow.asStateFlow()

    private val noteFolderIdFlow = MutableStateFlow<String?>(null)
    val noteFolderId: StateFlow<String?> = noteFolderIdFlow.asStateFlow()

    private val paperModeFlow = MutableStateFlow(PaperMode.BLANK)
    val paperMode: StateFlow<PaperMode> = paperModeFlow.asStateFlow()

    private val saveStatusFlow = MutableStateFlow(SaveStatus.READY)
    val saveStatus: StateFlow<SaveStatus> = saveStatusFlow.asStateFlow()

    private val canUndoFlow = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = canUndoFlow.asStateFlow()

    private val canRedoFlow = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = canRedoFlow.asStateFlow()

    val folders = repository.observeFolders().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val pages = repository.observePages(noteId).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val strokes = pageFlow
        .flatMapLatest { page ->
            if (page == null) flowOf(emptyList()) else repository.observeStrokes(page.id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.getNote(noteId)?.let { note ->
                noteTitleFlow.value = note.title
                noteFolderIdFlow.value = note.folderId
            }
            repository.getOrCreateFirstPage(noteId).let { firstPage ->
                pageFlow.value = firstPage
                paperModeFlow.value = PaperMode.fromStorage(firstPage.backgroundType)
            }
        }
    }

    fun updateTitle(title: String) {
        noteTitleFlow.value = title
        if (noteId.isNotBlank()) {
            runSave {
                repository.updateNoteTitle(noteId, title)
            }
        }
    }

    fun selectFolder(folderId: String?) {
        noteFolderIdFlow.value = folderId
        runSave {
            repository.updateNoteFolder(noteId, folderId)
        }
    }

    fun createFolder(name: String) {
        runSave {
            repository.createFolder(name = name, parentId = null)
        }
    }

    fun renameFolder(folderId: String, name: String) {
        runSave {
            repository.renameFolder(folderId, name)
        }
    }

    fun setPaperMode(mode: PaperMode) {
        paperModeFlow.value = mode
        runSave {
            repository.updatePageBackground(noteId, mode.storageValue)
        }
    }

    fun strokesForPage(pageId: String): Flow<List<InkStroke>> =
        repository.observeStrokes(pageId)

    fun saveStrokeToPage(
        pageId: String,
        points: List<Offset>,
        toolType: StrokeTool,
        color: Long,
        width: Float,
        opacity: Float,
        pressures: List<Float> = emptyList()
    ) {
        if (points.size < 2) return
        val stroke = InkStroke(
            id = UUID.randomUUID().toString(),
            pageId = pageId,
            toolType = toolType,
            color = color,
            width = width,
            opacity = opacity,
            points = points,
            pressures = pressures
        )
        runSave {
            repository.saveStroke(stroke)
            history.record(EditorCommand.SaveStroke(before = null, after = stroke))
            updateHistoryState()
        }
    }

    fun addPage() {
        runSave {
            val beforePageCount = pages.value.size
            val newPage = repository.addPage(noteId, paperModeFlow.value.storageValue)
            history.record(
                EditorCommand.AddPage(
                    beforePageCount = beforePageCount,
                    pageId = newPage.id,
                    backgroundType = newPage.backgroundType
                )
            )
            updateHistoryState()
            pageFlow.value = newPage
        }
    }

    fun deletePage(pageId: String) {
        runSave {
            val page = repository.getPage(pageId) ?: return@runSave
            val pageStrokes = repository.getPageStrokes(pageId)
            repository.deletePage(pageId)
            history.record(
                EditorCommand.DeletePage(
                    pageId = page.id,
                    pageIndex = page.pageIndex,
                    backgroundType = page.backgroundType,
                    strokes = pageStrokes
                )
            )
            updateHistoryState()
            if (pageFlow.value?.id == pageId) {
                pageFlow.value = pages.value.firstOrNull()
            }
        }
    }

    fun movePage(pageId: String, targetIndex: Int) {
        runSave {
            val before = pages.value.sortedBy { it.pageIndex }.map { it.id }
            repository.movePage(pageId, targetIndex)
            val after = pages.value.sortedBy { it.pageIndex }.map { it.id }
            if (before != after) {
                history.record(EditorCommand.MovePages(beforePageIds = before, afterPageIds = after))
                updateHistoryState()
            }
        }
    }

    fun reorderPages(pageIds: List<String>) {
        runSave {
            val before = pages.value.sortedBy { it.pageIndex }.map { it.id }
            repository.reorderPages(noteId, pageIds)
            history.record(EditorCommand.MovePages(beforePageIds = before, afterPageIds = pageIds))
            updateHistoryState()
        }
    }

    fun selectPage(pageId: String) {
        viewModelScope.launch {
            repository.getPage(pageId)?.let { pageFlow.value = it }
        }
    }

    fun saveCurrentStroke(
        points: List<Offset>,
        toolType: StrokeTool,
        color: Long,
        width: Float,
        opacity: Float,
        pressures: List<Float> = emptyList()
    ) {
        val page = pageFlow.value ?: return
        saveStrokeToPage(page.id, points, toolType, color, width, opacity, pressures)
    }

    /** @param points 页面坐标下的橡皮擦轨迹。 */
    fun eraseStrokeAt(points: List<Offset>) {
        val page = pageFlow.value ?: return
        eraseStrokeInPage(strokes.value.filter { it.pageId == page.id }, points, 24f)
    }

    fun eraseStrokeInPage(
        strokes: List<InkStroke>,
        eraserPoints: List<Offset>,
        eraserSize: Float
    ) {
        if (strokes.isEmpty() || eraserPoints.isEmpty()) return
        val pageId = strokes.first().pageId
        val after = strokes.flatMap { stroke ->
            splitStroke(stroke, eraserPoints, eraserSize).mapNotNull { segment ->
                if (segment.points.size < 2) {
                    null
                } else {
                    stroke.copy(
                        id = UUID.randomUUID().toString(),
                        points = segment.points,
                        pressures = segment.pressures
                    )
                }
            }
        }
        if (after == strokes) return
        runSave {
            repository.replacePageStrokes(pageId, after)
            history.record(
                EditorCommand.ReplaceStrokes(
                    pageId = pageId,
                    before = strokes,
                    after = after
                )
            )
            updateHistoryState()
        }
    }

    fun deleteStroke(strokeId: String) {
        val stroke = strokes.value.firstOrNull { it.id == strokeId } ?: return
        runSave {
            repository.deleteStroke(strokeId)
            history.record(
                EditorCommand.ReplaceStrokes(
                    pageId = stroke.pageId,
                    before = listOf(stroke),
                    after = emptyList()
                )
            )
            updateHistoryState()
        }
    }

    fun recolorStrokes(strokeIds: List<String>, color: Long) {
        val selected = strokes.value.filter { it.id in strokeIds.toSet() }
        if (selected.isEmpty()) return
        runSave {
            repository.recolorStrokes(strokeIds, color)
            history.record(
                EditorCommand.ReplaceStrokes(
                    pageId = selected.first().pageId,
                    before = selected,
                    after = selected.map { it.copy(color = color) }
                )
            )
            updateHistoryState()
        }
    }

    fun recolorStroke(strokeId: String, color: Long) {
        recolorStrokes(listOf(strokeId), color)
    }

    fun undo() {
        viewModelScope.launch {
            val command = history.undo() ?: return@launch
            runCatching {
                when (command) {
                    is EditorCommand.SaveStroke -> repository.deleteStroke(command.after.id)
                    is EditorCommand.ReplaceStrokes ->
                        repository.replacePageStrokes(command.pageId, command.before)
                    is EditorCommand.AddPage -> repository.deletePage(command.pageId)
                    is EditorCommand.DeletePage -> restorePage(command)
                    is EditorCommand.MovePages ->
                        repository.reorderPages(noteId, command.beforePageIds)
                }
            }.onSuccess {
                saveStatusFlow.value = SaveStatus.SAVED
                updateHistoryState()
            }.onFailure {
                saveStatusFlow.value = SaveStatus.ERROR
            }
        }
    }

    fun redo() {
        viewModelScope.launch {
            val command = history.redo() ?: return@launch
            runCatching {
                when (command) {
                    is EditorCommand.SaveStroke -> repository.saveStroke(command.after)
                    is EditorCommand.ReplaceStrokes ->
                        repository.replacePageStrokes(command.pageId, command.after)
                    is EditorCommand.AddPage ->
                        repository.addPage(noteId, command.backgroundType)
                    is EditorCommand.DeletePage -> repository.deletePage(command.pageId)
                    is EditorCommand.MovePages ->
                        repository.reorderPages(noteId, command.afterPageIds)
                }
            }.onSuccess {
                saveStatusFlow.value = SaveStatus.SAVED
                updateHistoryState()
            }.onFailure {
                saveStatusFlow.value = SaveStatus.ERROR
            }
        }
    }

    private suspend fun restorePage(command: EditorCommand.DeletePage) {
        val page = repository.addPage(noteId, command.backgroundType)
        repository.reorderPages(noteId, pages.value.sortedBy { it.pageIndex }.map { it.id } + page.id)
        repository.saveStrokes(command.strokes.map { it.copy(id = UUID.randomUUID().toString(), pageId = page.id) })
        pageFlow.value = page
    }

    private fun runSave(block: suspend () -> Unit) {
        viewModelScope.launch {
            saveStatusFlow.value = SaveStatus.SAVING
            runCatching { block() }
                .onSuccess { saveStatusFlow.value = SaveStatus.SAVED }
                .onFailure { saveStatusFlow.value = SaveStatus.ERROR }
        }
    }

    private fun updateHistoryState() {
        canUndoFlow.value = history.canUndo
        canRedoFlow.value = history.canRedo
    }

    private fun splitStroke(
        stroke: InkStroke,
        eraserPoints: List<Offset>,
        eraserSize: Float
    ): List<StrokeSegment> {
        val threshold = maxOf(eraserSize, stroke.width + 8f)
        val thresholdSquared = threshold * threshold
        val keepFlags = stroke.points.map { strokePoint ->
            eraserPoints.none { eraserPoint ->
                val dx = strokePoint.x - eraserPoint.x
                val dy = strokePoint.y - eraserPoint.y
                dx * dx + dy * dy <= thresholdSquared
            }
        }
        val segments = mutableListOf<StrokeSegment>()
        var current = mutableListOf<Offset>()
        var currentPressures = mutableListOf<Float>()
        stroke.points.forEachIndexed { index, point ->
            if (keepFlags[index]) {
                current += point
                currentPressures += stroke.pressures.getOrElse(index) { 1f }
            } else if (current.isNotEmpty()) {
                segments += StrokeSegment(current, currentPressures)
                current = mutableListOf()
                currentPressures = mutableListOf()
            }
        }
        if (current.isNotEmpty()) {
            segments += StrokeSegment(current, currentPressures)
        }
        return segments
    }
}

enum class SaveStatus {
    READY,
    SAVING,
    SAVED,
    ERROR
}

enum class PaperMode(
    val storageValue: String
) {
    BLANK("BLANK"),
    RULED("RULED"),
    BLANK_EYE_CARE("BLANK_EYE_CARE"),
    RULED_EYE_CARE("RULED_EYE_CARE");

    val isEyeCare: Boolean
        get() = name.contains("EYE_CARE")

    val isRuled: Boolean
        get() = name.contains("RULED")

    companion object {
        fun fromStorage(value: String): PaperMode {
            return entries.firstOrNull { it.storageValue == value } ?: BLANK
        }
    }
}
