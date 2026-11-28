package com.example.notebook.data.repository

import androidx.room.withTransaction
import com.example.notebook.data.local.NotebookDatabase
import com.example.notebook.data.local.StrokeCodec
import com.example.notebook.data.local.entity.FolderEntity
import com.example.notebook.data.local.entity.NoteEntity
import com.example.notebook.data.local.entity.PageEntity
import com.example.notebook.data.local.entity.StrokeEntity
import com.example.notebook.data.local.entity.TextBlockEntity
import com.example.notebook.domain.model.InkStroke
import com.example.notebook.domain.model.StrokeTool
import com.example.notebook.domain.model.TextBlock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.UUID

class OfflineNoteRepository(
    private val database: NotebookDatabase
) : NoteRepository {
    private val folderDao = database.folderDao()
    private val noteDao = database.noteDao()
    private val pageDao = database.pageDao()
    private val strokeDao = database.strokeDao()
    private val textBlockDao = database.textBlockDao()

    override fun observeFolders(): Flow<List<FolderEntity>> = folderDao.observeFolders()

    override fun observeNotes(folderId: String?): Flow<List<NoteEntity>> =
        noteDao.observeNotes(folderId)

    override suspend fun searchNotes(query: String): List<NoteEntity> {
        val normalized = query.trim()
        if (normalized.isEmpty()) return emptyList()
        return noteDao.search(normalized)
    }

    override suspend fun ensureBuiltInFolder() {
        if (folderDao.findById(BUILT_IN_FOLDER_ID) != null) return
        val now = now()
        folderDao.upsert(
            FolderEntity(
                id = BUILT_IN_FOLDER_ID,
                name = "未分类",
                parentId = null,
                path = "/$BUILT_IN_FOLDER_ID",
                sortOrder = 0,
                isBuiltin = true,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    override suspend fun createFolder(name: String, parentId: String?): String {
        val now = now()
        val id = UUID.randomUUID().toString()
        val parent = parentId?.let { folderDao.findById(it) }
        val parentPath = parent?.path ?: ""
        val path = "$parentPath/$id"
        folderDao.upsert(
            FolderEntity(
                id = id,
                name = name.trim().ifBlank { "未命名分类" },
                parentId = parentId,
                path = path,
                sortOrder = now,
                isBuiltin = false,
                createdAt = now,
                updatedAt = now
            )
        )
        return id
    }

    override suspend fun renameFolder(folderId: String, name: String) {
        val folder = folderDao.findById(folderId) ?: return
        folderDao.update(
            folder.copy(
                name = name.trim().ifBlank { folder.name },
                updatedAt = now()
            )
        )
    }

    override suspend fun createNote(title: String, folderId: String?): String {
        val now = now()
        val noteId = UUID.randomUUID().toString()
        val pageId = UUID.randomUUID().toString()
        database.withTransaction {
            noteDao.upsert(
                NoteEntity(
                    id = noteId,
                    title = title.trim().ifBlank { "未命名笔记" },
                    folderId = folderId,
                    pageCount = 1,
                    createdAt = now,
                    updatedAt = now,
                    lastOpenedAt = now,
                    deletedAt = null
                )
            )
            pageDao.upsert(
                PageEntity(
                    id = pageId,
                    noteId = noteId,
                    pageIndex = 0,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        return noteId
    }

    override suspend fun getNote(noteId: String): NoteEntity? = noteDao.findById(noteId)

    override suspend fun updateNoteTitle(noteId: String, title: String) {
        val note = noteDao.findById(noteId) ?: return
        noteDao.update(
            note.copy(
                title = title.trim().ifBlank { "未命名笔记" },
                updatedAt = now()
            )
        )
    }

    override suspend fun deleteNote(noteId: String) {
        val now = now()
        noteDao.setDeletedAt(noteId, now, now)
    }

    override suspend fun updateNoteFolder(noteId: String, folderId: String?) {
        val note = noteDao.findById(noteId) ?: return
        noteDao.update(
            note.copy(
                folderId = folderId,
                updatedAt = now()
            )
        )
    }

    override suspend fun updatePageBackground(noteId: String, backgroundType: String) {
        database.withTransaction {
            val now = now()
            pageDao.getByNote(noteId).forEach { page ->
                pageDao.update(
                    page.copy(
                        backgroundType = backgroundType,
                        updatedAt = now
                    )
                )
            }
        }
    }

    override suspend fun getOrCreateFirstPage(noteId: String): PageEntity {
        pageDao.findFirstByNote(noteId)?.let { return it }
        val now = now()
        val page = PageEntity(
            id = UUID.randomUUID().toString(),
            noteId = noteId,
            pageIndex = 0,
            createdAt = now,
            updatedAt = now
        )
        database.withTransaction {
            pageDao.upsert(page)
            noteDao.updatePageCount(noteId, 1, now)
        }
        return page
    }

    override fun observePages(noteId: String): Flow<List<PageEntity>> =
        pageDao.observeByNote(noteId)

    override suspend fun getPage(pageId: String): PageEntity? = pageDao.findById(pageId)

    override suspend fun addPage(noteId: String, backgroundType: String?): PageEntity {
        val now = now()
        val page = PageEntity(
            id = UUID.randomUUID().toString(),
            noteId = noteId,
            pageIndex = 0,
            backgroundType = backgroundType ?: "BLANK",
            createdAt = now,
            updatedAt = now
        )
        database.withTransaction {
            val pages = pageDao.getByNote(noteId)
            val nextIndex = (pages.maxOfOrNull { it.pageIndex } ?: -1) + 1
            pageDao.upsert(page.copy(pageIndex = nextIndex))
            noteDao.updatePageCount(noteId, pages.size + 1, now)
        }
        return pageDao.findById(page.id) ?: page
    }

    override suspend fun deletePage(pageId: String) {
        val page = pageDao.findById(pageId) ?: return
        database.withTransaction {
            strokeDao.deleteByPage(pageId)
            textBlockDao.deleteByPage(pageId)
            pageDao.delete(page)
            val pages = pageDao.getByNote(page.noteId).sortedBy { it.pageIndex }
            pages.forEachIndexed { index, item ->
                if (item.pageIndex != index) {
                    pageDao.update(item.copy(pageIndex = index, updatedAt = now()))
                }
            }
            noteDao.updatePageCount(page.noteId, pages.size, now())
        }
    }

    override suspend fun movePage(pageId: String, targetIndex: Int) {
        val page = pageDao.findById(pageId) ?: return
        val pages = pageDao.getByNote(page.noteId).sortedBy { it.pageIndex }
        val fromIndex = pages.indexOfFirst { it.id == pageId }
        if (fromIndex == -1) return
        val boundedTarget = targetIndex.coerceIn(0, pages.lastIndex)
        if (fromIndex == boundedTarget) return
        val reordered = pages.toMutableList()
        reordered.removeAt(fromIndex)
        reordered.add(boundedTarget, page)
        reorderPages(page.noteId, reordered.map { it.id })
    }

    override suspend fun reorderPages(noteId: String, pageIds: List<String>) {
        val pages = pageDao.getByNote(noteId).associateBy { it.id }
        if (pageIds.size != pages.size || pageIds.any { it !in pages }) return
        database.withTransaction {
            val now = now()
            pageIds.forEachIndexed { index, pageId ->
                pages.getValue(pageId).let { page ->
                    pageDao.update(page.copy(pageIndex = index, updatedAt = now))
                }
            }
            noteDao.updatePageCount(noteId, pageIds.size, now)
        }
    }

    override suspend fun getPageStrokes(pageId: String): List<InkStroke> =
        strokeDao.getByPage(pageId).map { it.toDomain() }

    override fun observeStrokes(pageId: String): Flow<List<InkStroke>> =
        strokeDao.observeByPage(pageId).map { entities ->
            entities.map { it.toDomain() }
        }

    override fun observeTextBlocks(pageId: String): Flow<List<TextBlock>> =
        textBlockDao.observeByPage(pageId).map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun saveStroke(stroke: InkStroke) {
        saveStrokes(listOf(stroke))
    }

    override suspend fun saveStrokes(strokes: List<InkStroke>) {
        if (strokes.isEmpty()) return
        val now = now()
        database.withTransaction {
            strokes.forEach { stroke ->
                strokeDao.upsert(
                    StrokeEntity(
                        id = stroke.id,
                        pageId = stroke.pageId,
                        toolType = stroke.toolType.name,
                        color = stroke.color,
                        width = stroke.width,
                        opacity = stroke.opacity,
                        points = StrokeCodec.encode(stroke.points, stroke.pressures),
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
    }

    override suspend fun deleteStroke(strokeId: String) {
        strokeDao.deleteById(strokeId)
    }

    override suspend fun replacePageStrokes(pageId: String, strokes: List<InkStroke>) {
        database.withTransaction {
            strokeDao.deleteByPage(pageId)
            if (strokes.isNotEmpty()) {
                val now = now()
                strokes.forEach { stroke ->
                    strokeDao.upsert(
                        StrokeEntity(
                            id = stroke.id,
                            pageId = pageId,
                            toolType = stroke.toolType.name,
                            color = stroke.color,
                            width = stroke.width,
                            opacity = stroke.opacity,
                            points = StrokeCodec.encode(stroke.points, stroke.pressures),
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
            }
        }
    }

    override suspend fun recolorStrokes(strokeIds: List<String>, color: Long) {
        if (strokeIds.isEmpty()) return
        strokeDao.updateColor(strokeIds, color, now())
    }

    override suspend fun saveTextBlock(block: TextBlock) {
        val now = now()
        val content = JSONObject().put("text", block.text).toString()
        textBlockDao.upsert(
            TextBlockEntity(
                id = block.id,
                pageId = block.pageId,
                x = block.x,
                y = block.y,
                contentJson = content,
                color = block.color,
                fontSize = block.fontSize,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    override suspend fun deleteTextBlock(blockId: String) {
        textBlockDao.deleteById(blockId)
    }

    override suspend fun recolorTextBlock(blockId: String, color: Long) {
        textBlockDao.updateColor(blockId, color, now())
    }

    private fun StrokeEntity.toDomain(): InkStroke {
        val decoded = StrokeCodec.decode(points)
        return InkStroke(
            id = id,
            pageId = pageId,
            toolType = runCatching { StrokeTool.valueOf(toolType) }.getOrDefault(StrokeTool.PEN),
            color = color,
            width = width,
            opacity = opacity,
            points = decoded.first,
            pressures = decoded.second
        )
    }

    private fun TextBlockEntity.toDomain(): TextBlock {
        val text = runCatching { JSONObject(contentJson).optString("text") }.getOrDefault("")
        return TextBlock(
            id = id,
            pageId = pageId,
            x = x,
            y = y,
            text = text,
            color = color,
            fontSize = fontSize
        )
    }

    private fun now(): Long = System.currentTimeMillis()

    companion object {
        private const val BUILT_IN_FOLDER_ID = "builtin-uncategorized"
    }
}
