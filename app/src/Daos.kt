package com.example.notebook.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.notebook.data.local.entity.FolderEntity
import com.example.notebook.data.local.entity.NoteEntity
import com.example.notebook.data.local.entity.PageEntity
import com.example.notebook.data.local.entity.StrokeEntity
import com.example.notebook.data.local.entity.TextBlockEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE id = :folderId LIMIT 1")
    suspend fun findById(folderId: String): FolderEntity?

    @Query("SELECT * FROM folders WHERE parentId = :parentId ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    suspend fun findByParent(parentId: String): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE path LIKE :pathPrefix || '%'")
    suspend fun findDescendants(pathPrefix: String): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: FolderEntity)

    @Update
    suspend fun update(folder: FolderEntity)

    @Delete
    suspend fun delete(folder: FolderEntity)
}

@Dao
interface NoteDao {
    @Query(
        """
        SELECT * FROM notes
        WHERE deletedAt IS NULL
          AND (:folderId IS NULL OR folderId = :folderId)
        ORDER BY updatedAt DESC
        """
    )
    fun observeNotes(folderId: String?): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun findById(noteId: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE deletedAt IS NULL ORDER BY updatedAt DESC")
    fun observeAllNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity)

    @Update
    suspend fun update(note: NoteEntity)

    @Query("UPDATE notes SET deletedAt = :deletedAt, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun setDeletedAt(noteId: String, deletedAt: Long?, updatedAt: Long)

    @Query("UPDATE notes SET pageCount = :pageCount, updatedAt = :updatedAt WHERE id = :noteId")
    suspend fun updatePageCount(noteId: String, pageCount: Int, updatedAt: Long)

    @Query(
        """
        SELECT DISTINCT notes.*
        FROM notes
        LEFT JOIN folders ON folders.id = notes.folderId
        LEFT JOIN pages ON pages.noteId = notes.id
        LEFT JOIN text_blocks ON text_blocks.pageId = pages.id
        LEFT JOIN recognition_segments ON recognition_segments.pageId = pages.id
        WHERE notes.deletedAt IS NULL
          AND (
            notes.title LIKE '%' || :query || '%'
            OR folders.name LIKE '%' || :query || '%'
            OR folders.path LIKE '%' || :query || '%'
            OR text_blocks.contentJson LIKE '%' || :query || '%'
            OR recognition_segments.recognizedText LIKE '%' || :query || '%'
          )
        ORDER BY notes.updatedAt DESC
        """
    )
    suspend fun search(query: String): List<NoteEntity>
}

@Dao
interface PageDao {
    @Query("SELECT * FROM pages WHERE id = :pageId LIMIT 1")
    suspend fun findById(pageId: String): PageEntity?

    @Query("SELECT * FROM pages WHERE noteId = :noteId ORDER BY pageIndex ASC LIMIT 1")
    suspend fun findFirstByNote(noteId: String): PageEntity?

    @Query("SELECT * FROM pages WHERE noteId = :noteId ORDER BY pageIndex ASC")
    fun observeByNote(noteId: String): Flow<List<PageEntity>>

    @Query("SELECT * FROM pages WHERE noteId = :noteId ORDER BY pageIndex ASC")
    suspend fun getByNote(noteId: String): List<PageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(page: PageEntity)

    @Update
    suspend fun update(page: PageEntity)

    @Delete
    suspend fun delete(page: PageEntity)

    @Query("DELETE FROM pages WHERE noteId = :noteId")
    suspend fun deleteByNote(noteId: String)
}

@Dao
interface StrokeDao {
    @Query("SELECT * FROM strokes WHERE pageId = :pageId ORDER BY createdAt ASC, id ASC")
    fun observeByPage(pageId: String): Flow<List<StrokeEntity>>

    @Query("SELECT * FROM strokes WHERE pageId = :pageId ORDER BY createdAt ASC, id ASC")
    suspend fun getByPage(pageId: String): List<StrokeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stroke: StrokeEntity)

    @Delete
    suspend fun delete(stroke: StrokeEntity)

    @Query("DELETE FROM strokes WHERE id = :strokeId")
    suspend fun deleteById(strokeId: String)

    @Query("DELETE FROM strokes WHERE pageId = :pageId")
    suspend fun deleteByPage(pageId: String)

    @Query("UPDATE strokes SET color = :color, updatedAt = :updatedAt WHERE id IN (:strokeIds)")
    suspend fun updateColor(strokeIds: List<String>, color: Long, updatedAt: Long)
}

@Dao
interface TextBlockDao {
    @Query("SELECT * FROM text_blocks WHERE pageId = :pageId ORDER BY createdAt ASC, id ASC")
    fun observeByPage(pageId: String): Flow<List<TextBlockEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(textBlock: TextBlockEntity)

    @Delete
    suspend fun delete(textBlock: TextBlockEntity)

    @Query("DELETE FROM text_blocks WHERE id = :textBlockId")
    suspend fun deleteById(textBlockId: String)

    @Query("DELETE FROM text_blocks WHERE pageId = :pageId")
    suspend fun deleteByPage(pageId: String)

    @Query("UPDATE text_blocks SET color = :color, updatedAt = :updatedAt WHERE id = :textBlockId")
    suspend fun updateColor(textBlockId: String, color: Long, updatedAt: Long)
}
