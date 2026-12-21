package com.example

import com.example.data.cloud.MemoryCategory
import com.example.data.cloud.MemorySafetyGuard
import com.example.data.cloud.formatFriendlyFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CloudMemoryAndErrorsTest {

    @Test
    fun `memory safety guard blocks sensitive credentials and card numbers`() {
        assertTrue(MemorySafetyGuard.looksSensitive("My password is super secret"))
        assertTrue(MemorySafetyGuard.looksSensitive("Мой пароль от почты 1234"))
        assertTrue(MemorySafetyGuard.looksSensitive("Here is my api key: abc"))
        assertTrue(MemorySafetyGuard.looksSensitive("Bearer eyJhbGciOiJIUzI1NiJ9"))
        assertTrue(MemorySafetyGuard.looksSensitive("access token for github"))
        assertTrue(MemorySafetyGuard.looksSensitive("Visa card 4111 1111 1111 1111"))
        assertTrue(MemorySafetyGuard.looksSensitive("seed phrase maple ocean drift"))
    }

    @Test
    fun `memory safety guard allows safe personal preferences and goals`() {
        assertFalse(MemorySafetyGuard.looksSensitive("Prefer concise executive summaries"))
        assertFalse(MemorySafetyGuard.looksSensitive("Learning Kotlin and Jetpack Compose"))
        assertFalse(MemorySafetyGuard.looksSensitive("Отвечай кратко и по делу на русском языке"))
        assertFalse(MemorySafetyGuard.looksSensitive("Goal: launch Android app before Q2"))
    }

    @Test
    fun `memory category maps known ids and falls back to note`() {
        assertEquals(MemoryCategory.PREFERENCE, MemoryCategory.fromId("preference"))
        assertEquals(MemoryCategory.PROFILE, MemoryCategory.fromId("profile"))
        assertEquals(MemoryCategory.GOAL, MemoryCategory.fromId("goal"))
        assertEquals(MemoryCategory.NOTE, MemoryCategory.fromId("note"))
        assertEquals(MemoryCategory.NOTE, MemoryCategory.fromId("unknown_type"))
        assertEquals(MemoryCategory.NOTE, MemoryCategory.fromId(null))
    }

    @Test
    fun `firestore error formatter returns clear english and russian messages`() {
        val denied = FirebaseFirestoreException(
            "Missing or insufficient permissions",
            FirebaseFirestoreException.Code.PERMISSION_DENIED
        )
        assertTrue(formatFriendlyFirestoreError(denied, isRu = false).contains("security rules"))
        assertTrue(formatFriendlyFirestoreError(denied, isRu = true).contains("безопасности"))

        val unauth = FirebaseFirestoreException(
            "Auth required",
            FirebaseFirestoreException.Code.UNAUTHENTICATED
        )
        assertTrue(formatFriendlyFirestoreError(unauth, isRu = false).contains("Google"))
        assertTrue(formatFriendlyFirestoreError(unauth, isRu = true).contains("Google"))

        val unavailable = FirebaseFirestoreException(
            "Backend unreachable",
            FirebaseFirestoreException.Code.UNAVAILABLE
        )
        assertTrue(formatFriendlyFirestoreError(unavailable, isRu = false).contains("offline"))
        assertTrue(formatFriendlyFirestoreError(unavailable, isRu = true).contains("офлайн"))

        val quota = FirebaseFirestoreException(
            "Quota exceeded",
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED
        )
        assertTrue(formatFriendlyFirestoreError(quota, isRu = false).contains("quota"))
    }

    @Test
    fun `firestore error formatter unwraps nested firestore exception`() {
        val inner = FirebaseFirestoreException(
            "Permission denied",
            FirebaseFirestoreException.Code.PERMISSION_DENIED
        )
        val wrapped = RuntimeException("Stream aborted", inner)
        assertTrue(formatFriendlyFirestoreError(wrapped, isRu = false).contains("security rules"))
    }
}
