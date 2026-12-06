package app.bizzfy.stream

import android.app.Application
import app.bizzfy.stream.data.local.AppDatabase
import app.bizzfy.stream.data.repo.ContentRepository

class BizzfyStreamApp : Application() {
    lateinit var repository: ContentRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.get(this)
        repository = ContentRepository(this, db)
    }
}
