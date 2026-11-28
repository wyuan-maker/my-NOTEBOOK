package com.example.notebook.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.notebook.NotebookApplication
import com.example.notebook.data.local.entity.FolderEntity
import com.example.notebook.data.local.entity.NoteEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    application: Application
) : AndroidViewModel(application) {
    private val repository = (application as NotebookApplication).container.repository

    private val selectedFolderIdFlow = MutableStateFlow<String?>(null)
    val selectedFolderId: StateFlow<String?> = selectedFolderIdFlow

    val folders = repository.observeFolders().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val notes = selectedFolderIdFlow
        .flatMapLatest { folderId -> repository.observeNotes(folderId) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            repository.ensureBuiltInFolder()
        }
    }

    fun selectFolder(folderId: String?) {
        selectedFolderIdFlow.value = folderId
    }

    fun createNote(onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val noteId = repository.createNote(
                title = "未命名笔记",
                folderId = selectedFolderIdFlow.value
            )
            onCreated(noteId)
        }
    }

    fun createFolder(name: String) {
        viewModelScope.launch {
            repository.createFolder(name = name, parentId = null)
        }
    }

    fun renameFolder(folderId: String, name: String) {
        viewModelScope.launch {
            repository.renameFolder(folderId, name)
        }
    }

    fun renameNote(noteId: String, title: String) {
        viewModelScope.launch {
            repository.updateNoteTitle(noteId, title)
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
        }
    }

    fun folderLabel(folder: FolderEntity): String = folder.name
}
