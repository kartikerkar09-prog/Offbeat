package com.example

import android.app.Application
import com.example.data.db.OffbeatDatabase
import com.example.data.preferences.LocalAccountManager
import com.example.data.preferences.OffbeatPreferences
import com.example.data.repository.OffbeatRepository
import com.example.data.scanner.LocalAudioScanner
import com.example.data.scanner.LyricsLoader

class OffBeatApplication : Application() {

    lateinit var database: OffbeatDatabase
        private set

    lateinit var repository: OffbeatRepository
        private set

    lateinit var accountManager: LocalAccountManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = OffbeatDatabase.getInstance(this)
        val preferences = OffbeatPreferences(this)
        accountManager = LocalAccountManager(this)
        val scanner = LocalAudioScanner(this)
        val lyricsLoader = LyricsLoader(this)
        repository = OffbeatRepository(
            context = this,
            dao = database.offbeatDao(),
            preferences = preferences,
            scanner = scanner,
            lyricsLoader = lyricsLoader,
        )
    }
}
