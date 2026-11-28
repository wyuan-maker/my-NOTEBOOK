package com.example.notebook.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.notebook.data.local.dao.FolderDao
import com.example.notebook.data.local.dao.NoteDao
import com.example.notebook.data.local.dao.PageDao
import com.example.notebook.data.local.dao.StrokeDao
import com.example.notebook.data.local.dao.TextBlockDao
import com.example.notebook.data.local.entity.FolderEntity
import com.example.notebook.data.local.entity.NoteEntity
import com.example.notebook.data.local.entity.PageEntity
import com.example.notebook.data.local.entity.RecognitionSegmentEntity
import com.example.notebook.data.local.entity.StrokeEntity
import com.example.notebook.data.local.entity.TextBlockEntity

@Database(
    entities = [
        FolderEntity::class,
        NoteEntity::class,
        PageEntity::class,
        StrokeEntity::class,
        TextBlockEntity::class,
        RecognitionSegmentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NotebookDatabase : RoomDatabase() {
    abstract fun folderDao(): FolderDao
    abstract fun noteDao(): NoteDao
    abstract fun pageDao(): PageDao
    abstract fun strokeDao(): StrokeDao
    abstract fun textBlockDao(): TextBlockDao

    companion object {
        @Volatile
        private var instance: NotebookDatabase? = null

        fun getInstance(context: Context): NotebookDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NotebookDatabase::class.java,
                    "notebook.db"
                )
                    .build()
                    .also { instance = it }
            }
        }
    }
}
