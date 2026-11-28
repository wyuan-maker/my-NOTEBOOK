package com.example.notebook.di

import android.content.Context
import com.example.notebook.data.local.NotebookDatabase
import com.example.notebook.data.repository.NoteRepository
import com.example.notebook.data.repository.OfflineNoteRepository

class AppContainer(context: Context) {
    val database: NotebookDatabase = NotebookDatabase.getInstance(context)
    val repository: NoteRepository = OfflineNoteRepository(database)
}
