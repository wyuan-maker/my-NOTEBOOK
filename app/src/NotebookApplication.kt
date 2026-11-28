package com.example.notebook

import android.app.Application
import com.example.notebook.di.AppContainer

class NotebookApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
