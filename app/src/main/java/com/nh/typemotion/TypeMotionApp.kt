package com.nh.typemotion

import android.app.Application
import com.nh.typemotion.data.db.TypeMotionDatabase
import com.nh.typemotion.data.repository.ProjectRepository
import com.nh.typemotion.data.repository.SettingsStore
import com.nh.typemotion.engine.AudioEngine
import com.nh.typemotion.engine.ExportEngine
import com.nh.typemotion.engine.FontManager
import com.nh.typemotion.engine.FrameCompositor

class TypeMotionApp : Application() {
    lateinit var database: TypeMotionDatabase
        private set
    lateinit var repository: ProjectRepository
        private set
    lateinit var settingsStore: SettingsStore
        private set
    lateinit var fontManager: FontManager
        private set
    lateinit var compositor: FrameCompositor
        private set
    lateinit var audioEngine: AudioEngine
        private set
    lateinit var exportEngine: ExportEngine
        private set

    override fun onCreate() {
        super.onCreate()
        database = TypeMotionDatabase.getInstance(this)
        repository = ProjectRepository(this, database)
        settingsStore = SettingsStore(this)
        fontManager = FontManager(this)
        compositor = FrameCompositor(fontManager)
        audioEngine = AudioEngine(this)
        exportEngine = ExportEngine(this, compositor, fontManager)
    }
}
