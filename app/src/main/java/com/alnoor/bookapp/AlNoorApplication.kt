package com.alnoor.bookapp

import android.app.Application
import com.alnoor.bookapp.data.BookDatabaseHelper
import com.alnoor.bookapp.data.BookRepository
import com.alnoor.bookapp.data.ReaderSettingsStore

class AppContainer(application: Application) {
    private val bookDb = BookDatabaseHelper(application)
    private val userDb = com.alnoor.bookapp.data.UserDatabaseHelper(application)

    val settingsStore: ReaderSettingsStore = ReaderSettingsStore(application)
    val repository: BookRepository = BookRepository(bookDb, userDb)
}

class AlNoorApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
