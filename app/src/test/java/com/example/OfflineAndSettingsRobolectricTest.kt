package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.localization.AppLanguage
import com.example.data.local.JarvisDatabase
import com.example.data.repository.JarvisRepository
import com.example.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineAndSettingsRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: JarvisDatabase
    private lateinit var repository: JarvisRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, JarvisDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = JarvisRepository(db.jarvisDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `offline room conversations persist messages metadata and support deletion`() = runBlocking {
        val convId = repository.createConversation(
            title = "Offline Briefing",
            language = AppLanguage.ENGLISH
        )

        repository.addMessage(
            conversationId = convId,
            isUser = true,
            content = "What is my schedule today?",
            languageCode = "en-GB",
            isVoiceInput = true,
            engineId = "gemini_ai"
        )
        repository.addMessage(
            conversationId = convId,
            isUser = false,
            content = "Good morning, sir. You have three priority items.",
            languageCode = "en-GB",
            isVoiceInput = false,
            engineId = "gemini_ai"
        )

        val conversations = repository.observeConversations().first()
        assertEquals(1, conversations.size)
        assertEquals(2, conversations.first().messageCount)
        assertEquals("What is my schedule today?", conversations.first().title)
        assertTrue(conversations.first().lastMessagePreview.contains("three priority items"))

        val messages = repository.observeMessages(convId).first()
        assertEquals(2, messages.size)
        assertTrue(messages[0].isUser)
        assertTrue(messages[0].isVoiceInput)
        assertFalse(messages[1].isUser)

        repository.deleteConversation(convId)
        assertTrue(repository.observeConversations().first().isEmpty())
        assertTrue(repository.observeMessages(convId).first().isEmpty())
    }

    @Test
    fun `offline room clear all removes every saved session`() = runBlocking {
        val id1 = repository.createConversation("Session 1", AppLanguage.ENGLISH)
        val id2 = repository.createConversation("Session 2", AppLanguage.RUSSIAN)
        repository.addMessage(id1, true, "Hello", "en-GB")
        repository.addMessage(id2, true, "Привет", "ru-RU")

        assertEquals(2, repository.observeConversations().first().size)

        repository.clearAll()
        assertTrue(repository.observeConversations().first().isEmpty())
    }

    @Test
    fun `settings repository persists cloud sync and long term memory toggles`() = runBlocking {
        val settingsRepo = SettingsRepository(context)

        // Reset explicitly to known baseline
        settingsRepo.setCloudSyncEnabled(true)
        settingsRepo.setUseLongTermMemory(true)
        val initial = settingsRepo.settingsFlow.first()
        assertTrue(initial.cloudSyncEnabled)
        assertTrue(initial.useLongTermMemory)

        // Disable both switches
        settingsRepo.setCloudSyncEnabled(false)
        settingsRepo.setUseLongTermMemory(false)
        val disabled = settingsRepo.settingsFlow.first()
        assertFalse(disabled.cloudSyncEnabled)
        assertFalse(disabled.useLongTermMemory)

        // Re-enable both switches
        settingsRepo.setCloudSyncEnabled(true)
        settingsRepo.setUseLongTermMemory(true)
        val reEnabled = settingsRepo.settingsFlow.first()
        assertTrue(reEnabled.cloudSyncEnabled)
        assertTrue(reEnabled.useLongTermMemory)
    }
}
