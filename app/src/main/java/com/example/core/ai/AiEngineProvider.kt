package com.example.core.ai

import android.content.Context
import com.example.data.settings.AiBackendMode

class AiEngineProvider(context: Context) {
    private val geminiEngine = GeminiAiEngine()
    private val localEngine = LocalDemoAiEngine(context.applicationContext)

    fun getEngine(mode: AiBackendMode): JarvisAiEngine = when (mode) {
        AiBackendMode.GEMINI_AI -> geminiEngine
        AiBackendMode.LOCAL_DEMO -> localEngine
    }
}
