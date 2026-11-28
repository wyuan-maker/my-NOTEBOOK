package com.example.notebook.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "folders",
    indices = [
        Index(value = ["parentId"]),
        Index(value = ["path"])
    ]
)
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val parentId: String?,
    val path: String,
    val sortOrder: Long = 0,
    val isBuiltin: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "notes",
    indices = [
        Index(value = ["folderId"]),
        Index(value = ["updatedAt"]),
        Index(value = ["deletedAt"])
    ]
)
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val folderId: String?,
    val pageCount: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val lastOpenedAt: Long,
    val deletedAt: Long? = null
)

@Entity(
    tableName = "pages",
    indices = [
        Index(value = ["noteId", "pageIndex"], unique = true)
    ]
)
data class PageEntity(
    @PrimaryKey val id: String,
    val noteId: String,
    val pageIndex: Int,
    val width: Float = 595f,
    val height: Float = 842f,
    val backgroundType: String = "BLANK",
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "strokes",
    indices = [
        Index(value = ["pageId"]),
        Index(value = ["updatedAt"])
    ]
)
data class StrokeEntity(
    @PrimaryKey val id: String,
    val pageId: String,
    val toolType: String,
    val color: Long,
    val width: Float,
    val opacity: Float,
    val points: ByteArray,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "text_blocks",
    indices = [
        Index(value = ["pageId"]),
        Index(value = ["updatedAt"])
    ]
)
data class TextBlockEntity(
    @PrimaryKey val id: String,
    val pageId: String,
    val x: Float,
    val y: Float,
    val contentJson: String,
    val color: Long,
    val fontSize: Float,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "recognition_segments",
    indices = [
        Index(value = ["pageId"]),
        Index(value = ["status"])
    ]
)
data class RecognitionSegmentEntity(
    @PrimaryKey val id: String,
    val pageId: String,
    val sourceStrokeIdsJson: String,
    val boundingBoxJson: String,
    val recognizedText: String,
    val language: String,
    val status: String,
    val updatedAt: Long
)
