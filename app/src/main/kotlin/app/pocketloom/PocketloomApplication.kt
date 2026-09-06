package app.pocketloom

import android.app.Application
import app.pocketloom.capabilities.AndroidCapabilityProvider
import app.pocketloom.inference.*
import app.pocketloom.input.InputReader
import app.pocketloom.models.ModelManager
import app.pocketloom.storage.*

class PocketloomApplication : Application() {
    val vision by lazy { VisionService() }
    val genAi by lazy { GenAiService(this) }
    val input by lazy { InputReader(this) }
    val models by lazy { ModelManager(genAi) }
    val capabilities by lazy { AndroidCapabilityProvider(this, vision, genAi) }
    val database by lazy { PocketloomDatabase.create(this) }
    val preferences by lazy { Preferences(this) }

    override fun onCreate() {
        super.onCreate()
        input.clearTemporaryInputs()
    }
}
