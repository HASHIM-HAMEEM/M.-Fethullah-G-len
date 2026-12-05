package com.alnoor.bookapp

import android.app.Application
import com.alnoor.bookapp.audio.StudioAudioPlayer
import com.alnoor.bookapp.data.AppRecordingLibrary
import com.alnoor.bookapp.data.BookDatabaseHelper
import com.alnoor.bookapp.data.BookRepository
import com.alnoor.bookapp.data.CloudDiskCache
import com.alnoor.bookapp.data.CloudLibraryRepository
import com.alnoor.bookapp.data.CloudUserRepository
import com.alnoor.bookapp.data.ReaderSettingsStore
import com.alnoor.bookapp.data.UserDatabaseHelper
import okhttp3.Cache
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

class AppContainer(application: Application) {
    private val bookDb = BookDatabaseHelper(application)
    private val userDb = UserDatabaseHelper(application)
    private val cloudDiskCache = CloudDiskCache(application)

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cache(Cache(File(application.cacheDir, "http_cache"), 32L * 1024L * 1024L))
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    val settingsStore: ReaderSettingsStore = ReaderSettingsStore(application)
    val repository: BookRepository = BookRepository(bookDb, userDb)

    val cloudLibrary: CloudLibraryRepository = CloudLibraryRepository(httpClient, cloudDiskCache)
    val cloudUserRepository: CloudUserRepository = CloudUserRepository(userDb)
    val offlineRecordingLibrary: AppRecordingLibrary = AppRecordingLibrary(application)
    val studioAudioPlayer: StudioAudioPlayer = StudioAudioPlayer(application, httpClient, cloudLibrary)
}

class AlNoorApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
