package com.example.edutrack

import android.app.Application
import com.example.edutrack.data.AppDatabase
import com.example.edutrack.data.StudyRepository
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * App-wide one-way channel for user feedback. ViewModels call [show]; the root Scaffold
 * collects [messages] and displays a Snackbar - even after the originating screen is popped.
 */
class Messenger {
    private val _messages = MutableSharedFlow<String>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val messages: SharedFlow<String> = _messages.asSharedFlow()
    fun show(text: String) {
        _messages.tryEmit(text)
    }
}

/** Manual dependency container (keeps the project dependency-injection-library free). */
class AppContainer(app: Application) {
    private val db = AppDatabase.get(app)
    val repository = StudyRepository(db.subjectDao(), db.sessionDao())
    val messenger = Messenger()
}

class EduTrackApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
