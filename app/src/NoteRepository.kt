package com.example.notebook.data.repository

import com.example.notebook.data.local.entity.FolderEntity
import com.example.notebook.data.local.entity.NoteEntity
import com.example.notebook.data.local.entity.PageEntity
import com.example.notebook.domain.model.InkStroke
import com.example.notebook.domain.model.TextBlock
import kotlinx.coroutines.flow.Flow

interface NoteRepository {
    fun observeFolders(): Flow<List<FolderEntity>>
    fun observeNotes(folderId: String?): Flow<List<NoteEntity>>
    suspend fun searchNotes(query: String): List<NoteEntity>
    suspend fun ensureBuiltInFolder()
    suspend fun createFolder(name: String, parentId: String?): String
    suspend fun renameFolder(folderId: String, name: String)
    suspend fun createNote(title: String, folderId: String?): String
    suspend fun getNote(noteId: String): NoteEntity?
    suspend fun updateNoteTitle(noteId: String, title: String)
    suspend fun deleteNote(noteId: String)
    suspend fun updateNoteFolder(noteId: String, folderId: String?)
    suspend fun updatePageBackground(noteId: String, backgroundType: String)
    suspend fun getOrCreateFirstPage(noteId: String): PageEntity
    fun observePages(noteId: String): Flow<List<PageEntity>>
    suspend fun getPage(pageId: String): PageEntity?
    suspend fun addPage(noteId: String, backgroundType: String? = null): PageEntity
    suspend fun deletePage(pageId: String)
    suspend fun movePage(pageId: String, targetIndex: Int)
    suspend fun reorderPages(noteId: String, pageIds: List<String>)
    suspend fun getPageStrokes(pageId: String): List<InkStroke>
    suspend fun saveStroke(stroke: InkStroke)
    suspend fun saveStrokes(strokes: List<InkStroke>)
    suspend fun deleteStroke(strokeId: String)
    suspend fun replacePageStrokes(pageId: String, strokes: List<InkStroke>)
    suspend fun recolorStrokes(strokeIds: List<String>, color: Long)
    fun observeStrokes(pageId: String): Flow<List<InkStroke>>
    fun observeTextBlocks(pageId: String): Flow<List<TextBlock>>
    suspend fun saveTextBlock(block: TextBlock)
    suspend fun deleteTextBlock(blockId: String)
    suspend fun recolorTextBlock(blockId: String, color: Long)
}
